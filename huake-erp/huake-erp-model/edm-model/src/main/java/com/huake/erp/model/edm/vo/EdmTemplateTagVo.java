package com.huake.erp.model.edm.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件营销标签(EdmTag)实体类
 *
 * @author xiaokang
 * @since 2024-07-04 17:05:33
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "EdmTemplateTagVo", description = "邮件营销标签-实体类")
public class EdmTemplateTagVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 575559287318158188L;

    @ApiModelProperty("模板id")
    private Long templateId;

    @ApiModelProperty("标签id")
    private Long tagId;

    @ApiModelProperty("标签名称")
    private String tagName;

    @ApiModelProperty("颜色")
    private String color;

}


