package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 考勤申请分页查询参数。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("考勤申请分页查询参数")
public class HrAttApplyPageReqVo extends PageVO {

    @ApiModelProperty("1：我的申请 2：团队申请")
    private Integer userType = 1;

    @ApiModelProperty("申请类型筛选")
    private List<Integer> applyTypes;

    @ApiModelProperty("业务状态筛选")
    private List<Integer> businessStatuses;

    @ApiModelProperty("申请人ids")
    private List<Long> applyEmployeeIds;

    @ApiModelProperty("申请部门ids")
    private List<Long> applyDeptIds;

    @ApiModelProperty("申请来源ids")
    private List<Long> sourceList;

    @ApiModelProperty("开始时间下限")
    private Date startTime;

    @ApiModelProperty("结束时间上限")
    private Date endTime;
}
