package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizOrderLockService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.dao.WmsOutQualityInspectionMapper;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProductSku;
import com.huake.erp.wms.entity.WmsOutQualityInspectionSourceProducer;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.vo.req.AppWmsOutQualityInspectionBaseEditVo;
import com.huake.erp.wms.vo.req.AppWmsOutQualityInspectionProductEditVo;
import com.huake.erp.wms.vo.req.AppWmsOutQualityInspectionProductSkuEditVo;
import com.huake.erp.wms.vo.resp.quality.AppWmsOutQualityInspectionDetailVo;
import com.huake.erp.wms.vo.resp.quality.AppWmsOutQualityInspectionPageRespVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionProductDetailVo;
import com.huake.erp.wms.vo.search.AppWmsOutQualityInspectionSearchVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2024-01-30
 */
@Slf4j
@Service
public class AppWmsOutQualityInspectionService extends ServiceImpl<WmsOutQualityInspectionMapper, WmsOutQualityInspection> {

    @Resource
    private WmsOutQualityInspectionService wmsOutQualityInspectionService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsOutQualityInspectionProductService wmsOutQualityInspectionProductService;
    @Resource
    private WmsOutQualityInspectionProductSkuService wmsOutQualityInspectionProductSkuService;
    @Resource
    private WmsOutQualityInspectionSourceProducerService outQualityInspectionSourceProducerService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;


    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    public BaseResult<Page<AppWmsOutQualityInspectionPageRespVo>> appPage(AppWmsOutQualityInspectionSearchVo pageVo) {
        pageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNotNull(pageVo.getEndTime())) {
            pageVo.setEndTime(DateUtil.endOfDay(pageVo.getEndTime()));
        }
        Page<AppWmsOutQualityInspectionPageRespVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.appPage(page, pageVo));
    }

    public BaseResult<AppWmsOutQualityInspectionDetailVo> detail(Long inspectionId) {
        WmsOutQualityInspection wmsOutQualityInspection = getById(inspectionId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(wmsOutQualityInspection)
                || !Objects.equals(wmsOutQualityInspection.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_NOT_EXISTS);
        }
        AppWmsOutQualityInspectionDetailVo detailVo = new AppWmsOutQualityInspectionDetailVo();
        AppWmsOutQualityInspectionDetailVo.InspectionBase inspectionBase = new AppWmsOutQualityInspectionDetailVo.InspectionBase();
        BeanUtil.copyProperties(wmsOutQualityInspection, inspectionBase);

        List<WmsOutQualityInspectionSourceProducer> producers = outQualityInspectionSourceProducerService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsOutQualityInspectionSourceProducer>()
                        .eq(WmsOutQualityInspectionSourceProducer::getInspectionId, inspectionId));
        if (CollUtil.isNotEmpty(producers)) {
            inspectionBase.setSourceBillUserName(producers.get(0).getSourceBillUserName());
        }

        detailVo.setInspection(inspectionBase);


        List<WmsOutQualityInspectionProductDetailVo> products = wmsOutQualityInspectionProductService
                .getVoByInspectionIdsWithPdMainPath(Collections.singletonList(inspectionId));
        List<AppWmsOutQualityInspectionProductEditVo> inspectionProducts = new ArrayList<>(products.size());
        for (WmsOutQualityInspectionProductDetailVo product : products) {
            AppWmsOutQualityInspectionProductEditVo inspectionProduct = new AppWmsOutQualityInspectionProductEditVo();
            BeanUtil.copyProperties(product, inspectionProduct);
            inspectionProducts.add(inspectionProduct);
        }
        detailVo.setProducts(inspectionProducts);

        detailVo.setFiles(fileRelatedSearchService.getFullFileByObjId(inspectionId));

        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 查询单个产品详情
     *
     * @param id 产品ID
     * @return 产品主键信息
     */
    public BaseResult<WmsOutQualityInspectionProductDetailVo> productDetail(Long id) {
        WmsOutQualityInspectionProductDetailVo detailVo = new WmsOutQualityInspectionProductDetailVo();
        List<WmsOutQualityInspectionProductDetailVo> productList = wmsOutQualityInspectionProductService.getProductByPrimaryKey(Collections.singletonList(id));
        if (CollUtil.isNotEmpty(productList)) {
            detailVo = productList.get(0);
        }
        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 保存手机端检验的单个商品及其批次结果。
     *
     * @param editVo 检验表单
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> editProduct(AppWmsOutQualityInspectionProductEditVo editVo) {
        log.debug("保存手机端检验的单个商品及其批次结果。 inspectionId={}", editVo.getInspectionId());
        // 1. 持销售来源锁校验原检验单和商品。
        saleQuantityGate.holdPackingInspection(editVo.getInspectionId());
        WmsOutQualityInspection wmsOutQualityInspection = baseMapper.selectById(editVo.getInspectionId());
        if (Objects.isNull(wmsOutQualityInspection)) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_NOT_EXISTS);
        }
        if (Objects.equals(wmsOutQualityInspection.getInspectionStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                || Objects.equals(wmsOutQualityInspection.getInspectionStatus(), BizOrderStatusEnum.CANCELLED.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_INSPECTION_STATUS_ERROR);
        }

        WmsOutQualityInspectionProduct product = wmsOutQualityInspectionProductService.getById(editVo.getId());
        if (product == null || !Objects.equals(product.getInspectionId(), editVo.getInspectionId())) {
            return BaseResult.ofFail(WmsErrorCode.PRODUCT_INFORMATION_HAS_BEEN_DELETED);
        }
        // 2. 保存检验批次并重新汇总检验结果。
        buildProductAndSkus(product, editVo);
        wmsOutQualityInspectionProductService.updateById(product);

        //修改单据检验状态
        if (PcsFlowStateEnum.REJECTED.getCode().equals(wmsOutQualityInspection.getFlowState())) {
            wmsOutQualityInspection.setInspectionStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            processOperation.disable(wmsOutQualityInspection.getInspectionId());
        }
        List<WmsOutQualityInspectionProductDetailVo> inspectionProducts = wmsOutQualityInspectionProductService
                .getVoByInspectionIds(CollUtil.newArrayList(editVo.getInspectionId()));
        wmsOutQualityInspection.setInspectionResult(getInspectionResult(inspectionProducts));
        SecurityUserInfo user = SecurityUtil.getUser();
        wmsOutQualityInspection.setInspectorId(user.getUserId());
        wmsOutQualityInspection.setInspectorName(user.getRealName());
        wmsOutQualityInspection.setCreateBy(user.getUserId());
        wmsOutQualityInspection.setCreateName(user.getRealName());
        wmsOutQualityInspection.setCreateTime(new Date());
        updateById(wmsOutQualityInspection);

        return BaseResult.ofSuccess();
    }

    /**
     * 获取出库检验单检验结果
     *
     * @param products 出库检验单商品新
     * @return 出库检验单检验结果
     */
    private Integer getInspectionResult(List<WmsOutQualityInspectionProductDetailVo> products) {
        if (CollUtil.isEmpty(products)) {
            return WmsInspectionResultEnum.UN_INSPECTION.getValue();
        }
        List<WmsOutQualityInspectionProductSku> skuList = products.stream().flatMap(v -> v.getSkuList().stream()).toList();
        // 全部合格
        if (skuList.stream().allMatch(sku -> Objects.equals(sku.getInspectionResult(), WmsInspectionResultEnum.ALL_QUALIFIED.getValue()))) {
            return WmsInspectionResultEnum.ALL_QUALIFIED.getValue();
        }
        // 不合格
        if (skuList.stream().allMatch(sku -> Objects.equals(sku.getInspectionResult(), WmsInspectionResultEnum.UN_QUALIFIED.getValue()))) {
            // 不合格
            return WmsInspectionResultEnum.UN_QUALIFIED.getValue();
        }
        // 部分合格
        return WmsInspectionResultEnum.PART_QUALIFIED.getValue();
    }

    /**
     * 保存手机端出库检验单及已录入的检验结果。
     *
     * @param editVo 检验表单
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(AppWmsOutQualityInspectionBaseEditVo editVo) {
        log.debug("保存手机端出库检验单及已录入的检验结果。 inspectionId={}", editVo.getInspectionId());
        // 1. 持销售来源锁校验检验单状态。
        Long inspectionId = editVo.getInspectionId();
        saleQuantityGate.holdPackingInspection(inspectionId);
        WmsOutQualityInspection inspection = getById(inspectionId);
        if (Objects.isNull(inspection)) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_NOT_EXISTS);
        }
        // 校验出库检验单的制单人是否为系统制单人
        BizOrderLockService.verifyLock(inspectionId, inspection.getInspectorId(),
                BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET);

        boolean unCompleted =
                Objects.equals(inspection.getInspectionStatus(),
                        BizOrderStatusEnum.UN_COMPLETED.getValue());
        Map<Long, Integer> flowStateMap = processOperation.getFlowStateMap(Collections.singletonList(inspectionId));
        Integer processStatus = flowStateMap.get(inspectionId);
        boolean execute =
                Objects.equals(inspection.getInspectionStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                        && Objects.equals(PcsFlowStateEnum.REJECTED.getCode(), processStatus);
        if (!(unCompleted || execute)) {
            ErrorCodeModel errorCodeModel = WmsErrorCode.OUT_QUALITY_INSPECTION_INSPECTION_STATUS_ERROR;
            return BaseResult.ofFail(errorCodeModel);
        }
        //更新基础表信息
        WmsOutQualityInspection update = new WmsOutQualityInspection();
        update.setInspectionId(inspectionId);
        update.setOrderRemarks(editVo.getOrderRemarks());
        update.setInspectorId(SecurityUtil.getUser().getUserId());
        update.setInspectorName(SecurityUtil.getUser().getRealName());
        update.setInspectionStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        update.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());

        // 2. 校验明细归属、保存结果并重新汇总检验单。
        List<AppWmsOutQualityInspectionProductEditVo> editVoProducts = editVo.getProducts();
        if (CollUtil.isNotEmpty(editVoProducts)) {
            List<Long> ids = editVoProducts.stream().map(AppWmsOutQualityInspectionProductEditVo::getId).toList();
            List<WmsOutQualityInspectionProduct> inspectionProducts = wmsOutQualityInspectionProductService.getBaseMapper().selectByIds(ids);
            if (ids.size() != inspectionProducts.size()
                    || inspectionProducts.stream().anyMatch(row -> !Objects.equals(row.getInspectionId(), inspectionId))) {
                return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_PRODUCT_ERROR);
            }
            Map<Long, AppWmsOutQualityInspectionProductEditVo> pdEditMap = editVoProducts.stream()
                    .collect(Collectors.toMap(AppWmsOutQualityInspectionProductEditVo::getId, p -> p));
            for (WmsOutQualityInspectionProduct product : inspectionProducts) {
                AppWmsOutQualityInspectionProductEditVo productEditVo = pdEditMap.get(product.getId());
                buildProductAndSkus(product, productEditVo);
            }
            wmsOutQualityInspectionProductService.updateBatchById(inspectionProducts);
        }

        List<WmsOutQualityInspectionProductDetailVo> products = wmsOutQualityInspectionProductService
                .getVoByInspectionIds(CollUtil.newArrayList(editVo.getInspectionId()));
        update.setInspectionResult(getInspectionResult(products));
        // 明细校验通过后再停用原审批。
        processOperation.disable(inspection.getInspectionId());
        updateById(update);
        sysFileService.updateFileRelated(editVo.getFileReq(), inspectionId);
        return BaseResult.ofSuccess();
    }

    /**
     * 出库检验 SKU 行提示标识：批次行优先返回系统批次号，旧行回退 SKU 编码。
     *
     * @param sku 出库检验 SKU 行
     * @return 提示标识
     */
    private String batchRowLabel(WmsOutQualityInspectionProductSku sku) {
        return sku.getSystemBatchNo() != null && !sku.getSystemBatchNo().isBlank()
                ? sku.getSystemBatchNo() : sku.getSkuPdCode();
    }

    private void buildProductAndSkus(WmsOutQualityInspectionProduct product, AppWmsOutQualityInspectionProductEditVo productEditVo) {
        product.setOutWarehouseType(productEditVo.getOutWarehouseType());

        List<AppWmsOutQualityInspectionProductSkuEditVo> skuEditVos = productEditVo.getSkuList();
        if (CollUtil.isNotEmpty(skuEditVos)) {
            List<Long> skuIds = skuEditVos.stream().map(AppWmsOutQualityInspectionProductSkuEditVo::getId).toList();
            List<WmsOutQualityInspectionProductSku> skus = wmsOutQualityInspectionProductSkuService.getBaseMapper().selectByIds(skuIds);
            // 拒绝引用检测单已清理的批次行或其他商品的批次行。
            if (skuIds.size() != skus.size()
                    || skus.stream().anyMatch(row -> !Objects.equals(row.getInspectionProductId(), product.getId()))) {
                throw new ServiceException(WmsErrorCode.OUT_QUALITY_INSPECTION_PRODUCT_ERROR);
            }
            Map<Long, AppWmsOutQualityInspectionProductSkuEditVo> skuEditMap = skuEditVos.stream()
                    .collect(Collectors.toMap(AppWmsOutQualityInspectionProductSkuEditVo::getId, s -> s));

            for (WmsOutQualityInspectionProductSku sku : skus) {
                AppWmsOutQualityInspectionProductSkuEditVo skuEditVo = skuEditMap.get(sku.getId());
                if (skuEditVo != null) {
                    // 批次行校验：合格+不合格必须等于检验数量，检验数量不得超过该批次送检数量
                    BigDecimal qualifiedNum = skuEditVo.getQualifiedNum() == null
                            ? BigDecimal.ZERO : skuEditVo.getQualifiedNum();
                    BigDecimal unqualifiedNum = skuEditVo.getUnqualifiedNum() == null
                            ? BigDecimal.ZERO : skuEditVo.getUnqualifiedNum();
                    BigDecimal inspectionNum = sku.getInspectionNum() == null
                            ? BigDecimal.ZERO : sku.getInspectionNum();
                    BigDecimal shipmentQuantityNum = sku.getShipmentQuantityNum() == null
                            ? BigDecimal.ZERO : sku.getShipmentQuantityNum();
                    if (qualifiedNum.add(unqualifiedNum).compareTo(inspectionNum) != 0
                            || inspectionNum.compareTo(shipmentQuantityNum) > 0) {
                        throw new ServiceException(WmsErrorCode.OUT_INSPECTION_BATCH_QTY_EXCEEDED,
                                batchRowLabel(sku));
                    }
                    sku.setQualifiedNum(skuEditVo.getQualifiedNum());
                    sku.setUnqualifiedNum(skuEditVo.getUnqualifiedNum());
                    sku.setQualifiedRate(skuEditVo.getQualifiedRate());
                    sku.setUnqualifiedReason(skuEditVo.getUnqualifiedReason());

                    // 根据 SPU 的检验方式判断 SKU 的检验结果
                    if (NumberUtil.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.ALL_INSPECTION.getValue())) {
                        if (NumberUtil.equals(skuEditVo.getQualifiedRate(), BigDecimal.ZERO)) {
                            sku.setInspectionResult(WmsInspectionResultEnum.UN_QUALIFIED.getValue());
                        } else if (NumberUtil.equals(skuEditVo.getQualifiedRate(), new BigDecimal(NumberConstants.ONE_HUNDRED))) {
                            sku.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
                        } else {
                            sku.setInspectionResult(WmsInspectionResultEnum.PART_QUALIFIED.getValue());
                        }
                    } else if (NumberUtil.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.PART_INSPECTION.getValue())) {
                        if (NumberUtil.equals(skuEditVo.getQualifiedRate(), new BigDecimal(NumberConstants.ONE_HUNDRED))) {
                            sku.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
                        } else {
                            sku.setInspectionResult(WmsInspectionResultEnum.UN_QUALIFIED.getValue());
                        }
                    } else if (NumberUtil.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.FREE_INSPECTION.getValue())) {
                        sku.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
                    }
                }
            }
            wmsOutQualityInspectionProductSkuService.updateBatchById(skus);

            // 根据所有的 SKU 判断 SPU 的检验结果
            if (skus.stream().allMatch(sku -> Objects.equals(sku.getInspectionResult(), WmsInspectionResultEnum.ALL_QUALIFIED.getValue()))) {
                product.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
            } else if (skus.stream().allMatch(sku -> Objects.equals(sku.getInspectionResult(), WmsInspectionResultEnum.UN_QUALIFIED.getValue()))) {
                product.setInspectionResult(WmsInspectionResultEnum.UN_QUALIFIED.getValue());
            } else {
                product.setInspectionResult(WmsInspectionResultEnum.PART_QUALIFIED.getValue());
            }
        } else {
            if (NumberUtil.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.FREE_INSPECTION.getValue())) {
                product.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
            } else {
                product.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
            }
        }
    }

    /**
     * 保存并提交手机端出库检验单。
     *
     * @param editVo 检验表单
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(AppWmsOutQualityInspectionBaseEditVo editVo) {
        log.debug("保存并提交手机端出库检验单。 inspectionId={}", editVo.getInspectionId());
        // 1. 保存当前检验明细并检查结果。
        BaseResult<Object> result = edit(editVo);
        if (!result.isSuccess()) {
            return result;
        }

        // 2. 重新读取已保存的检验单并发起审批。
        WmsOutQualityInspection wmsOutQualityInspection = getById(editVo.getInspectionId());
        if (Objects.isNull(wmsOutQualityInspection)) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_NOT_EXISTS);
        }

        boolean unCompleted =
                Objects.equals(wmsOutQualityInspection.getInspectionStatus(),
                        BizOrderStatusEnum.UN_COMPLETED.getValue());
        Map<Long, Integer> flowStateMap = processOperation.getFlowStateMap(Collections.singletonList(editVo.getInspectionId()));
        Integer processStatus = flowStateMap.get(editVo.getInspectionId());
        boolean execute =
                Objects.equals(wmsOutQualityInspection.getInspectionStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                        && Objects.equals(PcsFlowStateEnum.REJECTED.getCode(), processStatus);
        if (!(unCompleted || execute)) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_SUBMIT_STATUS_ERROR);
        }
        // 将单子改为执行中
        WmsOutQualityInspection update = new WmsOutQualityInspection();
        update.setInspectionId(wmsOutQualityInspection.getInspectionId());
        update.setInspectionStatus(BizOrderStatusEnum.EXECUTE.getValue());
        update.setFlowState(PcsFlowStateEnum.PENDING.getCode());
        updateById(update);

        // 发起流程
        processOperation.createProcess(getPcsSubmitParam(editVo, wmsOutQualityInspection))
                .addTrigger(PcsHiTriggerEnum.AGREE, wmsOutQualityInspectionService::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, wmsOutQualityInspectionService::reject)
                .setStateColumn(WmsOutQualityInspection::getFlowState)
                .start();
        return BaseResult.ofSuccess();
    }

    /**
     * 获取流程提交参数
     *
     * @param editVo                  编辑参数
     * @param wmsOutQualityInspection 质检单
     * @return PcsSubmitParam
     */
    private PcsSubmitParam getPcsSubmitParam(AppWmsOutQualityInspectionBaseEditVo editVo, WmsOutQualityInspection wmsOutQualityInspection) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(editVo.getInstanceId());
        p.setFormId(editVo.getInspectionId());
        p.setFormCode(wmsOutQualityInspection.getInspectionCode());
        p.setPreparedBy(wmsOutQualityInspection.getInspectorId());
        p.setPreparedName(wmsOutQualityInspection.getInspectorName());
        p.setBillDate(wmsOutQualityInspection.getDocumentDate());
        p.setBillType(BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET.getValue());
        p.setBizFormData(wmsOutQualityInspection);
        return p;
    }
}
