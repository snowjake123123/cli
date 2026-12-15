package com.huake.erp.business.service.sale;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.huake.erp.business.dao.BizSaleChangeQuantityMapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.sale.BizExportOrderBaseVersionMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderCollectionPlan;
import com.huake.erp.business.entity.BizExportOrderFinance;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProductDetailRespVo;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizOrderDefinition;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.entity.purchase.version.BizCostVersion;
import com.huake.erp.business.entity.purchase.version.BizProductPackSnapshotVersion;
import com.huake.erp.business.entity.purchase.version.BizProductSkuSnapshotVersion;
import com.huake.erp.business.entity.purchase.version.BizProductSpuSnapshotVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderBaseVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderCollectionPlanVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderFinanceVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderProductVersion;
import com.huake.erp.business.entity.sale.version.BizExportOrderTradeVersion;
import com.huake.erp.business.entity.sale.version.BizOrderDefinitionVersion;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeQuantityDemand;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderCollectionPlanService;
import com.huake.erp.business.service.BizExportOrderFinanceService;
import com.huake.erp.business.service.BizExportOrderProcessService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.BizExportOrderTradeService;
import com.huake.erp.business.service.BizOrderDefinitionService;
import com.huake.erp.business.service.BizOrderLetterCreditService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizSaleOrderCompleteJudgeService;
import com.huake.erp.business.service.BizSaleQuotationSheetService;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.service.change.BizSaleChangeQuantityService;
import com.huake.erp.business.service.purchase.BizCostVersionService;
import com.huake.erp.business.service.purchase.BizProductPackSnapshotVersionService;
import com.huake.erp.business.service.purchase.BizProductSkuSnapshotVersionService;
import com.huake.erp.business.service.purchase.BizProductSpuSnapshotVersionService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.business.vo.req.BizExportOrderUpsertVo;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import com.huake.erp.business.vo.req.pd.snapshot.CommonSpuSnapshotConvertUtil;
import com.huake.erp.business.vo.req.sale.BizSaleOrderQuantityDelVerifyProductReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderQuantityDelVerifyReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderQuantityVerifyReqVo;
import com.huake.erp.business.vo.resp.BizExportOrderDetailVo;
import com.huake.erp.business.vo.resp.BizExportOrderVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdPackageService;
import com.huake.erp.product.vo.resp.PdHsInfoVo;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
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
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 历史版本-出口订单基础信息 服务类
 * <p>
 * 负责将出口订单版本数据保存到版本表中：
 * - 首次变更时快照原始状态作为 version 1
 * - 每次变更保存编辑后的出口订单详情到版本表
 * </p>
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Slf4j
@Service
public class BizExportOrderBaseVersionService extends ServiceImpl<BizExportOrderBaseVersionMapper, BizExportOrderBaseVersion> {

    @Resource
    private BizSaleChangeQuantityMapper saleChangeQuantityMapper;
    @Lazy
    @Resource
    private BizSaleChangeQuantityService saleChangeQuantityService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizExportOrderProcessService exportOrderProcessService;
    @Resource
    private BizSaleOrderCompleteJudgeService saleOrderCompleteJudgeService;
    @Resource
    private BizExportOrderProductService exportOrderProductService;
    @Resource
    private BizExportOrderTradeService exportOrderTradeService;
    @Resource
    private BizExportOrderFinanceService exportOrderFinanceService;
    @Resource
    private BizExportOrderCollectionPlanService exportOrderCollectionPlanService;
    @Resource
    private BizOrderDefinitionService orderDefinitionService;
    @Resource
    private BizOrderLetterCreditService bizOrderLetterCreditService;
    @Resource
    private BizCostService costService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private BizExportOrderProductVersionService productVersionService;
    @Resource
    private BizExportOrderTradeVersionService tradeVersionService;
    @Resource
    private BizExportOrderFinanceVersionService financeVersionService;
    @Resource
    private BizExportOrderCollectionPlanVersionService collectionPlanVersionService;
    @Resource
    private BizOrderDefinitionVersionService definitionVersionService;
    @Resource
    private BizCostVersionService costVersionService;
    @Resource
    private BizProductSpuSnapshotService spuSnapshotService;
    @Resource
    private BizProductSkuSnapshotService skuSnapshotService;
    @Resource
    private BizProductPackSnapshotService packSnapshotService;
    @Resource
    private BizProductSpuSnapshotVersionService spuSnapshotVersionService;
    @Resource
    private BizProductSkuSnapshotVersionService skuSnapshotVersionService;
    @Resource
    private BizProductPackSnapshotVersionService packSnapshotVersionService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private PdPackageService pdPackageService;
    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;
    @Resource
    private BizSaleQuotationSheetService quotationSheetService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysBaseDataService baseDataService;

    // ==================== 主入口 ====================

    /**
     * 保存出口订单变更版本
     * <p>
     * 首次变更（version==2）时：快照原始状态作为 version 1，然后保存编辑后的数据作为 version 2；
     * 后续变更时：仅保存编辑后的数据作为 version N。
     * 审批通过后，再将版本表中的数据覆盖更新到原出口订单及子表。
     * </p>
     *
     * @param versionId         变更单ID（作为版本表的关联ID）
     * @param version           版本号（首次变更为2）
     * @param originalVersionId 原始版本ID（首次变更时非 null）
     * @param orderId           原出口订单ID
     * @param exportOrderVo     编辑后的出口订单详情
     * @param exportBase        出口订单
     */
    public void saveChangeVersion(Long versionId, Integer version, Long originalVersionId,
                                  Long orderId, BizExportOrderUpsertVo exportOrderVo, BizExportOrderBase exportBase) {
        // 首次变更时，先快照原始订单状态作为 version 1
        if (originalVersionId != null) {
            snapshotCurrentOrderToVersion(orderId, originalVersionId);
        }
        // 保存编辑后的出口订单数据到版本表
        saveEditedOrderToVersion(orderId, versionId, version, exportOrderVo, exportBase);
    }

    // ==================== 编辑保存（saveEdited*）====================

    /**
     * 将编辑后的出口订单数据保存到版本表
     */
    private void saveEditedOrderToVersion(Long orderId, Long versionId, Integer version, BizExportOrderUpsertVo editVo, BizExportOrderBase exportBase) {
        // 变更沿用原单估值日期及原币兑本位币快照。
        editVo.getBase().setSubmitDate(ObjectUtil.defaultIfNull(exportBase.getSubmitDate(), exportBase.getCreateTime()));
        editVo.getBase().setSubmitDateRate(exportBase.getSubmitDateRate());
        // 设置订单金额本位币
        exportOrderBaseService.setAmount(editVo);
        // 1. 基础信息（从 VO + 原表合并）
        BizExportOrderBaseVersion orderBaseVersion = saveEditedBaseInfo(orderId, versionId, version, editVo, exportBase);
        // 2. 产品包装快照
        saveEditedPackSnapshots(orderId, versionId, editVo, exportBase);
        // 3. SPU/SKU 产品快照
        saveEditedProductSnapshots(orderId, versionId, editVo, exportBase);
        // 4. 产品信息
        saveEditedProducts(orderId, versionId, editVo, orderBaseVersion);
        // 5. 交易信息（从 VO + 原表合并）
        saveEditedTrade(orderId, versionId, editVo);
        // 6. 财务信息（从 VO + 原表合并）
        saveEditedFinance(orderId, versionId, editVo);
        // 7. 收款计划
        saveEditedCollectionPlans(orderId, versionId, editVo);
        // 8. 销售订单译文信息
        saveEditedDefinition(versionId, editVo);
        // 9. 费用信息
        saveEditedCosts(orderId, versionId, editVo, exportBase.getCurrencyName());
    }

    /**
     * 保存编辑后的基础信息到版本表
     * <p>将编辑VO的字段覆盖到从原表查出的基础信息上，形成完整的版本记录</p>
     */
    private BizExportOrderBaseVersion saveEditedBaseInfo(Long orderId, Long versionId, Integer version,
                                                         BizExportOrderUpsertVo editVo, BizExportOrderBase orderBase) {
        // 将 VO 中的编辑字段覆盖到原表数据上
        if (editVo.getBase() != null) {
            BeanUtils.copyProperties(editVo.getBase(), orderBase);
        }
        // 创建版本记录
        BizExportOrderBaseVersion baseVersion = new BizExportOrderBaseVersion();
        BeanUtils.copyProperties(orderBase, baseVersion);
        baseVersion.setVersionId(versionId);
        baseVersion.setVersion(version);
        baseVersion.setId(orderId);
        baseVersion.setSubmitDate(orderBase.getSubmitDate());
        baseVersion.setCreateTime(orderBase.getCreateTime());
        baseVersion.setUpdateTime(orderBase.getUpdateTime());
        save(baseVersion);
        return baseVersion;
    }

    /**
     * 保存编辑后的产品信息到版本表
     * <p>前端传入的是完整的产品列表（全量替换）</p>
     */
    private void saveEditedProducts(Long orderId, Long versionId, BizExportOrderUpsertVo editVo, BizExportOrderBaseVersion orderBaseVersion) {
        List<BizExportOrderProduct> products = editVo.getProducts();
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 设置产品的销售类型
        exportOrderBaseService.updateContinuationType(orderBaseVersion, products);
        List<BizExportOrderProduct> oldProducts = exportOrderProductService.getProductDetailListByOrderId(orderId);
        Map<Long, BizExportOrderProduct> oldProductMap = oldProducts.stream().collect(Collectors.toMap(BizExportOrderProduct::getId, Function.identity()));
        List<BizExportOrderProductVersion> productVersions = products.stream().map(p -> {
            if (p.getId() == null) {
                p.setId(IdWorker.getId());
            }
            BizExportOrderProductVersion pv = new BizExportOrderProductVersion();
            BeanUtils.copyProperties(p, pv);
            pv.setVersionId(versionId);
            pv.setId(IdWorker.getId());
            pv.setExportPdId(p.getId()); // 设置原表主键映射
            // 设置订单 ID
            pv.setExportOdId(orderId);
            BizExportOrderProduct oldProduct = oldProductMap.get(p.getId());
            if (oldProduct != null) {
                // 出入库数量从原表获取
                pv.setReceiptQuantity(oldProduct.getReceiptQuantity());
                pv.setNormalOutboundQuantity(oldProduct.getNormalOutboundQuantity());
            }
            return pv;
        }).collect(Collectors.toList());
        productVersionService.saveBatch(productVersions);
    }

    /**
     * 保存编辑后的 SPU/SKU 产品快照到版本表
     */
    private void saveEditedProductSnapshots(Long orderId, Long versionId, BizExportOrderUpsertVo editVo, BizExportOrderBase exportBase) {
        List<BizExportOrderProduct> products = editVo.getProducts();
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 1. 为新增产品生成快照 ID，并在原表生成快照
        List<BizExportOrderProduct> newProducts = products.stream()
                .filter(p -> p.getSpuSnapshotId() == null)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(newProducts)) {
            for (BizExportOrderProduct product : newProducts) {
                product.setSpuSnapshotId(IdWorker.getId());
            }
            List<BizProductSpuSnapshot> spuSnapshots = BeanUtil.copyToList(newProducts, BizProductSpuSnapshot.class);
            List<BizProductSkuSnapshot> skuSnapshots = BeanUtil.copyToList(newProducts, BizProductSkuSnapshot.class);
            spuSnapshotService.generateSnapshotWithAll(spuSnapshots, skuSnapshots, orderId, BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        }
        // 2. 将关联快照拷贝入版本
        snapshotProductSnapshots(orderId, versionId, exportBase);
    }

    /**
     * 保存编辑后的包装快照到版本表
     */
    private void saveEditedPackSnapshots(Long orderId, Long versionId, BizExportOrderUpsertVo editVo, BizExportOrderBase exportBase) {
        List<BizExportOrderProduct> products = editVo.getProducts();
        if (CollUtil.isEmpty(products)) {
            return;
        }
        Map<Long, BizProductPackSnapshot> existingSnapshotMap = new HashMap<>();
        List<Long> existingSnapshotIds = products.stream()
                .map(BizExportOrderProduct::getPackageSnapshotId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(existingSnapshotIds)) {
            List<BizProductPackSnapshot> existingSnapshots = packSnapshotService.listByIds(existingSnapshotIds);
            existingSnapshotMap = existingSnapshots.stream()
                    .collect(Collectors.toMap(BizProductPackSnapshot::getPdPackageSnapshotId, Function.identity(), (k1, k2) -> k1));
        }

        Map<Long, BizProductPackSnapshotVersion> existingVersionSnapshotMap = packSnapshotVersionService.list(
                        new LambdaQueryWrapper<BizProductPackSnapshotVersion>()
                                .eq(BizProductPackSnapshotVersion::getVersionId, versionId))
                .stream()
                .filter(snapshot -> snapshot.getPdPackageSnapshotId() != null)
                .collect(Collectors.toMap(BizProductPackSnapshotVersion::getPdPackageSnapshotId,
                        Function.identity(), (v1, v2) -> v1));
        packSnapshotVersionService.remove(new LambdaQueryWrapper<BizProductPackSnapshotVersion>()
                .eq(BizProductPackSnapshotVersion::getVersionId, versionId));
        Map<Long, BizProductPackSnapshotVersion> packVersionMap = new HashMap<>();
        for (BizExportOrderProduct product : products) {
            // 前端可能只回传了 packageSnapshotId，先从原快照恢复 pdPackageId，避免误清空包装
            if (product.getPdPackageId() == null && product.getPackageSnapshotId() != null) {
                BizProductPackSnapshot existing = existingSnapshotMap.get(product.getPackageSnapshotId());
                if (existing != null) {
                    product.setPdPackageId(existing.getPdPackageId());
                }
            }
            if (product.getPdPackageId() == null) {
                product.setPackageSnapshotId(null);
                continue;
            }
            Long snapshotId = product.getPackageSnapshotId();
            BizProductPackSnapshot existing = snapshotId == null ? null : existingSnapshotMap.get(snapshotId);
            if (snapshotId == null) {
                snapshotId = IdWorker.getId();
                product.setPackageSnapshotId(snapshotId);
            } else if (existing != null && !Objects.equals(product.getPdPackageId(), existing.getPdPackageId())) {
                snapshotId = IdWorker.getId();
                product.setPackageSnapshotId(snapshotId);
                existing = null;
            }
            BizProductPackSnapshotVersion versionSnapshot = existingVersionSnapshotMap.get(snapshotId);
            if (versionSnapshot != null && !Objects.equals(product.getPdPackageId(), versionSnapshot.getPdPackageId())) {
                versionSnapshot = null;
            }
            BizProductPackSnapshotVersion packVersion = buildPackSnapshotVersion(versionId, orderId, snapshotId,
                    product, existing, versionSnapshot, exportBase);
            packVersionMap.put(snapshotId, packVersion);
        }
        if (CollUtil.isNotEmpty(packVersionMap)) {
            packSnapshotVersionService.saveBatch(new ArrayList<>(packVersionMap.values()));
        }
    }

    /**
     * 构建版本包装快照，不修改原表快照
     */
    private BizProductPackSnapshotVersion buildPackSnapshotVersion(Long versionId, Long orderId, Long snapshotId,
                                                                   BizExportOrderProduct product, BizProductPackSnapshot existingSnapshot,
                                                                   BizProductPackSnapshotVersion existingVersionSnapshot,
                                                                   BizExportOrderBase exportBase) {
        BizProductPackSnapshotVersion packVersion = new BizProductPackSnapshotVersion();
        if (existingVersionSnapshot != null) {
            BeanUtils.copyProperties(existingVersionSnapshot, packVersion);
        } else if (existingSnapshot != null && Objects.equals(product.getPdPackageId(), existingSnapshot.getPdPackageId())) {
            BeanUtils.copyProperties(existingSnapshot, packVersion);
        } else {
            PdPackage pdPackage = pdPackageService.getById(product.getPdPackageId());
            if (pdPackage == null) {
                throw new ServiceException(BusinessCenterErrorCode.E39450);
            }
            BeanUtils.copyProperties(pdPackage, packVersion);
            packVersion.setOrgId(exportBase.getOrgId());
            packVersion.setTenantId(exportBase.getTenantId());
        }
        packVersion.setId(IdWorker.getId());
        packVersion.setVersionId(versionId);
        packVersion.setPdPackageSnapshotId(snapshotId);
        packVersion.setOrderId(orderId);
        packVersion.setOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        packVersion.setPdPackageId(product.getPdPackageId());
        applyPackFieldsFromProduct(packVersion, product);
        if (packVersion.getOrgId() == null) {
            packVersion.setOrgId(exportBase.getOrgId());
        }
        if (packVersion.getTenantId() == null) {
            packVersion.setTenantId(exportBase.getTenantId());
        }
        return packVersion;
    }

    private void applyPackFieldsFromProduct(BizProductPackSnapshotVersion packVersion, BizExportOrderProduct product) {
        if (product.getPackageModes() != null) {
            packVersion.setPackageModes(product.getPackageModes());
        }
        if (product.getPackageCount() != null) {
            packVersion.setPackageCount(product.getPackageCount());
        }
        if (product.getPackageUnit() != null) {
            packVersion.setPackageUnit(product.getPackageUnit());
        }
        if (product.getMeterUnitName() != null) {
            packVersion.setMeterUnitName(product.getMeterUnitName());
        }
        if (product.getNetWeight() != null) {
            packVersion.setNetWeight(product.getNetWeight());
        }
        if (product.getNetWeightUnit() != null) {
            packVersion.setNetWeightUnit(product.getNetWeightUnit());
        }
        if (product.getGrossWeight() != null) {
            packVersion.setGrossWeight(product.getGrossWeight());
        }
        if (product.getGrossWeightUnit() != null) {
            packVersion.setGrossWeightUnit(product.getGrossWeightUnit());
        }
        if (product.getPackageNetWeight() != null) {
            packVersion.setPackageNetWeight(product.getPackageNetWeight());
        }
        if (product.getPackageNetWeightUnit() != null) {
            packVersion.setPackageNetWeightUnit(product.getPackageNetWeightUnit());
        }
        if (product.getPackageGrossWeight() != null) {
            packVersion.setPackageGrossWeight(product.getPackageGrossWeight());
        }
        if (product.getPackageGrossWeightUnit() != null) {
            packVersion.setPackageGrossWeightUnit(product.getPackageGrossWeightUnit());
        }
        if (product.getLength() != null) {
            packVersion.setLength(product.getLength());
        }
        if (product.getWidth() != null) {
            packVersion.setWidth(product.getWidth());
        }
        if (product.getHeight() != null) {
            packVersion.setHeight(product.getHeight());
        }
        if (product.getVolume() != null) {
            packVersion.setVolume(product.getVolume());
        }
        if (product.getLengthUnitName() != null) {
            packVersion.setLengthUnitName(product.getLengthUnitName());
        }
        if (product.getVolumeUnitName() != null) {
            packVersion.setVolumeUnitName(product.getVolumeUnitName());
        }
    }

    /**
     * 保存编辑后的交易信息到版本表
     * <p>先从原表读取完整交易记录，再用 VO 覆盖编辑字段</p>
     */
    private void saveEditedTrade(Long orderId, Long versionId, BizExportOrderUpsertVo editVo) {
        if (editVo.getTrade() == null) {
            return;
        }
        // 从原表获取完整交易信息
        BizExportOrderTrade trade = exportOrderTradeService.getTradeByExportOrdId(orderId);
        if (trade == null) {
            trade = new BizExportOrderTrade();
            trade.setExportOdId(orderId);
        }
        // 用 VO 覆盖编辑字段
        BeanUtils.copyProperties(editVo.getTrade(), trade);
        // 创建版本记录
        BizExportOrderTradeVersion tradeVersion = new BizExportOrderTradeVersion();
        BeanUtils.copyProperties(trade, tradeVersion);
        tradeVersion.setVersionId(versionId);
        tradeVersion.setId(IdWorker.getId());
        tradeVersionService.save(tradeVersion);
    }

    /**
     * 保存编辑后的财务信息到版本表
     * <p>先从原表读取完整财务记录，再用 VO 覆盖编辑字段</p>
     */
    private void saveEditedFinance(Long orderId, Long versionId, BizExportOrderUpsertVo editVo) {
        if (editVo.getFinance() == null) {
            return;
        }
        // 从原表获取完整财务信息
        BizExportOrderFinance finance = exportOrderFinanceService.getFinanceByExportOrdId(orderId);
        if (finance == null) {
            finance = new BizExportOrderFinance();
            finance.setExportOdId(orderId);
        }
        // 用 VO 覆盖编辑字段
        BeanUtils.copyProperties(editVo.getFinance(), finance);
        // 创建版本记录
        BizExportOrderFinanceVersion financeVersion = new BizExportOrderFinanceVersion();
        BeanUtils.copyProperties(finance, financeVersion);
        financeVersion.setVersionId(versionId);
        financeVersion.setId(IdWorker.getId());
        financeVersionService.save(financeVersion);
    }

    /**
     * 保存编辑后的收款计划到版本表
     * <p>前端传入的是完整的收款计划列表（全量替换）</p>
     */
    private void saveEditedCollectionPlans(Long orderId, Long versionId, BizExportOrderUpsertVo editVo) {
        List<BizExportOrderCollectionPlan> plans = editVo.getCollectionPlans();
        if (CollUtil.isEmpty(plans)) {
            return;
        }
        List<BizExportOrderCollectionPlanVersion> planVersions = plans.stream().map(p -> {
            BizExportOrderCollectionPlanVersion pv = new BizExportOrderCollectionPlanVersion();
            BeanUtils.copyProperties(p, pv);
            pv.setVersionId(versionId);
            pv.setExportOdId(orderId);
            pv.setId(IdWorker.getId());
            return pv;
        }).collect(Collectors.toList());
        collectionPlanVersionService.saveBatch(planVersions);
    }

    /**
     * 保存编辑后的销售订单译文信息到版本表
     */
    private void saveEditedDefinition(Long versionId, BizExportOrderUpsertVo editVo) {
        BizOrderDefinition definition = editVo.getDefinition();
        if (definition == null) {
            return;
        }
        BizOrderDefinitionVersion definitionVersion = new BizOrderDefinitionVersion();
        BeanUtils.copyProperties(definition, definitionVersion);
        definitionVersion.setVersionId(versionId);
        definitionVersion.setDefinitionId(IdWorker.getId());
        definitionVersionService.save(definitionVersion);
    }

    /**
     * 保存编辑后的费用信息到版本表
     * <p>BizCostManageVo 是增量模式，需要与原费用列表合并后保存</p>
     */
    private void saveEditedCosts(Long orderId, Long versionId, BizExportOrderUpsertVo editVo,
            String fixedCurrency) {
        BizCostManageVo costManageVo = editVo.getCost();
        List<BizCost> currentCosts = costService.getCostListByBillId(orderId);
        if (currentCosts == null) {
            currentCosts = new ArrayList<>();
        }
        if (costManageVo != null) {
            currentCosts = mergeCostChanges(currentCosts, costManageVo, fixedCurrency,
                    editVo.getBase().getSubmitDateRate(), editVo.getBase().getSubmitDate());
        }
        if (CollUtil.isEmpty(currentCosts)) {
            return;
        }
        List<BizCostVersion> costVersions = currentCosts.stream().map(cost -> {
            BizCostVersion cv = new BizCostVersion();
            BeanUtils.copyProperties(cost, cv);
            cv.setVersionId(versionId);
            cv.setBillId(orderId);
            cv.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            cv.setId(IdWorker.getId());
            return cv;
        }).collect(Collectors.toList());
        costVersionService.saveBatch(costVersions);
    }

    /**
     * 提交时同步出口合同金额及本位币金额，不依赖页面延迟保存头合计。
     *
     * @param exportOrderVo 提交的出口订单数据
     * @param versionId 变更版本ID
     */
    public void calcAndUpdateExportBaseCurrentAmount(BizExportOrderUpsertVo exportOrderVo, Long versionId) {
        // 1. 校验版本并按原汇率规则计算本位币金额。
        BizExportOrderBaseVersion orderBaseVersion = super.getById(versionId);
        if (Objects.isNull(orderBaseVersion)) {
            throw new ServiceException(BusinessCenterErrorCode.E39560);
        }
        exportOrderVo.getBase().setCurrencyName(orderBaseVersion.getCurrencyName());
        exportOrderVo.getBase().setSubmitDateRate(orderBaseVersion.getSubmitDateRate());
        exportOrderVo.getBase().setSubmitDate(orderBaseVersion.getSubmitDate());
        exportOrderBaseService.setAmount(exportOrderVo);
        // 2. 合同金额与本位币金额在提交事务中一起同步，避免沿用草稿旧合计。
        orderBaseVersion.setTotalProductAmount(exportOrderVo.getBase().getTotalProductAmount());
        orderBaseVersion.setTotalExpensesAmount(exportOrderVo.getBase().getTotalExpensesAmount());
        orderBaseVersion.setTotalOrderAmount(exportOrderVo.getBase().getTotalOrderAmount());
        orderBaseVersion.setBaseCurrencyOrderAmount(exportOrderVo.getBase().getBaseCurrencyOrderAmount());
        orderBaseVersion.setBaseCurrencyTotalExpensesAmount(exportOrderVo.getBase().getBaseCurrencyTotalExpensesAmount());
        orderBaseVersion.setBaseCurrencyTotalProductAmount(exportOrderVo.getBase().getBaseCurrencyTotalProductAmount());
        super.updateById(orderBaseVersion);
        // 3. 按版本产品同步本位币金额，不改变合同单价或手工金额。
        List<BizExportOrderProductVersion> productVersions = productVersionService.list(
                new LambdaQueryWrapper<BizExportOrderProductVersion>()
                        .eq(BizExportOrderProductVersion::getVersionId, versionId));
        Map<Long, BizExportOrderProduct> productMap = exportOrderVo.getProducts().stream()
                .collect(Collectors.toMap(BizExportOrderProduct::getId, Function.identity()));
        if (CollUtil.isNotEmpty(productVersions)) {
            productVersions.forEach(p -> {
                BizExportOrderProduct product = productMap.get(p.getId());
                if (product != null) {
                    p.setBaseCurrencyOrderAmount(product.getBaseCurrencyOrderAmount());
                }
            });
            productVersionService.updateBatchById(productVersions);
        }
        log.info("出口变更金额已同步，versionId={}，totalOrderAmount={}", versionId, orderBaseVersion.getTotalOrderAmount());
    }


    /**
     * 将 BizCostManageVo 的增量变更合并到当前费用列表，得到最终状态
     */
    private List<BizCost> mergeCostChanges(List<BizCost> currentCosts, BizCostManageVo costManageVo,
            String fixedCurrency, BigDecimal submitDateRate, Date rateDate) {
        // 1. 删除
        Set<Long> deleteIds = costManageVo.getDeleteCostIds() != null
                ? CollUtil.newHashSet(costManageVo.getDeleteCostIds()) : CollUtil.newHashSet();
        List<BizCost> result = currentCosts.stream()
                .filter(c -> !deleteIds.contains(c.getId()))
                .collect(Collectors.toList());

        // 2. 编辑
        if (CollUtil.isNotEmpty(costManageVo.getEditCosts())) {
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

    // ==================== 原始快照（snapshot*）====================

    /**
     * 将出口订单当前状态快照到版本表（从原表读取）
     */
    private void snapshotCurrentOrderToVersion(Long orderId, Long versionId) {
        BizExportOrderBase exportBase = exportOrderBaseService.checkAndGetOrder(orderId);
        // 1、基础信息
        snapshotBaseInfo(orderId, versionId, exportBase);
        // 2、产品包装快照
        snapshotPackSnapshots(orderId, versionId);
        // 3、SPI/SKU产品快照
        snapshotProductSnapshots(orderId, versionId, exportBase);
        // 4、产品信息
        snapshotProducts(orderId, versionId);
        // 5、交易信息
        snapshotTrade(orderId, versionId);
        // 6、财务信息
        snapshotFinance(orderId, versionId);
        // 7、付款计划
        snapshotCollectionPlans(orderId, versionId);
        // 8、销售订单译文信息
        snapshotDefinition(orderId, versionId);
        // 9、费用信息
        snapshotCosts(orderId, versionId);
    }

    /**
     * 将出口订单基本信息快照到版本表
     */
    private void snapshotBaseInfo(Long orderId, Long versionId, BizExportOrderBase orderBase) {
        BizExportOrderBaseVersion baseVersion = new BizExportOrderBaseVersion();
        BeanUtils.copyProperties(orderBase, baseVersion);
        baseVersion.setVersionId(versionId);
        baseVersion.setVersion(1);
        baseVersion.setId(orderId);
        save(baseVersion);
    }

    /**
     * 将出口订单产品快照到版本表
     */
    private void snapshotProducts(Long orderId, Long versionId) {
        List<BizExportOrderProduct> products = exportOrderProductService.getProductDetailListByOrderId(orderId);
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<BizExportOrderProductVersion> productVersions = products.stream().map(p -> {
            BizExportOrderProductVersion pv = new BizExportOrderProductVersion();
            BeanUtils.copyProperties(p, pv);
            pv.setVersionId(versionId);
            pv.setId(IdWorker.getId());
            pv.setExportPdId(p.getId());
            return pv;
        }).collect(Collectors.toList());
        productVersionService.saveBatch(productVersions);
    }

    /**
     * 将出口订单交易信息快照到版本表
     */
    private void snapshotTrade(Long orderId, Long versionId) {
        BizExportOrderTrade trade = exportOrderTradeService.getTradeByExportOrdId(orderId);
        if (trade == null) {
            return;
        }
        BizExportOrderTradeVersion tradeVersion = new BizExportOrderTradeVersion();
        BeanUtils.copyProperties(trade, tradeVersion);
        tradeVersion.setVersionId(versionId);
        tradeVersion.setId(IdWorker.getId());
        tradeVersionService.save(tradeVersion);
    }

    /**
     * 将出口订单财务信息快照到版本表
     */
    private void snapshotFinance(Long orderId, Long versionId) {
        BizExportOrderFinance finance = exportOrderFinanceService.getFinanceByExportOrdId(orderId);
        if (finance == null) {
            return;
        }
        BizExportOrderFinanceVersion financeVersion = new BizExportOrderFinanceVersion();
        BeanUtils.copyProperties(finance, financeVersion);
        financeVersion.setVersionId(versionId);
        financeVersion.setId(IdWorker.getId());
        financeVersionService.save(financeVersion);
    }

    /**
     * 将出口订单收款计划快照到版本表
     */
    private void snapshotCollectionPlans(Long orderId, Long versionId) {
        List<BizExportOrderCollectionPlan> plans = exportOrderCollectionPlanService.getCollectionPlanByExportOrdId(orderId);
        if (CollUtil.isEmpty(plans)) {
            return;
        }
        List<BizExportOrderCollectionPlanVersion> planVersions = plans.stream().map(p -> {
            BizExportOrderCollectionPlanVersion pv = new BizExportOrderCollectionPlanVersion();
            BeanUtils.copyProperties(p, pv);
            pv.setVersionId(versionId);
            pv.setId(IdWorker.getId());
            return pv;
        }).collect(Collectors.toList());
        collectionPlanVersionService.saveBatch(planVersions);
    }

    /**
     * 将出口订单销售订单译文信息快照到版本表
     */
    private void snapshotDefinition(Long orderId, Long versionId) {
        BizOrderDefinition definition = orderDefinitionService.getDefinition(orderId);
        if (definition == null) {
            return;
        }
        BizOrderDefinitionVersion definitionVersion = new BizOrderDefinitionVersion();
        BeanUtils.copyProperties(definition, definitionVersion);
        definitionVersion.setVersionId(versionId);
        definitionVersion.setDefinitionId(IdWorker.getId());
        definitionVersionService.save(definitionVersion);
    }

    /**
     * 将出口订单费用信息快照到版本表
     */
    private void snapshotCosts(Long orderId, Long versionId) {
        List<BizCost> costs = costService.getCostListByBillId(orderId);
        if (CollUtil.isEmpty(costs)) {
            return;
        }
        List<BizCostVersion> costVersions = costs.stream().map(cost -> {
            BizCostVersion cv = new BizCostVersion();
            BeanUtils.copyProperties(cost, cv);
            cv.setVersionId(versionId);
            cv.setId(IdWorker.getId());
            return cv;
        }).collect(Collectors.toList());
        costVersionService.saveBatch(costVersions);
    }

    // ==================== 版本应用（审批通过后覆盖）====================

    /**
     * 将版本表中的变更数据覆盖更新到原出口订单及子表
     * <p>
     * 审批通过后调用，将变更单保存的版本数据同步到原表，完成订单变更。
     * </p>
     *
     * @param versionId 变更单ID（版本表的关联键）
     * @param orderId   原出口订单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void applyVersionToOrder(Long versionId, Long orderId) {
        // 1. 覆盖产品信息
        applyProducts(versionId, orderId);
        // 2. 覆盖基础信息
        applyBaseInfo(versionId, orderId);
        // 3. 覆盖 SPU/SKU 产品快照
        applySpuSkuSnapshots(versionId, orderId);
        // 4. 覆盖产品包装快照
        applyPackSnapshots(versionId, orderId);
        // 5. 覆盖交易信息
        applyTrade(versionId, orderId);
        // 6. 覆盖财务信息
        applyFinance(versionId, orderId);
        // 7. 覆盖收款计划
        applyCollectionPlans(versionId, orderId);
        // 8. 覆盖销售订单译文信息
        applyDefinition(versionId, orderId);
        // 9. 覆盖费用信息
        applyCosts(versionId, orderId);
    }

    /**
     * 覆盖基础信息：从版本表读取 → 写入原表
     */
    @SuppressWarnings("unchecked")
    private void applyBaseInfo(Long versionId, Long orderId) {
        BizExportOrderBaseVersion baseVersion = getOne(
                new LambdaQueryWrapper<BizExportOrderBaseVersion>()
                        .eq(BizExportOrderBaseVersion::getVersionId, versionId));
        if (baseVersion == null) {
            log.warn("覆盖基础信息时未找到版本数据，versionId:{}", versionId);
            return;
        }
        saleChangeQuantityMapper.applyExportBaseContract(versionId, orderId, SecurityUtil.getSimpleUser().getOrgId());
        // 入库、出库、收款和开票数据使用当前正式销售单的值；变更版本只更新明确列出的合同字段。
        BizExportOrderBase orderBase = exportOrderBaseService.checkAndGetOrder(orderId);
        List<BizExportOrderProduct> products = exportOrderProductService.getProductBaseListByOrderId(orderId);
        exportOrderProcessService.setReceiptStatus(orderBase);
        exportOrderProcessService.setEntryStatusAndShipmentShatus(orderBase, products);
        exportOrderProcessService.setOrderStatus(orderBase, products);
        exportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                .eq(BizExportOrderBase::getId, orderId)
                .set(BizExportOrderBase::getReceiptStatus, orderBase.getReceiptStatus())
                .set(BizExportOrderBase::getWarehousingStatus, orderBase.getWarehousingStatus())
                .set(BizExportOrderBase::getShipmentStatus, orderBase.getShipmentStatus())
                .set(BizExportOrderBase::getDocumentStatus, orderBase.getDocumentStatus()));
        saleOrderCompleteJudgeService.judgeExport(orderId);
    }

    /**
     * 覆盖产品信息：先删除原表产品记录，再从版本表批量写入
     * <p>
     * 参考采购订单实现，恢复原产品行 ID，确保产品 ID 与其他关联数据的引用不会断裂。
     * 新增产品（exportPdId 为空）生成新 ID。
     * </p>
     */
    private void applyProducts(Long versionId, Long orderId) {
        List<BizExportOrderProductVersion> productVersions = productVersionService.list(
                new LambdaQueryWrapper<BizExportOrderProductVersion>()
                        .eq(BizExportOrderProductVersion::getVersionId, versionId));
        List<BizExportOrderProduct> current = exportOrderProductService.getProductDetailListByOrderId(orderId);
        Set<Long> retainedIds = productVersions.stream().map(BizExportOrderProductVersion::getExportPdId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        List<Long> removedIds = current.stream().map(BizExportOrderProduct::getId)
                .filter(id -> !retainedIds.contains(id)).toList();
        if (!removedIds.isEmpty()) {
            exportOrderProductService.removeByIds(removedIds);
        }
        // 在原销售产品行更新合同字段，不删除重建，也不覆盖当前已出库、已入库及开票数据。
        saleChangeQuantityMapper.applyExportProductContracts(versionId, orderId);
        Set<Long> currentIds = current.stream().map(BizExportOrderProduct::getId).collect(Collectors.toSet());
        List<BizExportOrderProduct> added = productVersions.stream()
                .filter(pv -> pv.getExportPdId() == null || !currentIds.contains(pv.getExportPdId()))
                .map(pv -> {
                    BizExportOrderProduct product = new BizExportOrderProduct();
                    BeanUtils.copyProperties(pv, product);
                    product.setId(pv.getExportPdId());
                    product.setExportOdId(orderId);
                    return product;
                }).toList();
        if (!added.isEmpty()) {
            exportOrderProductService.saveBatch(added);
        }
    }

    /**
     * 覆盖交易信息：先查原表保留主键，用版本数据覆盖后 saveOrUpdate
     */
    private void applyTrade(Long versionId, Long orderId) {
        BizExportOrderTradeVersion tradeVersion = tradeVersionService.getOne(
                new LambdaQueryWrapper<BizExportOrderTradeVersion>()
                        .eq(BizExportOrderTradeVersion::getVersionId, versionId));
        if (tradeVersion == null) {
            return;
        }
        // 查原表，保留主键 ID 实现 saveOrUpdate
        BizExportOrderTrade trade = exportOrderTradeService.getTradeByExportOrdId(orderId);
        if (trade == null) {
            trade = new BizExportOrderTrade();
            trade.setExportOdId(orderId);
        }
        Long tradeId = trade.getId();
        BeanUtils.copyProperties(tradeVersion, trade);
        trade.setId(tradeId);
        trade.setExportOdId(orderId);
        exportOrderTradeService.saveOrUpdate(trade);
    }

    /**
     * 覆盖财务信息：先查原表保留主键，用版本数据覆盖后 saveOrUpdate
     */
    private void applyFinance(Long versionId, Long orderId) {
        BizExportOrderFinanceVersion financeVersion = financeVersionService.getOne(
                new LambdaQueryWrapper<BizExportOrderFinanceVersion>()
                        .eq(BizExportOrderFinanceVersion::getVersionId, versionId));
        if (financeVersion == null) {
            return;
        }
        // 查原表，保留主键 ID 实现 saveOrUpdate
        BizExportOrderFinance finance = exportOrderFinanceService.getFinanceByExportOrdId(orderId);
        if (finance == null) {
            finance = new BizExportOrderFinance();
            finance.setExportOdId(orderId);
        }
        Long financeId = finance.getId();
        BeanUtils.copyProperties(financeVersion, finance);
        finance.setId(financeId);
        finance.setExportOdId(orderId);
        exportOrderFinanceService.saveOrUpdate(finance);
    }

    /**
     * 覆盖收款计划：先删除原表，再从版本表批量写入
     */
    private void applyCollectionPlans(Long versionId, Long orderId) {
        List<BizExportOrderCollectionPlanVersion> planVersions = collectionPlanVersionService.list(
                new LambdaQueryWrapper<BizExportOrderCollectionPlanVersion>()
                        .eq(BizExportOrderCollectionPlanVersion::getVersionId, versionId));
        // 先删除原表收款计划（无论版本表是否有数据，都要先删，再按版本表补回）
        exportOrderCollectionPlanService.remove(new LambdaQueryWrapper<BizExportOrderCollectionPlan>()
                .eq(BizExportOrderCollectionPlan::getExportOdId, orderId));
        if (CollUtil.isEmpty(planVersions)) {
            return;
        }
        // 从版本数据写入原表
        List<BizExportOrderCollectionPlan> plans = planVersions.stream().map(pv -> {
            BizExportOrderCollectionPlan p = new BizExportOrderCollectionPlan();
            BeanUtils.copyProperties(pv, p);
            p.setId(IdWorker.getId());
            p.setExportOdId(orderId);
            return p;
        }).collect(Collectors.toList());
        exportOrderCollectionPlanService.saveBatch(plans);
    }

    /**
     * 覆盖销售订单译文信息：先查原表保留主键，用版本数据覆盖后 saveOrUpdate
     * <p>与收款计划（applyCollectionPlans）保持对称：变更单中已删除译文（无版本数据）时，同步清除原单译文。</p>
     */
    private void applyDefinition(Long versionId, Long orderId) {
        BizOrderDefinitionVersion definitionVersion = definitionVersionService.getOne(
                new LambdaQueryWrapper<BizOrderDefinitionVersion>()
                        .eq(BizOrderDefinitionVersion::getVersionId, versionId));
        BizOrderDefinition definition = orderDefinitionService.getDefinition(orderId);
        // 变更单中已无译文数据（如删除收款方式后释义被清空），同步清除原单译文
        if (definitionVersion == null) {
            if (definition != null) {
                orderDefinitionService.removeById(definition.getDefinitionId());
            }
            return;
        }
        if (definition == null) {
            definition = new BizOrderDefinition();
            definition.setOrderId(orderId);
        }
        Long definitionId = definition.getDefinitionId();
        BeanUtils.copyProperties(definitionVersion, definition);
        definition.setDefinitionId(definitionId);
        definition.setOrderId(orderId);
        orderDefinitionService.saveOrUpdate(definition);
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

    /**
     * 覆盖 SPU/SKU 产品快照：先删除原表 → 再从版本表重建
     * <p>
     * 保持版本表中的 spuSnapshotId 和 skuSnapshotId 不变，
     * 确保产品表（biz_export_order_product）中的 skuSnapshotId 引用不会断裂。
     * </p>
     *
     * @param versionId 版本ID
     * @param orderId   原出口订单ID
     */
    private void applySpuSkuSnapshots(Long versionId, Long orderId) {
        // 1. 查询版本表中的 SPU 快照
        List<BizProductSpuSnapshotVersion> spuVersions = spuSnapshotVersionService.list(
                new LambdaQueryWrapper<BizProductSpuSnapshotVersion>()
                        .eq(BizProductSpuSnapshotVersion::getVersionId, versionId));
        if (CollUtil.isEmpty(spuVersions)) {
            return;
        }
        // 共享快照保留原ID，不删除被历史单据引用的SPU及SKU。
        // 3. 从版本表重建 SPU 快照，保持原始 spuSnapshotId 不变
        List<BizProductSpuSnapshot> newSpuList = spuVersions.stream().map(sv -> {
            BizProductSpuSnapshot spu = new BizProductSpuSnapshot();
            BeanUtils.copyProperties(sv, spu);
            spu.setSpuSnapshotId(sv.getSpuSnapshotId());
//            spu.setSnapshotOrderId(orderId);
            return spu;
        }).collect(Collectors.toList());
        spuSnapshotService.saveOrUpdateBatch(newSpuList);

        // 4. 从版本表重建 SKU 快照，保持原始 skuSnapshotId 和 spuSnapshotId 不变
        List<Long> versionSpuIds = spuVersions.stream()
                .map(BizProductSpuSnapshotVersion::getSpuSnapshotId)
                .collect(Collectors.toList());
        List<BizProductSkuSnapshotVersion> skuVersions = skuSnapshotVersionService.list(
                new LambdaQueryWrapper<BizProductSkuSnapshotVersion>()
                        .eq(BizProductSkuSnapshotVersion::getVersionId, versionId)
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
     * 确保产品表（biz_export_order_product）中的 packageSnapshotId 引用不会断裂。
     * </p>
     *
     * @param versionId 版本ID
     * @param orderId   原出口订单ID
     */
    private void applyPackSnapshots(Long versionId, Long orderId) {
        // 1. 查询版本表中的包装快照
        List<BizProductPackSnapshotVersion> packVersions = packSnapshotVersionService.list(
                new LambdaQueryWrapper<BizProductPackSnapshotVersion>()
                        .eq(BizProductPackSnapshotVersion::getVersionId, versionId));
        if (CollUtil.isEmpty(packVersions)) {
            return;
        }
        // 历史入库、出运等单据可能仍引用这些包装快照，因此按原ID更新，不先删除全部包装。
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
     * 删除版本表中的相关数据 (内销/出口通用概念)
     * <p>
     * 注意：基础信息和费用信息有逻辑删除字段（delete_flag），需要使用 Mapper 层物理删除；
     * 其他版本表无逻辑删除字段，直接使用 remove 方法即可。
     * </p>
     *
     * @param versionId 变更单版本ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteVersionData(Long versionId) {
        // 基础信息（有逻辑删除，需要物理删除）
        baseMapper.physicalDeleteByVersionId(versionId);
        // 产品及快照、包装方式快照（无逻辑删除）
        deleteProductAndVersionSnapshot(versionId);
        // 交易信息（无逻辑删除）
        tradeVersionService.remove(new LambdaQueryWrapper<BizExportOrderTradeVersion>()
                .eq(BizExportOrderTradeVersion::getVersionId, versionId));
        // 财务信息（无逻辑删除）
        financeVersionService.remove(new LambdaQueryWrapper<BizExportOrderFinanceVersion>()
                .eq(BizExportOrderFinanceVersion::getVersionId, versionId));
        // 收款计划（无逻辑删除）
        collectionPlanVersionService.remove(new LambdaQueryWrapper<BizExportOrderCollectionPlanVersion>()
                .eq(BizExportOrderCollectionPlanVersion::getVersionId, versionId));
        // 出口订单销售订单译文信息（无逻辑删除）
        definitionVersionService.remove(new LambdaQueryWrapper<BizOrderDefinitionVersion>()
                .eq(BizOrderDefinitionVersion::getVersionId, versionId));
        // 费用信息（有逻辑删除，需要物理删除）
        costVersionService.deleteByVersionId(versionId);
    }

    private void deleteProductAndVersionSnapshot(Long versionId) {
        productVersionService.remove(new LambdaQueryWrapper<BizExportOrderProductVersion>()
                .eq(BizExportOrderProductVersion::getVersionId, versionId));

        packSnapshotVersionService.remove(new LambdaQueryWrapper<BizProductPackSnapshotVersion>()
                .eq(BizProductPackSnapshotVersion::getVersionId, versionId));
    }

    /**
     * 根据版本ID获取出口订单版本的详细快照信息
     *
     * @param versionId 版本ID (即 BizSaleOrderChange.id)
     * @return 详细版本信息
     */
    public BizExportOrderDetailVo getExportDetailByVersionId(Long versionId) {
        // 1. 获取主表版本信息
        BizExportOrderBaseVersion baseVersion = getOne(new LambdaQueryWrapper<BizExportOrderBaseVersion>()
                .eq(BizExportOrderBaseVersion::getVersionId, versionId));
        if (baseVersion == null) {
            return null;
        }
        BizExportOrderDetailVo detailVo = new BizExportOrderDetailVo();
        BizExportOrderVo orderVo = new BizExportOrderVo();
        BeanUtils.copyProperties(baseVersion, orderVo);
        // 填充出口订单基础信息详情
        buildVersionBaseDetail(orderVo, baseVersion);

        detailVo.setBase(orderVo);

        // 2. 获取产品列表（使用统一的构建方法，确保快照信息正确填充）
        List<BizExportOrderProductDetailRespVo> productDetails = getVersionProductDetails(versionId);
        detailVo.setProducts(productDetails);

        // 3. 获取费用列表
        detailVo.setCosts(convertCostVersions(costVersionService.list(
                new LambdaQueryWrapper<BizCostVersion>()
                        .eq(BizCostVersion::getVersionId, versionId))));

        // 4. 获取交易信息
        BizExportOrderTradeVersion tradeVersion = tradeVersionService.getOne(
                new LambdaQueryWrapper<BizExportOrderTradeVersion>()
                        .eq(BizExportOrderTradeVersion::getVersionId, versionId));
        if (tradeVersion != null) {
            BizExportOrderTrade trade = new BizExportOrderTrade();
            BeanUtils.copyProperties(tradeVersion, trade);
            detailVo.setTrade(trade);
        }

        // 5. 获取财务信息
        BizExportOrderFinanceVersion financeVersion = financeVersionService.getOne(
                new LambdaQueryWrapper<BizExportOrderFinanceVersion>()
                        .eq(BizExportOrderFinanceVersion::getVersionId, versionId));
        if (financeVersion != null) {
            BizExportOrderFinance finance = new BizExportOrderFinance();
            BeanUtils.copyProperties(financeVersion, finance);
            detailVo.setFinance(finance);
        }

        // 6. 获取收款计划
        detailVo.setCollectionPlans(convertCollectionPlanVersions(collectionPlanVersionService.list(
                new LambdaQueryWrapper<BizExportOrderCollectionPlanVersion>()
                        .eq(BizExportOrderCollectionPlanVersion::getVersionId, versionId))));

        // 7. 订单译文
        BizOrderDefinitionVersion definitionVersion = definitionVersionService.getOne(
                new LambdaQueryWrapper<BizOrderDefinitionVersion>()
                        .eq(BizOrderDefinitionVersion::getVersionId, versionId));
        if (definitionVersion != null) {
            BizOrderDefinition definition = new BizOrderDefinition();
            BeanUtils.copyProperties(definitionVersion, definition);
            detailVo.setDefinition(definition);
        }

        return detailVo;
    }

    private void buildVersionBaseDetail(BizExportOrderVo orderVo, BizExportOrderBaseVersion baseVersion) {
        // 查询上游单据的结算方式
        if (Objects.nonNull(orderVo.getSourceOrderId())) {
            DownListVo clearingFormById =
                    quotationSheetService.getClearingFormById(baseVersion.getSourceOrderId());
            orderVo.setClearingFormId(clearingFormById.getId());
            orderVo.setClearingFormName(clearingFormById.getValue());
        }
        if (!BizCommonCheckUtils.isNewOrder(orderVo.getCooperationBy())) {
            SysUser user = userQueryService.getById(orderVo.getCooperationBy());
            orderVo.setCooperationName(Objects.nonNull(user) ? user.getRealName() : StringUtils.EMPTY);
        }
        if (Objects.equals(orderVo.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            orderVo.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        }
        if (Objects.nonNull(orderVo.getFollowerId())) {
            orderVo.setFollowerName(userQueryService.getUserName(orderVo.getFollowerId()));
        }
        if (Objects.nonNull(orderVo.getCurrencyId())) {
            MBaseData data = baseDataService.selectOneById(orderVo.getCurrencyId());
            orderVo.setCurrencySymbol(Objects.nonNull(data) ? data.getCurrencySymbol() : "");
        }
    }

    /**
     * 根据版本ID获取出口订单版本的详细快照信息（含产品图片、海关编码等装饰信息）
     * <p>
     * 参考内销订单的 getDomesticDetailByVersionIdWithDecorations 方法实现，
     * 在版本数据的基础上补充产品图片、海关编码等装饰信息。
     * 该方法用于出口订单变更单详情查询。
     * </p>
     *
     * @param versionId 版本ID (即 BizSaleOrderChange.id)
     * @return 详细版本信息（含装饰信息）
     */
    public BizExportOrderDetailVo getExportDetailByVersionIdWithDecorations(Long versionId, boolean deepSearch) {
        BizExportOrderDetailVo detailVo = getExportDetailByVersionId(versionId);
        // 判断是否需要查询销售订单唛头、附件、运输方案、信用证等信息
        if (Objects.nonNull(detailVo) && deepSearch) {
            Long orderId = detailVo.getBase().getId();
            List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(orderId);
            detailVo.setFiles(files);
            detailVo.setLetterCredit(bizOrderLetterCreditService.getLetterCreditOrDefault(orderId));
            detailVo.setMark(exportOrderBaseService.getMarkByOrderId(orderId, files));
            detailVo.setTransPlanCards(bizOrderTransPlanService.getTransPlanBySaleId(orderId, Objects.equals(BizOrderStatusEnum.CANCELLED.getValue(), detailVo.getBase().getDocumentStatus())));
        }
        return detailVo;
    }

    // ==================== 产品详情构建（参考内销订单实现）====================

    /**
     * 构建版本产品详情列表
     * <p>
     * 参考内销订单 BizDomesticOrderBaseVersionService.buildVersionProductDetails 方法，
     * 统一处理产品版本数据，填充 SPU 快照和包装快照信息。
     * </p>
     *
     * @param versionId 版本ID
     * @return 产品详情列表
     */
    public List<BizExportOrderProductDetailRespVo> getVersionProductDetails(Long versionId) {
        List<BizExportOrderProductVersion> productVersions = productVersionService.list(
                new LambdaQueryWrapper<BizExportOrderProductVersion>()
                        .eq(BizExportOrderProductVersion::getVersionId, versionId));
        if (CollUtil.isEmpty(productVersions)) {
            return new ArrayList<>();
        }
        List<BizExportOrderProductDetailRespVo> productDetails = BeanUtil.copyToList(productVersions, BizExportOrderProductDetailRespVo.class);
        // 填充产品 SPU 快照信息（包含产品名称、规格等基础信息）
        fillVersionProductSpuSnapshot(versionId, productDetails);
        // 填充产品包装快照信息
        fillVersionProductPackSnapshot(versionId, productDetails);
        // 为产品列表填充图片和海关编码等装饰信息
        if (CollUtil.isNotEmpty(productDetails)) {
            fillProductDecorations(productDetails);
        }
        return productDetails;
    }

    /**
     * 填充版本产品的 SPU 快照信息
     * <p>
     * 从版本快照表中获取产品 SPU 快照信息，填充到产品详情中。
     * SPU 快照包含产品的名称、规格、编码等基础信息。
     * </p>
     *
     * @param versionId      版本ID
     * @param productDetails 产品详情列表
     */
    private void fillVersionProductSpuSnapshot(Long versionId, List<BizExportOrderProductDetailRespVo> productDetails) {
        List<BizProductSpuSnapshotVersion> spuSnapshotVersions = spuSnapshotVersionService.list(
                new LambdaQueryWrapper<BizProductSpuSnapshotVersion>()
                        .eq(BizProductSpuSnapshotVersion::getVersionId, versionId));
        if (CollUtil.isEmpty(spuSnapshotVersions)) {
            return;
        }
        // 转换为普通快照对象，使用工具类统一处理
        List<BizProductSpuSnapshot> spuSnapshots = BeanUtil.copyToList(spuSnapshotVersions, BizProductSpuSnapshot.class);
        CommonSpuSnapshotConvertUtil.convert(spuSnapshots, productDetails);
    }

    /**
     * 填充版本产品的包装快照信息
     * <p>
     * 从版本快照表中获取产品包装快照信息，填充到产品详情中。
     * 包装快照包含包装方式、包装数量、包装单位等信息。
     * </p>
     *
     * @param versionId      版本ID
     * @param productDetails 产品详情列表
     */
    private void fillVersionProductPackSnapshot(Long versionId, List<BizExportOrderProductDetailRespVo> productDetails) {
        List<BizProductPackSnapshotVersion> packSnapshotVersions = packSnapshotVersionService.list(
                new LambdaQueryWrapper<BizProductPackSnapshotVersion>()
                        .eq(BizProductPackSnapshotVersion::getVersionId, versionId));
        if (CollUtil.isEmpty(packSnapshotVersions)) {
            return;
        }
        // 构建包装快照映射，key 为 pdPackageSnapshotId
        Map<Long, BizProductPackSnapshotVersion> packSnapshotMap = packSnapshotVersions.stream()
                .filter(snapshot -> snapshot.getPdPackageSnapshotId() != null)
                .collect(Collectors.toMap(BizProductPackSnapshotVersion::getPdPackageSnapshotId,
                        Function.identity(), (v1, v2) -> v1));
        // 填充包装信息到产品详情
        for (BizExportOrderProductDetailRespVo productDetail : productDetails) {
            BizProductPackSnapshotVersion packSnapshot = packSnapshotMap.get(productDetail.getPackageSnapshotId());
            if (packSnapshot != null) {
                BeanUtils.copyProperties(packSnapshot, productDetail, "id");
            }
        }
    }

    /**
     * 为产品列表填充图片和海关编码等装饰信息
     * <p>
     * 参考出口订单 ProductService 的 handlerOtherData 方法，
     * 批量查询产品图片和海关编码，避免 N+1 查询问题。
     * </p>
     */
    private void fillProductDecorations(List<BizExportOrderProductDetailRespVo> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 收集产品ID（去重）
        List<Long> pdIds = products.stream()
                .map(BizExportOrderProductDetailRespVo::getPdId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (CollUtil.isEmpty(pdIds)) {
            return;
        }

        // 批量获取产品图片（一次查询）
        Map<Long, String> pdImgMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        // 批量获取海关编码（一次查询）
        Map<Long, PdHsInfoVo> pdHsInfoMap = pdInfoDetailService.getPdHsInfoMap(pdIds);

        // 填充装饰信息
        for (BizExportOrderProductDetailRespVo product : products) {
            if (product.getPdId() != null) {
                product.setPdMainPath(pdImgMap.getOrDefault(product.getPdId(), ""));
                PdHsInfoVo hsInfo = pdHsInfoMap.get(product.getPdId());
                if (hsInfo != null) {
                    product.setCustomsCode(hsInfo.getHsCode());
                }
            }
        }
    }

    // ==================== 版本数据转换方法 ====================

    /**
     * 转换费用版本列表
     */
    private List<BizCost> convertCostVersions(List<BizCostVersion> costVersions) {
        if (CollUtil.isEmpty(costVersions)) {
            return new ArrayList<>();
        }
        List<BizCost> costs = new ArrayList<>(costVersions.size());
        for (BizCostVersion cv : costVersions) {
            BizCost cost = new BizCost();
            BeanUtils.copyProperties(cv, cost);
            costs.add(cost);
        }
        return costs;
    }

    /**
     * 转换收款计划版本列表
     */
    private List<BizExportOrderCollectionPlan> convertCollectionPlanVersions(
            List<BizExportOrderCollectionPlanVersion> planVersions) {
        if (CollUtil.isEmpty(planVersions)) {
            return new ArrayList<>();
        }
        List<BizExportOrderCollectionPlan> plans = new ArrayList<>(planVersions.size());
        for (BizExportOrderCollectionPlanVersion pv : planVersions) {
            BizExportOrderCollectionPlan plan = new BizExportOrderCollectionPlan();
            BeanUtils.copyProperties(pv, plan);
            plans.add(plan);
        }
        return plans;
    }

    /**
     * 快照产品 SPU/SKU 快照信息
     * <p>SPU 通过 snapshotOrderId 与订单关联，SKU 通过 spuSnapshotId 与 SPU 关联</p>
     */
    private void snapshotProductSnapshots(Long orderId, Long versionId, BizExportOrderBase exportBase) {
        List<BizProductSpuSnapshot> spuSnapshots;
        if (exportBase.getSourceOrderId() != null) {
            spuSnapshots = spuSnapshotService.list(new LambdaQueryWrapper<BizProductSpuSnapshot>()
                    .in(BizProductSpuSnapshot::getSnapshotOrderId, Arrays.asList(exportBase.getSourceOrderId(), orderId)));
        } else {
            spuSnapshots = spuSnapshotService.list(new LambdaQueryWrapper<BizProductSpuSnapshot>().eq(BizProductSpuSnapshot::getSnapshotOrderId, orderId));
        }

        if (CollUtil.isEmpty(spuSnapshots)) {
            return;
        }
        List<BizProductSpuSnapshotVersion> spuVersions = spuSnapshots.stream().map(spu -> {
            BizProductSpuSnapshotVersion sv = new BizProductSpuSnapshotVersion();
            BeanUtils.copyProperties(spu, sv);
            sv.setId(IdWorker.getId());
            sv.setVersionId(versionId);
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
    private void snapshotPackSnapshots(Long orderId, Long versionId) {
        List<BizProductPackSnapshot> packSnapshots = packSnapshotService.list(
                new LambdaQueryWrapper<BizProductPackSnapshot>()
                        .eq(BizProductPackSnapshot::getOrderId, orderId));
        if (CollUtil.isEmpty(packSnapshots)) {
            return;
        }
        List<BizProductPackSnapshotVersion> packVersions = packSnapshots.stream().map(pack -> {
            BizProductPackSnapshotVersion pv = new BizProductPackSnapshotVersion();
            BeanUtils.copyProperties(pack, pv);
            pv.setPdPackageSnapshotId(pack.getPdPackageSnapshotId());
            pv.setVersionId(versionId);
            pv.setId(IdWorker.getId());
            return pv;
        }).collect(Collectors.toList());
        packSnapshotVersionService.saveOrUpdateBatch(packVersions);
    }


    /**
     * 出口订单基础信息调整
     *
     * @param partialVo 保存的数据
     * @return 是否保存成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> updatePartialBase(EditPartialVo partialVo) {
        bizSaleOrderChangeVersionCheckService.checkExportOrder(getById(partialVo.getId()));
        UpdateWrapper<BizExportOrderBaseVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizExportOrderBaseVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 预校验出口变更录入的产品数量。
     *
     * @param request 原销售订单、产品及两类目标数量
     * @return 数量校验结果
     * @throws ServiceException 当前履约事实或减量目标不满足校验规则
     */
    public BaseResult<Void> checkExportProductQuantity(BizSaleOrderQuantityVerifyReqVo request) {
        // 1. 校验单据组织及原销售产品身份。
        log.debug("预校验出口变更产品数量，saleId={}，pdId={}", request.getSaleId(), request.getPdId());
        BizExportOrderBase order = exportOrderBaseService.getById(request.getSaleId());
        if (order == null || !Objects.equals(order.getOrgId(), SecurityUtil.getSimpleUser().getOrgId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_EXPORT_ORDER_NO_FOUND);
        }
        List<BizExportOrderProduct> products = exportOrderProductService.getProductDetailByExportOrderIds(
                Collections.singletonList(request.getSaleId()));
        if (CollUtil.isEmpty(products)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }
        BizExportOrderProduct product = products.stream()
                .filter(row -> Objects.equals(row.getPdId(), request.getPdId())).findFirst().orElse(null);
        if (product == null) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }

        // 2. 校验数量上限，再按原销售产品行核对履约下限。
        BigDecimal targetNormal = request.getNormalQuantity();
        BigDecimal targetGiveaway = request.getGiveawayQuantity();
        if (AmountUtil.compareGreater(targetNormal, product.getQuantity())
                || AmountUtil.compareGreater(targetGiveaway, product.getGiveawayCount())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39564);
        }
        ReservationBillInfoDto sale = new ReservationBillInfoDto();
        sale.setReservationBillId(order.getId());
        sale.setReservationBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        sale.setReservationBillCode(order.getCode());
        sale.setReservationBillCreatorId(order.getPreparedBy());
        SaleChangeQuantityDemand demand = new SaleChangeQuantityDemand(product.getId(), product.getPdCode(),
                product.getQuantity(), product.getGiveawayCount(), targetNormal, targetGiveaway, false);
        BaseResult<Void> result = saleChangeQuantityService.checkProductReduction(sale, product.getSpuSnapshotId(), demand,
                order.getShipmentStatus(), product.getNormalOutboundQuantity(), product.getGiveawayOutboundQuantity());
        log.debug("出口变更产品数量预校验完成，saleId={}，productId={}，code={}", request.getSaleId(), product.getId(), result.getCode());
        return result;
    }

    /**
     * 出口订单产品数量校验
     *
     * @param saleId                           销售订单id
     * @param bizSaleOrderQuantityVerifyReqVos 产品入参
     */
    public void checkSaveExportProductQuantity(Long saleId, List<BizSaleOrderQuantityVerifyReqVo> bizSaleOrderQuantityVerifyReqVos) {
        List<BizExportOrderProduct> productList = exportOrderProductService.getProductDetailByExportOrderIds(Collections.singletonList(saleId));
        if (CollUtil.isEmpty(productList)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }

        // 拆单场景同一pdId可能多行，按pdId累加，避免toMap重复键异常
        Map<Long, BigDecimal> newProductMap = bizSaleOrderQuantityVerifyReqVos.stream()
                .collect(Collectors.toMap(BizSaleOrderQuantityVerifyReqVo::getPdId,
                        reqVo -> AmountUtil.add(reqVo.getNormalQuantity(), reqVo.getGiveawayQuantity()),
                        AmountUtil::add));

        List<BizExportOrderProduct> list = productList.stream()
                .filter(product -> Objects.nonNull(product.getNormalOutboundQuantity()) && product.getNormalOutboundQuantity().compareTo(BigDecimal.ZERO) > 0)
                .filter(product -> !newProductMap.containsKey(product.getPdId())).toList();
        if (CollUtil.isNotEmpty(list)) {
            String productName = list.stream().map(BizCommonSpuSnapshotVo::getPdCode).collect(Collectors.joining(","));
            throw new ServiceException(BusinessCenterErrorCode.E39567, productName);
        }

        Map<Long, List<BizExportOrderProduct>> oldProductMap = productList.stream()
                .collect(Collectors.groupingBy(BizExportOrderProduct::getPdId));
        for (Map.Entry<Long, BigDecimal> entry : newProductMap.entrySet()) {
            List<BizExportOrderProduct> oldProducts = oldProductMap.get(entry.getKey());
            BigDecimal num = oldProducts.stream()
                    .map(p -> Optional.ofNullable(p.getQuantity()).orElse(BigDecimal.ZERO)
                            .add(Optional.ofNullable(p.getGiveawayCount()).orElse(BigDecimal.ZERO)))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (num.compareTo(entry.getValue()) < 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39564);
            }
            BigDecimal outbound = oldProducts.stream()
                    .map(p -> Optional.ofNullable(p.getNormalOutboundQuantity()).orElse(BigDecimal.ZERO))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (outbound.compareTo(entry.getValue()) > 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39570, oldProducts.get(0).getPdCode(),
                        outbound, outbound);
            }
        }
    }

    /**
     * 出口订单产品数量删除校验
     *
     * @param bizSaleOrderQuantityDelVerifyReqVo 校验参数
     * @return 校验结果
     */
    public BaseResult<Void> checkExportProductDelQuantity(BizSaleOrderQuantityDelVerifyReqVo bizSaleOrderQuantityDelVerifyReqVo) {
        BizExportOrderBase bizExportOrderBase = exportOrderBaseService.getById(bizSaleOrderQuantityDelVerifyReqVo.getSaleId());
        if (bizExportOrderBase == null) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_EXPORT_ORDER_NO_FOUND);
        }
        List<BizExportOrderProduct> productList = exportOrderProductService.getProductDetailByExportOrderIds(
                Collections.singletonList(bizSaleOrderQuantityDelVerifyReqVo.getSaleId()));
        if (CollUtil.isEmpty(productList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }

        // 产品数量
        Map<Long, BigDecimal> pdQuantityMap = bizSaleOrderQuantityDelVerifyReqVo.getPdList().stream()
                .collect(Collectors.toMap(BizSaleOrderQuantityDelVerifyProductReqVo::getPdId, BizSaleOrderQuantityDelVerifyProductReqVo::getQuantity));
        String noRemoveNames = productList.stream()
                .filter(product -> Objects.nonNull(product.getNormalOutboundQuantity())
                        && pdQuantityMap.containsKey(product.getPdId())
                        && AmountUtil.add(product.getNormalOutboundQuantity(), product.getGiveawayOutboundQuantity()).compareTo(pdQuantityMap.get(product.getPdId())) > 0)
                .map(BizExportOrderProduct::getPdCode).collect(Collectors.joining(StrPool.COMMA));
        if (StringUtils.isNotBlank(noRemoveNames)) {
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.E39567, noRemoveNames);
        }
        return BaseResult.ofSuccess();
    }
}
