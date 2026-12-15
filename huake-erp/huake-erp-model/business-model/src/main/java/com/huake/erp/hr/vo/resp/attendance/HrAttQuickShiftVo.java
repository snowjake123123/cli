package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 快捷班次信息（班次ID、名称、时间段摘要）。
 *
 * @author lwk
 * @since 2026-09-16
 */
@Getter
@Setter
@ApiModel("快捷班次信息")
public class HrAttQuickShiftVo {

    @FieldName("引用班次")
    @ApiModelProperty("班次ID（hr_att_shift.id）")
    private Long shiftId;

    @FieldName("班次名称")
    @ApiModelProperty("班次名称")
    private String shiftName;

    @FieldName("时间段摘要（如 09:00-18:00）")
    @ApiModelProperty("时间段摘要（如 09:00-18:00）")
    private String timeSummary;
}
