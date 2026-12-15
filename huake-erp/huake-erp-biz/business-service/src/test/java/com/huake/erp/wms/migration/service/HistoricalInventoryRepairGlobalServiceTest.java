package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.InventoryRepairScope;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 无参全库编排的范围、阶段和未知结果恢复测试；数据库、Redis及远程均Mock。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@ExtendWith(MockitoExtension.class)
class HistoricalInventoryRepairGlobalServiceTest {
    @Mock
    private InventoryRepairTaskMapper tasks;
    @Mock
    private HistoricalInventoryRepairTaskService taskService;
    @Mock
    private HistoricalInventoryRepairScopeService scopes;
    @Mock
    private HistoricalInventoryRepairClosureProofService closureProofService;
    @Mock
    private HistoricalInventoryRepairCostFlowService costFlowService;
    @Captor
    private ArgumentCaptor<LambdaQueryWrapper<InventoryRepairTask>> taskCondition;
    private HistoricalInventoryRepairGlobalService service;
    private MockedStatic<RedissonUtil> redis;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "global-test"), InventoryRepairTask.class);
        service = new HistoricalInventoryRepairGlobalService(tasks, taskService, scopes,
                new MigrationDigestService(), closureProofService, costFlowService);
        redis = mockStatic(RedissonUtil.class);
        redis.when(() -> RedissonUtil.tryLock("wms:inventory-repair:global", 0, TimeUnit.SECONDS)).thenReturn(true);
        SecurityUtil.setUser(SecurityUserInfo.build(10L, 20L, 30L));
    }

    @AfterEach
    void tearDown() {
        redis.close();
        SecurityUtil.clearUser();
    }

    @Test
    void noBusinessParametersCreatesPersistedFullDatabaseMaster() {
        when(scopes.listScopes()).thenReturn(List.of());
        doAnswer(call -> {
            call.getArgument(0, InventoryRepairTask.class).setId(100L);
            return 1;
        }).when(tasks).insert(any(InventoryRepairTask.class));
        assertEquals(100L, service.run().getId());
        ArgumentCaptor<InventoryRepairTask> saved = ArgumentCaptor.forClass(InventoryRepairTask.class);
        verify(tasks).insert(saved.capture());
        assertEquals(0, saved.getValue().getRepairType());
        assertEquals("[]", saved.getValue().getScopePayload());
        verify(taskService, never()).prepareForScope(any(), any(), any(), any());
    }

    @Test
    void unauthenticatedCallCannotStartFullDatabaseRepair() {
        SecurityUtil.clearUser();
        assertThrows(ServiceException.class, service::run);
        verify(scopes, never()).listScopes();
    }

    @Test
    void runningOrUncertainMasterIsReusedWithoutRediscovery() {
        InventoryRepairTask master = master(0);
        master.setStatus(5);
        when(tasks.selectOne(any())).thenReturn(master);
        assertEquals(100L, service.run().getId());
        verify(scopes, never()).listScopes();
        verify(tasks, never()).insert(any(InventoryRepairTask.class));
    }

    @Test
    void failedScopeDiscoveryCannotCreateApparentlySuccessfulEmptyMaster() {
        when(scopes.listScopes()).thenThrow(new IllegalStateException("remote unavailable"));
        assertThrows(IllegalStateException.class, service::run);
        verify(tasks, never()).insert(any(InventoryRepairTask.class));
    }

    @Test
    void everyStageCreatesFreshPrecheckWithActualScopeAndStableIdentity() {
        List<Integer> types = List.of(8, 8, 8, 1, 1, 2, 3, 4, 5, 6, 7);
        List<Integer> steps = List.of(1, 2, 3, 1, 2, 1, 1, 1, 1, 1, 1);
        when(tasks.update(any(), any())).thenReturn(1);
        when(tasks.selectList(any())).thenReturn(List.of());
        for (int index = 0; index < types.size(); index++) {
            advanceOne(master(index));
        }
        ArgumentCaptor<InventoryRepairSubmitReqVo> requests = ArgumentCaptor.forClass(InventoryRepairSubmitReqVo.class);
        ArgumentCaptor<InventoryRepairScope> actualScopes = ArgumentCaptor.forClass(InventoryRepairScope.class);
        verify(taskService, times(11)).prepareForScope(requests.capture(), actualScopes.capture(), eq(30L), isNull());
        for (int index = 0; index < types.size(); index++) {
            InventoryRepairSubmitReqVo request = requests.getAllValues().get(index);
            assertEquals(80L, actualScopes.getAllValues().get(index).getTenantId());
            assertEquals(90L, actualScopes.getAllValues().get(index).getOrgId());
            assertEquals(types.get(index), request.getRepairType());
            assertEquals(List.of(steps.get(index)), request.getSteps());
            assertEquals(0, request.getMode());
            assertEquals(Boolean.TRUE, request.getAllOrg());
            assertEquals("global-100-" + index + "-0-0", request.getRequestKey());
        }
    }

    @Test
    void uncertainChildWaitsWithoutSubmittingNewPrecheckOrExecution() {
        InventoryRepairTask child = completed(0, 0, 5);
        InventoryRepairTask master = master(0);
        when(tasks.selectList(any())).thenReturn(List.of(child));
        when(tasks.update(any(), any())).thenReturn(1);
        advanceOne(master);
        assertEquals(5, master.getStatus());
        assertEquals(0L, master.getCursorId());
        verify(taskService, never()).prepareForScope(any(), any(), any(), any());
    }

    @Test
    void childPollingReadsOnlyIdentityStateAndCommittedCounts() {
        InventoryRepairTask child = completed(0, 0, 1);
        when(tasks.selectList(any())).thenReturn(List.of(child));
        ReflectionTestUtils.invokeMethod(service, "stageChildren", master(0));
        verify(tasks).selectList(taskCondition.capture());
        assertEquals("id,tenant_id,org_id,request_key,mode,status,repair_type,scope_payload,"
                + "scanned_count,repaired_count,skipped_count,blocked_count", taskCondition.getValue().getSqlSelect());
    }

    @Test
    void executionReferencesCompletedPrecheckFromSameStage() {
        InventoryRepairTask precheck = completed(1, 0, 3);
        when(tasks.selectList(any())).thenReturn(List.of(precheck));
        when(tasks.update(any(), any())).thenReturn(1);
        advanceOne(master(1));
        ArgumentCaptor<InventoryRepairSubmitReqVo> request = ArgumentCaptor.forClass(InventoryRepairSubmitReqVo.class);
        ArgumentCaptor<InventoryRepairScope> actualScope = ArgumentCaptor.forClass(InventoryRepairScope.class);
        verify(taskService).prepareForScope(request.capture(), actualScope.capture(), eq(30L), eq(precheck));
        assertEquals(80L, actualScope.getValue().getTenantId());
        assertEquals(90L, actualScope.getValue().getOrgId());
        assertEquals(1, request.getValue().getMode());
        assertEquals(200L, request.getValue().getPrecheckTaskId());
        assertEquals(List.of(2), request.getValue().getSteps());
        assertEquals("global-100-1-0-1", request.getValue().getRequestKey());
    }

    @Test
    void emptyScopeSnapshotEndsExplicitlyWithoutBusinessTask() {
        InventoryRepairTask master = master(0);
        master.setScopePayload("[]");
        when(tasks.update(any(), any())).thenReturn(1);
        advanceOne(master);
        assertEquals(2, master.getStatus());
        verify(taskService, never()).prepareForScope(any(), any(), any(), any());
    }

    @Test
    void completedExecutionAdvancesScopeBeforeAdvancingStage() {
        InventoryRepairTask master = master(0);
        master.setScopePayload("[{\"tenantId\":80,\"orgId\":90},{\"tenantId\":81,\"orgId\":91}]");
        InventoryRepairTask precheck = completed(0, 0, 2);
        InventoryRepairTask execution = completed(0, 1, 2);
        when(tasks.selectList(any())).thenReturn(List.of(precheck, execution));
        when(tasks.update(any(), any())).thenReturn(1);
        advanceOne(master);
        assertEquals(0, master.getCurrentStep());
        assertEquals(1L, master.getCursorId());
        assertEquals(2L, master.getRepairedCount());
    }

    @Test
    void lastScopeCompletionStartsNextStageWithFreshScopeCursor() {
        InventoryRepairTask master = master(0);
        InventoryRepairTask precheck = completed(0, 0, 2);
        InventoryRepairTask execution = completed(0, 1, 2);
        when(tasks.selectList(any())).thenReturn(List.of(precheck, execution));
        when(tasks.update(any(), any())).thenReturn(1);
        advanceOne(master);
        assertEquals(1, master.getCurrentStep());
        assertEquals(0L, master.getCursorId());
    }

    @Test
    void failedPrecheckSkipsOnlyItsScopeWithoutExecuting() {
        InventoryRepairTask master = master(0);
        when(tasks.selectList(any())).thenReturn(List.of(completed(0, 0, 4)));
        when(tasks.update(any(), any())).thenReturn(1);
        advanceOne(master);
        assertEquals(1, master.getCurrentStep());
        assertEquals(1L, master.getBlockedCount());
        verify(taskService, never()).prepareForScope(any(), any(), any(), any());
    }

    @Test
    void failedExecutionRemainsFailureAtLastStage() {
        InventoryRepairTask master = master(10);
        InventoryRepairTask failed = completed(10, 1, 4);
        failed.setRepairedCount(0L);
        when(tasks.selectList(any())).thenReturn(List.of(completed(10, 0, 2), failed));
        when(tasks.update(any(), any())).thenReturn(1);
        advanceOne(master);
        assertEquals(4, master.getStatus());
        assertEquals(1L, master.getBlockedCount());
    }

    @Test
    void emptySuccessfulPrecheckSkipsEmptyExecutionButKeepsProgress() {
        InventoryRepairTask master = master(0);
        InventoryRepairTask precheck = completed(0, 0, 2);
        precheck.setScannedCount(0L);
        when(tasks.selectList(any())).thenReturn(List.of(precheck));
        when(tasks.update(any(), any())).thenReturn(1);
        advanceOne(master);
        assertEquals(1, master.getCurrentStep());
        verify(taskService, never()).prepareForScope(any(), any(), any(), any());
    }

    @Test
    void latestWithoutParametersReturnsLatestMasterAcrossAuthenticatedOrganization() {
        InventoryRepairTask master = master(0);
        master.setTenantId(80L);
        master.setOrgId(90L);
        when(tasks.selectOne(any())).thenReturn(master);
        assertEquals(100L, service.latest().getId());
    }

    @Test
    void latestWithoutMasterDoesNotPretendAnEmptyRepairSucceeded() {
        assertThrows(ServiceException.class, service::latest);
    }

    private void advanceOne(InventoryRepairTask master) {
        ReflectionTestUtils.invokeMethod(service, "advanceMaster", master,
                JSON.parseArray(master.getScopePayload(), InventoryRepairScope.class));
    }

    /**
     * 批量阶段快照必须保留真实子任务身份，不能复用repairType=0的主任务代替预检和执行。
     */
    private InventoryRepairTask completed(int stage, int mode, int status) {
        InventoryRepairTask child = master(stage);
        child.setId(200L + mode);
        child.setRepairType(HistoricalInventoryRepairGlobalService.TYPES.get(stage));
        child.setTenantId(80L);
        child.setOrgId(90L);
        child.setMode(mode);
        child.setRequestKey("global-100-" + stage + "-0-" + mode);
        child.setStatus(status);
        child.setScannedCount(2L);
        child.setRepairedCount(2L);
        return child;
    }

    private InventoryRepairTask master(int stage) {
        InventoryRepairTask master = new InventoryRepairTask();
        master.setId(100L);
        master.setRepairType(0);
        master.setTenantId(10L);
        master.setOrgId(20L);
        master.setCreateBy(30L);
        master.setStatus(0);
        master.setCurrentStep(stage);
        master.setCursorId(0L);
        master.setScopePayload("[{\"tenantId\":80,\"orgId\":90}]");
        master.setScannedCount(0L);
        master.setRepairedCount(0L);
        master.setSkippedCount(0L);
        master.setBlockedCount(0L);
        return master;
    }
}
