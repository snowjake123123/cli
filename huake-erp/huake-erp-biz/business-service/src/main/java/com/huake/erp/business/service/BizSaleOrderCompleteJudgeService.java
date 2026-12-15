package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.BizDomesticOrderBaseMapper;
import com.huake.erp.business.dao.BizExportOrderBaseMapper;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.enums.BizInvoicedStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 销售订单完成判定统一服务。
 *
 * <p>内销、出口订单在各业务事件（出运、收款认领、开票确认、变更生效等）后统一走本服务判断是否将订单置为已完成：
 * 完成条件来自组织级参数 SALE_ORDER_COMPLETED_CONDITIONS（多选：1已出运、2已收款、3已开票），
 * 入库状态只用于诊断、不参与完成判定；全赠品订单已出运即完成，不看参数。
 * 判定幂等可重复调用，完成动作带“执行中”状态条件更新，避免并发或关闭/作废流程互相覆盖。
 * 判定决策拆分为纯决策方法 matchDomestic/matchExport（不落库），供存量重算批量路径按批预取输入、
 * 批内判定后一次批量置已完成；单订单业务事件路径行为不变。</p>
 *
 * @author 杨海生
 * @since 2026-09-01
 */
@Slf4j
@Service
public class BizSaleOrderCompleteJudgeService {

    @Resource
    private BizDomesticOrderBaseMapper domesticOrderBaseMapper;
    @Resource
    private BizExportOrderBaseMapper exportOrderBaseMapper;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private BizExportOrderProductService bizExportOrderProductService;
    @Resource
    private BizSaleOrderCompleteConditionService conditionService;
    /**
     * 自注入代理，保证 complete 方法上的事务与状态轨迹注解经代理调用生效。
     */
    @Resource
    @Lazy
    private BizSaleOrderCompleteJudgeService selfProxy;

    /**
     * 内销订单完成判定（幂等，可重复调用）。
     *
     * <p>仅执行中的订单参与判定；全赠品订单按现状特例只看已出运；其余订单按组织完成条件参数逐项判断。</p>
     *
     * @param orderId 内销订单id
     */
    public void judgeDomestic(Long orderId) {
        // 1. 门槛：订单不存在或非执行中（未完成、作废中、关闭中、已关闭、已作废、变更中等）不参与判定，避免无谓查询
        BizDomesticOrderBase order = domesticOrderBaseMapper.selectById(orderId);
        if (Objects.isNull(order)) {
            log.info("内销订单完成判定跳过，orderId={}，reason=order_not_found", orderId);
            return;
        }
        if (!Objects.equals(order.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            log.info("内销订单完成判定跳过，orderId={}，orderStatus={}，reason=status_not_execute",
                    orderId, order.getOrderStatus());
            return;
        }
        // 2. 逐单加载判定输入（参数读取异常时降级默认值），判定通过则置已完成
        Set<Integer> checkedConditions = conditionService.getCheckedConditions(order.getOrgId(), order.getTenantId());
        boolean passed = matchDomestic(order,
                domesticOrderProductService.getProductDetailListByOrderId(orderId), checkedConditions);
        log.info("内销订单完成判定，orderId={}，orgId={}，tenantId={}，status={}，conditions={}，shipment={}，receipt={}，invoiced={}，passed={}",
                orderId, order.getOrgId(), order.getTenantId(), order.getOrderStatus(), checkedConditions,
                order.getShipmentStatus(), order.getReceiptStatus(), order.getInvoicedStatus(), passed);
        if (passed) {
            selfProxy.completeDomestic(orderId);
        }
    }

    /**
     * 内销订单完成判定（纯决策，不落库）。
     *
     * <p>存量重算批量路径使用：订单主数据、产品数量明细与完成条件由调用方按批预取传入，避免逐单查询；
     * 产品数量明细仅需 count、giveawayCount 字段参与全赠品判断。</p>
     *
     * @param order             内销订单
     * @param products          订单产品数量明细，可为空列表
     * @param checkedConditions 组织完成条件勾选项集合
     * @return true表示满足完成条件，由调用方置已完成
     */
    public boolean matchDomestic(BizDomesticOrderBase order, List<BizDomesticOrderProduct> products, Set<Integer> checkedConditions) {
        // 1. 门槛：订单不存在或非执行中不参与判定
        if (Objects.isNull(order) || !Objects.equals(order.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            return false;
        }
        // 2. 全赠品特例（保留现状）：产品数量合计为0且赠品数量合计大于0时，已出运即完成，不看完成条件参数
        if (isAllGiftsDomestic(products) && Objects.equals(order.getShipmentStatus(), WmsShipmentStatusEnum.IS_OUTBOUND.getStatus())) {
            return true;
        }
        // 3. 逐项判断：含已出运看出运状态，含已收款看收款状态（无需收款视为满足），含已开票看实际开票状态（无需开票视为满足）
        if (checkedConditions.contains(BizSaleOrderCompleteConditionService.CONDITION_SHIPMENT)
                && !Objects.equals(order.getShipmentStatus(), WmsShipmentStatusEnum.IS_OUTBOUND.getStatus())) {
            return false;
        }
        if (checkedConditions.contains(BizSaleOrderCompleteConditionService.CONDITION_RECEIPT)
                && !isReceiptCompleted(order.getReceiptStatus())) {
            return false;
        }
        // 4. 全部勾选条件满足
        return !checkedConditions.contains(BizSaleOrderCompleteConditionService.CONDITION_INVOICED)
                || isInvoicedCompleted(order.getInvoicedStatus());
    }

    /**
     * 出口订单完成判定（幂等，可重复调用）。
     *
     * <p>仅执行中的订单参与判定；完成条件按组织参数判断，入库状态不参与；出口“已开票”条件按实际开票状态判断。</p>
     *
     * @param orderId 出口订单id
     */
    public void judgeExport(Long orderId) {
        // 1. 门槛：订单不存在或非执行中不参与判定，避免无谓查询
        BizExportOrderBase order = exportOrderBaseMapper.selectById(orderId);
        if (Objects.isNull(order)) {
            log.info("出口订单完成判定跳过，orderId={}，reason=order_not_found", orderId);
            return;
        }
        if (!Objects.equals(order.getDocumentStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            log.info("出口订单完成判定跳过，orderId={}，documentStatus={}，reason=status_not_execute",
                    orderId, order.getDocumentStatus());
            return;
        }
        // 2. 逐单加载判定输入（参数读取异常时降级默认值），判定通过则置已完成
        Set<Integer> checkedConditions = conditionService.getCheckedConditions(order.getOrgId(), order.getTenantId());
        boolean passed = matchExport(order,
                bizExportOrderProductService.getProductBaseListByOrderId(orderId), checkedConditions);
        // 入库状态仅用于诊断，不能作为出口订单完成条件。
        log.info("出口订单完成判定，orderId={}，orgId={}，tenantId={}，status={}，conditions={}，warehousing={}，shipment={}，receipt={}，invoiced={}，passed={}",
                orderId, order.getOrgId(), order.getTenantId(), order.getDocumentStatus(), checkedConditions,
                order.getWarehousingStatus(), order.getShipmentStatus(), order.getReceiptStatus(),
                order.getInvoicedStatus(), passed);
        if (passed) {
            selfProxy.completeExport(orderId);
        }
    }

    /**
     * 出口订单完成判定（纯决策，不落库）。
     *
     * <p>存量重算批量路径使用：订单主数据、产品数量明细与完成条件由调用方按批预取传入，避免逐单查询；
     * 入库状态不参与判定；“已开票”条件按实际开票状态判断。产品数量明细仅需 quantity、giveawayCount 字段参与全赠品判断。</p>
     *
     * @param order             出口订单
     * @param products          订单产品数量明细，可为空列表
     * @param checkedConditions 组织完成条件勾选项集合
     * @return true表示满足完成条件，由调用方置已完成
     */
    public boolean matchExport(BizExportOrderBase order, List<BizExportOrderProduct> products, Set<Integer> checkedConditions) {
        // 1. 门槛：订单不存在或非执行中不参与判定
        if (Objects.isNull(order) || !Objects.equals(order.getDocumentStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            return false;
        }
        boolean shipmentCompleted = Objects.equals(order.getShipmentStatus(), WmsShipmentStatusEnum.IS_OUTBOUND.getStatus());
        // 2. 全赠品特例：已出运即完成，不看完成条件参数
        if (isAllGiftsExport(products) && shipmentCompleted) {
            return true;
        }
        // 3. 逐项判断：含已出运看出运状态，含已收款看收款状态（无需收款视为满足），含已开票看实际开票状态
        if (checkedConditions.contains(BizSaleOrderCompleteConditionService.CONDITION_SHIPMENT) && !shipmentCompleted) {
            return false;
        }
        if (checkedConditions.contains(BizSaleOrderCompleteConditionService.CONDITION_RECEIPT)
                && !isReceiptCompleted(order.getReceiptStatus())) {
            return false;
        }
        return !checkedConditions.contains(BizSaleOrderCompleteConditionService.CONDITION_INVOICED)
                || isInvoicedCompleted(order.getInvoicedStatus());
    }

    /**
     * 内销订单置已完成：带“执行中”状态条件的更新，0行表示并发已处理或状态已变化，跳过。
     *
     * @param orderId 内销订单id
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.DOMESTIC_ORDER, operateType = BizOrderOperateTypeEnum.COMPLETE_ORDER, ids = "#orderId")
    public void completeDomestic(Long orderId) {
        int rows = domesticOrderBaseMapper.update(null, new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(BizDomesticOrderBase::getUpdateBy, currentUserId())
                .set(BizDomesticOrderBase::getUpdateTime, new Date())
                .eq(BizDomesticOrderBase::getOrderId, orderId)
                .eq(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue()));
        if (rows == 0) {
            log.warn("内销订单完成更新未命中，订单可能已被并发处理或状态已变化，orderId：{}", orderId);
            return;
        }
        log.info("内销订单完成条件判定通过，订单已置已完成，orderId={}，updatedRows={}", orderId, rows);
    }

    /**
     * 内销订单批量置已完成：带“执行中”状态条件的更新，未命中为并发已处理或状态已变化。
     *
     * <p>存量重算批量路径使用，一次更新本批全部达标订单；状态轨迹按订单id集合统一记录。</p>
     *
     * @param orderIds 本批判定达标的内销订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.DOMESTIC_ORDER, operateType = BizOrderOperateTypeEnum.COMPLETE_ORDER, ids = "#orderIds")
    public void completeDomesticBatch(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return;
        }
        int rows = domesticOrderBaseMapper.update(null, new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(BizDomesticOrderBase::getUpdateBy, currentUserId())
                .set(BizDomesticOrderBase::getUpdateTime, new Date())
                .in(BizDomesticOrderBase::getOrderId, orderIds)
                .eq(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue()));
        log.info("内销订单批量置已完成，传入{}单，命中{}单，未命中的为并发已处理或状态已变化", orderIds.size(), rows);
    }

    /**
     * 出口订单置已完成：带“执行中”状态条件的更新，0行表示并发已处理或状态已变化，跳过。
     *
     * @param orderId 出口订单id
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.COMPLETE_ORDER, ids = "#orderId")
    public void completeExport(Long orderId) {
        int rows = exportOrderBaseMapper.update(null, new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getDocumentStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(BizExportOrderBase::getUpdateBy, currentUserId())
                .set(BizExportOrderBase::getUpdateTime, new Date())
                .eq(BizExportOrderBase::getId, orderId)
                .eq(BizExportOrderBase::getDocumentStatus, BizOrderStatusEnum.EXECUTE.getValue()));
        if (rows == 0) {
            log.warn("出口订单完成更新未命中，订单可能已被并发处理或状态已变化，orderId：{}", orderId);
            return;
        }
        log.info("出口订单完成条件判定通过，订单已置已完成，orderId={}，updatedRows={}", orderId, rows);
    }

    /**
     * 出口订单批量置已完成：带“执行中”状态条件的更新，未命中为并发已处理或状态已变化。
     *
     * <p>存量重算批量路径使用，一次更新本批全部达标订单；状态轨迹按订单id集合统一记录。</p>
     *
     * @param orderIds 本批判定达标的出口订单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.COMPLETE_ORDER, ids = "#orderIds")
    public void completeExportBatch(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return;
        }
        int rows = exportOrderBaseMapper.update(null, new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getDocumentStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(BizExportOrderBase::getUpdateBy, currentUserId())
                .set(BizExportOrderBase::getUpdateTime, new Date())
                .in(BizExportOrderBase::getId, orderIds)
                .eq(BizExportOrderBase::getDocumentStatus, BizOrderStatusEnum.EXECUTE.getValue()));
        log.info("出口订单批量置已完成，传入{}单，命中{}单，未命中的为并发已处理或状态已变化", orderIds.size(), rows);
    }

    /**
     * 内销订单实际开票不再达标时回退执行中：带“已完成”状态条件的更新，0行表示并发已处理或订单本就非已完成，跳过。
     *
     * <p>仅在组织勾选“已开票”完成条件时由调用方触发；与解除认领回退保持一致，不额外记状态轨迹。</p>
     *
     * @param orderId 内销订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void rollbackDomesticToExecute(Long orderId) {
        int rows = domesticOrderBaseMapper.update(null, new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(BizDomesticOrderBase::getUpdateBy, currentUserId())
                .set(BizDomesticOrderBase::getUpdateTime, new Date())
                .eq(BizDomesticOrderBase::getOrderId, orderId)
                .eq(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (rows == 0) {
            return;
        }
        log.info("内销订单实际开票不再达标，已完成订单回退执行中，orderId：{}", orderId);
    }

    /**
     * 出口订单实际开票不再达标时回退执行中：带“已完成”状态条件的更新，0行表示并发已处理或订单本就非已完成，跳过。
     *
     * <p>仅在组织勾选“已开票”完成条件时由调用方触发；与内销开票回退保持一致，不额外记状态轨迹。</p>
     *
     * @param orderId 出口订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void rollbackExportToExecute(Long orderId) {
        int rows = exportOrderBaseMapper.update(null, new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getDocumentStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(BizExportOrderBase::getUpdateBy, currentUserId())
                .set(BizExportOrderBase::getUpdateTime, new Date())
                .eq(BizExportOrderBase::getId, orderId)
                .eq(BizExportOrderBase::getDocumentStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (rows == 0) {
            return;
        }
        log.info("出口订单实际开票不再达标，已完成订单回退执行中，orderId：{}", orderId);
    }

    /**
     * 内销订单是否全赠品：产品数量合计为0且赠品数量合计大于0。
     *
     * @param products 订单产品数量明细
     * @return true表示全赠品
     */
    private boolean isAllGiftsDomestic(List<BizDomesticOrderProduct> products) {
        BigDecimal totalProductCount = BigDecimal.ZERO;
        BigDecimal giftProductCount = BigDecimal.ZERO;
        for (BizDomesticOrderProduct productInfo : products) {
            totalProductCount = totalProductCount.add(new BigDecimal(productInfo.getCount().toString()));
            if (productInfo.getGiveawayCount() != null) {
                giftProductCount = giftProductCount.add(new BigDecimal(productInfo.getGiveawayCount().toString()));
            }
        }
        return totalProductCount.compareTo(BigDecimal.ZERO) == 0 && giftProductCount.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * 出口订单是否全赠品：产品数量合计为0且赠品数量合计大于0。
     *
     * @param products 订单产品数量明细
     * @return true表示全赠品
     */
    private boolean isAllGiftsExport(List<BizExportOrderProduct> products) {
        BigDecimal totalProductCount = BigDecimal.ZERO;
        BigDecimal giftProductCount = BigDecimal.ZERO;
        for (BizExportOrderProduct productInfo : products) {
            totalProductCount = totalProductCount.add(new BigDecimal(productInfo.getQuantity().toString()));
            if (productInfo.getGiveawayCount() != null) {
                giftProductCount = giftProductCount.add(new BigDecimal(productInfo.getGiveawayCount().toString()));
            }
        }
        return totalProductCount.compareTo(BigDecimal.ZERO) == 0 && giftProductCount.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * 收款条件是否满足：已收款或无需收款均视为满足。
     *
     * @param receiptStatus 收款状态
     * @return true表示满足
     */
    private boolean isReceiptCompleted(Integer receiptStatus) {
        return Objects.equals(receiptStatus, BizReceiptStatusEnum.RECEIPTED.getValue())
                || Objects.equals(receiptStatus, BizReceiptStatusEnum.NEED_NOT_RECEIPT.getValue());
    }

    /**
     * 开票条件是否满足：已开票或无需开票均视为满足。
     *
     * @param invoicedStatus 实际开票状态
     * @return true表示满足
     */
    private boolean isInvoicedCompleted(Integer invoicedStatus) {
        return Objects.equals(invoicedStatus, BizInvoicedStatusEnum.ALL_INVOICED.getValue())
                || Objects.equals(invoicedStatus, BizInvoicedStatusEnum.NEED_NOT_INVOICED.getValue());
    }

    /**
     * 获取当前操作人id：异步重算等无登录上下文的线程返回0，表示系统触发。
     *
     * @return 操作人id
     */
    private Long currentUserId() {
        try {
            SecurityUserInfo user = SecurityUtil.getUser();
            return Objects.isNull(user) ? 0L : user.getUserId();
        } catch (Exception e) {
            return 0L;
        }
    }
}
