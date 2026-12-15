package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchRespDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairIssueRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairModeStatRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairTaskRespVo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLongArray;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 统一补修入口的权限、范围与幂等测试，所有数据访问均 Mock。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@ExtendWith(MockitoExtension.class)
class HistoricalInventoryRepairTaskServiceTest {

    @Mock
    private InventoryRepairTaskMapper tasks;
    @Mock
    private InventoryRepairItemMapper items;
    @Mock
    private HistoricalInventoryRepairPersistService persist;
    @Mock
    private HistoricalInventoryRepairRecoveryPersistService recoveryPersist;
    @Mock
    private HistoricalInventoryRepairRecoveryService recovery;
    @Mock
    private MigrationWmsClient remote;
    @Mock
    private HistoricalInventoryRepairLocalService local;
    @Captor
    private ArgumentCaptor<LambdaQueryWrapper<InventoryRepairItem>> itemCondition;
    private HistoricalInventoryRepairTaskService service;
    private MockedStatic<RedissonUtil> redis;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "unit-test"), InventoryRepairTask.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "item-test"), InventoryRepairItem.class);
        service = new HistoricalInventoryRepairTaskService(tasks, items, persist, recoveryPersist, recovery,
                remote, new MigrationDigestService(), local);
        redis = mockStatic(RedissonUtil.class);
        redis.when(() -> RedissonUtil.tryLock(anyString(), eq(0), eq(TimeUnit.SECONDS))).thenReturn(true);
        SecurityUtil.setUser(SecurityUserInfo.build(10L, 20L, 30L));
    }

    @AfterEach
    void tearDown() {
        SecurityUtil.clearUser();
        service.shutdown();
        redis.close();
    }

    @Test
    void submitOnlyPersistsQueueAndNeverCallsRemoteInline() {
        doAnswer(call -> {
            call.getArgument(0, InventoryRepairTask.class).setId(100L);
            return 1;
        }).when(tasks).insert(any(InventoryRepairTask.class));
        var response = service.submit(request());
        assertEquals(100L, response.getId());
        assertEquals(0, response.getStatus());
        verify(remote, never()).processReceiptBatchRepair(any());
    }

    @Test
    void sameKeyAndSamePayloadReturnsOriginalTask() {
        service.submit(request());
        ArgumentCaptor<InventoryRepairTask> saved = ArgumentCaptor.forClass(InventoryRepairTask.class);
        verify(tasks).insert(saved.capture());
        saved.getValue().setId(100L);
        when(tasks.selectOne(any())).thenReturn(saved.getValue());
        assertEquals(100L, service.submit(request()).getId());
        var conflicting = request();
        conflicting.setSkuPdIds(List.of(41L));
        assertThrows(ServiceException.class, () -> service.submit(conflicting));
    }

    @Test
    void otherOrganizationCannotSubmit() {
        var request = request();
        request.setOrgId(21L);
        assertThrows(ServiceException.class, () -> service.submit(request));
        verify(tasks, never()).insert(any(InventoryRepairTask.class));
    }

    @Test
    void noScopeCannotAccidentallyBecomeFullDatabaseRepair() {
        var request = request();
        request.setSkuPdIds(List.of());
        assertThrows(ServiceException.class, () -> service.submit(request));
    }

    @Test
    void unauthenticatedOperatorCannotSubmitOrQuery() {
        SecurityUtil.clearUser();
        assertThrows(ServiceException.class, () -> service.submit(request()));
        assertThrows(ServiceException.class, () -> service.status(100L));
    }

    @Test
    void waitingReconciliationStaysUnfinishedAndOnlyTerminalStatusesFinish() {
        InventoryRepairTask task = waitingTask();
        when(tasks.selectOne(any())).thenReturn(task);
        assertEquals(5, service.status(100L).getStatus());
        assertFalse(service.status(100L).getFinished());
        for (int status = 0; status <= 4; status++) {
            task.setStatus(status);
            assertEquals(status >= 2, service.status(100L).getFinished());
        }
        verify(remote, never()).processReceiptBatchRepair(any());
    }

    @Test
    void authenticatedOperatorDoesNotRequireExtraWhitelistConfiguration() {
        SecurityUtil.setUser(SecurityUserInfo.build(10L, 20L, 31L));
        assertEquals(0, service.submit(request()).getStatus());
        verify(tasks).insert(any(InventoryRepairTask.class));
    }

    @Test
    void executeRequiresExistingCompletedPreview() {
        var request = request();
        request.setMode(1);
        request.setPrecheckTaskId(99L);
        assertThrows(ServiceException.class, () -> service.submit(request));
        verify(tasks, never()).insert(any(InventoryRepairTask.class));
    }

    @Test
    void unknownRemotePageIsQueriedWithoutRepeatingBusinessProcess() {
        InventoryRepairTask task = waitingTask();
        InventoryRepairBatchRespDto unconfirmed = new InventoryRepairBatchRespDto();
        unconfirmed.setItems(List.of());
        unconfirmed.setFinished(false);
        when(remote.queryReceiptBatchRepair(any())).thenReturn(BaseResult.ofSuccess(unconfirmed));
        ReflectionTestUtils.invokeMethod(service, "recoverOnePage", task, false);
        verify(remote).queryReceiptBatchRepair(any());
        verify(remote, never()).processReceiptBatchRepair(any());
        verify(persist, never()).acceptPage(any(), any(), any());
    }

    @Test
    void durableEmptyRemoteReceiptCanRecoverLostResponse() {
        InventoryRepairTask task = waitingTask();
        when(tasks.update(any(), any())).thenReturn(1);
        InventoryRepairBatchRespDto confirmed = new InventoryRepairBatchRespDto();
        confirmed.setItems(List.of());
        confirmed.setNextCursorId(0L);
        confirmed.setFinished(true);
        when(remote.queryReceiptBatchRepair(any())).thenReturn(BaseResult.ofSuccess(confirmed));
        ReflectionTestUtils.invokeMethod(service, "recoverOnePage", task, false);
        verify(persist).acceptPage(task, confirmed, List.of(1, 2, 3));
        verify(remote, never()).processReceiptBatchRepair(any());
    }

    @Test
    void restartWithRunningPageQueriesBeforeAnyBusinessWrite() {
        InventoryRepairTask task = waitingTask();
        task.setStatus(1);
        when(tasks.update(any(), any())).thenReturn(1);
        InventoryRepairBatchRespDto unconfirmed = new InventoryRepairBatchRespDto();
        unconfirmed.setItems(List.of());
        unconfirmed.setFinished(false);
        when(remote.queryReceiptBatchRepair(any())).thenReturn(BaseResult.ofSuccess(unconfirmed));
        ReflectionTestUtils.invokeMethod(service, "execute", task);
        verify(remote).queryReceiptBatchRepair(any());
        verify(remote, never()).processReceiptBatchRepair(any());
        verify(persist).uncertain(any(), eq("REPAIR_REMOTE_RESULT_UNKNOWN"));
    }

    @Test
    void ecommerceRecoveryQueriesPersistedReceiptWithoutReloadingChangedErpMapping() {
        InventoryRepairTask task = waitingTask();
        task.setRepairType(5);
        task.setScopePayload("{\"skuPdIds\":[40],\"steps\":[1]}");
        when(tasks.update(any(), any())).thenReturn(1);
        InventoryRepairBatchRespDto confirmed = new InventoryRepairBatchRespDto();
        confirmed.setItems(List.of());
        confirmed.setNextCursorId(0L);
        confirmed.setFinished(true);
        when(remote.queryInventoryFactRepair(any())).thenReturn(BaseResult.ofSuccess(confirmed));
        ReflectionTestUtils.invokeMethod(service, "recoverOnePage", task, false);
        verify(remote).queryInventoryFactRepair(any());
        verify(remote, never()).processInventoryFactRepair(any());
        verify(local, never()).loadEcommerceScope(any());
        verify(persist).acceptPage(task, confirmed, List.of(1));
    }

    @Test
    void ownershipRecoveryQueriesReceiptWithoutReloadingLegacyIdentity() {
        InventoryRepairTask task = waitingTask();
        task.setRepairType(4);
        task.setScopePayload("{\"steps\":[1]}");
        when(tasks.update(any(), any())).thenReturn(1);
        InventoryRepairBatchRespDto confirmed = new InventoryRepairBatchRespDto();
        confirmed.setItems(List.of());
        confirmed.setNextCursorId(0L);
        confirmed.setFinished(true);
        when(remote.queryInventoryFactRepair(any())).thenReturn(BaseResult.ofSuccess(confirmed));
        ReflectionTestUtils.invokeMethod(service, "recoverOnePage", task, false);
        verify(remote).queryInventoryFactRepair(any());
        verify(local, never()).loadOwnershipScope(any());
        verify(remote, never()).processInventoryFactRepair(any());
        verify(persist).acceptPage(task, confirmed, List.of(1));
    }

    @Test
    void ownershipNewPageLoadsOriginalIdentityBeforeProcessing() {
        InventoryRepairTask task = waitingTask();
        task.setRepairType(4);
        task.setStatus(0);
        task.setScopePayload("{\"steps\":[1]}");
        when(tasks.update(any(), any())).thenReturn(1);
        InventoryRepairBatchRespDto confirmed = new InventoryRepairBatchRespDto();
        confirmed.setItems(List.of());
        confirmed.setNextCursorId(0L);
        confirmed.setFinished(true);
        when(remote.processInventoryFactRepair(any())).thenReturn(BaseResult.ofSuccess(confirmed));
        ReflectionTestUtils.invokeMethod(service, "execute", task);
        var sequence = inOrder(local, remote);
        sequence.verify(local).isLocal(4);
        sequence.verify(local).loadOwnershipScope(any());
        sequence.verify(remote).processInventoryFactRepair(any());
    }

    @Test
    void ownershipSourceReadFailureDoesNotWaitForUnsentBusinessReceipt() {
        InventoryRepairTask task = waitingTask();
        task.setRepairType(4);
        task.setStatus(0);
        task.setScopePayload("{\"steps\":[1]}");
        when(tasks.update(any(), any())).thenReturn(1);
        doThrow(new IllegalStateException("read failed")).when(local).loadOwnershipScope(any());
        ReflectionTestUtils.invokeMethod(service, "execute", task);
        verify(persist).failBeforeDispatch(eq(task), eq("REPAIR_SOURCE_READ_FAILED_BEFORE_DISPATCH"));
        verify(remote, never()).processInventoryFactRepair(any());
        verify(persist, never()).uncertain(any(), any());
    }

    @Test
    void allEightTypesNormalizeToTheirOwnStagesWithoutExecutingInline() {
        for (int type = 1; type <= 8; type++) {
            InventoryRepairSubmitReqVo request = request();
            request.setRepairType(type);
            request.setRequestKey("repair-type-" + type);
            service.submit(request);
            List<Integer> expected = type == 1 ? List.of(1, 2) : type == 8 ? List.of(1, 2, 3) : List.of(1);
            assertEquals(expected, request.getSteps());
        }
        verify(remote, never()).processReceiptBatchRepair(any());
        verify(remote, never()).processInventoryFactRepair(any());
        verify(local, never()).processPage(any(), any());
    }

    @Test
    void localPageUsesLocalAtomicServiceWithoutRemoteRepair() {
        InventoryRepairTask task = waitingTask();
        task.setRepairType(1);
        task.setStatus(0);
        when(tasks.update(any(), any())).thenReturn(1);
        when(local.isLocal(1)).thenReturn(true);
        ReflectionTestUtils.invokeMethod(service, "execute", task);
        verify(local).processPage(eq(task), any());
        verify(remote, never()).processReceiptBatchRepair(any());
        verify(remote, never()).processInventoryFactRepair(any());
        verify(persist, never()).acceptPage(any(), any(), any());
    }

    @Test
    void localUnknownPageNeverRepeatsBusinessOrOverwritesOriginalReason() {
        InventoryRepairTask task = waitingTask();
        task.setRepairType(1);
        task.setErrorCode("REPAIR_BUSINESS_CAS_FAILED");
        when(local.isLocal(1)).thenReturn(true);
        ReflectionTestUtils.invokeMethod(service, "recoverOnePage", task, false);
        ReflectionTestUtils.invokeMethod(service, "recoverOnePage", task, false);
        verify(local, never()).processPage(any(), any());
        verify(persist, never()).acceptPage(any(), any(), any());
        verify(persist, never()).uncertain(any(), any());
        assertEquals(5, task.getStatus());
        assertEquals("REPAIR_BUSINESS_CAS_FAILED", task.getErrorCode());
        verify(tasks, times(2)).update(any(), any());
    }

    @Test
    void restartedLocalExecutingPageRequiresReconciliationWithoutBusinessRetry() {
        InventoryRepairTask task = waitingTask();
        task.setRepairType(1);
        task.setStatus(1);
        when(tasks.update(any(), any())).thenReturn(1);
        when(local.isLocal(1)).thenReturn(true);
        ReflectionTestUtils.invokeMethod(service, "execute", task);
        verify(local, never()).processPage(any(), any());
        verify(persist).uncertain(any(), eq("REPAIR_LOCAL_RESULT_REQUIRES_RECONCILIATION"));
        verify(persist, never()).acceptPage(any(), any(), any());
    }

    @Test
    void failedPageUsesOriginalCursorWhenRecordingUnknownOutcome() {
        InventoryRepairTask task = waitingTask();
        task.setStatus(0);
        when(tasks.update(any(), any())).thenReturn(1);
        InventoryRepairBatchRespDto page = new InventoryRepairBatchRespDto();
        page.setItems(List.of());
        page.setFinished(true);
        page.setNextCursorId(0L);
        when(remote.processReceiptBatchRepair(any())).thenReturn(BaseResult.ofSuccess(page));
        doAnswer(call -> {
            InventoryRepairTask changing = call.getArgument(0);
            changing.setCurrentStep(1);
            changing.setCursorId(900L);
            throw new IllegalStateException("local transaction failed");
        }).when(persist).acceptPage(any(), any(), any());
        ReflectionTestUtils.invokeMethod(service, "execute", task);
        ArgumentCaptor<InventoryRepairTask> uncertain = ArgumentCaptor.forClass(InventoryRepairTask.class);
        verify(persist).uncertain(uncertain.capture(), eq("REPAIR_REMOTE_OR_LOCAL_RESULT_UNKNOWN"));
        assertEquals(0L, uncertain.getValue().getCursorId());
        assertEquals(0, uncertain.getValue().getCurrentStep());
    }

    @Test
    void latestItemsRequiresNormalLogin() {
        SecurityUtil.clearUser();
        assertThrows(ServiceException.class, service::latestItems);
        verify(items, never()).selectPage(any(), any());
    }

    @Test
    void latestItemsWithoutMasterFailsExplicitly() {
        assertThrows(ServiceException.class, service::latestItems);
        verify(items, never()).selectPage(any(), any());
    }

    @Test
    void latestItemsUsesDatabasePageAndIncludesOtherTenantChildAudit() {
        InventoryRepairTask master = waitingTask();
        master.setRepairType(0);
        when(tasks.selectOne(any())).thenReturn(master);
        InventoryRepairItem foreignItem = new InventoryRepairItem();
        foreignItem.setTaskId(201L);
        foreignItem.setTenantId(80L);
        foreignItem.setOrgId(90L);
        Page<InventoryRepairItem> databasePage = new Page<>(1, 100, 234);
        databasePage.setRecords(List.of(foreignItem));
        when(items.selectPage(any(), any())).thenReturn(databasePage);
        var response = service.latestItems();
        assertEquals(234, response.getTotal());
        assertEquals(100, response.getSize());
        assertEquals(201L, response.getRecords().get(0).getTaskId());
        verify(items).selectPage(any(), itemCondition.capture());
        String sql = itemCondition.getValue().getSqlSegment();
        assertTrue(sql.contains("global-100-%"));
        assertFalse(sql.contains("tenant_id ="));
        assertFalse(sql.contains("org_id ="));
    }

    @Test
    void drainProcessesNextQueuePageImmediatelyAndBacksOffOnlyWhenEmpty() {
        InventoryRepairTask task = waitingTask();
        task.setRepairType(1);
        task.setStatus(0);
        when(tasks.selectRunnableTasks(null)).thenReturn(List.of(task)).thenReturn(List.of());
        when(tasks.selectRunnableTasks(task)).thenReturn(List.of(task));
        when(tasks.update(any(), any())).thenReturn(1);
        when(local.isLocal(1)).thenReturn(true);
        ReflectionTestUtils.setField(service, "schedulerEnabled", true);
        assertEquals(false, ReflectionTestUtils.invokeMethod(service, "processSlotPage", 0));
        verify(local).processPage(eq(task), any());
        verify(tasks, times(2)).selectRunnableTasks(null);
        verify(tasks).selectRunnableTasks(task);
        verify(persist).markStale(any());
        AtomicLongArray idleUntil = (AtomicLongArray) ReflectionTestUtils.getField(service, "idleUntilNanos");
        assertEquals(4, idleUntil.length());
        assertTrue(idleUntil.get(0) > System.nanoTime());
        assertEquals(0L, idleUntil.get(1));
        assertEquals(0L, idleUntil.get(2));
        assertEquals(0L, idleUntil.get(3));
        redis.verify(() -> RedissonUtil.unlock("wms:inventory-repair:worker:slot:0"), times(2));
        redis.verify(() -> RedissonUtil.unlock("wms:inventory-repair:worker:org:10:20"));
    }

    @Test
    void structuredIssuesExposeAllCodesSourcesValuesAndSuggestions() {
        InventoryRepairItem row = new InventoryRepairItem();
        row.setStatus(3);
        row.setAfterPayload("{\"issues\":[{\"code\":\"A\",\"sourceId\":51,\"field\":\"batchId\","
                + "\"targetValue\":7,\"sourceValue\":8,\"suggestion\":\"核对来源\"},{\"code\":\"B\"}]}");
        var issues = ReflectionTestUtils.<List<InventoryRepairIssueRespVo>>invokeMethod(service, "issues", row);
        assertEquals(2, issues.size());
        assertEquals(51L, issues.get(0).getSourceId());
        assertEquals("batchId", issues.get(0).getField());
        assertEquals(7, issues.get(0).getTargetValue());
        assertEquals(8, issues.get(0).getSourceValue());
        assertEquals("核对来源", issues.get(0).getSuggestion());
    }

    @Test
    void oldIssueDetailsPreserveReasonWithoutInventingSourceValues() {
        InventoryRepairItem row = new InventoryRepairItem();
        row.setStatus(3);
        row.setReasonCode("REPAIR_SOURCE_MISSING");
        row.setAfterPayload("{}");
        var issues = ReflectionTestUtils.<List<InventoryRepairIssueRespVo>>invokeMethod(service, "issues", row);
        assertEquals("REPAIR_SOURCE_MISSING", issues.get(0).getCode());
        assertEquals(null, issues.get(0).getSourceValue());
        assertTrue(issues.get(0).getSuggestion().contains("不能将旧记录视为已重新判定"));
    }

    @Test
    void issueStatsSeparatePreviewExecutionBlockedAndFailedAndExposeIncompleteCoverage() {
        InventoryRepairModeStatRespVo preview = modeStats(0, 2L, 3L);
        InventoryRepairModeStatRespVo execution = modeStats(1, 4L, 5L);
        execution.setIncompleteTaskCount(1L);
        when(items.selectModeStats(100L)).thenReturn(List.of(preview, execution));
        when(items.selectReasonStats(100L)).thenReturn(List.of());
        InventoryRepairTaskRespVo response = new InventoryRepairTaskRespVo();
        response.setId(100L);
        service.enrichIssueStats(response);
        assertEquals(2L, response.getPreviewBlockedObjectCount());
        assertEquals(3L, response.getPreviewFailedObjectCount());
        assertEquals(4L, response.getExecutionBlockedObjectCount());
        assertEquals(5L, response.getExecutionFailedObjectCount());
        assertEquals(false, response.getDiagnosticsComplete());
    }

    @Test
    void safeInternalCauseCodeIsPreservedWithoutChangingUnknownOutcomeProtocol() {
        var task = waitingTask();
        task.setRepairType(1);
        task.setStatus(0);
        when(tasks.update(any(), any())).thenReturn(1);
        when(local.isLocal(1)).thenReturn(true);
        doAnswer(call -> {
            throw new IllegalStateException("wrapper", new IllegalStateException("REPAIR_COST_CAS_CONFLICT"));
        })
                .when(local).processPage(any(), any());
        ReflectionTestUtils.invokeMethod(service, "execute", task);
        verify(persist).uncertain(any(), eq("REPAIR_COST_CAS_CONFLICT"));
    }

    @Test
    void databaseMessagesAreNotExposedAsSafeErrorCodes() {
        assertEquals("REPAIR_REMOTE_OR_LOCAL_RESULT_UNKNOWN",
                ReflectionTestUtils.invokeMethod(service, "safeErrorCode", new IllegalStateException("Unknown column secret_field")));
        assertEquals("TRANSFER_SOURCE_MISSING",
                ReflectionTestUtils.invokeMethod(service, "safeErrorCode", new IllegalStateException("TRANSFER_SOURCE_MISSING")));
    }

    private InventoryRepairModeStatRespVo modeStats(int mode, Long blocked, Long failed) {
        InventoryRepairModeStatRespVo stats = new InventoryRepairModeStatRespVo();
        stats.setMode(mode);
        stats.setBlockedObjectCount(blocked);
        stats.setFailedObjectCount(failed);
        stats.setScannedObjectCount(10L);
        stats.setSummarizedObjectCount(10L);
        stats.setIncompleteTaskCount(0L);
        return stats;
    }

    private InventoryRepairTask waitingTask() {
        InventoryRepairTask task = new InventoryRepairTask();
        task.setId(100L);
        task.setRepairType(8);
        task.setTenantId(10L);
        task.setOrgId(20L);
        task.setCreateBy(30L);
        task.setMode(1);
        task.setPrecheckTaskId(99L);
        task.setStatus(5);
        task.setCurrentStep(0);
        task.setCursorId(0L);
        task.setScopePayload("{\"skuPdIds\":[40],\"steps\":[1,2,3]}");
        return task;
    }

    private InventoryRepairSubmitReqVo request() {
        InventoryRepairSubmitReqVo request = new InventoryRepairSubmitReqVo();
        request.setOrgId(20L);
        request.setRepairType(8);
        request.setMode(0);
        request.setRequestKey("repair-test");
        request.setSkuPdIds(List.of(40L));
        return request;
    }
}
