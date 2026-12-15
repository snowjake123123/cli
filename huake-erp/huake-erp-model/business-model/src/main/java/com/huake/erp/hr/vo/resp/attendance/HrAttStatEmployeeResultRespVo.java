package com.huake.erp.hr.vo.resp.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 考勤统计人员日明细与动态时段列信息。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("考勤统计人员日明细结果")
public class HrAttStatEmployeeResultRespVo {

    @ApiModelProperty("当前筛选命中的去重员工数，不受分页影响")
    private Long currentDisplayCount;

    @ApiModelProperty("当前部门中登录人可见的员工档案数，不受日期及明细搜索条件影响")
    private Long departmentVisibleCount;

    @ApiModelProperty("当前筛选命中且存在异常人员日的去重员工数，不受分页影响")
    private Long attentionCount;

    @ApiModelProperty("人员日明细分页")
    private Page<HrAttStatEmployeePageRespVo> page;

    @ApiModelProperty("全部筛选结果中最长人员日的班次打卡时段；无结果时为空列表，不随分页变化")
    private List<HrAttStatSegmentColumnRespVo> segmentList;
}
