package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 修改假期余额请求（按假期：增加生成新的手动发放批次，减少按先到期优先分摊到批次，PRD 3.4.13.3）。
 *
 * <p>数量按假期时长单位表达：天制／半天制为天，小时制为小时，均必须为 0.5 的正整数倍；
 * 增加余额生成新批次，减少余额按先到期优先分摊到批次，调减不得使可用余额小于0，也不得扣减已冻结余额。
 * 发放记录行入口见 {@link HrAttBalanceBatchAdjustReqVo}。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("修改假期余额请求（按假期，可新增批次）")
public class HrAttBalanceLeaveAdjustReqVo {

    /**
     * 员工档案ID，未关联用户的员工使用此字段定位余额。
     */
    @NotNull(message = "{NotNull.HrAttBalanceLeaveAdjustReqVo.employeeId}")
    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    /**
     * 假期类型ID（hr_att_leave_type.id）
     */
    @NotNull(message = "{NotNull.HrAttBalanceLeaveAdjustReqVo.leaveTypeId}")
    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    /**
     * 修改方向：1增加余额 2减少余额
     */
    @NotNull(message = "{NotNull.HrAttBalanceLeaveAdjustReqVo.adjustDirection}")
    @ApiModelProperty("修改方向：1增加余额 2减少余额")
    private Integer adjustDirection;

    /**
     * 修改数量（按假期时长单位：天制/半天制为天，小时制为小时），必须为0.5的正整数倍且大于0
     */
    @NotNull(message = "{NotNull.HrAttBalanceLeaveAdjustReqVo.adjustQty}")
    @ApiModelProperty("修改数量（按假期时长单位：天制/半天制为天，小时制为小时），0.5的正整数倍且大于0")
    private BigDecimal adjustQty;

    /**
     * 发放日期
     */
    @NotNull(message = "{NotNull.HrAttBalanceLeaveAdjustReqVo.grantDate}")
    @ApiModelProperty("发放日期")
    private Date grantDate;

    /**
     * 说明
     */
    @NotBlank(message = "{NotBlank.HrAttBalanceLeaveAdjustReqVo.remark}")
    @Size(min = 1, max = 500, message = "{Size.HrAttBalanceLeaveAdjustReqVo.remark}")
    @ApiModelProperty("说明")
    private String remark;
}
