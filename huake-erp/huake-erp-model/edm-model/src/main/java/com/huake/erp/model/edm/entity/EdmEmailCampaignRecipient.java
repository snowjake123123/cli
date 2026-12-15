package com.huake.erp.model.edm.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 邮件营销活动收件人表(EdmEmailCampaignRecipient)实体类
 *
 * @author makejava
 * @since 2024-07-03 17:30:18
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "edm_email_campaign_recipient")
@ApiModel(value = "EdmEmailCampaignRecipient", description = "邮件营销活动收件人表-实体类")
public class EdmEmailCampaignRecipient extends BaseModel {
    private static final long serialVersionUID = 392821763433096434L;

    @ApiModelProperty(value = "组织id")
    private Long orgId;
    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    private Long id;
    /**
     * 邮件营销活动ID
     */
    @ApiModelProperty("邮件营销活动ID")
    private Long campaignId;
    /**
     * 收件人邮箱地址
     */
    @ApiModelProperty("收件人邮箱地址")
    private String email;

}