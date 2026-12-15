package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤组工作周响应。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组工作周响应")
public class HrAttGroupWorkdayRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("考勤组ID（hr_att_group.id）")
    private Long groupId;

    @FieldName("星期")
    @HrAttLogValue(options = {"1=周一", "2=周二", "3=周三", "4=周四", "5=周五", "6=周六", "7=周日"})
    @ApiModelProperty("星期：1周一 2周二 3周三 4周四 5周五 6周六 7周日")
    private Integer weekDay;

    @FieldName("日期类型")
    @HrAttLogValue(options = {"1=工作日", "2=休息日"})
    @ApiModelProperty("日期类型：1工作日 2休息日")
    private Integer dateType;

    @FieldName("引用班次")
    @ApiModelProperty("引用班次ID（hr_att_shift.id）")
    private Long shiftId;

    @FieldName("班次名称")
    @ApiModelProperty("班次名称，1~64字，组织内唯一")
    private String shiftName;

    @FieldName("班次时间段摘要（如 09:00-18:00）")
    @ApiModelProperty("班次时间段摘要（如 09:00-18:00）")
    private String timeSummary;
}
