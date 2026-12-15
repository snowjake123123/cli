package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤假期余额批次（发放记录；先到期优先扣减；单位底层为分钟）。
 *
 * <p>余额不是账户余额，而是一笔发放批次，携带自身过期日期与来源；
 * 剩余数量 = total − used − frozen − expired − adjusted + refund。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@TableName("hr_att_leave_balance")
@ApiModel("行政考勤假期余额批次")
public class HrAttLeaveBalance implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 组织用户ID，未关联账号时为空；员工余额以 employeeId 归属
     */
    @ApiModelProperty("组织用户ID")
    private Long userId;

    /**
     * 员工档案ID，员工余额归属标识；无档案历史账号记录可为空
     */
    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    /**
     * 假期类型ID（hr_att_leave_type.id）
     */
    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    /**
     * 发放周期标识，年周期如2026，月周期如2026-01
     */
    @ApiModelProperty("发放周期标识")
    private String periodKey;

    /**
     * 发放数量（分钟）
     */
    @ApiModelProperty("发放数量（分钟）")
    private Integer totalMinutes;

    /**
     * 已使用数量（分钟），审批通过并完成扣减
     */
    @ApiModelProperty("已使用数量（分钟）")
    private Integer usedMinutes;

    /**
     * 已冻结数量（分钟），审批中占用
     */
    @ApiModelProperty("已冻结数量（分钟）")
    private Integer frozenMinutes;

    /**
     * 已过期数量（分钟）
     */
    @ApiModelProperty("已过期数量（分钟）")
    private Integer expiredMinutes;

    /**
     * 已调减数量（分钟）
     */
    @ApiModelProperty("已调减数量（分钟）")
    private Integer adjustedMinutes;

    /**
     * 已退回数量（分钟）
     */
    @ApiModelProperty("已退回数量（分钟）")
    private Integer refundMinutes;

    /**
     * 调整方向：1增加 2减少；仅管理员手动调整形成的批次（调减批次=负数量），系统发放/导入/退回等为空
     */
    @ApiModelProperty("调整方向：1增加 2减少；仅管理员手动调整形成的批次")
    private Integer adjustType;

    /**
     * 剩余数量（分钟）存储列 = total-used-frozen-expired-adjusted+refund；随批次数量变动同一事务维护
     */
    @ApiModelProperty("剩余数量（分钟）存储列")
    private Integer remainMinutes;

    /**
     * 状态：1已撤回 2生效中
     */
    @ApiModelProperty("状态：1已撤回 2生效中")
    private Integer status;

    /**
     * 发放日期，系统发放或人工记账日期
     */
    @ApiModelProperty("发放日期")
    private Date grantDate;

    /**
     * 过期日期，到期累计且不设上限时为空表示持续累计
     */
    @ApiModelProperty("过期日期")
    private Date expireDate;

    /**
     * 发放来源：1系统发放 2手动发放 3加班转入 4导入 5退回
     */
    @ApiModelProperty("发放来源：1系统发放 2手动发放 3加班转入 4导入 5退回")
    private Integer source;

    /**
     * 来源业务ID（系统发放=发放规则ID，加班转入=加班结果ID，导入=导入批次ID）
     */
    @ApiModelProperty("来源业务ID")
    private Long sourceId;

    /**
     * 说明，规则摘要或人工说明
     */
    @ApiModelProperty("说明")
    private String remark;

    /**
     * 创建人ID
     */
    @ApiModelProperty("创建人ID")
    private Long createBy;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    private Date createTime;

    /**
     * 修改人ID
     */
    @ApiModelProperty("修改人ID")
    private Long updateBy;

    /**
     * 修改时间
     */
    @ApiModelProperty("修改时间")
    private Date updateTime;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 租户ID
     */
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
