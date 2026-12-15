package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件营销-推荐模板 实体类
 *
 * @author lwk
 * @since 2025-03-21
 */
@Setter
@Getter
@ToString
@TableName("edm_umail_template_build_in")
@ApiModel(value = "EdmUmailTemplateBuildIn", description = "邮件营销-推荐模板")
public class EdmUmailTemplateBuildIn implements Serializable {

    @Serial
    private static final long serialVersionUID = 5841300460668536044L;

    @ApiModelProperty("模板ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("模板名称")
    private String name;

    @ApiModelProperty("模板主题")
    private String subject;

    @ApiModelProperty("模板类型：1促销活动 2新品发布 3节日祝福 4客户关怀 5产品介绍")
    private Integer type;

    @ApiModelProperty("模板内容")
    private String content;

    @ApiModelProperty("描述")
    private String description;
}
