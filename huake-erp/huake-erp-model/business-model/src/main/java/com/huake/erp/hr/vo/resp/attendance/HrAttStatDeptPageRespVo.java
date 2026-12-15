package com.huake.erp.hr.vo.resp.attendance;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * PC 考勤统计部门分页行。
 *
 * @author sunxk
 * @since 2026-10-12
 */
@Getter
@Setter
@ApiModel("PC考勤统计部门行")
public class HrAttStatDeptPageRespVo {
    @ApiModelProperty("部门ID")
    @ExcelIgnore
    private Long deptId;

    @ApiModelProperty("父部门ID；历史孤立部门为空")
    @ExcelIgnore
    private Long parentId;

    @ApiModelProperty("树层级，根节点为0")
    @ExcelIgnore
    private Integer depth;

    @ApiModelProperty("子部门列表；无子部门时为空列表")
    @ExcelIgnore
    private List<HrAttStatDeptPageRespVo> childrenList = new ArrayList<>();

    @ApiModelProperty("是否允许展示统计值；否时所有指标为空")
    @ExcelIgnore
    private Boolean metricsVisible;

    @ApiModelProperty("历史部门名称")
    @ExcelProperty(value = "部门名称", index = 0)
    private String deptName;

    @ApiModelProperty("当前部门编码，用于同名部门区分")
    @ExcelProperty(value = "部门编码", index = 1)
    private String deptCode;

    @ApiModelProperty("打卡人员日数")
    @ExcelProperty(value = "打卡人员日数", index = 2)
    private Long punchedCount;

    @ApiModelProperty("应出勤人员日数")
    @ExcelProperty(value = "应出勤人员日数", index = 3)
    private Long dueCount;

    @ApiModelProperty("正常率百分比，四舍五入保留2位小数")
    @ExcelProperty(value = "正常率（%）", index = 4)
    @BigDecimalCustomize(scale = 2)
    private BigDecimal normalRate;

    @ApiModelProperty("迟到节点数")
    @ExcelProperty(value = "迟到数", index = 5)
    private Long lateCount;

    @ApiModelProperty("早退节点数")
    @ExcelProperty(value = "早退数", index = 6)
    private Long earlyLeaveCount;

    @ApiModelProperty("缺卡与旷工迟到节点数")
    @ExcelProperty(value = "异常数（缺卡及旷工迟到）", index = 7)
    private Long abnormalNodeCount;

    @ApiModelProperty("周期有效出勤小时，四舍五入保留2位小数")
    @ExcelProperty(value = "周期有效出勤小时", index = 8)
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalAttendanceHours;

    @ApiModelProperty("实际出勤人天")
    @ExcelProperty(value = "实际出勤人天", index = 9)
    private Long attendancePersonDays;

    @ApiModelProperty("平均工时小时，四舍五入保留2位小数")
    @ExcelProperty(value = "平均工时（小时）", index = 10)
    @BigDecimalCustomize(scale = 2)
    private BigDecimal averageAttendanceHours;

    @ApiModelProperty("当前有效加班申请单数")
    @ExcelProperty(value = "加班申请单数", index = 11)
    private Long overtimeApplyCount;

    @ApiModelProperty("当前有效请假申请单数")
    @ExcelProperty(value = "请假申请单数", index = 12)
    private Long leaveApplyCount;

    @ApiModelProperty("当前有效外出申请单数")
    @ExcelProperty(value = "外出申请单数", index = 13)
    private Long outApplyCount;

    @ApiModelProperty("当前有效出差申请单数")
    @ExcelProperty(value = "出差申请单数", index = 14)
    private Long travelApplyCount;
}
