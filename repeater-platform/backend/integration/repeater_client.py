"""
HTTP client for JVM-Sandbox Repeater API.
Ref: http://ip:port/sandbox/default/module/http/repeater/
"""
from __future__ import annotations
import json
import httpx
from models.application import Application


def _base_url(app: Application) -> str:
    host = app.override_host if hasattr(app, "override_host") and app.override_host else app.ssh_host
    return f"http://{host}:{app.repeater_port}/sandbox/default/module/http/repeater"


def _sandbox_url(app: Application) -> str:
    return f"http://{app.ssh_host}:{app.sandbox_port}"


async def check_agent_status(app: Application) -> dict:
    """Check if the sandbox agent is alive via its management port."""
    url = f"{_sandbox_url(app)}/sandbox/default/module/http/sandbox-info/version"
    try:
        async with httpx.AsyncClient(timeout=5) as client:
            r = await client.get(url)
            return {"alive": r.status_code == 200, "body": r.text}
    except Exception as e:
        return {"alive": False, "error": str(e)}


async def attach_agent(app: Application) -> dict:
    """
    Attach JVM-Sandbox to the target JVM via the sandbox control script.
    This calls the sandbox.sh attach command remotely via SSH
    (handled by ssh_executor), but we also verify the management port after.
    """
    # After SSH attach, verify management port is responsive
    status = await check_agent_status(app)
    return status


async def replay_with_json(app: Application, repeat_meta: dict, override_host: str | None = None) -> dict:
    """
    Send a replay request to the Repeater repeatWithJson endpoint.

    repeat_meta keys (subset):
        traceId: str
        appName: str
        environment: str
        host: str  (target app host:port)
    """
    host = override_host or app.ssh_host
    url = f"http://{host}:{app.sandbox_port}/sandbox/default/module/http/repeater/repeatWithJson"
    try:
        async with httpx.AsyncClient(timeout=30) as client:
            r = await client.post(url, json=repeat_meta)
            return {
                "success": r.status_code < 400,
                "status_code": r.status_code,
                "body": r.text,
            }
    except Exception as e:
        return {"success": False, "error": str(e)}


async def replay_with_mock(
    app: "Application",
    recording_trace_id: str,
    recording_entry_app: str | None,
    override_host: str | None = None,
) -> dict:
    """
    Replay a recording through the Repeater agent so that all sub-calls
    (DB, Redis, RPC) are mocked using the originally recorded responses.

    The agent is told to look up the recording by traceId from its own
    local file storage (repeater_data_dir) and replay it with mocks.

    Returns a dict with keys: success, status_code, body, error.
    """
    target_host = override_host or app.ssh_host
    repeat_meta = {
        "traceId": recording_trace_id,
        "appName": recording_entry_app or app.name,
        "environment": "replay",
        "host": f"{target_host}:{app.repeater_port}",
    }
    result = await replay_with_json(app, repeat_meta, override_host=override_host)

    # The Repeater agent wraps the actual response body inside its own JSON envelope.
    # Try to extract the inner body; fall back to the raw text.
    if result.get("success") and result.get("body"):
        try:
            outer = json.loads(result["body"])
            # Repeater typically returns {"success": true, "data": "<actual response body>"}
            data_val = outer.get("data")
            inner = data_val if data_val is not None else (outer.get("response") if outer.get("response") is not None else result["body"])
            result["body"] = inner if isinstance(inner, str) else json.dumps(inner)
        except Exception:
            pass  # leave body as-is

    return result


async def direct_http_replay(
    app: Application,
    path: str,
    method: str,
    headers: dict,
    body: str | None,
    override_host: str | None = None,
) -> dict:
    """
    Directly replay an HTTP request against the target app
    (bypasses Repeater's replay API, useful for pure HTTP entry types).
    """
    host = override_host or app.ssh_host
    url = f"http://{host}:{app.repeater_port}{path}"
    try:
        async with httpx.AsyncClient(timeout=30) as client:
            r = await client.request(
                method=method,
                url=url,
                headers=headers,
                content=body.encode() if body else None,
            )
            return {
                "success": True,
                "status_code": r.status_code,
                "body": r.text,
                "headers": dict(r.headers),
            }
    except Exception as e:
        return {"success": False, "error": str(e)}
