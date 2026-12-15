package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.MigrationDocumentBatchRepairMapper;
import com.huake.erp.wms.migration.dao.MigrationSkuSnapshotScopeRepairMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.DocumentRepairExecutionException;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ERP 单据补修的分页原子接受、执行前预检来源、CAS 与验后失败场景，数据访问全部 Mock。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@ExtendWith(MockitoExtension.class)
class MigrationDocumentBatchRepairServiceTest {
    @Mock
    private MigrationDocumentBatchRepairMapper mapper;
    @Mock
    private InventoryRepairItemMapper itemMapper;
    @Mock
    private HistoricalInventoryRepairPersistService persistService;
    @Mock
    private MigrationDocumentRepairSourceService sourceService;
    @Mock
    private RemoteWmsQueryService remoteQueryService;
    @Mock
    private MigrationSkuSnapshotScopeRepairMapper snapshotMapper;
    @Mock
    private ApplicationEventPublisher publisher;
    @InjectMocks
    private MigrationDocumentBatchRepairService service;

    @BeforeEach
    void setUp() {
        SecurityUtil.setUser(SecurityUserInfo.build(10L, 20L, 30L));
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "unit-test"), InventoryRepairItem.class);
        ReflectionTestUtils.setField(service, "returnPlanner", new DocumentReturnRepairPlanner());
        ReflectionTestUtils.setField(service, "digestService", new MigrationDigestService());
        ReflectionTestUtils.setField(service, "transferPlanner", new DocumentTransferRepairPlanner());
        ReflectionTestUtils.setField(service, "transferHistorySourceService",
                new DocumentTransferHistorySourceService(remoteQueryService));
        ReflectionTestUtils.setField(service, "snapshotRepairService", new DocumentSkuSnapshotRepairService(snapshotMapper));
    }

    @AfterEach
    void clear() {
        SecurityUtil.clearUser();
    }

    @Test
    void emptyPageIsAcceptedAndFinishedWithoutBusinessAccess() {
        InventoryRepairTask task = task(0);
        InventoryRepairSubmitReqVo scope = scope();
        when(mapper.pageTransfer(task, scope)).thenReturn(List.of());
        InventoryRepairBatchRespDto result = service.processPage(task, scope);
        assertEquals(true, result.getFinished());
        assertEquals(0L, result.getNextCursorId());
        verify(persistService).acceptPage(task, result, List.of(1));
        verify(mapper, never()).transferTargets(any(), anyList());
    }

    @Test
    void tenantMismatchCannotReadCandidates() {
        SecurityUtil.setUser(SecurityUserInfo.build(99L, 20L, 30L));
        var error = assertThrows(DocumentRepairExecutionException.class, () -> service.processPage(task(0), scope()));
        assertInstanceOf(IllegalArgumentException.class, error.getCause());
        assertEquals("REPAIR_SCOPE_INVALID", error.getCause().getMessage());
        assertFalse(error.isRolledBack());
        verify(mapper, never()).pageTransfer(any(), any());
    }

    @Test
    void previewDifferenceNeverCallsBusinessDml() {
        InventoryRepairTask task = task(0);
        InventoryRepairSubmitReqVo scope = scope();
        prepare(task, scope, "WRONG");
        var result = service.processPage(task, scope);
        assertEquals(6, result.getItems().get(0).getStatus());
        var issues = JSON.parseObject(result.getItems().get(0).getAfterPayload()).getJSONArray("issues");
        assertTrue(issues.stream().anyMatch(value -> JSON.toJSONString(value).contains("systemBatchNo")));
        verify(mapper, never()).updateTransfers(any(), anyList());
        verify(persistService).acceptPage(task, result, List.of(1));
    }

    @Test
    void executeWithoutMatchingPreviewIsBlockedWithoutDml() {
        InventoryRepairTask task = task(1);
        InventoryRepairSubmitReqVo scope = scope();
        prepare(task, scope, "WRONG");
        when(itemMapper.selectList(any())).thenReturn(List.of());
        var result = service.processPage(task, scope);
        assertEquals(3, result.getItems().get(0).getStatus());
        assertEquals("REPAIR_PRECHECK_OR_SOURCE_CHANGED", result.getItems().get(0).getReasonCode());
        assertTrue(result.getItems().get(0).getAfterPayload().contains("REPAIR_PRECHECK_OR_SOURCE_CHANGED"));
        verify(mapper, never()).updateTransfers(any(), anyList());
    }

    @Test
    void missingRemoteSourceStillPersistsBlockedAuditWithNonNullDigest() {
        InventoryRepairTask task = task(0);
        InventoryRepairSubmitReqVo scope = scope();
        prepare(task, scope, "WRONG");
        reset(sourceService);
        Map<String, Object> source = detail("A");
        source.put("anchorId", 11L);
        source.put("sourceIssues", List.of(DocumentRepairDiagnostics.issue(
                "TRANSFER_EXTERNAL_BATCH_IDENTITY_CONFLICT", source, "externalBatchId", 70L, null, "来源批次无法核实")));
        when(sourceService.transferPage(eq(task), anyList(), any())).thenReturn(Map.of(1L, List.of(source)));
        var result = service.processPage(task, scope);
        assertEquals(3, result.getItems().get(0).getStatus());
        assertEquals("TRANSFER_EXTERNAL_BATCH_IDENTITY_CONFLICT", result.getItems().get(0).getReasonCode());
        assertEquals(64, result.getItems().get(0).getEvidenceDigest().length());
        verify(persistService).acceptPage(task, result, List.of(1));
    }

    @Test
    void correctExecuteSkipsAllBusinessWrites() {
        InventoryRepairTask task = task(1);
        InventoryRepairSubmitReqVo scope = scope();
        prepare(task, scope, "A");
        when(itemMapper.selectList(any())).thenReturn(List.of());
        var result = service.processPage(task, scope);
        assertEquals(2, result.getItems().get(0).getStatus());
        assertTrue(JSON.parseObject(result.getItems().get(0).getAfterPayload()).getJSONArray("issues").isEmpty());
        verify(mapper, never()).updateTransfers(any(), anyList());
        verify(mapper, never()).insertTransfers(any(), anyList());
        verify(mapper, never()).deleteDrafts(any(), anyList());
    }

    @Test
    void casMissCannotAcceptOrPublishSuccess() {
        InventoryRepairTask previewTask = task(0);
        InventoryRepairSubmitReqVo scope = scope();
        prepare(previewTask, scope, "WRONG");
        String digest = service.processPage(previewTask, scope).getItems().get(0).getEvidenceDigest();
        InventoryRepairTask executeTask = task(1);
        prepare(executeTask, scope, "WRONG");
        InventoryRepairItem preview = new InventoryRepairItem();
        preview.setTargetId(1L);
        preview.setStatus(6);
        preview.setEvidenceDigest(digest);
        when(itemMapper.selectList(any())).thenReturn(List.of(preview));
        when(mapper.updateTransfers(eq(executeTask), anyList())).thenReturn(0);
        var error = assertThrows(DocumentRepairExecutionException.class, () -> service.processPage(executeTask, scope));
        assertInstanceOf(IllegalStateException.class, error.getCause());
        assertEquals("REPAIR_BUSINESS_CAS_FAILED", error.getCause().getMessage());
        assertFalse(error.isRolledBack());
        verify(persistService, never()).acceptPage(eq(executeTask), any(), anyList());
    }

    @Test
    void verifiedExecuteAcceptsPageInSameTransactionAndPublishesCommitEvent() {
        InventoryRepairSubmitReqVo scope = scope();
        String digest = previewDigest(scope);
        InventoryRepairTask task = task(1);
        prepare(task, scope, "WRONG");
        preview(digest);
        when(mapper.updateTransfers(eq(task), anyList())).thenReturn(1);
        when(mapper.transferDetails(task, List.of(1L))).thenReturn(List.of(detail("WRONG")))
                .thenReturn(List.of(detail("WRONG"))).thenReturn(List.of(detail("A")));
        var result = service.processPage(task, scope);
        assertEquals(1, result.getItems().get(0).getStatus());
        assertEquals(1, result.getItems().get(0).getUpdatedRows());
        assertTrue(result.getItems().get(0).getAfterPayload().contains("REPAIR_FIELD_DIFFERENCE"));
        assertTrue(result.getItems().get(0).getAfterPayload().contains("WRONG"));
        verify(persistService).acceptPage(task, result, List.of(1));
    }

    @Test
    void postcheckMismatchCannotAcceptBusinessSuccess() {
        InventoryRepairSubmitReqVo scope = scope();
        String digest = previewDigest(scope);
        InventoryRepairTask task = task(1);
        prepare(task, scope, "WRONG");
        preview(digest);
        when(mapper.updateTransfers(eq(task), anyList())).thenReturn(1);
        var error = assertThrows(DocumentRepairExecutionException.class, () -> service.processPage(task, scope));
        assertInstanceOf(IllegalStateException.class, error.getCause());
        assertEquals("REPAIR_BUSINESS_POSTCHECK_FAILED", error.getCause().getMessage());
        assertFalse(error.isRolledBack());
        verify(persistService, never()).acceptPage(eq(task), any(), anyList());
    }

    @Test
    void changedRemoteEvidenceAfterWriteCannotAcceptSuccess() {
        InventoryRepairSubmitReqVo scope = scope();
        String digest = previewDigest(scope);
        InventoryRepairTask task = task(1);
        prepare(task, scope, "WRONG");
        preview(digest);
        when(mapper.updateTransfers(eq(task), anyList())).thenReturn(1);
        when(mapper.transferDetails(task, List.of(1L))).thenReturn(List.of(detail("WRONG")))
                .thenReturn(List.of(detail("WRONG"))).thenReturn(List.of(detail("A")));
        Map<String, Object> original = detail("A");
        original.put("anchorId", 11L);
        Map<String, Object> changed = new LinkedHashMap<>(original);
        changed.put("quantity", new BigDecimal("6"));
        reset(sourceService);
        when(sourceService.transferPage(eq(task), anyList(), any())).thenReturn(Map.of(1L, List.of(original)))
                .thenReturn(Map.of(1L, List.of(changed)));
        var error = assertThrows(DocumentRepairExecutionException.class, () -> service.processPage(task, scope));
        assertInstanceOf(IllegalStateException.class, error.getCause());
        assertEquals("REPAIR_REMOTE_SOURCE_CHANGED_DURING_WRITE", error.getCause().getMessage());
        assertFalse(error.isRolledBack());
        verify(persistService, never()).acceptPage(eq(task), any(), anyList());
    }

    @Test
    void unknownRemoteIllegalStateIsPropagatedWithoutClaimingBusinessBlock() {
        InventoryRepairTask task = task(0);
        InventoryRepairSubmitReqVo scope = scope();
        prepare(task, scope, "WRONG");
        reset(sourceService);
        var remoteFailure = new IllegalStateException("remote result unknown");
        doThrow(remoteFailure).when(sourceService).transferPage(eq(task), anyList(), any());
        var error = assertThrows(DocumentRepairExecutionException.class, () -> service.processPage(task, scope));
        assertSame(remoteFailure, error.getCause());
        assertFalse(error.isRolledBack());
        verify(persistService, never()).acceptPage(eq(task), any(), anyList());
        verify(mapper, never()).updateTransfers(any(), anyList());
    }

    private String previewDigest(InventoryRepairSubmitReqVo scope) {
        InventoryRepairTask task = task(0);
        prepare(task, scope, "WRONG");
        return service.processPage(task, scope).getItems().get(0).getEvidenceDigest();
    }

    private void preview(String digest) {
        InventoryRepairItem preview = new InventoryRepairItem();
        preview.setTargetId(1L);
        preview.setStatus(6);
        preview.setEvidenceDigest(digest);
        when(itemMapper.selectList(any())).thenReturn(List.of(preview));
    }

    private void prepare(InventoryRepairTask task, InventoryRepairSubmitReqVo scope, String batch) {
        Map<String, Object> target = Map.of("id", 1L, "billStatus", 3);
        Map<String, Object> detail = detail(batch);
        when(mapper.pageTransfer(task, scope)).thenReturn(List.of(1L));
        when(mapper.transferTargets(task, List.of(1L))).thenReturn(List.of(target));
        when(mapper.transferDetails(task, List.of(1L))).thenReturn(List.of(detail));
        when(mapper.transferDownstream(task, List.of(1L))).thenReturn(List.of());
        when(mapper.transferDrafts(task, List.of(1L))).thenReturn(List.of());
        Map<String, Object> evidence = detail("A");
        evidence.put("anchorId", 11L);
        when(sourceService.transferPage(task, List.of(target), Map.of(1L, List.of(detail))))
                .thenReturn(Map.of(1L, List.of(evidence)));
    }

    private Map<String, Object> detail(String batch) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", 11L);
        row.put("orderId", 1L);
        row.put("lineKey", "stable-line");
        row.put("pdId", 30L);
        row.put("skuPdId", 40L);
        row.put("warehouseId", 50L);
        row.put("positionId", 60L);
        row.put("systemBatchNo", batch);
        row.put("systemBatchType", 1);
        row.put("externalBatchNo", "EXT");
        row.put("quantity", new BigDecimal("5"));
        return row;
    }

    private InventoryRepairTask task(int mode) {
        InventoryRepairTask task = new InventoryRepairTask();
        task.setId(mode == 0 ? 100L : 101L);
        task.setTenantId(10L);
        task.setOrgId(20L);
        task.setCreateBy(30L);
        task.setRepairType(2);
        task.setMode(mode);
        task.setPrecheckTaskId(100L);
        task.setStatus(1);
        task.setCurrentStep(0);
        task.setCursorId(0L);
        return task;
    }

    private InventoryRepairSubmitReqVo scope() {
        InventoryRepairSubmitReqVo scope = new InventoryRepairSubmitReqVo();
        scope.setOrgId(20L);
        scope.setRepairType(2);
        scope.setBillIds(List.of(1L));
        scope.setSteps(List.of(1));
        return scope;
    }
}
