package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 加班申请保存参数。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("加班申请保存参数")
@EqualsAndHashCode(callSuper = true)
public class HrAttOvertimeSaveReqVo extends HrAttApplySaveBaseReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4479710035596802185L;

    @ApiModelProperty("加班日期类型")
    private Integer overtimeDateType;

    @ApiModelProperty("计算方式快照")
    private Integer calcType;

    @ApiModelProperty("结算方式：1加班费 2转调休")
    private Integer settleType;

    @ApiModelProperty("加班规则版本行ID")
    private Long overtimeRuleId;

    @ApiModelProperty("调休假期类型实体ID")
    private Long compLeaveTypeId;

    @ApiModelProperty("调休换算比例")
    private BigDecimal compRatio;

    @ApiModelProperty("班次日时长（分钟）")
    private Integer dayMinutes;
}
