package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 员工所属部门项（多部门员工所属部门选择数据，GGXM-2771 重构 B12）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrEmployeeDeptVo", description = "员工所属部门项")
public class HrEmployeeDeptVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("是否主岗部门: 1 是")
    private Integer isMain;
}
