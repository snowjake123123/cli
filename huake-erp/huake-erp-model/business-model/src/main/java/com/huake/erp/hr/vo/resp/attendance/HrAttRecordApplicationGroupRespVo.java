package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.math.BigDecimal;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 指定日按申请类型及假期类型分组的统计。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("指定日按申请类型及假期类型分组的统计")
public class HrAttRecordApplicationGroupRespVo {

    /**
     * 申请类型：1请假 2外出 3出差 4加班。
     */
    @ApiModelProperty("申请类型：1请假 2外出 3出差 4加班")
    private Integer applyType;

    /**
     * 请假按此ID分组，其他类型为空。
     */
    @ApiModelProperty("请假按此ID分组，其他类型为空")
    private Long leaveTypeId;

    /**
     * 假期类型名称快照。
     */
    @ApiModelProperty("假期类型名称快照")
    private String leaveTypeName;

    /**
     * 不同申请ID的条数，同单多个片段只算一条。
     */
    @ApiModelProperty("不同申请ID的条数，同单多个片段只算一条")
    private Integer count;

    /**
     * 本组该日分钟数，任一申请依据不全时为空。
     */
    @ApiModelProperty("本组该日分钟数，任一申请依据不全时为空")
    private Integer durationMinutes;

    /**
     * 本组可可靠换算的请假或指定日出差天数，不能统一展示时为空。
     */
    @ApiModelProperty("本组可可靠换算的请假或当日出差天数，不能统一展示时为空")
    private BigDecimal durationDays;

    /**
     * 当日分组时长展示文本，例如1天、0.5天、3小时；依据缺失时为空。
     */
    @ApiModelProperty("申请时长展示文本，例如1天、3小时")
    private String durationText;

    /**
     * 跳转申请单所需ID，同组多单时全部保留，不擅自指定其中一单。
     */
    @ApiModelProperty("对应申请单ID集合，单张时直接跳转该申请")
    private List<Long> applyIds;
}
