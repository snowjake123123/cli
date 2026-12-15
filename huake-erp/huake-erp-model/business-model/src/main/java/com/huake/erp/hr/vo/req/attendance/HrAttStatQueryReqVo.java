package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * PC 考勤统计统一查询条件。
 *
 * @author sunxk
 * @since 2026-10-12
 */
@Getter
@Setter
@ApiModel("PC考勤统计查询条件")
public class HrAttStatQueryReqVo extends PageVO {

    /**
     * 统计表默认每页 20 条，调用方仍可明确指定其他合法页长。
     */
    public HrAttStatQueryReqVo() {
        setPageSize(20);
    }

    @ApiModelProperty("统计周期：1日 2周 3月")
    private Integer periodType;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("开始业务日期")
    private Date startDate;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("结束业务日期")
    private Date endDate;

    @ApiModelProperty("部门ID")
    private List<Long> deptIds;

    @ApiModelProperty("兼容旧请求；部门统计现返回完整子树，此字段不影响结果")
    private List<Long> expandedDeptIds;

    @ApiModelProperty("组织用户ID列表，对应人员候选接口的userId，不是员工档案employeeId；空列表表示全部可见人员")
    private List<Long> userIds;

    @ApiModelProperty("结果来源")
    private List<Integer> sources;

    @ApiModelProperty("考勤状态多选：空列表或包含0为全部；1正常 2异常 3请假 4外出 5出差 6无需打卡；异常类型统一为2")
    private List<Integer> attendanceStatus;

    @ApiModelProperty("趋势范围：1本月 2近三个月 3近六个月 4本年 5近两年 6近三年")
    private Integer trendRange;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "是否拥有全部员工档案数据权限", hidden = true)
    private Boolean hasAllPermission;

    @ApiModelProperty(value = "员工档案数据权限部门ID", hidden = true)
    private Set<Long> permissionDeptIds;

    @ApiModelProperty(value = "员工档案数据权限员工ID", hidden = true)
    private Set<Long> permissionEmployeeIds;

    @ApiModelProperty(value = "数据库分页偏移量", hidden = true)
    private Long offset;

    @ApiModelProperty(value = "导出时展开全部部门", hidden = true)
    private Boolean expandAll;
}
