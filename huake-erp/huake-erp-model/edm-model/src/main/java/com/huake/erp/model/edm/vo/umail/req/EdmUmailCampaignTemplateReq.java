package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 活动模板请求
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignTemplateReq", description = "活动模板请求")
public class EdmUmailCampaignTemplateReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 6668223064830458628L;

    @ApiModelProperty("活动模板ID")
    private Long id;

    @ApiModelProperty("来源模板ID")
    private Long templateId;

    @ApiModelProperty("模板名称")
    private String name;

    @ApiModelProperty("邮件主题")
    private String subject;

    @ApiModelProperty("发件人昵称")
    private String senderName;

    @ApiModelProperty("回复地址")
    private String replyAddress;

    @ApiModelProperty("邮件内容")
    private String content;

    @ApiModelProperty("AB发送比例（百分比）")
    private Integer abSendRatio;

    @Valid
    @ApiModelProperty("模板变量列表")
    private List<EdmUmailCampaignVariableReq> variables;

    @ApiModelProperty("模板附件（正文图片）")
    private BizFileReq fileReq;
}
