package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

/**
 * 使用已生效或已完成取消的申请补算指定原生日结果，不重放审批或额度事件。
 *
 * @author lwk
 * @since 2026-11-02
 */
@Getter
@Setter
@ApiModel("申请生效或取消结果指定日补算请求")
public class HrAttRecordApplyRecalculateReqVo {

    /**
     * 已保存的原生日结果ID，员工和日期由服务端读取。
     */
    @NotNull
    @Positive
    @ApiModelProperty(value = "原生日结果ID", required = true)
    private Long resultId;

    /**
     * 日结果当前CAS版本，防止覆盖提交前已变更的数据。
     */
    @NotNull
    @Min(0)
    @ApiModelProperty(value = "日结果当前CAS版本", required = true)
    private Integer version;

    /**
     * 同一员工仍生效或已完成取消的原生假勤申请ID。
     */
    @NotNull
    @Positive
    @ApiModelProperty(value = "同员工已生效或已完成取消的原生请假、外出、出差或加班申请ID；取消审批通过但逆向处理中不可补算", required = true)
    private Long applyId;
}
