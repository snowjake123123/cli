package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 节假日区间重叠冲突响应（内部校验用）。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("节假日区间重叠冲突响应")
public class HrAttHolidayOverlapRespVo {

    @ApiModelProperty("冲突节假日版本行ID")
    private Long id;

    @ApiModelProperty("冲突节假日名称")
    private String holidayName;

    @ApiModelProperty("重叠区间开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date overlapStart;

    @ApiModelProperty("重叠区间结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date overlapEnd;
}
