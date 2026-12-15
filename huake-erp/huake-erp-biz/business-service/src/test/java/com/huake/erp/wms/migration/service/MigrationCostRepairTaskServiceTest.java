package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.MigrationCostRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 本地成本执行器单测：全部Mapper、远程和审计Mock，不访问业务数据库。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@ExtendWith(MockitoExtension.class)
class MigrationCostRepairTaskServiceTest {
    @Mock
    private MigrationCostRepairTaskMapper mapper;
    @Mock
    private InventoryRepairItemMapper items;
    @Mock
    private MigrationWmsClient remote;
    @Mock
    private HistoricalInventoryRepairPersistService persist;
    @Mock
    private ApplicationEventPublisher events;
    @Mock
    private MigrationOwnershipSourceRepairService ownershipSources;
    @Mock
    private MigrationAlgorithmCostRepairDelivery algorithmDelivery;
    @Mock
    private MigrationCostFrozenResultService frozenResultService;
    private MigrationCostRepairTaskService service;
    private MigrationDigestService digest;

    @BeforeEach
    void prepare() {
        digest = new MigrationDigestService();
        service = new MigrationCostRepairTaskService(mapper, items, remote,
                new MigrationSpecialCostRepairPlanner(digest),
                new MigrationHistoricalCostEvidencePlanner(digest, new MigrationHistoricalConsumptionProofPlanner(digest)), persist);
        ReflectionTestUtils.setField(service, "events", events);
        ReflectionTestUtils.setField(service, "digestService", digest);
        ReflectionTestUtils.setField(service, "ownershipSourceService", ownershipSources);
        ReflectionTestUtils.setField(service, "algorithmDelivery", algorithmDelivery);
        ReflectionTestUtils.setField(service, "frozenResultService", frozenResultService);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "unit-test"), InventoryRepairItem.class);
        SecurityUtil.setUser(SecurityUserInfo.build(10L, 20L, 30L));
    }

    @AfterEach
    void clear() {
        SecurityUtil.clearUser();
    }

    @Test
    void pageFactIndexPreservesDuplicatesAndSeparatesSkuAndWarehouse() {
        Map<String, Object> first = Map.of("id", 1L, "skuPdId", 4L, "warehouseType", 4);
        Map<String, Object> otherWarehouse = Map.of("id", 2L, "skuPdId", 4L, "warehouseType", 5);
        Map<String, Object> otherSku = Map.of("id", 3L, "skuPdId", 6L, "warehouseType", 4);
        Map<String, Object> missingWarehouse = Map.of("id", 7L, "skuPdId", 4L);
        List<Map<String, Object>> rows = List.of(first, otherWarehouse, otherSku, first, missingWarehouse);
        Map<String, List<Map<String, Object>>> index = ReflectionTestUtils.invokeMethod(service, "indexed", rows, false);
        List<Map<String, Object>> selected = ReflectionTestUtils.invokeMethod(service, "selected", index,
                new JSONObject(Map.of("skuPdId", 4L, "warehouseType", 4)));
        assertEquals(List.of(first, first), selected);
        assertEquals(List.of(missingWarehouse), index.get("4:null"));
        Map<String, List<Map<String, Object>>> skuIndex = ReflectionTestUtils.invokeMethod(service, "indexed", rows, true);
        assertEquals(List.of(first, otherWarehouse, first, missingWarehouse), skuIndex.get("4"));
    }

    @Test
    void emptyPagePersistsTerminalReceiptWithoutBusinessWrites() {
        when(mapper.evidencePage(any(), any())).thenReturn(List.of());
        InventoryRepairTask task = task(0);
        var response = service.processPage(task, scope());
        assertEquals(true, response.getFinished());
        assertEquals(0L, response.getNextCursorId());
        verify(persist).acceptPage(task, response, List.of(1));
        verify(mapper, never()).updateEvidence(any(), any());
        verify(remote, never()).queryCostRepairFacts(any());
    }

    @Test
    void previewProducesDifferenceButNeverCallsBusinessDml() {
        stubSnapshot();
        var response = service.processPage(task(0), scope());
        assertEquals(6, response.getItems().get(0).getStatus());
        verify(mapper, never()).updateEvidence(any(), any());
        verify(persist).acceptPage(any(), any(), any());
    }

    @Test
    void changedSourceDigestIsBlockedBeforeDml() {
        stubSnapshot();
        InventoryRepairItem previous = new InventoryRepairItem();
        previous.setTargetId(100L);
        previous.setStatus(6);
        previous.setEvidenceDigest("old-digest");
        when(items.selectList(any())).thenReturn(List.of(previous));
        var response = service.processPage(task(1), scope());
        assertEquals(3, response.getItems().get(0).getStatus());
        assertEquals("REPAIR_PRECHECK_EVIDENCE_CHANGED", response.getItems().get(0).getReasonCode());
        verify(mapper, never()).updateEvidence(any(), any());
    }

    @Test
    void casMissFailsPostcheckWithoutPublishingCompletionOrPersistingSuccess() {
        stubSnapshot();
        var preview = service.processPage(task(0), scope());
        InventoryRepairItem prior = new InventoryRepairItem();
        prior.setTargetId(100L);
        prior.setStatus(6);
        prior.setEvidenceDigest(preview.getItems().get(0).getEvidenceDigest());
        when(items.selectList(any())).thenReturn(List.of(prior));
        clearInvocations(persist, events);
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> service.processPage(task(1), scope()));
        assertEquals("REPAIR_COST_POSTCHECK_FAILED", error.getMessage());
        verify(persist, never()).acceptPage(any(), any(), any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void failedPostcheckDoesNotPersistSuccess() {
        stubSnapshot();
        var preview = service.processPage(task(0), scope());
        InventoryRepairItem prior = new InventoryRepairItem();
        prior.setTargetId(100L);
        prior.setStatus(6);
        prior.setEvidenceDigest(preview.getItems().get(0).getEvidenceDigest());
        when(items.selectList(any())).thenReturn(List.of(prior));
        when(mapper.updateEvidence(any(), any())).thenReturn(1);
        clearInvocations(persist, events);
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> service.processPage(task(1), scope()));
        assertEquals("REPAIR_COST_POSTCHECK_FAILED", error.getMessage());
        verify(persist, never()).acceptPage(any(), any(), any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void tenantMismatchIsRejectedBeforeQuery() {
        InventoryRepairTask task = task(0);
        task.setTenantId(11L);
        assertThrows(IllegalArgumentException.class, () -> service.processPage(task, scope()));
        verify(mapper, never()).evidencePage(any(), any());
    }

    @Test
    void originLookupUsesExplicitTypeAndBoundedMovementBatchesWithoutDroppingResults() {
        Map<String, Object> origin = Map.of("receiptMovementDetailId", 12L, "originStatus", 0);
        when(remote.ownershipOrigins(any())).thenReturn(BaseResult.ofSuccess(List.of(origin)));
        when(ownershipSources.resolve(any(), any())).thenReturn(List.of(origin));
        List<Map<String, Object>> result = ReflectionTestUtils.invokeMethod(service, "origins", task(0),
                LongStream.rangeClosed(1, 501).boxed().toList());
        assertEquals(2, result.size());
        ArgumentCaptor<InventoryRepairBatchReqDto> capture = ArgumentCaptor.forClass(InventoryRepairBatchReqDto.class);
        verify(remote, times(2)).ownershipOrigins(capture.capture());
        assertEquals(500, capture.getAllValues().get(0).getReceiptMovementDetailIds().size());
        assertEquals(1, capture.getAllValues().get(1).getReceiptMovementDetailIds().size());
        assertEquals(7, capture.getValue().getRepairType());
        assertEquals(10L, capture.getValue().getTenantId());
        assertEquals(20L, capture.getValue().getOrgId());
    }

    @Test
    void originRpcUnknownFailsBeforeAnyBusinessWriteOrAudit() {
        stubSnapshot();
        reset(remote);
        when(remote.ownershipOrigins(any())).thenReturn(null);
        reset(ownershipSources);
        assertThrows(IllegalStateException.class, () -> service.processPage(task(0), scope()));
        verify(mapper, never()).updateEvidence(any(), any());
        verify(persist, never()).acceptPage(any(), any(), any());
    }

    private void stubSnapshot() {
        // 与纯Planner共享完整当前代证据，远端返回真实ID逐项覆盖查询批次。
        JSONObject snapshot = MigrationHistoricalCostEvidencePlannerTest.snapshot();
        when(mapper.evidencePage(any(), any())).thenReturn(List.of(snapshot.getJSONObject("target")));
        when(mapper.layers(any(), any())).thenReturn(rows(snapshot, "layers"));
        when(mapper.settlements(any(), any())).thenReturn(rows(snapshot, "settlements"));
        when(mapper.frozenFacts(any(), any())).thenReturn(rows(snapshot, "facts"));
        List<Map<String, Object>> origins = rows(snapshot, "origins");
        when(remote.ownershipOrigins(any())).thenReturn(BaseResult.ofSuccess(origins));
        when(ownershipSources.resolve(any(), any())).thenReturn(origins);
        when(remote.queryCostMovementEvidence(any())).thenReturn(BaseResult.ofSuccess(rows(snapshot, "liveMovements")));
    }

    private List<Map<String, Object>> rows(JSONObject snapshot, String field) {
        return snapshot.getJSONArray(field).toJavaList(JSONObject.class).stream()
                .<Map<String, Object>>map(LinkedHashMap::new).toList();
    }

    private InventoryRepairTask task(int mode) {
        InventoryRepairTask task = new InventoryRepairTask();
        task.setId(mode == 0 ? 90L : 91L);
        task.setRepairType(7);
        task.setMode(mode);
        task.setStatus(1);
        task.setCurrentStep(0);
        task.setCursorId(0L);
        task.setTenantId(10L);
        task.setOrgId(20L);
        task.setCreateBy(30L);
        task.setPrecheckTaskId(90L);
        task.setScopePayload(JSON.toJSONString(scope()));
        return task;
    }

    private InventoryRepairSubmitReqVo scope() {
        InventoryRepairSubmitReqVo scope = new InventoryRepairSubmitReqVo();
        scope.setSkuPdIds(List.of(4L));
        scope.setSteps(List.of(1));
        return scope;
    }
}
