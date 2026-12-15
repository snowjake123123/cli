package com.huake.erp.edm.client.umail;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * UMail API HTTP客户端
 *
 * @author lwk
 * @since 2025-03-16
 */
@Slf4j
@Component
public class EdmUmailHttpClient {

    @Value("${umail.username:}")
    private String username;

    @Value("${umail.password:}")
    private String password;

    @Value("${umail.timeout:30000}")
    private int timeout;

    /**
     * 发送GET请求
     *
     * @param path   接口路径
     * @param params 参数
     * @return 响应字符串
     */
    public String get(String path, Map<String, Object> params) {
        return request("GET", path, params);
    }

    /**
     * 发送POST请求
     *
     * @param path   接口路径
     * @param params 参数
     * @return 响应字符串
     */
    public String post(String path, Map<String, Object> params) {
        return request("POST", path, params);
    }

    /**
     * 发送multipart/form-data POST请求
     *
     * @param url           接口路径
     * @param params        表单参数
     * @param fileParamName 文件字段名
     * @param file          上传文件
     * @return 响应字符串
     */
    public String postMultipart(String url, Map<String, Object> params, String fileParamName, File file) {
        log.info("UMail API上传请求: {} POST", url);
        log.info("请求参数(XML): {}", params);
        try {
            HttpRequest request = HttpRequest.post(url)
                    .timeout(timeout)
                    .auth(HttpUtil.buildBasicAuth(username, password, StandardCharsets.UTF_8));
            if (params != null && !params.isEmpty()) {
                request.form(params);
            }
            request.form(fileParamName, file);
            HttpResponse response = request.execute();
            String body = response.body();
            log.debug("响应结果: {}", body);
            if (response.getStatus() != 200) {
                log.error("UMail API上传失败, HTTP状态码: {}", response.getStatus());
                throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
            }
            return body;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("UMail API上传异常", e);
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_CONNECT_FAILED);
        }
    }

    /**
     * 发送请求
     *
     * @param method 请求方法
     * @param url    接口路径
     * @param params 参数
     * @return 响应字符串
     */
    private String request(String method, String url, Map<String, Object> params) {
        log.debug("UMail API请求: {} {}", url, method);
        log.debug("请求参数(XML): {}", params);
        try {
            HttpRequest request;
            if ("GET".equalsIgnoreCase(method)) {
                request = HttpRequest.get(url).form(params).timeout(timeout).auth(HttpUtil.buildBasicAuth(username, password, StandardCharsets.UTF_8));
            } else {
                request = HttpRequest.post(url).form(params).timeout(timeout).auth(HttpUtil.buildBasicAuth(username, password, StandardCharsets.UTF_8));
            }
            log.debug("请求路径: {}", request.getUrl());
            HttpResponse response = request.execute();
            String body = response.body();
            log.debug("响应结果: {}", body);
            if (response.getStatus() != 200) {
                log.error("UMail API请求失败, HTTP状态码: {},详细处理原因：{}", response.getStatus(), body);
                throw new ServiceException(EdmUmailErrorCode.UMAIL_API_RESPONSE_ERROR);
            }
            return body;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("UMail API请求异常", e);
            throw new ServiceException(EdmUmailErrorCode.UMAIL_API_CONNECT_FAILED);
        }
    }
}
