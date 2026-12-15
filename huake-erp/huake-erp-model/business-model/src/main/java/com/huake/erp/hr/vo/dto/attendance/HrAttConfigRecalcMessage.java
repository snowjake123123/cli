package com.huake.erp.hr.vo.dto.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;
import java.util.Map;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;

/**
 * 配置生效事务冻结的员工业务日重算消息。
 *
 * @author lwk
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("考勤配置重算消息")
public class HrAttConfigRecalcMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 租户ID。
     */
    @ApiModelProperty("租户ID")
    private Long tenantId;

    /**
     * 组织ID。
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 上海业务日期，yyyy-MM-dd，不是消费当天。
     */
    @ApiModelProperty("业务日期，yyyy-MM-dd")
    private String businessDate;

    /**
     * 稳定考勤组ID，无组任务为空。
     */
    @ApiModelProperty("稳定考勤组ID")
    private Long groupId;

    /**
     * 冻结的目标快照ID，无组任务为空。
     */
    @ApiModelProperty("目标快照ID")
    private Long groupVersionId;

    /**
     * 冻结的快照生效修订，无组任务为空。
     */
    @ApiModelProperty("生效修订号")
    private Long groupVersionNo;

    /**
     * 同一业务日、同一目标快照的员工集合。
     */
    @ApiModelProperty("组织用户ID集合")
    private List<Long> userIds;

    /**
     * 日志来源描述，不作为权限或重试水位。
     */
    @ApiModelProperty("配置变化来源")
    private String reason;

    /**
     * 原配置业务ID，仅用于日志。
     */
    @ApiModelProperty("原配置业务ID")
    private Long changeId;

    /**
     * 同一配置事务的日志关联键，不作为最新任务判定依据。
     */
    @ApiModelProperty("日志关联键")
    private String eventKey;

    /**
     * 目标登记时的人员摘要，供跨午夜消费使用；旧消息为空时沿用原装载方式。
     */
    private Map<Long, HrAttScopeOwnerVo> owners;

    /**
     * 目标登记时已经装载的入离职日期，空日期对象也保留以区分尚未装载。
     */
    private Map<Long, HrEmployeeJobHistory> personnelDates;

    /**
     * 登记时按业务日期确定的考勤资格，供跨日清理任务保持原判定。
     */
    private Map<Long, Boolean> personnelEligibility;

    /**
     * 是否为首次部分失败后登记的失败人员专用消息；专用消息失败时由原MQ继续退避重试。
     */
    @ApiModelProperty("是否为失败人员专用重试消息")
    private Boolean failedUserRetry;
}
