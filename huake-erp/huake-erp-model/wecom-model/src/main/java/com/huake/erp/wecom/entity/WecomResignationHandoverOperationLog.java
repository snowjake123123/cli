package com.huake.erp.wecom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;


/**
 * 企微离职客户继承不可变操作日志。
 *
 * <p>业务层仅提供新增和查询，不提供更新或删除入口。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_resignation_handover_operation_log")
public class WecomResignationHandoverOperationLog extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 操作日志主键。
     */
    @TableId(value = "operation_log_id", type = IdType.ASSIGN_ID)
    private Long operationLogId;
    /**
     * 离职继承任务ID。
     */
    private Long handoverTaskId;
    /**
     * ERP组织与企微组织绑定ID。
     */
    private Long orgBindId;
    /**
     * 操作类型：1创建、2开始、3重试、4完成、5部分成功、6失败、7取消。
     */
    private Integer operationType;
    /**
     * 操作主体：1 ERP用户、2系统任务。
     */
    private Integer operatorType;
    /**
     * 操作人ERP用户ID，系统任务为-1。
     */
    private Long operatorUserId;
    /**
     * 操作人名称快照，系统任务固定为“系统”。
     */
    private String operatorUserName;
    /**
     * 离职员工企微员工镜像ID。
     */
    private Long handoverInternalUserId;
    /**
     * 离职员工名称快照。
     */
    private String handoverUserName;
    /**
     * 接替人名称集合快照。
     */
    private String takeoverUserSummary;
    /**
     * 操作前任务状态。
     */
    private Integer beforeStatus;
    /**
     * 操作后任务状态。
     */
    private Integer afterStatus;
    /**
     * 客户总数快照。
     */
    private Integer totalCount;
    /**
     * 成功数快照。
     */
    private Integer successCount;
    /**
     * 失败数快照。
     */
    private Integer failCount;
    /**
     * 待处理数快照。
     */
    private Integer pendingCount;
    /**
     * 操作结果摘要。
     */
    private String operationMessage;
    /**
     * 操作发生时间。
     */
    private Date operationTime;
}
