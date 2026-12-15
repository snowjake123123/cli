package com.huake.erp.business.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizFactoryInvoiceOrderMapper;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 工厂发货单作废服务类
 *
 * @author lw
 * @since 2024-11-13
 */
@Service
@Slf4j
public class BizFactoryInvoiceOrderCancelService extends ServiceImpl<BizFactoryInvoiceOrderMapper, BizFactoryInvoiceOrder> {

    /**
     * 根据上游订单获取制单人数据集合
     *
     * @param parentOrderIds 上游订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> parentOrderIds) {
        log.info("BizFactoryInvoiceOrderCancelService::getOrderCreatorList: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }

        List<BizFactoryInvoiceOrder> receiptNoticeOrders = list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, parentOrderIds)
                .ne(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        if (CollUtil.isEmpty(receiptNoticeOrders)) {
            return CollUtil.newArrayList();
        }
        return receiptNoticeOrders.stream().filter(e -> !CommonConstants.SYSTEM_BY.equals(e.getPreparedBy()))
                .map(e -> {
                    BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
                    bizOrderCreatorVo.setOrderId(e.getNoticeId());
                    bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue());
                    bizOrderCreatorVo.setOrderCode(e.getOrderCode());
                    bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
                    bizOrderCreatorVo.setCreateName(e.getPreparedName());
                    return bizOrderCreatorVo;
                }).toList();
    }

    /**
     * 冻结订单
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Set<Long> parentOrderIds) {
        log.info("BizFactoryInvoiceOrderCancelService::freezeOrder: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<BizFactoryInvoiceOrder> receiptNoticeOrders = list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, parentOrderIds));
        if (CollUtil.isEmpty(receiptNoticeOrders)) {
            return;
        }
        // 工厂发货单冻结
        update(new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                .set(BizFactoryInvoiceOrder::getOrderFreezeStatus, Boolean.TRUE)
                .in(BizFactoryInvoiceOrder::getSourceOrderId, parentOrderIds));
    }

    /**
     * 解冻订单
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(Set<Long> parentOrderIds) {
        log.info("BizFactoryInvoiceOrderCancelService::unFreezeOrder: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<BizFactoryInvoiceOrder> receiptNoticeOrders = list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, parentOrderIds));
        if (CollUtil.isEmpty(receiptNoticeOrders)) {
            return;
        }
        // 工厂发货单解除冻结
        update(new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                .set(BizFactoryInvoiceOrder::getOrderFreezeStatus, Boolean.FALSE)
                .in(BizFactoryInvoiceOrder::getSourceOrderId, parentOrderIds));
    }

    /**
     * 作废订单
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Set<Long> parentOrderIds) {
        log.info("BizFactoryInvoiceOrderCancelService::cancelOrder: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<BizFactoryInvoiceOrder> entryBases = list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, parentOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        //工厂发货单作废
        update(new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                .set(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(BizFactoryInvoiceOrder::getSourceOrderId, parentOrderIds));
    }

    public boolean checkRevoke(List<Long> needCheckBillIds) {
        // 获取关联订单信息
        List<BizFactoryInvoiceOrder> entryBases = list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, needCheckBillIds));
        if (CollUtil.isEmpty(entryBases)) {
            return false;
        }
        return entryBases.stream().anyMatch(entryBase -> entryBase.getOrderStatus().equals(BizOrderStatusEnum.COMPLETED.getValue()));
    }

    /**
     * 根据上游订单获取制单人数据集合
     *
     * @param parentOrderIds 上游订单id集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getCloseOrderCreatorList(Set<Long> parentOrderIds) {
        log.info("BizFactoryInvoiceOrderCancelService::getCloseOrderCreatorList: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return CollUtil.newArrayList();
        }

        List<BizFactoryInvoiceOrder> receiptNoticeOrders = list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, parentOrderIds));
        if (CollUtil.isEmpty(receiptNoticeOrders)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderCreatorVO> creatorVOS = new ArrayList<>();
        List<BizFactoryInvoiceOrder> todoList = receiptNoticeOrders.stream().filter(e ->
                Objects.equals(e.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())).toList();
        buildCreatorVo(creatorVOS, todoList);
        // 已完成且直发，但未入库生成直发发货
        List<BizFactoryInvoiceOrder> completedButUnEntryList = receiptNoticeOrders.stream().filter(e ->
                Objects.equals(e.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())).toList();
        buildCreatorVo(creatorVOS, completedButUnEntryList);
        return creatorVOS;
    }

    private void buildCreatorVo(List<BizOrderCreatorVO> creatorVOS, List<BizFactoryInvoiceOrder> receiptNoticeOrders) {
        if (CollUtil.isNotEmpty(receiptNoticeOrders)) {
            creatorVOS.addAll(receiptNoticeOrders.stream().map(e -> {
                BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
                bizOrderCreatorVo.setOrderId(e.getNoticeId());
                bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue());
                bizOrderCreatorVo.setOrderCode(e.getOrderCode());
                bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
                bizOrderCreatorVo.setCreateName(e.getPreparedName());
                return bizOrderCreatorVo;
            }).toList());
        }
    }

    /**
     * 源单据关闭后的工厂发货单业务处理
     *
     * @param parentOrderIds 上游订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void sourceCloseOrderCancel(Set<Long> parentOrderIds) {
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        log.info("BizFactoryInvoiceOrderCancelService::sourceCloseOrderCancel: {}", parentOrderIds);
        List<BizFactoryInvoiceOrder> receiptNoticeOrders = list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .in(BizFactoryInvoiceOrder::getSourceOrderId, parentOrderIds));
        if (CollUtil.isEmpty(receiptNoticeOrders)) {
            return;
        }
        List<BizFactoryInvoiceOrder> todoList = receiptNoticeOrders.stream().filter(e ->
                Objects.equals(e.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())).toList();
        if (CollUtil.isNotEmpty(todoList)) {
            //未完成的工厂发货单作废
            update(new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                    .set(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue())
                    .in(BizFactoryInvoiceOrder::getNoticeId, todoList.stream().map(BizFactoryInvoiceOrder::getNoticeId).collect(Collectors.toSet())));
        }
    }
}
