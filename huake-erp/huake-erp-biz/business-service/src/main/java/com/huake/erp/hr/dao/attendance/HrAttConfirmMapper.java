package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.attendance.HrAttConfirm;
import com.huake.erp.hr.entity.attendance.HrAttConfirmCert;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshot;
import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshotDay;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmChangeDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmApplicationSourceDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmDaySourceDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmFactsDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmLeaveFactDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmOrgDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmMessageTaskDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmTravelSegmentDto;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCertExportReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCreateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmAppPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmCertRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmChangeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmOverviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmRevisionRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmVersionRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.time.LocalDate;
import java.util.List;

/**
 * 考勤确认主链路 Mapper。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Mapper
public interface HrAttConfirmMapper {

    /**
     * 查询详情基础信息，人员范围仍由统一权限片段限定。
     */
    HrAttConfirmDetailRespVo selectDetailHeader(@Param("reqVo") HrAttConfirmPageReqVo reqVo);

    /**
     * 数据库分页查询已发送版本，不将未发送底稿计入历史。
     */
    Page<HrAttConfirmVersionRespVo> selectVersions(Page<HrAttConfirmVersionRespVo> page,
                                                   @Param("reqVo") HrAttConfirmPageReqVo reqVo);

    /**
     * 数据库分页查询当前可见人员的数据修订。
     */
    Page<HrAttConfirmRevisionRespVo> selectRevisions(Page<HrAttConfirmRevisionRespVo> page,
                                                     @Param("reqVo") HrAttConfirmPageReqVo reqVo);

    Page<HrAttConfirmPageRespVo> selectPage(Page<HrAttConfirmPageRespVo> page,
                                            @Param("reqVo") HrAttConfirmPageReqVo reqVo);

    HrAttConfirmOverviewRespVo selectOverview(@Param("reqVo") HrAttConfirmPageReqVo reqVo);

    List<HrAttConfirmPageRespVo> selectExportPage(@Param("reqVo") HrAttConfirmPageReqVo reqVo,
                                                  @Param("beforeTime") Date beforeTime,
                                                  @Param("beforeId") Long beforeId,
                                                  @Param("limit") int limit);

    List<HrAttConfirmEmployee> selectEmployees(@Param("confirmId") Long confirmId,
                                               @Param("orgId") Long orgId,
                                               @Param("reqVo") HrAttConfirmPageReqVo reqVo);

    HrAttConfirm selectConfirm(@Param("id") Long id, @Param("orgId") Long orgId);

    HrAttConfirm selectConfirmByRequest(@Param("requestId") String requestId, @Param("orgId") Long orgId);

    /** 查询权限内所选员工ID，不以是否有考勤数据缩减权限校验范围。 */
    List<Long> selectScopeEmployeeIds(@Param("reqVo") HrAttConfirmCreateReqVo reqVo);

    /** 查询有月内正式日结果或已通过申请的确认人员，供预览、底稿和创建共用。 */
    List<HrAttConfirmEmployee> selectCandidateEmployees(@Param("reqVo") HrAttConfirmCreateReqVo reqVo);

    List<HrAttConfirmDaySourceDto> selectDaySources(@Param("orgId") Long orgId,
                                                    @Param("userId") Long userId,
                                                    @Param("statMonth") String statMonth,
                                                    @Param("paramVo") HrAttConfirmCreateReqVo paramVo);

    /**
     * 读取有效请假的逐日冻结分钟及当前钉钉来源的单日请假，供日结果未留存时长时补充。
     */
    List<HrAttConfirmDaySourceDto> selectLeaveDayMinutes(@Param("orgId") Long orgId,
                                                       @Param("userId") Long userId,
                                                       @Param("monthStart") String monthStart,
                                                       @Param("monthEnd") String monthEnd);

    /** 读取月内有效已通过的申请冻结时长，并识别跨日缺覆盖的请假；审核中申请不得进入统计。 */
    List<HrAttConfirmApplicationSourceDto> selectApplicationSources(@Param("orgId") Long orgId,
                                                                   @Param("userId") Long userId,
                                                                   @Param("monthStart") String monthStart,
                                                                   @Param("monthEnd") String monthEnd);

    HrAttConfirmFactsDto selectApplyFacts(@Param("orgId") Long orgId, @Param("userId") Long userId,
                                          @Param("monthStart") String monthStart, @Param("monthEnd") String monthEnd);

    int selectFieldPunchCount(@Param("orgId") Long orgId, @Param("userId") Long userId,
                              @Param("statMonth") String statMonth);

    List<HrAttConfirmTravelSegmentDto> selectTravelSegments(@Param("orgId") Long orgId,
                                                            @Param("userId") Long userId,
                                                            @Param("monthStart") String monthStart,
                                                            @Param("monthEnd") String monthEnd);

    List<HrAttConfirmLeaveFactDto> selectLeaveFacts(@Param("orgId") Long orgId,
                                                    @Param("userId") Long userId,
                                                    @Param("monthStart") String monthStart,
                                                    @Param("monthEnd") String monthEnd);

    /** 按已鉴权用户批次读取，空列表由SQL拒绝扩大范围。 */
    List<HrAttConfirmDaySourceDto> selectBatchDaySources(@Param("orgId") Long orgId, @Param("userIds") List<Long> userIds,
                                                         @Param("statMonth") String statMonth);

    /** 批量冻结请假分日分钟，结果携带userId。 */
    List<HrAttConfirmDaySourceDto> selectBatchLeaveDayMinutes(@Param("orgId") Long orgId, @Param("userIds") List<Long> userIds,
                                                              @Param("monthStart") String monthStart, @Param("monthEnd") String monthEnd);

    /** 批量读取缺失逐日覆盖的申请来源。 */
    List<HrAttConfirmApplicationSourceDto> selectBatchApplicationSources(@Param("orgId") Long orgId, @Param("userIds") List<Long> userIds,
                                                                         @Param("monthStart") String monthStart, @Param("monthEnd") String monthEnd);

    /** 批量读取用户申请次数及外勤次数。 */
    List<HrAttConfirmFactsDto> selectBatchApplyFacts(@Param("orgId") Long orgId, @Param("userIds") List<Long> userIds,
                                                    @Param("monthStart") String monthStart, @Param("monthEnd") String monthEnd);

    /** 批量读取冻结出差行程。 */
    List<HrAttConfirmTravelSegmentDto> selectBatchTravelSegments(@Param("orgId") Long orgId, @Param("userIds") List<Long> userIds,
                                                                 @Param("monthStart") String monthStart, @Param("monthEnd") String monthEnd);

    /** 批量读取假期分类汇总。 */
    List<HrAttConfirmLeaveFactDto> selectBatchLeaveFacts(@Param("orgId") Long orgId, @Param("userIds") List<Long> userIds,
                                                        @Param("monthStart") String monthStart, @Param("monthEnd") String monthEnd);

    int insertSnapshotLeave(@Param("id") Long id, @Param("snapshotId") Long snapshotId,
                            @Param("fact") HrAttConfirmLeaveFactDto fact,
                            @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    List<HrAttConfirmLeaveFactDto> selectSnapshotLeaves(@Param("snapshotId") Long snapshotId,
                                                        @Param("orgId") Long orgId);

    int insertRevision(@Param("id") Long id, @Param("confirmId") Long confirmId,
                       @Param("batchNo") String batchNo, @Param("fileName") String fileName,
                       @Param("fileSize") Integer fileSize, @Param("count") Integer count,
                       @Param("operatorId") Long operatorId, @Param("orgId") Long orgId,
                       @Param("tenantId") Long tenantId);

    int insertRevisionItem(@Param("id") Long id, @Param("revisionId") Long revisionId,
                           @Param("confirmEmployeeId") Long confirmEmployeeId,
                           @Param("userId") Long userId, @Param("employeeId") Long employeeId,
                           @Param("item") com.huake.erp.hr.vo.dto.attendance.HrAttConfirmRevisionItemDto item,
                           @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    int updateDraftDayField(@Param("snapshotId") Long snapshotId, @Param("item") com.huake.erp.hr.vo.dto.attendance.HrAttConfirmRevisionItemDto item,
                            @Param("orgId") Long orgId);

    int updateRevisedDraftSummary(@Param("snapshotId") Long snapshotId, @Param("revisionId") Long revisionId,
                                   @Param("orgId") Long orgId, @Param("addedLeaveCount") int addedLeaveCount,
                                   @Param("addedOutCount") int addedOutCount,
                                   @Param("attendedDates") List<LocalDate> attendedDates);

    /**
     * 查询指定发送快照实际采用的本人员修订明细，调用方已完成凭证鉴权。
     */
    List<HrAttConfirmRevisionRespVo> selectSnapshotRevisions(@Param("snapshotId") Long snapshotId, @Param("orgId") Long orgId);

    int updateDraftContentHash(@Param("snapshotId") Long snapshotId, @Param("hash") String hash,
                               @Param("orgId") Long orgId);

    HrAttConfirmEmployee selectEmployee(@Param("id") Long id, @Param("orgId") Long orgId,
                                        @Param("reqVo") HrAttConfirmPageReqVo reqVo);

    HrAttConfirmEmployee selectAppEmployee(@Param("id") Long id, @Param("orgId") Long orgId,
                                           @Param("userId") Long userId);

    /**
     * 员工确认时按本人身份锁定人员行，与重发及撤回串行。
     */
    HrAttConfirmEmployee selectAppEmployeeForUpdate(@Param("id") Long id, @Param("orgId") Long orgId,
                                                    @Param("userId") Long userId);

    @InterceptorIgnore(tenantLine = "true")
    List<HrAttConfirmOrgDto> selectPendingOrgs();

    List<HrAttConfirmEmployee> selectAutoDueEmployees(@Param("orgId") Long orgId, @Param("limit") Integer limit);

    List<HrAttConfirmEmployee> selectPendingLinks(@Param("orgId") Long orgId, @Param("retry") boolean retry,
                                                  @Param("limit") Integer limit);

    HrAttConfirmEmployee selectLinkEmployee(@Param("id") Long id, @Param("orgId") Long orgId);

    int updateScheduleLink(@Param("id") Long id, @Param("orgId") Long orgId,
                           @Param("snapshotId") Long snapshotId, @Param("scheduleId") Long scheduleId);

    int failScheduleLink(@Param("id") Long id, @Param("orgId") Long orgId,
                         @Param("snapshotId") Long snapshotId, @Param("reason") String reason);

    /** 同业务事务建立两个渠道任务，并切换当前通知批次。 */
    int insertMessageTasks(@Param("employee") HrAttConfirmEmployee employee, @Param("batchId") Long batchId,
                            @Param("popupId") Long popupId, @Param("appId") Long appId);

    /** 设置待发送批次，不执行外部推送。 */
    int updateMessageBatch(@Param("id") Long id, @Param("snapshotId") Long snapshotId,
                            @Param("orgId") Long orgId, @Param("batchId") Long batchId);

    List<HrAttConfirmMessageTaskDto> selectMessageTasks(@Param("orgId") Long orgId,
        @Param("retry") boolean retry, @Param("batchId") Long batchId, @Param("limit") int limit);

    HrAttConfirmMessageTaskDto selectMessageTaskForUpdate(@Param("id") Long id, @Param("orgId") Long orgId);

    /** 首次渲染后同时保存两渠道载荷，避免补偿重复写站内信。 */
    int prepareMessageTasks(@Param("batchId") Long batchId, @Param("orgId") Long orgId,
                             @Param("payload") String payload);

    int claimMessageTask(@Param("id") Long id, @Param("orgId") Long orgId, @Param("token") String token);

    int cancelEmployeeMessages(@Param("employeeId") Long employeeId, @Param("orgId") Long orgId);

    int cancelMessageTask(@Param("task") HrAttConfirmMessageTaskDto task);

    int finishMessageTask(@Param("task") HrAttConfirmMessageTaskDto task, @Param("success") boolean success,
                           @Param("reason") String reason);

    int refreshMessageBatchStatus(@Param("employeeId") Long employeeId, @Param("batchId") Long batchId,
                                   @Param("orgId") Long orgId);

    int failScheduleAction(@Param("employee") HrAttConfirmEmployee employee, @Param("reason") String reason);

    HrAttConfirmEmployee selectAutoEmployeeForUpdate(@Param("id") Long id, @Param("orgId") Long orgId);

    int updateAutoConfirm(@Param("id") Long id, @Param("orgId") Long orgId,
                          @Param("sendTimes") Integer sendTimes, @Param("snapshotId") Long snapshotId);

    HrAttConfirmEmployee selectEmployeeForUpdate(@Param("id") Long id, @Param("orgId") Long orgId,
                                                 @Param("reqVo") HrAttConfirmPageReqVo reqVo);

    HrAttConfirmSnapshot selectSnapshot(@Param("confirmEmployeeId") Long confirmEmployeeId,
                                        @Param("sendTimes") Integer sendTimes,
                                        @Param("orgId") Long orgId);

    HrAttConfirmSnapshot selectSnapshotById(@Param("snapshotId") Long snapshotId,
                                            @Param("orgId") Long orgId);

    List<HrAttConfirmSnapshotDay> selectSnapshotDays(@Param("snapshotId") Long snapshotId,
                                                     @Param("orgId") Long orgId);

    /**
     * 凭证缺班次时批量读取与原快照相符且未被后续覆盖的导入班次，仅用于展示副本。
     */
    List<HrAttConfirmSnapshotDay> selectImportedSnapshotShifts(@Param("snapshotId") Long snapshotId,
                                                              @Param("orgId") Long orgId);

    int deleteDraftDays(@Param("snapshotId") Long snapshotId, @Param("orgId") Long orgId);

    int deleteDraftLeaves(@Param("snapshotId") Long snapshotId, @Param("orgId") Long orgId);

    int deleteDraft(@Param("confirmEmployeeId") Long confirmEmployeeId, @Param("orgId") Long orgId);

    Page<HrAttConfirmAppPageRespVo> selectAppPage(Page<HrAttConfirmAppPageRespVo> page,
                                                  @Param("orgId") Long orgId,
                                                  @Param("userId") Long userId);

    HrAttConfirmCertRespVo selectCert(@Param("confirmEmployeeId") Long confirmEmployeeId,
                                      @Param("sendTimes") Integer sendTimes,
                                      @Param("orgId") Long orgId);

    /**
     * 按名称或月份分页查询本人的有效凭证及当前已发送无凭证记录，不含撤回版本。
     */
    Page<HrAttConfirmCertRespVo> selectMyCerts(Page<HrAttConfirmCertRespVo> page,
                                               @Param("orgId") Long orgId,
                                               @Param("userId") Long userId,
                                               @Param("keyword") String keyword);

    Page<HrAttConfirmCertRespVo> selectAdminCerts(Page<HrAttConfirmCertRespVo> page,
                                                  @Param("reqVo") HrAttConfirmPageReqVo reqVo);

    List<HrAttConfirmCertRespVo> selectAdminCertExport(@Param("reqVo") HrAttConfirmCertExportReqVo reqVo,
                                                       @Param("beforeTime") Date beforeTime,
                                                       @Param("beforeId") Long beforeId,
                                                       @Param("limit") int limit);

    HrAttConfirmCertRespVo selectAdminCert(@Param("certId") Long certId,
                                           @Param("reqVo") HrAttConfirmPageReqVo reqVo);

    int insertConfirm(HrAttConfirm entity);

    int insertEmployee(HrAttConfirmEmployee entity);

    int insertSnapshot(HrAttConfirmSnapshot entity);

    int insertSnapshotDay(HrAttConfirmSnapshotDay entity);

    int updateEmployeeSend(@Param("id") Long id, @Param("orgId") Long orgId,
                           @Param("operatorId") Long operatorId, @Param("snapshotId") Long snapshotId,
                           @Param("sendTimes") Integer sendTimes, @Param("sendTime") Date sendTime,
                           @Param("planAutoConfirmTime") Date planAutoConfirmTime,
                           @Param("scheduleTime") Date scheduleTime);

    int updateSendFailure(@Param("id") Long id, @Param("orgId") Long orgId,
                          @Param("reason") String reason);

    /** 按页面查看的快照和下发次数撤回，防止旧页面操作新版。 */
    int updateEmployeeWithdraw(@Param("id") Long id, @Param("orgId") Long orgId,
                               @Param("operatorId") Long operatorId, @Param("reason") String reason,
                               @Param("snapshotId") Long snapshotId, @Param("sendTimes") Integer sendTimes);

    List<HrAttConfirmEmployee> selectCancelledSchedules(@Param("orgId") Long orgId, @Param("retry") boolean retry,
                                                         @Param("limit") Integer limit);

    List<HrAttConfirmEmployee> selectConfirmedSchedules(@Param("orgId") Long orgId, @Param("retry") boolean retry,
                                                         @Param("limit") Integer limit);

    int completeScheduleLink(@Param("id") Long id, @Param("orgId") Long orgId,
                             @Param("scheduleId") Long scheduleId);

    int clearCancelledSchedule(@Param("id") Long id, @Param("orgId") Long orgId,
                               @Param("scheduleId") Long scheduleId);

    /** 按已核对的快照和下发次数确认，仅更新本人未确认的有效发送版本。 */
    int updateEmployeeConfirm(@Param("id") Long id, @Param("orgId") Long orgId,
                              @Param("userId") Long userId, @Param("confirmType") Integer confirmType,
                              @Param("snapshotId") Long snapshotId, @Param("sendTimes") Integer sendTimes);

    int updateRemindPending(@Param("id") Long id, @Param("orgId") Long orgId,
                            @Param("snapshotId") Long snapshotId);

    int insertCert(HrAttConfirmCert entity);

    /** 只失效指定发送快照的凭证，不扩散到同人员的其他发送版本。 */
    int invalidateCert(@Param("confirmEmployeeId") Long confirmEmployeeId, @Param("snapshotId") Long snapshotId,
                       @Param("orgId") Long orgId, @Param("reason") String reason,
                       @Param("operatorId") Long operatorId);

    List<HrAttConfirmEmployee> selectActiveByUserMonth(@Param("orgId") Long orgId,
                                                       @Param("userId") Long userId,
                                                       @Param("statMonth") String statMonth);

    int insertChange(@Param("id") Long id, @Param("employee") HrAttConfirmEmployee employee,
                      @Param("oldHash") String oldHash, @Param("affectedDates") String affectedDates,
                      @Param("triggerType") Integer triggerType, @Param("source") String source);

    List<HrAttConfirmChangeDto> selectPendingChanges(@Param("orgId") Long orgId, @Param("retry") boolean retry,
                                                     @Param("limit") Integer limit);

    HrAttConfirmChangeDto selectChangeForUpdate(@Param("id") Long id, @Param("orgId") Long orgId);

    /** 定位变化所属人员后先锁人员，再锁变化，避免与撤回、重发逆序。 */
    HrAttConfirmChangeDto selectChange(@Param("id") Long id, @Param("orgId") Long orgId);

    int updateAutoWithdrawPending(@Param("id") Long id, @Param("snapshotId") Long snapshotId,
                                  @Param("orgId") Long orgId);

    int updateAutoWithdrawNoDiff(@Param("id") Long id, @Param("snapshotId") Long snapshotId,
                                 @Param("orgId") Long orgId);

    int updateAutoWithdrawDone(@Param("id") Long id, @Param("snapshotId") Long snapshotId,
                               @Param("orgId") Long orgId);

    int updateAutoWithdrawFailed(@Param("id") Long id, @Param("snapshotId") Long snapshotId,
                                 @Param("orgId") Long orgId);

    int finishChange(@Param("id") Long id, @Param("orgId") Long orgId,
                     @Param("status") Integer status, @Param("newHash") String newHash);

    int failChange(@Param("id") Long id, @Param("orgId") Long orgId,
                   @Param("reason") String reason);

    int countPendingChangesForEmployee(@Param("confirmEmployeeId") Long confirmEmployeeId,
                                       @Param("snapshotId") Long snapshotId, @Param("orgId") Long orgId);

    /** 人员行锁内关闭指定旧发送版本的未结变化，保留历史记录。 */
    int closeSnapshotChanges(@Param("confirmEmployeeId") Long confirmEmployeeId,
                              @Param("snapshotId") Long snapshotId, @Param("orgId") Long orgId);

    Page<HrAttConfirmChangeRespVo> selectFailedChanges(Page<HrAttConfirmChangeRespVo> page,
                                                       @Param("reqVo") HrAttConfirmPageReqVo reqVo);

    HrAttConfirmChangeRespVo selectAdminFailedChange(@Param("id") Long id,
                                                     @Param("reqVo") HrAttConfirmPageReqVo reqVo);

    int retryChange(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 当前筛选及权限下按人员主键游标读取，未发送人员也保留。
     */
    List<HrAttConfirmEmployee> selectExportEmployees(@Param("reqVo") HrAttConfirmPageReqVo request,
                                                     @Param("confirmId") Long confirmId, @Param("afterId") Long afterId, @Param("limit") int limit);

    /**
     * 启用假期及本次导出历史类型，保持类型ID独立。
     */
    List<HrAttConfirmLeaveFactDto> selectExportLeaveTypes(@Param("reqVo") HrAttConfirmPageReqVo request);

    /**
     * 失效凭证固化触发来源及撤回类型。
     */
    int freezeInvalidSource(@Param("snapshotId") Long snapshotId, @Param("orgId") Long orgId,
                            @Param("withdrawType") int withdrawType, @Param("source") String source);

    /**
     * 已鉴权发送快照对应的实际凭证，不查询签名图片。
     */
    HrAttConfirmCertRespVo selectExportCurrentCert(@Param("snapshotId") Long snapshotId,
                                                   @Param("reqVo") HrAttConfirmPageReqVo request);

    /**
     * 考勤设置的启用假期默认顺序。
     */
    List<HrAttConfirmLeaveFactDto> selectEnabledExportLeaveTypes(@Param("orgId") Long orgId);

    /**
     * 变化发生时固化申请类型及单号，不在历史凭证下载时查最新申请。
     */
    String selectApplyChangeSource(@Param("id") Long id, @Param("orgId") Long orgId);
}
