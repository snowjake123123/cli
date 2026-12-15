package com.huake.erp.wecom.controller;

import com.huake.erp.log.annotation.LogIgnore;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wecom.service.WecomDomainVerificationService;
import com.huake.erp.wecom.vo.req.DomainVerificationActivateReqVo;
import com.huake.erp.wecom.vo.req.DomainVerificationListReqVo;
import com.huake.erp.wecom.vo.req.OnboardingDomainVerificationVerifyReqVo;
import com.huake.erp.wecom.vo.resp.DomainVerificationRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 企微可信域名验证文件管理与公开访问接口。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@RestController
@Api(tags = "企业微信可信域名")
public class WecomDomainVerificationController {

    @Resource
    private WecomDomainVerificationService domainVerificationService;

    /**
     * 在创建企微应用前上传组织级域名验证文件，不调用企微接口。
     */
    @PostMapping(value = ApiUrlConstant.WE_COM + "domain-verifications/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ApiOperation("上传企微接入域名验证文件")
    @SysLog(value = "上传企微接入域名验证文件", logType = LogEnumType.INSERT)
    public BaseResult<DomainVerificationRespVo> upload(
            @RequestParam("trustedDomain") String trustedDomain,
            @LogIgnore @RequestParam("file") MultipartFile file) {
        return BaseResult.ofSuccess(domainVerificationService.upload(trustedDomain, file));
    }

    /**
     * 检测组织级接入域名根路径的验证文件是否已可由公网HTTPS访问。
     */
    @PostMapping(ApiUrlConstant.WE_COM + "domain-verifications/verify")
    @ApiOperation("检测企微接入域名验证文件")
    @SysLog(value = "检测企微接入域名验证文件", logType = LogEnumType.UPDATE)
    public BaseResult<DomainVerificationRespVo> verify(
            @RequestBody @javax.validation.Valid OnboardingDomainVerificationVerifyReqVo req) {
        return BaseResult.ofSuccess(domainVerificationService.verify(req.getVerificationId()));
    }

    /**
     * 查询当前应用的可信域名验证历史。
     */
    @PostMapping(ApiUrlConstant.WE_COM + "corp-apps/domain-verifications/list")
    @ApiOperation("查询企微可信域名验证记录")
    public BaseResult<List<DomainVerificationRespVo>> list(
            @RequestBody @javax.validation.Valid DomainVerificationListReqVo req) {
        return BaseResult.ofSuccess(domainVerificationService.list(req.getCorpAppId()));
    }

    /**
     * 从客户域名根路径检测验证文件并启用该域名。
     */
    @PostMapping(ApiUrlConstant.WE_COM + "corp-apps/domain-verifications/verify-and-activate")
    @ApiOperation("检测并启用企微可信域名")
    @SysLog(value = "检测并启用企微可信域名", logType = LogEnumType.UPDATE)
    public BaseResult<DomainVerificationRespVo> verifyAndActivate(
            @RequestBody @javax.validation.Valid DomainVerificationActivateReqVo req) {
        return BaseResult.ofSuccess(domainVerificationService.verifyAndActivate(req.getCorpAppId(), req.getVerificationId()));
    }

    /**
     * 企业微信从可信域名根目录读取验证文件，不使用ERP登录态。
     */
    @IgnoreAuth
    @GetMapping(value = "open/wecom/domain-verification/{fileName}", produces = MediaType.TEXT_PLAIN_VALUE)
    @ApiOperation("公开读取企微可信域名验证文件")
    public ResponseEntity<byte[]> publicFile(@PathVariable String fileName, HttpServletRequest request) {
        byte[] content = domainVerificationService.getPublicFile(resolveRequestHost(request), fileName);
        if (content == null) {
            return ResponseEntity.ok()
                    .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                    .cacheControl(CacheControl.noStore().mustRevalidate())
                    .header(HttpHeaders.PRAGMA, "no-cache")
                    .header(HttpHeaders.EXPIRES, "0")
                    .header("X-Content-Type-Options", "nosniff")
                    .body("文件不存在".getBytes(StandardCharsets.UTF_8));
        }
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noStore().mustRevalidate())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .header(HttpHeaders.EXPIRES, "0")
                .header("X-Content-Type-Options", "nosniff")
                .body(content);
    }

    /**
     * 优先读取网关保留的原始Host，并兼容Host中携带端口的本地测试场景。
     */
    private String resolveRequestHost(HttpServletRequest request) {
        String host = request.getHeader(HttpHeaders.HOST);
        if (host == null || host.isBlank()) {
            return request.getServerName();
        }
        String value = host.trim();
        if (value.startsWith("[")) {
            int bracketIndex = value.indexOf(']');
            return bracketIndex > 0 ? value.substring(1, bracketIndex) : value;
        }
        int colonIndex = value.lastIndexOf(':');
        return colonIndex > 0 ? value.substring(0, colonIndex) : value;
    }
}
