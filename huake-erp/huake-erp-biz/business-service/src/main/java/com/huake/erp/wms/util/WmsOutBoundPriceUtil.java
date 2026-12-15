package com.huake.erp.wms.util;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.vo.resp.cal.WmsInvCalSalePdVo;
import com.huake.erp.wms.vo.resp.cal.WmsInvIbdCalVo;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 出库单移动加权等价格工具类
 *
 * @author heyangyang
 * @since 2025-04-11
 */
public class WmsOutBoundPriceUtil {

    /**
     * 构建每条产品对应销售订单的备货数量明细
     *
     * @param allIbdCalVos   拣配-出库产品
     * @param priceCalParams 需要走库存计算的参数 key：产品id value：走库存出库的数量
     * @return 每条产品在对应销售订单的备货数量明细
     */
    public static Map<String, WmsInvCalSalePdVo> buildPdStockUpMapByIbdList(List<WmsInvIbdCalVo> allIbdCalVos,
                                                                            Map<Long, BigDecimal> priceCalParams) {
        Map<String, WmsInvCalSalePdVo> pdStockUpMap = new HashMap<>();
        //出库产品数据
        allIbdCalVos.forEach(ibd -> {
            if (ibd.getSaleOrderCode().equals(CommonConstants.SALE_ORDER_CODE_EMPTY)) {
                if (priceCalParams.containsKey(ibd.getSkuPdId())) {
                    priceCalParams.put(ibd.getSkuPdId(), priceCalParams.get(ibd.getSkuPdId()).add(ibd.getCalCount()));
                } else {
                    priceCalParams.put(ibd.getSkuPdId(), ibd.getCalCount());
                }
                if (pdStockUpMap.containsKey(ibd.getKeySkuPdOrder())) {
                    WmsInvCalSalePdVo wmsInvCalSalePdVo = pdStockUpMap.get(ibd.getKeySkuPdOrder());
                    wmsInvCalSalePdVo.setInvCount(wmsInvCalSalePdVo.getInvCount().add(ibd.getCalCount()));
                } else {
                    WmsInvCalSalePdVo salePdVo = new WmsInvCalSalePdVo();
                    salePdVo.setSkuPdId(ibd.getSkuPdId());
                    salePdVo.setOrderId(ibd.getSaleOrderId());
                    salePdVo.setInvCount(ibd.getCalCount());
                    pdStockUpMap.put(ibd.getKeySkuPdOrder(), salePdVo);
                }
            } else {
                if (pdStockUpMap.containsKey(ibd.getKeySkuPdOrder())) {
                    WmsInvCalSalePdVo wmsInvCalSalePdVo = pdStockUpMap.get(ibd.getKeySkuPdOrder());
                    wmsInvCalSalePdVo.setSpecialCount(wmsInvCalSalePdVo.getSpecialCount().add(ibd.getCalCount()));
                } else {
                    WmsInvCalSalePdVo salePdVo = new WmsInvCalSalePdVo();
                    salePdVo.setSkuPdId(ibd.getSkuPdId());
                    salePdVo.setOrderId(ibd.getSaleOrderId());
                    salePdVo.setSpecialCount(ibd.getCalCount());
                    pdStockUpMap.put(ibd.getKeySkuPdOrder(), salePdVo);
                }
            }

        });
        return pdStockUpMap;
    }

    public static BigDecimal calSpecialUnitPrice(List<WmsInvIbdCalVo> calVos) {
        if (CollUtil.isEmpty(calVos)) {
            return BigDecimal.ZERO;
        }
        BigDecimal amountTotal = calVos.stream().map(r -> AmountUtil.multiplySevenPlaces(r.getCalCount(), r.getUnitPrice())).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal countTotal = calVos.stream().map(WmsInvIbdCalVo::getCalCount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return AmountUtil.divideSevenPlaces(amountTotal, countTotal);
    }

}
