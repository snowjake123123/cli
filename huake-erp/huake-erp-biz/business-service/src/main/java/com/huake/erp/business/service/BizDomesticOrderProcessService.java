package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizDomesticOrderTrade;
import com.huake.erp.business.enums.BizInvoicedStatusEnum;
import com.huake.erp.business.enums.BizOrderComplateStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.business.vo.req.OrderAmountTransmissionVo;
import com.huake.erp.business.vo.req.OrderPriceTransmissionVo;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.util.InventoryCalculatorUtil;
import com.huake.erp.fms.service.FmsOutputInvoiceService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.service.WmsInvoiceQueryService;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import com.huake.erp.workbenches.service.StatTimeOrderCollectionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 出口订单流程 服务实现类
 *
 * @author jiangzc
 * @since 2023-05-21
 */
@Service
@Slf4j
public class BizDomesticOrderProcessService {

    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;
    @Resource
    private StatTimeOrderCollectionService statTimeOrderCollectionService;
    @Resource
    private BizDomesticOrderTradeService tradeService;
    @Resource
    private FmsOutputInvoiceService fmsOutputInvoiceService;
    @Resource
    private WmsInvoiceQueryService wmsInvoiceQueryService;

    /**
     * 回填实发数量，判断后修改订单的出运状态
     *
     * @param transmission 订单数量传递
     */
    public void sourceLogisticsShippingOrder(OrderQuantityTransmissionVo transmission) {
        log.info("内销订单==》出运计划单触发内销订单修改出运状态,参数：{}", JSON.toJSONString(transmission));
        Long id = transmission.getId();
        BizDomesticOrderBase orderBase = domesticOrderBaseService.getBaseMapper().selectById(id);
        List<BizDomesticOrderProduct> products = domesticOrderProductService.getProductDetailListByOrderId(id);

        List<OrderQuantityTransmissionVo.PdNum> pdNums = transmission.getPdNums();

        // 累计各产品的出库数量（标品 / 赠品）
        Map<Long, BigDecimal> normalQuantityMap = InventoryCalculatorUtil.accumulateQuantityMap(pdNums, true);
        Map<Long, BigDecimal> giveawayQuantityMap = InventoryCalculatorUtil.accumulateQuantityMap(pdNums, false);

        if (checkInfo(transmission, orderBase, products, pdNums, normalQuantityMap)) {
            return;
        }

        //构建修改信息
        updateProducts(products, normalQuantityMap, giveawayQuantityMap);

        Integer outBoundStatus = wmsInvoiceQueryService.fullShipment(id);
        if (!outBoundStatus.equals(orderBase.getShipmentStatus())) {
            orderBase.setShipmentStatus(outBoundStatus);
            domesticOrderBaseService.getBaseMapper().updateById(orderBase);
        }
        if (Objects.equals(WmsShipmentStatusEnum.IS_OUTBOUND.getStatus(), outBoundStatus)) {
            //修改订单状态
            domesticOrderBaseService.updateStatus(id);
        }

    }

    /**
     * 只重算内销订单出运状态，不调整产品出库数量。
     *
     * <p>调用方在销售来源锁内完成数量回写或冲销后调用，只重算状态，不重复累计数量。</p>
     *
     * @param orderId 内销订单id
     */
    public void refreshShipmentStatus(Long orderId) {
        log.info("内销订单==》混合出运计划直发部分出库触发重算出运状态，订单id：{}", orderId);
        if (ObjectUtil.isNull(domesticOrderBaseService.getBaseMapper().selectById(orderId))) {
            return;
        }
        Integer outBoundStatus = wmsInvoiceQueryService.fullShipment(orderId);
        // 取得销售订单锁后，按最新出运计划单状态重算；冲销后允许状态回退，只更新状态字段。
        domesticOrderBaseService.update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getShipmentStatus, outBoundStatus)
                .eq(BizDomesticOrderBase::getOrderId, orderId));
        if (Objects.equals(WmsShipmentStatusEnum.IS_OUTBOUND.getStatus(), outBoundStatus)) {
            domesticOrderBaseService.updateStatus(orderId);
        }
    }

    private void updateProducts(List<BizDomesticOrderProduct> products, Map<Long, BigDecimal> normalQuantityMap, Map<Long, BigDecimal> giveawayQuantityMap) {
        // 同pdId多行（拆单场景）时本批出库量按行剩余应出量分摊，避免每行都累加整批数量造成复计
        Map<Long, BigDecimal> remainingNormalMap = new HashMap<>(normalQuantityMap);
        Map<Long, BigDecimal> remainingGiveawayMap = new HashMap<>(giveawayQuantityMap);
        List<BizDomesticOrderProduct> updateEntities = new ArrayList<>();
        for (BizDomesticOrderProduct product : products) {
            product.setNormalOutboundQuantity(ObjectUtil.isNull(product.getNormalOutboundQuantity()) ? BigDecimal.ZERO : product.getNormalOutboundQuantity());
            product.setGiveawayOutboundQuantity(ObjectUtil.isNull(product.getGiveawayOutboundQuantity()) ? BigDecimal.ZERO : product.getGiveawayOutboundQuantity());

            BigDecimal addAmount = normalQuantityMap.get(product.getPdId());
            if (addAmount != null) {
                BigDecimal cap = product.getCount().subtract(product.getNormalOutboundQuantity()).max(BigDecimal.ZERO);
                BigDecimal addCount = remainingNormalMap.get(product.getPdId()).min(cap);
                remainingNormalMap.put(product.getPdId(), remainingNormalMap.get(product.getPdId()).subtract(addCount));
                product.setNormalOutboundQuantity(product.getNormalOutboundQuantity().add(addCount));
            }
            addAmount = giveawayQuantityMap.get(product.getPdId());
            if (addAmount != null) {
                BigDecimal giveawayCount = ObjectUtil.isNull(product.getGiveawayCount()) ? BigDecimal.ZERO : product.getGiveawayCount();
                BigDecimal cap = giveawayCount.subtract(product.getGiveawayOutboundQuantity()).max(BigDecimal.ZERO);
                BigDecimal addCount = remainingGiveawayMap.get(product.getPdId()).min(cap);
                remainingGiveawayMap.put(product.getPdId(), remainingGiveawayMap.get(product.getPdId()).subtract(addCount));
                product.setGiveawayOutboundQuantity(product.getGiveawayOutboundQuantity().add(addCount));
            }
            updateEntities.add(product);
        }
        if (CollUtil.isNotEmpty(updateEntities)) {
            domesticOrderProductService.updateBatchById(updateEntities);
        }
    }

    private static boolean checkInfo(OrderQuantityTransmissionVo transmission, BizDomesticOrderBase orderBase,
                                     List<BizDomesticOrderProduct> products,
                                     List<OrderQuantityTransmissionVo.PdNum> pdNums, Map<Long, BigDecimal> map) {
        if (ObjectUtil.isNull(orderBase)) {
            log.info("内销订单==》出运计划单触发内销订单修改出运状态 【ERROR】没有查询到订单，结束，id：{}",
                    transmission.getId());
            return true;
        }
        if (CollUtil.isEmpty(products)) {
            log.info("内销订单==》出运计划单触发内销订单修改出运状态 【ERROR】对应订单产品信息为空，结束，id：{}",
                    transmission.getId());
            return true;
        }
        if (CollUtil.isEmpty(pdNums)) {
            log.info("内销订单==》出运计划单触发内销订单修改出运状态 【ERROR】传入的产品信息为空，结束，id：{}",
                    transmission.getId());
            return true;
        }
        if (products.stream().noneMatch(item -> map.containsKey(item.getPdId()))) {
            log.info("内销订单==》出运计划单触发内销订单修改出运状态 【ERROR】传入产品与订单产品不匹配，结束，传入商品{}，订单商品：{}",
                    JSON.toJSONString(products), JSON.toJSONString(pdNums));
            return true;
        }
        return false;
    }


    /**
     * 生产任务单更新 内销订单的入库状态
     *
     * @param transmission 订单数量传递
     */
    public void sourceProductionReceiptOrder(OrderQuantityTransmissionVo transmission) {
        log.info("内销订单==》由生产任务单入库,传递的参数：{}", JSON.toJSONString(transmission));
        receiptOrder(transmission);
    }

    /**
     * 采购订单更新 内销订单的入库状态
     *
     * @param transmission 订单数量传递
     */
    public void sourcePurchaseReceiptOrder(OrderQuantityTransmissionVo transmission) {
        log.info("内销订单==》由采购订单入库,传递的参数：{}", JSON.toJSONString(transmission));
        receiptOrder(transmission);
    }

    private void receiptOrder(OrderQuantityTransmissionVo transmission) {
        Long id = transmission.getId();
        BizDomesticOrderBase orderBase = domesticOrderBaseService.checkAndGetOrder(id);
        List<BizDomesticOrderProduct> products = domesticOrderProductService.getProductDetailListByOrderId(id);

        //过滤掉备货方式为库存的商品
        List<OrderQuantityTransmissionVo.PdNum> pdNums = transmission.getPdNums();
        Map<Long, BigDecimal> pdMap = MapUtil.newHashMap();
        // 销售入库数量包含采购赠品，补齐库存+采购的备货缺口（TX-197）
        for (OrderQuantityTransmissionVo.PdNum pdNum : pdNums) {
            pdMap.merge(pdNum.getPdId(), AmountUtil.add(pdNum.getNormalQuantity(), pdNum.getGiveawayQuantity()),
                    BigDecimal::add);
        }

        //参数校验
        if (checkInfo(transmission, orderBase, products, pdNums, pdMap)) {
            return;
        }

        boolean flag = updateProductsAndGetOutboundStatus(products, pdMap);

        Integer warehousingStatus = Boolean.TRUE.equals(flag) ? WmsEntryStatusEnum.IS_ENTRY.getEntryStatus()
                : WmsEntryStatusEnum.PART_ENTRY.getEntryStatus();

        domesticOrderBaseService.update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getWarehousingStatus, warehousingStatus)
                .eq(BizDomesticOrderBase::getOrderId, id));

        if (Boolean.TRUE.equals(flag)) {
            domesticOrderBaseService.updateStatus(id);
        }
    }

    /**
     * 设置订单的入库状态\订单出运状态
     *
     * @param orderBase 内销订单基础信息
     * @param products  订单产品列表
     */
    public void setEntryStatusAndShipmentShatus(BizDomesticOrderBase orderBase, List<BizDomesticOrderProduct> products) {
        // 1. 空值校验：产品列表为空，默认设置为未入库
        if (CollUtil.isEmpty(products)) {
            orderBase.setWarehousingStatus(WmsEntryStatusEnum.NO_ENTRY.getEntryStatus());
            orderBase.setShipmentStatus(WmsShipmentStatusEnum.NO_OUTBOUND.getStatus());
            return;
        }

        // 2. 初始化统计变量
        // 订单总数量
        BigDecimal totalOrderCount = BigDecimal.ZERO;
        // 入库总数量
        BigDecimal totalReceiptCount = BigDecimal.ZERO;

        // 3. 遍历产品，累加订单数量和入库数量
        for (BizDomesticOrderProduct product : products) {
            // 空值保护：避免空指针
            BigDecimal quantity = product.getCount() == null ? BigDecimal.ZERO : product.getCount();
            BigDecimal giveawayCount = product.getGiveawayCount() == null ? BigDecimal.ZERO : product.getGiveawayCount();
            BigDecimal receiptCount = product.getReceiptQuantity() == null ? BigDecimal.ZERO : product.getReceiptQuantity();
            totalOrderCount = totalOrderCount.add(AmountUtil.add(quantity, giveawayCount));
            totalReceiptCount = totalReceiptCount.add(receiptCount);
        }

        // 4. 核心逻辑：判断入库状态
        if (totalOrderCount.compareTo(BigDecimal.ZERO) == 0 || totalReceiptCount.compareTo(BigDecimal.ZERO) == 0) {
            // 订单总数量为0、入库总数量为0，未入库
            orderBase.setWarehousingStatus(WmsEntryStatusEnum.NO_ENTRY.getEntryStatus());
        } else if (totalReceiptCount.compareTo(totalOrderCount) >= 0) {
            // 入库数量 >= 订单数量，已入库
            orderBase.setWarehousingStatus(WmsEntryStatusEnum.IS_ENTRY.getEntryStatus());
        } else {
            // 入库数量 >0 且 < 订单数量，部分入库
            orderBase.setWarehousingStatus(WmsEntryStatusEnum.PART_ENTRY.getEntryStatus());
        }

        // 5. 核心逻辑：判断出运状态
        Integer outBoundStatus = wmsInvoiceQueryService.fullShipment(orderBase.getOrderId());
        orderBase.setShipmentStatus(outBoundStatus);
    }

    private boolean updateProductsAndGetOutboundStatus(List<BizDomesticOrderProduct> products,
                                                       Map<Long, BigDecimal> pdMap) {
        boolean flag = Boolean.TRUE;
        // 同pdId多行（拆单场景）时本批入库量按行剩余应入量分摊，避免每行都累加整批数量造成复计
        Map<Long, BigDecimal> remainingMap = new HashMap<>(pdMap);
        for (BizDomesticOrderProduct product : products) {
            //根据
            BigDecimal count = product.getCount().add(Objects.isNull(product.getGiveawayCount()) ? BigDecimal.ZERO : product.getGiveawayCount());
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
        domesticOrderProductService.updateBatchById(products);
        return flag;
    }

    /**
     * 冻结开票金额
     *
     * @param orderAmountTransmissionVos 需要冻结的数据
     * @param freeze                     是否冻结 true：是 false：否
     */
    public void freezeInvoicingInformation(List<OrderAmountTransmissionVo> orderAmountTransmissionVos, boolean freeze) {
        log.info("内销订单==》开票申请提交触发冻结/解冻内销开票金额,参数：{}, 是否冻结：{}",
                JSON.toJSONString(orderAmountTransmissionVos), freeze);
        if (CollUtil.isEmpty(orderAmountTransmissionVos)) {
            return;
        }

        // 获取订单id集合
        List<Long> orderIds = orderAmountTransmissionVos.stream()
                .map(OrderAmountTransmissionVo::getId).toList();
        List<BizDomesticOrderBase> bizDomesticOrderBases = domesticOrderBaseService.listByIds(orderIds);

        // 封装数据 订单id -》 订单冻结金额
        Map<Long, BigDecimal> orderMap = bizDomesticOrderBases.stream()
                .collect(Collectors.toMap(BizDomesticOrderBase::getOrderId,
                        BizDomesticOrderBase::getInvoicingFrozenAmount));
        List<BizDomesticOrderBase> updateBatch = Lists.newArrayList();

        for (OrderAmountTransmissionVo orderAmountTransmissionVo : orderAmountTransmissionVos) {
            BigDecimal amount = orderAmountTransmissionVo.getAmount();
            BigDecimal invoicingFrozenAmount = orderMap.get(orderAmountTransmissionVo.getId());

            // 设置数据
            BizDomesticOrderBase update = new BizDomesticOrderBase();
            update.setOrderId(orderAmountTransmissionVo.getId());
            update.setInvoicingFrozenAmount(invoicingFrozenAmount.subtract(amount));
            if (freeze) {
                update.setInvoicingFrozenAmount(invoicingFrozenAmount.add(amount));
            }
            updateBatch.add(update);
        }
        // 更新订单开票对应金额
        domesticOrderBaseService.updateInvoicingInfos(updateBatch);
    }

    /**
     * 增加开票金额
     *
     * @param orderAmountTransmissionVos 需要增加开票金额的数据
     * @param release                    是否释放冻结库存
     */
    public void invoicingInformation(List<OrderAmountTransmissionVo> orderAmountTransmissionVos, boolean release) {
        log.info("内销订单==》开票申请提交触发增加内销开票金额,参数：{}", JSON.toJSONString(orderAmountTransmissionVos));
        if (CollUtil.isEmpty(orderAmountTransmissionVos)) {
            return;
        }

        // 获取订单id集合
        List<Long> orderIds = orderAmountTransmissionVos.stream()
                .map(OrderAmountTransmissionVo::getId).toList();
        List<BizDomesticOrderBase> bizDomesticOrderBases = domesticOrderBaseService.listByIds(orderIds);

        // 封装数据 订单id -》 订单冻结金额
        Map<Long, BizDomesticOrderBase> orderMap = bizDomesticOrderBases.stream()
                .collect(Collectors.toMap(BizDomesticOrderBase::getOrderId, Function.identity()));
        List<BizDomesticOrderBase> updateEntityList = Lists.newArrayList();

        List<Long> updateStatusIds = Lists.newArrayList();
        for (OrderAmountTransmissionVo orderAmountTransmissionVo : orderAmountTransmissionVos) {
            BigDecimal amount = orderAmountTransmissionVo.getAmount();
            BizDomesticOrderBase order = orderMap.get(orderAmountTransmissionVo.getId());

            // 设置数据
            BizDomesticOrderBase update = new BizDomesticOrderBase();
            update.setOrderId(orderAmountTransmissionVo.getId());
            if (release) {
                BigDecimal invoicingFrozenAmount = Objects.isNull(order.getInvoicingFrozenAmount())
                        ? BigDecimal.ZERO : order.getInvoicingFrozenAmount();
                update.setInvoicingFrozenAmount(invoicingFrozenAmount.subtract(amount));
            }
            BigDecimal invoicingAmount = Objects.isNull(order.getInvoicingAmount())
                    ? BigDecimal.ZERO : order.getInvoicingAmount();
            BigDecimal newInvoicingAmount = invoicingAmount.add(amount);
            update.setInvoicingAmount(newInvoicingAmount);

            update.setInvoicingStatus(BizOrderComplateStatusEnum.PARTIALLY_COMPLETED.getValue());

            BigDecimal roundedNewInvoicingAmount = DecimalFormatUtil.settingAmountFormat(newInvoicingAmount);
            BigDecimal roundedTotalOrderAmount = DecimalFormatUtil.settingAmountFormat(order.getBaseCurrencyTotalOrderAmount());
            // 检查是否满足“已完成”的条件
            if (roundedNewInvoicingAmount.compareTo(roundedTotalOrderAmount) == 0) {
                update.setInvoicingStatus(BizOrderComplateStatusEnum.COMPLETED.getValue());
                updateStatusIds.add(orderAmountTransmissionVo.getId());
            }
            updateEntityList.add(update);
        }
        // 更新订单开票对应金额
        domesticOrderBaseService.updateInvoicingInfos(updateEntityList);

        // 更新订单状态
        for (Long updateStatusId : updateStatusIds) {
            domesticOrderBaseService.updateStatus(updateStatusId);
        }
    }

    /**
     * 更新内销订单收款状态
     *
     * <p>应收金额为0时直接置无需收款，避免收款金额0大于等于阈值0×系数被误判为已收款。</p>
     *
     * @param domesticOrderBase 内销订单
     */
    public void setReceiptStatus(BizDomesticOrderBase domesticOrderBase) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BigDecimal value = sysParamSettingService.getBigDecimalValue(
                SysParamKeyEnum.SALES_ORDER_RECEIPT_STATUS, user.getOrgId());

        // 收款金额
        BigDecimal receiptAmount = domesticOrderBase.getReceiptAmount() == null
                ? BigDecimal.ZERO : domesticOrderBase.getReceiptAmount();
        if (Objects.nonNull(domesticOrderBase.getTotalOrderAmount())
                && NumberUtil.isLessOrEqual(domesticOrderBase.getTotalOrderAmount(), BigDecimal.ZERO)) {
            domesticOrderBase.setReceiptStatus(BizReceiptStatusEnum.NEED_NOT_RECEIPT.getValue());
        } else if (NumberUtil.isGreaterOrEqual(receiptAmount, domesticOrderBase.getTotalOrderAmount().multiply(value))) {
            domesticOrderBase.setReceiptStatus(BizReceiptStatusEnum.RECEIPTED.getValue());
        } else if (NumberUtil.equals(receiptAmount, BigDecimal.ZERO)) {
            domesticOrderBase.setReceiptStatus(BizReceiptStatusEnum.UN_RECEIPT.getValue());
        } else {
            domesticOrderBase.setReceiptStatus(BizReceiptStatusEnum.PART_RECEIPT.getValue());
        }
        // 需要修改对应的生产任务单的收款状态
        productionOrderBaseService.updateReceiptStatus(domesticOrderBase.getOrderId(), domesticOrderBase.getReceiptStatus());
    }

    /**
     * 保存或修改时按无需收款口径刷新收款状态：应收金额为0置无需收款；金额回到正数且此前为无需收款时回退未收款。
     *
     * @param orderBase            待落库的订单信息
     * @param currentReceiptStatus 库中当前收款状态，新增时为null
     */
    public void applyNeedNotReceiptStatus(BizDomesticOrderBase orderBase, Integer currentReceiptStatus) {
        if (Objects.nonNull(orderBase.getTotalOrderAmount())
                && NumberUtil.isLessOrEqual(orderBase.getTotalOrderAmount(), BigDecimal.ZERO)) {
            orderBase.setReceiptStatus(BizReceiptStatusEnum.NEED_NOT_RECEIPT.getValue());
        } else if (Objects.equals(currentReceiptStatus, BizReceiptStatusEnum.NEED_NOT_RECEIPT.getValue())) {
            orderBase.setReceiptStatus(BizReceiptStatusEnum.UN_RECEIPT.getValue());
        }
    }

    /**
     * 保存或修改时按无需开票口径刷新实际开票状态：应开票金额为0置无需开票（不参考财务信息"是否开票"）；金额回到正数且此前为无需开票时回退未开票。
     *
     * @param orderBase               待落库的订单信息
     * @param currentInvoicedStatus   库中当前实际开票状态，新增时为null
     */
    public void applyNeedNotInvoicedStatus(BizDomesticOrderBase orderBase, Integer currentInvoicedStatus) {
        boolean needNotInvoiced = Objects.nonNull(orderBase.getBaseCurrencyTotalOrderAmount())
                && NumberUtil.isLessOrEqual(orderBase.getBaseCurrencyTotalOrderAmount(), BigDecimal.ZERO);
        if (needNotInvoiced) {
            orderBase.setInvoicedStatus(BizInvoicedStatusEnum.NEED_NOT_INVOICED.getValue());
        } else if (Objects.equals(currentInvoicedStatus, BizInvoicedStatusEnum.NEED_NOT_INVOICED.getValue())) {
            orderBase.setInvoicedStatus(BizInvoicedStatusEnum.UN_INVOICED.getValue());
        }
    }

    /**
     * 更新内销订单收款金额与收款状态，并按版本策略触发订单完成判定。
     *
     * @param orderPriceTransmissions 订单收款金额传递信息
     * @param statTimeOrderCollections 收款流水信息
     * @param receiptStateMap 回写后的订单收款状态映射
     * @param updateSaleOrderStatus 是否联动更新销售订单完成状态
     */
    public void updateReceiptStatus(List<OrderPriceTransmissionVo> orderPriceTransmissions,
                                    List<StatTimeOrderCollection> statTimeOrderCollections,
                                    Map<Long, Integer> receiptStateMap, boolean updateSaleOrderStatus) {
        // 1. 查询订单及收款阈值，计算本次收款状态
        log.info("内销订单收款状态回写开始，orderIds={}，updateSaleOrderStatus={}",
                orderPriceTransmissions.stream().map(OrderPriceTransmissionVo::getId).toList(), updateSaleOrderStatus);

        List<Long> orderIds = orderPriceTransmissions.stream()
                .map(OrderPriceTransmissionVo::getId).toList();

        List<BizDomesticOrderBase> domesticOrderBases = domesticOrderBaseService.listByIds(orderIds);
        if (CollUtil.isEmpty(domesticOrderBases)
            || !NumberUtil.equals(orderPriceTransmissions.size(), domesticOrderBases.size())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NO_EXIST);
        }
        List<BizDomesticOrderTrade> trades = tradeService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizDomesticOrderTrade>()
                        .in(BizDomesticOrderTrade::getOrderId, orderIds));

        Map<Long, BizDomesticOrderTrade> tradeMap = trades.stream()
                .collect(Collectors.toMap(BizDomesticOrderTrade::getOrderId, p -> p));

        List<Long> updateStatusIds = Lists.newArrayList();
        List<BizDomesticOrderBase> updateBatch = Lists.newArrayList();
        Map<Long, BigDecimal> baseParamMap = orderPriceTransmissions.stream()
                .collect(Collectors.toMap(OrderPriceTransmissionVo::getId, OrderPriceTransmissionVo::getPrice));
        Map<Long, Date> receiveDateMap = orderPriceTransmissions.stream()
                .collect(Collectors.toMap(OrderPriceTransmissionVo::getId, OrderPriceTransmissionVo::getReceiveDate));
        SecurityUserInfo user = SecurityUtil.getUser();
        BigDecimal value = sysParamSettingService.getBigDecimalValue(
                SysParamKeyEnum.SALES_ORDER_RECEIPT_STATUS, user.getOrgId());
        for (BizDomesticOrderBase domesticOrderBase : domesticOrderBases) {
            BigDecimal price = baseParamMap.getOrDefault(domesticOrderBase.getOrderId(), BigDecimal.ZERO);

            // 收款金额
            BigDecimal receiptAmount = domesticOrderBase.getReceiptAmount() == null
                    ? price : domesticOrderBase.getReceiptAmount().add(price);

            BizDomesticOrderBase orderBase = new BizDomesticOrderBase();
            orderBase.setOrderId(domesticOrderBase.getOrderId());
            orderBase.setReceiptAmount(receiptAmount);
            orderBase.setReceiptStatus(BizReceiptStatusEnum.PART_RECEIPT.getValue());
            boolean less = NumberUtil.isLess(receiptAmount,
                    domesticOrderBase.getTotalOrderAmount().multiply(value));

            //计算订单的交货日期
            setDeliveryDate(domesticOrderBase, tradeMap, receiveDateMap, orderBase, less);

            if (NumberUtil.isGreaterOrEqual(receiptAmount, domesticOrderBase.getTotalOrderAmount().multiply(value))) {
                updateStatusIds.add(domesticOrderBase.getOrderId());
                orderBase.setReceiptStatus(BizReceiptStatusEnum.RECEIPTED.getValue());
            }
            updateBatch.add(orderBase);
            receiptStateMap.put(orderBase.getOrderId(), orderBase.getReceiptStatus());
            // 需要修改对应的生产任务单的收款状态
            productionOrderBaseService.updateReceiptStatus(orderBase.getOrderId(), orderBase.getReceiptStatus());
        }

        // 2. 持久化收款状态，再按版本策略触发完成判定并登记收款流水
        // 更新订单收款状态
        domesticOrderBaseService.updateReceiptInfos(updateBatch);
        String skipReason = !updateSaleOrderStatus ? "version_policy"
                : updateStatusIds.isEmpty() ? "receipt_threshold_not_met" : null;
        log.info("内销订单收款状态回写完成，orderIds={}，receiptStatuses={}，statusLink={}，judgeOrderIds={}，skipReason={}",
                orderIds, receiptStateMap, updateSaleOrderStatus, updateStatusIds, skipReason);
        if (updateSaleOrderStatus) {
            // 已收款
            for (Long updateStatusId : updateStatusIds) {
                // 更改订单状态
                domesticOrderBaseService.updateStatus(updateStatusId);
            }
        }

        // 新增实时收款信息表
        transOrderCollection(statTimeOrderCollections, domesticOrderBases);
        statTimeOrderCollectionService.insertBatch(statTimeOrderCollections);
    }

    private static void setDeliveryDate(BizDomesticOrderBase domesticOrderBase,
                                        Map<Long, BizDomesticOrderTrade> tradeMap,
                                        Map<Long, Date> receiveDateMap, BizDomesticOrderBase orderBase, boolean less) {
        if (ObjectUtil.isNull(domesticOrderBase.getDeliveryDate())) {
            BizDomesticOrderTrade trade = tradeMap.get(domesticOrderBase.getOrderId());
            if (ObjectUtil.isNotNull(trade)) {
                Date receiveDate = receiveDateMap.get(domesticOrderBase.getOrderId());
                DateTime dateTime = DateUtil.offsetDay(receiveDate, trade.getDay());
                orderBase.setDeliveryDate(dateTime);
                //尾款到账类型 只有当最后一次到账才能赋值，否则将基础信息中的交货日子置为null
                if (ObjectUtil.equals(NumberConstants.TWO, trade.getDeliveryDateType())
                    && less) {
                    orderBase.setDeliveryDate(null);
                }
            }
        }
    }

    /**
     * 组装数据
     *
     * @param statTimeOrderCollections 收款认领单信息
     * @param domesticOrderBases       销售订单信息
     */
    private void transOrderCollection(List<StatTimeOrderCollection> statTimeOrderCollections,
                                      List<BizDomesticOrderBase> domesticOrderBases) {
        Map<Long, BizDomesticOrderBase> baseMap = domesticOrderBases.stream()
                .collect(Collectors.toMap(BizDomesticOrderBase::getOrderId, Function.identity()));
        for (StatTimeOrderCollection statTimeOrderCollection : statTimeOrderCollections) {
            BizDomesticOrderBase orderBase = baseMap.get(statTimeOrderCollection.getSaleOrderId());
            statTimeOrderCollection.setDeptId(orderBase.getSaleDepartmentId());
            statTimeOrderCollection.setDeptName(orderBase.getSaleDepartment());
            statTimeOrderCollection.setSaleType(orderBase.getSaleType());
            if (Objects.isNull(statTimeOrderCollection.getOriginalCustomerId())) {
                statTimeOrderCollection.setOriginalCustomerId(orderBase.getOriginalCustomerId());
            }
        }
    }

    public void rollbackInvoicingInformation(Map<Long, BigDecimal> orderInvoicingAmountMap) {
        log.info("内销订单==》开票申请退回触发减少内销开票金额,参数：{}", JSON.toJSONString(orderInvoicingAmountMap));

        List<BizDomesticOrderBase> orderBases = domesticOrderBaseService.getBaseMapper().selectByIds(orderInvoicingAmountMap.keySet());
        for (BizDomesticOrderBase orderBase : orderBases) {
            BigDecimal invoicingAmount = orderBase.getInvoicingAmount();
            BigDecimal rollbackAmount = orderInvoicingAmountMap.get(orderBase.getOrderId());
            BigDecimal endAmount = invoicingAmount.subtract(rollbackAmount);
            orderBase.setInvoicingAmount(endAmount);
            if (endAmount.compareTo(BigDecimal.ZERO) > 0) {
                orderBase.setInvoicingStatus(BizOrderComplateStatusEnum.PARTIALLY_COMPLETED.getValue());
            }
            if (endAmount.compareTo(BigDecimal.ZERO) == 0) {
                orderBase.setInvoicingStatus(BizOrderComplateStatusEnum.INCOMPLETE.getValue());
            }
        }
        domesticOrderBaseService.updateBatchById(orderBases);
    }


    /**
     * 变更生效覆盖基础信息后设置单据状态：统一先置执行中，是否完成由统一判定服务在落库后按组织完成条件参数判定。
     *
     * @param orderBase 内销订单信息
     */
    public void setOrderStatus(BizDomesticOrderBase orderBase) {
        orderBase.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
    }

    /**
     * 设置开票申请金额、冻结金额、开票申请状态等信息
     *
     * @param orderBase 内销订单信息
     */
    public void setInvoicingData(BizDomesticOrderBase orderBase) {
        orderBase.setInvoicingStatus(BizOrderComplateStatusEnum.INCOMPLETE.getValue());
        orderBase.setInvoicingAmount(BigDecimal.ZERO);
        orderBase.setInvoicingFrozenAmount(BigDecimal.ZERO);
    }

}
