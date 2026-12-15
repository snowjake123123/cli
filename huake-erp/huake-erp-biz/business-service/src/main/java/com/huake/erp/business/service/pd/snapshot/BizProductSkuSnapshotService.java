package com.huake.erp.business.service.pd.snapshot;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizProductSkuSnapshotMapper;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 产品sku表快照表 服务实现类
 *
 * @author xiaokang
 * @since 2025-04-25
 */
@Service
@Slf4j
public class BizProductSkuSnapshotService extends ServiceImpl<BizProductSkuSnapshotMapper, BizProductSkuSnapshot> {

    /**
     * 批量插入商品SKU快照
     * <p>
     * 本方法旨在提高插入效率，通过将大量数据分割成小块后批量插入
     * 主要解决了在处理大量数据插入时，一次性插入可能导致的内存溢出或数据库锁定问题
     *
     * @param skuSnapshots 商品SKU快照列表，包含多个BizProductSkuSnapshot对象
     * @return 插入的记录数，作为整数返回
     */
    public int batchInsert(List<BizProductSkuSnapshot> skuSnapshots) {
        if (CollUtil.isEmpty(skuSnapshots)) {
            return 0;
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        skuSnapshots.forEach(skuSnapshot -> {
            skuSnapshot.setOrgId(user.getOrgId());
            skuSnapshot.setTenantId(user.getTenantId());
        });

        List<List<BizProductSkuSnapshot>> split = CollUtil.split(skuSnapshots, NumberConstants.TWO_THOUSAND);
        AtomicInteger count = new AtomicInteger();
        split.forEach(list -> count.getAndAdd(baseMapper.batchInsert(list)));
        return count.get();
    }

    /**
     * 根据ID列表查询商品SKU快照
     *
     * @param skuSnapshotIdList 商品SKU快照ID列表
     * @return sku快照信息列表
     */
    public List<BizProductSkuSnapshot> querySkuSnapshotByIds(List<Long> skuSnapshotIdList) {
        if (CollUtil.isEmpty(skuSnapshotIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.querySkuSnapshotWithProductByIds(skuSnapshotIdList);
    }

    public void deleteByIds(List<Long> skuSnapshotIds) {
        if (CollUtil.isEmpty(skuSnapshotIds)) {
            return;
        }
        baseMapper.deleteBySkuIds(skuSnapshotIds);
    }
}
