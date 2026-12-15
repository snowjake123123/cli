package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 基础设置总览统计值（一条 SQL 的多列标量结果，内部使用）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("基础设置总览统计值")
public class HrAttOverviewCountsVo {

    @ApiModelProperty("管理员总数")
    private Integer adminTotalCnt;

    @ApiModelProperty("失效管理员数（账号禁用）")
    private Integer adminInvalidCnt;

    @ApiModelProperty("当前班次数")
    private Integer shiftCnt;

    @ApiModelProperty("有效考勤组数")
    private Integer groupCnt;

    @ApiModelProperty("当前假期类型数")
    private Integer leaveCnt;

    @ApiModelProperty("当前加班规则数")
    private Integer overtimeCnt;

    @ApiModelProperty("当年启用节假日数")
    private Integer holidayThisYearCnt;

    @ApiModelProperty("次年启用节假日数")
    private Integer holidayNextYearCnt;

    @ApiModelProperty("防作弊配置数")
    private Integer antiCheatCnt;

    @ApiModelProperty("负责人失效的考勤组数")
    private Integer leaderInvalidCnt;

    @ApiModelProperty("打卡方式缺失的考勤组数")
    private Integer punchMissingCnt;

    @ApiModelProperty("调休上班日缺班次数")
    private Integer restShiftMissingCnt;

    @ApiModelProperty("离职人员待清理设备数")
    private Integer deviceInvalidCnt;
}
