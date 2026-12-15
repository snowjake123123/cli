package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 企微自建应用接入进度响应。
 *
 * @author sunxk
 * @since 2026-08-18
 */
@Data
public class CorpAppOnboardingProgressRespVo {

    /**
     * 当前接入步骤：PREPARE_DOMAIN、CONFIGURE_WECOM_DOMAIN_AND_IP、SHOW_CALLBACK_CONFIG、COMPLETED。
     */
    @ApiModelProperty("当前接入步骤：PREPARE_DOMAIN、CONFIGURE_WECOM_DOMAIN_AND_IP、SHOW_CALLBACK_CONFIG、COMPLETED")
    private String currentStep;

    /**
     * 当前ERP组织的域名验证草稿或已关联验证记录摘要。
     */
    @ApiModelProperty("可信域名验证记录摘要")
    private DomainVerificationRespVo domainVerification;

    /**
     * 企微应用配置ID；尚未创建时为空。
     */
    @ApiModelProperty("企微应用配置ID")
    private Long corpAppId;

    /**
     * ERP组织与企微组织绑定ID；尚未创建时为空。
     */
    @ApiModelProperty("ERP组织与企微组织绑定ID")
    private Long orgBindId;

    /**
     * 已启用的企微可信域名。
     */
    @ApiModelProperty("已启用的企微可信域名")
    private String trustedDomain;

    /**
     * 企微回调状态。
     */
    @ApiModelProperty("回调状态：0未配置、1待验证、2已验证、3验证失败")
    private Integer callbackStatus;

    /**
     * ERP组织与企微组织绑定状态。
     */
    @ApiModelProperty("绑定状态：0待激活、1已绑定、2连接异常、3已解绑")
    private Integer bindStatus;
}
