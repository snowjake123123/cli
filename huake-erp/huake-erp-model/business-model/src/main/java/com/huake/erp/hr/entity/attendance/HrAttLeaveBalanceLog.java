package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤假期余额流水（不可物理删除，与批次合计必须对账一致）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@TableName("hr_att_leave_balance_log")
@ApiModel("行政考勤假期余额流水")
public class HrAttLeaveBalanceLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 余额批次ID
     */
    @ApiModelProperty("余额批次ID")
    private Long balanceId;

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
     * 变动类型：1发放 2冻结 3释放 4使用 5退回 6过期 7调减 8调增 9使用转出 10使用转入
     */
    @ApiModelProperty("变动类型：1发放 2冻结 3释放 4使用 5退回 6过期 7调减 8调增 9使用转出 10使用转入")
    private Integer changeType;

    /**
     * 变动数量（分钟），正负表示增减
     */
    @ApiModelProperty("变动数量（分钟），正负表示增减")
    private Integer changeMinutes;

    /**
     * 业务来源类型：1请假申请 2加班结算 3导入 4管理员修改 5系统任务
     */
    @ApiModelProperty("业务来源类型：1请假申请 2加班结算 3导入 4管理员修改 5系统任务")
    private Integer bizType;

    /**
     * 业务来源ID
     */
    @ApiModelProperty("业务来源ID")
    private Long bizId;

    @ApiModelProperty("消费迁移对应的取消加班申请ID，普通流水为空")
    private Long transferApplyId;

    @ApiModelProperty("消费迁移关联的另一余额批次ID，普通流水为空")
    private Long relatedBalanceId;

    @ApiModelProperty("迁移的消费分钟数，正整数；迁移流水changeMinutes为0")
    private Integer transferMinutes;

    /**
     * 操作人ID，系统任务为空
     */
    @ApiModelProperty("操作人ID")
    private Long operatorId;

    /**
     * 操作人姓名快照，系统任务为空
     */
    @ApiModelProperty("操作人姓名快照")
    private String operatorName;

    /**
     * 说明
     */
    @ApiModelProperty("说明")
    private String remark;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    private Date createTime;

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
