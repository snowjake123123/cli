package com.huake.erp.mail.parse;

import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.mail.vo.MailAllFieldVo;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;

@Slf4j
public class PyParserTest {

    private static final String dirPath = "F:\\eml2";

    private static final String url = "http://127.0.0.1:8002/parse-email";

    @Test
    public void parserEmail() {
        OkHttpClient client = new OkHttpClient();
        // 假设有多个 eml 文件
        File dir = new File(dirPath);
        if (!dir.exists() || !dir.isDirectory()) {
            throw new IllegalArgumentException("目录不存在: " + dirPath);
        }

        File[] files = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".eml"));
        if (files == null || files.length == 0) {
            throw new IllegalArgumentException("目录中没有找到 .eml 文件");
        }
        Arrays.stream(files).parallel().forEach(file -> {
            try {
                doParse(file, client);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
        log.warn("{} 个文件解析完成", files.length);
    }


    private static void doParse(File file, OkHttpClient client) throws IOException {
        MultipartBody.Builder builder = new MultipartBody.Builder().setType(MultipartBody.FORM);
        builder.addFormDataPart("file", file.getName(),
                RequestBody.create(file, MediaType.parse("application/octet-stream")));

        RequestBody requestBody = builder.build();

        Request request = new Request.Builder()
                .url(url)
                .post(requestBody)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Unexpected code " + response);
            }
            String json = response.body().string();
            log.info("批量解析结果 JSON: " + file.getName());
            EmailResponse emailResponse = JSONObject.parseObject(json, EmailResponse.class);
            log.info("解析结果: {}", emailResponse);
            MailAllFieldVo allFieldVo = EmailResponseConverter.convert(emailResponse);
            log.info("转换结果: {}", allFieldVo);
        }
    }

}
