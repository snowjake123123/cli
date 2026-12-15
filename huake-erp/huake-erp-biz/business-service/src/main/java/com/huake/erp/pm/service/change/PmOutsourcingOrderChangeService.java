package com.huake.erp.pm.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.MessageChangeUtil;
import com.huake.erp.business.vo.req.change.BizChangeOrderProductReqVo;
import com.huake.erp.business.vo.req.change.BizOrderChangeOrderReqVo;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.dao.PmOutsourcingOrderMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import com.huake.erp.pm.service.PmOutsourcingOrderProductService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 委外订单变更服务类
 *
 * @author heyangyang
 * @since 2026-03-12
 */

@Service
@Slf4j
public class PmOutsourcingOrderChangeService extends ServiceImpl<PmOutsourcingOrderMapper, PmOutsourcingOrder> {

    @Resource
    private PmOutsourcingOrderProductService pmOutsourcingOrderProductService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private PmOutsourcingEntryChangeService pmOutsourcingEntryChangeService;
    @Resource
    private PmOutsourcingIssueChangeService pmOutsourcingIssueChangeService;
    @Resource
    private PmProductionReturnChangeService pmProductionReturnChangeService;

    /**
     * 委外订单变更
     *
     * @param outsourceChangeOrder 委外订单变更
     * @param bizSaleChangeReqVo   销售变更单
     */
    @Transactional(rollbackFor = Exception.class)
    public void changeOutsourcingOrder(BizOrderChangeOrderReqVo outsourceChangeOrder,
                                       BizSaleChangeReqVo bizSaleChangeReqVo,
                                       List<MessagePushParamVo> pushList,
                                       BizOrderChangeParamVo param) {
        // 校验订单是否可撤回
        List<PmOutsourcingOrder> outsourcingOrderBases = list(new LambdaQueryWrapper<PmOutsourcingOrder>()
                .in(PmOutsourcingOrder::getSourceOrderId, outsourceChangeOrder.getSourceOrderId())
                .eq(PmOutsourcingOrder::getSource, 1)
                .ne(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
        );

        if (CollUtil.isEmpty(outsourcingOrderBases)) {
            log.error("订单有误，数量是:{}", outsourcingOrderBases.size());
            return;
        }

        // 订单变更单产品信息（同skuPdId多备货方式行合并数量，避免toMap重复键抛异常）
        List<BizChangeOrderProductReqVo> orderChangeOrderDetailList = outsourceChangeOrder.getOrderChangeOrderDetailList();
        Map<Long, BizChangeOrderProductReqVo> productChangeMap = new java.util.HashMap<>();
        for (BizChangeOrderProductReqVo detail : orderChangeOrderDetailList) {
            BizChangeOrderProductReqVo merged = productChangeMap.computeIfAbsent(detail.getSkuPdId(), key -> {
                BizChangeOrderProductReqVo created = new BizChangeOrderProductReqVo();
                created.setPdId(detail.getPdId());
                created.setSkuPdId(key);
                created.setNormalQuantity(BigDecimal.ZERO);
                created.setGiveawayQuantity(BigDecimal.ZERO);
                return created;
            });
            merged.setNormalQuantity(AmountUtil.add(merged.getNormalQuantity(), detail.getNormalQuantity()));
            merged.setGiveawayQuantity(AmountUtil.add(merged.getGiveawayQuantity(), detail.getGiveawayQuantity()));
        }

        List<Long> updatedOrderIds = new java.util.ArrayList<>();
        for (PmOutsourcingOrder outsourcingOrderBase : outsourcingOrderBases) {
            // 数据库产品信息
            List<PmOutsourcingOrderProduct> pmOutsourcingOrderProductList = pmOutsourcingOrderProductService.getProductByOrderId(outsourcingOrderBase.getOrderId());

            List<PmOutsourcingOrderProduct> updateProductList = Lists.newArrayList();
            for (PmOutsourcingOrderProduct product : pmOutsourcingOrderProductList) {
                BizChangeOrderProductReqVo bizOrderChangeOrderProductReqVo = productChangeMap.get(product.getSkuPdId());
                if (Objects.isNull(bizOrderChangeOrderProductReqVo)) {
                    continue;
                }
                BigDecimal saleNum = AmountUtil.add(bizOrderChangeOrderProductReqVo.getNormalQuantity(), bizOrderChangeOrderProductReqVo.getGiveawayQuantity());
                if (product.getSaleNum().compareTo(saleNum) <= 0) {
                    continue;
                }
                product.setSaleNum(saleNum);
                product.setReplenishmentQuantity(product.getProductionNum().subtract(product.getSaleNum()));
                updateProductList.add(product);
            }
            // 如果没有更新则不进行数据处理
            if (CollUtil.isEmpty(updateProductList)) {
                // 本次未被扣减也可能是未备货空壳单（变更明细不携带它）：产品已全0则脱离父单并联动入库单
                // 无产品行的单据不参与：空流 allMatch 恒为 true，会把没明细可判定的单误脱离
                if (CollUtil.isNotEmpty(pmOutsourcingOrderProductList) && pmOutsourcingOrderProductList.stream()
                        .allMatch(product -> product.getSaleNum().compareTo(BigDecimal.ZERO) == 0)) {
                    handlerProductionOrderTopLevel(outsourcingOrderBase);
                    updatedOrderIds.add(outsourcingOrderBase.getOrderId());
                }
                continue;
            }
            pmOutsourcingOrderProductService.updateBatchById(updateProductList);
            updatedOrderIds.add(outsourcingOrderBase.getOrderId());
            if (pmOutsourcingOrderProductList.stream().allMatch(product -> product.getSaleNum().compareTo(BigDecimal.ZERO) == 0)) {
                handlerProductionOrderTopLevel(outsourcingOrderBase);
            }
        }
        // 委外入库单处理（只处理本次实际被扣减/顶级化的委外订单，循环外一次下发）；
        // 变更消息同样只在实际有单据被处理时发，空明细兜底下发不重复通知
        if (CollUtil.isNotEmpty(updatedOrderIds)) {
            pmOutsourcingEntryChangeService.saleChangeOrder(bizSaleChangeReqVo, pushList, param, updatedOrderIds);
            // 组装发送的消息
            pushList.addAll(handlerPushMsg(outsourcingOrderBases, param));
        }
    }

    /**
     * 冻结下游订单
     *
     * @param supplyIdList 订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(List<Long> supplyIdList) {
        log.info("PmOutsourcingOrderCancelService::freezeOrderWithBackward: {}", supplyIdList);
        if (CollUtil.isEmpty(supplyIdList)) {
            return;
        }
        List<PmOutsourcingOrder> outsourcingOrderBases = list(new LambdaQueryWrapper<PmOutsourcingOrder>()
                .in(PmOutsourcingOrder::getSourceOrderId, supplyIdList)
                .eq(PmOutsourcingOrder::getSource, 1)
                .ne(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
        );
        if (CollUtil.isEmpty(outsourcingOrderBases)) {
            return;
        }
        // 生产任务单冻结
        update(new LambdaUpdateWrapper<PmOutsourcingOrder>()
                .set(PmOutsourcingOrder::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmOutsourcingOrder::getSourceOrderId, supplyIdList)
                .eq(PmOutsourcingOrder::getSource, 1));
        Set<Long> allSubBillIds = outsourcingOrderBases.stream().map(PmOutsourcingOrder::getOrderId).collect(Collectors.toSet());
        // 2.委外入库单
        pmOutsourcingEntryChangeService.freezeDownstream(allSubBillIds);
        // 3.委外发料单
        pmOutsourcingIssueChangeService.freezeDownstream(allSubBillIds);
        // 4.退料入库单
        pmProductionReturnChangeService.freezeDownstream(allSubBillIds);
    }

    /**
     * 解冻下游订单
     *
     * @param supplyIdList 订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream(List<Long> supplyIdList) {
        log.info("PmOutsourcingOrderCancelService::freezeOrderWithBackward: {}", supplyIdList);
        if (CollUtil.isEmpty(supplyIdList)) {
            return;
        }
        List<PmOutsourcingOrder> outsourcingOrderBases = list(new LambdaQueryWrapper<PmOutsourcingOrder>()
                .in(PmOutsourcingOrder::getSourceOrderId, supplyIdList)
                .eq(PmOutsourcingOrder::getSource, 1)
                .ne(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
        );
        if (CollUtil.isEmpty(outsourcingOrderBases)) {
            return;
        }
        // 生产任务单冻结
        update(new LambdaUpdateWrapper<PmOutsourcingOrder>()
                .set(PmOutsourcingOrder::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmOutsourcingOrder::getSourceOrderId, supplyIdList)
                .eq(PmOutsourcingOrder::getSource, 1));
        Set<Long> allSubBillIds = outsourcingOrderBases.stream().map(PmOutsourcingOrder::getOrderId).collect(Collectors.toSet());
        // 2.委外入库单
        pmOutsourcingEntryChangeService.unfreezeDownstream(allSubBillIds);
        // 3.委外发料单
        pmOutsourcingIssueChangeService.unfreezeDownstream(allSubBillIds);
        // 4.退料入库单
        pmProductionReturnChangeService.unfreezeDownstream(allSubBillIds);
    }

    /**
     * 订单顶级处理
     *
     * @param productionOrderBase 订单信息
     */
    private void handlerProductionOrderTopLevel(PmOutsourcingOrder productionOrderBase) {
        LambdaUpdateWrapper<PmOutsourcingOrder> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingOrder>()
                .eq(PmOutsourcingOrder::getOrderId, productionOrderBase.getOrderId())
                .set(PmOutsourcingOrder::getSource, 0)
                .set(PmOutsourcingOrder::getSaleType, null)
                .set(PmOutsourcingOrder::getSaleId, null)
                .set(PmOutsourcingOrder::getSaleCode, null)
                .set(PmOutsourcingOrder::getSaleCreateBy, null)
                .set(PmOutsourcingOrder::getSaleCreateName, null)
                .set(PmOutsourcingOrder::getSourceOrderId, null)
                .set(PmOutsourcingOrder::getSourceOrderType, null)
                .set(PmOutsourcingOrder::getSourceOrderCode, null)
                .set(PmOutsourcingOrder::getSourceOrderPreparedBy, null)
                .set(PmOutsourcingOrder::getSourceOrderPreparedName, null);
        update(updateWrapper);

        // 全景图中的顶级单据处置，更改当前节点为父节点的子级节点成为顶级节点
        wmsOrderTraceService.updateTraceTopNote(Collections.singletonList(productionOrderBase.getOrderId()));
    }

    /**
     * 组装需要发送的消息
     *
     * @param outsourcingOrderBaseList 变更的数据
     * @param param                    变更信息
     * @return 发送的消息信息
     */
    private List<MessagePushParamVo> handlerPushMsg(List<PmOutsourcingOrder> outsourcingOrderBaseList, BizOrderChangeParamVo param) {
        if (CollUtil.isEmpty(outsourcingOrderBaseList)) {
            return com.google.common.collect.Lists.newArrayList();
        }
        Map<Long, List<PmOutsourcingOrder>> applicationCancelMap =
                outsourcingOrderBaseList.stream().collect(Collectors.groupingBy(PmOutsourcingOrder::getPreparedBy));
        return MessageChangeUtil.getMessageChangePush(param, applicationCancelMap, PmOutsourcingOrder::getOrderId,
                PmOutsourcingOrder::getBillCode, PmOutsourcingOrder::getCreateBy, BizSourceBillTypeEnum.OUTSOURCING_ORDER);
    }
}
