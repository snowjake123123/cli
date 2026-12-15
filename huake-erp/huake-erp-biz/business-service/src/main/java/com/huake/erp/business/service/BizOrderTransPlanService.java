package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizFactoryInvoiceOrderMapper;
import com.huake.erp.business.dao.BizOrderTransPlanMapper;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.common.tools.util.JHLongUtil;
import java.util.Set;
import java.util.HashSet;
import java.util.Comparator;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizOrderTransPlanEditRecord;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.print.enity.PrintTranPlan;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.ICommonPrintService;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单运输方案 服务实现类
 *
 * @author heyangyang
 * @since 2023-05-23
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.NONE, dataCode = "commonTransPlan")
public class BizOrderTransPlanService extends ServiceImpl<BizOrderTransPlanMapper, BizOrderTransPlan>
        implements ICommonPrintService {
    @Resource
    private BizOrderTransPlanCardService cardService;
    @Resource
    private BizOrderTransPlanEditRecordService recordService;
    @Resource
    private BizFactoryInvoiceOrderMapper factoryInvoiceOrderMapper;
    @Resource
    private WmsInvoiceBaseMapper wmsInvoiceMapper;

    @Override
    public Object getPrintData(PrintModel model) {
        Long invoiceId = model.getInvoiceId();
        PrintTranPlan printTranPlan = new PrintTranPlan();
        if (Objects.nonNull(invoiceId)) {
            BizOrderTransPlanCard planCard = getTransPlanByBillId(invoiceId);
            if (Objects.nonNull(planCard)) {
                List<BizOrderTransPlan> transPlans = planCard.getTransPlans().stream().filter(t ->
                        Objects.equals(t.getTransportationModeId(),
                                BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue())).toList();
                if (CollUtil.isNotEmpty(transPlans)) {
                    printTranPlan.setCustomerAddress(transPlans.get(0));
                }
            }
        }
        return printTranPlan;
    }

    /**
     * 运输方案新增/修改/删除等操作
     *
     * @param transPlanCard 运输方案
     */
    @Transactional(rollbackFor = Exception.class)
    public void transPlanManage(BizOrderTransPlanCard transPlanCard) {
        if (Objects.isNull(transPlanCard)) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BizOrderTransPlanEditRecord> records = new ArrayList<>();
        transPlanCard.setOrgId(user.getOrgId());
        transPlanCard.setTenantId(user.getTenantId());
        if (Objects.isNull(transPlanCard.getCardId())) {
            // 判断是否已经存在当前单据运输方案卡片信息
            List<BizOrderTransPlanCard> transPlanByBillIds = baseMapper.getTransPlanByBillIds(Collections.singletonList(transPlanCard.getBillId()));
            transPlanCard.setCardId(IdWorker.getId());
            if (CollUtil.isNotEmpty(transPlanByBillIds)) {
                transPlanCard.setCardId(transPlanByBillIds.get(0).getCardId());
            }
        }
        List<BizOrderTransPlan> oldDatas;
        BizOrderTransPlanCard oldCard = baseMapper.getTransPlanByCardId(transPlanCard.getCardId());
        if (Objects.nonNull(oldCard)) {
            oldDatas = oldCard.getTransPlans();
        } else {
            oldDatas = new ArrayList<>();
        }
        List<BizOrderTransPlan> transPlans = transPlanCard.getTransPlans();
        List<BizOrderTransPlan> addTransPlan = transPlans.stream().filter(t -> Objects.isNull(t.getId())).toList();
        // 批量新增运输方案
        Date date = new Date();
        if (CollUtil.isNotEmpty(addTransPlan)) {
            addTransPlan.forEach(t -> {
                t.setParcelIdStr(CollUtil.join(t.getParcelIds(), StrPool.COMMA));
                t.setCardId(transPlanCard.getCardId());
                t.setCreateBy(user.getCreateBy());
                t.setCreateName(user.getRealName());
                t.setCreateTime(date);
                BizOrderTransPlanEditRecord editRecord = new BizOrderTransPlanEditRecord();
                BeanUtils.copyProperties(t, editRecord);
                editRecord.setOperateType(OperateTypeEnum.ADD.getValue());
                records.add(editRecord);
            });
            saveBatch(addTransPlan);
        }

        // 批量修改运输方案
        // 记录需要保留运输方案的id
        List<Long> retainIds = new ArrayList<>();
        Map<Long, BizOrderTransPlan> oldDataMap = oldDatas.stream().collect(Collectors.toMap(BizOrderTransPlan::getId, Function.identity()));
        List<BizOrderTransPlan> maybeEditTransPlan = transPlans.stream().filter(t -> Objects.nonNull(t.getId())
                && oldDataMap.containsKey(t.getId())).toList();
        // 记录需要修改运输方案
        List<BizOrderTransPlan> updateTransPlan = new ArrayList<>();
        if (CollUtil.isNotEmpty(maybeEditTransPlan)) {
            maybeEditTransPlan.forEach(t -> {
                retainIds.add(t.getId());
                BizOrderTransPlan oldData = oldDataMap.get(t.getId());
                if (!BeanUtil.isCommonFieldsEqual(oldData, t, "createTime")) {
                    t.setCardId(transPlanCard.getCardId());
                    t.setParcelIdStr(CollUtil.join(t.getParcelIds(), StrPool.COMMA));
                    BizOrderTransPlanEditRecord editRecord = new BizOrderTransPlanEditRecord();
                    BeanUtils.copyProperties(t, editRecord);
                    editRecord.setOperateType(OperateTypeEnum.EDIT.getValue());
                    records.add(editRecord);
                    updateTransPlan.add(t);
                }
            });
            if (CollUtil.isNotEmpty(updateTransPlan)) {
                updateBatchById(updateTransPlan);
            }
        }
        // 删除运输方案
        List<BizOrderTransPlan> delDatas = oldDatas.stream().filter(t -> !CollUtil.contains(retainIds, t.getId())).toList();
        if (CollUtil.isNotEmpty(delDatas)) {
            delDatas.forEach(t -> {
                BizOrderTransPlanEditRecord editRecord = new BizOrderTransPlanEditRecord();
                BeanUtils.copyProperties(t, editRecord);
                editRecord.setOperateType(OperateTypeEnum.DEL.getValue());
                records.add(editRecord);
            });
            removeBatchByIds(delDatas.stream().map(BizOrderTransPlan::getId).toList());
        }
        if (CollUtil.isNotEmpty(records)) {
            if (Boolean.TRUE.equals(transPlanCard.getIsSaleOrderBatchEdit())) {
                if (Objects.equals(transPlanCard.getBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
                    WmsInvoiceBase invoiceBase = wmsInvoiceMapper.selectById(transPlanCard.getBillId());
                    if (!Objects.equals(invoiceBase.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                        throw new ServiceException(BusinessCenterErrorCode.E39485, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getDesc(), transPlanCard.getBillCode());
                    }
                }
                if (Objects.equals(transPlanCard.getBillType(), BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue())) {
                    BizFactoryInvoiceOrder receiptNoticeOrder = factoryInvoiceOrderMapper.selectById(transPlanCard.getBillId());
                    if (!Objects.equals(receiptNoticeOrder.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                        throw new ServiceException(BusinessCenterErrorCode.E39485, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getDesc(), transPlanCard.getBillCode());
                    }
                }
            }
            transPlanCard.setUpdateTime(date);
            recordService.saveRecords(records, user);
        }
        cardService.saveOrUpdate(transPlanCard);
    }

    /**
     * 删除工厂发货单时，批量将其继承的运输方案归还销售订单，每个销售订单最多归还一份；已有其他有效运输方案时删除工厂上的旧方案。
     *
     * @param factories 已核对允许删除的工厂发货单
     * @param purchases 从数据库查询的工厂发货单对应采购订单
     */
    public void returnFactoryPlansAfterDelete(List<BizFactoryInvoiceOrder> factories, List<BizPurchaseOrderBase> purchases) {
        if (factories.isEmpty()) {
            return;
        }
        // 1. 批量查询同一销售订单下其他有效运输方案，避免逐张工厂发货单查询。
        Map<Long, BizPurchaseOrderBase> sources = purchases.stream()
                .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderId, Function.identity()));
        List<Long> factoryIds = factories.stream().map(BizFactoryInvoiceOrder::getNoticeId).distinct().toList();
        List<BizOrderTransPlanCard> cards = getTransPlanByBillIds(factoryIds);
        List<Long> saleIds = purchases.stream().map(BizPurchaseOrderBase::getSaleOrderId)
                .filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        Set<Long> occupiedSales = saleIds.isEmpty() ? new HashSet<>() : new HashSet<>(baseMapper.selectSalesWithOtherTransport(
                saleIds, factoryIds, SecurityUtil.getSimpleUser().getOrgId()));
        Map<Long, BizFactoryInvoiceOrder> byId = factories.stream()
                .collect(Collectors.toMap(BizFactoryInvoiceOrder::getNoticeId, Function.identity()));
        List<BizOrderTransPlanCard> returns = new ArrayList<>();
        Set<Long> deleteBills = new HashSet<>(factoryIds);
        // 2. 每个销售订单只收回一份原运输方案，其余工厂发货单上的运输方案按原规则删除。
        for (BizOrderTransPlanCard card : cards.stream().sorted(Comparator.comparing(BizOrderTransPlanCard::getCardId)).toList()) {
            BizFactoryInvoiceOrder factory = byId.get(card.getBillId());
            BizPurchaseOrderBase purchase = sources.get(factory.getSourceOrderId());
            if (!Boolean.TRUE.equals(card.getIsFromSaleOrder())) {
                continue;
            }
            if (purchase == null || !JHLongUtil.isNotNullOrZero(purchase.getSaleOrderId())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
            }
            if (occupiedSales.add(purchase.getSaleOrderId())) {
                deleteBills.remove(card.getBillId());
                card.setIsFromSaleOrder(false);
                card.setIsSaleOrderModifiable(true);
                card.setBillId(purchase.getSaleOrderId());
                card.setBillType(purchase.getSaleOrderType());
                card.setBillCode(purchase.getSaleOrderCode());
                returns.add(card);
            }
        }
        // 3. 批量更新运输方案所属单据，不修改运输明细。
        if (!returns.isEmpty()) {
            cardService.updateBatchById(returns);
        }
        if (!deleteBills.isEmpty()) {
            deleteByBillIds(new ArrayList<>(deleteBills));
        }
        log.info("工厂发货单运输方案已归还或删除，factoryCount={}，returnCount={}，deleteCount={}",
                factoryIds.size(), returns.size(), deleteBills.size());
    }

    public List<BizOrderTransPlanCard> getTransPlanBySaleId(Long saleId, boolean isNeedCancelOrder) {
        List<Long> billIds = CollUtil.toList(saleId);
        List<BizOrderTransPlanCard> transPlanCards = new ArrayList<>();

        // 查询发票相关的运输方案
        List<BizOrderTransPlanCard> invoices = baseMapper.queryInvoiceIdBySaleIds(CollUtil.toList(saleId));
        if (CollUtil.isNotEmpty(invoices)) {
            if (!isNeedCancelOrder) {
                invoices = invoices.stream().filter(n -> !n.getIsCancelOrder()).toList();
            }
            billIds.addAll(invoices.stream().map(BizOrderTransPlanCard::getBillId).collect(Collectors.toList()));
            transPlanCards.addAll(invoices);
        }

        // 查询工厂发货单相关的运输方案
        List<BizOrderTransPlanCard> notices = baseMapper.queryNoticeIdBySaleIds(CollUtil.toList(saleId));
        if (CollUtil.isNotEmpty(notices)) {
            if (!isNeedCancelOrder) {
                notices = notices.stream().filter(n -> !n.getIsCancelOrder()).toList();
            }
            billIds.addAll(notices.stream().map(BizOrderTransPlanCard::getBillId).collect(Collectors.toList()));
            transPlanCards.addAll(notices);
        }

        // 查询委外订单相关的运输方案
        List<BizOrderTransPlanCard> outSaleOrders = baseMapper.queryOutboundOrderIdBySaleIds(CollUtil.toList(saleId));
        if (CollUtil.isNotEmpty(outSaleOrders)) {
            if (!isNeedCancelOrder) {
                outSaleOrders = outSaleOrders.stream().filter(n -> !n.getIsCancelOrder()).toList();
            }
            billIds.addAll(outSaleOrders.stream().map(BizOrderTransPlanCard::getBillId).collect(Collectors.toList()));
            transPlanCards.addAll(notices);
        }

        // 获取所有运输方案
        List<BizOrderTransPlanCard> planCards = baseMapper.getTransPlanByBillIds(billIds);

        // 使用merge函数处理重复键的情况
        Map<Long, BizOrderTransPlanCard> planCardMap = planCards.stream()
                .collect(Collectors.toMap(
                        BizOrderTransPlanCard::getBillId,
                        Function.identity(),
                        (existing, replacement) -> {
                            // 合并逻辑：可以选择保留最新的记录或合并两个对象
                            // 这里选择保留最新的记录（根据updateTime）
                            return existing.getUpdateTime().after(replacement.getUpdateTime()) ? existing : replacement;
                        }
                ));

        // 处理transPlanCards中的数据
        Map<Long, BizOrderTransPlanCard> billingCardMap = transPlanCards.stream()
                .collect(Collectors.toMap(BizOrderTransPlanCard::getBillId, Function.identity()));

        // 遍历billIds，确保最终结果包含所有需要的运输方案
        List<BizOrderTransPlanCard> finalPlanCards = new ArrayList<>(planCardMap.values());
        billIds.forEach(id -> {
            if (!planCardMap.containsKey(id) && billingCardMap.containsKey(id) && !id.equals(saleId)) {
                finalPlanCards.add(billingCardMap.get(id));
            }
        });

        return finalPlanCards;
    }


    public Map<Long, BizOrderTransPlanCard> getTransPlanBySaleIds(List<Long> saleIds) {
        Map<Long, BizOrderTransPlanCard> map = new HashMap<>(saleIds.size());
        for (Long saleId : saleIds) {
            List<BizOrderTransPlanCard> transPlanByBillIds = baseMapper.getTransPlanByBillIds(CollUtil.toList(saleId));
            if (CollUtil.isNotEmpty(transPlanByBillIds)) {
                map.put(saleId, transPlanByBillIds.get(0));
            }
        }
        return map;
    }

    /**
     * 根据订单主键获取运输方案--非销售订单使用（若销售订单无下游也可使用）
     *
     * @param billId 订单主键id
     * @return 运输方案
     */
    public BizOrderTransPlanCard getTransPlanByBillId(Long billId) {
        if (Objects.isNull(billId)) {
            return null;
        }
        List<BizOrderTransPlanCard> transPlanCards = baseMapper.getTransPlanByBillIds(CollUtil.toList(billId));
        if (CollUtil.isNotEmpty(transPlanCards)) {
            return transPlanCards.get(0);
        }
        return null;
    }

    public List<BizOrderTransPlanCard> getTransPlanByBillId(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return new ArrayList<>();
        }
        return baseMapper.getTransPlanByBillIds(billIds);
    }

    /**
     * 根据订单主键获取运输方案--非销售订单使用（若销售订单无下游也可使用）
     *
     * @param billIds 订单主键id列表
     * @return 运输方案
     */
    public List<BizOrderTransPlanCard> getTransPlanByBillIds(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return CollUtil.newArrayList();
        }
        List<BizOrderTransPlanCard> transPlanCards = baseMapper.getTransPlanByBillIds(billIds);
        if (CollUtil.isNotEmpty(transPlanCards)) {
            return transPlanCards;
        }
        return CollUtil.newArrayList();
    }

    /**
     * 校验运输方案 客户收货地址最多一个
     *
     * @param transPlanCard 运输方案
     * @return 是否有误
     */
    public BaseResult<String> checkTransPlan(BizOrderTransPlanCard transPlanCard) {
        if (Objects.isNull(transPlanCard)) {
            return null;
        }
        List<BizOrderTransPlan> transPlans = transPlanCard.getTransPlans();
        if (CollUtil.isNotEmpty(transPlans)) {
            if (transPlans.stream().filter(trans -> Objects.equals(trans.getTransportationModeId(),
                            BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue()))
                    .count() > NumberConstants.INTEGER_ONE) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_TRANS_PLAN_ADDRESS_NOT_ONE);
            }
        }
        return null;
    }

    public DownListVo getBpIdByOrderId(Long moduleId) {
        return getBaseMapper().getBpIdByOrderId(moduleId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteByBillIds(List<Long> ids) {
        List<BizOrderTransPlanCard> cards = cardService.list(new LambdaQueryWrapper<BizOrderTransPlanCard>()
                .in(BizOrderTransPlanCard::getBillId, ids));
        if (CollUtil.isNotEmpty(cards)) {
            List<Long> cardIds = cards.stream().map(BizOrderTransPlanCard::getCardId).toList();
            cardService.removeByIds(cardIds);
            LambdaQueryWrapper<BizOrderTransPlan> queryWrapper = new LambdaQueryWrapper<BizOrderTransPlan>()
                    .in(BizOrderTransPlan::getCardId, cardIds);
            remove(queryWrapper);
        }
    }

    public void saveCardAndPlan(List<BizOrderTransPlanCard> cards) {
        if (CollUtil.isEmpty(cards)) {
            return;
        }
        cardService.saveBatch(cards);
        List<BizOrderTransPlan> plans = cards.stream().map(BizOrderTransPlanCard::getTransPlans)
                .flatMap(Collection::stream).toList();
        // 该表 create_time 是本位币切换重算的业务日期锚（GGXM-2285），部分调用方组装时未设，
        // 统一兜底避免落 NULL（NULL 会卡切换预检"缺汇率"且执行期无法解析牌价）
        Date now = new Date();
        plans.stream().filter(p -> Objects.isNull(p.getCreateTime())).forEach(p -> p.setCreateTime(now));
        saveBatch(plans);
    }

    /**
     * 获取单据为已完成的单据的运输方案信息(销售订单以及工厂发货单)
     *
     * @param saleId 销售订单id
     * @param orgId  当前组织id
     * @return 已完成的销售订单的运输方案
     */
    public List<BizOrderTransPlanCard> getCompletedTransPlanBySaleId(Long saleId, Long orgId) {
        return baseMapper.queryCompletedTransPlanBySaleId(saleId, orgId);
    }

    /**
     * 在销售改量删除旧单前，读取执行中出运计划的运输方案。待审核优先于已审核。
     *
     * @param saleId 销售订单主键
     * @param saleType 销售订单类型
     * @return 执行中来源单的有效运输方案明细
     */
    public List<BizOrderTransPlan> getExecutingInvoiceTransportForRebuild(Long saleId, Integer saleType) {
        return baseMapper.selectInvoiceTransportForRebuild(saleId, saleType, SecurityUtil.getSimpleUser().getOrgId(), true);
    }

    /**
     * 销售改量重建出运计划后，优先继承执行中旧单的运输方案，其次取已完成出运计划的方案。
     *
     * @param invoiceId 本次重建生成的出运计划单主键
     * @param executingTransport 删除旧单前读取的执行中运输方案明细
     */
    @Transactional(rollbackFor = Exception.class)
    public void inheritInvoiceTransportForRebuild(Long invoiceId, List<BizOrderTransPlan> executingTransport) {
        log.debug("检查重建出运计划单的运输方案，invoiceId={}", invoiceId);
        // 1. 等完成状态写回后再查询已完成来源，包含在本次变更中完成的单据。
        WmsInvoiceBase invoice = wmsInvoiceMapper.selectById(invoiceId);
        if (invoice == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        List<BizOrderTransPlan> sourcePlans = executingTransport.isEmpty()
                ? baseMapper.selectInvoiceTransportForRebuild(invoice.getSaleId(), invoice.getSaleType(), invoice.getOrgId(), false)
                : executingTransport;
        if (sourcePlans.isEmpty()) {
            return;
        }

        // 2. 同类别逐行复用新单已有方案，继承完整运输明细。
        BizOrderTransPlanCard card = getTransPlanByBillId(invoiceId);
        if (card == null) {
            card = new BizOrderTransPlanCard();
            card.setBillId(invoiceId);
            card.setBillType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
            card.setBillCode(invoice.getBillCode());
            card.setIsFromSaleOrder(false);
            card.setIsSaleOrderModifiable(true);
        }
        List<BizOrderTransPlan> plans = card.getTransPlans();
        List<BizOrderTransPlan> availableTargets = new ArrayList<>(plans);
        availableTargets.sort(Comparator.comparing(BizOrderTransPlan::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        for (BizOrderTransPlan source : sourcePlans) {
            BizOrderTransPlan target = availableTargets.stream()
                    .filter(plan -> Objects.equals(plan.getTransportationModeId(), source.getTransportationModeId()))
                    .findFirst().orElse(null);
            if (target == null) {
                target = new BizOrderTransPlan();
                plans.add(target);
            } else {
                availableTargets.remove(target);
            }
            copyRebuiltInvoiceTransport(source, target);
        }
        transPlanManage(card);
        log.info("销售改量重建的出运计划单已继承运输方案，invoiceId={}，planCount={}", invoiceId, sourcePlans.size());
    }

    /**
     * 继承来源明细中已维护的业务字段，保留新单的归属和空白字段所对应的默认值。
     *
     * @param source 已选定的来源运输方案行
     * @param target 新出运计划上的运输方案行
     */
    private void copyRebuiltInvoiceTransport(BizOrderTransPlan source, BizOrderTransPlan target) {
        // 普通字段统一复制，单据身份、创建信息和包裹关系由新单管理。
        BeanUtil.copyProperties(source, target, CopyOptions.create()
                .setIgnoreProperties("id", "cardId", "tenantId", "createBy", "createName", "createTime",
                        "isEnabled", "parcelIds", "parcelIdStr", "parcelStr",
                        "transportId", "transportName", "transportEnName", "carrierId", "carrierName",
                        "settlementMethodId", "settlementMethodName", "costTypeId", "costTypeName", "currencyId", "currencyName")
                .setIgnoreNullValue(true)
                .setPropertiesFilter((field, value) -> !(value instanceof String text) || StrUtil.isNotBlank(text)));

        // 基础资料的 ID 和名称一起取自来源，避免匹配到新单默认项的名称。
        if (JHLongUtil.isNotNullOrZero(source.getTransportId()) || StrUtil.isNotBlank(source.getTransportName())
                || StrUtil.isNotBlank(source.getTransportEnName())) {
            target.setTransportId(Objects.requireNonNullElse(source.getTransportId(), 0L));
            target.setTransportName(StrUtil.blankToDefault(source.getTransportName(), ""));
            target.setTransportEnName(StrUtil.blankToDefault(source.getTransportEnName(), ""));
        }
        if (JHLongUtil.isNotNullOrZero(source.getCarrierId()) || StrUtil.isNotBlank(source.getCarrierName())) {
            target.setCarrierId(Objects.requireNonNullElse(source.getCarrierId(), 0L));
            target.setCarrierName(StrUtil.blankToDefault(source.getCarrierName(), ""));
        }
        if (JHLongUtil.isNotNullOrZero(source.getSettlementMethodId()) || StrUtil.isNotBlank(source.getSettlementMethodName())) {
            target.setSettlementMethodId(source.getSettlementMethodId());
            target.setSettlementMethodName(source.getSettlementMethodName());
        }
        if (JHLongUtil.isNotNullOrZero(source.getCostTypeId()) || StrUtil.isNotBlank(source.getCostTypeName())) {
            target.setCostTypeId(source.getCostTypeId());
            target.setCostTypeName(source.getCostTypeName());
        }
        if (JHLongUtil.isNotNullOrZero(source.getCurrencyId()) || StrUtil.isNotBlank(source.getCurrencyName())) {
            target.setCurrencyId(source.getCurrencyId());
            target.setCurrencyName(StrUtil.blankToDefault(source.getCurrencyName(), ""));
        }
    }

    /**
     * 获取销售订单名下最近一张已维护运输方案的出运计划单的运输方案卡片
     * <p>口径（GGXM-4364）：同一销售订单、非合并、非作废、已存在运输方案卡片，按单据日期倒序取第一张；
     * 用于售后服务单生成出运计划单时未维护运输方案的兜底继承。</p>
     *
     * @param saleId 销售订单id
     * @return 最近一张出运计划单的运输方案卡片，无匹配时返回 null
     */
    public BizOrderTransPlanCard getLatestInvoiceTransPlanCardBySaleId(Long saleId) {
        if (Objects.isNull(saleId)) {
            return null;
        }
        Long invoiceId = baseMapper.selectLatestTransPlanInvoiceIdBySaleId(saleId);
        if (Objects.isNull(invoiceId)) {
            return null;
        }
        return getTransPlanByBillId(invoiceId);
    }
}
