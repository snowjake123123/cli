package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 出差行程响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("出差行程响应")
public class HrAttTravelSegmentRespVo {

    @ApiModelProperty("行程序号")
    private Integer seqNo;

    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("开始半日：1上午 2下午")
    private Integer startHalf;

    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("结束半日：1上午 2下午")
    private Integer endHalf;

    @ApiModelProperty("时长（半日数）")
    private Integer durationHalfDays;

    @ApiModelProperty("出发地")
    private String departure;

    @ApiModelProperty("目的地")
    private String destination;

    @ApiModelProperty("交通工具")
    private Integer transport;

    @ApiModelProperty("行程方式")
    private Integer tripMode;
}
