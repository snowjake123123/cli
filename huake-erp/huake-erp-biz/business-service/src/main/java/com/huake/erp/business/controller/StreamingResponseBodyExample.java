package com.huake.erp.business.controller;

import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;

public class StreamingResponseBodyExample implements StreamingResponseBody {

    private final File newfile;

    public StreamingResponseBodyExample(File newfile) {
        this.newfile = newfile;
    }

    @Override
    public void writeTo(OutputStream outputStream) throws IOException {
        FileInputStream fileInputStream = new FileInputStream(newfile);
        try {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = fileInputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
        } finally {
            fileInputStream.close();
        }
    }
}
