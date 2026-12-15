package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-05-19
 */
@Getter
@Setter
public class HrEmployeeRegularApplyPageReqVo extends PageVO {


    @ApiModelProperty("下拉日期类型： 0 单据日期， 1 计划转正日期， 2申请转正日期")
    private Integer selectDateType;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty(value = "审核状态", notes = "0-待审核，1-审核通过，2-审核驳回，3-异常关闭，4-未提交，5-已取消")
    private List<Integer> processStatus;

    @ApiModelProperty("入职状态，1-待转正, 2-已转正")
    private List<Integer> regularStatus;

    @ApiModelProperty("员工类型：1-全职 2-兼职 3-实习 4-劳务派遣 5-外包 6-退休返聘 8-顾问 9-其他")
    private List<Integer> employeeTypes;

    @ApiModelProperty("申请人")
    private List<Long> creators;

    @ApiModelProperty("员工")
    private List<Long> employees;

    @ApiModelProperty("部门Id")
    private List<Long> deptIds;

    @ApiModelProperty("岗位Id")
    private List<Long> postIds;
}
