package com.huake.erp.form.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 新增申请-表单下拉树子节点
 *
 * @author 杨海生
 * @since 2026-03-25
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormSelectNodeRespVo", description = "新增申请-表单下拉树子节点")
public class SysCustomFormSelectNodeRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("父分类ID")
    private Long parentId;

    @ApiModelProperty("表单历史版本ID")
    private Long id;

    @ApiModelProperty("表单名称")
    private String name;
}
