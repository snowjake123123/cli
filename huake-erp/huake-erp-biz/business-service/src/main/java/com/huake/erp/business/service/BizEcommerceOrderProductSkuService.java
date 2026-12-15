package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizEcommerceOrderProductSkuMapper;
import com.huake.erp.business.entity.BizEcommerceOrderProductSku;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 电商订单产品SKU服务
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Service
public class BizEcommerceOrderProductSkuService extends ServiceImpl<BizEcommerceOrderProductSkuMapper, BizEcommerceOrderProductSku> {

    @Resource
    private BizProductSkuSnapshotService bizProductSkuSnapshotService;

    /**
     * 根据订单id查询SKU明细
     *
     * @param orderId 订单id
     * @return SKU列表
     */
    public List<BizEcommerceOrderProductSku> listByOrderId(Long orderId) {
        if (orderId == null) {
            return Collections.emptyList();
        }
        List<BizEcommerceOrderProductSku> skuList = list(new LambdaQueryWrapper<BizEcommerceOrderProductSku>()
                .eq(BizEcommerceOrderProductSku::getOrderId, orderId)
                .orderByAsc(BizEcommerceOrderProductSku::getSpuSnapshotId, BizEcommerceOrderProductSku::getId));
        normalizeStockType(skuList);
        return skuList;
    }

    /**
     * 查询提交出库所需SKU字段
     *
     * @param orderId 订单id
     * @return SKU列表
     */
    public List<BizEcommerceOrderProductSku> listSubmitFieldsByOrderId(Long orderId) {
        if (Objects.isNull(orderId)) {
            return Collections.emptyList();
        }
        List<BizEcommerceOrderProductSku> skuList = list(new LambdaQueryWrapper<BizEcommerceOrderProductSku>()
                .select(BizEcommerceOrderProductSku::getSpuSnapshotId,
                        BizEcommerceOrderProductSku::getSkuSnapshotId,
                        BizEcommerceOrderProductSku::getStockType,
                        BizEcommerceOrderProductSku::getSkuQuantity)
                .eq(BizEcommerceOrderProductSku::getOrderId, orderId)
                .orderByAsc(BizEcommerceOrderProductSku::getSpuSnapshotId, BizEcommerceOrderProductSku::getId));
        normalizeStockType(skuList);
        return skuList;
    }

    /**
     * 根据订单id查询SKU快照id列表
     *
     * @param orderId 订单id
     * @return SKU快照id列表
     */
    public List<Long> listSkuSnapshotIdsByOrderId(Long orderId) {
        if (Objects.isNull(orderId)) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<BizEcommerceOrderProductSku>()
                .select(BizEcommerceOrderProductSku::getSkuSnapshotId)
                .eq(BizEcommerceOrderProductSku::getOrderId, orderId))
                .stream()
                .map(BizEcommerceOrderProductSku::getSkuSnapshotId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
    }

    /**
     * 根据SPU快照id集合查询SKU明细
     *
     * @param spuSnapshotIds SPU快照id集合
     * @return SKU列表
     */
    public List<BizEcommerceOrderProductSku> listBySpuSnapshotIds(List<Long> spuSnapshotIds) {
        if (CollUtil.isEmpty(spuSnapshotIds)) {
            return Collections.emptyList();
        }
        List<Long> distinctIds = spuSnapshotIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(distinctIds)) {
            return Collections.emptyList();
        }
        List<BizEcommerceOrderProductSku> skuList = baseMapper.listBySpuSnapshotIds(distinctIds);
        normalizeStockType(skuList);
        return skuList;
    }

    /**
     * 根据订单id删除SKU明细
     *
     * @param orderId 订单id
     */
    public void removeByOrderId(Long orderId) {
        if (orderId == null) {
            return;
        }
        remove(new LambdaQueryWrapper<BizEcommerceOrderProductSku>()
                .eq(BizEcommerceOrderProductSku::getOrderId, orderId));
    }

    /**
     * 批量新增SKU明细
     *
     * @param skuList SKU列表
     */
    public void saveBatchIfPresent(List<BizEcommerceOrderProductSku> skuList) {
        if (CollUtil.isEmpty(skuList)) {
            return;
        }
        saveBatch(skuList);
    }

    /**
     * 创建SKU行并记录日志
     *
     * @param sku          SKU行
     * @param skuSnapshot  SKU快照
     * @return SKU行id
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> createSkuForLog(BizEcommerceOrderProductSku sku,
                                            BizProductSkuSnapshot skuSnapshot) {
        bizProductSkuSnapshotService.batchInsert(List.of(skuSnapshot));
        save(sku);
        return BaseResult.ofSuccess(sku.getId());
    }

    /**
     * 更新SKU行并记录日志
     *
     * @param sku          SKU行
     * @param skuSnapshot  SKU快照
     * @return 更新结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateSkuForLog(BizEcommerceOrderProductSku sku,
                                               BizProductSkuSnapshot skuSnapshot) {
        bizProductSkuSnapshotService.batchInsert(List.of(skuSnapshot));
        boolean updated = update(new LambdaUpdateWrapper<BizEcommerceOrderProductSku>()
                .set(BizEcommerceOrderProductSku::getOrderId, sku.getOrderId())
                .set(BizEcommerceOrderProductSku::getStockType, sku.getStockType())
                .set(BizEcommerceOrderProductSku::getSkuQuantity, sku.getSkuQuantity())
                .set(BizEcommerceOrderProductSku::getSpuSnapshotId, sku.getSpuSnapshotId())
                .set(BizEcommerceOrderProductSku::getSkuSnapshotId, sku.getSkuSnapshotId())
                .eq(BizEcommerceOrderProductSku::getId, sku.getId()));
        return BaseResult.ofSuccess(updated);
    }

    /**
     * 统一归一SKU备货方式
     *
     * @param skuList SKU列表
     */
    private void normalizeStockType(List<BizEcommerceOrderProductSku> skuList) {
        if (CollUtil.isEmpty(skuList)) {
            return;
        }
        Integer repertoryStockType = BizPdStockUpEnum.REPERTORY.getStockUp();
        for (BizEcommerceOrderProductSku sku : skuList) {
            if (Objects.nonNull(sku) && !Objects.equals(sku.getStockType(), repertoryStockType)) {
                // 电商订单SKU备货方式暂固定为库存，查询结果统一按库存口径返回。
                sku.setStockType(repertoryStockType);
            }
        }
    }
}
