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
 * 我的表单申请左侧分类树形结构对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormApplyTreeRespVo", description = "我的申请左侧树")
public class SysCustomFormApplyTreeRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("一级节点类型 RECENT|CATALOG")
    private String type;

    @ApiModelProperty("分类ID")
    private Long catalogId;

    @ApiModelProperty("分类名称")
    private String catalogName;

    @ApiModelProperty("表单列表")
    private List<SysCustomFormApplyFormNodeRespVo> children;
}
