package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 营销活动基本信息请求
 *
 * @author 杨海生
 * @since 2026-03-31
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignBasicInfoReq", description = "营销活动基本信息请求")
public class EdmUmailCampaignBasicInfoReq implements Serializable {

    @Serial
    private static final long serialVersionUID = -6439713662320233181L;

    @ApiModelProperty(value = "活动名称", required = true)
    private String name;

    @ApiModelProperty("AB测试启用：0否1是")
    private Integer abEnabled;

    @ApiModelProperty("收件人类型：1客群 2自定义")
    private Integer recipientType;

    @ApiModelProperty("客群ID列表")
    private List<Long> groupIds;

    @ApiModelProperty("筛选条件（JSON格式）")
    private String filter;

    @ApiModelProperty("自定义收件人")
    private EdmUmailCampaignRecipientSaveVo customRecipients;

    @ApiModelProperty(value = "自定义收件人", hidden = true)
    private List<EdmUmailCampaignRecipientReq> campaignRecipientReqs;
}
