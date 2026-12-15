package com.huake.erp.model.edm.entity;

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
 * 邮件营销模板标签信息表(EdmMailTemplateTag)实体类
 *
 * @author xiaokang
 * @since 2024-07-04 17:31:03
 */
@Setter
@Getter
@ToString
@TableName(value = "edm_mail_template_tag")
@ApiModel(value = "EdmMailTemplateTag", description = "邮件营销模板标签")
public class EdmMailTemplateTag implements Serializable {

    @Serial
    private static final long serialVersionUID = 611117540159618305L;

    @ApiModelProperty("id")
    @TableId
    private Long id;
    /**
     * 模板id
     */
    @ApiModelProperty("模板id")
    private Long templateId;
    /**
     * 标签id
     */
    @ApiModelProperty("标签id")
    private Long tagId;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

}

