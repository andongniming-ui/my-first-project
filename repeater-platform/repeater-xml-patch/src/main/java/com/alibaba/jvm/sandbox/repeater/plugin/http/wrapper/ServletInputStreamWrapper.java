package com.alibaba.jvm.sandbox.repeater.plugin.http.wrapper;

import javax.servlet.ReadListener;
import javax.servlet.ServletInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * ServletInputStream 包装器，支持从 ByteArrayInputStream 读取。
 * 配合 HttpServletRequestWrapper 实现请求体的缓存与重放。
 */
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
        // Servlet 3.1 async — not used in standard flow
    }
}
