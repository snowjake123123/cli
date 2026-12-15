package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 指定业务日结果（含固定槽）与实际节点，不包含审计。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("指定业务日结果（含固定槽）与实际节点，不包含审计")
public class HrAttRecordDayRespVo {

    /**
     * 该日已保存日结果摘要，无结果时为空。
     */
    @ApiModelProperty("该日已保存日结果摘要，无结果时为空")
    private HrAttRecordDaySummaryRespVo result;

    /**
     * 按应打时间和方向排序的全部有效节点，不限制三段。
     */
    @ApiModelProperty("按应打时间和方向排序的全部有效节点，不限制三段")
    private List<HrAttRecordNodeRespVo> timeline;
}
