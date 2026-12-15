package com.huake.erp.wms.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.entity.WmsInvBase;
import com.huake.erp.wms.enums.WmsInvSourceEnum;
import com.huake.erp.wms.vo.resp.inv.WmsInvStatsCount;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 库存工具
 *
 * @author wangkai
 * @since 2023-09-14
 */
public final class WmsInvUtil {
    private WmsInvUtil() {
    }


    public static WmsInvBase createInv(Long warehouseId, Long positionId, Long pdId, Long skuPdId) {
        WmsInvBase b = new WmsInvBase();
        b.setWarehouseId(warehouseId);
        b.setPositionId(positionId);
        b.setPdId(pdId);
        b.setSkuPdId(skuPdId);
        b.setInvCount(BigDecimal.ZERO);
        b.setAvlCount(BigDecimal.ZERO);
        b.setFrzCount(BigDecimal.ZERO);
        b.setLockCount(BigDecimal.ZERO);
        b.setSourceType(WmsInvSourceEnum.SYSTEM.getValue());
        b.setOrgId(SecurityUtil.getUser().getOrgId());
        b.setTenantId(SecurityUtil.getUser().getTenantId());
        return b;
    }

    public static void addWhsOperating(Long tenantId, Long orgId, Collection<Long> whsIdList) {
        whsIdList.forEach(id -> {
            String key = RedisDataKeyEnum.WAREHOUSE_IS_OPERATING.getRealKey(tenantId, orgId, id);
            RedisUtil.strSet(key, 1, RedisDataKeyEnum.WAREHOUSE_IS_OPERATING.getExpire());
        });
    }

    public static void rmWhsOperating(Long tenantId, Long orgId, Collection<Long> whsIdList) {
        List<String> keys = whsIdList.stream().map(id ->
                RedisDataKeyEnum.WAREHOUSE_IS_OPERATING.getRealKey(tenantId, orgId, id)).toList();
        RedisUtil.strDelByKeys(keys);
    }

    public static <T> void lock(Collection<T> list, SFunction<T, Long> fn) {
        Set<Long> keyList = list.stream().map(fn).collect(Collectors.toSet());
        if (!WmsInvUtil.lock(keyList)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_LOCKED_FAIL);
        }
    }

    public static <T> void unlock(Collection<T> list, SFunction<T, Long> fn) {
        Set<Long> keyList = list.stream().map(fn).collect(Collectors.toSet());
        WmsInvUtil.unlock(keyList);
    }

    /**
     * 获取锁 - 批量
     * 获取redis分布式锁，获取成功后进行操作，等待时间10秒，3秒后自动释放
     *
     * @param keys key
     * @return 结果
     */
    private static boolean lock(Collection<Long> keys) {
        // 变更的唯一键
        if (CollUtil.isEmpty(keys)) {
            return false;
        }
        //已上锁列表
        List<String> lockedList = CollUtil.newArrayList();
        //上锁失败
        boolean lockFail = false;
        for (Long unique : keys) {
            String lockKey = RedisLockKeyEnum.WMS_INVENTORY.getRealKey(unique);
            if (RedissonUtil.tryLock(lockKey, RedisLockKeyEnum.WMS_INVENTORY.getWaitTime(),
                    RedisLockKeyEnum.WMS_INVENTORY.getLeaseTime())) {
                lockedList.add(lockKey);
            } else {
                lockFail = true;
                break;
            }
        }
        if (lockFail) {
            //上锁失败,释放已上锁数据
            lockedList.forEach(RedissonUtil::unlock);
            return false;
        }
        return true;
    }

    /**
     * 释放锁 - 批量
     *
     * @param keys key
     */
    private static void unlock(Collection<Long> keys) {
        for (Long unique : keys) {
            String lockKey = RedisLockKeyEnum.WMS_INVENTORY.getRealKey(unique);
            RedissonUtil.unlock(lockKey);
        }
    }

    /**
     * 分组统计
     *
     * @param map map
     * @return map
     */
    public static <T> Map<T, WmsInvStatsCount> stats(Map<T, List<WmsInvStatsCount>> map) {
        Map<T, WmsInvStatsCount> rsMap = new HashMap<>();
        for (Map.Entry<T, List<WmsInvStatsCount>> entry : map.entrySet()) {
            List<WmsInvStatsCount> scList = entry.getValue();
            WmsInvStatsCount sc = BeanUtil.copyProperties(scList.get(0), WmsInvStatsCount.class);
            sc.setInvIdList(scList.stream().map(WmsInvStatsCount::getInvId).toList());
            sc.setWarehouseIdList(scList.stream().map(WmsInvStatsCount::getWarehouseId).toList());
            sc.setPositionIdList(scList.stream().map(WmsInvStatsCount::getPositionId).toList());
            sc.setInvCount(scList.stream().map(WmsInvStatsCount::getInvCount).reduce(BigDecimal.ZERO, BigDecimal::add));
            sc.setAvlCount(scList.stream().map(WmsInvStatsCount::getAvlCount).reduce(BigDecimal.ZERO, BigDecimal::add));
            sc.setFrzCount(scList.stream().map(WmsInvStatsCount::getFrzCount).reduce(BigDecimal.ZERO, BigDecimal::add));
            rsMap.put(entry.getKey(), sc);
        }
        return rsMap;
    }
}
