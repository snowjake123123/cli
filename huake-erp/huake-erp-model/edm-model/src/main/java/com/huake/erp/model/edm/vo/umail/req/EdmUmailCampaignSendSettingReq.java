package com.huake.erp.model.edm.vo.umail.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 营销活动发送设置请求
 *
 * @author 杨海生
 * @since 2026-03-31
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignSendSettingReq", description = "营销活动发送设置请求")
public class EdmUmailCampaignSendSettingReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 7965940534407652602L;

    @ApiModelProperty("域名类型：1系统域名 2自定义域名")
    private Integer domainType;

    @ApiModelProperty("域名范围：1所有域名 2指定域名")
    private Integer domainScope;

    @ApiModelProperty("账号范围：1所有账号 2指定账号")
    private Integer accountScope;

    @ApiModelProperty("指定域名ID列表（域名范围为指定域名时）")
    private List<Long> domainIds;

    @ApiModelProperty("发件账号ID列表（账号范围为指定账号时）")
    private List<Long> accountIds;

    @ApiModelProperty("发送时间类型：1立即，2定时，3延迟")
    private Integer sendTimeType = 1;

    @ApiModelProperty("发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date sendTime;

    @ApiModelProperty("延迟分钟数")
    private Integer delayPeriod;

    @ApiModelProperty("收件时区")
    private String recipientTimeZone;

    @ApiModelProperty("智能优选开关：0否1是")
    private Integer smartOptimizeEnabled;

    @ApiModelProperty("智能优选每隔N封评估一次")
    private Integer smartEvaluateCount;

    @ApiModelProperty("智能优选最终保留模板数")
    private Integer smartKeepTemplateCount;

    @ApiModelProperty("跟踪类型：0不跟踪，1跟踪打开，2跟踪打开+点击")
    private Integer traceType = 1;

    @ApiModelProperty("发送速度（每小时）")
    private Integer sendSpeed;

    @ApiModelProperty("退信重试：0否1是")
    private Integer tryResend;
}
