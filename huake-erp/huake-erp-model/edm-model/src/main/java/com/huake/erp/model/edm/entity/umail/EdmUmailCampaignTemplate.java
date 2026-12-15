package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * 邮件营销-活动关联模板 实体类
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ToString
@TableName("edm_umail_campaign_template")
@ApiModel(value = "EdmUmailCampaignTemplate", description = "邮件营销-活动关联模板")
public class EdmUmailCampaignTemplate implements Serializable {

    @Serial
    private static final long serialVersionUID = -6771090131381751587L;

    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("活动ID")
    private Long campaignId;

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

    @ApiModelProperty("模板类型：1促销活动 2新品发布 3节日祝福 4客户关怀 5产品介绍")
    private Integer type;

    @ApiModelProperty("模板内容")
    private String content;

    @ApiModelProperty("AB发送比例（百分比）")
    private Integer abSendRatio;

    @ApiModelProperty("智能优选状态：0参与中 1已淘汰")
    private Integer optimizeStatus;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @TableLogic
    private Integer deleteFlag = 0;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
