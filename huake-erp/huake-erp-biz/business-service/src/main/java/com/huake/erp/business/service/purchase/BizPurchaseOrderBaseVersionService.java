package com.huake.erp.business.service.purchase;

import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.purchase.BizPurchaseOrderBaseVersionMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import com.huake.erp.business.entity.BizPurchaseOrderLogistics;
import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.entity.purchase.version.BizCostVersion;
import com.huake.erp.business.entity.purchase.version.BizProductPackSnapshotVersion;
import com.huake.erp.business.entity.purchase.version.BizProductSkuSnapshotVersion;
import com.huake.erp.business.entity.purchase.version.BizProductSpuSnapshotVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderBaseVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderFinanceVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderLogisticsVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderPaymentVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderProductVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderTradeVersion;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizPurchaseOrderFinanceService;
import com.huake.erp.business.service.BizPurchaseOrderLogisticsService;
import com.huake.erp.business.service.BizPurchaseOrderPaymentService;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizPurchaseOrderTradeService;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderVo;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.entity.FmsInvoiceStubWriteOffDetail;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.enums.FmsReceiptedInvoiceStatusEnum;
import com.huake.erp.fms.service.FmsInvoiceStubWriteOffDetailService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.wms.service.WmsAutoEntryService;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 历史版本-采购订单基础信息 Service 服务类
 * <p>
 * 负责将采购订单版本数据保存到版本表中：
 * - 首次变更时快照原始状态作为 version 1
 * - 每次变更保存编辑后的采购订单详情到版本表
 * </p>
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Slf4j
@Service
public class BizPurchaseOrderBaseVersionService extends ServiceImpl<BizPurchaseOrderBaseVersionMapper, BizPurchaseOrderBaseVersion> {

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private BizPurchaseOrderTradeService tradeService;
    @Resource
    private BizPurchaseOrderFinanceService financeService;
    @Resource
    private BizPurchaseOrderPaymentService paymentPlanService;
    @Resource
    private BizPurchaseOrderLogisticsService logisticsService;
    @Resource
    private BizCostService costService;
    @Resource
    private BizPurchaseOrderProductService productService;
    @Resource
    private WmsAutoEntryService wmsAutoEntryService;
    @Resource
    private FmsInvoiceStubWriteOffDetailService invoiceStubWriteOffDetailService;
    @Resource
    private BizProductSpuSnapshotService spuSnapshotService;
    @Resource
    private BizProductSkuSnapshotService skuSnapshotService;
    @Resource
    private BizProductPackSnapshotService packSnapshotService;

    // ============ Version Services ============
    @Resource
    private BizPurchaseOrderFinanceVersionService financeVersionService;
    @Resource
    private BizPurchaseOrderTradeVersionService tradeVersionService;
    @Resource
    private BizPurchaseOrderLogisticsVersionService logisticsVersionService;
    @Resource
    private BizPurchaseOrderPaymentVersionService paymentVersionService;
    @Resource
    private BizPurchaseOrderProductVersionService productVersionService;
    @Resource
    private BizCostVersionService costVersionService;
    @Resource
    private BizProductSpuSnapshotVersionService spuSnapshotVersionService;
    @Resource
    private BizProductSkuSnapshotVersionService skuSnapshotVersionService;
    @Resource
    private BizProductPackSnapshotVersionService packSnapshotVersionService;
    @Resource
    private BizPurchaseOrderBaseVersionCheckService bizPurchaseOrderBaseVersionCheckService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService fileRelatedService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 根据变更单ID获取版本基础信息
     *
     * @param changeOrderId 变更单ID（即 versionId）
     * @return 版本基础信息
     */
    public BizPurchaseOrderBaseVersion getVersionByChangeOrderId(Long changeOrderId) {
        return getOne(new LambdaQueryWrapper<BizPurchaseOrderBaseVersion>()
                .eq(BizPurchaseOrderBaseVersion::getVersionId, changeOrderId));
    }

    /**
     * 根据变更单ID获取版本产品列表
     *
     * @param changeOrderId 变更单ID（即 versionId）
     * @return 版本产品列表
     */
    public List<BizPurchaseOrderProductVersion> getProductVersionsByChangeOrderId(Long changeOrderId) {
        return productVersionService.list(new LambdaQueryWrapper<BizPurchaseOrderProductVersion>()
                .eq(BizPurchaseOrderProductVersion::getVersionId, changeOrderId));
    }

    /**
     * 保存采购订单变更版本
     * <p>
     * 首次变更（version==2）时：快照原始状态作为 version 1，然后保存编辑后的数据作为 version 2；
     * 后续变更时：仅保存编辑后的数据作为 version N。
     * 审批通过后，再将版本表中的数据覆盖更新到原采购订单及子表。
     * </p>
     *
     * @param versionId         变更单ID（作为版本表的关联ID）
     * @param originalVersionId 原始版本ID（首次变更时为 null）
     * @param version           版本号（首次变更为2）
     * @param orderId           原采购订单ID
     * @param purchaseOrderVo   编辑后的采购订单详情
     */
    public void saveChangeVersion(Long versionId, Integer version, Long originalVersionId, Long orderId, BizPurchaseOrderVo purchaseOrderVo) {
        // 首次变更时，先快照原始订单状态作为 version 1
        if (originalVersionId != null) {
            snapshotCurrentOrderToVersion(orderId, originalVersionId);
        }
        // 保存编辑后的采购订单数据到版本表
        saveEditedOrderToVersion(orderId, versionId, version, purchaseOrderVo);
    }

    /**
     * 将编辑后的采购订单数据保存到版本表
     *
     * @param orderId         原采购订单ID
     * @param versionId       版本ID
     * @param version         版本号
     * @param purchaseOrderVo 编辑后的采购订单VO
     */
    private void saveEditedOrderToVersion(Long orderId, Long versionId, Integer version, BizPurchaseOrderVo purchaseOrderVo) {
        BizPurchaseOrderBase orderBase = purchaseOrderService.checkAndGetOrder(orderId);
        purchaseOrderVo.getPurchaseBaseVo().setSubmitDateRate(orderBase.getSubmitDateRate());
        purchaseOrderVo.getPurchaseBaseVo().setSubmitDate(ObjectUtil.defaultIfNull(orderBase.getSubmitDate(), orderBase.getCreateTime()));
        // 1. 基础信息（从 VO + 原表合并）
        saveEditedBaseInfo(orderId, versionId, version, purchaseOrderVo, orderBase);
        // 2. 产品包装快照（必须在产品保存前处理，回写 packageSnapshotId 到 product 上）
        saveEditedPackSnapshots(orderId, versionId, purchaseOrderVo, orderBase);
        // 3. SPU/SKU 产品快照（必须在产品保存前处理，为新增产品生成 spuSnapshotId/skuSnapshotId）
        saveEditedProductSnapshots(orderId, versionId, purchaseOrderVo);
        // 4. 产品信息（此时 packageSnapshotId/spuSnapshotId/skuSnapshotId 已是最新值）
        saveEditedProducts(orderId, versionId, purchaseOrderVo);
        // 5. 交易信息
        saveEditedTrade(orderId, versionId, purchaseOrderVo);
        // 6. 财务信息
        saveEditedFinance(orderId, versionId, purchaseOrderVo);
        // 7. 付款计划
        saveEditedPayments(versionId, purchaseOrderVo);
        // 8. 物流信息
        saveEditedLogistics(orderId, versionId, purchaseOrderVo);
        // 9. 费用信息（需合并 addCosts/editCosts/deleteCostIds 得到最终状态）
        saveEditedCosts(orderId, versionId, purchaseOrderVo, orderBase.getCurrencyName());
        // 10. 唛头信息（附件关联绑定到 versionId）
        saveEditedMarkInfo(orderId, versionId, purchaseOrderVo);
    }

    /**
     * 保存编辑后的基础信息到版本表
     * <p>将编辑VO的字段覆盖到从原表查出的基础信息上，形成完整的版本记录</p>
     */
    private void saveEditedBaseInfo(Long orderId, Long versionId, Integer version, BizPurchaseOrderVo purchaseOrderVo,
            BizPurchaseOrderBase orderBase) {
        // 将 VO 中的编辑字段覆盖到原表数据上
        if (purchaseOrderVo.getPurchaseBaseVo() != null) {
            BeanUtils.copyProperties(purchaseOrderVo.getPurchaseBaseVo(), orderBase);
        }
        // 创建版本记录
        BizPurchaseOrderBaseVersion baseVersion = new BizPurchaseOrderBaseVersion();
        BeanUtils.copyProperties(orderBase, baseVersion);
        // 计算订单本位币金额
        baseVersion.setBaseCurrencyAmount(CurrencyRateConvertUtil.newRuleConvertByFixedRate(orderBase.getCurrencyName(),
                orderBase.getTotalOrderAmount(), orderBase.getSubmitDateRate()));
        baseVersion.setVersionId(versionId);
        baseVersion.setVersion(version);
        baseVersion.setOrderId(orderId);
        save(baseVersion);
    }

    /**
     * 保存编辑后的 SPU/SKU 产品快照到版本表
     * <p>
     * 必须在 saveEditedProducts 之前调用。
     * 新增产品（spuSnapshotId 为空）：先生成快照 ID 回写到 product，
     * 调用 generateSnapshotWithAll 在原表创建真实快照（含完整产品信息）。
     * 最后统一调用 snapshotProductSnapshots 将原表所有快照（含新增）拷贝到版本表。
     * </p>
     */
    private void saveEditedProductSnapshots(Long orderId, Long versionId, BizPurchaseOrderVo purchaseOrderVo) {
        List<BizPurchaseOrderProduct> products = purchaseOrderVo.getPurchaseProductList();
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 1. 为新增产品（spuSnapshotId 为空）生成快照 ID，并创建原表快照
        List<BizPurchaseOrderProduct> newProducts = products.stream()
                .filter(p -> p.getSpuSnapshotId() == null)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(newProducts)) {
            // 生成快照 ID 回写到 product 对象
            for (BizPurchaseOrderProduct product : newProducts) {
                product.setSpuSnapshotId(IdWorker.getId());
                product.setSkuSnapshotId(IdWorker.getId());
            }
            // 调用原始快照生成逻辑（会从产品主数据查询完整信息填充快照字段）
            List<BizProductSpuSnapshot> spuSnapshots = cn.hutool.core.bean.BeanUtil.copyToList(newProducts, BizProductSpuSnapshot.class);
            List<BizProductSkuSnapshot> skuSnapshots = cn.hutool.core.bean.BeanUtil.copyToList(newProducts, BizProductSkuSnapshot.class);
            spuSnapshotService.generateSnapshotWithAll(spuSnapshots, skuSnapshots, orderId, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        }

        // 2. 统一将原表所有快照（含已有 + 新增）拷贝到版本表
        snapshotProductSnapshots(orderId, versionId);
    }

    /**
     * 保存编辑后的产品包装快照到版本表
     * <p>
     * 必须在 saveEditedProducts 之前调用。
     * 新增包装（packageSnapshotId 为空且 pdPackageId 不为空）：
     * 先通过 addAndBuildPackageSnapshots 在原表创建真实快照（含完整包装信息），
     * 并回写 packageSnapshotId 到 product 上。
     * 修改包装（packageSnapshotId 不为空且 pdPackageId 变更）：
     * 同样创建新快照并回写新 packageSnapshotId。
     * 最后统一调用 snapshotPackSnapshots 将原表所有包装快照拷贝到版本表。
     * </p>
     */
    private void saveEditedPackSnapshots(Long orderId, Long versionId, BizPurchaseOrderVo purchaseOrderVo, BizPurchaseOrderBase orderBase) {
        List<BizPurchaseOrderProduct> products = purchaseOrderVo.getPurchaseProductList();
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 查询已有的包装快照，用于判断包装是否变更
        Map<Long, BizProductPackSnapshot> existingSnapshotMap = new HashMap<>();
        List<Long> existingSnapshotIds = products.stream()
                .map(BizPurchaseOrderProduct::getPackageSnapshotId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(existingSnapshotIds)) {
            List<BizProductPackSnapshot> existingSnapshots = packSnapshotService.listByIds(existingSnapshotIds);
            existingSnapshotMap = existingSnapshots.stream()
                    .collect(Collectors.toMap(BizProductPackSnapshot::getPdPackageSnapshotId,
                            Function.identity(), (k1, k2) -> k1));
        }

        // 为新增或修改包装的产品创建原表快照
        List<BizProductPackSnapshot> newPackSnapshots = new ArrayList<>();
        for (BizPurchaseOrderProduct product : products) {
            // 补充保护逻辑：如果前端漏传了 pdPackageId，但传了 packageSnapshotId，从已有快照恢复
            if (product.getPdPackageId() == null && product.getPackageSnapshotId() != null) {
                BizProductPackSnapshot existing = existingSnapshotMap.get(product.getPackageSnapshotId());
                if (existing != null) {
                    product.setPdPackageId(existing.getPdPackageId());
                }
            }

            if (product.getPdPackageId() == null) {
                // 没有包装信息，清空 packageSnapshotId
                product.setPackageSnapshotId(null);
                continue;
            }
            if (product.getPackageSnapshotId() == null) {
                // 新增包装：构建快照对象，生成 ID 并回写到 product
                BizProductPackSnapshot packSnapshot = buildNewPackSnapshot(orderId, product);
                newPackSnapshots.add(packSnapshot);
                product.setPackageSnapshotId(packSnapshot.getPdPackageSnapshotId());
            } else {
                // 已有包装：检查 pdPackageId 是否变更
                BizProductPackSnapshot existing = existingSnapshotMap.get(product.getPackageSnapshotId());
                if (existing != null && !product.getPdPackageId().equals(existing.getPdPackageId())) {
                    // 包装被换成了另一个，创建新快照
                    BizProductPackSnapshot packSnapshot = buildNewPackSnapshot(orderId, product);
                    newPackSnapshots.add(packSnapshot);
                    product.setPackageSnapshotId(packSnapshot.getPdPackageSnapshotId());
                }
                // 如果 pdPackageId 没变，保持原 packageSnapshotId，snapshotPackSnapshots 会拷贝原快照
            }
        }
        if (CollUtil.isNotEmpty(newPackSnapshots)) {
            // 调用原始包装快照创建逻辑（会从 PdPackage 查询完整信息填充 netWeight/grossWeight 等）
            Long orgId = SecurityUtil.getUser().getOrgId();
            packSnapshotService.addAndBuildPackageSnapshots(newPackSnapshots, orgId);
        }

        // 统一将原表所有包装快照拷贝到版本表
        snapshotPackSnapshots(orderId, versionId, orderBase);
    }

    /**
     * 构建新的包装快照对象
     */
    private BizProductPackSnapshot buildNewPackSnapshot(Long orderId, BizPurchaseOrderProduct product) {
        BizProductPackSnapshot packSnapshot = new BizProductPackSnapshot();
        packSnapshot.setOrderId(orderId);
        packSnapshot.setOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        packSnapshot.setPdPackageId(product.getPdPackageId());
        packSnapshot.setPackageModes(product.getPackageModes());
        packSnapshot.setPackageCount(product.getPackageCount());
        packSnapshot.setPackageUnit(product.getPackageUnit());
        packSnapshot.setPdPackageSnapshotId(IdWorker.getId());
        return packSnapshot;
    }

    /**
     * 保存编辑后的产品信息到版本表
     * <p>前端传入的是完整的产品列表（全量替换），参考 insertBatch 逻辑
     * 为产品设置 purchaseId、处理币种换算等</p>
     */
    private void saveEditedProducts(Long orderId, Long versionId, BizPurchaseOrderVo purchaseOrderVo) {
        List<BizPurchaseOrderProduct> products = purchaseOrderVo.getPurchaseProductList();
        if (CollUtil.isEmpty(products)) {
            return;
        }
        String finalCurrencyName = purchaseOrderVo.getPurchaseBaseVo().getCurrencyName();
        BigDecimal finalSubmitDateRate = purchaseOrderVo.getPurchaseBaseVo().getSubmitDateRate();

        List<BizPurchaseOrderProduct> oldProducts = purchaseQueryService.getPurchaseOrderProducts(orderId);
        Map<Long, BizPurchaseOrderProduct> oldProductMap = oldProducts.stream().collect(Collectors.toMap(BizPurchaseOrderProduct::getId, Function.identity()));
        List<BizPurchaseOrderProductVersion> productVersions = products.stream().map(product -> {
            // 为新增产品设置 ID
            if (product.getId() == null) {
                product.setId(IdWorker.getId());
            }
            // 设置采购订单 ID
            product.setPurchaseId(orderId);
            // 币种换算（使用固定汇率）
            if (CharSequenceUtil.isNotBlank(finalCurrencyName)) {
                product.setBaseCurrencyProductAmount(CurrencyRateConvertUtil.newRuleConvertByFixedRate(finalCurrencyName,
                        product.getOrderPrice(), finalSubmitDateRate));
                product.setBaseCurrencyUnitPrice(CurrencyRateConvertUtil.newRuleConvertByFixedRate(finalCurrencyName, product.getUnitPrice(),
                        finalSubmitDateRate));
            }

            BizPurchaseOrderProductVersion pv = new BizPurchaseOrderProductVersion();
            BeanUtils.copyProperties(product, pv);
            pv.setVersionId(versionId);
            pv.setId(IdWorker.getId());
            pv.setPurchasePdId(product.getId());
            BizPurchaseOrderProduct oldProduct = oldProductMap.get(product.getId());
            if (oldProduct != null) {
                // 实际入库数量从原表获取
                pv.setActualInStorage(oldProduct.getActualInStorage());
            }
            return pv;
        }).collect(Collectors.toList());
        productVersionService.saveBatch(productVersions);
    }

    /**
     * 保存编辑后的交易信息到版本表
     */
    private void saveEditedTrade(Long orderId, Long versionId, BizPurchaseOrderVo purchaseOrderVo) {
        if (purchaseOrderVo.getPurchaseTradeVo() == null) {
            return;
        }
        // 尝试获取原表中的完整交易记录，合并 VO 的编辑字段
        BizPurchaseOrderTrade trade = tradeService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                        .eq(BizPurchaseOrderTrade::getPurchaseId, orderId));
        if (trade == null) {
            trade = new BizPurchaseOrderTrade();
            trade.setPurchaseId(orderId);
        }
        BeanUtils.copyProperties(purchaseOrderVo.getPurchaseTradeVo(), trade);
        BizPurchaseOrderTradeVersion tv = new BizPurchaseOrderTradeVersion();
        BeanUtils.copyProperties(trade, tv);
        tv.setId(IdWorker.getId());
        tv.setVersionId(versionId);
        tradeVersionService.save(tv);
    }

    /**
     * 保存编辑后的财务信息到版本表
     */
    private void saveEditedFinance(Long orderId, Long versionId, BizPurchaseOrderVo purchaseOrderVo) {
        if (purchaseOrderVo.getPurchaseFinanceVo() == null) {
            return;
        }
        BizPurchaseOrderFinance finance = financeService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                        .eq(BizPurchaseOrderFinance::getPurchaseId, orderId));
        if (finance == null) {
            finance = new BizPurchaseOrderFinance();
            finance.setPurchaseId(orderId);
        }
        BeanUtils.copyProperties(purchaseOrderVo.getPurchaseFinanceVo(), finance);
        BizPurchaseOrderFinanceVersion fv = new BizPurchaseOrderFinanceVersion();
        BeanUtils.copyProperties(finance, fv);
        fv.setId(IdWorker.getId());
        fv.setVersionId(versionId);
        financeVersionService.save(fv);
    }

    /**
     * 保存编辑后的付款计划到版本表
     * <p>前端传入的是完整的付款计划列表（全量替换）</p>
     */
    private void saveEditedPayments(Long versionId, BizPurchaseOrderVo purchaseOrderVo) {
        List<BizPurchaseOrderPayment> payments = purchaseOrderVo.getPurchasePaymentList();
        if (CollUtil.isEmpty(payments)) {
            return;
        }
        List<BizPurchaseOrderPaymentVersion> paymentVersions = payments.stream().map(payment -> {
            BizPurchaseOrderPaymentVersion pv = new BizPurchaseOrderPaymentVersion();
            BeanUtils.copyProperties(payment, pv);
            pv.setVersionId(versionId);
            pv.setId(IdWorker.getId());
            return pv;
        }).collect(Collectors.toList());
        paymentVersionService.saveBatch(paymentVersions);
    }

    /**
     * 保存编辑后的物流信息到版本表
     */
    private void saveEditedLogistics(Long orderId, Long versionId, BizPurchaseOrderVo purchaseOrderVo) {
        if (purchaseOrderVo.getPurchaseLogisticsVo() == null) {
            return;
        }
        BizPurchaseOrderLogistics logistics = logisticsService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderLogistics>()
                        .eq(BizPurchaseOrderLogistics::getPurchaseId, orderId));
        if (logistics == null) {
            logistics = new BizPurchaseOrderLogistics();
            logistics.setPurchaseId(orderId);
        }
        BeanUtils.copyProperties(purchaseOrderVo.getPurchaseLogisticsVo(), logistics);
        BizPurchaseOrderLogisticsVersion lv = new BizPurchaseOrderLogisticsVersion();
        BeanUtils.copyProperties(logistics, lv);
        lv.setId(IdWorker.getId());
        lv.setVersionId(versionId);
        logisticsVersionService.save(lv);
    }

    /**
     * 保存编辑后的费用信息到版本表
     * <p>
     * BizCostManageVo 是增量模式（addCosts/editCosts/deleteCostIds），
     * 需要将增量合并到原有费用列表上，得到最终状态后保存到版本表。
     * </p>
     */
    private void saveEditedCosts(Long orderId, Long versionId, BizPurchaseOrderVo purchaseOrderVo, String fixedCurrency) {
        BizCostManageVo costManageVo = purchaseOrderVo.getCostManageVo();
        // 从原表查询当前费用列表
        List<BizCost> currentCosts = costService.getCostListByBillId(orderId);
        if (currentCosts == null) {
            currentCosts = new ArrayList<>();
        }

        BigDecimal finalSubmitDateRate = purchaseOrderVo.getPurchaseBaseVo().getSubmitDateRate();
        if (costManageVo != null) {
            // 将增量变更合并到当前费用列表
            currentCosts = mergeCostChanges(currentCosts, costManageVo, fixedCurrency,
                    finalSubmitDateRate, purchaseOrderVo.getPurchaseBaseVo().getSubmitDate());
        }

        if (CollUtil.isEmpty(currentCosts)) {
            return;
        }
        List<BizCostVersion> costVersions = currentCosts.stream().map(cost -> {
            BizCostVersion cv = new BizCostVersion();
            BeanUtils.copyProperties(cost, cv);
            cv.setVersionId(versionId);
            cv.setBillId(orderId);
            cv.setBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
            cv.setId(IdWorker.getId());
            return cv;
        }).collect(Collectors.toList());
        costVersionService.saveBatch(costVersions);
    }

    /**
     * 将 BizCostManageVo 的增量变更合并到当前费用列表，得到最终状态
     */
    private List<BizCost> mergeCostChanges(List<BizCost> currentCosts, BizCostManageVo costManageVo,
            String fixedCurrency, BigDecimal submitDateRate, Date rateDate) {
        // 1. 删除
        Set<Long> deleteIds = costManageVo.getDeleteCostIds() != null
                ? CollUtil.newHashSet(costManageVo.getDeleteCostIds())
                : CollUtil.newHashSet();
        List<BizCost> result = currentCosts.stream()
                .filter(c -> !deleteIds.contains(c.getId()))
                .collect(Collectors.toList());

        // 2. 编辑（用 editCosts 中的数据覆盖同 id 的记录）
        if (CollUtil.isNotEmpty(costManageVo.getEditCosts())) {
            purchaseOrderService.totalCostAmountAndBaseCurrencyHandle(costManageVo.getEditCosts(), fixedCurrency,
                    submitDateRate, rateDate);
            Map<Long, BizCost> editMap = costManageVo.getEditCosts().stream()
                    .filter(c -> c.getId() != null)
                    .collect(Collectors.toMap(BizCost::getId, Function.identity()));
            result = result.stream().map(c -> {
                BizCost edited = editMap.get(c.getId());
                if (edited != null) {
                    BeanUtils.copyProperties(edited, c);
                }
                return c;
            }).collect(Collectors.toList());
        }

        // 3. 新增
        if (CollUtil.isNotEmpty(costManageVo.getAddCosts())) {
            // 计算费用本位币金额
            purchaseOrderService.totalCostAmountAndBaseCurrencyHandle(costManageVo.getAddCosts(), fixedCurrency,
                    submitDateRate, rateDate);
            result.addAll(costManageVo.getAddCosts());
        }

        return result;
    }

    // ======================== 快照原始数据到版本表（仅首次变更时使用） ========================

    /**
     * 将采购订单当前状态快照到版本表（从原表读取）
     */
    private void snapshotCurrentOrderToVersion(Long orderId, Long versionId) {
        BizPurchaseOrderBase orderBase = purchaseOrderService.checkAndGetOrder(orderId);
        // 1. 快照基础信息
        snapshotBaseInfo(orderId, versionId, orderBase);
        // 2. 快照产品信息
        snapshotProducts(orderId, versionId);
        // 3. 快照交易信息
        snapshotTrade(orderId, versionId);
        // 4. 快照财务信息
        snapshotFinance(orderId, versionId);
        // 5. 快照付款计划
        snapshotPayments(orderId, versionId);
        // 6. 快照物流信息
        snapshotLogistics(orderId, versionId);
        // 7. 快照费用信息
        snapshotCosts(orderId, versionId);
        // 8. 快照 SPU/SKU 产品快照
        snapshotProductSnapshots(orderId, versionId);
        // 9. 快照产品包装快照
        snapshotPackSnapshots(orderId, versionId, orderBase);
        // 10. 快照唛头信息
        snapshotMarkInfo(orderId, versionId);
    }

    /**
     * 将采购订单基本信息快照到版本表（从原表读取）
     */
    private void snapshotBaseInfo(Long orderId, Long versionId, BizPurchaseOrderBase orderBase) {
        BizPurchaseOrderBaseVersion baseVersion = new BizPurchaseOrderBaseVersion();
        BeanUtils.copyProperties(orderBase, baseVersion);
        baseVersion.setVersionId(versionId);
        // 版本号从 1 开始
        baseVersion.setVersion(1);
        baseVersion.setOrderId(orderId);
        save(baseVersion);
    }

    /**
     * 将采购订单产品快照到版本表（从原表读取）
     */
    private void snapshotProducts(Long orderId, Long versionId) {
        List<BizPurchaseOrderProduct> products = purchaseQueryService.getPurchaseOrderProducts(orderId);
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<BizPurchaseOrderProductVersion> pVersions = products.stream().map(p -> {
            BizPurchaseOrderProductVersion pv = new BizPurchaseOrderProductVersion();
            BeanUtils.copyProperties(p, pv);
            pv.setId(IdWorker.getId());
            pv.setVersionId(versionId);
            pv.setPurchasePdId(p.getId());
            return pv;
        }).collect(Collectors.toList());
        productVersionService.saveBatch(pVersions);
    }

    /**
     * 将采购订单交易快照到版本表（从原表读取）
     */
    private void snapshotTrade(Long orderId, Long versionId) {
        BizPurchaseOrderTrade trade = tradeService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderTrade>().eq(BizPurchaseOrderTrade::getPurchaseId, orderId));
        if (trade == null) {
            return;
        }
        BizPurchaseOrderTradeVersion tv = new BizPurchaseOrderTradeVersion();
        BeanUtils.copyProperties(trade, tv);
        tv.setId(IdWorker.getId());
        tv.setVersionId(versionId);
        tradeVersionService.save(tv);
    }

    /**
     * 将采购订单财务快照到版本表（从原表读取）
     */
    private void snapshotFinance(Long orderId, Long versionId) {
        BizPurchaseOrderFinance finance = financeService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderFinance>().eq(BizPurchaseOrderFinance::getPurchaseId, orderId));
        if (finance == null) {
            return;
        }
        BizPurchaseOrderFinanceVersion fv = new BizPurchaseOrderFinanceVersion();
        BeanUtils.copyProperties(finance, fv);
        fv.setId(IdWorker.getId());
        fv.setVersionId(versionId);
        financeVersionService.save(fv);
    }

    /**
     * 将采购订单付款计划快照到版本表（从原表读取）
     */
    private void snapshotPayments(Long orderId, Long versionId) {
        List<BizPurchaseOrderPayment> payments = paymentPlanService.list(
                new LambdaQueryWrapper<BizPurchaseOrderPayment>().eq(BizPurchaseOrderPayment::getPurchaseId, orderId));
        if (CollUtil.isEmpty(payments)) {
            return;
        }
        List<BizPurchaseOrderPaymentVersion> pvs = payments.stream().map(p -> {
            BizPurchaseOrderPaymentVersion pv = new BizPurchaseOrderPaymentVersion();
            BeanUtils.copyProperties(p, pv);
            pv.setId(IdWorker.getId());
            pv.setVersionId(versionId);
            return pv;
        }).collect(Collectors.toList());
        paymentVersionService.saveBatch(pvs);
    }

    /**
     * 将采购订单物流快照到版本表（从原表读取）
     */
    private void snapshotLogistics(Long orderId, Long versionId) {
        BizPurchaseOrderLogistics logistics = logisticsService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderLogistics>().eq(BizPurchaseOrderLogistics::getPurchaseId, orderId));
        if (logistics == null) {
            return;
        }
        BizPurchaseOrderLogisticsVersion lv = new BizPurchaseOrderLogisticsVersion();
        BeanUtils.copyProperties(logistics, lv);
        lv.setId(IdWorker.getId());
        lv.setVersionId(versionId);
        logisticsVersionService.save(lv);
    }

    /**
     * 将采购订单成本快照到版本表（从原表读取）
     */
    private void snapshotCosts(Long orderId, Long versionId) {
        List<BizCost> costs = costService.getCostListByBillId(orderId);
        if (CollUtil.isEmpty(costs)) {
            return;
        }
        List<BizCostVersion> cvs = costs.stream().map(c -> {
            BizCostVersion cv = new BizCostVersion();
            BeanUtils.copyProperties(c, cv);
            cv.setId(IdWorker.getId());
            cv.setVersionId(versionId);
            return cv;
        }).collect(Collectors.toList());
        costVersionService.saveBatch(cvs);
    }

    /**
     * 快照产品 SPU/SKU 快照信息
     * <p>SPU 通过 snapshotOrderId 与订单关联，SKU 通过 spuSnapshotId 与 SPU 关联</p>
     */
    private void snapshotProductSnapshots(Long orderId, Long versionId) {
        List<BizProductSpuSnapshot> spuSnapshots = spuSnapshotService.list(
                new LambdaQueryWrapper<BizProductSpuSnapshot>()
                        .eq(BizProductSpuSnapshot::getSnapshotOrderId, orderId));
        if (CollUtil.isEmpty(spuSnapshots)) {
            return;
        }
        List<BizProductSpuSnapshotVersion> spuVersions = spuSnapshots.stream().map(spu -> {
            BizProductSpuSnapshotVersion sv = new BizProductSpuSnapshotVersion();
            BeanUtils.copyProperties(spu, sv);
            sv.setId(IdWorker.getId());
            sv.setVersionId(versionId);
            sv.setSpuSnapshotId(spu.getSpuSnapshotId());
            return sv;
        }).collect(Collectors.toList());
        spuSnapshotVersionService.saveBatch(spuVersions);

        List<Long> spuSnapshotIds = spuSnapshots.stream()
                .map(BizProductSpuSnapshot::getSpuSnapshotId)
                .collect(Collectors.toList());
        List<BizProductSkuSnapshot> skuSnapshots = skuSnapshotService.list(
                new LambdaQueryWrapper<BizProductSkuSnapshot>()
                        .in(BizProductSkuSnapshot::getSpuSnapshotId, spuSnapshotIds));
        if (CollUtil.isNotEmpty(skuSnapshots)) {
            List<BizProductSkuSnapshotVersion> skuVersions = skuSnapshots.stream().map(sku -> {
                BizProductSkuSnapshotVersion sv = new BizProductSkuSnapshotVersion();
                BeanUtils.copyProperties(sku, sv);
                sv.setId(IdWorker.getId());
                sv.setVersionId(versionId);
                sv.setSkuSnapshotId(sku.getSkuSnapshotId());
                return sv;
            }).collect(Collectors.toList());
            skuSnapshotVersionService.saveBatch(skuVersions);
        }
    }

    /**
     * 快照产品包装快照信息到版本表
     * <p>包装快照通过 orderId 与订单关联</p>
     */
    private void snapshotPackSnapshots(Long orderId, Long versionId, BizPurchaseOrderBase orderBase) {
        List<BizProductPackSnapshot> packSnapshots;
        if (orderBase.getSourceOrderId() != null && orderBase.getSaleOrderId() != null) {
            packSnapshots = packSnapshotService.list(new LambdaQueryWrapper<BizProductPackSnapshot>().in(BizProductPackSnapshot::getOrderId,
                    Arrays.asList(orderId, orderBase.getSaleOrderId())));
        } else {
            packSnapshots = packSnapshotService.list(new LambdaQueryWrapper<BizProductPackSnapshot>().eq(BizProductPackSnapshot::getOrderId, orderId));
        }
        if (CollUtil.isEmpty(packSnapshots)) {
            return;
        }
        List<BizProductPackSnapshotVersion> packVersions = packSnapshots.stream().map(pack -> {
            BizProductPackSnapshotVersion pv = new BizProductPackSnapshotVersion();
            BeanUtils.copyProperties(pack, pv);
            pv.setId(IdWorker.getId());
            pv.setPdPackageSnapshotId(pack.getPdPackageSnapshotId());
            pv.setVersionId(versionId);
            return pv;
        }).collect(Collectors.toList());
        packSnapshotVersionService.saveOrUpdateBatch(packVersions);
    }

    /**
     * 删除变更单关联的所有版本数据
     *
     * @param versionId 变更单ID（版本表的关联键）
     */
    public void deleteVersionData(Long versionId) {
        // 1. 查询版本表中的产品，用于清理新增产品在原表中创建的快照
        List<BizPurchaseOrderProductVersion> productVersions = productVersionService.list(
                new LambdaQueryWrapper<BizPurchaseOrderProductVersion>()
                        .eq(BizPurchaseOrderProductVersion::getVersionId, versionId));

        // 2. 清理新增产品在原表中创建的 SPU/SKU 和包装快照（孤儿数据）
        if (CollUtil.isNotEmpty(productVersions)) {
            // 找出新增产品（purchasePdId 为空的是变更单中新增的）
            List<BizPurchaseOrderProductVersion> newProducts = productVersions.stream()
                    .filter(pv -> pv.getPurchasePdId() == null || pv.getPurchasePdId().equals(pv.getId()))
                    .collect(Collectors.toList());
            // 不好判断哪些是新增的，改用版本表 vs 原表对比: 清理版本表中有但 V1 未快照的快照
            // 简单处理：通过 spuSnapshotId 查找原表数据并删除新增的
            List<Long> newSpuIds = newProducts.stream()
                    .map(BizPurchaseOrderProductVersion::getSpuSnapshotId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            List<Long> newSkuIds = newProducts.stream()
                    .map(BizPurchaseOrderProductVersion::getSkuSnapshotId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            if (CollUtil.isNotEmpty(newSpuIds)) {
                spuSnapshotService.removeByIds(newSpuIds);
            }
            if (CollUtil.isNotEmpty(newSkuIds)) {
                skuSnapshotService.removeByIds(newSkuIds);
            }
            // 清理新增产品的包装快照
            List<Long> newPackIds = newProducts.stream()
                    .map(BizPurchaseOrderProductVersion::getPackageSnapshotId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            if (CollUtil.isNotEmpty(newPackIds)) {
                packSnapshotService.removeByIds(newPackIds);
            }
        }

        // 3. 删除版本表数据
        // 基础信息
        getBaseMapper().physicalDeleteByVersionId(versionId);
        // 产品信息
        productVersionService.deleteByVersionId(versionId);
        // 交易信息
        tradeVersionService.deleteByVersionId(versionId);
        // 财务信息
        financeVersionService.deleteByVersionId(versionId);
        // 付款计划
        paymentVersionService.deleteByVersionId(versionId);
        // 物流信息
        logisticsVersionService.deleteByVersionId(versionId);
        // 费用信息
        costVersionService.deleteByVersionId(versionId);
        // SPU/SKU 产品快照
        spuSnapshotVersionService.deleteByVersionId(versionId);
        skuSnapshotVersionService.deleteByVersionId(versionId);
        // 产品包装快照
        packSnapshotVersionService.deleteByVersionId(versionId);
        // 唛头附件关联
        fileRelatedService.deleteFileRelatedByObjIds(Collections.singleton(versionId));
    }

    /**
     * 将版本表中的变更数据覆盖更新到原采购订单及子表
     * <p>
     * 审批通过后调用，将变更单保存的版本数据同步到原表，完成订单变更。
     * </p>
     *
     * @param versionId 变更单ID（版本表的关联键）
     * @param orderId   原采购订单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void applyVersionToOrder(Long versionId, Long orderId) {
        saleQuantityGate.holdPurchases(List.of(orderId));
        // 1. 覆盖基础信息
        applyBaseInfo(versionId, orderId);
        // 2. 覆盖产品信息
        applyProducts(versionId, orderId);
        // 3. 覆盖交易信息
        applyTrade(versionId, orderId);
        // 4. 覆盖财务信息
        applyFinance(versionId, orderId);
        // 5. 覆盖付款计划
        applyPayments(versionId, orderId);
        // 6. 覆盖物流信息
        applyLogistics(versionId, orderId);
        // 7. 覆盖费用信息
        applyCosts(versionId, orderId);
        // 8. 覆盖 SPU/SKU 产品快照
        applySpuSkuSnapshots(versionId, orderId);
        // 9. 覆盖产品包装快照
        applyPackSnapshots(versionId, orderId);
        // 10. 覆盖唛头信息
        applyMarkInfo(versionId, orderId);
    }

    /**
     * 覆盖 SPU/SKU 产品快照：先删除原表 → 再从版本表重建
     * <p>
     * 保持版本表中的 spuSnapshotId 和 skuSnapshotId 不变，
     * 确保产品表（biz_purchase_order_product）中的 skuSnapshotId 引用不会断裂。
     * </p>
     */
    private void applySpuSkuSnapshots(Long versionId, Long orderId) {
        // 1. 查询版本表中的 SPU 快照
        List<BizProductSpuSnapshotVersion> spuVersions = spuSnapshotVersionService.list(
                new LambdaQueryWrapper<BizProductSpuSnapshotVersion>()
                        .eq(BizProductSpuSnapshotVersion::getVersionId, versionId));
        if (CollUtil.isEmpty(spuVersions)) {
            return;
        }
        // 2. 删除原表 SPU 快照及其关联的 SKU 快照
        List<BizProductSpuSnapshot> oldSpuList = spuSnapshotService.list(
                new LambdaQueryWrapper<BizProductSpuSnapshot>()
                        .eq(BizProductSpuSnapshot::getSnapshotOrderId, orderId));
        if (CollUtil.isNotEmpty(oldSpuList)) {
            List<Long> oldSpuIds = oldSpuList.stream()
                    .map(BizProductSpuSnapshot::getSpuSnapshotId)
                    .collect(Collectors.toList());
            skuSnapshotService.remove(new LambdaQueryWrapper<BizProductSkuSnapshot>()
                    .in(BizProductSkuSnapshot::getSpuSnapshotId, oldSpuIds));
            spuSnapshotService.remove(new LambdaQueryWrapper<BizProductSpuSnapshot>()
                    .eq(BizProductSpuSnapshot::getSnapshotOrderId, orderId));
        }
        // 3. 从版本表重建 SPU 快照，保持原始 spuSnapshotId 不变
        List<BizProductSpuSnapshot> newSpuList = spuVersions.stream().map(sv -> {
            BizProductSpuSnapshot spu = new BizProductSpuSnapshot();
            BeanUtils.copyProperties(sv, spu);
            spu.setSpuSnapshotId(sv.getSpuSnapshotId());
            spu.setSnapshotOrderId(orderId);
            return spu;
        }).collect(Collectors.toList());
        spuSnapshotService.saveOrUpdateBatch(newSpuList);

        // 4. 从版本表重建 SKU 快照，保持原始 skuSnapshotId 和 spuSnapshotId 不变
        List<Long> versionSpuIds = spuVersions.stream()
                .map(BizProductSpuSnapshotVersion::getSpuSnapshotId)
                .collect(Collectors.toList());
        List<BizProductSkuSnapshotVersion> skuVersions = skuSnapshotVersionService.list(
                new LambdaQueryWrapper<BizProductSkuSnapshotVersion>()
                        .in(BizProductSkuSnapshotVersion::getSpuSnapshotId, versionSpuIds));
        if (CollUtil.isNotEmpty(skuVersions)) {
            List<BizProductSkuSnapshot> newSkuList = skuVersions.stream().map(sv -> {
                BizProductSkuSnapshot sku = new BizProductSkuSnapshot();
                BeanUtils.copyProperties(sv, sku);
                sku.setSkuSnapshotId(sv.getSkuSnapshotId());
                sku.setSpuSnapshotId(sv.getSpuSnapshotId());
                return sku;
            }).collect(Collectors.toList());
            skuSnapshotService.saveOrUpdateBatch(newSkuList);
        }
    }

    /**
     * 覆盖产品包装快照：先删除原表 → 再从版本表重建
     * <p>
     * 保持版本表中的 pdPackageSnapshotId 不变，
     * 确保产品表（biz_purchase_order_product）中的 packageSnapshotId 引用不会断裂。
     * </p>
     */
    private void applyPackSnapshots(Long versionId, Long orderId) {
        // 1. 查询版本表中的包装快照
        List<BizProductPackSnapshotVersion> packVersions = packSnapshotVersionService.list(
                new LambdaQueryWrapper<BizProductPackSnapshotVersion>()
                        .eq(BizProductPackSnapshotVersion::getVersionId, versionId));
        if (CollUtil.isEmpty(packVersions)) {
            return;
        }
        // 2. 删除原表包装快照
        packSnapshotService.remove(new LambdaQueryWrapper<BizProductPackSnapshot>()
                .eq(BizProductPackSnapshot::getOrderId, orderId));
        // 3. 从版本表重建包装快照，保持原始 pdPackageSnapshotId 不变
        List<BizProductPackSnapshot> newPackList = packVersions.stream().map(pv -> {
            BizProductPackSnapshot pack = new BizProductPackSnapshot();
            BeanUtils.copyProperties(pv, pack);
            pack.setPdPackageSnapshotId(pv.getPdPackageSnapshotId());
            pack.setOrderId(orderId);
            return pack;
        }).collect(Collectors.toList());
        packSnapshotService.saveOrUpdateBatch(newPackList);
    }

    /**
     * 覆盖基础信息，并按变更后金额恢复采购订单付款、收票状态。
     *
     * @param versionId  变更版本ID
     * @param orderId    原采购订单ID
     * @param diffResult 本次变更差异
     */
    @SuppressWarnings("unchecked")
    private void applyBaseInfo(Long versionId, Long orderId) {
        BizPurchaseOrderBaseVersion baseVersion = getOne(
                new LambdaQueryWrapper<BizPurchaseOrderBaseVersion>()
                        .eq(BizPurchaseOrderBaseVersion::getVersionId, versionId));
        if (baseVersion == null) {
            log.warn("覆盖基础信息时未找到版本数据，versionId:{}", versionId);
            return;
        }
        BizPurchaseOrderBase currentOrder = purchaseOrderService.checkAndGetOrder(orderId);
        BizPurchaseOrderBase orderBase = new BizPurchaseOrderBase();
        // 生命周期使用变更审批解冻后的当前状态，不能被版本快照中的变更中状态覆盖。
        CopyOptions copyOptions = CopyOptions.create().setIgnoreProperties(BizPurchaseOrderBase::getCreateTime,
                BizPurchaseOrderBase::getSubmitDate, BizPurchaseOrderBase::getOrderStatus);
        BeanUtil.copyProperties(baseVersion, orderBase, copyOptions);
        orderBase.setOrderId(orderId);
        orderBase.setOrderStatus(currentOrder.getOrderStatus());
        // 更新采购版本号
        orderBase.setVersion(baseVersion.getVersion());
        // 本位金额沿用已计算版本，审批回写不再次重估。
        // 更新申请单状态（根据关联付款申请单计算）
        Integer requestStatus = purchaseOrderService.calculateRequestStatus(orderId, orderBase.getBaseCurrencyAmount());
        log.info("覆盖基础信息时更新申请单状态，orderId:{} requestStatus:{}", orderId, requestStatus);
        orderBase.setRequestStatus(requestStatus);
        // 更新付款状态（根据关联付款申请单和付款单计算）
        Integer paymentStatus = purchaseOrderService.calculatePaymentStatus(orderId,
                orderBase.getTotalOrderAmount(), orderBase.getBaseCurrencyAmount());
        log.info("覆盖基础信息时更新付款状态，orderId:{} paymentStatus:{}", orderId, paymentStatus);
        orderBase.setPaymentStatus(paymentStatus);
        // 变更金额归零后无需收票；零转正时按有效核销事实恢复收票状态，不参与订单完成判断。
        if (FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal().equals(paymentStatus)) {
            orderBase.setInvoiceStatus(FmsReceiptedInvoiceStatusEnum.NO_RECEIPT_REQUIRED.getStatus());
        } else if (FmsReceiptedInvoiceStatusEnum.NO_RECEIPT_REQUIRED.getStatus().equals(
                currentOrder.getInvoiceStatus())) {
            orderBase.setInvoiceStatus(calculateInvoiceStatus(orderBase));
        }
        purchaseOrderService.updateById(orderBase);
    }

    /**
     * 零金额采购订单恢复为正金额时，根据当前有效进项核销明细恢复收票状态。
     *
     * @param orderBase 变更后的采购订单
     * @return 普通收票状态
     */
    private Integer calculateInvoiceStatus(BizPurchaseOrderBase orderBase) {
        List<FmsInvoiceStubWriteOffDetail> details = invoiceStubWriteOffDetailService.list(
                new LambdaQueryWrapper<FmsInvoiceStubWriteOffDetail>()
                        .eq(FmsInvoiceStubWriteOffDetail::getSourceOrderId, orderBase.getOrderId())
                        .eq(FmsInvoiceStubWriteOffDetail::getSourceOrderType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                        .eq(FmsInvoiceStubWriteOffDetail::getSourceInvoiceType, 1)
                        .eq(FmsInvoiceStubWriteOffDetail::getStatus, 1)
                        .eq(FmsInvoiceStubWriteOffDetail::getOffsetFlag, 0));
        BigDecimal invoicedAmount = details.stream().map(FmsInvoiceStubWriteOffDetail::getWriteOffAmount)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (invoicedAmount.compareTo(BigDecimal.ZERO) == 0) {
            return FmsReceiptedInvoiceStatusEnum.NOT_RECEIPTED_INVOICE.getStatus();
        }
        // 沿用进项收票回写的容差口径：差额小于0.01（不含等于）或超额时视为已收票。
        if (orderBase.getBaseCurrencyAmount() != null
                && orderBase.getBaseCurrencyAmount().subtract(invoicedAmount).compareTo(new BigDecimal("0.01")) < 0) {
            return FmsReceiptedInvoiceStatusEnum.RECEIPTED_INVOICE.getStatus();
        }
        return FmsReceiptedInvoiceStatusEnum.PART_RECEIPTED_INVOICE.getStatus();
    }

    /**
     * 覆盖产品信息：先删除原表产品记录，再从版本表批量写入
     */
    private void applyProducts(Long versionId, Long orderId) {
        List<BizPurchaseOrderProductVersion> productVersions = productVersionService.list(
                new LambdaQueryWrapper<BizPurchaseOrderProductVersion>()
                        .eq(BizPurchaseOrderProductVersion::getVersionId, versionId));
        if (CollUtil.isEmpty(productVersions)) {
            return;
        }
        // 先删除原表产品
        productService.deleteByPurchaseId(Collections.singletonList(orderId), false);
        // 从版本数据写入原表，恢复原产品行 ID
        List<BizPurchaseOrderProduct> products = productVersions.stream().map(pv -> {
            BizPurchaseOrderProduct product = new BizPurchaseOrderProduct();
            BeanUtils.copyProperties(pv, product);
            // 恢复原产品行 ID；新增产品 purchasePdId 为空时生成新 ID
            product.setId(pv.getPurchasePdId() != null ? pv.getPurchasePdId() : IdWorker.getId());
            product.setPurchaseId(orderId);
            return product;
        }).collect(Collectors.toList());
        productService.saveBatch(products);
        // 更新完产品后更新采购订单状态及入库状态
        BizPurchaseOrderBase purchaseOrderBase = purchaseOrderService.checkAndGetOrder(orderId);
        wmsAutoEntryService.editPurchaseOrderStatus(purchaseOrderBase, products);
    }

    /**
     * 覆盖交易信息
     */
    private void applyTrade(Long versionId, Long orderId) {
        BizPurchaseOrderTradeVersion tradeVersion = tradeVersionService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderTradeVersion>()
                        .eq(BizPurchaseOrderTradeVersion::getVersionId, versionId));
        if (tradeVersion == null) {
            return;
        }
        BizPurchaseOrderTrade trade = tradeService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                        .eq(BizPurchaseOrderTrade::getPurchaseId, orderId));
        if (trade == null) {
            trade = new BizPurchaseOrderTrade();
            trade.setPurchaseId(orderId);
        }
        Long tradeId = trade.getId();
        BeanUtils.copyProperties(tradeVersion, trade);
        trade.setId(tradeId);
        trade.setPurchaseId(orderId);
        tradeService.saveOrUpdate(trade);
    }

    /**
     * 覆盖财务信息
     */
    private void applyFinance(Long versionId, Long orderId) {
        BizPurchaseOrderFinanceVersion financeVersion = financeVersionService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderFinanceVersion>()
                        .eq(BizPurchaseOrderFinanceVersion::getVersionId, versionId));
        if (financeVersion == null) {
            return;
        }
        BizPurchaseOrderFinance finance = financeService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                        .eq(BizPurchaseOrderFinance::getPurchaseId, orderId));
        if (finance == null) {
            finance = new BizPurchaseOrderFinance();
            finance.setPurchaseId(orderId);
        }
        Long financeId = finance.getId();
        BeanUtils.copyProperties(financeVersion, finance);
        finance.setId(financeId);
        finance.setPurchaseId(orderId);
        financeService.saveOrUpdate(finance);
    }

    /**
     * 覆盖付款计划：先删除原表，再从版本表批量写入
     */
    private void applyPayments(Long versionId, Long orderId) {
        List<BizPurchaseOrderPaymentVersion> paymentVersions = paymentVersionService.list(
                new LambdaQueryWrapper<BizPurchaseOrderPaymentVersion>()
                        .eq(BizPurchaseOrderPaymentVersion::getVersionId, versionId));
        // 先删除原表付款计划
        paymentPlanService.remove(new LambdaQueryWrapper<BizPurchaseOrderPayment>()
                .eq(BizPurchaseOrderPayment::getPurchaseId, orderId));
        if (CollUtil.isEmpty(paymentVersions)) {
            return;
        }
        // 从版本数据写入原表
        List<BizPurchaseOrderPayment> payments = paymentVersions.stream().map(pv -> {
            BizPurchaseOrderPayment payment = new BizPurchaseOrderPayment();
            BeanUtils.copyProperties(pv, payment);
            payment.setPurchaseId(orderId);
            return payment;
        }).collect(Collectors.toList());
        paymentPlanService.saveBatch(payments);
    }

    /**
     * 覆盖物流信息
     */
    private void applyLogistics(Long versionId, Long orderId) {
        BizPurchaseOrderLogisticsVersion logisticsVersion = logisticsVersionService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderLogisticsVersion>()
                        .eq(BizPurchaseOrderLogisticsVersion::getVersionId, versionId));
        if (logisticsVersion == null) {
            return;
        }
        BizPurchaseOrderLogistics logistics = logisticsService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderLogistics>()
                        .eq(BizPurchaseOrderLogistics::getPurchaseId, orderId));
        if (logistics == null) {
            logistics = new BizPurchaseOrderLogistics();
            logistics.setPurchaseId(orderId);
        }
        Long logisticsId = logistics.getId();
        BeanUtils.copyProperties(logisticsVersion, logistics);
        logistics.setId(logisticsId);
        logistics.setPurchaseId(orderId);
        logisticsService.saveOrUpdate(logistics);
    }

    /**
     * 覆盖费用信息：先删除原表，再从版本表批量写入
     */
    private void applyCosts(Long versionId, Long orderId) {
        List<BizCostVersion> costVersions = costVersionService.list(
                new LambdaQueryWrapper<BizCostVersion>()
                        .eq(BizCostVersion::getVersionId, versionId));
        // 先删除原表费用
        costService.remove(new LambdaQueryWrapper<BizCost>()
                .eq(BizCost::getBillId, orderId));
        if (CollUtil.isEmpty(costVersions)) {
            return;
        }
        // 从版本数据写入原表
        List<BizCost> costs = costVersions.stream().map(cv -> {
            BizCost cost = new BizCost();
            BeanUtils.copyProperties(cv, cost);
            return cost;
        }).collect(Collectors.toList());
        costService.saveBatch(costs);
    }

    // ======================== 唛头（附件）版本处理 ========================

    /**
     * 保存编辑后的唛头信息到版本
     * <p>
     * 页面有唛头操作（新增/删除/更新）时，直接使用前端传入的操作绑定到 versionId；
     * 页面没有唛头操作时，拷贝原有唛头到版本中，确保查看版本详情时能带出原有唛头信息。
     * </p>
     */
    private void saveEditedMarkInfo(Long orderId, Long versionId, BizPurchaseOrderVo purchaseOrderVo) {
        List<BizFileReq> fileReqList = purchaseOrderVo.getFileReq();
        if (hasActualFileOperations(fileReqList)) {
            // 页面有唛头操作（新增/删除/更新），直接使用前端传入的操作
            sysFileService.updateFileRelated(fileReqList, versionId);
        } else {
            // 页面没有唛头操作，拷贝原有唛头到版本中
            snapshotMarkInfo(orderId, versionId);
        }
    }

    /**
     * 判断 fileReqList 中是否包含实际的文件操作（新增/删除/更新）
     * <p>
     * 前端可能发送非空的 fileReqList，但其中每个 BizFileReq 的 addFileList/deleteIdList/updateFileList 都为空，
     * 此时不应视为有唛头变更，需要走快照逻辑以保留原有唛头。
     * </p>
     */
    private boolean hasActualFileOperations(List<BizFileReq> fileReqList) {
        if (CollUtil.isEmpty(fileReqList)) {
            return false;
        }
        return fileReqList.stream().anyMatch(req ->
                CollUtil.isNotEmpty(req.getAddFileList())
                        || CollUtil.isNotEmpty(req.getDeleteIdList())
                        || CollUtil.isNotEmpty(req.getUpdateFileList()));
    }

    /**
     * 快照原采购订单的唛头附件关联到版本表
     * <p>
     * 查询原订单的所有附件关联记录，复制一份关联到 versionId，
     * 文件实体（SysFile）本身不动，只复制关联关系（SysFileRelated）。
     * </p>
     */
    private void snapshotMarkInfo(Long orderId, Long versionId) {
        // 查找采购订单关联附件并过滤正唛和侧唛
        List<BizFileResp> originalRelated = getPurchaseMarkFiles(orderId);
        if (CollUtil.isEmpty(originalRelated)) {
            return;
        }
        List<SysFileRelated> versionRelated = originalRelated.stream().map(orig -> {
            SysFileRelated copy = new SysFileRelated();
            BeanUtils.copyProperties(orig, copy);
            copy.setRelatedId(IdWorker.getId());
            copy.setObjId(versionId);
            copy.setCreateTime(new Date());
            return copy;
        }).collect(Collectors.toList());

        BizFileReq fileReq = new BizFileReq();
        fileReq.setObjId(versionId);
        fileReq.setAddFileList(versionRelated);
        fileReq.setObjType(FileObjTypeEnum.PURCHASE_ORDER.getObjType());
        sysFileService.updateFileRelated(fileReq);
    }

    /**
     * 审批通过后，将版本表的唛头附件关联覆盖到原采购订单
     * <p>
     * 1. 删除原采购订单的所有附件关联（objId = orderId）
     * 2. 将版本表的附件关联（objId = versionId）复制到原采购订单（改 objId = orderId）
     * </p>
     */
    private void applyMarkInfo(Long versionId, Long orderId) {
        // 查询版本表的唛头附件关联（只取正唛和侧唛）
        List<BizFileResp> snapshotRelatedList = getPurchaseMarkFiles(versionId);

        // 查找并删除原采购订单的正唛和侧唛附件关联（不影响其他类型附件）
        List<BizFileResp> purchaseRelatedList = getPurchaseMarkFiles(orderId);
        // 只删除唛头类型的关联，不影响其他附件
        List<Long> markRelatedIds = purchaseRelatedList.stream()
                .map(BizFileResp::getRelatedId)
                .collect(Collectors.toList());

        // 将版本唛头附件关联复制到原订单
        List<SysFileRelated> orderRelated = CollUtil.isEmpty(snapshotRelatedList)
                ? Collections.emptyList()
                : snapshotRelatedList.stream().map(vr -> {
            SysFileRelated copy = new SysFileRelated();
            BeanUtils.copyProperties(vr, copy);
            copy.setRelatedId(IdWorker.getId());
            copy.setObjId(orderId);
            copy.setCreateTime(new Date());
            return copy;
        }).collect(Collectors.toList());

        // 即使版本表无唛头，也需要删除原订单旧唛头（用户可能删除了所有唛头）
        if (CollUtil.isNotEmpty(markRelatedIds) || CollUtil.isNotEmpty(orderRelated)) {
            BizFileReq fileReq = new BizFileReq();
            fileReq.setObjId(orderId);
            fileReq.setAddFileList(orderRelated);
            fileReq.setDeleteIdList(markRelatedIds);
            fileReq.setObjType(FileObjTypeEnum.PURCHASE_ORDER.getObjType());
            sysFileService.updateFileRelated(fileReq);
        }
    }

    private @NonNull List<BizFileResp> getPurchaseMarkFiles(Long orderId) {
        List<BizFileResp> purchaseRelatedList = fileRelatedSearchService.getFullFileByObjIdAndObjType(orderId, FileObjTypeEnum.PURCHASE_ORDER.getObjType());
        purchaseRelatedList = purchaseRelatedList.stream().filter(f -> f.getBizType() != null
                && (f.getBizType().equals(FileBizTypeEnum.GENUINE_MARK.getBizType())
                || f.getBizType().equals(FileBizTypeEnum.SIDE_MARK.getBizType()))).toList();
        return purchaseRelatedList;
    }

    /**
     * 局部数据修改
     *
     * @param partialVo 局部数据修改
     * @return BaseResult<Long>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> edit(EditPartialVo partialVo) {
        bizPurchaseOrderBaseVersionCheckService.checkVersion(partialVo.getId());
        UpdateWrapper<BizPurchaseOrderBaseVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizPurchaseOrderBaseVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 计算并更新采购订单本位币金额
     * <p>
     * 1. 计算订单本位币金额（提交时汇率 * 订单总金额）
     * 2. 更新版本表的 baseCurrencyAmount 字段
     * </p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void calcAndUpdateBaseCurrentAmount(BizPurchaseOrderVo purchaseOrderVo, Long versionId) {
        BizPurchaseOrderBaseVersion orderBaseVersion = super.getById(versionId);
        if (Objects.isNull(orderBaseVersion)) {
            throw new ServiceException(BusinessCenterErrorCode.E39538);
        }
        String currencyName = orderBaseVersion.getCurrencyName();
        BigDecimal submitDateRate = orderBaseVersion.getSubmitDateRate();
        if (Objects.isNull(currencyName) || Objects.isNull(submitDateRate)) {
            return;
        }
        Date rateDate = ObjectUtil.defaultIfNull(orderBaseVersion.getSubmitDate(), orderBaseVersion.getCreateTime());
        orderBaseVersion.setBaseCurrencyAmount(CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyName,
                orderBaseVersion.getTotalOrderAmount(), submitDateRate));
        // 更新订单本位币金额字段
        super.updateById(orderBaseVersion);
        List<BizPurchaseOrderProductVersion> productVersions = getProductVersionsByChangeOrderId(versionId);
        if (CollUtil.isNotEmpty(productVersions)) {
            productVersions.forEach(product -> {
                // 币种换算（使用固定汇率）
                product.setBaseCurrencyProductAmount(CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyName, product.getOrderPrice(),
                        submitDateRate));
                product.setBaseCurrencyUnitPrice(CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyName, product.getUnitPrice(),
                        submitDateRate));
            });
            // 更新产品本位币金额字段
            productVersionService.updateBatchById(productVersions);
        }
        // 计算费用本位币金额
        List<BizCostVersion> costVersionList = costVersionService.list(
                new LambdaQueryWrapper<BizCostVersion>().eq(BizCostVersion::getVersionId, versionId));
        if (CollUtil.isNotEmpty(costVersionList)) {
            Set<String> sourceCurrencies = costVersionList.stream()
                    .filter(cost -> ObjectUtil.isNotEmpty(cost.getCostAmount())
                            && cost.getCostAmount().compareTo(BigDecimal.ZERO) != 0)
                    .map(BizCostVersion::getCurrencyName)
                    .collect(Collectors.toSet());
            Map<String, BigDecimal> fixedCurrencyRates = CurrencyRateConvertUtil.getFixedCurrencyRates(sourceCurrencies,
                    currencyName, submitDateRate, rateDate);
            costVersionList.forEach(e -> e.setBaseCurrencyCostAmount(CurrencyRateConvertUtil.newRuleConvertByFixedRate(e.getCurrencyName(),
                    e.getCostAmount(), CurrencyRateConvertUtil.getFixedCurrencyRate(fixedCurrencyRates, e.getCurrencyName()))));
            // 更新费用本位币金额字段
            costVersionService.updateBatchById(costVersionList);
        }
    }

}
