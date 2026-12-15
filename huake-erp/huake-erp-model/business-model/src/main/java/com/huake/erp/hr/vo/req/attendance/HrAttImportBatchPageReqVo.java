package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

import java.util.List;

/**
 * 考勤导入批次分页请求。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("考勤导入批次分页请求")
public class HrAttImportBatchPageReqVo extends PageVO {
    /**
     * 导入来源筛选：1钉钉、2久火模板（历史批次）；不传则不限。
     */
    @ApiModelProperty(value = "导入来源筛选：1钉钉、2久火模板（历史批次）；不传则不限", allowableValues = "1,2")
    private Integer sourceType;

    /**
     * 考勤类型筛选，可多选：1每日统计、2请假、3加班、4出差、5外出；不传则不限。
     */
    @ApiModelProperty(value = "考勤类型筛选，可多选：1每日统计、2请假、3加班、4出差、5外出；不传则不限")
    private List<Integer> attendanceTypes;

    /**
     * 正式导入状态筛选，可多选：4导入中、5成功、6部分成功、7失败；不传则查询全部正式状态。
     */
    @ApiModelProperty(value = "正式状态筛选，可多选：4导入中、5成功、6部分成功、7失败；不传则不限", allowableValues = "4,5,6,7")
    private List<@NotNull @Min(4) @Max(7) Integer> statuses;
}
