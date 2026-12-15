package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizOrderLockService;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.service.PmOutsourcingPackingBaseService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.api.dto.AllocatedInventoryDetailRespDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.enums.SystemBatchTypeEnum;
import com.huake.erp.wms.dao.WmsOutQualityInspectionMapper;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProductSku;
import com.huake.erp.wms.entity.WmsOutQualityInspectionSourceProducer;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.enums.WmsInQualityInspectionCycleEnum;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionBaseEditVo;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionEditVo;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionProductEditVo;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionViewSubmitReq;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionVo;
import com.huake.erp.wms.vo.req.WmsPackingInspectionReq;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionCreatorVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionDetailVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionPageRespVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionProductDetailVo;
import com.huake.erp.wms.vo.search.WmsOutQualityInspectionSearchVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 出库检验单 服务实现类
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.WSM_OUT_INSPECTION})
public class WmsOutQualityInspectionService
        extends ServiceImpl<WmsOutQualityInspectionMapper, WmsOutQualityInspection> implements IFileObjService {
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysCodeRuleBillService billService;
    @Resource
    private WmsOutQualityInspectionService outQualityInspectionService;
    @Resource
    private WmsOutQualityInspectionSourceProducerService wmsOutQualityInspectionSourceProducerService;
    @Resource
    private WmsOutQualityInspectionProductService wmsOutQualityInspectionProductService;
    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;
    @Resource
    private WmsOutQualityInspectionProductSkuService wmsOutQualityInspectionProductSkuService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private WmsPackingBaseService wmsPackingBaseService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private PmOutsourcingPackingBaseService pmOutsourcingPackingBaseService;

    /**
     * 分页查询出库检验单
     *
     * @param pageVo 查询条件
     * @return 出库检验单分页信息
     */
    public BaseResult<Page<WmsOutQualityInspectionPageRespVo>> page(WmsOutQualityInspectionSearchVo pageVo) {
        // 设置组织id
        pageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<WmsOutQualityInspectionPageRespVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        Page<WmsOutQualityInspectionPageRespVo> result = baseMapper.page(page, pageVo);
        if (CollUtil.isEmpty(result.getRecords())) {
            return BaseResult.ofSuccess(result);
        }

        // 设置源制单人信息
        setSourceBillUserName(result.getRecords());

        // 设置源单单号信息
        setSourceBillCode(result.getRecords());

        return BaseResult.ofSuccess(result);
    }

    /**
     * 根据出库检验单获取详细信息
     *
     * @param inspectionId 出库检验单主键id
     * @return 出库检验单详细信息
     */
    public BaseResult<WmsOutQualityInspectionDetailVo> detail(Long inspectionId) {
        WmsOutQualityInspection wmsOutQualityInspection = getById(inspectionId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(wmsOutQualityInspection)
                || !Objects.equals(wmsOutQualityInspection.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_NOT_EXISTS);
        }

        WmsOutQualityInspectionDetailVo wmsOutQualityInspectionDetailVo = new WmsOutQualityInspectionDetailVo();

        // 1. 设置 出库检验单基本信息
        WmsOutQualityInspectionPageRespVo inspection = new WmsOutQualityInspectionPageRespVo();
        BeanUtil.copyProperties(wmsOutQualityInspection, inspection);
        // 设置源制单人信息
        setSourceBillUserName(Collections.singletonList(inspection));
        wmsOutQualityInspectionDetailVo.setInspection(inspection);

        // 2. 设置 出库检验单产品信息
        List<WmsOutQualityInspectionProductDetailVo> products =
                wmsOutQualityInspectionProductService.getVoByInspectionIdsWithPdMainPath(Collections.singletonList(inspectionId));
        wmsOutQualityInspectionDetailVo.setProducts(products);

        // 3. 设置附件信息
        wmsOutQualityInspectionDetailVo.setFiles(fileRelatedSearchService.getFullFileByObjId(inspection.getInspectionId()));

        return BaseResult.ofSuccess(wmsOutQualityInspectionDetailVo);
    }

    /**
     * 获取制单人信息
     *
     * @return 制单人筛选信息
     */
    public BaseResult<List<WmsOutQualityInspectionCreatorVo>> getCreator() {
        WmsOutQualityInspectionSearchVo vo = new WmsOutQualityInspectionSearchVo();
        vo.setOrgId(SecurityUtil.getUser().getOrgId());
        List<WmsOutQualityInspectionCreatorVo> result = baseMapper.getCreator(vo);
        Locale locale = UserLocaleContextHolder.getLocale();
        result.forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setUserName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale));
            }
        });
        return BaseResult.ofSuccess(result.stream().filter(Objects::nonNull).toList());
    }

    /**
     * 获取源制单人信息
     *
     * @return 源制单人筛选信息
     */
    public BaseResult<List<WmsOutQualityInspectionCreatorVo>> getSourceProducer() {
        WmsOutQualityInspectionSearchVo vo = new WmsOutQualityInspectionSearchVo();
        vo.setOrgId(SecurityUtil.getUser().getOrgId());
        List<WmsOutQualityInspectionCreatorVo> result = baseMapper.getSourceProducer(vo);
        return BaseResult.ofSuccess(result.stream().filter(Objects::nonNull).toList());
    }

    /**
     * 出库检验单编辑
     *
     * @param editVo 需要编辑的数据
     * @param isSubmit 是否同时提交审批
     * @return 是否编辑成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsOutQualityInspection.class, ids = "#p0.inspection.inspectionId", statusColumn = "inspection_status")
    public BaseResult<Object> edit(WmsOutQualityInspectionBaseEditVo editVo, boolean isSubmit) {
        WmsOutQualityInspectionEditVo inspection = editVo.getInspection();
        // 1. 锁定销售来源，核对最新检验明细和数量基数。
        saleQuantityGate.holdPackingInspection(inspection.getInspectionId());
        BaseResult<Object> result = checkInspection(inspection, isSubmit);
        if (Objects.nonNull(result)) {
            return result;
        }

        if (!hasCurrentPackingProducts(inspection.getInspectionId(), editVo.getProducts())) {
            log.info("出库检验明细或送检数量已变更，拒绝旧页提交，inspectionId={}", inspection.getInspectionId());
            return BaseResult.ofFail(WmsErrorCode.OUT_INSPECTION_QUANTITY_CHANGED);
        }
        result = checkProduct(editVo.getProducts());
        if (Objects.nonNull(result)) {
            return result;
        }

        // 2. 按当前单据状态保存检验结果及附件。
        processOperation.disable(inspection.getInspectionId());

        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 更新基础信息表
        WmsOutQualityInspection update = new WmsOutQualityInspection();
        BeanUtil.copyProperties(inspection, update);
        update.setInspectorId(simpleUser.getUserId());
        update.setInspectorName(simpleUser.getRealName());
        update.setInspectionStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        update.setInspectionResult(getInspectionResult(editVo.getProducts()));
        updateById(update);

        // 更新出库检验单产品信息
        wmsOutQualityInspectionProductService.updateBatch(editVo.getProducts());

        // 更新出库检验单附件信息
        sysFileService.updateFileRelated(editVo.getFileReq(), inspection.getInspectionId());
        return BaseResult.ofSuccess();
    }

    /**
     * 销售变更后，先校验旧页面提交的拣配产品和检验数量基数。
     */
    private boolean hasCurrentPackingProducts(Long inspectionId, List<WmsOutQualityInspectionProductEditVo> products) {
        WmsOutQualityInspection row = getById(inspectionId);
        if (row == null || !Objects.equals(row.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            return true;
        }
        List<WmsOutQualityInspectionProductDetailVo> current = wmsOutQualityInspectionProductService.getVoByInspectionIds(List.of(inspectionId));
        if (products == null || current.size() != products.size()) {
            return false;
        }
        Map<Long, Map<Long, WmsOutQualityInspectionProductSku>> currentSkus = current.stream().collect(Collectors.toMap(
                WmsOutQualityInspectionProductDetailVo::getId, product -> Objects.requireNonNullElse(
                        product.getSkuList(), List.<WmsOutQualityInspectionProductSku>of()).stream().collect(Collectors.toMap(
                        WmsOutQualityInspectionProductSku::getId, Function.identity()))));
        Set<Long> submittedIds = new HashSet<>();
        return products.stream().allMatch(product -> submittedIds.add(product.getId()) && product.getSkuList() != null
                && matchesCurrentInspectionQuantities(currentSkus.get(product.getId()), product.getSkuList()));
    }

    /**
     * 销售减量后拒绝旧页面提交的送检基数，批次关闭时按详情汇总行校验。
     */
    private boolean matchesCurrentInspectionQuantities(Map<Long, WmsOutQualityInspectionProductSku> current,
                                                       List<WmsOutQualityInspectionProductSku> submitted) {
        if (current == null || submitted.size() != current.size()) {
            return false;
        }
        Set<Long> seen = new HashSet<>();
        return submitted.stream().allMatch(sku -> {
            WmsOutQualityInspectionProductSku persisted = current.get(sku.getId());
            return persisted != null && seen.add(sku.getId())
                    && sameInspectionQuantity(sku.getOrderNum(), persisted.getOrderNum())
                    && sameInspectionQuantity(sku.getShipmentQuantityNum(), persisted.getShipmentQuantityNum());
        });
    }

    /**
     * 比较提交量和库内量，旧数据的空值按零处理。
     */
    private boolean sameInspectionQuantity(BigDecimal submitted, BigDecimal persisted) {
        return Objects.requireNonNullElse(submitted, BigDecimal.ZERO).compareTo(Objects.requireNonNullElse(persisted, BigDecimal.ZERO)) == 0;
    }

    /**
     * 查看页面提交
     *
     * @param submitReq 提交入参
     * @return
     */
    public BaseResult<Object> viewSubmit(WmsOutQualityInspectionViewSubmitReq submitReq) {
        if (Objects.isNull(submitReq.getInspectionId())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        WmsOutQualityInspection inspection = getById(submitReq.getInspectionId());
        if (Objects.isNull(inspection)) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_NOT_EXISTS);
        }
        BaseResult<WmsOutQualityInspectionDetailVo> baseResult = detail(submitReq.getInspectionId());
        if (!baseResult.isSuccess()) {
            return BaseResult.ofFail(CommonErrorCode.SUBMIT_FAILED);
        }
        WmsOutQualityInspectionDetailVo qualityInspectionDetailVo = baseResult.getData();
        WmsOutQualityInspectionBaseEditVo editVo = new WmsOutQualityInspectionBaseEditVo();
        editVo.setInspection(BeanUtil.copyProperties(qualityInspectionDetailVo.getInspection(), WmsOutQualityInspectionEditVo.class));
        editVo.setProducts(BeanUtil.copyToList(qualityInspectionDetailVo.getProducts(), WmsOutQualityInspectionProductEditVo.class));
        editVo.setFileReq(editVo.getFileReq());
        return outQualityInspectionService.submit(editVo);
    }


    /**
     * 提交审核
     *
     * @param editVo 需要提交的审核数据
     * @return 是否提交成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsOutQualityInspection.class, ids = "#p0.inspection.inspectionId", statusColumn = "inspection_status")
    public BaseResult<Object> submit(WmsOutQualityInspectionBaseEditVo editVo) {
        BaseResult<Object> result = edit(editVo, Boolean.TRUE);

        if (!result.isSuccess()) {
            return result;
        }

        WmsOutQualityInspection inspection = getById(editVo.getInspection().getInspectionId());
        if (Objects.isNull(inspection)) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_NOT_EXISTS);
        }

        // 将单子改为执行中
        WmsOutQualityInspection update = new WmsOutQualityInspection();
        update.setInspectionId(inspection.getInspectionId());
        update.setInspectionStatus(BizOrderStatusEnum.EXECUTE.getValue());
        update.setFlowState(PcsFlowStateEnum.PENDING.getCode());
        updateById(update);

        // 发起流程
        processOperation.createProcess(getPcsSubmitParam(editVo, inspection))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                .setStateColumn(WmsOutQualityInspection::getFlowState)
                .start();

        return BaseResult.ofSuccess();
    }

    /**
     * 出口检查单-取消提交
     *
     * @param inspectionId 出口订单-取消提交
     * @return 是否发起成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsOutQualityInspection.class, ids = "#p0", statusColumn = "inspection_status")
    public BaseResult<Object> cancelSubmit(Long inspectionId) {
        if (Objects.isNull(inspectionId)) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_NOT_EXISTS);
        }

        saleQuantityGate.holdPackingInspection(inspectionId);
        // 校验出库检验单是否存在
        WmsOutQualityInspection inspection = getById(inspectionId);
        if (Objects.isNull(inspection)) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_NOT_EXISTS);
        }

        // 校验状态是否可以被取消
        if (!Objects.equals(inspection.getInspectionStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_CANCEL_STATUS_ERROR);
        }

        // 判断出库检验单审核状态
        BaseResult<Object> cancelResult = processOperation.cancel(inspectionId);
        if (!cancelResult.isSuccess()) {
            return cancelResult;
        }

        WmsOutQualityInspection update = new WmsOutQualityInspection();
        update.setInspectionId(inspectionId);
        update.setInspectionStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        update.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        updateById(update);
        return BaseResult.ofSuccess();
    }

    /**
     * 审核通过之后需要处理的数据
     *
     * @param inspectionId 出口检查单id
     * @return 是否审核通过
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsOutQualityInspection.class, ids = "#p0", statusColumn = "inspection_status")
    public PcsBizEventResult approved(Long inspectionId) {
        log.info("开始处理出库检验审批通过，inspectionId={}", inspectionId);
        saleQuantityGate.holdPackingInspection(inspectionId);
        // 1. 读取检验单和商品，按实际送检的SKU汇总拣配检验结果。
        WmsOutQualityInspection inspection = getById(inspectionId);
        if (Objects.isNull(inspection)) {
            log.error("出库检验单==》id为：{}, 无对应出库检验单数据", inspectionId);
            return PcsBizEventResult.fail(WmsErrorCode.E44464);
        }
        List<WmsOutQualityInspectionProductDetailVo> products = wmsOutQualityInspectionProductService
                .getVoByInspectionIds(Collections.singletonList(inspectionId));

        WmsOutQualityInspection update = new WmsOutQualityInspection();
        update.setInspectionId(inspectionId);
        update.setInspectionStatus(BizOrderStatusEnum.COMPLETED.getValue());
        update.setFlowState(PcsFlowStateEnum.AGREED.getCode());
        boolean fromPacking = Objects.equals(inspection.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue());
        // 旧拣配检验单可能带有零量行，按实际送检的SKU汇总并只对有效产品回写。
        if (fromPacking) {
            products = effectivePackingInspectionProducts(products);
            if (products.isEmpty()) {
                return PcsBizEventResult.fail(WmsErrorCode.PRODUCT_INFORMATION_QUERY_FAILED);
            }
            inspection.setInspectionResult(summarizeInspectionResult(products.stream().flatMap(row -> row.getSkuList().stream()).toList()));
            update.setInspectionResult(inspection.getInspectionResult());
            if (!update(update, new LambdaUpdateWrapper<WmsOutQualityInspection>()
                    .eq(WmsOutQualityInspection::getInspectionId, inspectionId)
                    .eq(WmsOutQualityInspection::getInspectionStatus, inspection.getInspectionStatus())
                    .ne(WmsOutQualityInspection::getInspectionStatus, BizOrderStatusEnum.CANCELLED.getValue()))) {
                return PcsBizEventResult.fail(WmsErrorCode.OUT_QUALITY_INSPECTION_INSPECTION_STATUS_ERROR);
            }
        } else {
            updateById(update);
        }

        // 2. 按本次检验结果生成复检并回写拣配单。
        splitWmsOutQuality(inspection, products);

        sendPacking(inspection, products);
        Long sourceBillId = products.get(0).getSourceBillId();
        // 免检商品无需回写合格数量，但全部有效商品合格时仍应推进单头检验状态。
        if (fromPacking && Objects.equals(inspection.getInspectionResult(), WmsInspectionResultEnum.ALL_QUALIFIED.getValue())) {
            wmsPackingBaseService.updatePackingStatus(sourceBillId);
        }
        pushMessage(inspection, sourceBillId);
        log.info("出库检验审批通过处理完成，inspectionId={}，inspectionResult={}", inspectionId, inspection.getInspectionResult());
        return PcsBizEventResult.success();
    }

    /**
     * 过滤历史拣配送检快照中的零量占位行，保留原始检验记录。
     */
    private List<WmsOutQualityInspectionProductDetailVo> effectivePackingInspectionProducts(List<WmsOutQualityInspectionProductDetailVo> products) {
        List<WmsOutQualityInspectionProductDetailVo> effectiveProducts = new ArrayList<>();
        for (WmsOutQualityInspectionProductDetailVo row : products) {
            if (CollUtil.isEmpty(row.getSkuList())) {
                continue;
            }
            List<WmsOutQualityInspectionProductSku> skus = row.getSkuList().stream()
                    .filter(sku -> sku.getShipmentQuantityNum() == null || sku.getShipmentQuantityNum().signum() != 0).toList();
            if (!skus.isEmpty()) {
                if (skus.size() != row.getSkuList().size()) {
                    row.setSkuList(skus);
                    row.setInspectionResult(summarizeInspectionResult(skus));
                }
                effectiveProducts.add(row);
            }
        }
        return effectiveProducts;
    }

    private void pushMessage(WmsOutQualityInspection inspection, Long sourceBillId) {
        if (Objects.equals(inspection.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            WmsPackingBase packingBase = wmsPackingBaseService.getById(sourceBillId);
            if (Objects.isNull(packingBase)) {
                // 使用枚举常量替换硬编码字符串
                throw new ServiceException(WmsErrorCode.E44406);
            }
            log.info("out quality inspection pushMessage, id:{}", inspection.getInspectionId());
            Object[] contentParams = {CommonI18nParamUtil.getCurlyBracesParam(BizSourceBillTypeEnum.PACKING_SHEET.getValue()),
                    packingBase.getBillCode(), inspection.getInspectionCode()};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(packingBase.getPreparedBy()));
            pushParam.setBodyParam(bodyParam);
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(sourceBillId, BizSourceBillTypeEnum.PACKING_SHEET,
                    packingBase.getBillCode(), packingBase.getPreparedBy()));
            // 拣配出库单
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(inspection.getInspectionId(),
                    BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET, inspection.getInspectionCode(), inspection.getInspectorId()));

            MessagePushUtil.syncPushMessage(MessageKeyEnum.OUT_QUALITY_INSPECTION_FINISH, pushParam);
        } else if (Objects.equals(inspection.getSourceBillType(), BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue())) {
            PmOutsourcingPackingBase packingBase = pmOutsourcingPackingBaseService.getById(sourceBillId);
            if (Objects.isNull(packingBase)) {
                // 使用枚举常量替换硬编码字符串
                throw new ServiceException(WmsErrorCode.E44407);
            }
            log.info("out quality inspection pushMessage, id:{}", inspection.getInspectionId());
            Object[] contentParams = {CommonI18nParamUtil.getCurlyBracesParam(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue()),
                    packingBase.getBillCode(), inspection.getInspectionCode()};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(packingBase.getCreateBy()));
            pushParam.setBodyParam(bodyParam);
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(sourceBillId, BizSourceBillTypeEnum.OUTSOURCING_PACKING,
                    packingBase.getBillCode(), packingBase.getPreparedBy()));
            // 拣配出库单
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(inspection.getInspectionId(),
                    BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET, inspection.getInspectionCode(), inspection.getInspectorId()));

            MessagePushUtil.syncPushMessage(MessageKeyEnum.OUT_QUALITY_INSPECTION_FINISH, pushParam);
        }
    }

    /**
     * 出库检验单审核驳回
     *
     * @param inspectionId 出库检验单id
     * @return 是否正确
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsOutQualityInspection.class, ids = "#p0", statusColumn = "inspection_status")
    public PcsBizEventResult reject(Long inspectionId) {
        log.info("出库检验单审核驳回了：{}", inspectionId);
        saleQuantityGate.holdPackingInspection(inspectionId);
        WmsOutQualityInspection inspection = getById(inspectionId);
        if (Objects.isNull(inspection)) {
            log.error("出库检验单==》id为：{}, 无对应出库检验单数据", inspectionId);
            return PcsBizEventResult.fail(WmsErrorCode.E44464);
        }
        WmsOutQualityInspection update = new WmsOutQualityInspection();
        update.setInspectionId(inspectionId);
        update.setFlowState(PcsFlowStateEnum.REJECTED.getCode());
        update.setInspectionStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        updateById(update);
        return PcsBizEventResult.success();
    }

    /**
     * 由拣配包装单或委外单生成出库检验单。
     *
     * @param inspectionVos 待保存的检验单及其明细
     * @return 生成结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> generateWmsOutQualityInspection(List<WmsOutQualityInspectionVo> inspectionVos) {
        log.info("出库检验单==》拣配包装单生成出库检验单数据：{}", JSON.toJSONString(inspectionVos));
        // 设置出库检验单 数据
        List<WmsOutQualityInspection> inspections = getWmsOutQualityInspectionByPickingList(inspectionVos);
        if (CollUtil.isEmpty(inspections)) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_GENERATE_CODE_ERROR);
        }

        List<WmsOutQualityInspectionProduct> products = Lists.newArrayList();
        List<WmsOutQualityInspectionProductSku> skus = Lists.newArrayList();
        buildProductWithSku(inspectionVos, products, skus);

        // 保存 出库检验单信息
        saveBatch(inspections);

        if (CollUtil.isNotEmpty(products)) {
            wmsOutQualityInspectionProductService.saveBatch(products);
        }
        if (CollUtil.isNotEmpty(skus)) {
            wmsOutQualityInspectionProductSkuService.saveBatch(skus);
        }

        // 新增源制单人信息
        List<WmsOutQualityInspectionSourceProducer> producers = getWmsSourceProducerByPickingList(inspections, inspectionVos);
        if (CollUtil.isNotEmpty(producers)) {
            wmsOutQualityInspectionSourceProducerService.saveBatch(producers);
        }

        // 新增订单溯源表
        insertOrderTraceBatch(inspections, products);
        //增加备注传递信息保存
        List<WmsOrderRemark> orderRemarks = new ArrayList<>();
        for (WmsOutQualityInspection inspection : inspections) {
            wmsOrderRemarkService.orderSaveAddRemark(inspection.getInspectionId(), inspection.getInspectionCode(), orderRemarks);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 组装出库检验产品和批次的初始检验基数。
     */
    private static void buildProductWithSku(List<WmsOutQualityInspectionVo> inspectionVos,
                                            List<WmsOutQualityInspectionProduct> products, List<WmsOutQualityInspectionProductSku> skus) {
        for (WmsOutQualityInspectionVo inspectionVo : inspectionVos) {
            List<WmsOutQualityInspectionProduct> pros = inspectionVo.getProducts();
            if (CollUtil.isEmpty(pros)) {
                log.error("出库检验单==》id为：{}, 无对应出库检验单产品数据", inspectionVo.getInspection().getInspectionId());
                throw new ServiceException(WmsErrorCode.OUT_QUALITY_INSPECTION_PRODUCT_ERROR);
            }
            for (WmsOutQualityInspectionProduct product : pros) {
                if (CollUtil.isEmpty(product.getSkuList())) {
                    log.error("出库检验单==》id为：{}, 无对应出库检验单产品SKU数据", product.getId());
                    throw new ServiceException(WmsErrorCode.OUT_QUALITY_INSPECTION_PRODUCT_ERROR);
                }
                product.setInspectionId(inspectionVo.getInspection().getInspectionId());
                product.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
                products.add(product);

                for (WmsOutQualityInspectionProductSku sku : product.getSkuList()) {
                    sku.setInspectionProductId(product.getId());
                    sku.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
                    sku.setInspectionNum(calculateInspectionQuantity(product.getOutWarehouseType(),
                            sku.getShipmentQuantityNum(), sku.getProportion()));
                    sku.setUnqualifiedNum(BigDecimal.ZERO);

                    if (Objects.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.FREE_INSPECTION.getValue())) {
                        sku.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
                        sku.setQualifiedNum(sku.getShipmentQuantityNum());
                        sku.setQualifiedRate(new BigDecimal(NumberConstants.ONE_HUNDRED));
                    }
                    skus.add(sku);
                }
            }
        }
    }

    /**
     * 计算送检时的检验数量。抽检保留原零量兜底，检验数量最多为该批次送检量。
     *
     * @param inspectionType 产品检验方式
     * @param shipment 批次送检数量
     * @param proportion 抽检百分比
     * @return 批次计划检验数量
     */
    public static BigDecimal calculateInspectionQuantity(Integer inspectionType, BigDecimal shipment, BigDecimal proportion) {
        if (!Objects.equals(inspectionType, WmsInspectionTypeEnum.PART_INSPECTION.getValue()) || shipment.signum() == 0) {
            return shipment;
        }
        BigDecimal ratio = AmountUtil.divideSevenPlaces(Objects.requireNonNullElse(proportion, BigDecimal.ZERO),
                new BigDecimal(NumberConstants.ONE_HUNDRED));
        // 检验数量列保留六位小数，校验已完成抽检时也沿用这一精度。
        BigDecimal sample = AmountUtil.multiplySevenPlaces(shipment, ratio).setScale(NumberConstants.INTEGER_SIX, RoundingMode.HALF_UP);
        return (sample.signum() == 0 ? BigDecimal.ONE : sample).min(shipment);
    }

    /**
     * 按仓库仓位分配明细拆分出库检验 SKU 批次行（销售拣配送检口径）。
     *
     * <p>送检时用户不选择批次；同一 SKU 的非直发分配按 系统批次+外部批次 聚合拆行，
     * 分配明细与"仓库仓位-查看"弹窗同源（WMS 仓库仓位批次查询），批次来源类型直接取
     * 分配明细返回值。批次行送检数量按分配数量占比分摊，合计恒等于原送检数量，
     * 不做"拆行合计与送检数量强平"校验，分配事实缺失或纯直发行退回不带批次的单行。</p>
     *
     * @param template         SKU 行模板，需预先设置检验产品行id、SKU 快照、抽检比例、出运数量与送检数量
     * @param allocationDetails 当前 SKU 的仓库仓位分配明细（可为空）
     * @return 出库检验 SKU 行集合
     */
    public List<WmsOutQualityInspectionProductSku> splitInspectionSkuRowsByWarehouseDetail(
            WmsOutQualityInspectionProductSku template, List<AllocatedInventoryDetailRespDto> allocationDetails) {
        Map<String, WmsOutQualityInspectionProductSku> batchRows = new LinkedHashMap<>();
        BigDecimal totalWeight = BigDecimal.ZERO;
        for (AllocatedInventoryDetailRespDto detail : allocationDetails) {
            BigDecimal weight = positiveQuantity(detail.getAllocatedQuantity());
            if (weight.signum() <= 0) {
                continue;
            }
            String batchKey = inspectionBatchKey(detail.getSystemBatchNo(), detail.getExternalBatchNo());
            WmsOutQualityInspectionProductSku row = batchRows.computeIfAbsent(batchKey,
                    ignored -> buildInspectionBatchRow(template, detail.getSystemBatchNo(),
                            detail.getSystemBatchType(), detail.getExternalBatchNo()));
            // 以送检数量列暂存该批次分配合计，分摊阶段统一回写最终送检数量
            row.setShipmentQuantityNum(positiveQuantity(row.getShipmentQuantityNum()).add(weight));
            totalWeight = totalWeight.add(weight);
        }
        return apportionInspectionBatchRows(template, new ArrayList<>(batchRows.values()), totalWeight);
    }

    /**
     * 按行级分配明细拆分出库检验 SKU 批次行（委外拣配送检口径）。
     *
     * <p>委外分配挂在委外订单物料行名下且按订单量整单占用、分批执行时分配合计与本次
     * 送检数量天然不等，因此不做数量强平校验：批次行送检数量按有效分配数量占比分摊，
     * 合计恒等于原送检数量；批次来源类型由系统批次号前缀（PB/MB/OB/CB/BB/IB）解析。
     * 分配事实缺失或发货数量为 0 时退回不带批次的单行。</p>
     *
     * @param template    SKU 行模板，需预先设置检验产品行id、SKU 快照、抽检比例、出运数量与送检数量
     * @param allocations 当前 SKU 的 WMS 行级分配明细（可为空）
     * @return 出库检验 SKU 行集合
     */
    public List<WmsOutQualityInspectionProductSku> splitInspectionSkuRowsByAllocation(
            WmsOutQualityInspectionProductSku template, List<AllocatedInventoryRespDto> allocations) {
        Map<String, WmsOutQualityInspectionProductSku> batchRows = new LinkedHashMap<>();
        BigDecimal totalWeight = BigDecimal.ZERO;
        for (AllocatedInventoryRespDto allocation : allocations) {
            BigDecimal weight = positiveQuantity(allocation.getEffectiveAllocationQty());
            if (weight.signum() <= 0) {
                continue;
            }
            String batchKey = inspectionBatchKey(allocation.getSystemBatchNo(), allocation.getExternalBatchNo());
            WmsOutQualityInspectionProductSku row = batchRows.computeIfAbsent(batchKey,
                    ignored -> buildInspectionBatchRow(template, allocation.getSystemBatchNo(),
                            resolveBatchTypeByPrefix(allocation.getSystemBatchNo()), allocation.getExternalBatchNo()));
            row.setShipmentQuantityNum(positiveQuantity(row.getShipmentQuantityNum()).add(weight));
            totalWeight = totalWeight.add(weight);
        }
        return apportionInspectionBatchRows(template, new ArrayList<>(batchRows.values()), totalWeight);
    }

    /**
     * 把各批次分配合计分摊为批次行送检数量，保证拆行合计恒等于原送检数量。
     *
     * <p>分配合计与送检数量一致时直接采用各批次分配合计；不一致时（合并发货多拣配单
     * 共用同一占用单据、委外分批执行等）按占比分摊到小数点后 6 位（与库表数量列精度
     * 一致），舍入尾差补到分摊量最大的批次行。无批次事实、送检数量或分配合计非正时
     * 退回不带批次的单行，不阻断送检。</p>
     *
     * @param template    SKU 行模板（提供送检数量基数）
     * @param batchRows   批次行集合（送检数量列暂存各批次分配合计）
     * @param totalWeight 分配合计
     * @return 出库检验 SKU 行集合
     */
    private List<WmsOutQualityInspectionProductSku> apportionInspectionBatchRows(
            WmsOutQualityInspectionProductSku template,
            List<WmsOutQualityInspectionProductSku> batchRows, BigDecimal totalWeight) {
        BigDecimal shipmentQuantityNum = positiveQuantity(template.getShipmentQuantityNum());
        if (batchRows.isEmpty() || shipmentQuantityNum.signum() <= 0 || totalWeight.signum() <= 0) {
            // 分配事实缺失或纯直发行：退回不带批次的单行，保持原送检数量，不阻断送检
            log.warn("出库检验单==》SKU 快照 {} 无可用批次分配明细，送检数量 {} 退回不带批次的单行",
                    template.getSkuSnapshotId(), shipmentQuantityNum);
            WmsOutQualityInspectionProductSku single = buildInspectionBatchRow(template, null, null, null);
            single.setShipmentQuantityNum(shipmentQuantityNum);
            return new ArrayList<>(Collections.singletonList(single));
        }
        if (totalWeight.compareTo(shipmentQuantityNum) == 0) {
            return batchRows;
        }
        // 按分配占比分摊，与库表 decimal(20,6) 精度一致
        BigDecimal apportionedTotal = BigDecimal.ZERO;
        for (WmsOutQualityInspectionProductSku row : batchRows) {
            BigDecimal share = row.getShipmentQuantityNum().multiply(shipmentQuantityNum)
                    .divide(totalWeight, NumberConstants.INTEGER_SIX, RoundingMode.HALF_UP);
            row.setShipmentQuantityNum(share);
            apportionedTotal = apportionedTotal.add(share);
        }
        // 舍入尾差补到分摊量最大的批次行，保证拆行合计等于送检数量
        BigDecimal remainder = shipmentQuantityNum.subtract(apportionedTotal);
        if (remainder.signum() != 0) {
            WmsOutQualityInspectionProductSku largestRow = batchRows.get(NumberConstants.ZERO);
            for (WmsOutQualityInspectionProductSku row : batchRows) {
                if (row.getShipmentQuantityNum().compareTo(largestRow.getShipmentQuantityNum()) > 0) {
                    largestRow = row;
                }
            }
            largestRow.setShipmentQuantityNum(largestRow.getShipmentQuantityNum().add(remainder));
        }
        return batchRows;
    }

    /**
     * 由模板行构建单条出库检验 SKU 批次行（送检数量由调用方回填）。
     *
     * @param template       SKU 行模板（提供产品行、快照、比例与出运数量）
     * @param systemBatchNo  系统批次号（可为空，空批次分配归组为无批次行）
     * @param systemBatchType 批次来源类型（可为空）
     * @param externalBatchNo 外部批次号（可为空）
     * @return 出库检验 SKU 批次行
     */
    private WmsOutQualityInspectionProductSku buildInspectionBatchRow(
            WmsOutQualityInspectionProductSku template, String systemBatchNo,
            Integer systemBatchType, String externalBatchNo) {
        WmsOutQualityInspectionProductSku sku = new WmsOutQualityInspectionProductSku();
        sku.setInspectionProductId(template.getInspectionProductId());
        sku.setSkuSnapshotId(template.getSkuSnapshotId());
        sku.setProportion(template.getProportion());
        sku.setOrderNum(template.getOrderNum());
        sku.setShipmentQuantityNum(BigDecimal.ZERO);
        // 批次字段由送检时分配明细只读快照，生成后不允许人工修改
        sku.setSystemBatchNo(StringUtils.isNotBlank(systemBatchNo) ? systemBatchNo : null);
        sku.setSystemBatchType(systemBatchType);
        sku.setExternalBatchNo(StringUtils.isNotBlank(externalBatchNo) ? externalBatchNo : null);
        return sku;
    }

    /**
     * 出库检验批次拆行分组键：系统批次+外部批次（同批次跨仓位合并为一行）。
     *
     * @param systemBatchNo  系统批次号
     * @param externalBatchNo 外部批次号
     * @return 分组键
     */
    public static String inspectionBatchKey(String systemBatchNo, String externalBatchNo) {
        return StringUtils.defaultString(systemBatchNo) + "|" + StringUtils.defaultString(externalBatchNo);
    }

    /**
     * 由系统批次号前缀解析批次来源类型（PB/MB/OB/CB/BB/IB）。
     *
     * @param systemBatchNo 系统批次号
     * @return 批次来源类型编码，无法解析时返回 null
     */
    private Integer resolveBatchTypeByPrefix(String systemBatchNo) {
        SystemBatchTypeEnum batchType = SystemBatchTypeEnum.fromSystemBatchNo(systemBatchNo);
        return Objects.isNull(batchType) ? null : batchType.getCode();
    }

    /**
     * 分配数量空值兜底并截断负数。
     *
     * @param quantity 数量
     * @return 非负数量
     */
    private BigDecimal positiveQuantity(BigDecimal quantity) {
        return quantity == null ? BigDecimal.ZERO : quantity.max(BigDecimal.ZERO);
    }

    /**
     * 出库检验 SKU 行提示标识：批次行优先返回系统批次号，旧行回退 SKU 编码。
     *
     * @param sku 出库检验 SKU 行
     * @return 提示标识
     */
    private String inspectionRowLabel(WmsOutQualityInspectionProductSku sku) {
        return StringUtils.isNotBlank(sku.getSystemBatchNo())
                ? sku.getSystemBatchNo() : sku.getSkuPdCode();
    }

    /**
     * 获取源制单人信息
     *
     * @param inspections   出库检验单信息
     * @param inspectionVos 源制单人信息
     * @return 源制单人信息
     */
    private List<WmsOutQualityInspectionSourceProducer> getWmsSourceProducerByPickingList(
            List<WmsOutQualityInspection> inspections, List<WmsOutQualityInspectionVo> inspectionVos) {
        List<WmsOutQualityInspectionSourceProducer> result = Lists.newArrayList();
        for (int i = 0; i < inspectionVos.size(); i++) {
            WmsOutQualityInspectionVo inspectionVo = inspectionVos.get(i);
            List<WmsOutQualityInspectionSourceProducer> producers = inspectionVo.getProducers();
            if (CollUtil.isEmpty(producers)) {
                continue;
            }
            for (WmsOutQualityInspectionSourceProducer producer : producers) {
                producer.setInspectionId(inspections.get(i).getInspectionId());
                result.add(producer);
            }
        }
        return result;
    }


    /**
     * 获取出库检验单信息
     *
     * @param inspectionVos 出库检验单集合
     * @return 出库检验单信息
     */
    private List<WmsOutQualityInspection> getWmsOutQualityInspectionByPickingList(
            List<WmsOutQualityInspectionVo> inspectionVos) {
        List<WmsOutQualityInspection> result = Lists.newArrayList();
        SecurityUserInfo user = SecurityUtil.getUser();
        Locale locale = UserLocaleContextHolder.getLocale();
        for (WmsOutQualityInspectionVo inspectionVo : inspectionVos) {
            WmsOutQualityInspection inspection = inspectionVo.getInspection();
            inspection.setInspectionCode(billService.getCodeAndValidRepeat(
                    new GeneratorCodeParamVo(SysRuleBillCodeEnum.OUTBOUND_INSPECTION_SHEET,
                            BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET, inspection.getInspectionId(),
                            inspection.getInspectionCode(), user.getOrgId(), user.getTenantId())));
            inspection.setSourceInspectionId(NumberConstants.LONG_ZERO);
            inspection.setInspectionStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            inspection.setInspectionType(WmsInQualityInspectionCycleEnum.FIRST_INSPECTION.getValue());
            inspection.setDocumentDate(new Date());
            inspection.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
            inspection.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
            inspection.setInspectorId(CommonConstants.SYSTEM_BY);
            inspection.setCreateBy(CommonConstants.SYSTEM_BY);
            inspection.setInspectorName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale));
            inspection.setOrderRemarks(StringUtils.EMPTY);
            inspection.setOrgId(user.getOrgId());
            result.add(inspection);
        }
        return result;
    }

    /**
     * 设置源单单号信息
     *
     * @param records 分页数据
     */
    private void setSourceBillCode(List<WmsOutQualityInspectionPageRespVo> records) {
        List<Long> inspectionIds = records.stream()
                .map(WmsOutQualityInspectionPageRespVo::getInspectionId).toList();
        Map<Long, List<String>> map = wmsOutQualityInspectionProductService.getProductMapByInspectionIds(inspectionIds);
        records.forEach(r -> r.setSourceBillCodes(map.getOrDefault(r.getInspectionId(), Lists.newArrayList())));
    }

    /**
     * 设置源制单人信息
     *
     * @param records 分页数据
     */
    private void setSourceBillUserName(List<WmsOutQualityInspectionPageRespVo> records) {
        List<Long> inspectionIds = records.stream()
                .map(WmsOutQualityInspectionPageRespVo::getInspectionId).toList();
        Map<Long, List<String>> map =
                wmsOutQualityInspectionSourceProducerService.getProducerMapByInspectionIds(inspectionIds);
        Locale locale = UserLocaleContextHolder.getLocale();
        String creator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        records.forEach(r -> {
            r.setSourceBillUserNames(map.getOrDefault(r.getInspectionId(), Lists.newArrayList()));
            if (Objects.equals(r.getInspectorId(), CommonConstants.SYSTEM_BY)) {
                r.setInspectorName(creator);
            }
        });
    }

    /**
     * 校验出库检验单基本信息
     *
     * @param inspection 出库检验单基本信息
     * @param isSubmit   是否是提交
     * @return 是否有错
     */
    private BaseResult<Object> checkInspection(WmsOutQualityInspectionEditVo inspection, boolean isSubmit) {
        if (Objects.isNull(inspection)) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_NOT_EXISTS);
        }

        // 校验出库检验单是否存在
        Long inspectionId = inspection.getInspectionId();
        WmsOutQualityInspection wmsOutQualityInspection = getById(inspectionId);
        if (Objects.isNull(wmsOutQualityInspection)) {
            return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_NOT_EXISTS);
        }

        // 校验出库检验单的制单人是否为系统制单人
        BizOrderLockService.verifyLock(inspectionId, wmsOutQualityInspection.getInspectorId(),
                BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET);

        // 状态判断 未完成 或者 执行中 + (已驳回的可以修改)
        boolean unCompleted =
                Objects.equals(wmsOutQualityInspection.getInspectionStatus(),
                        BizOrderStatusEnum.UN_COMPLETED.getValue());
        Map<Long, Integer> flowStateMap = processOperation.getFlowStateMap(Collections.singletonList(inspectionId));
        Integer processStatus = flowStateMap.get(inspectionId);
        boolean execute =
                Objects.equals(wmsOutQualityInspection.getInspectionStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                        && Objects.equals(PcsFlowStateEnum.REJECTED.getCode(), processStatus);
        if (!(unCompleted || execute)) {
            ErrorCodeModel errorCodeModel = WmsErrorCode.OUT_QUALITY_INSPECTION_INSPECTION_STATUS_ERROR;
            if (isSubmit) {
                errorCodeModel = WmsErrorCode.OUT_QUALITY_INSPECTION_SUBMIT_STATUS_ERROR;
            }
            return BaseResult.ofFail(errorCodeModel);
        }
        return null;
    }

    /**
     * 校验出库检验单产品信息。
     *
     * <p>批次拆行后逐批次行校验：检验数量不得超过该批次送检数量；
     * 合格数量与不合格数量之和必须等于检验数量。</p>
     *
     * @param products 出库检验单产品信息
     * @return 是否有错
     */
    private BaseResult<Object> checkProduct(List<WmsOutQualityInspectionProductEditVo> products) {
        if (CollUtil.isEmpty(products)) {
            return null;
        }

        // 检验数量 = 合格数量 + 不合格数量；检验数量不得超过该批次送检数量
        for (WmsOutQualityInspectionProductEditVo product : products) {
            if (CollUtil.isNotEmpty(product.getSkuList())) {
                for (WmsOutQualityInspectionProductSku sku : product.getSkuList()) {
                    BigDecimal unqualifiedNum = sku.getUnqualifiedNum() == null ? BigDecimal.ZERO : sku.getUnqualifiedNum();
                    BigDecimal qualifiedNum = sku.getQualifiedNum() == null ? BigDecimal.ZERO : sku.getQualifiedNum();
                    BigDecimal inspectionNum = sku.getInspectionNum() == null ? BigDecimal.ZERO : sku.getInspectionNum();
                    if (unqualifiedNum.add(qualifiedNum).compareTo(inspectionNum) != 0) {
                        return BaseResult.ofFail(WmsErrorCode.OUT_QUALITY_INSPECTION_INSPECTION_NUM_ERROR);
                    }
                    BigDecimal shipmentQuantityNum = sku.getShipmentQuantityNum() == null
                            ? BigDecimal.ZERO : sku.getShipmentQuantityNum();
                    if (inspectionNum.compareTo(shipmentQuantityNum) > 0) {
                        return BaseResult.ofFailWithArgs(WmsErrorCode.OUT_INSPECTION_BATCH_QTY_EXCEEDED,
                                inspectionRowLabel(sku));
                    }
                }
            }
        }
        return null;
    }

    /**
     * 获取出库检验单检验结果
     *
     * @param products 出库检验单商品新
     * @return 出库检验单检验结果
     */
    private Integer getInspectionResult(List<WmsOutQualityInspectionProductEditVo> products) {
        if (CollUtil.isEmpty(products)) {
            return WmsInspectionResultEnum.UN_INSPECTION.getValue();
        }

        // 设置产品信息
        setProductData(products);
        List<WmsOutQualityInspectionProductSku> skuList = products.stream().flatMap(v -> v.getSkuList().stream()).toList();
        return summarizeInspectionResult(skuList);
    }

    /**
     * 销售变更重算保留的检验明细；未录入结果的草稿继续显示未检验。
     *
     * @param skuList 要参与汇总的有效SKU行
     * @return 检验结果枚举值
     */
    public static Integer summarizeRemainingInspectionResult(List<WmsOutQualityInspectionProductSku> skuList) {
        if (skuList.stream().allMatch(sku -> sku.getInspectionResult() == null
                || Objects.equals(sku.getInspectionResult(), WmsInspectionResultEnum.UN_INSPECTION.getValue()))) {
            return WmsInspectionResultEnum.UN_INSPECTION.getValue();
        }
        return summarizeInspectionResult(skuList);
    }

    /**
     * 按参与检验的SKU结果汇总产品或检验单结果。
     */
    private static Integer summarizeInspectionResult(List<WmsOutQualityInspectionProductSku> skuList) {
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

    private void setProductData(List<WmsOutQualityInspectionProductEditVo> products) {
        for (WmsOutQualityInspectionProductEditVo product : products) {
            if (CollUtil.isEmpty(product.getSkuList())) {
                continue;
            }
            for (WmsOutQualityInspectionProductSku sku : product.getSkuList()) {
                if (Objects.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.ALL_INSPECTION.getValue())) {
                    setSkuAllInspection(sku);
                } else if (Objects.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.PART_INSPECTION.getValue())) {
                    setSkuPartInspection(sku);
                } else if (Objects.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.FREE_INSPECTION.getValue())) {
                    sku.setQualifiedRate(new BigDecimal(NumberConstants.ONE_HUNDRED));
                    sku.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
                }
            }
            // 设置SPU的检验结果
            product.setInspectionResult(summarizeInspectionResult(product.getSkuList()));
        }
    }

    private void setSkuAllInspection(WmsOutQualityInspectionProductSku sku) {
        if (sku.getInspectionNum() == null || sku.getQualifiedNum() == null || sku.getUnqualifiedNum() == null) {
            return;
        }
        if (sku.getInspectionNum().compareTo(sku.getQualifiedNum()) == 0) {
            sku.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
            sku.setQualifiedRate(new BigDecimal(NumberConstants.ONE_HUNDRED));
        } else if (sku.getInspectionNum().compareTo(sku.getUnqualifiedNum()) == 0) {
            sku.setInspectionResult(WmsInspectionResultEnum.UN_QUALIFIED.getValue());
            sku.setQualifiedRate(BigDecimal.ZERO);
        } else {
            sku.setInspectionResult(WmsInspectionResultEnum.PART_QUALIFIED.getValue());
            BigDecimal rate = AmountUtil.divideSevenPlaces(sku.getQualifiedNum(), sku.getInspectionNum());
            rate = AmountUtil.multiplyFourPlaces(rate, new BigDecimal(NumberConstants.ONE_HUNDRED));
            sku.setQualifiedRate(rate);
        }
    }

    private void setSkuPartInspection(WmsOutQualityInspectionProductSku sku) {
        if (sku.getInspectionNum() == null || sku.getQualifiedNum() == null) {
            return;
        }
        sku.setInspectionResult(WmsInspectionResultEnum.UN_QUALIFIED.getValue());
        if (sku.getInspectionNum().compareTo(sku.getQualifiedNum()) == 0) {
            sku.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
            sku.setQualifiedRate(new BigDecimal(NumberConstants.ONE_HUNDRED));
        } else {
            BigDecimal rate = AmountUtil.divideSevenPlaces(sku.getQualifiedNum(), sku.getInspectionNum());
            rate = AmountUtil.multiplyFourPlaces(rate, new BigDecimal(NumberConstants.ONE_HUNDRED));
            sku.setQualifiedRate(rate);
        }
    }

    /**
     * 不合格的产品数量进行二次拆单
     *
     * @param inspection 源出库检验单
     * @param products   出库检验单产品信息
     */
    private void splitWmsOutQuality(WmsOutQualityInspection inspection, List<WmsOutQualityInspectionProductDetailVo> products) {
        List<WmsOutQualityInspectionProduct> insertBatch = Lists.newArrayList();
        List<WmsOutQualityInspectionProductSku> insertSkuBatch = Lists.newArrayList();
        for (WmsOutQualityInspectionProductDetailVo product : products) {
            boolean inspectionType = Objects.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
            boolean inspectionResult = Objects.equals(product.getInspectionResult(), WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
            if (inspectionType || inspectionResult) {
                continue;
            }

            WmsOutQualityInspectionProduct pro = assemblingQualifiedProduct(product);
            pro.setId(IdWorker.getId());
            insertBatch.add(pro);

            if (CollUtil.isNotEmpty(product.getSkuList())) {
                for (WmsOutQualityInspectionProductSku sku : product.getSkuList()) {
                    if (Objects.equals(sku.getInspectionResult(), WmsInspectionResultEnum.ALL_QUALIFIED.getValue())) {
                        continue;
                    }
                    WmsOutQualityInspectionProductSku newSku = new WmsOutQualityInspectionProductSku();
                    newSku.setInspectionProductId(pro.getId());
                    newSku.setSkuSnapshotId(sku.getSkuSnapshotId());
                    newSku.setOrderNum(sku.getOrderNum());
                    newSku.setProportion(sku.getProportion());
                    newSku.setShipmentQuantityNum(sku.getShipmentQuantityNum());
                    newSku.setInspectionNum(sku.getInspectionNum());
                    // 复检行继承原批次拆行快照，批次来源与送检基数保持一致
                    newSku.setSystemBatchNo(sku.getSystemBatchNo());
                    newSku.setSystemBatchType(sku.getSystemBatchType());
                    newSku.setExternalBatchNo(sku.getExternalBatchNo());
                    if (Objects.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.ALL_INSPECTION.getValue())) {
                        newSku.setInspectionNum(sku.getUnqualifiedNum());
                    }
                    // 送检数量为0，不处理
                    if (newSku.getInspectionNum().compareTo(BigDecimal.ZERO) == 0) {
                        continue;
                    }
                    newSku.setUnqualifiedNum(BigDecimal.ZERO);
                    newSku.setQualifiedRate(BigDecimal.ZERO);
                    newSku.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
                    insertSkuBatch.add(newSku);
                }
            }
        }

        if (CollUtil.isEmpty(insertBatch) || CollUtil.isEmpty(insertSkuBatch)) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        String code = billService.getCodeAndValidRepeat(
                new GeneratorCodeParamVo(SysRuleBillCodeEnum.OUTBOUND_INSPECTION_SHEET,
                        BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET, inspection.getInspectionId(),
                        "", user.getOrgId(), user.getTenantId()));

        WmsOutQualityInspection insert = new WmsOutQualityInspection();
        insert.setSourceInspectionId(inspection.getInspectionId());
        insert.setInspectionCode(code);
        insert.setInspectionStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        insert.setInspectionType(WmsInQualityInspectionCycleEnum.RE_INSPECTION.getValue());
        insert.setDocumentDate(new Date());
        insert.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
        insert.setInspectorId(CommonConstants.SYSTEM_BY);
        insert.setCreateBy(CommonConstants.SYSTEM_BY);
        insert.setInspectorName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale));
        insert.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        insert.setSourceBillType(inspection.getSourceBillType());
        insert.setOrgId(inspection.getOrgId());
        save(insert);

        for (WmsOutQualityInspectionProduct product : insertBatch) {
            product.setInspectionId(insert.getInspectionId());
        }
        wmsOutQualityInspectionProductService.saveBatch(insertBatch);
        if (CollUtil.isNotEmpty(insertSkuBatch)) {
            wmsOutQualityInspectionProductSkuService.saveBatch(insertSkuBatch);
        }

        insertOrderTraceBatch(Lists.newArrayList(insert), insertBatch);

        List<WmsOutQualityInspectionSourceProducer> producers = wmsOutQualityInspectionSourceProducerService
                .getProducerByInspectionIds(Collections.singletonList(inspection.getInspectionId()));
        List<WmsOutQualityInspectionSourceProducer> producerInsertBatch = Lists.newArrayList();
        for (WmsOutQualityInspectionSourceProducer producer : producers) {
            WmsOutQualityInspectionSourceProducer producerInsert = new WmsOutQualityInspectionSourceProducer();
            producerInsert.setInspectionId(insert.getInspectionId());
            producerInsert.setSourceBillUserId(producer.getSourceBillUserId());
            producerInsert.setSourceBillUserName(producer.getSourceBillUserName());
            producerInsertBatch.add(producerInsert);
        }
        wmsOutQualityInspectionSourceProducerService.saveBatch(producerInsertBatch);
    }

    private WmsOutQualityInspectionProduct assemblingQualifiedProduct(WmsOutQualityInspectionProductDetailVo product) {
        WmsOutQualityInspectionProduct pro = new WmsOutQualityInspectionProduct();
        pro.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
        pro.setPackingProductId(product.getPackingProductId());
        pro.setSpuSnapshotId(product.getSpuSnapshotId());
        pro.setOutWarehouseType(product.getOutWarehouseType());
        pro.setSourceBillId(product.getSourceBillId());
        pro.setSourceBillCode(product.getSourceBillCode());
        return pro;
    }

    /**
     * 合格的产品通知拣配包装单
     *
     * @param inspection 出库检验单
     * @param products   出库检验单产品信息
     */
    private void sendPacking(WmsOutQualityInspection inspection, List<WmsOutQualityInspectionProductDetailVo> products) {
        List<WmsPackingInspectionReq.PdQualifiedNum> pdIdAndQualifiedNums = Lists.newArrayList();

        Map<Long, List<WmsOutQualityInspectionProductDetailVo>> productMap = products.stream()
                .filter(product -> !Objects.equals(product.getInspectionResult(), WmsInspectionResultEnum.UN_QUALIFIED.getValue()))
                .filter(product -> !Objects.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.FREE_INSPECTION.getValue()))
                .collect(Collectors.groupingBy(WmsOutQualityInspectionProduct::getPackingProductId));
        if (CollUtil.isEmpty(productMap)) {
            return;
        }

        for (Map.Entry<Long, List<WmsOutQualityInspectionProductDetailVo>> entry : productMap.entrySet()) {
            List<WmsOutQualityInspectionProductDetailVo> productList = entry.getValue();
            WmsOutQualityInspectionProductDetailVo wmsOutQualityInspectionProduct = productList.get(NumberConstants.ZERO);
            WmsPackingInspectionReq.PdQualifiedNum pdQualifiedNum = new WmsPackingInspectionReq.PdQualifiedNum();
            pdQualifiedNum.setPdId(wmsOutQualityInspectionProduct.getPdId());
            pdQualifiedNum.setPackingProductId(wmsOutQualityInspectionProduct.getPackingProductId());

            BigDecimal qualifiedNumSum = BigDecimal.ZERO;
            for (WmsOutQualityInspectionProductDetailVo outQualityInspectionProduct : productList) {
                if (CollUtil.isNotEmpty(outQualityInspectionProduct.getSkuList())) {
                    for (WmsOutQualityInspectionProductSku sku : outQualityInspectionProduct.getSkuList()) {
                        BigDecimal qualifiedNum = sku.getQualifiedNum();
                        if (Objects.equals(outQualityInspectionProduct.getOutWarehouseType(), WmsInspectionTypeEnum.PART_INSPECTION.getValue())) {
                            qualifiedNum = sku.getShipmentQuantityNum();
                        }
                        if (qualifiedNum != null) {
                            qualifiedNumSum = qualifiedNumSum.add(qualifiedNum);
                        }
                    }
                }
            }

            pdQualifiedNum.setQualifiedNum(qualifiedNumSum);
            pdIdAndQualifiedNums.add(pdQualifiedNum);
        }

        // 存在不合格的商品
        if (CollUtil.isEmpty(pdIdAndQualifiedNums)) {
            log.info("出库检验单==》审核通过之后无合格的数据：{}", products.get(0).getInspectionId());
            return;
        }

        WmsPackingInspectionReq req = new WmsPackingInspectionReq();
        req.setPackingId(products.get(0).getSourceBillId());
        req.setPdIdAndQualifiedNum(pdIdAndQualifiedNums);

        if (Objects.equals(inspection.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            log.info("出库检验单==》审核通过之后发送拣配包装单：{}", JSON.toJSONString(req));
            wmsPackingBaseService.updateQualifiedNum(req);
            return;
        }
        // 委外拣配单
        if (Objects.equals(inspection.getSourceBillType(), BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue())) {
            log.info("出库检验单==》审核通过之后发送委外拣配包装单：{}", JSON.toJSONString(req));
            pmOutsourcingPackingBaseService.updateQualifiedNum(req);

            if (Objects.equals(inspection.getInspectionResult(), WmsInspectionResultEnum.ALL_QUALIFIED.getValue())) {
                pmOutsourcingPackingBaseService.updatePackingStatus(products.get(0).getSourceBillId());
            }
        }
    }

    /**
     * 批量新增订单溯源表
     *
     * @param products 产品信息
     */
    private void insertOrderTraceBatch(List<WmsOutQualityInspection> inspections,
                                       List<WmsOutQualityInspectionProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        Map<Long, List<WmsOutQualityInspectionProduct>> productMap = products.stream()
                .collect(Collectors.groupingBy(WmsOutQualityInspectionProduct::getSourceBillId));

        Map<Long, WmsOutQualityInspection> inspectionMap = inspections.stream()
                .collect(Collectors.toMap(WmsOutQualityInspection::getInspectionId, d -> d));
        List<WmsOrderTrace> insertBatch = Lists.newArrayList();
        for (Map.Entry<Long, List<WmsOutQualityInspectionProduct>> entry : productMap.entrySet()) {
            WmsOutQualityInspectionProduct product = entry.getValue().get(0);
            WmsOrderTrace trace = new WmsOrderTrace();
            trace.setOrderType(BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET.getValue());
            trace.setOrderId(product.getInspectionId());
            if (Objects.nonNull(inspectionMap.get(product.getInspectionId()))) {
                trace.setOrderCode(inspectionMap.get(product.getInspectionId()).getInspectionCode());
            }
            trace.setPreOrderId(entry.getKey());
            insertBatch.add(trace);
        }
        wmsOrderTraceService.insertBatch(insertBatch);
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<WmsOutQualityInspection> manages = this.list(new LambdaQueryWrapper<WmsOutQualityInspection>()
                .in(WmsOutQualityInspection::getInspectionId, ids));
        for (WmsOutQualityInspection info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getInspectionCode());
            model.setObjId(info.getInspectionId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 是否是出库检验单
     *
     * @param ids 业务主键集合
     * @return 是否是出库检验单
     */
    public boolean isOutQualityInspection(List<Long> ids) {
        LambdaQueryWrapper<WmsOutQualityInspectionProduct> queryWrapper = new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getSourceBillId, ids);
        long count = wmsOutQualityInspectionProductService.count(queryWrapper);
        return count > 0;
    }

    /**
     * 获取流程提交参数
     *
     * @param editVo     编辑数据
     * @param inspection 出库检验单
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(WmsOutQualityInspectionBaseEditVo editVo, WmsOutQualityInspection inspection) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(editVo.getInspection().getInstanceId());
        p.setFormId(editVo.getInspection().getInspectionId());
        p.setFormCode(inspection.getInspectionCode());
        p.setPreparedBy(inspection.getInspectorId());
        p.setPreparedName(inspection.getInspectorName());
        p.setBillDate(inspection.getDocumentDate());
        p.setBillType(BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET.getValue());
        p.setBizFormData(inspection);
        return p;
    }

    /**
     * 删除出库检验单
     *
     * @param removeInspectionIdList 出库检验单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeByOutQualityInspectionIdList(List<Long> removeInspectionIdList) {
        if (CollUtil.isEmpty(removeInspectionIdList)) {
            return;
        }
        //
        List<WmsOutQualityInspectionProductDetailVo> products =  wmsOutQualityInspectionProductService.getVoByInspectionIds(removeInspectionIdList);

        // 删除产品sku信息
        List<Long> productIds = products.stream().map(WmsOutQualityInspectionProductDetailVo::getId).collect(Collectors.toList());
        wmsOutQualityInspectionProductSkuService.removeByInspectionProductIdList(productIds);

        // 删除产品数据
        wmsOutQualityInspectionProductService.removeByInspectionIdList(removeInspectionIdList);

        // 删除备注数据
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(removeInspectionIdList, BizSourceBillTypeEnum.OUTBOUND_INSPECTION_SHEET.getValue());

        // 删除溯源信息
        wmsOrderTraceService.delete(removeInspectionIdList);

        // 删除当前单据信息
        baseMapper.physicalDeleteById(removeInspectionIdList);
    }
}
