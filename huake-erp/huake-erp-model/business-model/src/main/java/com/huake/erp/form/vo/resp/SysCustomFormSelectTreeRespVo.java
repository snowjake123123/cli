package com.huake.erp.form.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 新增申请-表单下拉树分类节点
 *
 * @author 杨海生
 * @since 2026-03-25
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormSelectTreeRespVo", description = "新增申请-表单下拉树分类节点")
public class SysCustomFormSelectTreeRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("分类ID")
    private Long id;

    @ApiModelProperty("分类名称")
    private String name;

    @ApiModelProperty("该分类下的表单列表")
    private List<SysCustomFormSelectNodeRespVo> children;
}
