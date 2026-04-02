#!/bin/bash
#
# JVM-Sandbox Repeater XML 录制回放补丁 - 自动修补脚本
# 
# 功能：从已部署的 repeater-plugin-http.jar 中反编译关键类，
#      应用 XML 支持补丁，重新编译并替换。
#
# 使用方法：
#   chmod +x patch_repeater_xml.sh
#   ./patch_repeater_xml.sh [target_pid]
#
# 参数：
#   target_pid  - 目标 JVM 进程 ID（可选，提供则自动重启 sandbox）
#
set -e

# ====== 配置 ======
SANDBOX_HOME="${HOME}/.sandbox"
SANDBOX_MODULE="${HOME}/.sandbox-module"
HTTP_PLUGIN_JAR="${SANDBOX_MODULE}/repeater-plugin-http.jar"
BACKUP_DIR="${SANDBOX_MODULE}/backup-$(date +%Y%m%d-%H%M%S)"
WORK_DIR="/tmp/repeater-xml-patch"

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }
error() { echo -e "${RED}[ERROR]${NC} $1"; exit 1; }

# ====== 前置检查 ======
check_prerequisites() {
    info "检查前置条件..."
    
    if [ ! -f "$HTTP_PLUGIN_JAR" ]; then
        error "找不到 ${HTTP_PLUGIN_JAR}，请确认 Repeater 已安装"
    fi
    
    if ! command -v jar &> /dev/null; then
        error "需要 jar 命令（JDK），请安装 JDK 8+"
    fi
    
    if ! command -v javac &> /dev/null; then
        error "需要 javac 命令（JDK），请安装 JDK 8+"
    fi
    
    # 检查 CFR 反编译器，如果没有则下载
    CFR_JAR="${WORK_DIR}/cfr.jar"
    if [ ! -f "$CFR_JAR" ]; then
        info "下载 CFR 反编译器..."
        mkdir -p "$WORK_DIR"
        curl -sL -o "$CFR_JAR" "https://github.com/leibnitz27/cfr/releases/download/0.152/cfr-0.152.jar" || {
            warn "CFR 下载失败，将尝试使用 javap 反编译（输出可能不如 CFR 清晰）"
            CFR_JAR=""
        }
    fi
    
    info "前置检查通过"
}

# ====== 备份原始 JAR ======
backup_original() {
    info "备份原始 JAR 到 ${BACKUP_DIR}"
    mkdir -p "$BACKUP_DIR"
    cp "$HTTP_PLUGIN_JAR" "${BACKUP_DIR}/repeater-plugin-http.jar"
    cp "${SANDBOX_MODULE}/repeater-plugin-http.jar" "${BACKUP_DIR}/" 2>/dev/null || true
    info "备份完成"
}

# ====== 反编译关键类 ======
decompile() {
    info "反编译 HttpRequestInvoke..."
    mkdir -p "${WORK_DIR}/original"
    cd "${WORK_DIR}/original"
    
    # 解压 JAR
    jar -xf "$HTTP_PLUGIN_JAR"
    
    if [ -n "$CFR_JAR" ] && [ -f "$CFR_JAR" ]; then
        java -jar "$CFR_JAR" \
            com/alibaba/jvm/sandbox/repeater/plugin/http/HttpRequestInvoke.class \
            > "${WORK_DIR}/HttpRequestInvoke_original.java" 2>/dev/null || true
        
        # 同时反编译 wrapper 类（如果存在）
        java -jar "$CFR_JAR" \
            com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper/HttpServletRequestWrapper.class \
            > "${WORK_DIR}/HttpServletRequestWrapper_original.java" 2>/dev/null || true
    fi
    
    # 使用 javap 获取类结构
    javap -p com/alibaba/jvm/sandbox/repeater/plugin/http/HttpRequestInvoke.class \
        > "${WORK_DIR}/HttpRequestInvoke_javap.txt" 2>/dev/null || true
    
    info "反编译结果："
    echo "---"
    ls -la "${WORK_DIR}/HttpRequestInvoke_original.java" 2>/dev/null || echo "(未生成，使用 javap)"
    echo "---"
}

# ====== 分析并生成补丁 ======
analyze_and_patch() {
    info "分析原始代码结构..."
    
    # 检查原始 HttpRequestInvoke 中是否已包含 XML 判断
    if grep -q "application/xml\|text/xml" "${WORK_DIR}/HttpRequestInvoke_original.java" 2>/dev/null; then
        warn "检测到已包含 XML 支持，无需修补"
        return 1
    fi
    
    # 创建 wrapper 类
    mkdir -p "${WORK_DIR}/patched/com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper"
    
    info "生成 ServletInputStreamWrapper..."
    cat > "${WORK_DIR}/patched/com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper/ServletInputStreamWrapper.java" << 'JAVAEOF'
package com.alibaba.jvm.sandbox.repeater.plugin.http.wrapper;

import javax.servlet.ReadListener;
import javax.servlet.ServletInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;

public class ServletInputStreamWrapper extends ServletInputStream {
    private final ByteArrayInputStream inputStream;

    public ServletInputStreamWrapper(ByteArrayInputStream inputStream) {
        this.inputStream = inputStream;
    }

    @Override
    public int read() throws IOException {
        return inputStream.read();
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        return inputStream.read(b, off, len);
    }

    @Override
    public boolean isFinished() {
        return inputStream.available() == 0;
    }

    @Override
    public boolean isReady() {
        return inputStream.available() > 0;
    }

    @Override
    public void setReadListener(ReadListener readListener) {
    }
}
JAVAEOF

    info "生成 HttpServletRequestWrapper..."
    cat > "${WORK_DIR}/patched/com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper/HttpServletRequestWrapper.java" << 'JAVAEOF'
package com.alibaba.jvm.sandbox.repeater.plugin.http.wrapper;

import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class HttpServletRequestWrapper extends HttpServletRequestWrapper {
    private byte[] cachedBody;
    private ByteArrayInputStream inputStream;

    public HttpServletRequestWrapper(HttpServletRequest request) throws IOException {
        super(request);
        this.cachedBody = readBody(request);
        this.inputStream = new ByteArrayInputStream(this.cachedBody);
    }

    private static byte[] readBody(HttpServletRequest request) throws IOException {
        int len = request.getContentLength();
        if (len <= 0) {
            return new byte[0];
        }
        byte[] buffer = new byte[len];
        java.io.InputStream is = request.getInputStream();
        int total = 0;
        while (total < buffer.length) {
            int read = is.read(buffer, total, buffer.length - total);
            if (read == -1) break;
            total += read;
        }
        if (total < buffer.length) {
            byte[] trimmed = new byte[total];
            System.arraycopy(buffer, 0, trimmed, 0, total);
            return trimmed;
        }
        return buffer;
    }

    @Override
    public ServletInputStream getInputStream() {
        inputStream.reset();
        return new ServletInputStreamWrapper(inputStream);
    }

    @Override
    public BufferedReader getReader() {
        inputStream.reset();
        return new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
    }

    @Override
    public int getContentLength() {
        return cachedBody.length;
    }

    @Override
    public long getContentLengthLong() {
        return cachedBody.length;
    }

    public void setBody(String body) {
        this.cachedBody = (body == null) ? new byte[0] : body.getBytes(StandardCharsets.UTF_8);
        this.inputStream = new ByteArrayInputStream(this.cachedBody);
    }

    public String getCachedBody() {
        return new String(cachedBody, StandardCharsets.UTF_8);
    }
}
JAVAEOF

    info "补丁文件已生成"
    return 0
}

# ====== 编译补丁 ======
compile_patch() {
    info "编译补丁类..."
    cd "${WORK_DIR}"
    
    # 获取 servlet-api（从 Tomcat 或 JDK 中找）
    SERVLET_API=""
    for candidate in \
        "/usr/share/java/servlet-api.jar" \
        "/usr/share/java/javax.servlet-api.jar" \
        "${SANDBOX_HOME}/lib/servlet-api.jar" \
        "/opt/tomcat/lib/servlet-api.jar" \
        "/usr/local/tomcat/lib/servlet-api.jar"; do
        if [ -f "$candidate" ]; then
            SERVLET_API="$candidate"
            break
        fi
    done
    
    # 尝试从 Maven 本地仓库找
    if [ -z "$SERVLET_API" ]; then
        MAVEN_SERVLET="${HOME}/.m2/repository/javax/servlet/javax.servlet-api/4.0.1/javax.servlet-api-4.0.1.jar"
        if [ -f "$MAVEN_SERVLET" ]; then
            SERVLET_API="$MAVEN_SERVLET"
        fi
    fi
    
    CP="${HTTP_PLUGIN_JAR}"
    if [ -n "$SERVLET_API" ]; then
        CP="${CP}:${SERVLET_API}"
        info "使用 servlet-api: ${SERVLET_API}"
    else
        warn "未找到 servlet-api.jar，编译可能失败"
    fi
    
    # 只编译 wrapper 类（HttpRequestInvoke 需要根据反编译结果手动修改）
    javac -source 1.8 -target 1.8 -cp "$CP" \
        patched/com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper/ServletInputStreamWrapper.java \
        patched/com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper/HttpServletRequestWrapper.java \
        2>&1
    
    if [ $? -ne 0 ]; then
        error "编译失败，请检查错误信息"
    fi
    
    info "Wrapper 类编译成功"
}

# ====== 更新 JAR ======
update_jar() {
    info "更新 JAR 文件..."
    cd "${WORK_DIR}"
    
    # 将编译好的 wrapper class 打入 JAR
    jar -uf "$HTTP_PLUGIN_JAR" \
        patched/com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper/ServletInputStreamWrapper.class \
        patched/com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper/HttpServletRequestWrapper.class
    
    if [ $? -ne 0 ]; then
        error "JAR 更新失败"
    fi
    
    info "JAR 更新成功"
}

# ====== 重启 Sandbox ======
restart_sandbox() {
    local pid="$1"
    if [ -z "$pid" ]; then
        warn "未提供目标 PID，请手动重启 Sandbox"
        return
    fi
    
    info "重启 Sandbox (PID: ${pid})..."
    if [ -f "${SANDBOX_HOME}/bin/sandbox.sh" ]; then
        "${SANDBOX_HOME}/bin/sandbox.sh" -p "$pid" -uninstall 2>/dev/null || true
        sleep 2
        "${SANDBOX_HOME}/bin/sandbox.sh" -p "$pid" -install
        info "Sandbox 重启完成"
    else
        warn "找不到 ${SANDBOX_HOME}/bin/sandbox.sh，请手动重启"
    fi
}

# ====== 验证 ======
verify() {
    info "验证补丁..."
    
    # 检查 wrapper 类是否在 JAR 中
    if jar -tf "$HTTP_PLUGIN_JAR" | grep -q "ServletInputStreamWrapper.class"; then
        info "ServletInputStreamWrapper.class 已成功打入 JAR"
    else
        warn "ServletInputStreamWrapper.class 未在 JAR 中找到"
    fi
    
    if jar -tf "$HTTP_PLUGIN_JAR" | grep -q "HttpServletRequestWrapper.class"; then
        info "HttpServletRequestWrapper.class 已成功打入 JAR"
    else
        warn "HttpServletRequestWrapper.class 未在 JAR 中找到"
    fi
    
    echo ""
    info "===== 修补总结 ====="
    echo "  Wrapper 类已编译并替换到 JAR"
    echo "  HttpRequestInvoke 需要根据反编译结果手动修改（见下方说明）"
    echo ""
    echo "  反编译结果文件："
    echo "    ${WORK_DIR}/HttpRequestInvoke_original.java"
    echo "    ${WORK_DIR}/HttpRequestInvoke_javap.txt"
    echo ""
    echo "  修改要点（在 HttpRequestInvoke 中）："
    echo "    1. import wrapper 类"
    echo "    2. 录制时：用 HttpServletRequestWrapper 包装 request"
    echo "    3. 录制时：增加 application/xml 和 text/xml 的 content-type 判断"
    echo "    4. 录制时：从 wrapper.getCachedBody() 读取 body"
    echo "    5. 回放时：用 wrapper.setBody(body) 设置 body"
    echo "    6. 回放时：增加 application/xml 和 text/xml 的 content-type 判断"
    echo ""
    echo "  修改完成后重新编译并替换："
    echo "    javac -source 1.8 -target 1.8 -cp '${HTTP_PLUGIN_JAR}:\${SERVLET_API}' \\"
    echo "      patched/HttpRequestInvoke.java"
    echo "    jar -uf ${HTTP_PLUGIN_JAR} \\"
    echo "      patched/com/alibaba/jvm/sandbox/repeater/plugin/http/HttpRequestInvoke.class"
    echo ""
    info "备份位置：${BACKUP_DIR}"
}

# ====== 主流程 ======
main() {
    local pid="${1:-}"
    
    echo "=========================================="
    echo " JVM-Sandbox Repeater XML 补丁工具"
    echo "=========================================="
    echo ""
    
    check_prerequisites
    backup_original
    decompile
    
    if analyze_and_patch; then
        compile_patch
        update_jar
    fi
    
    verify
    
    if [ -n "$pid" ]; then
        restart_sandbox "$pid"
    fi
    
    echo ""
    info "补丁安装完成！"
}

main "$@"
