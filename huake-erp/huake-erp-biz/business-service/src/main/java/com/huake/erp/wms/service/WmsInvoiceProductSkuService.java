package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.WmsInvoiceProductSkuMapper;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 物流发货单-产品关联表 服务实现类
 *
 * @author heyangyang
 * @since 2026-04-21
 */
@Service
public class WmsInvoiceProductSkuService extends ServiceImpl<WmsInvoiceProductSkuMapper, WmsInvoiceProductSku> implements IService<WmsInvoiceProductSku> {

    /**
     * 根据物流发货单产品id列表查询物流发货单-产品关联表列表
     *
     * @param invoiceProductIdList
     * @return 出运计划单产品sku信息
     */
    public List<WmsInvoiceProductSku> getInvoiceProductSkuListByProductIdList(List<Long> invoiceProductIdList) {
        if (CollUtil.isEmpty(invoiceProductIdList)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<WmsInvoiceProductSku> queryWrapper = new LambdaQueryWrapper<WmsInvoiceProductSku>()
                .in(WmsInvoiceProductSku::getInvoiceProductId, invoiceProductIdList);
        return list(queryWrapper);
    }

    /**
     * 批量更新物流发货单-产品关联表
     *
     * @param productSkuList 批量更新的物流发货单-产品关联表列表
     */
    public void updatePartBatch(List<WmsInvoiceProductSku> productSkuList) {
        if (CollUtil.isEmpty(productSkuList)) {
            return;
        }
        List<Long> invoiceProductIdList = productSkuList.stream().map(WmsInvoiceProductSku::getInvoiceProductId).collect(Collectors.toList());
        List<WmsInvoiceProductSku> invoiceProductSkuList = this.getInvoiceProductSkuListByProductIdList(invoiceProductIdList);
        Map<Long, WmsInvoiceProductSku> productSkuMap = invoiceProductSkuList.stream().collect(Collectors.toMap(WmsInvoiceProductSku::getInvoiceProductSkuId, Function.identity()));

        for (WmsInvoiceProductSku wmsInvoiceProductSku : productSkuList) {
            if (Objects.isNull(wmsInvoiceProductSku.getSkuPlannedShipmentCount()) || wmsInvoiceProductSku.getSkuPlannedShipmentCount().compareTo(BigDecimal.ZERO) == 0) {
                wmsInvoiceProductSku.setNonDirectDeliveryNum(wmsInvoiceProductSku.getSkuPlannedShipmentCount());
                wmsInvoiceProductSku.setDirectDeliveryNum(wmsInvoiceProductSku.getSkuPlannedShipmentCount());
            }

            // 优先发送本单标品数量、其次发送本单赠品数量，其他超量发货的为标品数量
            BigDecimal skuPlannedShipmentCount = wmsInvoiceProductSku.getSkuPlannedShipmentCount();

            WmsInvoiceProductSku dbProductSku = productSkuMap.get(wmsInvoiceProductSku.getInvoiceProductSkuId());
            BigDecimal remainingNormalQuantity = AmountUtil.add(dbProductSku.getSkuNormalQuantity())
                    .subtract(AmountUtil.add(dbProductSku.getSkuSentNormalQuantity()));
            BigDecimal remainingGiveawayQuantity = AmountUtil.add(dbProductSku.getSkuGiveawayQuantity())
                    .subtract(AmountUtil.add(dbProductSku.getSkuSentGiveawayQuantity()));

            BigDecimal normalQuantity;
            BigDecimal giveawayQuantity;

            // 本次发货数量
            BigDecimal shipmentCount = Objects.isNull(skuPlannedShipmentCount) ? BigDecimal.ZERO : skuPlannedShipmentCount;

            // 1. 优先填充标品数量
            if (Objects.isNull(shipmentCount) || shipmentCount.compareTo(remainingNormalQuantity) <= 0) {
                // 发货数量不超过标品剩余量，全部为标品
                normalQuantity = shipmentCount;
                giveawayQuantity = BigDecimal.ZERO;
            } else {
                // 发货数量超过标品剩余量，先填满标品
                normalQuantity = remainingNormalQuantity;
                shipmentCount = shipmentCount.subtract(remainingNormalQuantity);

                // 2. 剩余数量填充赠品
                if (shipmentCount.compareTo(remainingGiveawayQuantity) <= 0) {
                    // 剩余数量不超过赠品剩余量，全部为赠品
                    giveawayQuantity = shipmentCount;
                } else {
                    // 剩余数量超过赠品剩余量，填满赠品，超出部分作为标品
                    giveawayQuantity = remainingGiveawayQuantity;
                    BigDecimal excessQuantity = shipmentCount.subtract(remainingGiveawayQuantity);
                    // 3. 超出的部分作为标品数量
                    normalQuantity = normalQuantity.add(excessQuantity);
                }
            }

            // 设置本次发送的标品数量和赠品数量
            wmsInvoiceProductSku.setNormalQuantity(normalQuantity);
            wmsInvoiceProductSku.setGiveawayQuantity(giveawayQuantity);

        }
        baseMapper.updateSaveData(productSkuList);
//        updateBatchById(productSkuList);
    }

    /**
     * 获取历史出库单产品信息
     *
     * @param sourceOrderType 源单类型
     * @param sourceOrderId   源单ID
     * @param saleId          销售单ID
     * @return 历史出库单产品信息
     */
    public List<WmsInvoiceProductSku> listHistorySkuInfo(Integer sourceOrderType, Long sourceOrderId, Long saleId) {
        return baseMapper.listHistorySkuInfo(sourceOrderType, sourceOrderId, saleId);
    }

    /**
     * 根据出运计划单id集合 删除出运计划单sku信息
     *
     * @param invoiceIds 出运计划单id集合
     */
    public void deleteByInvoiceIdList(List<Long> invoiceIds) {
        if (CollUtil.isEmpty(invoiceIds)) {
            return;
        }

        baseMapper.deleteByInvoiceIdList(invoiceIds);
    }
}
