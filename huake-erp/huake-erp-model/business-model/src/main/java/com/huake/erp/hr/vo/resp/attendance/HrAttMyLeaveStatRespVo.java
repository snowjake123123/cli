package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

/**
 * 本人月度假期类型时长。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("本人月度假期类型时长")
public class HrAttMyLeaveStatRespVo {

    /**
     * 假期类型ID。
     */
    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    /**
     * 假期类型名称快照。
     */
    @ApiModelProperty("假期类型名称快照")
    private String leaveTypeName;

    /**
     * 当月截至统计日已知请假小时数，日结果优先，缺失时补充冻结覆盖或导入单日事实。
     */
    @ApiModelProperty("当月截至统计日已知请假小时数，保留两位小数；没有可靠分钟时为空")
    private BigDecimal durationHours;

    @ApiModelProperty("是否存在日总分钟与多假期明细不一致、无法可靠分配的日期")
    private boolean incomplete;
}
