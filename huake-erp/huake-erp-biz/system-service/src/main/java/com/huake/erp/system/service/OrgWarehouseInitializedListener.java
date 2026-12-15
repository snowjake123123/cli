package com.huake.erp.system.service;

import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.event.OrgWarehouseInitializedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import javax.annotation.Resource;
import java.util.List;

/**
 * 组织初始化默认仓库落库后补推 WMS 仓库快照的监听器。
 *
 * <p>组织初始化建仓不经仓库维护入口，需以事件驱动补登记快照同步派发，
 * 保证新建组织在首个库存操作前 WMS 侧已具备仓库快照。派发走既有
 * 主数据同步链路：事务提交后异步执行、瞬时失败自动重试，不阻塞组织创建。</p>
 *
 * @author 杨海生
 * @since 2026-10-19
 */
@Slf4j
@Component
public class OrgWarehouseInitializedListener {

    @Resource
    private SysWarehouseService sysWarehouseService;

    @Resource
    private WmsWarehousePositionSyncService wmsWarehousePositionSyncService;

    /**
     * 初始化事务提交后按仓库 ID 回查，批量登记 WMS 仓库快照同步派发。
     *
     * @param event 组织初始化仓库事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onOrgWarehouseInitialized(OrgWarehouseInitializedEvent event) {
        List<SysWarehouse> warehouses = sysWarehouseService.listByIds(event.getWarehouseIds());
        if (warehouses.isEmpty()) {
            log.warn("组织初始化仓库事件未回查到仓库，跳过 WMS 快照补推，orgId={}，warehouseIds={}",
                    event.getOrgId(), event.getWarehouseIds());
            return;
        }
        wmsWarehousePositionSyncService.syncWarehouses(warehouses);
        log.info("组织初始化仓库快照同步已登记，orgId={}，warehouseCount={}", event.getOrgId(), warehouses.size());
    }
}
