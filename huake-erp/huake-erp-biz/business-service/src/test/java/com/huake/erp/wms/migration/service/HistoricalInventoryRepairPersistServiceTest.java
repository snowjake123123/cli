package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.plugins.InterceptorIgnoreHelper;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchRespDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 补修结果落库的状态、游标与异常保护测试，全部 Mapper 使用 Mock。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@ExtendWith(MockitoExtension.class)
class HistoricalInventoryRepairPersistServiceTest {

    @Mock
    private InventoryRepairTaskMapper tasks;
    @Mock
    private InventoryRepairItemMapper items;
    @Mock
    private HistoricalInventoryRepairRecoveryPersistService recoveryPersist;
    private HistoricalInventoryRepairPersistService service;
    private InventoryRepairTask task;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "unit-test"), InventoryRepairTask.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "audit-test"), InventoryRepairItem.class);
        service = new HistoricalInventoryRepairPersistService(tasks, items, new MigrationDigestService(), recoveryPersist);
        task = new InventoryRepairTask();
        task.setId(100L);
        task.setTenantId(10L);
        task.setOrgId(20L);
        task.setCreateBy(30L);
        task.setMode(1);
        task.setStatus(1);
        task.setCurrentStep(0);
        task.setCursorId(0L);
        task.setScannedCount(0L);
        task.setRepairedCount(0L);
        task.setSkippedCount(0L);
        task.setBlockedCount(0L);
    }

    @Test
    void nativeStatementsUsedByQueueAndBatchAuditBypassTenantInjection() {
        for (Class<?> mapperClass : List.of(InventoryRepairTaskMapper.class, InventoryRepairItemMapper.class)) {
            InterceptorIgnoreHelper.initSqlParserInfoCache(mapperClass);
            for (String method : List.of("insert", "selectOne", "selectList", "selectPage", "update")) {
                assertTrue(InterceptorIgnoreHelper.willIgnoreTenantLine(mapperClass.getName() + "." + method));
            }
        }
    }

    @Test
    void repairAndBlockedObjectProducePartialEndState() {
        when(items.insertItems(anyList())).thenReturn(true);
        when(tasks.update(any(InventoryRepairTask.class), any())).thenReturn(1);
        service.acceptPage(task, page(List.of(item(1L, 1), item(2L, 3)), 2L, true), List.of(1));
        assertEquals(3, task.getStatus());
        assertEquals(2L, task.getScannedCount());
        assertEquals(1L, task.getRepairedCount());
        assertEquals(1L, task.getBlockedCount());
    }

    @Test
    void previewDifferenceNeverCountsAsRepaired() {
        task.setMode(0);
        when(items.insertItems(anyList())).thenReturn(true);
        when(tasks.update(any(InventoryRepairTask.class), any())).thenReturn(1);
        service.acceptPage(task, page(List.of(item(1L, 6)), 1L, true), List.of(1));
        assertEquals(0L, task.getRepairedCount());
        assertEquals(2, task.getStatus());
    }

    @Test
    void allFailedObjectsProduceFailedTaskRatherThanPartialSuccess() {
        when(items.insertItems(anyList())).thenReturn(true);
        when(tasks.update(any(InventoryRepairTask.class), any())).thenReturn(1);
        when(items.selectCount(any())).thenReturn(0L);
        service.acceptPage(task, page(List.of(item(1L, 4)), 1L, true), List.of(1));
        assertEquals(4, task.getStatus());
    }

    @Test
    void evidenceBlockedObjectsRemainPartialWithExplicitReasons() {
        when(items.insertItems(anyList())).thenReturn(true);
        when(tasks.update(any(InventoryRepairTask.class), any())).thenReturn(1);
        when(items.selectCount(any())).thenReturn(1L);
        service.acceptPage(task, page(List.of(item(1L, 3)), 1L, true), List.of(1));
        assertEquals(3, task.getStatus());
    }

    @Test
    void emptyCommittedPageAdvancesToNextStep() {
        when(items.insertItems(anyList())).thenReturn(true);
        when(tasks.update(any(InventoryRepairTask.class), any())).thenReturn(1);
        service.acceptPage(task, page(List.of(), 0L, true), List.of(1, 2, 3));
        assertEquals(1, task.getCurrentStep());
        assertEquals(0, task.getStatus());
        verify(items).insertItems(anyList());
    }

    @Test
    void emptyUnconfirmedPageCannotAdvance() {
        assertThrows(IllegalStateException.class,
                () -> service.acceptPage(task, page(List.of(), 0L, false), List.of(1)));
        verify(tasks, never()).update(any(InventoryRepairTask.class), any());
    }

    @Test
    void wrongStepOrRepeatedTargetIsRejectedBeforeAuditWrite() {
        var wrong = item(1L, 1);
        wrong.setStep(2);
        assertThrows(IllegalStateException.class,
                () -> service.acceptPage(task, page(List.of(wrong), 1L, true), List.of(1)));
        assertThrows(IllegalStateException.class,
                () -> service.acceptPage(task, page(List.of(item(1L, 1), item(1L, 1)), 1L, true), List.of(1)));
        verify(items, never()).insertItems(anyList());
    }

    @Test
    void failedAuditCannotAdvanceTask() {
        when(items.insertItems(anyList())).thenReturn(false);
        assertThrows(IllegalStateException.class,
                () -> service.acceptPage(task, page(List.of(item(1L, 1)), 1L, true), List.of(1)));
        verify(tasks, never()).update(any(InventoryRepairTask.class), any());
    }

    @Test
    void staleWorkerCasFailurePropagatesToRollbackBoundary() {
        when(items.insertItems(anyList())).thenReturn(true);
        when(tasks.update(any(InventoryRepairTask.class), any())).thenReturn(0);
        assertThrows(IllegalStateException.class,
                () -> service.acceptPage(task, page(List.of(item(1L, 1)), 1L, true), List.of(1)));
    }

    @Test
    void pageSummaryDeduplicatesIssueCodesAndSeparatesBlockedFromFailed() {
        var blocked = item(1L, 3);
        blocked.setAfterPayload("{\"issues\":[{\"code\":\"A\"},{\"code\":\"A\"},{\"code\":\"B\"}]}");
        var failed = item(2L, 4);
        failed.setAfterPayload("{\"issues\":[{\"code\":\"A\"}]}");
        when(items.insertItems(anyList())).thenReturn(true);
        when(tasks.update(any(InventoryRepairTask.class), any())).thenReturn(1);
        service.acceptPage(task, page(List.of(blocked, failed), 2L, true), List.of(1));
        ArgumentCaptor<List<InventoryRepairItem>> saved = ArgumentCaptor.forClass(List.class);
        verify(items).insertItems(saved.capture());
        assertEquals(3, saved.getValue().size());
        InventoryRepairItem summary = saved.getValue().get(2);
        assertEquals(-1L, summary.getTargetId());
        assertEquals(0, summary.getStatus());
        JSONObject payload = JSON.parseObject(summary.getAfterPayload());
        assertEquals(2, payload.getIntValue("objectCount"));
        assertEquals(1, payload.getIntValue("blockedObjectCount"));
        assertEquals(1, payload.getIntValue("failedObjectCount"));
        assertTrue(payload.getBooleanValue("diagnosticsComplete"));
        assertEquals(3, payload.getJSONArray("reasonStats").size());
        assertEquals(1, payload.getJSONArray("reasonStats").getJSONObject(0).getIntValue("objectCount"));
        assertEquals(2L, task.getScannedCount());
    }

    @Test
    void legacyReasonOnlyPageSummaryIsExplicitlyIncomplete() {
        var blocked = item(1L, 3);
        blocked.setReasonCode("REPAIR_SOURCE_MISSING");
        when(items.insertItems(anyList())).thenReturn(true);
        when(tasks.update(any(InventoryRepairTask.class), any())).thenReturn(1);
        when(items.selectCount(any())).thenReturn(1L);
        service.acceptPage(task, page(List.of(blocked), 1L, true), List.of(1));
        ArgumentCaptor<List<InventoryRepairItem>> saved = ArgumentCaptor.forClass(List.class);
        verify(items).insertItems(saved.capture());
        JSONObject summary = JSON.parseObject(saved.getValue().get(1).getAfterPayload());
        assertEquals(false, summary.getBoolean("diagnosticsComplete"));
        assertEquals("REPAIR_SOURCE_MISSING", summary.getJSONArray("reasonStats").getJSONObject(0).getString("code"));
    }

    @Test
    void failedTaskClassificationNeverCountsPageMetadataAsBusinessSuccess() {
        when(items.insertItems(anyList())).thenReturn(true);
        when(tasks.update(any(InventoryRepairTask.class), any())).thenReturn(1);
        when(items.selectCount(any())).thenReturn(0L);
        service.acceptPage(task, page(List.of(item(1L, 4)), 1L, true), List.of(1));
        ArgumentCaptor<LambdaQueryWrapper<InventoryRepairItem>> condition = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(items).selectCount(condition.capture());
        assertTrue(condition.getValue().getSqlSegment().contains("target_id >"));
        assertEquals(4, task.getStatus());
    }

    private InventoryRepairItemRespDto item(Long id, int status) {
        InventoryRepairItemRespDto item = new InventoryRepairItemRespDto();
        item.setTargetId(id);
        item.setStep(1);
        item.setStatus(status);
        item.setUpdatedRows(status == 1 ? 1 : 0);
        return item;
    }

    private InventoryRepairBatchRespDto page(List<InventoryRepairItemRespDto> items, Long cursor, boolean finished) {
        InventoryRepairBatchRespDto page = new InventoryRepairBatchRespDto();
        page.setItems(items);
        page.setNextCursorId(cursor);
        page.setFinished(finished);
        return page;
    }
}
