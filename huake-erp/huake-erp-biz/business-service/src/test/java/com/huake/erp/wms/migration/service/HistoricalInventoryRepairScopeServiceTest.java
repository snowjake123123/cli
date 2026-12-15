package com.huake.erp.wms.migration.service;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.api.dto.migration.InventoryRepairScopeRespDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.HistoricalInventoryRepairScopeMapper;
import com.huake.erp.wms.migration.model.InventoryRepairScope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 全库范围发现的跨租户合并、游标及远程失败保护；全部Mapper与远程调用Mock。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@ExtendWith(MockitoExtension.class)
class HistoricalInventoryRepairScopeServiceTest {
    @Mock
    private HistoricalInventoryRepairScopeMapper mapper;
    @Mock
    private MigrationWmsClient remote;
    private HistoricalInventoryRepairScopeService service;

    @BeforeEach
    void setUp() {
        service = new HistoricalInventoryRepairScopeService(mapper, remote);
    }

    @Test
    void sameOrganizationAcrossTenantsStaysSeparateAndDuplicateScopeMerges() {
        when(mapper.selectScopes(0L, 0L, 100)).thenReturn(List.of(scope(10, 20), scope(11, 20)));
        when(mapper.selectScopes(11L, 20L, 100)).thenReturn(List.of());
        when(remote.listInventoryRepairScopes(any())).thenReturn(
                BaseResult.ofSuccess(List.of(remoteScope(10, 20), remoteScope(12, 20))), BaseResult.ofSuccess(List.of()));
        List<InventoryRepairScope> result = service.listScopes();
        assertEquals(List.of(10L, 11L, 12L), result.stream().map(InventoryRepairScope::getTenantId).toList());
        verify(mapper).selectScopes(11L, 20L, 100);
    }

    @Test
    void remoteFailureCannotBeTreatedAsNoWmsScope() {
        when(mapper.selectScopes(0L, 0L, 100)).thenReturn(List.of());
        when(remote.listInventoryRepairScopes(any())).thenReturn(null);
        assertThrows(IllegalStateException.class, service::listScopes);
    }

    @Test
    void nonAdvancingCursorFailsInsteadOfLoopingOrSilentlyDroppingScope() {
        when(mapper.selectScopes(0L, 0L, 100)).thenReturn(List.of(scope(10, 20), scope(10, 20)));
        assertThrows(IllegalStateException.class, service::listScopes);
    }

    @Test
    void zeroTenantOrOrganizationCannotBecomeValidRepairScope() {
        when(mapper.selectScopes(0L, 0L, 100)).thenReturn(List.of(scope(10, 0)));
        assertThrows(IllegalStateException.class, service::listScopes);
    }

    @Test
    void rejectsZeroIdentityRatherThanSilentlyDroppingIt() {
        when(mapper.selectScopes(0L, 0L, 100)).thenReturn(List.of(scope(1, 0)));
        assertThrows(IllegalStateException.class,
                () -> new HistoricalInventoryRepairScopeService(mapper, remote).listScopes());
    }

    private InventoryRepairScope scope(long tenant, long org) {
        InventoryRepairScope scope = new InventoryRepairScope();
        scope.setTenantId(tenant);
        scope.setOrgId(org);
        return scope;
    }

    private InventoryRepairScopeRespDto remoteScope(long tenant, long org) {
        InventoryRepairScopeRespDto scope = new InventoryRepairScopeRespDto();
        scope.setTenantId(tenant);
        scope.setOrgId(org);
        return scope;
    }
}
