package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-05-20
 */
@Getter
@Setter
public class HrEmployeeFileSelectRespVo extends HrEmployeeFileBase {

    /**
     * 员工状态
     */
    private Integer employeeStatus;

    /**
     * 员工类型
     */
    private Integer employeeType;

    /**
     * 入职日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    /**
     * 试用期
     */
    private String probationPeriod;

    /**
     * 实际转正日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date regularDate;

    /**
     * 部门名称（主部门）
     */
    private Long deptId;

    /**
     * 部门名称（主部门）
     */
    private String deptName;

    /**
     * 岗位名称（主岗位）
     */
    private Long postId;
    /**
     * 岗位名称（主岗位）
     */
    private String postName;

    /**
     * 员工所属部门列表（多部门员工所属部门选择数据，面谈任务使用）
     */
    @ApiModelProperty("员工所属部门列表(多部门,isMain=1为主岗)")
    private List<HrEmployeeDeptVo> depts;

    @ApiModelProperty("司龄")
    private String serviceYears;
}
