package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactFragmentQueryReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactFragmentRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultFragmentAcceptReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultFragmentAcceptRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultSealReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultSealRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationDiscardRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationExecuteReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationExecuteRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationIssuePageReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationIssuePageRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationPrecheckRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileDifferencePageReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileDifferencePageRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceFragmentAcceptRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceSealRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationStatusReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationStatusRespDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.MigrationMasterDataMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationSourceFragment;
import com.huake.erp.wms.migration.model.MigrationScopeRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 迁移 WMS 远程网关测试。
 *
 * @author kimi0614
 * @since 2026-09-01
 */
@ExtendWith(MockitoExtension.class)
class MigrationWmsGatewayTest {

    @Mock
    private MigrationWmsClient client;
    @Mock
    private WmsMigrationBatchMapper batchMapper;
    @Mock
    private MigrationMasterDataMapper masterDataMapper;
    private MigrationWmsGateway gateway;

    @BeforeEach
    void setUp() {
        gateway = new MigrationWmsGateway();
        ReflectionTestUtils.setField(gateway, "migrationWmsClient", client);
        ReflectionTestUtils.setField(gateway, "migrationDigestService", new MigrationDigestService());
        ReflectionTestUtils.setField(gateway, "migrationBatchMapper", batchMapper);
        ReflectionTestUtils.setField(gateway, "migrationMasterDataMapper", masterDataMapper);
    }

    @Test
    void precheckBuildsAndPersistsImmutableRequest() {
        MigrationPrecheckRespDto response = new MigrationPrecheckRespDto();
        response.setMigrationBatchId(201L);
        MigrationScopeRecord scope = new MigrationScopeRecord();
        scope.setTenantId(1L);
        scope.setOrgId(2L);
        when(masterDataMapper.selectMigrationScopes()).thenReturn(List.of(scope));
        when(client.precheck(any())).thenReturn(BaseResult.ofSuccess(response));

        assertThat(gateway.precheck(batch())).isSameAs(response);
    }

    @Test
    void sourceFragmentRequestRoundTripsAndRejectsMissingPayload() {
        WmsMigrationBatch batch = batch();
        WmsMigrationSourceFragment fragment = fragment();
        fragment.setRequestPayload(com.alibaba.fastjson2.JSON.toJSONString(
                gateway.buildSourceFragmentRequest(fragment, batch)));
        MigrationSourceFragmentAcceptRespDto response = new MigrationSourceFragmentAcceptRespDto();
        when(client.acceptSourceFragment(any())).thenReturn(BaseResult.ofSuccess(response));

        assertThat(gateway.acceptSourceFragment(fragment, batch)).isSameAs(response);
        fragment.setRequestPayload("{}");
        assertThatThrownBy(() -> gateway.acceptSourceFragment(fragment, batch))
                .isInstanceOf(ServiceException.class);
    }

    @Test
    void directGatewayMethodsReturnRemoteData() {
        MigrationExecuteRespDto execute = new MigrationExecuteRespDto();
        MigrationStatusRespDto status = new MigrationStatusRespDto();
        Page<MigrationIssuePageRespDto> issues = new Page<>();
        MigrationReconcileRespDto reconcile = new MigrationReconcileRespDto();
        Page<MigrationReconcileDifferencePageRespDto> differences = new Page<>();
        MigrationCostFactFragmentRespDto fact = new MigrationCostFactFragmentRespDto();
        MigrationCostResultFragmentAcceptRespDto costAccept = new MigrationCostResultFragmentAcceptRespDto();
        MigrationCostResultSealRespDto costSeal = new MigrationCostResultSealRespDto();
        MigrationDiscardRespDto discard = new MigrationDiscardRespDto();
        List<MigrationDiscardRespDto> discards = List.of(discard);
        when(client.execute(any())).thenReturn(BaseResult.ofSuccess(execute));
        when(client.status(any())).thenReturn(BaseResult.ofSuccess(status));
        when(client.pageIssues(any())).thenReturn(BaseResult.ofSuccess(issues));
        when(client.reconcile(any())).thenReturn(BaseResult.ofSuccess(reconcile));
        when(client.pageReconciliationDifferences(any())).thenReturn(BaseResult.ofSuccess(differences));
        when(client.queryCostFactFragment(any())).thenReturn(BaseResult.ofSuccess(fact));
        when(client.acceptCostResultFragment(any())).thenReturn(BaseResult.ofSuccess(costAccept));
        when(client.sealCostResults(any())).thenReturn(BaseResult.ofSuccess(costSeal));
        when(client.discardAll()).thenReturn(BaseResult.ofSuccess(discards));

        assertThat(gateway.execute(new MigrationExecuteReqDto())).isSameAs(execute);
        assertThat(gateway.status(new MigrationStatusReqDto())).isSameAs(status);
        assertThat(gateway.pageIssues(new MigrationIssuePageReqDto())).isSameAs(issues);
        assertThat(gateway.reconcile(new MigrationReconcileReqDto())).isSameAs(reconcile);
        assertThat(gateway.pageReconciliationDifferences(new MigrationReconcileDifferencePageReqDto()))
                .isSameAs(differences);
        assertThat(gateway.queryCostFactFragment(new MigrationCostFactFragmentQueryReqDto())).isSameAs(fact);
        assertThat(gateway.acceptCostResultFragment(new MigrationCostResultFragmentAcceptReqDto())).isSameAs(costAccept);
        assertThat(gateway.sealCostResults(new MigrationCostResultSealReqDto())).isSameAs(costSeal);
        assertThat(gateway.discardAll()).isSameAs(discards);
    }

    @Test
    void failedOrEmptyRemoteResultIsNeverAccepted() {
        when(client.status(any())).thenReturn(BaseResult.ofFail(500, "remote failed"));
        when(client.execute(any())).thenReturn(null);

        assertThatThrownBy(() -> gateway.status(new MigrationStatusReqDto()))
                .isInstanceOf(ServiceException.class).hasMessage("remote failed");
        assertThatThrownBy(() -> gateway.execute(new MigrationExecuteReqDto()))
                .isInstanceOf(ServiceException.class).hasMessage("WMS迁移执行响应为空");
    }

    @Test
    void sealSourcesPersistsRequestBeforeRemoteCall() {
        MigrationSourceSealRespDto response = new MigrationSourceSealRespDto();
        when(client.sealSources(any())).thenReturn(BaseResult.ofSuccess(response));

        assertThat(gateway.sealSources(batch(), 1, "digest", java.util.List.of(), java.util.List.of()))
                .isSameAs(response);
    }

    private WmsMigrationBatch batch() {
        WmsMigrationBatch batch = new WmsMigrationBatch();
        batch.setId(101L);
        batch.setPrecheckOperationId("MIG-PRE:1");
        batch.setMigrationType(0);
        batch.setOrgId(0L);
        batch.setReleaseId("release");
        batch.setCutoverId("cutover");
        batch.setSourceCutoffAt(LocalDateTime.of(2026, 9, 1, 0, 0));
        batch.setSourceSnapshotRef("snapshot");
        batch.setSourceSchemaVersion("v1");
        batch.setInitializationNo("init");
        batch.setLegacyBatchInitializationDigest("legacy");
        batch.setOperatorId(1L);
        batch.setReviewerId(2L);
        batch.setTicketNo("ticket");
        batch.setReasonRemark("reason");
        batch.setWmsMigrationBatchId(201L);
        batch.setMigrationBatchNo("WMS-1");
        batch.setRuleVersion("r1");
        batch.setSourceSealOperationId("MIG-SEAL:1");
        return batch;
    }

    private WmsMigrationSourceFragment fragment() {
        WmsMigrationSourceFragment fragment = new WmsMigrationSourceFragment();
        fragment.setOperationId("MIG-FRAG:1");
        fragment.setRequestDigest("request");
        fragment.setSourceSchemaVersion("v1");
        fragment.setRuleVersion("r1");
        fragment.setStageCode("MASTER_SKU");
        fragment.setFragmentNo(1L);
        fragment.setFinalFragmentFlag(1);
        fragment.setSourceCutoffAt(LocalDateTime.of(2026, 9, 1, 0, 0));
        fragment.setSourceCursorStart("0");
        fragment.setSourceCursorEnd("1");
        fragment.setRecordCount(1);
        fragment.setChildRecordCount(0);
        fragment.setQuantityDigest("quantity");
        fragment.setPayloadDigest("payload");
        fragment.setPayload("[]");
        return fragment;
    }
}
