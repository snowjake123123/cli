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
 * 企微同步任务。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_sync_task")
public class WecomSyncTask extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "sync_task_id", type = IdType.ASSIGN_ID)
    /** 同步任务主键。 */
    private Long syncTaskId;
    /**
     * ERP组织与企微组织绑定ID。
     */
    private Long orgBindId;
    /**
     * 任务类型：1首次全量、2人工全量、3定时增量、4回调增量、5离职资产同步。
     */
    private Integer taskType;
    /**
     * 任务状态：0待执行、1执行中、2成功、3部分成功、4失败、5取消。
     */
    private Integer taskStatus;
    /**
     * 企微分页或增量同步游标。
     */
    private String syncCursor;
    /**
     * 待处理总数量。
     */
    private Integer totalCount;
    /**
     * 成功数量。
     */
    private Integer successCount;
    /**
     * 失败数量。
     */
    private Integer failCount;
    /**
     * 已重试次数。
     */
    private Integer retryCount;
    /**
     * 最后一次错误码。
     */
    private String errorCode;
    /**
     * 最后一次错误描述。
     */
    private String errorMessage;
    /**
     * 任务开始时间。
     */
    private Date startTime;
    /**
     * 任务结束时间。
     */
    private Date finishTime;
}
