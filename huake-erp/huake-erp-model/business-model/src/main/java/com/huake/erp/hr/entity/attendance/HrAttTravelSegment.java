package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 出差行程明细。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_travel_segment", excludeProperty = {"deleteFlag", "createBy", "updateBy", "updateTime"})
@ApiModel("出差行程明细")
public class HrAttTravelSegment extends HrAttApplyBaseModel {

    @Serial
    private static final long serialVersionUID = -2719787516125847160L;

    @ApiModelProperty("申请ID")
    private Long applyId;

    @ApiModelProperty("行程序号")
    private Integer seqNo;

    @ApiModelProperty("导入来源行ID（hr_att_import_row.id），原生出差为空")
    private Long sourceRowId;

    @ApiModelProperty("开始日期")
    private Date startDate;

    @ApiModelProperty("开始半日：1上午 2下午")
    private Integer startHalf;

    @ApiModelProperty("结束日期")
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
