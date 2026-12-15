package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.wms.dao.WmsOutboundDeliveryProductSkuMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.vo.resp.WmsOutboundProductMoveVo;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 出库单产品sku信息 服务实现类
 *
 * @author heyangyang
 * @since 2025-04-10
 */
@Service
public class WmsOutboundDeliveryProductSkuService extends ServiceImpl<WmsOutboundDeliveryProductSkuMapper, WmsOutboundDeliveryProductSku>
        implements IService<WmsOutboundDeliveryProductSku> {

    /**
     * 根据出库单产品主键id获取产品sku信息
     *
     * @param productIdList 出库单产品id集合
     * @return
     */
    public List<WmsOutboundDeliveryProductSku> selectSkuByProductIds(List<Long> productIdList) {
        if (CollUtil.isEmpty(productIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectSkuByProductIds(productIdList);
    }

    public List<WmsOutboundProductMoveVo> getProductSkusByOrderId(List<Long> orderIds, List<Integer> orderTypes, List<Long> pdIds,
                                                                  List<Long> skuPdIds, List<Long> excludeProductSkuIds) {
        return baseMapper.getProductSkusByOrderId(orderIds, orderTypes, pdIds, skuPdIds, excludeProductSkuIds);
    }

    /**
     * 根据出库单产品主键id获取产品sku信息
     *
     * @param skuList 出库单sku集合
     * @return
     */
    public List<WmsOutboundDeliveryProductSku> getHistorySkuByPdSkuId(List<WmsOutboundDeliveryProductSku> skuList) {
        List<String> skuPdCodes = skuList.stream().map(WmsOutboundDeliveryProductSku::getSkuPdCode).distinct().collect(Collectors.toList());
        List<Long> excludeIds = skuList.stream().map(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductSkuId).distinct().collect(Collectors.toList());
        return baseMapper.getHistorySkuByPdSkuId(skuPdCodes, excludeIds);
    }


    /**
     * 通过【拣配包装订单ID集】查询产品的出库总成本
     *
     * @param saleOrderIds
     * @return
     */
    public Map<Long, BigDecimal> sumPdTotalCostByPackingIdList(List<Long> saleOrderIds) {
        if (CollectionUtils.isEmpty(saleOrderIds)) {
            return Collections.emptyMap();
        }

        List<Map<String, Object>> totalCostListMap = baseMapper.sumPdTotalCostByPackingIdList(saleOrderIds);
        if (CollectionUtils.isEmpty(totalCostListMap)) {
            return Collections.emptyMap();
        }
        Map<Long, BigDecimal> pdTotalCostMap = new HashMap<>();
        totalCostListMap.forEach(entry -> {
            if (Objects.isNull(entry.get("pd_id"))) {
                return;
            }
            Long pdId = Long.valueOf(entry.get("pd_id").toString());
            BigDecimal totalCost = (BigDecimal) entry.get("outbound_cost");
            pdTotalCostMap.put(pdId, totalCost);
        });
        return pdTotalCostMap;
    }


    public WmsOutboundDeliveryProductSku selectByProductSkuId(Long id) {
        return baseMapper.selectByProductSkuId(id);
    }

    public void deleteByOutboundProductIds(List<Long> outboundProductIds) {
        baseMapper.delete(new LambdaQueryWrapper<>(WmsOutboundDeliveryProductSku.class).in(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductId, outboundProductIds));
    }
}
