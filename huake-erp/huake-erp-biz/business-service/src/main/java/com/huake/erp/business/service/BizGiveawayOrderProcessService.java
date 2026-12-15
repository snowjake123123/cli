package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.entity.BizGiveawayOrderProduct;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.service.WmsInvoiceQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 赠品订单流程 服务实现类
 *
 * @author jiangzc
 * @since 2023-10-24
 */
@Service
@Slf4j
public class BizGiveawayOrderProcessService {
    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private BizGiveawayOrderProductService giveawayOrderProductService;
    @Resource
    private WmsInvoiceQueryService wmsInvoiceQueryService;

    /**
     * 回填实发数量，判断后修改订单的出运状态
     *
     * @param transmission 订单数量传递
     */
    public void sourceLogisticsShippingOrder(OrderQuantityTransmissionVo transmission) {
        log.info("赠品订单==》出运计划单触发赠品订单修改出运状态,参数：{}", JSON.toJSONString(transmission));
        Long id = transmission.getId();
        BizGiveawayOrderBase orderBase = giveawayOrderBaseService.getBaseMapper().selectById(id);
        List<BizGiveawayOrderProduct> products = giveawayOrderProductService.getProductsByOrderId(id);

        List<OrderQuantityTransmissionVo.PdNum> pdNums = transmission.getPdNums();
        Map<Long, BigDecimal> map = MapUtil.newHashMap();
        for (OrderQuantityTransmissionVo.PdNum pdNum : pdNums) {
            if (map.containsKey(pdNum.getPdId())) {
                map.put(pdNum.getPdId(), map.get(pdNum.getPdId()).add(pdNum.getNormalQuantity()));
                continue;
            }
            map.put(pdNum.getPdId(), pdNum.getNormalQuantity());
        }

        if (checkInfo(transmission, orderBase, products, pdNums, map)) {
            return;
        }

        //构建修改信息 && 判断出运订单状态
        updateProducts(products, map);

        Integer shipmentStatus = wmsInvoiceQueryService.fullShipment(id);
        if (!shipmentStatus.equals(orderBase.getShipmentStatus())) {
            orderBase.setShipmentStatus(shipmentStatus);
            giveawayOrderBaseService.getBaseMapper().updateById(orderBase);
        }

        // 更新订单状态
        if (Objects.equals(WmsShipmentStatusEnum.IS_OUTBOUND.getStatus(), shipmentStatus)) {
            giveawayOrderBaseService.updateStatus(id);
        }
    }

    private void updateProducts(List<BizGiveawayOrderProduct> products, Map<Long, BigDecimal> map) {
        // 同pdId多行（拆单场景）时本批出库量按行剩余应出量分摊，避免每行都累加整批数量造成复计
        Map<Long, BigDecimal> remainingMap = new HashMap<>(map);
        List<BizGiveawayOrderProduct> updateEntities = new ArrayList<>();
        for (BizGiveawayOrderProduct product : products) {
            if (map.containsKey(product.getPdId())) {
                BizGiveawayOrderProduct updateEntity = new BizGiveawayOrderProduct();
                BigDecimal existed =
                        ObjectUtil.isNull(product.getActualAmount()) ? BigDecimal.ZERO : product.getActualAmount();
                BigDecimal cap = product.getGiveawayCount().subtract(existed).max(BigDecimal.ZERO);
                BigDecimal addCount = remainingMap.get(product.getPdId()).min(cap);
                remainingMap.put(product.getPdId(), remainingMap.get(product.getPdId()).subtract(addCount));
                updateEntity.setActualAmount(existed.add(addCount));
                updateEntity.setId(product.getId());
                updateEntities.add(updateEntity);
                product.setActualAmount(existed.add(addCount));
            }
        }
        giveawayOrderProductService.updateBatchById(updateEntities);
    }


    /**
     * 生产任务单更新 赠品订单的入库状态
     *
     * @param transmission 订单数量传递
     */
    public void sourceProductionReceiptOrder(OrderQuantityTransmissionVo transmission) {
        log.info("赠品订单==》由生产任务单入库,传递的参数：{}", JSON.toJSONString(transmission));
        receiptOrder(transmission);
    }

    /**
     * 采购订单更新 赠品订单的入库状态
     *
     * @param transmission 订单数量传递
     */
    public void sourcePurchaseReceiptOrder(OrderQuantityTransmissionVo transmission) {
        log.info("赠品订单==》由采购订单入库,传递的参数：{}", JSON.toJSONString(transmission));
        receiptOrder(transmission);
    }

    private void receiptOrder(OrderQuantityTransmissionVo transmission) {
        Long id = transmission.getId();
        BizGiveawayOrderBase orderBase = giveawayOrderBaseService.getById(id);
        List<BizGiveawayOrderProduct> products = giveawayOrderProductService.getProductsByOrderId(id);

        List<OrderQuantityTransmissionVo.PdNum> pdNums = transmission.getPdNums();
        Map<Long, BigDecimal> pdMap = pdNums.stream().collect(Collectors
                .toMap(OrderQuantityTransmissionVo.PdNum::getPdId, OrderQuantityTransmissionVo.PdNum::getNormalQuantity,
                        BigDecimal::add));

        //参数校验
        if (checkInfo(transmission, orderBase, products, pdNums, pdMap)) {
            return;
        }

        boolean flag = updateProductsAndGetOutboundStatus(products, pdMap);

        Integer warehousingStatus = Boolean.TRUE.equals(flag) ? WmsEntryStatusEnum.IS_ENTRY.getEntryStatus()
                : WmsEntryStatusEnum.PART_ENTRY.getEntryStatus();

        orderBase.setWarehousingStatus(warehousingStatus);
        giveawayOrderBaseService.updateById(orderBase);

        if (Boolean.TRUE.equals(flag)) {
            giveawayOrderBaseService.updateStatus(id);
        }
    }

    private static boolean checkInfo(OrderQuantityTransmissionVo transmission, BizGiveawayOrderBase orderBase,
                                     List<BizGiveawayOrderProduct> products,
                                     List<OrderQuantityTransmissionVo.PdNum> pdNums, Map<Long, BigDecimal> map) {
        if (ObjectUtil.isNull(orderBase)) {
            log.info("赠品订单==》出运计划单触发赠品订单修改出运状态 【ERROR】没有查询到订单，结束，id：{}",
                    transmission.getId());
            return true;
        }
        if (CollUtil.isEmpty(products)) {
            log.info("赠品订单==》出运计划单触发赠品订单修改出运状态 【ERROR】对应订单产品信息为空，结束，id：{}",
                    transmission.getId());
            return true;
        }
        if (CollUtil.isEmpty(pdNums)) {
            log.info("赠品订单==》出运计划单触发赠品订单修改出运状态 【ERROR】传入的产品信息为空，结束，id：{}",
                    transmission.getId());
            return true;
        }
        if (products.stream().noneMatch(item -> map.containsKey(item.getPdId()))) {
            log.info("赠品订单==》出运计划单触发赠品订单修改出运状态 【ERROR】传入产品与订单产品不匹配，结束，传入商品{}，订单商品：{}",
                    JSON.toJSONString(products), JSON.toJSONString(pdNums));
            return true;
        }
        return false;
    }

    private boolean updateProductsAndGetOutboundStatus(List<BizGiveawayOrderProduct> products,
                                                       Map<Long, BigDecimal> pdMap) {
        boolean flag = Boolean.TRUE;
        // 同pdId多行（拆单场景）时本批入库量按行剩余应入量分摊，避免每行都累加整批数量造成复计
        Map<Long, BigDecimal> remainingMap = new HashMap<>(pdMap);
        for (BizGiveawayOrderProduct product : products) {
            //根据
            BigDecimal count = product.getGiveawayCount();
            BigDecimal receiptQuantity = product.getReceiptQuantity();
            if (ObjectUtil.isNull(receiptQuantity)) {
                receiptQuantity = BigDecimal.ZERO;
            }
            if (remainingMap.containsKey(product.getPdId())) {
                BigDecimal remaining = remainingMap.get(product.getPdId());
                BigDecimal addCount = remaining.min(count.subtract(receiptQuantity).max(BigDecimal.ZERO));
                remainingMap.put(product.getPdId(), remaining.subtract(addCount));
                receiptQuantity = addCount.add(receiptQuantity);
            }
            if (receiptQuantity.compareTo(count) < 0) {
                flag = false;
            }
            product.setReceiptQuantity(receiptQuantity);
        }
        giveawayOrderProductService.updateBatchById(products);
        return flag;
    }
}
