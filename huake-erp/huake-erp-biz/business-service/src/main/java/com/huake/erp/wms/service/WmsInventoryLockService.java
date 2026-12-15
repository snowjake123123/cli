package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.dao.WmsInventoryLockMapper;
import com.huake.erp.wms.entity.WmsInventoryLock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

/**
 * 库存-仓库锁定(WmsInventoryLock) 服务实现类
 *
 * @author wangkai
 * @since 2023-05-10
 */
@Slf4j
@Service("wmsInventoryLockService")
public class WmsInventoryLockService extends ServiceImpl<WmsInventoryLockMapper, WmsInventoryLock> {

    /**
     * 查询已锁定的仓库
     *
     * @param orderId 订单ID
     * @return 已锁定的仓库ID集合
     */
    public List<Long> queryLocked(Long orderId) {
        List<WmsInventoryLock> locks = this.baseMapper.selectList(new LambdaQueryWrapper<WmsInventoryLock>()
                .eq(WmsInventoryLock::getOrderId, orderId)
                .eq(WmsInventoryLock::getIsLocked, true));
        return locks.stream().map(WmsInventoryLock::getWarehouseId).toList();
    }

    /**
     * 是否存在已被锁定的仓库
     *
     * @param warehouseIds 仓库ID集合
     * @return true-存在 false-不存在
     */
    public boolean existsLocked(Collection<Long> warehouseIds) {
        Long count = this.baseMapper.selectCount(new LambdaQueryWrapper<WmsInventoryLock>()
                .in(WmsInventoryLock::getWarehouseId, warehouseIds)
                .eq(WmsInventoryLock::getIsLocked, true));
        return count > 0;
    }

    /**
     * 查询已锁定的仓库
     *
     * @param warehouseIds 仓库ID集合
     * @return 已锁定的仓库ID集合
     */
    public List<Long> queryLocked(List<Long> warehouseIds) {
        List<WmsInventoryLock> locks = this.baseMapper.selectList(new LambdaQueryWrapper<WmsInventoryLock>()
                .in(WmsInventoryLock::getWarehouseId, warehouseIds)
                .eq(WmsInventoryLock::getIsLocked, true));
        return locks.stream().map(WmsInventoryLock::getWarehouseId).toList();
    }

    /**
     * 锁定仓库
     *
     * @param orderId      订单ID
     * @param warehouseIds 仓库ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void lock(Long orderId, List<Long> warehouseIds) {
        Long time = System.currentTimeMillis();
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<WmsInventoryLock> locks = warehouseIds.stream().map(warehouseId -> {
            WmsInventoryLock l = new WmsInventoryLock();
            l.setWarehouseId(warehouseId);
            l.setOrderId(orderId);
            l.setIsLocked(true);
            l.setCreateTime(time);
            l.setOrgId(orgId);
            return l;
        }).toList();
        this.saveBatch(locks);
    }


    /**
     * 解锁仓库
     *
     * @param orderId 订单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void unlock(Long orderId) {
        int update = this.baseMapper.update(new LambdaUpdateWrapper<WmsInventoryLock>()
                .eq(WmsInventoryLock::getOrderId, orderId)
                .set(WmsInventoryLock::getIsLocked, false)
                .set(WmsInventoryLock::getUpdateTime, System.currentTimeMillis()));
        if (update < 1) {
            log.error("inventory unlock failed orderId = {}", orderId);
        }
    }

    /**
     * 如果包含被锁定的仓库，则抛出异常
     *
     * @param warehouseId 仓库ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void throwErrIfHasLocked(Collection<Long> warehouseId) {
        if (CollUtil.isEmpty(warehouseId)) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_INVENTORY_ERROR);
        }
        if (existsLocked(warehouseId)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_LOCKED_ERROR);
        }
    }
}

