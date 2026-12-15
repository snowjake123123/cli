package com.huake.erp.wms.service.inv;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsInvBaseMapper;
import com.huake.erp.wms.entity.WmsInvBase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/**
 * 库存查询服务
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Slf4j
@Service
public class WmsInvCommonService extends ServiceImpl<WmsInvBaseMapper, WmsInvBase> {

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsInventoryCostLayerService wmsInventoryCostLayerService;

    /**
     * 设置产品可用库存
     *
     * @param list               产品集合
     * @param skuPdIdFunc        skuPdId
     * @param availableStockFunc 可用库存
     * @param <T>                泛型
     */
    public <T> void setAvailableStock(List<T> list, ToLongFunction<T> skuPdIdFunc, BiConsumer<T, BigDecimal> availableStockFunc) {
        if (CollUtil.isEmpty(list)) {
            return;
        }

        Set<Long> skuPdIdList = list.stream()
                .mapToLong(skuPdIdFunc)
                .boxed()
                .collect(Collectors.toSet());

        if (CollUtil.isEmpty(skuPdIdList)) {
            return;
        }
        // 设置可用库存
        Map<Long, BigDecimal> pdInvMap = wmsInvRemoteQueryService.querySkuPdInventoryMap(skuPdIdList);
        // 设置分管人信息
        for (T t : list) {
            BigDecimal inv = pdInvMap.getOrDefault(skuPdIdFunc.applyAsLong(t), BigDecimal.ZERO);
            availableStockFunc.accept(t, inv);
        }
    }

    /**
     * 设置产品最新入库单价
     *
     * @param list               产品集合
     * @param skuPdIdFunc        skuPdId
     * @param entryUnitFunc      商品最近入库单价
     * @param <T>                泛型
     */
    public <T> void setEntryUnitPrice(List<T> list, ToLongFunction<T> skuPdIdFunc, BiConsumer<T, BigDecimal> entryUnitFunc) {
        if (CollUtil.isEmpty(list)) {
            return;
        }

        Set<Long> skuPdIdList = list.stream()
                .mapToLong(skuPdIdFunc)
                .boxed()
                .collect(Collectors.toSet());

        if (CollUtil.isEmpty(skuPdIdList)) {
            return;
        }
        Map<Long, BigDecimal> latestPriceMap =
                wmsInventoryCostLayerService.findLatestStandardReceiptUnitPrices(skuPdIdList);
        for (T t : list) {
            BigDecimal entryUnitPrice = latestPriceMap.getOrDefault(
                    skuPdIdFunc.applyAsLong(t), BigDecimal.ZERO);
            entryUnitFunc.accept(t, entryUnitPrice);
        }
    }
}

