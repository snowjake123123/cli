package com.huake.erp.wecom.controller;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.wecom.service.WecomIntegrationService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * 企业微信主动调用的公开回调接口，不使用ERP登录态。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@RestController
@IgnoreAuth
@RequestMapping("open/wecom")
@Api(tags = "企业微信公开回调")
public class WecomCallbackController {

    /**
     * 敏感信息授权和ERP身份绑定成功页。
     */
    private static final String SENSITIVE_INFO_BIND_SUCCESS_PAGE =
            "static/open/wecom/sensitive-info-bind-success.html";
    /**
     * 敏感信息授权或ERP身份绑定失败页。
     */
    private static final String SENSITIVE_INFO_BIND_FAILURE_PAGE =
            "static/open/wecom/sensitive-info-bind-failure.html";

    @Resource
    private WecomIntegrationService wecomIntegrationService;

    /**
     * 企微后台保存回调地址时调用，必须原样返回解密后的echostr。
     */
    @GetMapping(value = "callback/{callbackKey}", produces = MediaType.TEXT_PLAIN_VALUE)
    @ApiOperation("验证企微回调地址")
    public String verifyCallback(@PathVariable("callbackKey") String callbackKey,
                                 @RequestParam("msg_signature") String signature,
                                 @RequestParam("timestamp") String timestamp,
                                 @RequestParam("nonce") String nonce,
                                 @RequestParam("echostr") String echoStr) {
        return wecomIntegrationService.handleCallbackVerification(callbackKey, signature, timestamp, nonce, echoStr);
    }

    /**
     * 事件仅快速验签、去重与入库，后续同步由异步任务执行。
     */
    @PostMapping(value = "callback/{callbackKey}",
            consumes = {MediaType.APPLICATION_XML_VALUE, MediaType.TEXT_XML_VALUE},
            produces = MediaType.TEXT_PLAIN_VALUE)
    @ApiOperation("接收企微回调事件")
    public String receiveCallback(@PathVariable("callbackKey") String callbackKey,
                                  @RequestParam("msg_signature") String signature,
                                  @RequestParam("timestamp") String timestamp,
                                  @RequestParam("nonce") String nonce,
                                  @RequestBody String encryptedXml) {
        wecomIntegrationService.handleCallbackEvent(callbackKey, signature, timestamp, nonce, encryptedXml);
        return "success";
    }

    /**
     * 敏感信息授权公开扫码入口（企微客户端打开）。
     *
     * <p>该接口不是企业微信扫码登录回调。二维码内容是久火公开入口，
     * 本接口校验短期会话后跳转到企业微信原生敏感信息授权页。</p>
     */
    @GetMapping("sensitive-info/scan/callback/{authSessionId}")
    @ApiOperation("敏感信息授权公开扫码入口")
    public ResponseEntity<org.springframework.core.io.Resource> sensitiveInfoScanCallback(
            @PathVariable("authSessionId") String authSessionId,
            @RequestParam(value = "state", required = false) String state) {
        try {
            if (state == null) {
                throw new ServiceException(ResultCode.PARAM_MISS);
            }
            String authorizeUrl = wecomIntegrationService.consumeSensitiveInfoEntry(authSessionId, state);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .header(HttpHeaders.LOCATION, authorizeUrl)
                    .build();
        } catch (Exception exception) {
            log.error("企微敏感信息授权扫码入口处理失败，authSessionId = {}", authSessionId, exception);
            return failureHtmlPage(exception);
        }
    }

    /**
     * 敏感信息 OAuth 完成回调（企微自动调用，勿手工发送）。
     *
     * <p>回调完成后直接返回移动端HTML结果页，避免向员工展示JSON响应或内部异常信息。</p>
     */
    @GetMapping(value = "sensitive-info/callback/{authSessionId}", produces = MediaType.TEXT_HTML_VALUE)
    @ApiOperation("敏感信息 OAuth 完成回调（企微自动调用，勿手工发送）")
    public ResponseEntity<org.springframework.core.io.Resource> sensitiveInfoCallback(
            @PathVariable("authSessionId") String authSessionId,
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "state", required = false) String state) {
        try {
            wecomIntegrationService.consumeSensitiveInfoAuthCallback(authSessionId, code, state);
            return htmlPage(SENSITIVE_INFO_BIND_SUCCESS_PAGE);
        } catch (Exception exception) {
            log.error("企微敏感信息授权及ERP身份绑定失败，authSessionId = {}", authSessionId, exception);
            return failureHtmlPage(exception);
        }
    }

    /**
     * 返回禁止缓存的静态HTML结果页。
     */
    private ResponseEntity<org.springframework.core.io.Resource> htmlPage(String classpath) {
        ClassPathResource page = new ClassPathResource(classpath);
        return htmlPage(page);
    }

    /**
     * 渲染公开回调失败页。页面只展示通用重试提示，具体错误信息仅记录服务端日志。
     */
    private ResponseEntity<org.springframework.core.io.Resource> failureHtmlPage(Exception exception) {
        try (InputStream inputStream = new ClassPathResource(SENSITIVE_INFO_BIND_FAILURE_PAGE).getInputStream()) {
            String html = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("{{ERROR_CODE}}", "")
                    .replace("{{ERROR_MESSAGE}}", "");
            return htmlPage(new ByteArrayResource(html.getBytes(StandardCharsets.UTF_8)));
        } catch (IOException ioException) {
            log.error("加载企微敏感信息授权失败HTML页面失败", ioException);
            String fallbackHtml = "<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"UTF-8\">"
                    + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                    + "<title>绑定失败</title></head><body><h2>绑定失败</h2>"
                    + "<p>本次绑定未能完成，请稍后重新发起绑定</p></body></html>";
            return htmlPage(new ByteArrayResource(fallbackHtml.getBytes(StandardCharsets.UTF_8)));
        }
    }

    /**
     * 返回禁止缓存的HTML响应。
     */
    private ResponseEntity<org.springframework.core.io.Resource> htmlPage(
            org.springframework.core.io.Resource page) {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noStore().mustRevalidate())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .header(HttpHeaders.EXPIRES, "0")
                .header("X-Content-Type-Options", "nosniff")
                .body(page);
    }
}
