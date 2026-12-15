package com.huake.erp.model.edm.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 邮件营销活动客群表(EdmEmailCampaignCustomer)实体类
 *
 * @author makejava
 * @since 2024-07-03 18:25:05
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "edm_email_campaign_customer")
@ApiModel(value = "EdmEmailCampaignCustomer", description = "邮件营销活动客群表-实体类")
public class EdmEmailCampaignCustomer extends BaseModel {
    private static final long serialVersionUID = 981608942240649126L;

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
     * 客群ID
     */
    @ApiModelProperty("客群ID")
    private Long groupId;

}

