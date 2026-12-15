package com.huake.erp.wms.migration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.migration.service.HistoricalInventoryRepairGlobalService;
import com.huake.erp.wms.migration.service.HistoricalInventoryRepairReconcileService;
import com.huake.erp.wms.migration.service.HistoricalInventoryRepairTaskService;
import com.huake.erp.wms.vo.resp.InventoryRepairTaskRespVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 无参全库补修与审计查询的 standalone MockMvc 契约测试，不启动应用和数据库。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@ExtendWith(MockitoExtension.class)
class HistoricalInventoryRepairControllerTest {

    @Mock
    private HistoricalInventoryRepairTaskService service;
    @Mock
    private HistoricalInventoryRepairGlobalService global;
    @Mock
    private HistoricalInventoryRepairReconcileService reconcile;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new HistoricalInventoryRepairController(service, global, reconcile)).build();
    }

    @Test
    void submitWithoutBodyReturnsGlobalTaskIdentity() throws Exception {
        InventoryRepairTaskRespVo task = new InventoryRepairTaskRespVo();
        task.setId(100L);
        task.setStatus(0);
        when(global.run()).thenReturn(task);
        mvc.perform(post("/wms/migrations/repairs/submit"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(100))
                .andExpect(jsonPath("$.data.status").value(0));
        verify(global).run();
    }

    @Test
    void removedRunAliasDoesNotStartGlobalRepair() throws Exception {
        mvc.perform(post("/wms/migrations/repairs/run"))
                .andExpect(status().isNotFound());
        verifyNoInteractions(global);
    }

    @Test
    void statusWithoutParametersReturnsLatestGlobalTask() throws Exception {
        InventoryRepairTaskRespVo task = new InventoryRepairTaskRespVo();
        task.setStatus(5);
        when(global.latest()).thenReturn(task);
        mvc.perform(get("/wms/migrations/repairs/status"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value(5));
        verify(global).latest();
    }

    @Test
    void itemsWithoutBodyReturnsLatestTaskDatabasePage() throws Exception {
        when(service.latestItems()).thenReturn(new Page<>(1, 100, 0));
        mvc.perform(post("/wms/migrations/repairs/items/page"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0));
        verify(service).latestItems();
    }

    @Test
    void removingLegacyRepairMappingsPreservesEveryMigrationMapping() {
        Set<String> paths = Arrays.stream(HistoricalInventoryMigrationController.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(PostMapping.class))
                .flatMap(method -> Arrays.stream(method.getAnnotation(PostMapping.class).value()))
                .collect(Collectors.toSet());
        assertEquals(Set.of("/recover", "/discard", "/dry-run", "/prepare-resume", "/prepare", "/status",
                "/wms-precheck", "/source-fragments/dispatch", "/source-fragments/seal",
                "/source-fragments/prepare-master-data", "/source-fragments/prepare-legacy-facts",
                "/execute", "/reconcile", "/reconcile/differences/page"), paths);
    }
}
