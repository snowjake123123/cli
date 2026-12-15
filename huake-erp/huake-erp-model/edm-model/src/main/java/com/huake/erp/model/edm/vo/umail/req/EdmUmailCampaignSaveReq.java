package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件营销活动保存请求
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignSaveReq", description = "邮件营销活动保存请求")
public class EdmUmailCampaignSaveReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 5975429761366224780L;

    @ApiModelProperty("活动ID（更新时必填）")
    private Long id;

    @ApiModelProperty("是否草稿：1是 0否，默认1")
    private Integer draft;

    @ApiModelProperty("操作类型：1保存并关闭 2下一步 3发送")
    private Integer operationType;

    @Valid
    @ApiModelProperty("基本信息")
    private EdmUmailCampaignBasicInfoReq basicInfo;

    @Valid
    @ApiModelProperty("内容编辑")
    private EdmUmailCampaignContentEditReq contentEdit;

    @Valid
    @ApiModelProperty("发送设置")
    private EdmUmailCampaignSendSettingReq sendSetting;
}
