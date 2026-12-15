package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件营销-活动发件账号 实体类
 *
 * @author 杨海生
 * @since 2026-03-23
 */
@Setter
@Getter
@ToString
@TableName("edm_umail_campaign_account")
@ApiModel(value = "EdmUmailCampaignAccount", description = "邮件营销-活动发件账号")
public class EdmUmailCampaignAccount implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("活动ID")
    private Long campaignId;

    @ApiModelProperty("发件账号ID")
    private Long accountId;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableLogic
    private Integer deleteFlag = 0;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;
}
