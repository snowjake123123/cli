package com.huake.erp.form.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 我的申请左侧树表单节点
 *
 * @author 杨海生
 * @since 2026-03-14
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysCustomFormApplyFormNodeRespVo", description = "我的申请左侧树表单节点")
public class SysCustomFormApplyFormNodeRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("分类展示ID,雪花算法，例如12348122222")
    private Long id;

    @ApiModelProperty("表单历史版本ID")
    private Long formId;

    @ApiModelProperty("表单名称")
    private String formName;

    @ApiModelProperty("表单状态")
    private Integer formStatus;
}
