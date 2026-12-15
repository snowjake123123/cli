package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 考勤记录分页请求。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("考勤记录分页请求")
public class HrAttRecordPageReqVo extends PageVO {
    /**
     * 查询起始业务日期，上海时区，包含当天。
     */
    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;
    /**
     * 查询结束业务日期，上海时区，包含当天。
     */
    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;
    /**
     * 姓名漏斗选中的员工档案ID，空桶使用-99。
     */
    @ApiModelProperty("姓名筛选员工ID集合，对应姓名漏斗id，空值为-99")
    private List<Long> employeeIds;
    /**
     * 部门漏斗选中的日结果部门ID，空桶使用-99。
     */
    @ApiModelProperty("部门ID集合，对应部门漏斗id，空值为-99")
    private List<Long> deptIds;
    /**
     * 已选日结果综合状态，-99代表空值，用于列表筛选及按条件导出。
     */
    @ApiModelProperty("综合状态，-99代表空值")
    private List<Integer> dayStatuses;
    /**
     * 已选结果来源，仅用于主分页、不参与漏斗候选过滤。
     */
    @ApiModelProperty("数据来源")
    private List<Integer> sources;

    /**
     * 员工档案权限是否全部可见，必须由服务端覆盖。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Boolean hasAllPermission;

    /**
     * 员工档案授权部门集合，以当前任职部门判断权限。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Set<Long> permissionDeptIds;

    /**
     * 员工档案授权员工ID集合，不是组织用户ID。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Set<Long> permissionEmployeeIds;

    /**
     * 当前语言的空值文案，仅用于漏斗空桶搜索，由服务端设置。
     */
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String nullFunnelLabel;
}
