package com.huake.erp.model.edm.vo.umail.resp;

import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignVariableConfig;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 活动模板响应
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignTemplateResp", description = "活动模板响应")
public class EdmUmailCampaignTemplateResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 5760533791728958787L;

    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("模板ID")
    private Long templateId;

    @ApiModelProperty("模板名称")
    private String name;

    @ApiModelProperty("模板主题")
    private String subject;

    @ApiModelProperty("发件人昵称")
    private String senderName;

    @ApiModelProperty("回复地址")
    private String replyAddress;

    @ApiModelProperty("模板类型")
    private Integer type;

    @ApiModelProperty("模板内容")
    private String content;

    @ApiModelProperty("变量配置列表，仅未完成态返回")
    private List<EdmUmailCampaignVariableConfig> variables;
}
