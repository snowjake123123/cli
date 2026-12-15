package com.huake.erp.model.system.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 客户日程待跟进提醒窗口内的执行来源。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@Setter
public class CrmFollowupScheduleSourceVo {

    /**
     * 日程 ID。
     */
    private Long scheduleId;

    /**
     * 日程执行实例 ID。
     */
    private Long executeId;

    /**
     * 关联客户 ID。
     */
    private Long customerId;

    /**
     * 当前待跟进人员 ID。
     */
    private Long userId;

    /**
     * 当前分管关系 ID。
     */
    private Long chargeUserId;

    /**
     * 分管关系代次。
     */
    private Long assignmentVersion;

    /**
     * 日程执行时间。
     */
    private Date executeTime;

    /**
     * 执行实例创建时间，历史实例缺失时沿用日程创建时间。
     */
    private Date sourceCreatedAt;

    /**
     * 日程修改版本。
     */
    private Long sourceVersion;

    /**
     * 日程轻量摘要。
     */
    private String summary;
}
