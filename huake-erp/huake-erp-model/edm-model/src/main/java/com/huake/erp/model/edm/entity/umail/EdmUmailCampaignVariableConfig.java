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
 * 邮件营销-活动关联变量 实体类
 *
 * @author 杨海生
 * @since 2026-03-23
 */
@Setter
@Getter
@ToString
@TableName("edm_umail_campaign_variable_config")
@ApiModel(value = "EdmUmailCampaignVariableConfig", description = "邮件营销-活动关联变量")
public class EdmUmailCampaignVariableConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 5251263170008747496L;

    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("模板ID")
    private Long templateId;

    @ApiModelProperty("变量名称")
    private String name;

    @ApiModelProperty("变量code")
    private String code;

    @ApiModelProperty("变量类型：0主题 1内容")
    private Integer type;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableLogic
    private Integer deleteFlag = 0;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
