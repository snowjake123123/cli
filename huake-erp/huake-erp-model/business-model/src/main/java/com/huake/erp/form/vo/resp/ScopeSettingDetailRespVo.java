package com.huake.erp.form.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 自定义表单权限范围详情返回对象
 *
 * @author 杨海生
 * @since 2026-03-16
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "FormScopeSettingDetailRespVo", description = "权限范围详情")
public class ScopeSettingDetailRespVo extends ScopeSetting {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("用户名称列表")
    private List<String> userNames;

    @ApiModelProperty("部门名称列表")
    private List<String> deptNames;

    @ApiModelProperty("角色名称列表")
    private List<String> roleNames;
}
