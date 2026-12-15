package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.wms.api.dto.migration.MigrationSourceSealRespDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationSourceFragmentMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationSourceFragment;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 来源分片发送与封存状态机测试。
 *
 * @author kimi0614
 * @since 2026-09-01
 */
@ExtendWith(MockitoExtension.class)
class MigrationSourceFragmentDispatchServiceTest {

    @Mock
    private WmsMigrationBatchMapper migrationBatchMapper;
    @Mock
    private WmsMigrationSourceFragmentMapper migrationSourceFragmentMapper;
    @Mock
    private MigrationWmsGateway migrationWmsGateway;
    @Mock
    private MigrationDigestService migrationDigestService;
    @InjectMocks
    private MigrationSourceFragmentDispatchService dispatchService;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "unit-test"),
                WmsMigrationSourceFragment.class);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SecurityCons.AUTHORIZATION, SecurityCons.TOKEN_PREFIX + "UT_TOKEN");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void dispatchStopsImmediatelyAndPreservesOriginalRemoteFailure() {
        WmsMigrationBatch batch = batch();
        WmsMigrationSourceFragment fragment = fragment();
        ServiceException failure = new ServiceException(new IllegalStateException("scope_id missing"));
        when(migrationBatchMapper.selectOne(any(Wrapper.class))).thenReturn(batch);
        when(migrationSourceFragmentMapper.selectList(any(Wrapper.class))).thenReturn(List.of(fragment));
        when(migrationSourceFragmentMapper.claimForSending(any(), any(), any(), any())).thenReturn(1);
        when(migrationWmsGateway.acceptSourceFragment(fragment, batch)).thenThrow(failure);

        assertThatThrownBy(() -> dispatchService.dispatch(batch.getId())).isSameAs(failure);

        verify(migrationSourceFragmentMapper).markFailed(eq(fragment.getId()), any(), any(), any(), any());
        verify(migrationBatchMapper).updateById(batch);
        verify(migrationWmsGateway, never()).sealSources(any(), any(Integer.class), any(), any(), any());
    }

    /**
     * 全部分片接收完成后封存：本地校验通过则固化封存操作 ID 并透传 WMS 封存结果。
     */
    @Test
    void sealValidatesClosureThenForwardsManifestAndPersistsOperation() {
        WmsMigrationBatch batch = batch();
        batch.setSourceManifest("{\"tableWatermarks\":[{\"tableName\":\"biz_stock\"}],"
                + "\"stageManifests\":[{\"stageCode\":\"BATCH_INITIALIZATION\",\"fragmentCount\":1}]}");
        batch.setSourceManifestDigest("manifest-digest");
        WmsMigrationSourceFragment accepted = fragment();
        accepted.setSendStatus(2);
        accepted.setFinalFragmentFlag(1);
        accepted.setSourceCursorStart("0:0");
        accepted.setSourceCursorEnd("0:99");
        MigrationSourceSealRespDto response = new MigrationSourceSealRespDto();
        response.setSourceSealedAt(LocalDateTime.of(2026, 9, 11, 0, 0));
        when(migrationBatchMapper.selectOne(any(Wrapper.class))).thenReturn(batch);
        when(migrationSourceFragmentMapper.selectList(any(Wrapper.class))).thenReturn(List.of(accepted));
        when(migrationDigestService.stableOperationId(eq("MIG-SEAL"), any())).thenReturn("MIG-SEAL:UT");
        when(migrationWmsGateway.sealSources(any(), anyInt(), any(), any(), any())).thenReturn(response);

        assertThat(dispatchService.seal(batch.getId())).isSameAs(response);

        assertThat(batch.getSourceSealOperationId()).isEqualTo("MIG-SEAL:UT");
        assertThat(batch.getSourceStatus()).isEqualTo(3);
        verify(migrationBatchMapper).updateById(batch);
    }

    private WmsMigrationBatch batch() {
        WmsMigrationBatch batch = new WmsMigrationBatch();
        batch.setId(101L);
        batch.setWmsMigrationBatchId(201L);
        batch.setDeleteFlag(0);
        return batch;
    }

    private WmsMigrationSourceFragment fragment() {
        WmsMigrationSourceFragment fragment = new WmsMigrationSourceFragment();
        fragment.setId(301L);
        fragment.setMigrationBatchId(101L);
        fragment.setStageCode("BATCH_INITIALIZATION");
        fragment.setFragmentNo(1L);
        fragment.setSendStatus(0);
        return fragment;
    }
}
