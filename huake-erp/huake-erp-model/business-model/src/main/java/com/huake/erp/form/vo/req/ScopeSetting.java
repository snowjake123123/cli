package com.huake.erp.form.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 自定义表单权限范围请求对象
 *
 * @author 杨海生
 * @since 2026-03-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FormScopeSettingReqVo", description = "权限范围")
public class ScopeSetting implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("类型 ALL|USER|DEPT|ROLE")
    private String type;

    @ApiModelProperty("用户ID列表")
    private List<Long> userIds;

    @ApiModelProperty("部门ID列表")
    private List<Long> deptIds;

    @ApiModelProperty("角色ID列表")
    private List<Long> roleIds;

}
