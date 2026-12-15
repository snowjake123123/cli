package com.huake.erp.business.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizProductionOrderProductService;
import com.huake.erp.business.util.MessageChangeUtil;
import com.huake.erp.business.vo.req.change.BizChangeOrderProductReqVo;
import com.huake.erp.business.vo.req.change.BizOrderChangeOrderReqVo;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.service.change.PmProductionEntryChangeService;
import com.huake.erp.pm.service.change.PmProductionRequisitionChangeService;
import com.huake.erp.pm.service.change.PmProductionReturnChangeService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 生产订单变更服务类
 *
 * @author heyangyang
 * @since 2026-03-12
 */

@Service
@Slf4j
public class BizProductionChangeService extends ServiceImpl<BizProductionOrderBaseMapper, BizProductionOrderBase> {

    @Resource
    private BizProductionOrderProductService bizProductionOrderProductService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private PmProductionRequisitionChangeService pmProductionRequisitionChangeService;
    @Resource
    private PmProductionReturnChangeService pmProductionReturnChangeService;
    @Resource
    private PmProductionEntryChangeService pmProductionEntryChangeService;

    /**
     * 冻结下级单据
     *
     * @param supplyIdList 供应商id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(List<Long> supplyIdList) {
        if (CollUtil.isEmpty(supplyIdList)) {
            return;
        }

        List<BizProductionOrderBase> productionOrderBases = list(new LambdaQueryWrapper<BizProductionOrderBase>()
                .in(BizProductionOrderBase::getSourceOrderId, supplyIdList)
                .eq(BizProductionOrderBase::getSource, 1)
                .ne(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        if (CollUtil.isEmpty(productionOrderBases)) {
            return;
        }
        // 生产任务单冻结
        update(new LambdaUpdateWrapper<BizProductionOrderBase>()
                .set(BizProductionOrderBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(BizProductionOrderBase::getSourceOrderId, supplyIdList));
        Set<Long> allSubBillIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).collect(Collectors.toSet());
        // 生产入库单
        pmProductionEntryChangeService.freezeOrder(allSubBillIds);
        // 生产领料单
        pmProductionRequisitionChangeService.freezeDownstream(allSubBillIds);
        // 生产退料单
        pmProductionReturnChangeService.freezeDownstream(allSubBillIds);
    }

    /**
     * 解冻下级单据
     *
     * @param supplyIdList 供应商id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream(List<Long> supplyIdList) {
        if (CollUtil.isEmpty(supplyIdList)) {
            return;
        }

        List<BizProductionOrderBase> productionOrderBases = list(new LambdaQueryWrapper<BizProductionOrderBase>()
                .in(BizProductionOrderBase::getSourceOrderId, supplyIdList)
                .eq(BizProductionOrderBase::getSource, 1)
                .ne(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        if (CollUtil.isEmpty(productionOrderBases)) {
            return;
        }
        // 生产任务单冻结
        update(new LambdaUpdateWrapper<BizProductionOrderBase>()
                .set(BizProductionOrderBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(BizProductionOrderBase::getSourceOrderId, supplyIdList));
        Set<Long> allSubBillIds = productionOrderBases.stream().map(BizProductionOrderBase::getId).collect(Collectors.toSet());
//        // 生产入库单
        pmProductionEntryChangeService.unFreezeOrder(allSubBillIds);
        // 生产领料单
        pmProductionRequisitionChangeService.unfreezeDownstream(allSubBillIds);
        // 生产退料单
        pmProductionReturnChangeService.unfreezeDownstream(allSubBillIds);
    }

    /**
     * 生产订单变更
     *
     * @param productionChangeOrder 订单变更单
     * @param bizSaleChangeReqVo    销售变更单
     */
    @Transactional(rollbackFor = Exception.class)
    public void changeProductionOrder(BizOrderChangeOrderReqVo productionChangeOrder,
                                      BizSaleChangeReqVo bizSaleChangeReqVo,
                                      List<MessagePushParamVo> pushList,
                                      BizOrderChangeParamVo param) {
        // 拆单后变更明细按供货计划单维度下发：生产订单按 sourceOrderId（供货计划单id）查询，支持多张
        Long supplyPlanId = productionChangeOrder.getSourceOrderId();
        LambdaQueryWrapper<BizProductionOrderBase> wrapper = new LambdaQueryWrapper<BizProductionOrderBase>()
                .in(BizProductionOrderBase::getSourceOrderId, supplyPlanId)
                .eq(BizProductionOrderBase::getSource, 1)
                .ne(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue());
        List<BizProductionOrderBase> productionOrderBases = list(wrapper);
        if (CollUtil.isEmpty(productionOrderBases)) {
            return;
        }

        // 订单变更单产品信息（同pd多sku行按pd聚合数量）
        List<BizChangeOrderProductReqVo> orderChangeOrderDetailList = productionChangeOrder.getOrderChangeOrderDetailList();
        Map<Long, BizChangeOrderProductReqVo> productChangeMap = new HashMap<>();
        for (BizChangeOrderProductReqVo detail : orderChangeOrderDetailList) {
            BizChangeOrderProductReqVo merged = productChangeMap.computeIfAbsent(detail.getPdId(), k -> {
                BizChangeOrderProductReqVo created = new BizChangeOrderProductReqVo();
                created.setPdId(k);
                created.setNormalQuantity(BigDecimal.ZERO);
                created.setGiveawayQuantity(BigDecimal.ZERO);
                return created;
            });
            merged.setNormalQuantity(AmountUtil.add(merged.getNormalQuantity(), detail.getNormalQuantity()));
            merged.setGiveawayQuantity(AmountUtil.add(merged.getGiveawayQuantity(), detail.getGiveawayQuantity()));
        }

        List<Long> updatedOrderIds = new ArrayList<>();
        for (BizProductionOrderBase productionOrderBase : productionOrderBases) {
            // 数据库产品信息
            List<BizProductionOrderProduct> bizProductionOrderProductList = bizProductionOrderProductService.getBizProductionOrderProductByOrderId(productionOrderBase.getId());

            List<BizProductionOrderProduct> updateProductList = Lists.newArrayList();
            for (BizProductionOrderProduct product : bizProductionOrderProductList) {
                BizChangeOrderProductReqVo bizOrderChangeOrderProductReqVo = productChangeMap.get(product.getPdId());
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
            if (CollUtil.isEmpty(updateProductList)) {
                // 本次未被扣减也可能是未备货空壳单（变更明细不携带它）：产品已全0则脱离父单并联动入库单
                // 无产品行的单据不参与：空流 allMatch 恒为 true，会把没明细可判定的单误脱离
                if (CollUtil.isNotEmpty(bizProductionOrderProductList) && bizProductionOrderProductList.stream()
                        .allMatch(product -> product.getSaleNum().compareTo(BigDecimal.ZERO) == 0)) {
                    handlerProductionOrderTopLevel(productionOrderBase);
                    updatedOrderIds.add(productionOrderBase.getId());
                }
                continue;
            }
            updatedOrderIds.add(productionOrderBase.getId());
            // 产品调整
            bizProductionOrderProductService.updateBatchById(updateProductList);
            if (bizProductionOrderProductList.stream().allMatch(product -> product.getSaleNum().compareTo(BigDecimal.ZERO) == 0)) {
                handlerProductionOrderTopLevel(productionOrderBase);
            }
        }
        // 生产入库单处理（只处理本次实际被扣减/顶级化的生产订单，与委外口径一致）
        if (CollUtil.isEmpty(updatedOrderIds)) {
            return;
        }
        pmProductionEntryChangeService.saleChangeOrder(bizSaleChangeReqVo, pushList, param, updatedOrderIds);
        // 组装发送的消息
        pushList.addAll(handlerPushMsg(productionOrderBases, param));
    }

    /**
     * 将当前生产订单置为顶级生产订单
     *
     * @param productionOrderBase 生产订单
     */
    private void handlerProductionOrderTopLevel(BizProductionOrderBase productionOrderBase) {
        LambdaUpdateWrapper<BizProductionOrderBase> wrapper = new LambdaUpdateWrapper<BizProductionOrderBase>()
                .eq(BizProductionOrderBase::getId, productionOrderBase.getId())
                .set(BizProductionOrderBase::getSaleType, null)
                .set(BizProductionOrderBase::getSaleId, null)
                .set(BizProductionOrderBase::getSaleCode, null)
                .set(BizProductionOrderBase::getSaleCreateBy, null)
                .set(BizProductionOrderBase::getSaleCreateName, null)
                .set(BizProductionOrderBase::getSourceOrderId, null)
                .set(BizProductionOrderBase::getSourceOrderCode, null)
                .set(BizProductionOrderBase::getSourcePreparedBy, null)
                .set(BizProductionOrderBase::getSourcePreparedName, null)
                .set(BizProductionOrderBase::getCustomerId, null)
                .set(BizProductionOrderBase::getCustomerCode, null)
                .set(BizProductionOrderBase::getSource, 0);
        update(wrapper);

        // 全景图中的顶级单据处置，更改当前节点为父节点的子级节点成为顶级节点
        wmsOrderTraceService.updateTraceTopNote(Collections.singletonList(productionOrderBase.getId()));
    }

    /**
     * 组装消息
     *
     * @param productionOrderBases 生产订单集合
     * @param param                销售变更单信息
     * @return 需要发送的消息
     */
    private List<MessagePushParamVo> handlerPushMsg(List<BizProductionOrderBase> productionOrderBases, BizOrderChangeParamVo param) {
        if (CollUtil.isEmpty(productionOrderBases)) {
            return Lists.newArrayList();
        }
        Map<Long, List<BizProductionOrderBase>> productionOrderMap = productionOrderBases.stream().collect(Collectors.groupingBy(BizProductionOrderBase::getPreparedBy));
        return MessageChangeUtil.getMessageChangePush(param, productionOrderMap, BizProductionOrderBase::getId,
                BizProductionOrderBase::getOrderCode, BizProductionOrderBase::getCreateBy, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET);
    }
}
