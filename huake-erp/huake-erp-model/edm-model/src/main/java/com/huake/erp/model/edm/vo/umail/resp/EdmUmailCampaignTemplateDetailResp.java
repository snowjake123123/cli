package com.huake.erp.model.edm.vo.umail.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 活动模板邮件详情响应（查看页面点击邮件主题弹窗）
 *
 * @author 杨海生
 * @since 2026-03-27
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignTemplateDetailResp", description = "活动模板邮件详情响应")
public class EdmUmailCampaignTemplateDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 2435890176543218760L;

    @ApiModelProperty("邮件主题")
    private String subject;

    @ApiModelProperty("模板名称")
    private String name;

    @ApiModelProperty("发件人昵称")
    private String senderName;

    @ApiModelProperty("回复地址")
    private String replyAddress;

    @ApiModelProperty("发送比例（百分比）")
    private Integer abSendRatio;

    @ApiModelProperty("邮件正文（HTML）")
    private String content;

    @ApiModelProperty("发送数")
    private Integer sendCount;

    @ApiModelProperty("送达数")
    private Integer successCount;

    @ApiModelProperty("打开数")
    private Integer openCount;

    @ApiModelProperty("点击数")
    private Integer clickCount;

    @ApiModelProperty("退订数")
    private Integer unsubCount;
}
