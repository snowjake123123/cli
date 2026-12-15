package com.huake.erp.hr.vo.dto.attendance;

import com.alibaba.fastjson2.annotation.JSONField;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 提交时固化的加班逐日结算快照，不使用后续规则回算。
 *
 * @author sunxk
 * @since 2026-11-04
 */
@Getter
@Setter
public class HrAttOvertimeSettlementSnapshotDto {
    @JSONField(name = "_v")
    @ApiModelProperty("快照结构版本，当前为1")
    private Integer version = 1;

    @ApiModelProperty("按业务日期排序的逐日结算结果")
    private List<HrAttOvertimeSettlementDayDto> days = new ArrayList<>();
}
