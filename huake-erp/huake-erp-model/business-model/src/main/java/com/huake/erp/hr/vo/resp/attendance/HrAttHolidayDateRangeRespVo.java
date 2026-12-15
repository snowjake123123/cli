package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 节假日分页展示的连续日期区间，首末相同表示单日。
 *
 * @author lwk
 * @since 2026-11-06
 */
@Getter
@Setter
@ApiModel("节假日连续日期区间")
public class HrAttHolidayDateRangeRespVo {

    /**
     * 区间首日，北京时间；与末日相同时只展示单个日期。
     */
    @ApiModelProperty("开始日期，格式yyyy-MM-dd；与结束日期相同表示单日")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    /**
     * 区间末日，北京时间，包含此日。
     */
    @ApiModelProperty("结束日期，格式yyyy-MM-dd，包含此日；单日与开始日期相同")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;
}
