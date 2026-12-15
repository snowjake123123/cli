package com.huake.erp.hr.vo.resp.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 行政考勤记录分页与组织级固定段列信息。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("考勤记录分页结果")
public class HrAttRecordPageResultRespVo {

    /**
     * 当前组织员工权限可见的全部历史日结果最大固定段号，不受业务筛选和分页影响。
     */
    @ApiModelProperty("当前组织权限内最大固定段号：0无固定槽，1至3对应展示的上下班段数")
    private Integer maxSegmentNo;

    /**
     * 保留日期、部门、状态等业务筛选后的记录分页。
     */
    @ApiModelProperty("考勤记录分页")
    private Page<HrAttRecordPageRespVo> page;
}
