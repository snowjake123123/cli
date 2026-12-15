package com.huake.erp.message.utils;

import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-11
 */
@Slf4j
public class AppMessagePushUtil {

    private static final String BASE_URL = "https://unicloud.jiufire.com/uni-push";
    private static final int TIMEOUT = 10000;

    /**
     * 向指定客户端推送消息
     *
     * @param clientIds 推送目标用户的 client ID
     * @param title     推送标题
     * @param content   推送内容
     * @return 推送是否成功
     */
    public static Boolean sendPush(List<String> clientIds, String title, String content, String mailExtJson) {
        if (clientIds == null || clientIds.isEmpty()) {
            log.warn("clientIds 不能为空");
            return false;
        }

        HttpURLConnection connection = null;
        try {
            URL url = new URL(BASE_URL);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("Accept", "application/json");
            connection.setDoOutput(true);
            connection.setConnectTimeout(TIMEOUT);
            connection.setReadTimeout(TIMEOUT);

            // 写入请求体
            StringBuilder jsonBody = new StringBuilder();
            jsonBody.append("{");
            jsonBody.append("\"pushClientid\": [");

            for (int i = 0; i < clientIds.size(); i++) {
                String clientId = clientIds.get(i);
                jsonBody.append("\"").append(escapeJson(clientId)).append("\"");
                if (i < clientIds.size() - 1) {
                    jsonBody.append(",");
                }
            }

            jsonBody.append("],");
            jsonBody.append("\"title\": \"").append(escapeJson(title)).append("\",");
            jsonBody.append("\"content\": \"").append(escapeJson(content)).append("\",");
            jsonBody.append("\"payload\": ").append(mailExtJson);
            jsonBody.append("}");

            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = jsonBody.toString().getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // 获取响应码
            int responseCode = connection.getResponseCode();
            if (responseCode >= 200 && responseCode < 300) {
                // 可选：读取响应内容用于日志
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        response.append(line);
                    }
                    log.info("推送成功，响应: {}", response);
                }
                return true;
            } else {
                // 读取错误流
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(connection.getErrorStream(), StandardCharsets.UTF_8))) {
                    StringBuilder error = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        error.append(line);
                    }
                    log.error("HTTP 错误 {}, 相应：{}", responseCode, error);
                }
                return false;
            }

        } catch (IOException e) {
            log.error("推送请求发生异常: {}", e.getMessage());
            e.printStackTrace();
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }

    }

    private static String escapeJson(String input) {
        return input.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                .replace("/", "\\/");
    }

}
