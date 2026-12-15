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
 * 企微离职客户继承任务。
 *
 * <p>任务保存离职员工和执行统计快照。具体客户分配结果保存在明细表，
 * 操作过程保存在不可变日志表。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_resignation_handover_task")
public class WecomResignationHandoverTask extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 离职继承任务主键。
     */
    @TableId(value = "handover_task_id", type = IdType.ASSIGN_ID)
    private Long handoverTaskId;
    /**
     * ERP组织与企微组织绑定ID。
     */
    private Long orgBindId;
    /**
     * 企微离职员工镜像ID。
     */
    private Long handoverInternalUserId;
    /**
     * 离职员工匹配的ERP用户ID快照。
     *
     */
    private Long handoverSysUserId;
    /**
     * 离职员工企微UserID快照。
     */
    private String handoverWecomUserId;
    /**
     * 离职员工姓名快照。
     */
    private String handoverUserName;
    /**
     * 任务状态：0待执行、1执行中、2成功、3部分成功、4失败、5取消。
     */
    private Integer taskStatus;
    /**
     * 客户总数。
     */
    private Integer totalCount;
    /**
     * 成功数。
     */
    private Integer successCount;
    /**
     * 失败数。
     */
    private Integer failCount;
    /**
     * 待处理数。
     */
    private Integer pendingCount;
    /**
     * 任务重试次数。
     */
    private Integer retryCount;
    /**
     * 组织、交接成员和待交接客户集合生成的任务幂等摘要。
     */
    private String idempotencyKey;
    /**
     * 任务开始时间。
     */
    private Date startTime;
    /**
     * 任务完成时间。
     */
    private Date finishTime;
    /**
     * 最近一次通用错误码。
     */
    private String lastErrorCode;
    /**
     * 最近一次通用错误说明，不包含客户或成员敏感信息。
     */
    private String lastErrorMessage;
}
