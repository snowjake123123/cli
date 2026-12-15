package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * APP 打卡预检响应：判定此刻打卡将被判为何种节点结果。
 *
 * <p>结论与 {@link HrAttPunchNodeRespVo#getNodeResult()}、打卡提交响应的 nodeResult 同源同码，
 * 均来自 {@code HrAttDayCalcService} 的事实匹配。本响应仅为<b>提示</b>，
 * 最终结论以打卡提交响应的 nodeResult 为准。</p>
 *
 * @author lwk
 * @since 2026-10-09
 */
@Getter
@Setter
@ApiModel("APP打卡预检响应")
public class HrAttPunchPreJudgeRespVo {

    /**
     * 本次预判的目标节点，仍使用原持久化节点ID。
     */
    @ApiModelProperty("打卡节点ID")
    private Long nodeId;

    /**
     * 目标节点方向：1上班，2下班。
     */
    @ApiModelProperty("节点方向：1上班 2下班")
    private Integer nodeDirection;

    /**
     * 模拟事实匹配后的结果；申请边界超过缺卡阈值时也可能为6缺卡。
     */
    @ApiModelProperty("预判节点结果：1正常 2迟到 3严重迟到 4旷工迟到 5早退 6缺卡（口径同 nodeResult）")
    private Integer nodeResult;

    /**
     * 按冻结规则计算的迟到分钟，不由客户端按时间差推算。
     */
    @ApiModelProperty("预判迟到分钟数")
    private Integer lateMinutes;

    /**
     * 按冻结规则计算的早退分钟。
     */
    @ApiModelProperty("预判早退分钟数")
    private Integer earlyMinutes;

    /**
     * 0无需确认，1需要确认；非正常结果提示确认，不表示现场合法性已通过。
     */
    @ApiModelProperty("是否需要二次确认：0否 1是（结果非正常时为1）")
    private Integer needConfirmFlag;

    /**
     * 本次模拟采用的服务端时间，按GMT+8展示。
     */
    @ApiModelProperty("服务端当前时间，供客户端时钟校准")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date serverTime;
}
