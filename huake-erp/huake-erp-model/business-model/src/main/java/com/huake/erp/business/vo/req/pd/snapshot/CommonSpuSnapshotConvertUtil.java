package com.huake.erp.business.vo.req.pd.snapshot;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 产品快照转换工具类
 *
 * @author xiaokang
 * @since 2025-04-23
 */
@Slf4j
public class CommonSpuSnapshotConvertUtil {

    /**
     * 单据产品转换
     *
     * @param spuSnapshotList  出口订单产品快照集合
     * @param orderProductList 订单产品集合
     */
    public static void convert(List<BizProductSpuSnapshot> spuSnapshotList, List<? extends BizCommonSpuSnapshotVo> orderProductList) {
        if (CollUtil.isEmpty(orderProductList) || CollUtil.isEmpty(spuSnapshotList)) {
            return;
        }
        Map<Long, BizProductSpuSnapshot> snapshotMap = spuSnapshotList.stream().collect(
                Collectors.toMap(BizProductSpuSnapshot::getSpuSnapshotId, Function.identity()));
        for (BizCommonSpuSnapshotVo orderProduct : orderProductList) {
            if (snapshotMap.containsKey(orderProduct.getSpuSnapshotId())) {
                BizProductSpuSnapshot spuSnapshot = snapshotMap.get(orderProduct.getSpuSnapshotId());
                BeanUtil.copyProperties(spuSnapshot, orderProduct);
            }
        }
    }

    /**
     * 单据sku产品转换
     *
     * @param skuSnapshotList sku 快照信息
     * @param orderProductList          订单产品集合
     */
    public static void convertSku(List<BizProductSkuSnapshot> skuSnapshotList, List<? extends BizCommonSkuSnapshotVo> orderProductList) {
        if (CollUtil.isEmpty(orderProductList) || CollUtil.isEmpty(skuSnapshotList)) {
            return;
        }
        Map<Long, BizProductSkuSnapshot> snapshotMap = skuSnapshotList.stream().collect(
                Collectors.toMap(BizProductSkuSnapshot::getSkuSnapshotId, Function.identity()));
        for (BizCommonSkuSnapshotVo orderProduct : orderProductList) {
            if (snapshotMap.containsKey(orderProduct.getSkuSnapshotId())) {
                BizProductSkuSnapshot spuSnapshot = snapshotMap.get(orderProduct.getSkuSnapshotId());
                BeanUtil.copyProperties(spuSnapshot, orderProduct);
            }
        }
    }
}
