package com.alibaba.jvm.sandbox.repeater.plugin.http.wrapper;

import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * HttpServletRequest 包装器，缓存请求体以支持多次读取。
 * 
 * 核心功能：
 * 1. 构造时读取并缓存原始请求体字节
 * 2. 每次调用 getInputStream() / getReader() 都从缓存的 ByteArrayInputStream 读取
 * 3. 回放时通过 setBody() 方法替换缓存的请求体
 */
public class HttpServletRequestWrapper extends HttpServletRequestWrapper {

    private byte[] cachedBody;
    private ByteArrayInputStream inputStream;

    public HttpServletRequestWrapper(HttpServletRequest request) throws IOException {
        super(request);
        // 缓存原始请求体
        this.cachedBody = readBody(request);
        this.inputStream = new ByteArrayInputStream(this.cachedBody);
    }

    /**
     * 读取请求体的字节数组
     */
    private static byte[] readBody(HttpServletRequest request) throws IOException {
        int contentLength = request.getContentLength();
        if (contentLength <= 0) {
            return new byte[0];
        }
        byte[] buffer = new byte[contentLength];
        // 用 available() + 循环读取确保完整读取（某些实现 getContentLength 返回 -1）
        java.io.InputStream is = request.getInputStream();
        int totalRead = 0;
        while (totalRead < buffer.length) {
            int read = is.read(buffer, totalRead, buffer.length - totalRead);
            if (read == -1) {
                break;
            }
            totalRead += read;
        }
        if (totalRead < buffer.length) {
            byte[] trimmed = new byte[totalRead];
            System.arraycopy(buffer, 0, trimmed, 0, totalRead);
            return trimmed;
        }
        return buffer;
    }

    @Override
    public ServletInputStream getInputStream() {
        // 每次调用都重置流位置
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

    /**
     * 回放时替换请求体（设置新的 XML/JSON 内容）
     */
    public void setBody(String body) {
        if (body == null) {
            this.cachedBody = new byte[0];
        } else {
            this.cachedBody = body.getBytes(StandardCharsets.UTF_8);
        }
        this.inputStream = new ByteArrayInputStream(this.cachedBody);
    }

    /**
     * 获取缓存的请求体字符串
     */
    public String getCachedBody() {
        return new String(cachedBody, StandardCharsets.UTF_8);
    }
}
