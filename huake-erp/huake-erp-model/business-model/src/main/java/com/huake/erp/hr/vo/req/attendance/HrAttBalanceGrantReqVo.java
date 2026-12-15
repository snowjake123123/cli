package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.Date;
import java.util.List;

/**
 * 手动发放假期余额请求（source=2；操作时点人工指定，PRD 3.4.13.3）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("手动发放假期余额请求")
public class HrAttBalanceGrantReqVo {

    /**
     * 发放明细列表（员工×数量）
     */
    @Valid
    @NotEmpty(message = "{NotEmpty.HrAttBalanceGrantReqVo.items}")
    @ApiModelProperty("发放明细列表（员工×数量）")
    private List<Item> items;

    /**
     * 假期类型ID（hr_att_leave_type.id）
     */
    @NotNull(message = "{NotNull.HrAttBalanceGrantReqVo.leaveTypeId}")
    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    /**
     * 发放日期
     */
    @NotNull(message = "{NotNull.HrAttBalanceGrantReqVo.grantDate}")
    @ApiModelProperty("发放日期")
    private Date grantDate;

    /**
     * 过期日期，空=持续累计
     */
    @ApiModelProperty("过期日期，空=持续累计")
    private Date expireDate;

    /**
     * 说明
     */
    @ApiModelProperty("说明")
    private String remark;

    /**
     * 手动发放单员工明细。
     *
     * @author lwk
     * @since 2026-09-09
     */
    @Getter
    @Setter
    @ApiModel("手动发放明细")
    public static class Item {

        /**
         * 员工档案ID
         */
        @NotNull(message = "{NotNull.HrAttBalanceGrantReqVo.Item.employeeId}")
        @ApiModelProperty("员工档案ID")
        private Long employeeId;

        /**
         * 发放数量（分钟），大于0
         */
        @NotNull(message = "{NotNull.HrAttBalanceGrantReqVo.Item.totalMinutes}")
        @ApiModelProperty("发放数量（分钟），大于0")
        private Integer totalMinutes;

        /**
         * 单条说明
         */
        @Size(max = 500, message = "{Size.HrAttBalanceGrantReqVo.Item.remark}")
        @ApiModelProperty("单条说明")
        private String remark;
    }
}
