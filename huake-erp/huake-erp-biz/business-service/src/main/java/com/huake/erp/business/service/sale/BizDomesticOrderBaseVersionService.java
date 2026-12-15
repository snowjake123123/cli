package com.huake.erp.business.service.sale;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.business.dao.BizSaleChangeQuantityMapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.sale.BizDomesticOrderBaseVersionMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderCollectionPlan;
import com.huake.erp.business.entity.BizDomesticOrderFinancialInfo;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizDomesticOrderTrade;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.entity.purchase.version.BizCostVersion;
import com.huake.erp.business.entity.purchase.version.BizProductPackSnapshotVersion;
import com.huake.erp.business.entity.purchase.version.BizProductSkuSnapshotVersion;
import com.huake.erp.business.entity.purchase.version.BizProductSpuSnapshotVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderBaseVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderCollectionPlanVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderFinancialInfoVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderProductVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderTradeVersion;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeQuantityDemand;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderCollectionPlanService;
import com.huake.erp.business.service.BizDomesticOrderFinancialInfoService;
import com.huake.erp.business.service.BizDomesticOrderProcessService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizDomesticOrderTradeService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizSaleOrderCompleteJudgeService;
import com.huake.erp.business.service.BizSaleQuotationSheetService;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.service.change.BizSaleChangeQuantityService;
import com.huake.erp.business.service.purchase.BizCostVersionService;
import com.huake.erp.business.service.purchase.BizProductPackSnapshotVersionService;
import com.huake.erp.business.service.purchase.BizProductSkuSnapshotVersionService;
import com.huake.erp.business.service.purchase.BizProductSpuSnapshotVersionService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.business.vo.req.BizDomesticOrderAddReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseAdd;
import com.huake.erp.business.vo.req.BizDomesticOrderCollectionPlanAdd;
import com.huake.erp.business.vo.req.BizDomesticOrderFinancialInfoAdd;
import com.huake.erp.business.vo.req.BizDomesticOrderProductAdd;
import com.huake.erp.business.vo.req.BizDomesticOrderTradeAdd;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import com.huake.erp.business.vo.req.pd.snapshot.CommonSpuSnapshotConvertUtil;
import com.huake.erp.business.vo.req.sale.BizDomesticOrderChangeEditVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderQuantityDelVerifyProductReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderQuantityDelVerifyReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderQuantityVerifyReqVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderBaseDetailRespVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderDetailVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderProductDetailRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.EntityPartialUpdateUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.service.PdPackageService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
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
 * 历史版本-内销订单基础信息 服务类
 * <p>
 * 负责将内销订单版本数据保存到版本表中：
 * - 首次变更时快照原始状态作为 version 1
 * - 每次变更保存编辑后的内销订单详情到版本表
 * </p>
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Slf4j
@Service
public class BizDomesticOrderBaseVersionService extends ServiceImpl<BizDomesticOrderBaseVersionMapper, BizDomesticOrderBaseVersion> {

    @Resource
    private BizSaleChangeQuantityMapper saleChangeQuantityMapper;
    @Lazy
    @Resource
    private BizSaleChangeQuantityService saleChangeQuantityService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizDomesticOrderProcessService domesticOrderProcessService;
    @Resource
    private BizSaleOrderCompleteJudgeService saleOrderCompleteJudgeService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private BizDomesticOrderTradeService domesticOrderTradeService;
    @Resource
    private BizDomesticOrderFinancialInfoService domesticOrderFinancialInfoService;
    @Resource
    private BizDomesticOrderCollectionPlanService domesticOrderCollectionPlanService;
    @Resource
    private BizCostService costService;
    @Resource
    private BizDomesticOrderProductVersionService productVersionService;
    @Resource
    private BizDomesticOrderTradeVersionService tradeVersionService;
    @Resource
    private BizDomesticOrderFinancialInfoVersionService financialInfoVersionService;
    @Resource
    private BizDomesticOrderCollectionPlanVersionService collectionPlanVersionService;
    @Resource
    private BizCostVersionService costVersionService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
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
    private SysUserService sysUserService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private BizSaleQuotationSheetService quotationSheetService;

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;
    @Resource
    private PdPackageService pdPackageService;

    // ==================== 主入口 ====================

    /**
     * 保存内销订单变更版本
     * <p>
     * 首次变更（version==2）时：快照原始状态作为 version 1，然后保存编辑后的数据作为 version 2；
     * 后续变更时：仅保存编辑后的数据作为 version N。
     * 审批通过后，再将版本表中的数据覆盖更新到原内销订单及子表。
     * </p>
     *
     * @param versionId         变更单ID（作为版本表的关联ID）
     * @param version           版本号（首次变更为2）
     * @param originalVersionId 原始版本ID（首次变更时非 null）
     * @param orderId           原内销订单ID
     * @param domesticOrderVo   编辑后的内销订单详情
     * @param domesticOrder     内销订单基础信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveChangeVersion(Long versionId, Integer version, Long originalVersionId,
                                  Long orderId, BizDomesticOrderChangeEditVo domesticOrderVo, BizDomesticOrderBase domesticOrder) {
        // 首次变更时，先快照原始订单状态作为 version 1
        if (originalVersionId != null) {
            snapshotCurrentOrderToVersion(orderId, originalVersionId);
        }
        // 保存编辑后的内销订单数据到版本表
        saveEditedOrderToVersion(orderId, versionId, version, domesticOrderVo, domesticOrder);
    }

    // ==================== 编辑保存（saveEdited*）====================

    /**
     * 将编辑后的内销订单数据保存到版本表
     */
    private void saveEditedOrderToVersion(Long orderId, Long versionId, Integer version, BizDomesticOrderChangeEditVo editVo, BizDomesticOrderBase domesticOrder) {
        // 变更沿用原单估值依据，不接受编辑请求改写快照日期。
        editVo.getDomesticOrderVo().getOrderBase().setSubmitDate(ObjectUtil.defaultIfNull(domesticOrder.getSubmitDate(), domesticOrder.getCreateTime()));
        editVo.getDomesticOrderVo().getOrderBase().setSubmitDateRate(domesticOrder.getSubmitDateRate());
        // 设置订单金额本位币
        BeanUtil.copyProperties(editVo.getDomesticOrderVo().getOrderBase(), domesticOrder);
        domesticOrderBaseService.setOrderAmount(editVo.getDomesticOrderVo(), domesticOrder);
        // 1. 基础信息（从 VO + 原表合并）
        saveEditedBaseInfo(orderId, versionId, version, editVo, domesticOrder);
        // 2. 产品包装快照
        saveEditedPackSnapshots(orderId, versionId, editVo, domesticOrder);
        // 3. SPU/SKU 产品快照
        saveEditedProductSnapshots(orderId, versionId, editVo, domesticOrder);
        // 4. 产品信息
        saveEditedProducts(orderId, versionId, editVo, domesticOrder);
        // 5. 交易信息（从 VO + 原表合并）
        saveEditedTrade(orderId, versionId, editVo);
        // 6. 财务信息（从 VO + 原表合并）
        saveEditedFinancialInfo(orderId, versionId, editVo);
        // 7. 收款计划
        saveEditedCollectionPlans(orderId, versionId, editVo);
        // 8. 费用信息
        saveEditedCosts(orderId, versionId, editVo, domesticOrder.getCurrencyType());
    }

    /**
     * 保存编辑后的基础信息到版本表
     * <p>将编辑VO的字段覆盖到从原表查出的基础信息上，形成完整的版本记录</p>
     */
    private void saveEditedBaseInfo(Long orderId, Long versionId, Integer version,
                                    BizDomesticOrderChangeEditVo editVo, BizDomesticOrderBase orderBase) {
        // 将 VO 中的编辑字段覆盖到原表数据上
        BizDomesticOrderBaseAdd baseAdd = editVo.getDomesticOrderVo().getOrderBase();
        if (baseAdd != null) {
            BeanUtils.copyProperties(baseAdd, orderBase);
        }
        // 创建版本记录
        BizDomesticOrderBaseVersion baseVersion = new BizDomesticOrderBaseVersion();
        BeanUtils.copyProperties(orderBase, baseVersion);
        baseVersion.setVersionId(versionId);
        baseVersion.setVersion(version);
        baseVersion.setOrderId(orderId);
        baseVersion.setSubmitDate(orderBase.getSubmitDate());
        baseVersion.setCreateTime(orderBase.getCreateTime());
        baseVersion.setUpdateTime(orderBase.getUpdateTime());
        this.save(baseVersion);
    }

    /**
     * 保存编辑后的产品信息到版本表
     * <p>前端传入的是完整的产品列表（全量替换）</p>
     */
    private void saveEditedProducts(Long orderId, Long versionId, BizDomesticOrderChangeEditVo editVo, BizDomesticOrderBase baseOrder) {
        BizDomesticOrderAddReqVo domesticOrderVo = editVo.getDomesticOrderVo();
        List<BizDomesticOrderProductAdd> products = domesticOrderVo.getOrderProducts();
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<BizDomesticOrderProduct> oldProducts = domesticOrderProductService.getProductDetailListByOrderId(orderId);
        Map<Long, BizDomesticOrderProduct> oldProductMap = oldProducts.stream().collect(Collectors.toMap(BizDomesticOrderProduct::getId, p -> p));
        BigDecimal submitDateRate = baseOrder.getSubmitDateRate();
        BizDomesticOrderBaseAdd voOrderBase = domesticOrderVo.getOrderBase();
        // 获取币种名称（优先从 VO，不存在则从原表获取）
        String currencyName = voOrderBase.getCurrencyType();
        List<BizDomesticOrderProductVersion> productVersions = products.stream().map(p -> {
            if (p.getId() == null) {
                p.setId(IdWorker.getId());
            }
            BizDomesticOrderProductVersion pv = new BizDomesticOrderProductVersion();
            BeanUtils.copyProperties(p, pv);
            pv.setVersionId(versionId);
            pv.setId(IdWorker.getId());
            pv.setDomesticPdId(p.getId()); // 设置原表主键映射
            pv.setOrderId(orderId);
            BigDecimal baseProductAmount = CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyName, pv.getOrderAmount(), submitDateRate);
            pv.setBaseCurrencyProductAmount(baseProductAmount);
            BizDomesticOrderProduct oldProduct = oldProductMap.get(p.getId());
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
    private void saveEditedProductSnapshots(Long orderId, Long versionId, BizDomesticOrderChangeEditVo editVo, BizDomesticOrderBase domesticOrder) {
        List<BizDomesticOrderProductAdd> products = editVo.getDomesticOrderVo().getOrderProducts();
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 1. 为新增产品生成快照 ID，并在原表生成快照
        List<BizDomesticOrderProductAdd> newProducts = products.stream()
                .filter(p -> p.getSpuSnapshotId() == null)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(newProducts)) {
            for (BizDomesticOrderProductAdd product : newProducts) {
                product.setSpuSnapshotId(IdWorker.getId());
            }
            List<BizProductSpuSnapshot> spuSnapshots = BeanUtil.copyToList(newProducts, BizProductSpuSnapshot.class);
            List<BizProductSkuSnapshot> skuSnapshots = BeanUtil.copyToList(newProducts, BizProductSkuSnapshot.class);
            productSpuSnapshotService.generateSnapshotWithAll(spuSnapshots, skuSnapshots, orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        }
        // 2. 将关联快照拷贝入版本
        snapshotProductSnapshots(orderId, versionId, domesticOrder);
    }

    /**
     * 保存编辑后的包装快照到版本表
     */
    private void saveEditedPackSnapshots(Long orderId, Long versionId, BizDomesticOrderChangeEditVo editVo, BizDomesticOrderBase domesticOrder) {
        List<BizDomesticOrderProductAdd> products = editVo.getDomesticOrderVo().getOrderProducts();
        if (CollUtil.isEmpty(products)) {
            return;
        }
        Map<Long, BizProductPackSnapshot> existingSnapshotMap = new HashMap<>();
        List<Long> existingSnapshotIds = products.stream()
                .map(BizDomesticOrderProductAdd::getPackageSnapshotId)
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
        for (BizDomesticOrderProductAdd product : products) {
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
                    product, existing, versionSnapshot, domesticOrder);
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
                                                                   BizDomesticOrderProductAdd product, BizProductPackSnapshot existingSnapshot,
                                                                   BizProductPackSnapshotVersion existingVersionSnapshot,
                                                                   BizDomesticOrderBase domesticOrder) {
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
            packVersion.setOrgId(domesticOrder.getOrgId());
            packVersion.setTenantId(domesticOrder.getTenantId());
        }
        packVersion.setId(IdWorker.getId());
        packVersion.setVersionId(versionId);
        packVersion.setPdPackageSnapshotId(snapshotId);
        packVersion.setOrderId(orderId);
        packVersion.setOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        packVersion.setPdPackageId(product.getPdPackageId());
        applyPackFieldsFromProduct(packVersion, product);
        if (packVersion.getOrgId() == null) {
            packVersion.setOrgId(domesticOrder.getOrgId());
        }
        if (packVersion.getTenantId() == null) {
            packVersion.setTenantId(domesticOrder.getTenantId());
        }
        return packVersion;
    }

    private void applyPackFieldsFromProduct(BizProductPackSnapshotVersion packVersion, BizDomesticOrderProductAdd product) {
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
    private void saveEditedTrade(Long orderId, Long versionId, BizDomesticOrderChangeEditVo editVo) {
        BizDomesticOrderTradeAdd tradeAdd = editVo.getDomesticOrderVo().getOrderTrade();
        if (tradeAdd == null) {
            return;
        }
        // 从原表获取完整交易信息
        BizDomesticOrderTrade trade = domesticOrderTradeService.getTradeByOrderId(orderId);
        if (trade == null) {
            trade = new BizDomesticOrderTrade();
            trade.setOrderId(orderId);
        }
        // 用 VO 覆盖编辑字段
        BeanUtils.copyProperties(tradeAdd, trade);
        // 创建版本记录
        BizDomesticOrderTradeVersion tradeVersion = new BizDomesticOrderTradeVersion();
        BeanUtils.copyProperties(trade, tradeVersion);
        tradeVersion.setVersionId(versionId);
        tradeVersion.setTradeId(IdWorker.getId());
        tradeVersionService.save(tradeVersion);
    }

    /**
     * 保存编辑后的财务信息到版本表
     * <p>先从原表读取完整财务记录，再用 VO 覆盖编辑字段</p>
     */
    private void saveEditedFinancialInfo(Long orderId, Long versionId, BizDomesticOrderChangeEditVo editVo) {
        BizDomesticOrderFinancialInfoAdd financialInfoAdd = editVo.getDomesticOrderVo().getFinancialInfo();
        if (financialInfoAdd == null) {
            return;
        }
        // 从原表获取完整财务信息
        BizDomesticOrderFinancialInfo finance = domesticOrderFinancialInfoService.getFinancialInfoByOrderId(orderId);
        if (finance == null) {
            finance = new BizDomesticOrderFinancialInfo();
            finance.setOrderId(orderId);
        }
        // 用 VO 覆盖编辑字段
        BeanUtils.copyProperties(financialInfoAdd, finance);
        // 创建版本记录
        BizDomesticOrderFinancialInfoVersion financeVersion = new BizDomesticOrderFinancialInfoVersion();
        BeanUtils.copyProperties(finance, financeVersion);
        financeVersion.setVersionId(versionId);
        financeVersion.setFinancialId(IdWorker.getId());
        financialInfoVersionService.save(financeVersion);
    }

    /**
     * 保存编辑后的收款计划到版本表
     * <p>前端传入的是完整的收款计划列表（全量替换）</p>
     */
    private void saveEditedCollectionPlans(Long orderId, Long versionId, BizDomesticOrderChangeEditVo editVo) {
        List<BizDomesticOrderCollectionPlanAdd> collectionPlans = editVo.getDomesticOrderVo().getCollectionPlans();
        if (CollUtil.isEmpty(collectionPlans)) {
            return;
        }
        List<BizDomesticOrderCollectionPlanVersion> planVersions = collectionPlans.stream().map(p -> {
            BizDomesticOrderCollectionPlanVersion pv = new BizDomesticOrderCollectionPlanVersion();
            BeanUtils.copyProperties(p, pv);
            pv.setVersionId(versionId);
            pv.setOrderId(orderId);
            pv.setPlanId(IdWorker.getId());
            return pv;
        }).collect(Collectors.toList());
        collectionPlanVersionService.saveBatch(planVersions);
    }

    /**
     * 保存编辑后的费用信息到版本表
     */
    private void saveEditedCosts(Long orderId, Long versionId, BizDomesticOrderChangeEditVo editVo,
            String fixedCurrency) {
        BizCostManageVo costManageVo = editVo.getDomesticOrderVo().getOrderCosts();
        List<BizCost> currentCosts = costService.getCostListByBillId(orderId);
        if (currentCosts == null) {
            currentCosts = new ArrayList<>();
        }
        if (costManageVo != null) {
            currentCosts = mergeCostChanges(currentCosts, costManageVo, fixedCurrency,
                    editVo.getDomesticOrderVo().getOrderBase().getSubmitDateRate(),
                    editVo.getDomesticOrderVo().getOrderBase().getSubmitDate());
        }
        if (CollUtil.isEmpty(currentCosts)) {
            return;
        }
        List<BizCostVersion> costVersions = currentCosts.stream().map(cost -> {
            BizCostVersion cv = new BizCostVersion();
            BeanUtils.copyProperties(cost, cv);
            cv.setVersionId(versionId);
            cv.setBillId(orderId);
            cv.setBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            cv.setId(IdWorker.getId());
            return cv;
        }).collect(Collectors.toList());
        costVersionService.saveBatch(costVersions);
    }

    /**
     * 提交时同步内销合同金额及本位币金额，不依赖页面延迟保存头合计。
     *
     * @param domesticOrderVo 提交的内销订单数据
     * @param versionId 变更版本ID
     */
    public void calcAndUpdateDomesticBaseCurrentAmount(BizDomesticOrderAddReqVo domesticOrderVo, Long versionId) {
        // 1. 校验版本并按原汇率规则计算本位币金额。
        BizDomesticOrderBaseVersion orderBaseVersion = super.getById(versionId);
        if (Objects.isNull(orderBaseVersion)) {
            throw new ServiceException(BusinessCenterErrorCode.E39560);
        }
        BizDomesticOrderBase domesticOrderBase = BeanUtil.copyProperties(domesticOrderVo.getOrderBase(), BizDomesticOrderBase.class);
        domesticOrderBase.setSubmitDateRate(orderBaseVersion.getSubmitDateRate());
        domesticOrderBase.setSubmitDate(orderBaseVersion.getSubmitDate());
        domesticOrderBaseService.setOrderAmount(domesticOrderVo, domesticOrderBase);
        // 2. 合同金额与本位币金额在提交事务中一起同步，避免沿用草稿旧合计。
        orderBaseVersion.setTotalProductAmount(domesticOrderBase.getTotalProductAmount());
        orderBaseVersion.setTotalExpensesAmount(domesticOrderBase.getTotalExpensesAmount());
        orderBaseVersion.setTotalOrderAmount(domesticOrderBase.getTotalOrderAmount());
        orderBaseVersion.setBaseCurrencyTotalOrderAmount(domesticOrderBase.getBaseCurrencyTotalOrderAmount());
        orderBaseVersion.setBaseCurrencyTotalExpensesAmount(domesticOrderBase.getBaseCurrencyTotalExpensesAmount());
        orderBaseVersion.setBaseCurrencyTotalProductAmount(domesticOrderBase.getBaseCurrencyTotalProductAmount());
        super.updateById(orderBaseVersion);
        // 3. 按版本产品同步本位币金额，不改变合同单价或手工金额。
        List<BizDomesticOrderProductVersion> productVersions = productVersionService.list(
                new LambdaQueryWrapper<BizDomesticOrderProductVersion>()
                        .eq(BizDomesticOrderProductVersion::getVersionId, versionId));
        if (CollUtil.isNotEmpty(productVersions)) {
            BigDecimal submitDateRate = domesticOrderBase.getSubmitDateRate();
            String currencyName = domesticOrderBase.getCurrencyType();
            productVersions.forEach(pv -> {
                BigDecimal baseProductAmount = CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyName, pv.getOrderAmount(), submitDateRate);
                pv.setBaseCurrencyProductAmount(baseProductAmount);
            });
            productVersionService.updateBatchById(productVersions);
        }
        log.info("内销变更金额已同步，versionId={}，totalOrderAmount={}", versionId, orderBaseVersion.getTotalOrderAmount());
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
     * 将内销订单当前状态快照到版本表（从原表读取）
     */
    private void snapshotCurrentOrderToVersion(Long orderId, Long versionId) {
        BizDomesticOrderBase domesticOrder = domesticOrderBaseService.checkAndGetOrder(orderId);
        // 1、基础信息
        snapshotBaseInfo(orderId, versionId, domesticOrder);
        // 2、包装快照
        snapshotPackSnapshots(orderId, versionId);
        // 3、产品快照（SPU/SKU）
        snapshotProductSnapshots(orderId, versionId, domesticOrder);
        // 4、产品信息
        snapshotProducts(orderId, versionId);
        // 5、交易信息
        snapshotTrade(orderId, versionId);
        // 6、财务信息
        snapshotFinancialInfo(orderId, versionId);
        // 7、付款计划
        snapshotCollectionPlans(orderId, versionId);
        // 8、费用信息
        snapshotCosts(orderId, versionId);
    }

    /**
     * 将内销订单基本信息快照到版本表
     */
    private void snapshotBaseInfo(Long orderId, Long versionId, BizDomesticOrderBase domesticOrder) {
        BizDomesticOrderBaseVersion baseVersion = new BizDomesticOrderBaseVersion();
        BeanUtils.copyProperties(domesticOrder, baseVersion);
        baseVersion.setVersionId(versionId);
        baseVersion.setVersion(1);
        baseVersion.setOrderId(orderId);
        this.save(baseVersion);
    }

    /**
     * 将内销订单产品快照到版本表
     */
    private void snapshotProducts(Long orderId, Long versionId) {
        List<BizDomesticOrderProduct> products = domesticOrderProductService.getProductDetailListByOrderId(orderId);
        if (CollUtil.isEmpty(products)) {
            log.warn("内销订单 {} 没有产品信息", orderId);
            return;
        }
        List<BizDomesticOrderProductVersion> productVersions = products.stream().map(p -> {
            BizDomesticOrderProductVersion pv = new BizDomesticOrderProductVersion();
            BeanUtils.copyProperties(p, pv);
            pv.setVersionId(versionId);
            pv.setId(IdWorker.getId());
            pv.setDomesticPdId(p.getId());
            return pv;
        }).collect(Collectors.toList());
        productVersionService.saveBatch(productVersions);
    }

    /**
     * 将内销订单交易信息快照到版本表
     */
    private void snapshotTrade(Long orderId, Long versionId) {
        BizDomesticOrderTrade trade = domesticOrderTradeService.getTradeByOrderId(orderId);
        if (trade == null) {
            log.warn("内销订单 {} 没有交易信息", orderId);
            return;
        }
        BizDomesticOrderTradeVersion tradeVersion = new BizDomesticOrderTradeVersion();
        BeanUtils.copyProperties(trade, tradeVersion);
        tradeVersion.setVersionId(versionId);
        tradeVersion.setTradeId(IdWorker.getId());
        tradeVersionService.save(tradeVersion);
    }

    /**
     * 将内销订单财务信息快照到版本表
     */
    private void snapshotFinancialInfo(Long orderId, Long versionId) {
        BizDomesticOrderFinancialInfo finance = domesticOrderFinancialInfoService.getFinancialInfoByOrderId(orderId);
        if (finance == null) {
            log.warn("内销订单 {} 没有财务信息", orderId);
            return;
        }
        BizDomesticOrderFinancialInfoVersion financeVersion = new BizDomesticOrderFinancialInfoVersion();
        BeanUtils.copyProperties(finance, financeVersion);
        financeVersion.setVersionId(versionId);
        financeVersion.setFinancialId(IdWorker.getId());
        financialInfoVersionService.save(financeVersion);
    }

    /**
     * 将内销订单收款计划快照到版本表
     */
    private void snapshotCollectionPlans(Long orderId, Long versionId) {
        List<BizDomesticOrderCollectionPlan> plans = domesticOrderCollectionPlanService.getCollectionPlansByOrderId(orderId);
        if (CollUtil.isEmpty(plans)) {
            log.warn("内销订单 {} 没有收款计划信息", orderId);
            return;
        }
        List<BizDomesticOrderCollectionPlanVersion> planVersions = plans.stream().map(p -> {
            BizDomesticOrderCollectionPlanVersion pv = new BizDomesticOrderCollectionPlanVersion();
            BeanUtils.copyProperties(p, pv);
            pv.setVersionId(versionId);
            pv.setPlanId(IdWorker.getId());
            return pv;
        }).collect(Collectors.toList());
        collectionPlanVersionService.saveBatch(planVersions);
    }

    /**
     * 将内销订单费用信息快照到版本表
     */
    private void snapshotCosts(Long orderId, Long versionId) {
        List<BizCost> costs = costService.getCostListByBillId(orderId);
        if (CollUtil.isEmpty(costs)) {
            log.warn("内销订单 {} 没有费用信息", orderId);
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
     * 将版本表中的变更数据覆盖更新到原内销订单及子表
     * <p>
     * 审批通过后调用，将变更单保存的版本数据同步到原表，完成订单变更。
     * </p>
     *
     * @param versionId 变更单ID（版本表的关联键）
     * @param orderId   原内销订单ID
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
        applyFinancialInfo(versionId, orderId);
        // 7. 覆盖收款计划
        applyCollectionPlans(versionId, orderId);
        // 8. 覆盖费用信息
        applyCosts(versionId, orderId);
    }

    /**
     * 覆盖基础信息：从版本表读取 → 写入原表
     */
    @SuppressWarnings("unchecked")
    private void applyBaseInfo(Long versionId, Long orderId) {
        BizDomesticOrderBaseVersion baseVersion = getOne(
                new LambdaQueryWrapper<BizDomesticOrderBaseVersion>()
                        .eq(BizDomesticOrderBaseVersion::getVersionId, versionId));
        if (baseVersion == null) {
            log.warn("覆盖基础信息时未找到版本数据，versionId:{}", versionId);
            return;
        }
        saleChangeQuantityMapper.applyDomesticBaseContract(versionId, orderId, SecurityUtil.getSimpleUser().getOrgId());
        // 入库、出库、收款和开票数据使用当前正式销售单的值；变更版本只更新明确列出的合同字段。
        BizDomesticOrderBase orderBase = domesticOrderBaseService.checkAndGetOrder(orderId);
        List<BizDomesticOrderProduct> products = domesticOrderProductService.getProductDetailListByOrderId(orderId);
        domesticOrderProcessService.setReceiptStatus(orderBase);
        domesticOrderProcessService.applyNeedNotInvoicedStatus(orderBase, orderBase.getInvoicedStatus());
        domesticOrderProcessService.setEntryStatusAndShipmentShatus(orderBase, products);
        domesticOrderProcessService.setOrderStatus(orderBase);
        domesticOrderBaseService.update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .eq(BizDomesticOrderBase::getOrderId, orderId)
                .set(BizDomesticOrderBase::getReceiptStatus, orderBase.getReceiptStatus())
                .set(BizDomesticOrderBase::getInvoicedStatus, orderBase.getInvoicedStatus())
                .set(BizDomesticOrderBase::getWarehousingStatus, orderBase.getWarehousingStatus())
                .set(BizDomesticOrderBase::getShipmentStatus, orderBase.getShipmentStatus())
                .set(BizDomesticOrderBase::getOrderStatus, orderBase.getOrderStatus()));
        saleOrderCompleteJudgeService.judgeDomestic(orderId);
    }

    /**
     * 覆盖产品信息：先删除原表产品记录，再从版本表批量写入
     * <p>
     * 参考采购订单实现，恢复原产品行 ID，确保产品 ID 与其他关联数据的引用不会断裂。
     * 新增产品（domesticPdId 为空）生成新 ID。
     * </p>
     */
    private void applyProducts(Long versionId, Long orderId) {
        List<BizDomesticOrderProductVersion> productVersions = productVersionService.list(
                new LambdaQueryWrapper<BizDomesticOrderProductVersion>()
                        .eq(BizDomesticOrderProductVersion::getVersionId, versionId));
        List<BizDomesticOrderProduct> current = domesticOrderProductService.getProductDetailListByOrderId(orderId);
        Set<Long> retainedIds = productVersions.stream().map(BizDomesticOrderProductVersion::getDomesticPdId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        List<Long> removedIds = current.stream().map(BizDomesticOrderProduct::getId)
                .filter(id -> !retainedIds.contains(id)).toList();
        if (!removedIds.isEmpty()) {
            domesticOrderProductService.removeByIds(removedIds);
        }
        // 在原销售产品行更新合同字段，不删除重建，也不覆盖当前已出库、已入库及开票数据。
        saleChangeQuantityMapper.applyDomesticProductContracts(versionId, orderId);
        Set<Long> currentIds = current.stream().map(BizDomesticOrderProduct::getId).collect(Collectors.toSet());
        List<BizDomesticOrderProduct> added = productVersions.stream()
                .filter(pv -> pv.getDomesticPdId() == null || !currentIds.contains(pv.getDomesticPdId()))
                .map(pv -> {
                    BizDomesticOrderProduct product = new BizDomesticOrderProduct();
                    BeanUtils.copyProperties(pv, product);
                    product.setId(pv.getDomesticPdId());
                    product.setOrderId(orderId);
                    return product;
                }).toList();
        if (!added.isEmpty()) {
            domesticOrderProductService.saveBatch(added);
        }
    }

    /**
     * 覆盖交易信息：先查原表保留主键，用版本数据覆盖后 saveOrUpdate
     */
    private void applyTrade(Long versionId, Long orderId) {
        BizDomesticOrderTradeVersion tradeVersion = tradeVersionService.getOne(
                new LambdaQueryWrapper<BizDomesticOrderTradeVersion>()
                        .eq(BizDomesticOrderTradeVersion::getVersionId, versionId));
        if (tradeVersion == null) {
            return;
        }
        // 查原表，保留主键 ID 实现 saveOrUpdate
        BizDomesticOrderTrade trade = domesticOrderTradeService.getTradeByOrderId(orderId);
        if (trade == null) {
            trade = new BizDomesticOrderTrade();
            trade.setOrderId(orderId);
        }
        Long tradeId = trade.getTradeId();
        BeanUtils.copyProperties(tradeVersion, trade);
        trade.setTradeId(tradeId);
        trade.setOrderId(orderId);
        domesticOrderTradeService.saveOrUpdate(trade);
    }

    /**
     * 覆盖财务信息：先查原表保留主键，用版本数据覆盖后 saveOrUpdate
     */
    private void applyFinancialInfo(Long versionId, Long orderId) {
        BizDomesticOrderFinancialInfoVersion financeVersion = financialInfoVersionService.getOne(
                new LambdaQueryWrapper<BizDomesticOrderFinancialInfoVersion>()
                        .eq(BizDomesticOrderFinancialInfoVersion::getVersionId, versionId));
        if (financeVersion == null) {
            return;
        }
        // 查原表，保留主键 ID 实现 saveOrUpdate
        BizDomesticOrderFinancialInfo finance = domesticOrderFinancialInfoService.getFinancialInfoByOrderId(orderId);
        if (finance == null) {
            finance = new BizDomesticOrderFinancialInfo();
            finance.setOrderId(orderId);
        }
        Long financialId = finance.getFinancialId();
        BeanUtils.copyProperties(financeVersion, finance);
        finance.setFinancialId(financialId);
        finance.setOrderId(orderId);
        domesticOrderFinancialInfoService.saveOrUpdate(finance);
    }

    /**
     * 覆盖收款计划：先删除原表，再从版本表批量写入
     */
    private void applyCollectionPlans(Long versionId, Long orderId) {
        List<BizDomesticOrderCollectionPlanVersion> planVersions = collectionPlanVersionService.list(
                new LambdaQueryWrapper<BizDomesticOrderCollectionPlanVersion>()
                        .eq(BizDomesticOrderCollectionPlanVersion::getVersionId, versionId));
        // 先删除原表收款计划（无论版本表是否有数据，都要先删，再按版本表补回）
        domesticOrderCollectionPlanService.remove(new LambdaQueryWrapper<BizDomesticOrderCollectionPlan>()
                .eq(BizDomesticOrderCollectionPlan::getOrderId, orderId));
        if (CollUtil.isEmpty(planVersions)) {
            return;
        }
        // 从版本数据写入原表
        List<BizDomesticOrderCollectionPlan> plans = planVersions.stream().map(pv -> {
            BizDomesticOrderCollectionPlan p = new BizDomesticOrderCollectionPlan();
            BeanUtils.copyProperties(pv, p);
            p.setPlanId(IdWorker.getId());
            p.setOrderId(orderId);
            return p;
        }).collect(Collectors.toList());
        domesticOrderCollectionPlanService.saveBatch(plans);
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
     * 确保产品表（biz_domestic_order_product）中的 skuSnapshotId 引用不会断裂。
     * </p>
     *
     * @param versionId 版本ID
     * @param orderId   原内销订单ID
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
        productSpuSnapshotService.saveOrUpdateBatch(newSpuList);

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
     * 确保产品表（biz_domestic_order_product）中的 packageSnapshotId 引用不会断裂。
     * </p>
     *
     * @param versionId 版本ID
     * @param orderId   原内销订单ID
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
     * 删除版本表中的相关数据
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
        // 交易参数（无逻辑删除）
        tradeVersionService.remove(new LambdaQueryWrapper<BizDomesticOrderTradeVersion>()
                .eq(BizDomesticOrderTradeVersion::getVersionId, versionId));
        // 财务信息（无逻辑删除）
        financialInfoVersionService.remove(new LambdaQueryWrapper<BizDomesticOrderFinancialInfoVersion>()
                .eq(BizDomesticOrderFinancialInfoVersion::getVersionId, versionId));
        // 收款计划（无逻辑删除）
        collectionPlanVersionService.remove(new LambdaQueryWrapper<BizDomesticOrderCollectionPlanVersion>()
                .eq(BizDomesticOrderCollectionPlanVersion::getVersionId, versionId));
        // 费用（有逻辑删除，需要物理删除）
        costVersionService.deleteByVersionId(versionId);
    }

    private void deleteProductAndVersionSnapshot(Long versionId) {
        packSnapshotVersionService.remove(new LambdaQueryWrapper<BizProductPackSnapshotVersion>()
                .eq(BizProductPackSnapshotVersion::getVersionId, versionId));
        productVersionService.remove(new LambdaQueryWrapper<BizDomesticOrderProductVersion>()
                .eq(BizDomesticOrderProductVersion::getVersionId, versionId));
    }

    /**
     * 根据版本ID获取内销订单版本的详细快照信息
     *
     * @param versionId 版本ID (即 BizSaleOrderChange.id)
     * @return 详细版本信息
     */
    public BizDomesticOrderDetailVo getDomesticDetailByVersionId(Long versionId) {
        BizDomesticOrderDetailVo detailVo = new BizDomesticOrderDetailVo();

        // 1. 获取主表版本信息
        BizDomesticOrderBaseVersion baseVersion = getOne(new LambdaQueryWrapper<BizDomesticOrderBaseVersion>()
                .eq(BizDomesticOrderBaseVersion::getVersionId, versionId));
        if (baseVersion == null) {
            return null;
        }
        BizDomesticOrderBaseDetailRespVo orderBase = new BizDomesticOrderBaseDetailRespVo();
        BeanUtils.copyProperties(baseVersion, orderBase);

        // 2. 获取产品列表
        List<BizDomesticOrderProductDetailRespVo> productVersions = getVersionProductDetails(versionId, orderBase);
        detailVo.setOrderProducts(productVersions);
        // 设置订单基本信息
        detailVo.setOrderBase(buildVersionBaseDetail(baseVersion, detailVo.getOrderProducts()));

        // 3. 获取费用列表
        List<BizCostVersion> costVersions = costVersionService.list(
                new LambdaQueryWrapper<BizCostVersion>()
                        .eq(BizCostVersion::getVersionId, versionId));
        if (CollUtil.isNotEmpty(costVersions)) {
            List<BizCost> costs = new ArrayList<>();
            for (BizCostVersion cv : costVersions) {
                BizCost cost = new BizCost();
                BeanUtils.copyProperties(cv, cost);
                costs.add(cost);
            }
            detailVo.setOrderCosts(costs);
        }

        // 4. 获取交易信息
        BizDomesticOrderTradeVersion tradeVersion = tradeVersionService.getOne(
                new LambdaQueryWrapper<BizDomesticOrderTradeVersion>()
                        .eq(BizDomesticOrderTradeVersion::getVersionId, versionId));
        if (tradeVersion != null) {
            BizDomesticOrderTrade trade = new BizDomesticOrderTrade();
            BeanUtils.copyProperties(tradeVersion, trade);
            detailVo.setOrderTrade(trade);
        }

        // 5. 获取财务信息
        BizDomesticOrderFinancialInfoVersion financialVersion = financialInfoVersionService.getOne(
                new LambdaQueryWrapper<BizDomesticOrderFinancialInfoVersion>()
                        .eq(BizDomesticOrderFinancialInfoVersion::getVersionId, versionId));
        if (financialVersion != null) {
            BizDomesticOrderFinancialInfo finance = new BizDomesticOrderFinancialInfo();
            BeanUtils.copyProperties(financialVersion, finance);
            detailVo.setFinancialInfo(finance);
        }

        // 6. 获取收款计划
        List<BizDomesticOrderCollectionPlanVersion> planVersions = collectionPlanVersionService.list(
                new LambdaQueryWrapper<BizDomesticOrderCollectionPlanVersion>()
                        .eq(BizDomesticOrderCollectionPlanVersion::getVersionId, versionId));
        if (CollUtil.isNotEmpty(planVersions)) {
            List<BizDomesticOrderCollectionPlan> plans = new ArrayList<>();
            for (BizDomesticOrderCollectionPlanVersion pv : planVersions) {
                BizDomesticOrderCollectionPlan plan = new BizDomesticOrderCollectionPlan();
                BeanUtils.copyProperties(pv, plan);
                plans.add(plan);
            }
            detailVo.setCollectionPlans(plans);
        }
        return detailVo;
    }

    /**
     * 快照产品 SPU/SKU 快照信息
     * <p>SPU 通过 snapshotOrderId 与订单关联，SKU 通过 spuSnapshotId 与 SPU 关联</p>
     */
    private void snapshotProductSnapshots(Long orderId, Long versionId, BizDomesticOrderBase domesticOrder) {
        List<BizProductSpuSnapshot> spuSnapshots;
        if (domesticOrder.getSourceOrderId() != null) {
            spuSnapshots = productSpuSnapshotService.list(new LambdaQueryWrapper<BizProductSpuSnapshot>()
                    .in(BizProductSpuSnapshot::getSnapshotOrderId, Arrays.asList(domesticOrder.getSourceOrderId(), orderId)));
        } else {
            spuSnapshots = productSpuSnapshotService.list(new LambdaQueryWrapper<BizProductSpuSnapshot>().eq(BizProductSpuSnapshot::getSnapshotOrderId, orderId));
        }
        if (CollUtil.isEmpty(spuSnapshots)) {
            log.warn("内销订单 {} 没有产品 SPU 快照信息", orderId);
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
            log.warn("内销订单 {} 没有产品包装快照信息", orderId);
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
     * 查询某个版本下的所有内销订单产品（用于版本对比产品列表）
     *
     * @param versionId 版本ID
     * @return 产品列表
     */
    public BizDomesticOrderDetailVo getDomesticDetailByVersionIdWithDecorations(Long versionId, boolean deepSearch) {
        BizDomesticOrderBaseVersion baseVersion = getOne(new LambdaQueryWrapper<BizDomesticOrderBaseVersion>()
                .eq(BizDomesticOrderBaseVersion::getVersionId, versionId));
        if (baseVersion == null) {
            return null;
        }
        BizDomesticOrderDetailVo detailVo = getDomesticDetailByVersionId(baseVersion.getVersionId());
        if (Objects.nonNull(detailVo) && deepSearch) {
            BizDomesticOrderBaseDetailRespVo orderBase = detailVo.getOrderBase();
            List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(orderBase.getOrderId());
            //查询唛头信息
            detailVo.setMark(exportOrderBaseService.getMarkByOrderId(orderBase.getOrderId(), files));

            //查询运输方案
            detailVo.setTransPlanCards(bizOrderTransPlanService.getTransPlanBySaleId(orderBase.getOrderId(),
                    Objects.equals(BizOrderStatusEnum.CANCELLED.getValue(), orderBase.getOrderStatus())));
            //查询附件信息
            detailVo.setFiles(files);
        }
        return detailVo;
    }

    private BizDomesticOrderBaseDetailRespVo buildVersionBaseDetail(BizDomesticOrderBaseVersion baseVersion,
                                                                    List<BizDomesticOrderProductDetailRespVo> productDetails) {
        BizDomesticOrderBaseDetailRespVo baseDetail = new BizDomesticOrderBaseDetailRespVo();
        BeanUtil.copyProperties(baseVersion, baseDetail);

        List<Long> userIds = new ArrayList<>();
        userIds.add(baseVersion.getCreateBy());
        userIds.add(baseVersion.getCooperationBy());
        userIds.add(baseVersion.getFollowerId());
        List<SysUser> sysUsers = sysUserService.getUserByIds(userIds);
        Map<Long, String> userMap = sysUsers.stream()
                .collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName, (v1, v2) -> v1));
        if (ObjectUtil.equals(CommonConstants.SYSTEM_BY, baseVersion.getCreateBy())) {
            baseDetail.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR,
                    UserLocaleContextHolder.getLocale()));
        } else {
            baseDetail.setCreateName(userMap.getOrDefault(baseVersion.getCreateBy(), baseVersion.getCreateName()));
        }
        baseDetail.setCooperationName(userMap.get(baseVersion.getCooperationBy()));
        baseDetail.setFollowerName(userMap.get(baseVersion.getFollowerId()));
        baseDetail.setProcessStatus(baseVersion.getFlowStatus());
        baseDetail.setTotalOrderAmountInWords(HtmlToPdfUtils.convertToChinese(baseVersion.getTotalOrderAmount()));

        if (Objects.nonNull(baseDetail.getCurrencyTypeId())) {
            MBaseData data = sysBaseDataService.selectOneById(baseDetail.getCurrencyTypeId());
            baseDetail.setCurrencySymbol(Objects.nonNull(data) ? data.getCurrencySymbol() : "");
        }

        List<BizFileResp> orderFiles = fileRelatedSearchService.getFullFileByObjId(baseVersion.getOrderId());
        baseDetail.setFiles(orderFiles);

        List<Long> pdIds = productDetails.stream().map(BizDomesticOrderProduct::getPdId).toList();
        List<BizFileResp> prodFiles = fileRelatedSearchService.queryFileRespByObj(pdIds, FileObjTypeEnum.RELEVANT_FILE.getObjType());
        if (CollUtil.isNotEmpty(prodFiles)) {
            List<BizFileResp> files = baseDetail.getFiles();
            files.addAll(prodFiles);
            baseDetail.setFiles(files);
        }

        if (Objects.nonNull(baseVersion.getSourceOrderId())) {
            DownListVo clearingFormById = quotationSheetService.getClearingFormById(baseVersion.getSourceOrderId());
            if (clearingFormById != null) {
                baseDetail.setClearingFormId(clearingFormById.getId());
                baseDetail.setClearingFormName(clearingFormById.getValue());
            }
        }
        return baseDetail;
    }

    /**
     * 获取订单版本的产品详情
     *
     * @param versionId 订单版本id
     * @return 产品详情列表
     */
    public List<BizDomesticOrderProductDetailRespVo> getVersionProductDetails(Long versionId, BizDomesticOrderBase orderBase) {
        List<BizDomesticOrderProductVersion> productVersions = productVersionService.list(
                new LambdaQueryWrapper<BizDomesticOrderProductVersion>()
                        .eq(BizDomesticOrderProductVersion::getVersionId, versionId));
        if (CollUtil.isEmpty(productVersions)) {
            return new ArrayList<>();
        }
        Long orderId = productVersions.get(0).getOrderId();
        if (orderBase == null) {
            orderBase = domesticOrderBaseService.checkAndGetOrder(orderId);
        }
        // 设置币别 前端对比使用
        BizDomesticOrderBase finalOrderBase = orderBase;
        productVersions.forEach(v -> v.setCurrencyType(finalOrderBase.getCurrencyType()));
        List<BizDomesticOrderProductDetailRespVo> productDetails =
                BeanUtil.copyToList(productVersions, BizDomesticOrderProductDetailRespVo.class);
        fillVersionProductSpuSnapshot(versionId, productDetails);
        fillVersionProductPackSnapshot(versionId, productDetails);
        fillVersionProductAvailableStock(productDetails);
        return productDetails;
    }

    private void fillVersionProductAvailableStock(List<BizDomesticOrderProductDetailRespVo> productDetails) {
        List<Long> pdIds = productDetails.stream().map(BizDomesticOrderProduct::getPdId).toList();
        Map<Long, BigDecimal> stockMap = wmsInvRemoteQueryService.queryPdInventoryMap(
                pdIds, Collections.singletonList(WarehouseTypeEnum.STANDARD.getValue()));
        for (BizDomesticOrderProductDetailRespVo product : productDetails) {
            product.setAvailableStock(stockMap.getOrDefault(product.getPdId(), BigDecimal.ZERO));
        }
    }

    private void fillVersionProductSpuSnapshot(Long versionId,
                                               List<BizDomesticOrderProductDetailRespVo> productDetails) {
        List<BizProductSpuSnapshotVersion> spuSnapshotVersions = spuSnapshotVersionService.list(
                new LambdaQueryWrapper<BizProductSpuSnapshotVersion>()
                        .eq(BizProductSpuSnapshotVersion::getVersionId, versionId));
        if (CollUtil.isEmpty(spuSnapshotVersions)) {
            return;
        }
        List<BizProductSpuSnapshot> spuSnapshots = BeanUtil.copyToList(spuSnapshotVersions, BizProductSpuSnapshot.class);
        CommonSpuSnapshotConvertUtil.convert(spuSnapshots, productDetails);
    }

    private void fillVersionProductPackSnapshot(Long versionId,
                                                List<BizDomesticOrderProductDetailRespVo> productDetails) {
        List<BizProductPackSnapshotVersion> packSnapshotVersions = packSnapshotVersionService.list(
                new LambdaQueryWrapper<BizProductPackSnapshotVersion>()
                        .eq(BizProductPackSnapshotVersion::getVersionId, versionId));
        if (CollUtil.isEmpty(packSnapshotVersions)) {
            return;
        }
        Map<Long, BizProductPackSnapshotVersion> packSnapshotMap = packSnapshotVersions.stream()
                .filter(snapshot -> snapshot.getPdPackageSnapshotId() != null)
                .collect(Collectors.toMap(BizProductPackSnapshotVersion::getPdPackageSnapshotId,
                        Function.identity(), (v1, v2) -> v1));
        for (BizDomesticOrderProductDetailRespVo productDetail : productDetails) {
            BizProductPackSnapshotVersion packSnapshot = packSnapshotMap.get(productDetail.getPackageSnapshotId());
            if (packSnapshot != null) {
                BeanUtil.copyProperties(packSnapshot, productDetail, "id");
            }
        }
    }

    /**
     * 内销订单基础信息调整
     *
     * @param partialVo 保存的数据
     * @return 是否保存成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> updatePartialBase(EditPartialVo partialVo) {
        bizSaleOrderChangeVersionCheckService.checkDomesticOrder(getById(partialVo.getId()));
        UpdateWrapper<BizDomesticOrderBaseVersion> updateWrapper =
                EntityPartialUpdateUtil.buildUpdateWrapper(BizDomesticOrderBaseVersion.class, partialVo.getId(), partialVo.getFieldMap());
        update(updateWrapper);
        return BaseResult.ofSuccess();
    }

    /**
     * 预校验内销变更录入的产品数量。
     *
     * @param request 原销售订单、产品及两类目标数量
     * @return 数量校验结果
     * @throws ServiceException 当前履约事实或减量目标不满足校验规则
     */
    public BaseResult<Void> checkDomesticProductQuantity(BizSaleOrderQuantityVerifyReqVo request) {
        // 1. 校验单据组织及原销售产品身份。
        log.debug("预校验内销变更产品数量，saleId={}，pdId={}", request.getSaleId(), request.getPdId());
        BizDomesticOrderBase order = domesticOrderBaseService.checkAndGetOrder(request.getSaleId());
        if (!Objects.equals(order.getOrgId(), SecurityUtil.getSimpleUser().getOrgId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_ORDER_NO_EXIST);
        }
        List<BizDomesticOrderProductDetailRespVo> products = domesticOrderProductService.getProductDetailByOrderId(request.getSaleId());
        if (CollUtil.isEmpty(products)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }
        BizDomesticOrderProductDetailRespVo product = products.stream()
                .filter(row -> Objects.equals(row.getPdId(), request.getPdId())).findFirst().orElse(null);
        if (product == null) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }

        // 2. 校验数量上限，再按原销售产品行核对履约下限。
        BigDecimal targetNormal = request.getNormalQuantity();
        BigDecimal targetGiveaway = request.getGiveawayQuantity();
        if (AmountUtil.compareGreater(targetNormal, product.getCount())
                || AmountUtil.compareGreater(targetGiveaway, product.getGiveawayCount())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39564);
        }
        ReservationBillInfoDto sale = new ReservationBillInfoDto();
        sale.setReservationBillId(order.getOrderId());
        sale.setReservationBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        sale.setReservationBillCode(order.getOrderCode());
        sale.setReservationBillCreatorId(order.getPreparedBy());
        SaleChangeQuantityDemand demand = new SaleChangeQuantityDemand(product.getId(), product.getPdCode(),
                product.getCount(), product.getGiveawayCount(), targetNormal, targetGiveaway, false);
        BaseResult<Void> result = saleChangeQuantityService.checkProductReduction(sale, product.getSpuSnapshotId(), demand,
                order.getShipmentStatus(), product.getNormalOutboundQuantity(), product.getGiveawayOutboundQuantity());
        log.debug("内销变更产品数量预校验完成，saleId={}，productId={}，code={}", request.getSaleId(), product.getId(), result.getCode());
        return result;
    }

    /**
     * 内销订单删除校验
     *
     * @param bizSaleOrderQuantityDelVerifyReqVo 数量校验参数
     * @return 校验结果
     */
    public BaseResult<Void> checkDomesticProductDelQuantity(BizSaleOrderQuantityDelVerifyReqVo bizSaleOrderQuantityDelVerifyReqVo) {
        List<BizDomesticOrderProductDetailRespVo> productList = domesticOrderProductService.getProductDetailByOrderId(bizSaleOrderQuantityDelVerifyReqVo.getSaleId());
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
                .map(BizDomesticOrderProductDetailRespVo::getPdCode).collect(Collectors.joining(StrPool.COMMA));
        if (StringUtils.isNotBlank(noRemoveNames)) {
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.E39567, noRemoveNames);
        }
        return BaseResult.ofSuccess();
    }

    public void checkSaveDomesticProductQuantity(Long domesticOrderId, List<BizSaleOrderQuantityVerifyReqVo> bizSaleOrderQuantityVerifyReqVos) {
        List<BizDomesticOrderProduct> productList = domesticOrderProductService.getProductDetailListByOrderId(domesticOrderId);
        if (CollUtil.isEmpty(productList)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }

        // 拆单场景同一pdId可能多行，按pdId累加，避免toMap重复键异常
        Map<Long, BigDecimal> newProductMap = bizSaleOrderQuantityVerifyReqVos.stream()
                .collect(Collectors.toMap(BizSaleOrderQuantityVerifyReqVo::getPdId,
                        reqVo -> AmountUtil.add(reqVo.getNormalQuantity(), reqVo.getGiveawayQuantity()),
                        AmountUtil::add));

        List<BizDomesticOrderProduct> list = productList.stream()
                .filter(product -> Objects.nonNull(product.getNormalOutboundQuantity()) && product.getNormalOutboundQuantity().compareTo(BigDecimal.ZERO) > 0)
                .filter(product -> !newProductMap.containsKey(product.getPdId())).toList();
        if (CollUtil.isNotEmpty(list)) {
            String productName = list.stream().map(BizCommonSpuSnapshotVo::getPdCode).collect(Collectors.joining(","));
            throw new ServiceException(BusinessCenterErrorCode.E39567, productName);
        }

        Map<Long, List<BizDomesticOrderProduct>> oldProductMap = productList.stream()
                .collect(Collectors.groupingBy(BizDomesticOrderProduct::getPdId));
        for (Map.Entry<Long, BigDecimal> entry : newProductMap.entrySet()) {
            List<BizDomesticOrderProduct> oldProducts = oldProductMap.get(entry.getKey());
            BigDecimal num = oldProducts.stream()
                    .map(p -> Optional.ofNullable(p.getCount()).orElse(BigDecimal.ZERO)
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
}
