package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.enums.attendance.HrAttPunchStopReasonEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 第一级判定结果：某人某天是否需要打卡。
 *
 * <p>由 HrAttPunchNeedResolver 产出，是「是否需要打卡」这一判定的唯一载体：
 * 调用方据 needPunch 决定是否进入第二级（构造节点），
 * 据 stopReason 决定日状态 HrAttDayStatusEnum。</p>
 *
 * <p>本期只承载 3 个分支（未归组 / 无需打卡 / 无班次）。组配置开关在 T05 扩充、
 * 申请覆盖在 T06 扩充，扩充方式为新增 stopReason 枚举值，不改本类既有字段语义。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
@Getter
@Setter
@ApiModel("第一级判定结果：是否需要打卡")
public class PunchNeed {

    /**
     * 是否需要打卡。true = 需进入第二级计算节点；false = 当日无节点。
     */
    @ApiModelProperty("是否需要打卡：true需进入第二级 false当日无节点")
    private Boolean needPunch;

    /**
     * 不打卡原因；needPunch = true 时为 null。
     * null 是「正常需打卡」的唯一表示，不可与 NO_GROUP 等同值混用。
     */
    @ApiModelProperty("不打卡原因；需要打卡时为空")
    private HrAttPunchStopReasonEnum stopReason;

    /**
     * 构造空的判定结果，供反序列化框架使用。
     */
    public PunchNeed() {
    }

    /**
     * 构造「需要打卡」的判定结果。
     *
     * @return needPunch=true 且 stopReason=null 的判定结果
     */
    public static PunchNeed need() {
        PunchNeed need = new PunchNeed();
        need.setNeedPunch(Boolean.TRUE);
        need.setStopReason(null);
        return need;
    }

    /**
     * 构造「不需要打卡」的判定结果并记录原因。
     *
     * @param reason 不打卡原因
     * @return needPunch=false 且 stopReason=reason 的判定结果
     */
    public static PunchNeed stop(HrAttPunchStopReasonEnum reason) {
        PunchNeed need = new PunchNeed();
        need.setNeedPunch(Boolean.FALSE);
        need.setStopReason(reason);
        return need;
    }
}