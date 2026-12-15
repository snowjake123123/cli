package com.huake.erp.form.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自定义表单基础设置返回对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FormBasicSettingRespVo", description = "基础设置")
public class BasicSetting implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("表单名称")
    private String formName;

    @ApiModelProperty("表单描述")
    private String description;

    @ApiModelProperty("谁可发起")
    private ScopeSettingDetailRespVo starterScope;

    @ApiModelProperty("谁可维护")
    private ScopeSettingDetailRespVo maintainerScope;

    @ApiModelProperty("是否需要审批")
    private Integer isApproval;
}
