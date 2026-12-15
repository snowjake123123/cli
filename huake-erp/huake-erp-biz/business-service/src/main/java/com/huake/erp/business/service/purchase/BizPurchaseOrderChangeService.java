package com.huake.erp.business.service.purchase;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.BizPurchaseOrderChangeMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import com.huake.erp.business.entity.purchase.version.BizCostVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderBaseVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderProductVersion;
import com.huake.erp.business.enums.BizChangeTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.wms.PurchaseInTransitDispatchService;
import com.huake.erp.business.util.BeanJaversCompareUtil;
import com.huake.erp.business.util.BizOrderChangeUtil;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.JaversUtils;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizPurchaseOrderBaseVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderVersionCompareReqVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderVo;
import com.huake.erp.business.vo.req.change.BizPurchaseChangeReqVo;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseChangeVersionInfoReqVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderChangeEditVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderChangeProductReqVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderChangeReqVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderBaseChangeVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderChangeListVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderChangeRespVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderRespVo;
import com.huake.erp.business.vo.resp.purchase.BizPurchaseChangeVersionInfoVo;
import com.huake.erp.business.vo.resp.purchase.BizPurchaseChangeVersionItemInfoVo;
import com.huake.erp.business.vo.resp.purchase.BizPurchaseOrderVersionCompareRespVo;
import com.huake.erp.business.vo.resp.purchase.BizPurchaseProductVersionCompareRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.workflow.service.PcsProcessService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.javers.core.diff.Diff;
import org.javers.core.diff.changetype.ValueChange;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 采购订单变更 Service 服务类
 *
 * @author 杨海生
 * @since 2026-2-27
 */
@Slf4j
@Service
public class BizPurchaseOrderChangeService extends ServiceImpl<BizPurchaseOrderChangeMapper, BizPurchaseOrderChange> {


    /**
     * 版本对比时需要忽略的字段（按模块分组，预留机制，按需添加）
     */
    private static final Map<String, Set<String>> IGNORED_DIFF_FIELDS = Map.of(
            "orderBase", Set.of(),
            "orderTrade", Set.of(),
            "orderFinance", Set.of(),
            "orderLogistics", Set.of(),
            "orderPayments", Set.of()
    );
    @Resource
    private BizPurchaseOrderChangeMapper bizPurchaseOrderChangeMapper;
    @Resource
    private BizPurchaseOrderBaseChangeService purchaseOrderBaseChangeService;

    @Resource
    private BizPurchaseOrderBaseVersionService purchaseOrderBaseVersionService;

    @Resource
    private BizCostVersionService costVersionService;

    @Resource
    private BizCostService costService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;

    @Resource
    private BizPurchaseOrderService purchaseOrderService;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private SysUserAuthScopeService sysUserAuthScopeService;

    @Resource
    private BizPurchaseOrderBaseVersionCheckService purchaseOrderBaseVersionCheckService;

    @Resource
    private I18nConverter i18nConverter;

    @Resource
    private PcsProcessService processService;

    @Resource
    private PurchaseInTransitDispatchService purchaseInTransitDispatchService;

    // ========================= 版本对比相关 =========================

    /**
     * 查询自身的代理对象，解决 AOP 生效问题
     *
     * @return 自己
     */
    private BizPurchaseOrderChangeService getSelf() {
        return SpringUtil.getBean(getClass());
    }

    /**
     * 变更单版本对比详情
     * <p>外层并发查询两个版本的全部关联数据，然后进行差异比较</p>
     *
     * @param reqVo 请求参数（id, versionBase, versionTarget）
     * @return 两个版本的详情及差异字段Map
     */
    public BaseResult<BizPurchaseOrderVersionCompareRespVo> getVersionCompareDetail(
            BizPurchaseOrderVersionCompareReqVo reqVo) {
        Long versionBase = reqVo.getVersionBase();
        Long versionTarget = reqVo.getVersionTarget();

        // 提前获取当前线程的用户上下文，用于传递给异步子线程
        SecurityUserInfo user = SecurityUtil.getUser();

        // 并发查询两个版本的详情
        CompletableFuture<BizPurchaseOrderRespVo> baseFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return purchaseQueryService.findByVersionId(versionBase);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture<BizPurchaseOrderRespVo> targetFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return purchaseQueryService.findByVersionId(versionTarget);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });

        // 等待两个查询完成
        CompletableFuture.allOf(baseFuture, targetFuture).join();

        BizPurchaseOrderRespVo baseVersion;
        BizPurchaseOrderRespVo targetVersion;
        try {
            baseVersion = baseFuture.get();
            targetVersion = targetFuture.get();
        } catch (Exception e) {
            log.error("版本对比查询异常", e);
            throw new ServiceException(BusinessCenterErrorCode.E39542);
        }

        // 构建差异字段Map
        Map<String, Object> diffFields = buildDiffFields(baseVersion, targetVersion);

        // 组装响应
        BizPurchaseOrderVersionCompareRespVo respVo = new BizPurchaseOrderVersionCompareRespVo();
        respVo.setBaseVersion(baseVersion);
        respVo.setTargetVersion(targetVersion);
        respVo.setDiffFields(diffFields);

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 构建差异字段Map
     * <p>
     * 返回结构示例（无差异的模块为空对象 {}，前端可安全访问不会报错）：
     * <pre>
     * {
     *   "orderBase": { "supplierName": true, "orderDate": true },
     *   "orderTrade": {},
     *   "orderFinance": { "paymentClause": true },
     *   "orderLogistics": {},
     *   "orderPayments": { "0": { "amount": true, "percentage": true } }
     * }
     * </pre>
     * 前端可通过 diffFields.orderBase.supplierName 或 diffFields.orderPayments[0].amount 判断字段是否变更，
     * 无差异时返回 undefined 而非抛异常
     * </p>
     *
     * @param base   基准版本
     * @param target 目标版本
     * @return 差异字段Map（所有模块的 key 均存在）
     */
    private Map<String, Object> buildDiffFields(BizPurchaseOrderRespVo base,
                                                BizPurchaseOrderRespVo target) {
        Map<String, Object> diffFields = new LinkedHashMap<>();

        // 比较基础信息（始终返回，无差异为空对象 {}）
        diffFields.put("orderBase",
                BeanJaversCompareUtil.compareObject(base.getOrderBase(), target.getOrderBase(), IGNORED_DIFF_FIELDS.getOrDefault("orderBase", Set.of())));

        //比较费用信息（List类型）
        diffFields.put("bizCosts", BeanJaversCompareUtil.compareList(base.getBizCosts(), target.getBizCosts(),
                BizCost::new, IGNORED_DIFF_FIELDS.getOrDefault("bizCosts", Set.of())));
        // 比较交易信息
        diffFields.put("orderTrades",
                BeanJaversCompareUtil.compareObject(base.getOrderTrades(), target.getOrderTrades(), IGNORED_DIFF_FIELDS.getOrDefault("orderTrade", Set.of())));

        // 比较财务信息
        diffFields.put("orderFinance",
                BeanJaversCompareUtil.compareObject(base.getOrderFinance(), target.getOrderFinance(), IGNORED_DIFF_FIELDS.getOrDefault("orderFinance", Set.of())));

        // 比较物流信息
        diffFields.put("orderLogistics",
                BeanJaversCompareUtil.compareObject(base.getOrderLogistics(), target.getOrderLogistics(), IGNORED_DIFF_FIELDS.getOrDefault("orderLogistics", Set.of())));

        // 比较付款计划（List类型）
        diffFields.put("orderPayments", BeanJaversCompareUtil.compareList(base.getOrderPayments(), target.getOrderPayments(),
                BizPurchaseOrderPayment::new, IGNORED_DIFF_FIELDS.getOrDefault("orderPayments", Set.of())));

        return diffFields;
    }

    /**
     * 获取采购变更单
     *
     * @param id 采购变更单ID
     * @return 采购变更单
     */
    private BizPurchaseOrderChange getChangeOrder(Long id) {
        BizPurchaseOrderChange bizPurchaseOrderChange = baseMapper.selectById(id);
        if (ObjectUtil.isNull(bizPurchaseOrderChange)) {
            throw new ServiceException(BusinessCenterErrorCode.E39538);
        }
        return bizPurchaseOrderChange;
    }

    /**
     * 创建采购变更单-提交
     *
     * @param editVo 采购变更单编辑VO
     * @return 采购变更单
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_CHANGE_ORDER, operateType = BizOrderOperateTypeEnum.SUBMIT, ids = "#editVo.orderChangeBase.id")
    public BaseResult<Long> createChangeOrderBySubmit(BizPurchaseOrderChangeEditVo editVo) {
        return getSelf().createChangeOrder(editVo);
    }

    /**
     * 创建采购变更单-保存
     *
     * @param editVo 采购变更单编辑VO
     * @return 采购变更单
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_CHANGE_ORDER, operateType = BizOrderOperateTypeEnum.INSERT)
    public BaseResult<Long> createChangeOrderBySave(BizPurchaseOrderChangeEditVo editVo) {
        return getSelf().createChangeOrder(editVo);
    }

    /**
     * 创建采购变更单
     *
     * @param editVo 采购变更单编辑VO
     * @return 采购变更单
     */
    public BaseResult<Long> createChangeOrder(BizPurchaseOrderChangeEditVo editVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        BizPurchaseOrderChange orderChangeVo = editVo.getOrderChangeBase();
        BizPurchaseOrderVo purchaseOrderVo = editVo.getPurchaseOrderVo();
        BizPurchaseOrderBaseVo purchaseBaseVo = purchaseOrderVo.getPurchaseBaseVo();
        Integer nextVersion = getNextChangeOrderVersion(purchaseBaseVo.getOrderId());
        int changeCount = nextVersion - 1;
        if (changeCount > 99) {
            throw new ServiceException(BusinessCenterErrorCode.E39543);
        }
        String changeCode = String.format("%s-%02d", purchaseBaseVo.getOrderCode(), changeCount);
        BizPurchaseOrderChange purchaseOrderChange = BizPurchaseOrderChange.builder()
                .id(orderChangeVo.getId())
                .changeCode(changeCode)
                .changeTime(orderChangeVo.getChangeTime())
                .sourceOrderId(purchaseBaseVo.getOrderId())
                .sourceOrderCode(purchaseBaseVo.getOrderCode())
                .sourceOrderStatus(purchaseBaseVo.getOrderStatus())
                .orderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue())
                .sourcePreparedBy(purchaseBaseVo.getPreparedBy())
                .sourcePreparedName(purchaseBaseVo.getPreparedName())
                .flowState(PcsFlowStateEnum.NONE_COMMIT.getCode())
                .instanceId(orderChangeVo.getInstanceId())
                .changeReason(orderChangeVo.getChangeReason())
                .preparedBy(user.getUserId())
                .preparedName(user.getRealName())
                .createName(user.getRealName())
                .supplierId(purchaseBaseVo.getSupplierId())
                .supplierCode(purchaseBaseVo.getSupplierCode())
                .isInitVersion(false)
                .version(nextVersion)
                .orgId(user.getOrgId())
                .build();
        baseMapper.insert(purchaseOrderChange);
        Long originalVersionId = null;
        if (nextVersion == 2) {
            // 首次变更时，先快照原始订单状态作为 version 1
            originalVersionId = IdWorker.getId();
            BizPurchaseOrderChange firstChange = BeanUtil.copyProperties(purchaseOrderChange, BizPurchaseOrderChange.class);
            // 初始化版本，变更编码与订单编码一致
            firstChange.setChangeCode(purchaseBaseVo.getOrderCode());
            firstChange.setVersion(1);
            firstChange.setIsInitVersion(true);
            firstChange.setId(originalVersionId);
            baseMapper.insert(firstChange);
        }
        // 保存订单历史版本
        Long id = purchaseOrderChange.getId();
        Integer version = purchaseOrderChange.getVersion();
        purchaseOrderBaseVersionService.saveChangeVersion(id, version, originalVersionId, orderChangeVo.getSourceOrderId(), editVo.getPurchaseOrderVo());
        return BaseResult.ofSuccess(purchaseOrderChange.getId());
    }

    /**
     * 计算采购订单变更差异
     * <p>
     * 对比原表数据与变更后数据，算出命中的变更场景集合、新增产品、删除产品，
     * 封装为 {@link BizPurchaseChangeReqVo} 供下游直接消费。
     * </p>
     *
     * @param sourceOrderId   原采购订单ID
     * @param purchaseOrderVo 变更后的订单数据（前端传入）
     * @return 变更差异结果
     */
    private BizPurchaseChangeReqVo calculateDiff(Long sourceOrderId, BizPurchaseOrderVo purchaseOrderVo, BizPurchaseOrderBase oldBase) {
        // 1. 获取原表数据（oldBase 由调用方传入，避免重复查询）
        List<BizPurchaseOrderProduct> oldProducts = purchaseQueryService.getPurchaseOrderProducts(sourceOrderId);
        if (oldProducts == null) {
            oldProducts = new ArrayList<>();
        }

        // 2. 获取变更后数据
        BizPurchaseOrderBaseVo newBaseVo = purchaseOrderVo.getPurchaseBaseVo();
        List<BizPurchaseOrderProduct> newProducts = purchaseOrderVo.getPurchaseProductList();
        if (newProducts == null) {
            newProducts = new ArrayList<>();
        }

        Set<BizChangeTypeEnum> changeTypes = new LinkedHashSet<>();
        List<BizPurchaseOrderProduct> addedProducts = new ArrayList<>();
        List<BizPurchaseOrderProduct> deletedProducts = new ArrayList<>();

        // 3. 订单级对比：币别
        if (oldBase != null && newBaseVo != null
                && !Objects.equals(oldBase.getCurrencyId(), newBaseVo.getCurrencyId())) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_CURRENCY);
        }

        // 4. 产品列表级对比：以 skuSnapshotId 为匹配键
        Map<Long, BizPurchaseOrderProduct> oldMap = oldProducts.stream()
                .filter(p -> p.getSkuSnapshotId() != null)
                .collect(Collectors.toMap(BizPurchaseOrderProduct::getSkuSnapshotId, Function.identity(), (a, b) -> a));

        // 4.1 新增产品：skuSnapshotId 为空的新产品一定是新增的
        for (BizPurchaseOrderProduct p : newProducts) {
            if (p.getSkuSnapshotId() == null) {
                changeTypes.add(BizChangeTypeEnum.ADD_PD);
                addedProducts.add(p);
            }
        }

        Map<Long, BizPurchaseOrderProduct> newMap = newProducts.stream()
                .filter(p -> p.getSkuSnapshotId() != null)
                .collect(Collectors.toMap(BizPurchaseOrderProduct::getSkuSnapshotId, Function.identity(), (a, b) -> a));

        // 4.2 新增产品：skuSnapshotId 不为空但旧表中没有的
        for (Map.Entry<Long, BizPurchaseOrderProduct> entry : newMap.entrySet()) {
            if (!oldMap.containsKey(entry.getKey())) {
                changeTypes.add(BizChangeTypeEnum.ADD_PD);
                addedProducts.add(entry.getValue());
            }
        }

        // 4.2 删除产品 = 旧有新无
        for (Map.Entry<Long, BizPurchaseOrderProduct> entry : oldMap.entrySet()) {
            if (!newMap.containsKey(entry.getKey())) {
                changeTypes.add(BizChangeTypeEnum.DEL_PD);
                deletedProducts.add(entry.getValue());
            }
        }

        // 4.3 共有产品 → 逐字段对比
        for (Map.Entry<Long, BizPurchaseOrderProduct> entry : oldMap.entrySet()) {
            BizPurchaseOrderProduct newProduct = newMap.get(entry.getKey());
            if (newProduct == null) {
                continue;
            }
            BizPurchaseOrderProduct oldProduct = entry.getValue();
            compareProductFields(oldProduct, newProduct, changeTypes);
        }

        // 5. 组装结果
        BizPurchaseChangeReqVo reqVo = new BizPurchaseChangeReqVo();
        reqVo.setPurchaseOrderId(sourceOrderId);
        reqVo.setProducts(newProducts);
        reqVo.setChangeTypes(changeTypes.stream().map(BizChangeTypeEnum::getType).collect(Collectors.toList()));
        reqVo.setAddedProducts(addedProducts);
        reqVo.setDeletedProducts(deletedProducts);
        // 将变更后的基础信息填入
        if (oldBase != null && newBaseVo != null) {
            BizPurchaseOrderBase newBase = new BizPurchaseOrderBase();
            BeanUtils.copyProperties(oldBase, newBase);
            BeanUtils.copyProperties(newBaseVo, newBase);
            newBase.setSubmitDateRate(oldBase.getSubmitDateRate());
            newBase.setSubmitDate(oldBase.getSubmitDate());

            // 根据当前金额计算本位币金额
            newBase.setBaseCurrencyAmount(CurrencyRateConvertUtil.newRuleConvertByFixedRate(newBase.getCurrencyName(),
                    newBase.getTotalOrderAmount(), newBase.getSubmitDateRate()));
            reqVo.setPurchaseOrderBase(newBase);
        }
        return reqVo;
    }

    /**
     * 逐字段对比两个产品行，将命中的变更类型加入集合
     *
     * @param oldProduct  原产品
     * @param newProduct  变更后产品
     * @param changeTypes 变更类型集合（累积）
     */
    private void compareProductFields(BizPurchaseOrderProduct oldProduct,
                                      BizPurchaseOrderProduct newProduct,
                                      Set<BizChangeTypeEnum> changeTypes) {
        // 采购数量对比
        BigDecimal oldNum = oldProduct.getPurchaseNum() != null ? oldProduct.getPurchaseNum() : BigDecimal.ZERO;
        BigDecimal newNum = newProduct.getPurchaseNum() != null ? newProduct.getPurchaseNum() : BigDecimal.ZERO;
        int numCompare = newNum.compareTo(oldNum);
        if (numCompare > 0) {
            changeTypes.add(BizChangeTypeEnum.ADD_PD_NUM);
        } else if (numCompare < 0) {
            changeTypes.add(BizChangeTypeEnum.DEC_PD_NUM);
        }

        // 赠品数量对比
        BigDecimal oldGiveaway = oldProduct.getGiveawayNum() != null ? oldProduct.getGiveawayNum() : BigDecimal.ZERO;
        BigDecimal newGiveaway = newProduct.getGiveawayNum() != null ? newProduct.getGiveawayNum() : BigDecimal.ZERO;
        int giveawayCompare = newGiveaway.compareTo(oldGiveaway);
        if (giveawayCompare > 0) {
            changeTypes.add(BizChangeTypeEnum.ADD_GIVE_PD);
        } else if (giveawayCompare < 0) {
            changeTypes.add(BizChangeTypeEnum.DEL_GIVE_PD);
        }

        // 单价对比
        BigDecimal oldPrice = oldProduct.getUnitPrice() != null ? oldProduct.getUnitPrice() : BigDecimal.ZERO;
        BigDecimal newPrice = newProduct.getUnitPrice() != null ? newProduct.getUnitPrice() : BigDecimal.ZERO;
        if (oldPrice.compareTo(newPrice) != 0) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_PD_PRICE);
        }

        // 包装方式对比
        if (!Objects.equals(oldProduct.getPackageSnapshotId(), newProduct.getPackageSnapshotId())) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_PD_PACKAGE);
        }
    }

    /**
     * 从版本表数据计算变更差异（审批通过时使用）
     * <p>
     * 此时原表数据仍为变更前状态，版本表中存储的是变更后数据。
     * 比较两者差异后封装为 {@link BizPurchaseChangeReqVo} 供下游消费。
     * </p>
     *
     * @param orderVersionId 变更单版本ID（用于查询版本数据）
     * @param sourceOrderId  原采购订单ID
     * @return 变更差异结果
     */
    private BizPurchaseChangeReqVo calculateDiffFromVersion(Long orderVersionId, Long sourceOrderId) {
        // 1. 获取原表数据
        BizPurchaseOrderBase oldBase = purchaseOrderService.checkAndGetOrder(sourceOrderId);
        List<BizPurchaseOrderProduct> oldProducts = purchaseQueryService.getPurchaseOrderProducts(sourceOrderId);
        if (oldProducts == null) {
            oldProducts = new ArrayList<>();
        }

        // 2. 从版本表获取变更后数据
        BizPurchaseOrderBaseVersion baseVersion = purchaseOrderBaseVersionService.getVersionByChangeOrderId(orderVersionId);
        List<BizPurchaseOrderProductVersion> productVersions = purchaseOrderBaseVersionService.getProductVersionsByChangeOrderId(orderVersionId);

        // 将版本产品转为普通产品对象用于对比
        List<BizPurchaseOrderProduct> newProducts = new ArrayList<>();
        if (CollUtil.isNotEmpty(productVersions)) {
            newProducts = productVersions.stream().map(pv -> {
                BizPurchaseOrderProduct p = new BizPurchaseOrderProduct();
                BeanUtils.copyProperties(pv, p);
                p.setId(pv.getPurchasePdId());
                return p;
            }).collect(Collectors.toList());
        }

        Set<BizChangeTypeEnum> changeTypes = new LinkedHashSet<>();
        List<BizPurchaseOrderProduct> addedProducts = new ArrayList<>();
        List<BizPurchaseOrderProduct> deletedProducts = new ArrayList<>();

        // 3. 订单级对比：币别
        if (oldBase != null && baseVersion != null
                && !Objects.equals(oldBase.getCurrencyId(), baseVersion.getCurrencyId())) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_CURRENCY);
        }

        // 4. 产品列表级对比
        Map<Long, BizPurchaseOrderProduct> oldMap = oldProducts.stream()
                .filter(p -> p.getSkuSnapshotId() != null)
                .collect(Collectors.toMap(BizPurchaseOrderProduct::getSkuSnapshotId, Function.identity(), (a, b) -> a));

        // 4.1 新增产品：skuSnapshotId 为空的新产品一定是新增的
        for (BizPurchaseOrderProduct p : newProducts) {
            if (p.getSkuSnapshotId() == null) {
                changeTypes.add(BizChangeTypeEnum.ADD_PD);
                addedProducts.add(p);
            }
        }

        Map<Long, BizPurchaseOrderProduct> newMap = newProducts.stream()
                .filter(p -> p.getSkuSnapshotId() != null)
                .collect(Collectors.toMap(BizPurchaseOrderProduct::getSkuSnapshotId, Function.identity(), (a, b) -> a));

        // 4.2 新增产品：skuSnapshotId 不为空但旧表中没有的
        for (Map.Entry<Long, BizPurchaseOrderProduct> entry : newMap.entrySet()) {
            if (!oldMap.containsKey(entry.getKey())) {
                changeTypes.add(BizChangeTypeEnum.ADD_PD);
                addedProducts.add(entry.getValue());
            }
        }

        // 4.2 删除产品 = 旧有新无
        for (Map.Entry<Long, BizPurchaseOrderProduct> entry : oldMap.entrySet()) {
            if (!newMap.containsKey(entry.getKey())) {
                changeTypes.add(BizChangeTypeEnum.DEL_PD);
                deletedProducts.add(entry.getValue());
            }
        }

        // 4.3 共有产品 → 逐字段对比
        // 本次变更加赠品的产品行增量（新-旧，仅正增量）：超收直入场景在途对齐据此圈定
        // "在途调增 + 冲销在途"成对流水（TX-171），必须在版本覆盖原表之前于此处固化
        Map<Long, BigDecimal> giftIncreaseByLine = new HashMap<>();
        for (Map.Entry<Long, BizPurchaseOrderProduct> entry : oldMap.entrySet()) {
            BizPurchaseOrderProduct newProduct = newMap.get(entry.getKey());
            if (newProduct == null) {
                continue;
            }
            compareProductFields(entry.getValue(), newProduct, changeTypes);
            BigDecimal giftIncrease = ObjectUtil.defaultIfNull(newProduct.getGiveawayNum(), BigDecimal.ZERO)
                    .subtract(ObjectUtil.defaultIfNull(entry.getValue().getGiveawayNum(), BigDecimal.ZERO));
            if (giftIncrease.signum() > 0) {
                giftIncreaseByLine.put(newProduct.getId(), giftIncrease);
            }
        }

        // 费用处理 (采购变更单对于费用的处理逻辑：只要存在费用，都是删除旧的数据并添加新的数据)
        List<BizCostVersion> costVersions = costVersionService.list(
                new LambdaQueryWrapper<BizCostVersion>()
                        .eq(BizCostVersion::getVersionId, orderVersionId));
        // 对比费用是否变更
        List<BizCost> oldCosts = costService.getCostListByBillId(sourceOrderId);

        // 清空了历史费用，认为费用发生了变更
        if (CollUtil.isNotEmpty(oldCosts) && CollUtil.isEmpty(costVersions)) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_FEE);
        }
        // 更新了费用信息，则认为费用发生了变更
        if (CollUtil.isNotEmpty(costVersions)) {
            changeTypes.add(BizChangeTypeEnum.CHANGE_FEE);
        }

        // 5. 组装结果
        BizPurchaseChangeReqVo reqVo = new BizPurchaseChangeReqVo();
        reqVo.setPurchaseOrderId(sourceOrderId);
        reqVo.setProducts(newProducts);
        reqVo.setChangeTypes(changeTypes.stream().map(BizChangeTypeEnum::getType).collect(Collectors.toList()));
        reqVo.setAddedProducts(addedProducts);
        reqVo.setDeletedProducts(deletedProducts);
        reqVo.setCosts(costVersions);
        reqVo.setGiftIncreaseByLine(giftIncreaseByLine);
        // 将变更后的基础信息填入
        if (baseVersion != null) {
            BizPurchaseOrderBase newBase = new BizPurchaseOrderBase();
            BeanUtils.copyProperties(baseVersion, newBase);
            newBase.setOrderId(sourceOrderId);
            // 计算订单总金额本位币值
            if (CollUtil.isNotEmpty(reqVo.getChangeTypes()) && reqVo.getChangeTypes().stream().anyMatch(BizChangeTypeEnum.CHANGE_ORDER_AMOUNT_LIST::contains)) {
                purchaseOrderService.setBaseCurrency(CharSequenceUtil.isNotBlank(newBase.getCurrencyName()), newBase);
            }
            reqVo.setPurchaseOrderBase(newBase);
        }
        return reqVo;
    }

    /**
     * 查询采购订单所有版本列表（用于页面下拉选择）
     *
     * @param orderId 采购订单Id（即变更单的 sourceOrderId）
     * @return 版本号列表，按版本号升序排列
     */
    public BaseResult<List<Integer>> getVersionListByOrderId(Long orderId) {
        List<BizPurchaseOrderChange> changes = bizPurchaseOrderChangeMapper.selectList(
                new LambdaQueryWrapper<BizPurchaseOrderChange>()
                        .select(BizPurchaseOrderChange::getVersion)
                        .eq(BizPurchaseOrderChange::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                        .eq(BizPurchaseOrderChange::getSourceOrderId, orderId)
                        .orderByAsc(BizPurchaseOrderChange::getVersion));

        List<Integer> versions = changes.stream()
                .map(BizPurchaseOrderChange::getVersion)
                .collect(Collectors.toList());
        return BaseResult.ofSuccess(versions);
    }

    /**
     * 获取采购变更单的下一个版本号
     *
     * @param orderId 采购订单Id
     * @return 变更单版本号
     */
    private Integer getNextChangeOrderVersion(Long orderId) {
        List<BizPurchaseOrderChange> orderChanges = baseMapper.selectList(new LambdaQueryWrapper<BizPurchaseOrderChange>().eq(BizPurchaseOrderChange::getSourceOrderId, orderId));
        if (CollUtil.isEmpty(orderChanges)) {
            return 2;
        }
        Integer nextVersion = orderChanges.stream().map(BizPurchaseOrderChange::getVersion).max(Integer::compareTo).orElse(0);
        return nextVersion + 1;
    }

    /**
     * 采购订单变更前置黑名单校验
     *
     * @param purchaseId 采购订单Id
     */
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#purchaseId")
    public BaseResult<Object> beforeBlackListValidation(Long purchaseId) {
        // 1、判断是否存在已生成且未完成的变更单
        Long changeOrderCount = getUnCompletedChangeOrderCount(purchaseId);
        if (changeOrderCount > 0) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39537);
        }
        // 2、校验采购订单及下游是否满足发起变更条件
        BaseResult<Object> blackListValidation = purchaseOrderBaseChangeService.beforeBlackListValidation(purchaseId);
        if (blackListValidation != null && !blackListValidation.isSuccess()) {
            return blackListValidation;
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 采购订单变更后置黑名单校验
     *
     * @param purchaseId 采购订单Id
     * @param diffResult 变更差异结果
     */
    @OperationPermissionCheck(objClass = BizPurchaseOrderBase.class, ids = "#purchaseId")
    public BaseResult<Object> afterBlackListValidation(Long purchaseId, Boolean isSubmit, BizPurchaseChangeReqVo diffResult) {
        BaseResult<Object> blackListValidation;
        if (!isSubmit) {
            // 1、判断是否存在已生成且未完成的变更单
            blackListValidation = beforeBlackListValidation(purchaseId);
            if (blackListValidation != null && !blackListValidation.isSuccess()) {
                return blackListValidation;
            }
        }
        // 2、校验采购订单及下游是否满足变更条件
        blackListValidation = purchaseOrderBaseChangeService.afterBlackListValidation(purchaseId, diffResult);
        if (blackListValidation != null && !blackListValidation.isSuccess()) {
            return blackListValidation;
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 查询已生成且未完成的变更单数量
     *
     * @param purchaseId 采购订单Id
     * @return 变更单数量
     */
    public Long getUnCompletedChangeOrderCount(Long purchaseId) {
        LambdaQueryWrapper<BizPurchaseOrderChange> queryWrapper = new LambdaQueryWrapper<BizPurchaseOrderChange>()
                .eq(BizPurchaseOrderChange::getSourceOrderId, purchaseId)
                .eq(BizPurchaseOrderChange::getIsInitVersion, false)
                .ne(BizPurchaseOrderChange::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue());
        return baseMapper.selectCount(queryWrapper);
    }


    /**
     * 设置公共查询参数
     */
    private void setData(BizPurchaseOrderChangeReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getCurrentOrgId());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
    }

    /**
     * 分页查询变更单列表
     */
    public BaseResult<Page<BizPurchaseOrderChangeListVo>> getList(BizPurchaseOrderChangeReqVo reqVo) {
        setData(reqVo);
        Page<BizPurchaseOrderChangeListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        page = baseMapper.findList(page, reqVo);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 变更人动态漏斗（分页）
     */
    public BaseResult<Page<SysUser>> getChangePersonList(BizPurchaseOrderChangeReqVo reqVo) {
        setData(reqVo);
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        page = baseMapper.getChangePersonList(page, reqVo);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 制单人动态漏斗（分页）
     */
    public BaseResult<Page<SysUser>> getSourcePreparedByList(BizPurchaseOrderChangeReqVo reqVo) {
        setData(reqVo);
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        page = baseMapper.getSourcePreparedByList(page, reqVo);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 保存采购变更单
     *
     * @param editVo 采购变更单编辑VO
     * @return 采购变更单
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BizPurchaseOrderChange> add(BizPurchaseOrderChangeEditVo editVo, boolean lock) {
        log.info("保存采购变更单，入参：{}", JSONObject.toJSONString(editVo));
        // 校验采购订单变更黑名单
        BizPurchaseOrderChange orderChange = editVo.getOrderChangeBase();
        Long sourceOrderId = orderChange.getSourceOrderId();
        // 提前查询采购订单（整个 add 流程只查一次，后续复用）
        BizPurchaseOrderBase purchaseOrder = purchaseOrderService.checkAndGetOrder(sourceOrderId);
        // 设置变更单ID为版本ID
        long orderVersionId = IdWorker.getId();
        orderChange.setId(orderVersionId);
        BizPurchaseChangeReqVo diffResult = calculateDiff(sourceOrderId, editVo.getPurchaseOrderVo(), purchaseOrder);
        BaseResult<Object> blackListValidation = getSelf().afterBlackListValidation(sourceOrderId, false, diffResult);
        if (!blackListValidation.isSuccess()) {
            return BaseResult.ofFail(blackListValidation.getCode(), blackListValidation.getMsg());
        }
        // 获取锁 拿到锁保存 拿不到锁返回失败
        if (lock) {
            boolean tryLock = BizOrderChangeUtil.getLock(sourceOrderId);
            if (!tryLock) {
                return BaseResult.ofFail(BusinessCenterErrorCode.E39539);
            }
        }
        try {
            // 设置提交时汇率（复用已查询的 purchaseOrder）
            editVo.getPurchaseOrderVo().getPurchaseBaseVo().setSubmitDateRate(purchaseOrder.getSubmitDateRate());
            editVo.getPurchaseOrderVo().getPurchaseBaseVo().setSubmitDate(purchaseOrder.getSubmitDate());
            // 生成变更单及版本数据
            BaseResult<Long> createResult;
            if (lock) {
                createResult = getSelf().createChangeOrderBySave(editVo);
            } else {
                createResult = getSelf().createChangeOrderBySubmit(editVo);
            }
            if (!createResult.isSuccess()) {
                return BaseResult.ofFail(createResult.getCode(), createResult.getMsg());
            }
            BizPurchaseOrderChange changeOrder = getChangeOrder(createResult.getData());
            // 冻结下游
            purchaseOrderBaseChangeService.freezeDownstream(sourceOrderId);
            return BaseResult.ofSuccess(changeOrder);
        } finally {
            // 释放锁
            if (lock) {
                BizOrderChangeUtil.releaseLock(sourceOrderId);
            }
        }
    }


    /**
     * 提交采购变更单
     *
     * @param editVo 采购变更单编辑VO
     * @return 采购变更单
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizPurchaseOrderChange.class, currentPeopleFields = {}, ids = "#editVo.orderChangeBase.id")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_CHANGE_ORDER, operateType = BizOrderOperateTypeEnum.SUBMIT, ids = "#editVo.orderChangeBase.id")
    public BaseResult<BizPurchaseOrderChange> submit(BizPurchaseOrderChangeEditVo editVo) {
        log.info("提交采购变更单，入参：{}", JSONObject.toJSONString(editVo));
        BizPurchaseOrderChange purchaseOrderChange = editVo.getOrderChangeBase();
        BizPurchaseOrderVo purchaseOrderVo = editVo.getPurchaseOrderVo();
        Long sourceOrderId = purchaseOrderVo.getPurchaseBaseVo().getOrderId();
        Long orderChangeId = purchaseOrderChange.getId();

        // 校验订单金额不能小于0
        BigDecimal totalOrderAmount = purchaseOrderVo.getPurchaseBaseVo().getTotalOrderAmount();
        if (totalOrderAmount != null && totalOrderAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
        }

        // 获取锁 拿到锁保存 拿不到锁返回失败
        boolean tryLock = BizOrderChangeUtil.getLock(sourceOrderId);
        if (!tryLock) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39539);
        }
        try {
            // 判断是否是直接提交
            if (BizCommonCheckUtils.isNewOrder(orderChangeId)) {
                // 先保存
                BaseResult<BizPurchaseOrderChange> baseResult = getSelf().add(editVo, false);
                if (!baseResult.isSuccess()) {
                    return baseResult;
                }
                purchaseOrderChange = baseResult.getData();
            } else {
                // 提交这里要么保存时直接提交，要么在页面触发更新完毕后提交，所以这里不需要处理历史版本数据
                Long instanceId = purchaseOrderChange.getInstanceId();
                purchaseOrderChange = getChangeOrder(orderChangeId);
                purchaseOrderChange.setInstanceId(instanceId);
                BizPurchaseChangeReqVo diffResult = calculateDiffFromVersion(orderChangeId, sourceOrderId);
                BaseResult<Object> blackListValidation = getSelf().afterBlackListValidation(sourceOrderId, true, diffResult);
                if (!blackListValidation.isSuccess()) {
                    return BaseResult.ofFail(blackListValidation.getCode(), blackListValidation.getMsg());
                }
                // 计算并更新本位币相关字段
                purchaseOrderBaseVersionService.calcAndUpdateBaseCurrentAmount(purchaseOrderVo, orderChangeId);
            }
            // 设置变更单状态为执行中
            purchaseOrderChange.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
            // 设置变更单状态为执行中
            purchaseOrderChange.setFlowState(PcsFlowStateEnum.PENDING.getCode());
            // 设置提交时间
            purchaseOrderChange.setSubmitTime(new Date());
            baseMapper.updateById(purchaseOrderChange);
            // 处理审批流
            processOperation.createProcess(getPcsSubmitParam(purchaseOrderChange))
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedOrderChange)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectedOrderChange)
                    .setStateColumn(BizPurchaseOrderChange::getFlowState)
                    .start();
            return BaseResult.ofSuccess();
        } finally {
            // 释放锁
            BizOrderChangeUtil.releaseLock(sourceOrderId);
        }
    }

    /**
     * 采购变更单-审批拒绝
     * <p>
     * 1. 校验变更单是否存在
     * 2. 加 Redis 分布式锁，防止并发
     * 3. 回滚单据状态为未完成，审批状态为审核驳回
     * 4. 清空提交时间
     * 5. 推送驳回消息通知变更发起人
     * </p>
     *
     * @param formId 采购变更单ID
     * @return 审批事件结果
     */
    public PcsBizEventResult rejectedOrderChange(Long formId) {
        // 校验变更单是否存在
        BizPurchaseOrderChange changeOrder = getChangeOrder(formId);
        if (!BizOrderChangeUtil.getApprovalLock(formId)) {
            return PcsBizEventResult.fail(BusinessCenterErrorCode.E39539);
        }
        try {
            // 1. 更新变更单状态为已驳回、审核驳回
            LambdaUpdateWrapper<BizPurchaseOrderChange> updateWrapper = new LambdaUpdateWrapper<BizPurchaseOrderChange>()
                    .set(BizPurchaseOrderChange::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                    .set(BizPurchaseOrderChange::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(BizPurchaseOrderChange::getSubmitTime, null)
                    .set(BizPurchaseOrderChange::getUpdateTime, new Date())
                    .eq(BizPurchaseOrderChange::getId, formId);
            update(updateWrapper);
            // 2、推送驳回消息通知变更发起人
//            pushChangeRejectMsg(changeOrder);
            return PcsBizEventResult.success();
        } finally {
            BizOrderChangeUtil.releaseApprovalLock(formId);
        }
    }

    /**
     * 采购变更单-审批通过
     * <p>
     * 1. 校验变更单是否存在
     * 2. 加 Redis 分布式锁，防止并发
     * 3. 更新变更单状态为已完成，审批状态为审核通过
     * 4. 将版本数据覆盖更新至原采购订单及子表
     * 5. 解冻下游订单
     * 6. 推送消息通知变更发起人
     * </p>
     *
     * @param formId 采购变更单ID
     * @return 审批事件结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedOrderChange(Long formId) {
        BizPurchaseOrderChange changeOrder = getChangeOrder(formId);
        if (!BizOrderChangeUtil.getApprovalLock(formId)) {
            return PcsBizEventResult.fail(BusinessCenterErrorCode.E39539);
        }
        try {
            // 1. 更新变更单状态为已完成、审核通过
            updateChangeOrder(formId, changeOrder);

            // 2. 计算变更差异（在覆盖原表之前，原表数据仍为变更前状态）
            Long sourceOrderId = changeOrder.getSourceOrderId();
            BizPurchaseChangeReqVo diffResult = calculateDiffFromVersion(changeOrder.getId(), sourceOrderId);

            // 3. 解冻采购订单及下游订单
            purchaseOrderBaseChangeService.unfreezeDownstream(sourceOrderId, changeOrder.getSourceOrderStatus());

            // 4. 将变更差异通知下游订单
            BizOrderChangeParamVo param = BizOrderChangeParamVo.convertByPurchase(changeOrder, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
            List<MessagePushParamVo> pushList = purchaseOrderBaseChangeService.applyChangeToDownstream(sourceOrderId, param, diffResult);

            // 5. 将变更版本数据覆盖至原采购订单及子表
            purchaseOrderBaseVersionService.applyVersionToOrder(changeOrder.getId(), sourceOrderId);

            // 6. 按采购单当前数量对齐 WMS 在途库存（加量增/减量释/新行形成/删行归零），
            //    事务提交后由 Saga 可靠派发，避免变更后入库确认冲减在途不足被 51010 拒绝；
            //    超收直入场景按本次赠品增量圈定"在途调增+冲销在途"成对流水（TX-171）
            purchaseInTransitDispatchService.dispatchChangeTransitAdjust(sourceOrderId, changeOrder,
                    diffResult.getGiftIncreaseByLine());

            // 7. 推送变更通过消息给发起人
            pushChangeApproveMsg(changeOrder, pushList);
            return PcsBizEventResult.success();
        } finally {
            BizOrderChangeUtil.releaseApprovalLock(formId);
        }
    }

    /**
     * 更新采购变更单状态为已完成、审核通过
     *
     * @param formId      采购变更单ID
     * @param changeOrder 变更单实体
     */
    private void updateChangeOrder(Long formId, BizPurchaseOrderChange changeOrder) {
        // 1. 更新变更单状态为已完成、审核通过
        LambdaUpdateWrapper<BizPurchaseOrderChange> updateWrapper = new LambdaUpdateWrapper<BizPurchaseOrderChange>()
                .set(BizPurchaseOrderChange::getFlowState, PcsFlowStateEnum.AGREED.getCode())
                .set(BizPurchaseOrderChange::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(BizPurchaseOrderChange::getUpdateTime, new Date())
                .eq(BizPurchaseOrderChange::getId, formId);
        update(updateWrapper);

        // 如果是第一次变更（version==2），同时将 V1 初始版本变更单状态变更为已完成
        if (Integer.valueOf(2).equals(changeOrder.getVersion())) {
            LambdaUpdateWrapper<BizPurchaseOrderChange> v1UpdateWrapper = new LambdaUpdateWrapper<BizPurchaseOrderChange>()
                    .set(BizPurchaseOrderChange::getFlowState, PcsFlowStateEnum.AGREED.getCode())
                    .set(BizPurchaseOrderChange::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                    .set(BizPurchaseOrderChange::getUpdateTime, new Date())
                    .eq(BizPurchaseOrderChange::getSourceOrderId, changeOrder.getSourceOrderId())
                    .eq(BizPurchaseOrderChange::getIsInitVersion, true);
            update(v1UpdateWrapper);
        }
    }

    /**
     * 推送变更审批通过消息给变更发起人
     * <p>
     * 消息示例：【变更通过】您发起的采购订单 PO-250912-003 变更流程已通过，订单已变更，请知悉！
     * </p>
     *
     * @param changeOrder 变更单
     * @param pushList    变更通知列表
     */
    private void pushChangeApproveMsg(BizPurchaseOrderChange changeOrder, List<MessagePushParamVo> pushList) {
//        Set<Long> userIds = Sets.newHashSet(changeOrder.getSourcePreparedBy(), changeOrder.getPreparedBy());
//        MessageBodyParam bodyParam = new MessageBodyParam();
//        Locale locale = UserLocaleContextHolder.getLocale();
//        bodyParam.setContentParams(new Object[]{i18nConverter.convertConstant(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), locale), changeOrder.getSourceOrderCode()});
//        MessagePushParam pushParam = new MessagePushParam(userIds);
//        pushParam.setBodyParam(bodyParam);
//        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(
//                changeOrder.getSourceOrderId(),
//                BizSourceBillTypeEnum.PURCHASE_ORDER,
//                changeOrder.getSourceOrderCode(),
//                changeOrder.getSourcePreparedBy()));
//        MessagePushUtil.syncPushMessage(MessageKeyEnum.ORDER_CHANGE_APPROVE_MSG, pushParam);

        if (CollUtil.isNotEmpty(pushList)) {
            for (MessagePushParamVo messagePushParamVo : pushList) {
                MessagePushUtil.syncPushMessage(messagePushParamVo.getMessageKeyEnum(), messagePushParamVo.getPushParam());
            }
        }
    }

    /**
     * 推送变更审批驳回消息给变更发起人
     * <p>
     * 消息示例：【变更驳回】您发起的采购订单 PO-250912-003 变更审批被张三驳回，理由: xxx，请知悉！
     * </p>
     *
     * @param changeOrder 变更单
     */
    private void pushChangeRejectMsg(BizPurchaseOrderChange changeOrder) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String rejectName = user.getOriginalUser().getRealName();
        List<Long> userIds = Lists.newArrayList(changeOrder.getPreparedBy());
        // 1. 查询当前审批节点的审批意见
        String comment = processService.getCurrentComment(changeOrder.getId(), user.getUserId(), PcsApproveResultEnum.REJECTED);
        Locale locale = UserLocaleContextHolder.getLocale();
        MessageBodyParam bodyParam = new MessageBodyParam();
        bodyParam.setContentParams(new Object[]{i18nConverter.convertConstant(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), locale), changeOrder.getSourceOrderCode(), rejectName, comment});
        MessagePushParam pushParam = new MessagePushParam(userIds);
        pushParam.setBodyParam(bodyParam);
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(
                changeOrder.getSourceOrderId(),
                BizSourceBillTypeEnum.PURCHASE_ORDER,
                changeOrder.getSourceOrderCode(),
                changeOrder.getSourcePreparedBy()));
        MessagePushUtil.syncPushMessage(MessageKeyEnum.ORDER_CHANGE_REJECT_MSG, pushParam);
    }

    /**
     * 发起流程参数设置
     *
     * @param purchaseOrderChange 采购变更单
     * @return 流程参数
     */
    private PcsSubmitParam getPcsSubmitParam(BizPurchaseOrderChange purchaseOrderChange) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(purchaseOrderChange.getInstanceId());
        param.setFormId(purchaseOrderChange.getId());
        param.setFormCode(purchaseOrderChange.getChangeCode());
        param.setPreparedBy(purchaseOrderChange.getPreparedBy());
        param.setPreparedName(purchaseOrderChange.getPreparedName());
        param.setBillDate(purchaseOrderChange.getCreateTime());
        param.setBillType(BizSourceBillTypeEnum.PURCHASE_CHANGE_ORDER.getValue());
        param.setBizFormData(purchaseOrderChange);
        return param;
    }


    /**
     * 采购变更单-取消提交
     *
     * @param id 采购变更单ID
     * @return 采购变更单
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizPurchaseOrderChange.class, currentPeopleFields = {}, ids = "#id")
    public BaseResult<Object> cancelSubmit(Long id) {
        BizPurchaseOrderChange changeOrder = getChangeOrder(id);
        if (!Objects.equals(changeOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())
                || !Objects.equals(changeOrder.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }

        BaseResult<Object> cancel = processOperation.cancel(id);
        if (!cancel.isSuccess()) {
            return cancel;
        }

        LambdaUpdateWrapper<BizPurchaseOrderChange> updateWrapper = new LambdaUpdateWrapper<BizPurchaseOrderChange>()
                .set(BizPurchaseOrderChange::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(BizPurchaseOrderChange::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizPurchaseOrderChange::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .set(BizPurchaseOrderChange::getSubmitTime, null)
                .set(BizPurchaseOrderChange::getUpdateTime, new Date())
                .eq(BizPurchaseOrderChange::getId, id);
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 采购变更单-删除
     *
     * @param idList 采购变更单ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BizPurchaseOrderChange> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNSELECTED_DATA);
        }
        for (Long id : idList) {
            getSelf().delete(id, 1);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 采购变更单-删除
     *
     * @param id 采购变更单ID
     * @return 采购变更单
     */
    @OperationPermissionCheck(objClass = BizPurchaseOrderChange.class, currentPeopleFields = {}, ids = "#id")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_CHANGE_ORDER, operateType = BizOrderOperateTypeEnum.DELETE, ids = "#id")
    public BaseResult<BizPurchaseOrderChange> delete(Long id, Integer deleteType) {
        BizPurchaseOrderChange changeOrder = getChangeOrder(id);
        // deleteType 1:删除 2:撤回变更
        if (deleteType == 1) {
            // 只允许删除未完成的变更单
            if (!Objects.equals(changeOrder.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.DOCUMENT_STATUS_NOT_UNFINISHED_CANNOT_BE_DELETED);
            }
            // 审核中或已通过的不能删除
            if (Objects.equals(changeOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())
                    || Objects.equals(changeOrder.getFlowState(), PcsFlowStateEnum.AGREED.getCode())) {
                throw new ServiceException(BusinessCenterErrorCode.DOCUMENT_STATUS_NOT_UNSUBMIT_AND_REJECTED_CANNOT_BE_DELETED);
            }
        } else {
            // 变更单撤回变更校验
            if (!Objects.equals(changeOrder.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.E39547);
            }
            // 审核中或已通过的不能撤回变更
            if (Objects.equals(changeOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())
                    || Objects.equals(changeOrder.getFlowState(), PcsFlowStateEnum.AGREED.getCode())) {
                throw new ServiceException(BusinessCenterErrorCode.E39547);
            }
        }
        // 解冻采购订单及下游
        purchaseOrderBaseChangeService.unfreezeDownstream(changeOrder.getSourceOrderId(), changeOrder.getSourceOrderStatus());
        // 删除变更单关联的版本数据
        purchaseOrderBaseVersionService.deleteVersionData(changeOrder.getId());
        // 如果是首次变更（version=2），一并删除 V1 快照记录和版本数据
        if (Objects.equals(changeOrder.getVersion(), 2)) {
            BizPurchaseOrderChange v1 = getOne(new LambdaQueryWrapper<BizPurchaseOrderChange>()
                    .eq(BizPurchaseOrderChange::getSourceOrderId, changeOrder.getSourceOrderId())
                    .eq(BizPurchaseOrderChange::getIsInitVersion, true));
            if (v1 != null) {
                purchaseOrderBaseVersionService.deleteVersionData(v1.getId());
                baseMapper.physicalDeleteById(v1.getId());
            }
        }
        // 物理删除变更单
        baseMapper.physicalDeleteById(id);
        // 删除变更单相关消息
        MessagePushUtil.deleteMessageByBillIdsAndBillType(Lists.newArrayList(id), BizSourceBillTypeEnum.PURCHASE_CHANGE_ORDER.getValue());

        return BaseResult.ofSuccess();
    }

    /**
     * 变更单版本对比产品列表（分页 + SKU 对比）
     * <p>
     * base 和 target 各自独立分页，按 skuPdCode 降序排列。
     * 对当前页中的每个产品，通过 skuPdCode 与对方版本的全量产品进行对比：
     * - SKU 不存在于对方版本 → 该产品所有字段标记为差异
     * - SKU 存在于对方版本 → 仅将值不同的字段标记为差异
     * </p>
     *
     * @param reqVo 请求参数（versionBase, versionTarget, 分页参数）
     * @return 两个版本的产品分页列表及各自差异字段
     */
    public BaseResult<BizPurchaseProductVersionCompareRespVo> getVersionCompareProducts(
            BizPurchaseOrderVersionCompareReqVo reqVo) {
        Long versionBase = reqVo.getVersionBase();
        Long versionTarget = reqVo.getVersionTarget();

        // 构建各自的分页参数
        Page<BizPurchaseOrderProductVersion> basePage = new Page<>(reqVo.getPageNumBase(), reqVo.getPageSizeBase());
        Page<BizPurchaseOrderProductVersion> targetPage = new Page<>(reqVo.getPageNumTarget(), reqVo.getPageSizeTarget());

        // 提前获取当前线程的用户上下文，用于传递给异步子线程
        SecurityUserInfo user = SecurityUtil.getUser();

        // 并发查询：分页数据 + 对方版本的全量产品（用于对比）
        CompletableFuture<Page<BizPurchaseOrderProduct>> basePageFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return purchaseQueryService.findProductsByVersionId(versionBase, basePage);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture<Page<BizPurchaseOrderProduct>> targetPageFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return purchaseQueryService.findProductsByVersionId(versionTarget, targetPage);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture<List<BizPurchaseOrderProduct>> baseAllFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return purchaseQueryService.findAllProductsByVersionId(versionBase);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
        CompletableFuture<List<BizPurchaseOrderProduct>> targetAllFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return purchaseQueryService.findAllProductsByVersionId(versionTarget);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });

        CompletableFuture.allOf(basePageFuture, targetPageFuture, baseAllFuture, targetAllFuture).join();

        Page<BizPurchaseOrderProduct> baseProducts;
        Page<BizPurchaseOrderProduct> targetProducts;
        List<BizPurchaseOrderProduct> baseAll;
        List<BizPurchaseOrderProduct> targetAll;
        try {
            baseProducts = basePageFuture.get();
            targetProducts = targetPageFuture.get();
            baseAll = baseAllFuture.get();
            targetAll = targetAllFuture.get();
        } catch (Exception e) {
            log.error("版本对比产品查询异常", e);
            throw new ServiceException(BusinessCenterErrorCode.E39542);
        }

        // 构建 skuPdCode → Product Map（O(1) 查找）
        Map<String, BizPurchaseOrderProduct> targetSkuMap = buildSkuMap(targetAll);
        Map<String, BizPurchaseOrderProduct> baseSkuMap = buildSkuMap(baseAll);

        // 对比当前页产品与对方版本全量产品的差异
        Map<Long, Map<String, Boolean>> baseDiffFields = buildProductDiffFields(baseProducts.getRecords(), targetSkuMap);
        Map<Long, Map<String, Boolean>> targetDiffFields = buildProductDiffFields(targetProducts.getRecords(), baseSkuMap);

        // 组装响应
        BizPurchaseProductVersionCompareRespVo respVo = new BizPurchaseProductVersionCompareRespVo();
        respVo.setBaseProducts(baseProducts);
        respVo.setTargetProducts(targetProducts);
        respVo.setBaseDiffFields(baseDiffFields);
        respVo.setTargetDiffFields(targetDiffFields);

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 构建 skuPdCode → Product Map
     */
    private Map<String, BizPurchaseOrderProduct> buildSkuMap(List<BizPurchaseOrderProduct> products) {
        Map<String, BizPurchaseOrderProduct> skuMap = new HashMap<>(products.size());
        for (BizPurchaseOrderProduct product : products) {
            if (product.getSkuPdCode() != null) {
                skuMap.put(product.getSkuPdCode(), product);
            }
        }
        return skuMap;
    }

    /**
     * 对当前页产品列表，逐一与对方版本的 SKU Map 进行字段对比
     * <ul>
     *   <li>SKU 在对方不存在 → 所有字段标记差异</li>
     *   <li>SKU 在对方存在 → 仅值不同的字段标记差异</li>
     * </ul>
     */
    private Map<Long, Map<String, Boolean>> buildProductDiffFields(List<BizPurchaseOrderProduct> currentPageProducts,
                                                                   Map<String, BizPurchaseOrderProduct> oppositeSkuMap) {
        // 需要对比的业务字段
        Set<String> compareFields = Set.of(
                "skuPdCode", "pdMainPath", "pdCnName", "pdCnModel",
                "specsCnName", "replenishSpecs", "meterUnitName",
                "unitPrice", "orderPrice", "currencyName",
                "manufacturerNo", "deliveryCycle", "saleNum",
                "remark", "packageModes", "packageCount", "packageUnit",
                "purchaseNum", "packageNum"
        );

        Map<Long, Map<String, Boolean>> diffMap = new HashMap<>(currentPageProducts.size());
        for (BizPurchaseOrderProduct current : currentPageProducts) {
            String skuCode = current.getSkuPdCode();
            BizPurchaseOrderProduct opposite = (skuCode != null) ? oppositeSkuMap.get(skuCode) : null;

            Map<String, Boolean> diffFields = new HashMap<>();
            if (opposite == null) {
                // SKU 在对方版本不存在，所有字段都是差异
                for (String field : compareFields) {
                    diffFields.put(field, true);
                }
            } else {
                // SKU 存在，使用 Javers 逐字段比对
                Diff diff = JaversUtils.compare(opposite, current);
                for (ValueChange change : diff.getChangesByType(ValueChange.class)) {
                    String fieldName = change.getPropertyName();
                    if (compareFields.contains(fieldName)) {
                        diffFields.put(fieldName, true);
                    }
                }
            }

            if (!diffFields.isEmpty()) {
                diffMap.put(current.getId(), diffFields);
            }
        }
        return diffMap;
    }

    /**
     * 查询变更单详情
     * <p>
     * 1. 查询变更单基本信息
     * 2. 通过变更单ID（即versionId）查询版本表中的订单详情
     * 3. 查询版本关联信息（费用/交易/财务/付款计划/物流）
     * 4. 查询版本全量产品信息（含图片和标签）
     * 5. 填充公共详情（附件/客户ID/子单/用户名称/标签）
     * 6. 设置权限：采购订单的制单人及上级、变更单变更人及上级 → 可编辑，否则只读
     * </p>
     *
     * @param id 变更单ID
     * @return 变更单详情
     */
    public BaseResult<BizPurchaseOrderChangeRespVo> findById(Long id) {
        // 1. 查询变更单基础信息
        BizPurchaseOrderChange changeOrder = getChangeOrder(id);
        // 变更单属于其它组织时按无数据处理，避免用其它组织的单号查看变更单
        if (!Objects.equals(changeOrder.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.E39538);
        }

        // 2. 通过变更单ID（即 versionId）查询版本基础信息
        BizPurchaseOrderRespVo orderRespVo = purchaseQueryService.findByVersionId(id);

        // 3. 构建变更单响应对象
        BizPurchaseOrderChangeRespVo respVo = new BizPurchaseOrderChangeRespVo();
        BeanUtils.copyProperties(orderRespVo, respVo);

        // 4. 查询版本全量产品信息（含产品图片和标签）
        List<BizPurchaseOrderProduct> orderProducts =
                purchaseQueryService.findAllProductsByVersionIdWithDetails(id);
        respVo.setOrderProducts(orderProducts);

        // 5. 设置变更单特有信息
        BizPurchaseOrderBaseChangeVo changeBaseVo = new BizPurchaseOrderBaseChangeVo();
        changeBaseVo.setId(changeOrder.getId());
        changeBaseVo.setChangeCode(changeOrder.getChangeCode());
        changeBaseVo.setChangeTime(changeOrder.getChangeTime());
        changeBaseVo.setOrderStatus(changeOrder.getOrderStatus());
        changeBaseVo.setFlowState(changeOrder.getFlowState());
        changeBaseVo.setChangeReason(changeOrder.getChangeReason());
        changeBaseVo.setPreparedBy(changeOrder.getPreparedBy());
        changeBaseVo.setPreparedName(changeOrder.getPreparedName());
        changeBaseVo.setSourcePreparedBy(changeOrder.getSourcePreparedBy());

        boolean hasEditPermission = isHasEditPermission(changeOrder);
        changeBaseVo.setOperatePermission(hasEditPermission);

        respVo.setOrderChangeBase(changeBaseVo);
        return BaseResult.ofSuccess(respVo);
    }

    private boolean isHasEditPermission(BizPurchaseOrderChange changeOrder) {
        // 6. 设置操作权限：只有原制单人及上级、变更人及上级可编辑，否则只读
        SimpleUserInfo currentUser = SecurityUtil.getSimpleUser();
        Long currentUserId = currentUser.getUserId();
        boolean hasEditPermission;
        if (Objects.equals(currentUserId, changeOrder.getSourcePreparedBy())
                || Objects.equals(currentUserId, changeOrder.getPreparedBy())) {
            // 本人是原制单人或变更人
            hasEditPermission = true;
        } else {
            // 判断当前用户是否为原制单人或变更人的上级（直属主管主管）
            Set<Long> subordinateIds = sysUserAuthScopeService.getScopeAsDirectionLeaderWithSub(
                    currentUser.getOrgId(), currentUserId);
            hasEditPermission = (changeOrder.getSourcePreparedBy() != null
                    && subordinateIds.contains(changeOrder.getSourcePreparedBy()))
                    || (changeOrder.getPreparedBy() != null
                    && subordinateIds.contains(changeOrder.getPreparedBy()));
        }
        return hasEditPermission;
    }

    public boolean hasPermission(Long changeId) {
        BizPurchaseOrderChange changeOrder = getChangeOrder(changeId);
        return isHasEditPermission(changeOrder);
    }

    /**
     * 变更单产品分页查询
     * <p>
     * 通过变更单ID（即 versionId）查询版本产品列表，含产品图片和标签
     * </p>
     *
     * @param reqVo 分页查询请求参数（包含 changeId、pageNum、pageSize）
     * @return 产品分页列表
     */
    public BaseResult<Page<BizPurchaseOrderProduct>> findProductsByChangeId(BizPurchaseOrderChangeProductReqVo reqVo) {
        Long changeId = reqVo.getId();
        // 校验变更单是否存在
        getChangeOrder(changeId);
        // 变更单ID即为版本表的versionId，复用版本产品分页查询
        Page<BizPurchaseOrderProductVersion> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<BizPurchaseOrderProduct> products = purchaseQueryService.findProductsByVersionId(changeId, page);
        return BaseResult.ofSuccess(products);
    }

    /**
     * 查询版本信息
     *
     * @param reqVo 版本比对请求参数
     * @return 版本信息结果
     */
    /**
     * 查询版本信息
     *
     * @param reqVo 版本比对请求参数
     * @return 版本信息结果
     */
    public BaseResult<BizPurchaseChangeVersionInfoVo> getVersionInfo(BizPurchaseChangeVersionInfoReqVo reqVo) {
        Long orderId = reqVo.getOrderId();
        Long changeId = reqVo.getChangeId();
        String reqVersionBase = reqVo.getVersionBase();
        String reqVersionTarget = reqVo.getVersionTarget();

        // 用于返回结果的变量
        String versionBase = null;
        String versionTarget = null;
        List<BizPurchaseOrderChange> changes = new ArrayList<>();

        if (changeId != null) {
            // 是给订单变更的（只有一个入参 changeId）
            BizPurchaseOrderChange currentChange = bizPurchaseOrderChangeMapper.selectById(changeId);
            if (currentChange == null) {
                throw new ServiceException(BusinessCenterErrorCode.E39538);
            }
            orderId = currentChange.getSourceOrderId();

            // 查询该订单所有的历史变更版本，按版本号升序
            changes = bizPurchaseOrderChangeMapper.selectList(
                    new LambdaQueryWrapper<BizPurchaseOrderChange>()
                            .eq(BizPurchaseOrderChange::getSourceOrderId, orderId)
                            .orderByAsc(BizPurchaseOrderChange::getVersion));

            versionTarget = String.valueOf(currentChange.getVersion());
            // versionBase 为 versionTarget 的前一个版本
            for (int i = 0; i < changes.size(); i++) {
                if (changes.get(i).getId().equals(currentChange.getId())) {
                    if (i > 0) {
                        versionBase = String.valueOf(changes.get(i - 1).getVersion());
                    } else {
                        versionBase = String.valueOf(currentChange.getVersion()); // 如果是第一个变更，基准版本等于当前版本
                    }
                    break;
                }
            }
            if (versionBase == null) {
                versionBase = versionTarget;
            }
        } else if (orderId != null) {
            // 是给采购订单的 (此时 reqVersionTarget 不可能为空)
            changes = bizPurchaseOrderChangeMapper.selectList(
                    new LambdaQueryWrapper<BizPurchaseOrderChange>()
                            .eq(BizPurchaseOrderChange::getSourceOrderId, orderId)
                            .eq(BizPurchaseOrderChange::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                            .orderByAsc(BizPurchaseOrderChange::getVersion));

            versionTarget = reqVersionTarget;
            if (CharSequenceUtil.isNotBlank(reqVersionBase)) {
                versionBase = reqVersionBase;
            } else {
                versionBase = versionTarget; // 默认基准为目标版本
                for (int i = 0; i < changes.size(); i++) {
                    if (String.valueOf(changes.get(i).getVersion()).equals(versionTarget)) {
                        if (i > 0) {
                            versionBase = String.valueOf(changes.get(i - 1).getVersion());
                        }
                        break;
                    }
                }
            }
        }

        BizPurchaseChangeVersionInfoVo result = new BizPurchaseChangeVersionInfoVo();
        result.setVersionBase(versionBase);
        result.setVersionTarget(versionTarget);

        List<BizPurchaseChangeVersionItemInfoVo> items = new ArrayList<>();

        if (CollUtil.isNotEmpty(changes)) {
            for (BizPurchaseOrderChange v : changes) {
                BizPurchaseChangeVersionItemInfoVo item = new BizPurchaseChangeVersionItemInfoVo();
                item.setVersion("V" + v.getVersion());
                item.setChangeId(v.getId());

                String changeDateStr = "";
                if (v.getUpdateTime() != null) {
                    changeDateStr = DateUtil.format(v.getUpdateTime(), DatePattern.NORM_DATE_PATTERN);
                } else if (v.getCreateTime() != null) {
                    changeDateStr = DateUtil.format(v.getCreateTime(), DatePattern.NORM_DATE_PATTERN);
                }
                item.setChangeDate(changeDateStr);
                items.add(item);

                if (String.valueOf(v.getVersion()).equals(versionBase)) {
                    result.setBaseChangeDate(changeDateStr);
                }
                if (String.valueOf(v.getVersion()).equals(versionTarget)) {
                    result.setTargetChangeDate(changeDateStr);
                }
            }
        }
        result.setVersionItems(items);

        return BaseResult.ofSuccess(result);
    }

    /**
     * 根据订单id和版本查询id
     *
     * @param orderId 订单id
     * @param version 版本
     * @return id
     */
    public Long getId(Long orderId, Long version) {
        BizPurchaseOrderChange bizPurchaseOrderChange = baseMapper.selectOne(
                new LambdaQueryWrapper<BizPurchaseOrderChange>().select(BizPurchaseOrderChange::getId).eq(BizPurchaseOrderChange::getSourceOrderId, orderId).eq(BizPurchaseOrderChange::getVersion,
                        version));
        if (bizPurchaseOrderChange == null) {
            return null;
        }
        return bizPurchaseOrderChange.getId();
    }

    /**
     * 获取最大版本的变更单
     *
     * @param orderId 订单id
     * @return 变更单
     */
    public BizPurchaseOrderChange getMaxVersionChangeOrder(Long orderId) {
        List<BizPurchaseOrderChange> list = baseMapper.selectList(
                new LambdaQueryWrapper<BizPurchaseOrderChange>()
                        .select(BizPurchaseOrderChange::getId)
                        .eq(BizPurchaseOrderChange::getSourceOrderId, orderId)
                        .orderByDesc(BizPurchaseOrderChange::getVersion));
        if (CollUtil.isEmpty(list)) {
            return null;
        }
        return list.get(0);
    }

    /**
     * 部分修改
     *
     * @param partialVo 修改参数
     * @return 修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> edit(EditPartialVo partialVo) {
        purchaseOrderBaseVersionCheckService.checkPurchaseOrderChange(getById(partialVo.getId()));
        UpdateWrapper<BizPurchaseOrderChange> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizPurchaseOrderChange.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 撤回采购变更单
     *
     * @param purchaseId 采购单ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> revokeSubmit(Long purchaseId) {
        BizPurchaseOrderChange maxVersionChangeOrder = getMaxVersionChangeOrder(purchaseId);
        if (maxVersionChangeOrder == null) {
            throw new ServiceException(BusinessCenterErrorCode.E39538);
        }
        getSelf().delete(maxVersionChangeOrder.getId(), 2);
        return BaseResult.ofSuccess();
    }
}
