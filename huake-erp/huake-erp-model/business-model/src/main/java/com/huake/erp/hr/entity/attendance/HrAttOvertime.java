package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 加班主表。
 *
 * @author xiaokang
 * @since 2026-08-11
 */
@Getter
@Setter
@TableName(value = "hr_att_overtime", excludeProperty = "deleteFlag")
@ApiModel("加班记录")
public class HrAttOvertime extends HrAttApplyBaseModel {

    @Serial
    private static final long serialVersionUID = 701133422167414721L;

    @ApiModelProperty("申请公共表ID")
    private Long applyId;

    @ApiModelProperty("加班日期类型：1工作日 2休息日 3节假日")
    private Integer overtimeDateType;

    /**
     * 钉钉加班类型名称快照，原生申请仍以日期类型枚举展示。
     */
    @ApiModelProperty("钉钉来源加班类型名称")
    private String overtimeTypeName;

    @ApiModelProperty("计算方式快照")
    private Integer calcType;

    @ApiModelProperty("结算方式快照：1加班费 2转调休 4仅记录；新快照跨日不一致时为空")
    private Integer settleType;

    @ApiModelProperty("加班规则版本行ID")
    private Long overtimeRuleId;

    @ApiModelProperty("转调休目标假期类型实体ID")
    private Long compLeaveTypeId;

    @ApiModelProperty("调休换算比例快照")
    private BigDecimal compRatio;

    @ApiModelProperty("加班日折算分钟快照；新快照跨日不一致时为空")
    private Integer dayMinutes;

    /**
     * 规则计算后的有效加班分钟，提交时固化。
     *
     * <p>已按允许时段、上下班前起算偏移、固定休息扣除、分段与单日最小值以及
     * 0.5 小时取整处理。日结果的加班分钟与额度占用一律以此为准，
     * 不用申请自然时长，也不在结算时用当前规则回算历史单据。</p>
     *
     * <p>存量单据不回填：本列留空时读侧降级为申请自然时长，
     * 保持改动前表现一致。</p>
     */
    @ApiModelProperty(value = "有效加班分钟（提交时规则固化结果）", hidden = true)
    private Integer validMinutes;

    @ApiModelProperty("加班有效时长展示快照，按规则单位展示天、小时或混合单位")
    private String durationText;

    /**
     * 提交时固化的加班额度规则快照（JSON 文本，列 quota_snapshot）。
     *
     * <p>结构：{@code {"_v":1,"ruleId":123,"quotas":[{"id":1,"dateType":"1,2","period":2,
     * "limitHours":10.0,"overHandle":2}]}}。其中 {@code _v} 为快照结构版本号，
     * 将来额度规则新增字段时递增版本号即可兼容读取历史快照（读侧按已知字段解析、忽略未知字段）。</p>
     *
     * <p>用途：额度预检改为只读本快照，不再回表 {@code hr_att_overtime_quota}，
     * 从而满足 PRD 3.5.6「后续修改或删除规则不得回算」——规则被改后历史单据不会被新规则回算，
     * 规则被删后额度校验也不会静默失效。</p>
     *
     * <p>历史数据不回填：存量行的本列保持为空。回填需要「用今天的规则」去解释历史单据，
     * 恰恰是 PRD 禁止的行为；读侧对空快照显式降级为回表查询，行为与改动前完全一致。</p>
     */
    @ApiModelProperty("加班额度规则快照JSON，提交时固化，后续修改或删除规则不回算；历史数据不回填，为空时读侧降级回表")
    private String quotaSnapshot;

    @ApiModelProperty("提交时固化的逐日结算快照JSON（_v=1）；历史提交不回填，空值沿用原发放算法")
    private String settlementSnapshot;
}
