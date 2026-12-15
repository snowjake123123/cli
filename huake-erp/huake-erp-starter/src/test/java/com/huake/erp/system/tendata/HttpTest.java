package com.huake.erp.system.tendata;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.junit.Test;

import java.io.IOException;

/**
 * @author heyangyang
 * @since 2025-11-04
 */


@Slf4j
public class HttpTest{

    @Test
    public void test() throws IOException {
//        OkHttpClient client = new OkHttpClient().newBuilder()
//                .build();
//        MediaType mediaType = MediaType.parse("application/json");
//        RequestBody body = RequestBody.create(mediaType, "{\r\n    \"pageNo\": 1,\r\n    \"pageSize\": 100,\r\n    \"catalog\": \"imports\",\r\n    \"startDate\": \"2023-01-29\",\r\n    \"endDate\": \"2025-11-01\",\r\n    \"productDesc\": \"product\"\r\n}");
//        Request request = new Request.Builder()
//                .url("https://open-api.tendata.cn/v2/trade")
//                .method("POST", body)
//                .addHeader("Authorization", "Bearer eyJhbGciOiJIUzI1NiJ9.eyJqdGkiOiJ0ZW5kYXRhIiwiaWF0IjoxNzEwNDA4NDc4LCJzdWIiOiJ0ZW5kYXRhIiwic2VjcmV0IjoiMTIzMTIzMTMxIiwidXNlcklkIjozMTA3OCwiZXhwIjoxNzEwNTA4NDc4fQ.yTkXthk6D1KkAUQMet65ooAZY9X_9AZbneIAdfIuvmU")
//                .addHeader("User-Agent", "")
//                .addHeader("Content-Type", "application/json")
//                .build();
//        Response response = client.newCall(request).execute();
//        log.info("{}", JSON.toJSONString(response.body()));



        OkHttpClient client = new OkHttpClient().newBuilder()
                .build();
        MediaType mediaType = MediaType.parse("application/json");
        RequestBody body = RequestBody.create(mediaType, "{\r\n    \"pageNo\": 1,\r\n    \"pageSize\": 10,\r\n    \"catalog\": \"imports\",\r\n    \"startDate\": \"2024-01-29\",\r\n    \"endDate\": \"2025-05-24\",\r\n    \"exporter\": \"pro\"\r\n}");
        Request request = new Request.Builder()
                .url("https://open-api.tendata.cn/v2/trade")
                .method("POST", body)
                .addHeader("Authorization", "Bearer eyJhbGciOiJIUzI1NiJ9.eyJqdGkiOiJ0ZW5kYXRhIiwiaWF0IjoxNzEwNDA4NDc4LCJzdWIiOiJ0ZW5kYXRhIiwic2VjcmV0IjoiMTIzMTIzMTMxIiwidXNlcklkIjozMTA3OCwiZXhwIjoxNzEwNTA4NDc4fQ.yTkXthk6D1KkAUQMet65ooAZY9X_9AZbneIAdfIuvmU")
                .addHeader("User-Agent", "")
                .addHeader("Content-Type", "application/json")
                .build();
        Response response = client.newCall(request).execute();
        if (response.body() != null) {
            String responseBody = response.body().string();

            // 方法1: 直接输出原始响应
            log.info("原始响应数据: {}", responseBody);

            // 方法2: 使用Gson解析为对象
            Gson gson = new Gson();
            ApiResponse apiResponse = gson.fromJson(responseBody, ApiResponse.class);

            // 方法3: 手动构建响应对象（包含HTTP状态信息）
            ApiResponse apiResponse1 = buildCompleteResponse(response, apiResponse);
            log.info("完整响应数据: {}", apiResponse1);
        }


    }

    private ApiResponse buildCompleteResponse(Response httpResponse, ApiResponse apiResponse) {
        // 创建包含HTTP信息的完整响应
        JsonObject fullResponse = new JsonObject();
        fullResponse.addProperty("httpStatus", httpResponse.code());
        fullResponse.addProperty("httpMessage", httpResponse.message());
        fullResponse.add("apiResponse", new Gson().toJsonTree(apiResponse));

        log.info("完整响应信息: {}", fullResponse.toString());
        return apiResponse;
    }

}
