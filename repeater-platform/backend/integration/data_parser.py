"""
Parse JVM-Sandbox Repeater recording files (Hessian 2.0 binary, base64-encoded).
"""
import base64
import gzip
import io
import json
import struct
from datetime import datetime


# ---------------------------------------------------------------------------
# Lightweight Hessian 2.0 decoder
# ---------------------------------------------------------------------------

class _Reader:
    """Stateful byte reader with class/ref registries for Hessian 2.0 decoding."""

    def __init__(self, data: bytes):
        self._r = io.BytesIO(data)
        self._classes: list[dict] = []
        self._refs: list = []

    def _byte(self) -> int:
        b = self._r.read(1)
        if not b:
            raise EOFError("unexpected end of Hessian data")
        return b[0]

    def _peek(self) -> int:
        pos = self._r.tell()
        b = self._r.read(1)
        self._r.seek(pos)
        return b[0] if b else -1

    def _skip_type(self):
        """
        Consume a type descriptor in typed collections.
        In Hessian 2.0 the type can be a string literal OR a back-reference (0x51).
        Using self.read() handles both cases generically.
        """
        self.read()

    def _read_string_tag(self, code: int) -> str:
        if 0x00 <= code <= 0x1f:
            return self._r.read(code).decode("utf-8", errors="replace")
        if 0x30 <= code <= 0x33:
            b0 = self._byte()
            return self._r.read((code - 0x30) * 256 + b0).decode("utf-8", errors="replace")
        if code == 0x53:  # 'S' full string
            length = struct.unpack(">H", self._r.read(2))[0]
            return self._r.read(length).decode("utf-8", errors="replace")
        if code == 0x52:  # 'R' non-final chunk
            length = struct.unpack(">H", self._r.read(2))[0]
            chunk = self._r.read(length).decode("utf-8", errors="replace")
            return chunk + self._read_string_tag(self._byte())
        raise ValueError(f"Not a string tag: {hex(code)}")

    def _read_int_tag(self, code: int) -> int:
        if 0x80 <= code <= 0xbf:
            return code - 0x90
        if 0xc0 <= code <= 0xcf:
            return (code - 0xc8) * 256 + self._byte()
        if 0xd0 <= code <= 0xd7:
            b1, b0 = self._byte(), self._byte()
            return (code - 0xd4) * 65536 + (b1 << 8) + b0
        if code == 0x49:  # 'I'
            return struct.unpack(">i", self._r.read(4))[0]
        raise ValueError(f"Not an int tag: {hex(code)}")

    def _read_long_tag(self, code: int) -> int:
        if 0xd8 <= code <= 0xef:
            return code - 0xe0
        if 0xf0 <= code <= 0xff:
            return (code - 0xf8) * 256 + self._byte()
        if 0x38 <= code <= 0x3f:
            b1, b0 = self._byte(), self._byte()
            return (code - 0x3c) * 65536 + (b1 << 8) + b0
        if code == 0x4c:  # 'L'
            return struct.unpack(">q", self._r.read(8))[0]
        if code == 0x59:  # 'Y' long as 32-bit int
            return struct.unpack(">i", self._r.read(4))[0]
        raise ValueError(f"Not a long tag: {hex(code)}")

    def read(self):
        code = self._byte()

        if code == 0x4e:  # N null
            return None
        if code == 0x54:  # T true
            return True
        if code == 0x46:  # F false
            return False

        # string
        if (0x00 <= code <= 0x1f) or (0x30 <= code <= 0x33) or code in (0x52, 0x53):
            return self._read_string_tag(code)

        # int
        if (0x80 <= code <= 0xbf) or (0xc0 <= code <= 0xd7) or code == 0x49:
            return self._read_int_tag(code)

        # long
        if (0xd8 <= code <= 0xff) or (0x38 <= code <= 0x3f) or code in (0x4c, 0x59):
            return self._read_long_tag(code)

        # double
        if code == 0x44:  # 'D'
            return struct.unpack(">d", self._r.read(8))[0]

        # double compact forms
        if code == 0x5b:  # double 0.0
            return 0.0
        if code == 0x5c:  # double 1.0
            return 1.0
        if code == 0x5d:  # double as byte
            return float(struct.unpack(">b", self._r.read(1))[0])
        if code == 0x5e:  # double as short
            return float(struct.unpack(">h", self._r.read(2))[0])
        if code == 0x5f:  # double as 32-bit float
            return float(struct.unpack(">f", self._r.read(4))[0])

        # date
        if code == 0x4a:  # 'J' 64-bit milliseconds since epoch
            return struct.unpack(">q", self._r.read(8))[0]
        if code == 0x4b:  # 'K' 32-bit minutes since epoch
            return struct.unpack(">I", self._r.read(4))[0] * 60000

        # binary data (byte[])
        if 0x20 <= code <= 0x2f:  # compact binary, 0-15 bytes
            return self._r.read(code - 0x20)
        if 0x34 <= code <= 0x37:  # medium binary
            b0 = self._byte()
            length = (code - 0x34) * 256 + b0
            return self._r.read(length)
        if code == 0x41:  # 'A' non-final binary chunk
            length = struct.unpack(">H", self._r.read(2))[0]
            chunk = self._r.read(length)
            return chunk + (self.read() or b"")
        if code == 0x42:  # 'B' final binary chunk
            length = struct.unpack(">H", self._r.read(2))[0]
            return self._r.read(length)

        # class definition
        if code == 0x43:  # 'C'
            cls_name = self._read_string_tag(self._byte())
            field_count = self._read_int_tag(self._byte())
            fields = [self._read_string_tag(self._byte()) for _ in range(field_count)]
            self._classes.append({"name": cls_name, "fields": fields})
            return self.read()  # read the first instance immediately

        # compact object (class ref 0-15)
        if 0x60 <= code <= 0x6f:
            return self._read_object(code - 0x60)

        # full object
        if code == 0x4f:  # 'O'
            cls_ref = self._read_int_tag(self._byte())
            return self._read_object(cls_ref)

        # back-reference
        if code == 0x51:  # 'Q'
            ref_idx = self._read_int_tag(self._byte())
            return self._refs[ref_idx] if 0 <= ref_idx < len(self._refs) else None

        # untyped variable-length list ('W')
        if code == 0x57:
            items: list = []
            self._refs.append(items)
            while self._peek() not in (0x5a, -1):
                items.append(self.read())
            self._byte()  # consume 'Z'
            return items

        # typed variable-length list ('U')
        if code == 0x55:
            self._skip_type()  # skip type descriptor (string or back-ref)
            items = []
            self._refs.append(items)
            while self._peek() not in (0x5a, -1):
                items.append(self.read())
            self._byte()
            return items

        # typed fixed-length list ('V')
        if code == 0x56:
            peek = self._peek()
            if peek == 0x4e:  # null type descriptor
                self._byte()
            else:
                self._skip_type()
            length = self._read_int_tag(self._byte())
            items = [self.read() for _ in range(length)]
            self._refs.append(items)
            return items

        # compact typed list (0x70-0x77) with type string
        if 0x70 <= code <= 0x77:
            self._skip_type()  # skip type descriptor
            items = [self.read() for _ in range(code - 0x70)]
            self._refs.append(items)
            return items

        # compact untyped list (0x78-0x7f)
        if 0x78 <= code <= 0x7f:
            items = [self.read() for _ in range(code - 0x78)]
            self._refs.append(items)
            return items

        # untyped map ('H')
        if code == 0x48:
            m: dict = {}
            self._refs.append(m)
            while self._peek() not in (0x5a, -1):
                k = self.read()
                v = self.read()
                if k is not None:
                    m[k] = v
            self._byte()
            return m

        # typed map ('M')
        if code == 0x4d:
            self._skip_type()  # skip type descriptor (string or back-ref)
            m = {}
            self._refs.append(m)
            while self._peek() not in (0x5a, -1):
                k = self.read()
                v = self.read()
                if k is not None:
                    m[k] = v
            self._byte()
            return m

        return None  # unknown tag

    def _read_object(self, cls_idx: int):
        if cls_idx >= len(self._classes):
            return None
        cls = self._classes[cls_idx]
        obj = {"__class__": cls["name"]}
        self._refs.append(obj)
        for field in cls["fields"]:
            try:
                obj[field] = self.read()
            except Exception:
                obj[field] = None
        return obj


def _decode_hessian(data: bytes):
    return _Reader(data).read()


def _bytes_to_str(obj):
    """Recursively convert any bytes values to UTF-8 strings for JSON serialization."""
    if isinstance(obj, bytes):
        return obj.decode("utf-8", errors="replace")
    if isinstance(obj, dict):
        return {k: _bytes_to_str(v) for k, v in obj.items()}
    if isinstance(obj, list):
        return [_bytes_to_str(i) for i in obj]
    return obj


def _decode_serialized(value) -> str | None:
    """
    Repeater stores response as "<type_prefix>+<base64_content>".
    The inner bytes may carry another type prefix from Hessian String wrapping.
    Falls back to finding the first JSON char when base64 decoding fails.
    Also handles plain JSON strings written by the Spring Boot RecordingFilter.
    """
    if value is None:
        return None
    # bytes: decode to text first, then continue normal processing
    if isinstance(value, bytes):
        value = value.decode("utf-8", errors="replace")
    # Non-string types (int, dict, list) — convert directly to JSON string
    if not isinstance(value, str):
        try:
            return json.dumps(_bytes_to_str(value), ensure_ascii=False)
        except Exception:
            return str(value)
    if not value:
        return None
    # Plain fast-path: JSON or XML — return as-is without further decoding
    stripped = value.strip()
    if stripped and stripped[0] in ('{', '[', '"', '<'):
        return value
    # strip outer type prefix like "0+", "1+", "2+"
    if len(value) >= 2 and value[1] == "+":
        value = value[2:]
    try:
        inner = base64.b64decode(value)
        # Try gzip decompression (HTTP responses with Content-Encoding: gzip)
        if inner[:2] == b'\x1f\x8b':
            try:
                inner = gzip.decompress(inner)
            except Exception:
                pass
        # inner may carry a type prefix byte + "+"
        if len(inner) >= 2 and inner[1:2] == b"+":
            inner = inner[2:]
        # Hessian 'S' (0x53) full-string tag: S + 2-byte-big-endian-length + utf8-content.
        # Use the Hessian reader to decode it cleanly instead of leaving the 'S' as a prefix.
        if inner and inner[0] == 0x53:
            try:
                decoded = _Reader(inner).read()
                if isinstance(decoded, str):
                    return decoded
            except Exception:
                pass
            # Fallback: skip the tag byte + 2 length bytes manually
            inner = inner[3:]
        text = inner.decode("utf-8", errors="replace")
        # strip any remaining "N+" type prefix
        if len(text) >= 2 and text[1] == "+":
            text = text[2:]
        # strip Hessian compact-string length header (0x30-0x33 + length byte)
        # which shows up as "0"-"3" followed by a non-printable/non-JSON char
        if text and text[0] in "0123" and len(text) >= 2 and text[1] not in ("+", "{", "[", '"'):
            text = text[2:]
        # Fix double-encoded UTF-8: Java sometimes writes UTF-8 bytes as Latin-1 chars.
        # e.g. "高薪" (U+9AD8 U+85AA) in UTF-8 = E9 AB 98 E8 96 AA, but if each byte is
        # treated as a Unicode code point the string becomes "é«\x98è\x96ª".
        # Re-encoding as Latin-1 and decoding as UTF-8 recovers the original Chinese.
        try:
            text = text.encode("latin-1").decode("utf-8")
        except (UnicodeEncodeError, UnicodeDecodeError):
            pass  # not double-encoded, keep as-is
        return text
    except Exception:
        pass
    # value itself is the content but may have a leading Hessian byte header —
    # find the first real JSON character
    for i, ch in enumerate(value):
        if ch in ('{', '[', '"'):
            return value[i:]
    return value


def _build_request_body(entrance: dict) -> str | None:
    """Build a clean JSON representation of the HTTP request from individual parsed fields."""
    parts: dict = {}
    method = entrance.get("method")
    if method:
        parts["method"] = method
    uri = entrance.get("requestURI") or entrance.get("requestURL")
    if uri and isinstance(uri, str) and uri.upper() not in {"GET","POST","PUT","DELETE","PATCH","HEAD","OPTIONS","TRACE"}:
        # Reconstruct query string from paramsMap / parameterMap (preserves GET params)
        param_map = entrance.get("paramsMap") or entrance.get("parameterMap")
        if isinstance(param_map, dict) and param_map:
            query_parts = []
            for key, values in param_map.items():
                if key is None:
                    continue
                if isinstance(values, list):
                    for v in values:
                        if v is not None:
                            query_parts.append(f"{key}={v}")
                elif values is not None:
                    query_parts.append(f"{key}={values}")
            if query_parts:
                uri = uri.split("?")[0] + "?" + "&".join(query_parts)
        parts["uri"] = uri
    headers = entrance.get("headers")
    if isinstance(headers, dict) and headers:
        parts["headers"] = headers
    body = entrance.get("body")
    # Fallback: requestSerialized is a Hessian-encoded HTTP request object.
    # Decode it and pull out its 'body' field when the top-level body is missing.
    if not body:
        req_ser = entrance.get("requestSerialized")
        if req_ser is not None:
            try:
                raw = req_ser if isinstance(req_ser, bytes) else req_ser.encode("latin-1", errors="replace")
                decoded = _Reader(raw).read()
                if isinstance(decoded, list) and decoded:
                    decoded = decoded[0]
                if isinstance(decoded, dict):
                    body = decoded.get("body") or decoded.get("requestBody") or decoded.get("text")
                    if isinstance(body, bytes):
                        body = body.decode("utf-8", errors="replace")
            except Exception:
                pass
    if body:
        parts["body"] = body
    content_type = entrance.get("contentType")
    # Fallback: extract Content-Type from headers if not explicitly set
    if not content_type and isinstance(headers, dict):
        content_type = (
            headers.get("Content-Type")
            or headers.get("content-type")
            or headers.get("CONTENT-TYPE")
        )
    if content_type:
        parts["contentType"] = content_type
    def _default(obj):
        if isinstance(obj, bytes):
            return obj.decode("utf-8", errors="replace")
        raise TypeError(f"Object of type {type(obj).__name__} is not JSON serializable")

    return json.dumps(parts, ensure_ascii=False, default=_default) if parts else None


# ---------------------------------------------------------------------------
# Public API
# ---------------------------------------------------------------------------

def parse_recording_file(content: bytes | str, session_id: str, app_id: str) -> list[dict]:
    """
    Parse a single recording file.
    Supports two formats:
      1. Plain JSON (written by the built-in Spring Boot RecordingFilter)
      2. Base64-encoded Hessian 2.0 binary (JVM-Sandbox Repeater format)
    Returns a list with 0 or 1 recording dicts ready for DB insertion.
    """
    if isinstance(content, bytes):
        try:
            text = content.decode("utf-8")
        except UnicodeDecodeError:
            text = None
    else:
        text = content

    # Try plain JSON first (our custom Spring Boot filter format)
    if text:
        stripped = text.strip()
        if stripped.startswith("{"):
            try:
                model = json.loads(stripped)
                if isinstance(model, dict):
                    rec = _map_record_model(model, session_id, app_id)
                    return [rec] if rec else []
            except json.JSONDecodeError:
                pass

    # Fall back to Hessian 2.0 binary (JVM-Sandbox Repeater format)
    raw_bytes = content if isinstance(content, bytes) else content.encode()
    try:
        raw = base64.b64decode(raw_bytes)
    except Exception:
        raw = raw_bytes

    try:
        model = _decode_hessian(raw)
    except Exception as e:
        print(f"[data_parser] Hessian decode failed: {e!r} (content length={len(raw)})")
        return []

    if not isinstance(model, dict):
        print(f"[data_parser] Unexpected model type after decode: {type(model)}")
        return []

    rec = _map_record_model(model, session_id, app_id)
    return [rec] if rec else []


def _map_record_model(model: dict, session_id: str, app_id: str) -> dict | None:
    entrance = model.get("entranceInvocation") or {}

    inv_type = entrance.get("type") or {}
    entry_type = (
        (inv_type.get("name") if isinstance(inv_type, dict) else str(inv_type or "")).upper()
        or "UNKNOWN"
    )

    identity = entrance.get("identity") or {}
    _raw_id_uri = identity.get("uri") if isinstance(identity, dict) else None
    identity_uri = _raw_id_uri if isinstance(_raw_id_uri, str) else ""

    _HTTP_METHODS = {"GET", "POST", "PUT", "DELETE", "PATCH", "HEAD", "OPTIONS", "TRACE"}

    def _extract_path_from_url(url) -> str | None:
        """从完整 URL 中提取 path 部分，如 http://host:port/path?q -> /path"""
        url = str(url) if url is not None else ""
        if not url or "//" not in url:
            return None
        try:
            after_scheme = url.split("//", 1)[1]   # host:port/path?q
            path_part = "/" + after_scheme.split("/", 1)[1].split("?")[0] if "/" in after_scheme else None
            return path_part if path_part and path_part != "/" else None
        except IndexError:
            return None

    # requestURI 有时存的是 HTTP 方法名（如"GET"），需跳过
    request_uri = entrance.get("requestURI")
    if request_uri and isinstance(request_uri, str) and request_uri.upper() in _HTTP_METHODS:
        request_uri = None
    if request_uri is not None and not isinstance(request_uri, str):
        request_uri = None

    # identity_uri 有时是完整 URL（如 http:///api/hr/health），需提取 path
    if identity_uri and isinstance(identity_uri, str) and identity_uri.upper() in _HTTP_METHODS:
        identity_uri = ""
    if identity_uri and isinstance(identity_uri, str) and identity_uri.startswith("http"):
        identity_uri = _extract_path_from_url(identity_uri) or ""

    # model.host 有时是完整 URL（如 http://localhost:8082/api/hr/...）
    raw_host = str(model.get("host") or "")
    host_path = _extract_path_from_url(raw_host) if raw_host.startswith("http") else None

    path = (
        request_uri
        or _extract_path_from_url(entrance.get("requestURL") or "")
        or identity_uri.rstrip("/") or None
        or host_path
    )
    # bytes → str
    if isinstance(path, bytes):
        path = "/" + path.decode("utf-8", errors="replace").lstrip("/")

    ts_ms = model.get("timestamp")
    try:
        timestamp = datetime.utcfromtimestamp(int(ts_ms) / 1000) if ts_ms else None
    except (TypeError, ValueError):
        timestamp = None

    try:
        start = entrance.get("start")
        end = entrance.get("end")
        duration_ms = (int(end) - int(start)) if (start and end) else None
    except (TypeError, ValueError):
        duration_ms = None

    # Build request info from individual parsed fields instead of raw requestSerialized binary
    request_body = _build_request_body(entrance)
    response_body = _decode_serialized(entrance.get("responseSerialized"))

    sub_invs = model.get("subInvocations") or []
    sub_list = []
    for sub in (sub_invs if isinstance(sub_invs, list) else []):
        if isinstance(sub, dict):
            identity = sub.get("identity") or {}
            raw_type = sub.get("type") or {}
            type_name = raw_type.get("name", "UNKNOWN") if isinstance(raw_type, dict) else str(raw_type)
            raw_uri = identity.get("uri") if isinstance(identity, dict) else None
            raw_trace = sub.get("traceId")
            sub_entry = {
                "type": type_name.decode("utf-8", errors="replace") if isinstance(type_name, bytes) else type_name,
                "uri": raw_uri.decode("utf-8", errors="replace") if isinstance(raw_uri, bytes) else raw_uri,
                "traceId": raw_trace.decode("utf-8", errors="replace") if isinstance(raw_trace, bytes) else raw_trace,
            }
            # Capture response body for display (helps understand what will be mocked)
            resp_body = _decode_serialized(sub.get("responseSerialized"))
            if resp_body:
                sub_entry["responseBody"] = resp_body[:1000]  # cap to 1KB for display
            sub_list.append(sub_entry)

    _raw_rurl = entrance.get("requestURL")
    request_url = _raw_rurl if isinstance(_raw_rurl, str) else ""
    if raw_host.startswith("http") and "//" in raw_host:
        host = raw_host.split("//", 1)[1].split("/")[0]  # 只取 host:port
    else:
        host = raw_host or None
    # Prefer host:port from requestURL — raw_host often lacks the port number
    if "//" in request_url:
        url_host = request_url.split("//")[1].split("/")[0]
        if url_host and (":" in url_host or not host):
            host = url_host

    return {
        "session_id": session_id,
        "app_id": app_id,
        "trace_id": model.get("traceId"),
        "entry_type": entry_type,
        "entry_app": model.get("appName"),
        "host": host,
        "path": path,
        "request_body": request_body,
        "response_body": response_body,
        "sub_invocations": sub_list if sub_list else None,
        "duration_ms": duration_ms,
        "timestamp": timestamp,
        "status": "PARSED",
    }
