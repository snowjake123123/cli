package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈规则适用范围项
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkRuleScopeVo", description = "面谈规则适用范围项")
public class HrTalkRuleScopeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "范围类型不能为空")
    @ApiModelProperty("范围类型: 1 部门 2 岗位 3 员工")
    private Integer scopeType;

    @NotNull(message = "范围id不能为空")
    @ApiModelProperty("部门/岗位id或员工档案id")
    private Long scopeId;

    @ApiModelProperty("名称冗余")
    private String scopeName;

    @ApiModelProperty("对象状态: 0 正常 1 已禁用 2 已删除(R-13 查看态标记,保存请求可不传;员工类型恒为 0)")
    private Integer status;
}
