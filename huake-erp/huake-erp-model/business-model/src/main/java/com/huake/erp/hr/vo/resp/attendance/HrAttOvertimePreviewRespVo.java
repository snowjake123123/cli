package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 加班申请试算结果。
 *
 * <p>加班类型、时长与补偿口径均由员工当前唯一加班规则与所选时间决定；
 * 内部有效时长为限定允许时段、扣除固定休息、取整并应用额度后的分钟数，仅用于预估展示。</p>
 *
 * @author xiaokang
 * @since 2026-09-30
 */
@Getter
@Setter
@ApiModel("加班申请试算结果")
public class HrAttOvertimePreviewRespVo {

    @ApiModelProperty("加班类型：1工作日 2休息日 3节假日（按开始时间所在业务日判定，只读）")
    private Integer overtimeDateType;

    @ApiModelProperty("申请时长（分钟），开始至结束的整数分钟差，按小时展示")
    private Integer durationMinutes;

    @ApiModelProperty("加班有效时长：按规则单位展示天、小时或混合文案，与提交固化同口径")
    private String durationText;

    @ApiModelProperty("内部有效时长（分钟）：按规则允许时段、休息扣除、最小时长与取整口径计算")
    private Integer validMinutes;

    @ApiModelProperty("加班时长计算方式：1按申请时长 2按打卡和申请时段交集 3按打卡时长")
    private Integer calcType;

    @ApiModelProperty("加班结算方式：1加班费 2转调休 4仅记录；跨日不一致或尚未选择时返回空")
    private Integer settleType;

    @ApiModelProperty("员工可选补偿集合；任一业务日规则为『员工申请时选择』时返回 [1, 2]")
    private List<Integer> settleChoices;

    @ApiModelProperty("预计调休额度（分钟）；每日按单位与比例计算后四舍五入到整分钟，再汇总")
    private Integer estimateCompMinutes;

    @ApiModelProperty("转调休目标假期类型ID；补偿为转调休时返回")
    private Long compLeaveTypeId;

    @ApiModelProperty("调休换算比例：1单位加班=X单位调休；不同业务日比例不一致时返回空")
    @BigDecimalCustomize(scale = 1)
    private BigDecimal compRatio;

    @ApiModelProperty("命中的加班规则ID")
    private Long ruleId;

    @ApiModelProperty("命中的加班规则名称")
    private String ruleName;

    /**
     * 申请开始业务日的考勤组版本ID，整段申请仍按各业务日独立选版。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    @ApiModelProperty("加班有效时长单位：1天 3小时；混合单位返回空，以逐日明细为准")
    private Integer durationUnit;

    @ApiModelProperty("加班有效数量；混合单位返回空，不能将天和小时直接相加")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal durationValue;

    @ApiModelProperty("逐日结算结果；新提交按快照返回，历史无快照时为空")
    private List<HrAttOvertimeSettlementDetailRespVo> settlementDetails;
}
