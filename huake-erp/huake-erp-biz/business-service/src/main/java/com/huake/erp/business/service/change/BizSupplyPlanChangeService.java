package com.huake.erp.business.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizSupplyPlanMapper;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.purchase.BizPurchaseOrderBaseChangeService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductSkuService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.pm.service.change.PmOutsourcingOrderChangeService;
import com.huake.erp.wms.service.change.WmsInvoiceChangeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 供货计划单变更调整
 *
 * @author heyangyang
 * @since 2026-03-11
 */

@Service
@Slf4j
public class BizSupplyPlanChangeService extends ServiceImpl<BizSupplyPlanMapper, BizSupplyPlanBase> {

    @Resource
    private BizSupplyPlanProductSkuService bizSupplyPlanProductSkuService;
    @Resource
    private BizProductionChangeService bizProductionChangeService;
    @Resource
    private PmOutsourcingOrderChangeService pmOutsourcingOrderChangeService;
    @Resource
    private WmsInvoiceChangeService wmsInvoiceChangeService;
    @Resource
    private BizPurchaseOrderBaseChangeService purchaseOrderBaseChangeService;

    /**
     * 验证销售订单是否可以变更信息
     *
     * @param saleOrderId   销售订单id
     * @param saleOrderType 销售订单类型
     */
    public void checkSupplyPlanChange(Long saleOrderId, Integer saleOrderType) {
        // 拆单后同一销售订单可能有多张非作废供货计划单，getOne 会抛异常；存在已完成单即需校验下游
        List<BizSupplyPlanBase> supplyPlanBaseList = list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getOrgId, SecurityUtil.getCurrentOrgId())
                .eq(BizSupplyPlanBase::getSourceOrderId, saleOrderId)
                .ne(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        if (CollUtil.isEmpty(supplyPlanBaseList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39549);
        }
        rejectPendingInventorySubmission(supplyPlanBaseList);

        // 非已完成的供货计划单，不校验下游单据
        boolean hasSubmittedPlan = supplyPlanBaseList.stream()
                .anyMatch(plan -> Objects.equals(plan.getStatus(), BizOrderStatusEnum.COMPLETED.getValue()));
        if (!hasSubmittedPlan) {
            return;
        }
        // 采购先采购订单校验
        purchaseOrderBaseChangeService.checkDownstream4Sale(saleOrderId);
        // 出运线 校验下游单据
        wmsInvoiceChangeService.checkOrderChange(saleOrderId, saleOrderType);
    }

    private static void rejectPendingInventorySubmission(List<BizSupplyPlanBase> plans) {
        // 执行中且没有完成提交时间，表示占用或其后本地完成步骤尚未成功。
        if (plans.stream().anyMatch(plan -> BizOrderStatusEnum.EXECUTE.getValue().equals(plan.getStatus())
                && plan.getSubmitDate() == null)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    /**
     * 冻结下游单据
     *
     * @param sourceOrderIds  下游单据id集合
     * @param sourceOrderType 单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(Set<Long> sourceOrderIds, Integer sourceOrderType) {
        List<BizSupplyPlanBase> supplyPlanBaseList = list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .in(BizSupplyPlanBase::getSourceOrderId, sourceOrderIds)
                .ne(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        if (CollUtil.isEmpty(supplyPlanBaseList)) {
            return;
        }

        // 供货计划单id集合
        List<Long> supplyIdList = supplyPlanBaseList.stream().map(BizSupplyPlanBase::getId).toList();

        // 冻结供货计划单
        update(new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .set(BizSupplyPlanBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(BizSupplyPlanBase::getId, supplyIdList));
        // 判断下游分支
        List<BizSupplyPlanProductSku> supplyPlanProductSkus = bizSupplyPlanProductSkuService.getSupplyPlanProductSkuList(supplyIdList);
        // 采购订单
        if (supplyPlanProductSkus.stream().anyMatch(p -> BizPdStockUpEnum.purchaseStockUp().contains(p.getStockUp()))) {
            purchaseOrderBaseChangeService.freezeDownstream4Sale(sourceOrderIds, sourceOrderType);
        }
        // 生产任务单
        if (supplyPlanProductSkus.stream().anyMatch(p -> BizPdStockUpEnum.productionStockUp().contains(p.getStockUp()))) {
            bizProductionChangeService.freezeDownstream(supplyIdList);
        }
        // 出运计划单
        if (supplyPlanProductSkus.stream().anyMatch(p -> BizPdStockUpEnum.warehousingStockUp().contains(p.getStockUp()))) {
            wmsInvoiceChangeService.freezeDownstream(sourceOrderIds, sourceOrderType);
        }
        // 委外订单
        if (supplyPlanProductSkus.stream().anyMatch(p -> BizPdStockUpEnum.outsourcingStockUp().contains(p.getStockUp()))) {
            pmOutsourcingOrderChangeService.freezeDownstream(supplyIdList);
        }

    }

    /**
     * 解冻下游单据
     *
     * @param orderIdSet 下游单据id集合
     * @param orderType  冻结状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream(Set<Long> orderIdSet, Integer orderType) {
        List<BizSupplyPlanBase> supplyPlanBaseList = list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .in(BizSupplyPlanBase::getSourceOrderId, orderIdSet)
                .ne(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        if (CollUtil.isEmpty(supplyPlanBaseList)) {
            return;
        }

        // 供货计划单id集合
        List<Long> supplyIdList = supplyPlanBaseList.stream().map(BizSupplyPlanBase::getId).toList();

        // 冻结供货计划单
        update(new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .set(BizSupplyPlanBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(BizSupplyPlanBase::getId, supplyIdList));
        // 判断下游分支
        List<BizSupplyPlanProductSku> supplyPlanProductSkus = bizSupplyPlanProductSkuService.getSupplyPlanProductSkuList(supplyIdList);
        // 采购及下游
        if (supplyPlanProductSkus.stream().anyMatch(p -> BizPdStockUpEnum.purchaseStockUp().contains(p.getStockUp()))) {
            purchaseOrderBaseChangeService.unfreezeDownstream4Sale(orderIdSet, orderType);
        }
        // 生产任务单
        if (supplyPlanProductSkus.stream().anyMatch(p -> BizPdStockUpEnum.productionStockUp().contains(p.getStockUp()))) {
            bizProductionChangeService.unfreezeDownstream(supplyIdList);
        }
        // 委外订单
        if (supplyPlanProductSkus.stream().anyMatch(p -> BizPdStockUpEnum.outsourcingStockUp().contains(p.getStockUp()))) {
            pmOutsourcingOrderChangeService.unfreezeDownstream(supplyIdList);
        }
        // 出运计划单
        wmsInvoiceChangeService.unfreezeDownstream(orderIdSet, orderType);
    }

}
