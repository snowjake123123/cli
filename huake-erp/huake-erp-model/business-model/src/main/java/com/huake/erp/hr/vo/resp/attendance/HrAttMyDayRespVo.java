package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 本人指定日结果节点及申请。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("本人指定日结果节点及申请")
public class HrAttMyDayRespVo {

    /**
     * 业务日期。
     */
    @ApiModelProperty("业务日期")
    private LocalDate attendanceDate;

    /**
     * 日期类型：1工作日 2休息日 3节假日。
     */
    @ApiModelProperty("日期类型：1工作日 2休息日 3节假日")
    private Integer dateType;

    /**
     * 班次应出勤小时数，保留两位小数；无可靠依据为空。
     */
    @ApiModelProperty("班次应出勤小时数，保留两位小数；无可靠依据为空")
    private BigDecimal dueHours;

    /**
     * 班次不计工时的休息小时数，保留两位小数；无可靠依据为空。
     */
    @ApiModelProperty("班次不计工时的休息小时数，保留两位小数；无可靠依据为空")
    private BigDecimal restHours;

    /**
     * 已保存实际出勤分钟换算的工作小时数，不含加班，保留两位小数；未知或未来为空。
     */
    @ApiModelProperty("实际工作小时数，不含加班，保留两位小数；未知或未来为空")
    private BigDecimal workHours;

    /**
     * 已保存有效加班分钟换算的小时数，保留两位小数；未知或未来为空。
     */
    @ApiModelProperty("加班小时数，保留两位小数；未知或未来为空")
    private BigDecimal overtimeHours;

    /**
     * 已保存日结果，未来及未生成时为空。
     */
    @ApiModelProperty("已保存日结果，未来及未生成时为空")
    private HrAttMyDayResultRespVo result;

    /**
     * 所有实际有效节点，按应打时间排序，不限制三段。
     */
    @ApiModelProperty("所有实际有效节点，按应打时间排序，不限制三段")
    private List<HrAttMyNodeRespVo> timeline;

    /**
     * 指定业务日的生效申请，每张申请一条，不按假期类型或申请类型聚合。
     */
    @ApiModelProperty("指定业务日逐单申请，独立于节点，不按假期类型分组")
    private List<HrAttMyApplicationGroupRespVo> applications;
}
