package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈跑批-员工范围匹配行（内部载体：员工档案 × 部门岗位行，每部门一行，供范围/主谈人内存匹配，非前端契约）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkEmployeeScopeVo", description = "面谈跑批员工范围匹配行")
public class HrTalkEmployeeScopeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("员工档案id")
    private Long employeeId;

    @ApiModelProperty("员工账号id(未绑定为空)")
    private Long userId;

    @ApiModelProperty("员工姓名")
    private String employeeName;

    @ApiModelProperty("员工状态: 1 试用期 2 已转正 3 已离职 4 退休 5 待岗")
    private Integer employeeStatus;

    @ApiModelProperty("员工类型(HrJobNatureEnum)")
    private Integer employeeType;

    @ApiModelProperty("部门id(该行所属部门)")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("是否主岗: 1 是")
    private Integer isMain;

    /**
     * 员工绑定用户的直属主管账号id（sys_user.immediate_leader）
     */
    @ApiModelProperty("绑定用户的直属主管账号id")
    private Long immediateLeader;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
