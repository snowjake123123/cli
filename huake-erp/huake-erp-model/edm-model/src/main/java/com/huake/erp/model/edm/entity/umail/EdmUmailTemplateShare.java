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
 * 邮件营销-模板共享关系 实体类
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ToString
@TableName("edm_umail_template_share")
@ApiModel(value = "EdmUmailTemplateShare", description = "邮件营销-模板共享关系")
public class EdmUmailTemplateShare implements Serializable {

    @Serial
    private static final long serialVersionUID = -8447602389355256550L;

    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("模板ID")
    private Long templateId;

    @ApiModelProperty("共享用户ID")
    private Long userId;
}
