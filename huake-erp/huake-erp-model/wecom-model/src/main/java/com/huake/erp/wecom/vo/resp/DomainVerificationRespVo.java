package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 企业微信DomainVerificationRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class DomainVerificationRespVo {
    /**
     * 域名验证记录主键。
     */
    @ApiModelProperty("域名验证记录ID")
    private Long verificationId;
    /**
     * 企微应用配置主键。
     */
    @ApiModelProperty("企微应用配置ID")
    private Long corpAppId;
    /**
     * ERP组织ID。
     */
    @ApiModelProperty("ERP组织ID")
    private Long orgId;
    /**
     * 标准化后的可信域名。
     */
    @ApiModelProperty("企微可信域名")
    private String trustedDomain;
    /**
     * 企业微信下发的验证文件名。
     */
    @ApiModelProperty("企微验证文件名")
    private String fileName;
    /**
     * 验证文件SHA-256摘要。
     */
    @ApiModelProperty("验证文件SHA-256摘要")
    private String contentSha256;
    /**
     * 验证状态：0待验证、1已启用、2已停用、3验证失败。
     */
    @ApiModelProperty("验证状态：0待验证、1已启用、2已停用、3验证失败")
    private Integer verifyStatus;
    /**
     * 最近一次检测时间。
     */
    @ApiModelProperty("最近一次检测时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lastVerifyTime;
    /**
     * 最近一次通用检测结果说明。
     */
    @ApiModelProperty("最近一次检测结果说明")
    private String lastVerifyMessage;
    /**
     * 客户DNS需要配置的CNAME目标。
     */
    @ApiModelProperty("久火ERP网关CNAME目标")
    private String cnameTarget;
    /**
     * 企业微信后台需要配置的企业可信IP提示。
     */
    @ApiModelProperty("企业微信企业可信IP提示")
    private String trustedIpHint;
    /**
     * 企微后台要求可以直接访问的根目录验证地址。
     */
    @ApiModelProperty("可信域名根目录验证地址")
    private String verificationUrl;
    /**
     * 域名启用后生成企微OAuth和回调地址的基础地址。
     */
    @ApiModelProperty("域名启用后的企微公网基础地址")
    private String publicBaseUrl;
    /**
     * 记录创建时间。
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
