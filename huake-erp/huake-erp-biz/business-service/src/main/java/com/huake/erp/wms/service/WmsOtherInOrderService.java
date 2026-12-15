package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.system.service.SysWarehouseI18nConvertService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.api.dto.WarehouseSnapshotCheckReqDto;
import com.huake.erp.wms.api.dto.WarehouseSnapshotCheckRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsWarehouseService;
import com.huake.erp.wms.dao.WmsOtherInOrderMapper;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.entity.WmsOtherInProduct;
import com.huake.erp.wms.entity.WmsOtherInPositionSel;
import com.huake.erp.wms.enums.WmsOtherBusinessEnum;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionAssembler;
import com.huake.erp.wms.vo.req.WmsActualReceiptPositionQueryReqVo;
import com.huake.erp.wms.vo.req.WmsActualReceiptProductLineReqVo;
import com.huake.erp.wms.vo.req.WmsOtherInOrderVo;
import com.huake.erp.wms.vo.resp.WmsActualReceiptPositionRespVo;
import com.huake.erp.wms.vo.resp.WmsOtherPrintVo;
import com.huake.erp.wms.util.WmsInboundBatchDisplayUtil;
import com.huake.erp.wms.vo.search.WmsOtherReqVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Service
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.OTHER_ENTRY_SHEET, dataCode = "otherEntry")
public class WmsOtherInOrderService implements IBizPrintService {
    @Resource
    private WmsOtherInOrderMapper wmsOtherInOrderMapper;
    @Resource
    private WmsOtherInProductService wmsOtherInProductService;
    @Resource
    private SysWarehouseService warehouseService;

    @Resource
    private RemoteWmsWarehouseService remoteWmsWarehouseService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private WmsTakeStockPlanService takeStockPlanService;
    @Resource
    private WmsTakeStockBillService takeStockBillService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsAutoOtherInOrderService wmsAutoOtherInOrderService;
    @Resource
    private SysWarehouseI18nConvertService sysWarehouseI18nConvertService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsActualReceiptPositionAssembler wmsActualReceiptPositionAssembler;
    @Resource
    private WmsBatchSwitchService wmsBatchSwitchService;
    @Resource
    private SagaCoordinatorService sagaService;

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(orderId);
        if (Objects.isNull(order)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(order.getBillCode());
        vo.setCollectionAccountId(null);
        return vo;
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<WmsOtherInOrderVo> result = getDetail(orderId);
        if (!result.isSuccess() || result.getData() == null || result.getData().getOtherBase() == null) {
            return null;
        }
        WmsOtherInOrder order = result.getData().getOtherBase();
        WmsOtherPrintVo print = new WmsOtherPrintVo();
        print.setFormId(orderId);
        WmsOtherPrintVo.PrintBaseInfo base = new WmsOtherPrintVo.PrintBaseInfo();
        base.setBillCode(order.getBillCode());
        base.setCreateName(order.getPreparedName());
        base.setBillDate(order.getBillDate());
        base.setSourceBillCode(order.getSourceBillCode());
        base.setBusinessTypeName(order.getBusinessTypeName());
        print.setBaseInfo(base);
        List<WmsOtherPrintVo.PrintProductInfo> items = new ArrayList<>();
        for (WmsOtherInProduct product : result.getData().getProducts()) {
            WmsOtherPrintVo.PrintProductInfo item = new WmsOtherPrintVo.PrintProductInfo();
            item.setPdCode(product.getPdCode());
            item.setPdCnName(product.getPdCnName());
            item.setPdCnModel(product.getPdCnModel());
            item.setWarehouseName(order.getWarehouseName());
            item.setCount(product.getArrivalCount() == null ? null : product.getArrivalCount().stripTrailingZeros().toPlainString());
            item.setUnitPrice(product.getEntryUnitPrice());
            item.setMeterUnitName(product.getMeterUnitName());
            items.add(item);
        }
        print.setProducts(items);
        print.setPrintOrgId(order.getOrgId());
        print.setPrintUserId(order.getPreparedBy());
        print.setOrderFlowStatus(order.getFlowState());
        print.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(order.getInstanceId()));
        return print;
    }

    public BaseResult<Page<WmsOtherInOrder>> getOrderPage(WmsOtherReqVo reqVo) {
        setParams(reqVo);
        Page<WmsOtherInOrder> page = wmsOtherInOrderMapper.selectPageByReq(
                reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        if (CollUtil.isEmpty(page.getRecords())) {
            return BaseResult.ofSuccess(page);
        }
        String systemCreator = i18nConverter.convertConstant(
                CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale());
        page.getRecords().forEach(order -> {
            fillBusinessTypeName(order);
            if (Objects.equals(order.getCreateBy(), CommonConstants.SYSTEM_CREATE_BY)) {
                order.setCreateName(systemCreator);
            }
        });
        sysWarehouseI18nConvertService.convertWarehouseI18nName(
                page.getRecords(), WmsOtherInOrder::getWarehouseId, WmsOtherInOrder::setWarehouseName);
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<Page<WmsOtherInProduct>> getProductPage(Long orderId, PageVO pageVO) {
        WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(orderId);
        if (Objects.isNull(order)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        Page<WmsOtherInProduct> resultPage = wmsOtherInProductService.getProductPage(orderId,
                new Page<>(pageVO.getPageNum(), pageVO.getPageSize()));
        List<WmsOtherInProduct> currentProducts = resultPage.getRecords();
        if (CollUtil.isNotEmpty(currentProducts)
                && Objects.equals(order.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            applyWmsActualPositions(order, currentProducts);
        } else {
            wmsOtherInProductService.fillPositions(currentProducts);
        }
        sysWarehouseI18nConvertService.convertWarehouseI18nName(
                currentProducts, WmsOtherInProduct::getWarehouseId, WmsOtherInProduct::setWarehouseName);
        applyBatchDisplay(currentProducts, wmsBatchSwitchService.enabled());
        return BaseResult.ofSuccess(resultPage);
    }

    public BaseResult<WmsOtherInProduct> productDetail(Long id) {
        WmsOtherInProduct product = wmsOtherInProductService.getProductById(id);
        if (Objects.isNull(product)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(product.getOrderId());
        if (order != null && Objects.equals(order.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            applyWmsActualPositions(order, Collections.singletonList(product));
        }
        applyBatchDisplay(Collections.singletonList(product), wmsBatchSwitchService.enabled());
        return BaseResult.ofSuccess(product);
    }

    public BaseResult<WmsOtherInOrderVo> getDetail(Long orderId) {
        WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(orderId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(order)
                || !Objects.equals(order.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        fillBusinessTypeName(order);
        if (Objects.equals(order.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            order.setCreateName(i18nConverter.convertConstant(
                    CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        }
        sysWarehouseI18nConvertService.convertWarehouseI18nName(
                Collections.singletonList(order), WmsOtherInOrder::getWarehouseId, WmsOtherInOrder::setWarehouseName);
        WmsOtherInOrderVo vo = new WmsOtherInOrderVo();
        vo.setOtherBase(order);
        List<WmsOtherInProduct> products = wmsOtherInProductService.getProductListByOrderId(orderId);
        if (CollUtil.isNotEmpty(products)
                && Objects.equals(order.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            applyWmsActualPositions(order, products);
        }
        boolean batchEnabled = wmsBatchSwitchService.enabled();
        applyBatchDisplay(products, batchEnabled);
        vo.setProducts(products);
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 批次关闭时按仓位合并其它入库展示数据，并清除批次字段。
     *
     * @param products     产品行
     * @param batchEnabled 是否启用批次管理
     */
    private void applyBatchDisplay(List<WmsOtherInProduct> products, boolean batchEnabled) {
        if (batchEnabled || CollUtil.isEmpty(products)) {
            return;
        }
        products.forEach(product -> {
            product.setSystemBatchNo(null);
            product.setPositionSelList(
                    WmsInboundBatchDisplayUtil.mergeOtherInPositions(product.getPositionSelList()));
        });
    }

    /**
     * 已完成其它入库单以 WMS 实际入库落位为事实来源，按仓位、系统批次、外部批次汇总后替换产品行的本地落位。
     */
    private void applyWmsActualPositions(WmsOtherInOrder order, List<WmsOtherInProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        WmsActualReceiptPositionQueryReqVo command = WmsActualReceiptPositionQueryReqVo.of(order.getOrgId(),
                BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue(), order.getOtherId(), order.getBillCode(),
                order.getPreparedBy(), products.stream().map(product -> WmsActualReceiptProductLineReqVo.of(
                        product.getId(), product.getPdId(), product.getSkuPdId())).toList());
        Map<Long, List<WmsActualReceiptPositionRespVo>> positionByProduct =
                wmsActualReceiptPositionAssembler.queryNetPositions(command);
        products.forEach(product -> {
            List<WmsActualReceiptPositionRespVo> productPositions = positionByProduct.get(product.getId());
            if (CollUtil.isEmpty(productPositions)) {
                // 批次开启时 WMS 无实收明细则保留本地仓位批次明细（无仓位仓库、缺流水的存量单据），避免详情被清空；
                // 批次关闭时清空为既有口径
                if (wmsBatchSwitchService.enabled()) {
                    return;
                }
                product.setPositionSelList(new ArrayList<>());
                return;
            }
            List<WmsOtherInPositionSel> positionSels = productPositions.stream().map(position -> {
                WmsOtherInPositionSel sel = new WmsOtherInPositionSel();
                sel.setOrderRelatedId(product.getId());
                sel.setPositionId(position.getPositionId());
                sel.setSystemBatchNo(position.getSystemBatchNo());
                sel.setSystemBatchType(position.getSystemBatchType());
                sel.setExternalBatchNo(position.getExternalBatchNo());
                sel.setProductionDate(position.getProductionDate());
                sel.setExpiryDate(position.getExpiryDate());
                sel.setCount(position.getQuantity());
                sel.setPositionCode(position.getPositionCode());
                sel.setWarehouseAreaId(position.getWarehouseAreaId());
                sel.setWarehouseShelfId(position.getWarehouseShelfId());
                // 区域、货架名称一并回填，供详情仓位查看弹窗展示（与其他入库类单据口径一致）
                sel.setWarehouseAreaName(position.getWarehouseAreaName());
                sel.setWarehouseShelfName(position.getWarehouseShelfName());
                return sel;
            }).toList();
            product.setPositionSelList(positionSels);
        });
    }

    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult createCompletedFromInventory(WmsOtherInOrder order,
                                                           List<WmsOtherInProduct> products) {
        // 盘盈自动生成的单据仍需经过确认入库 Saga，不能提前标记为已完成
        order.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
        order.setFlowState(PcsFlowStateEnum.AGREED.getCode());
        Long preparedBy = order.getPreparedBy();
        String preparedName = order.getPreparedName();
        WmsOtherInOrder prepared = prepareOrder(order);
        prepared.setCreateBy(CommonConstants.SYSTEM_CREATE_BY);
        prepared.setPreparedBy(preparedBy);
        prepared.setPreparedName(preparedName);
        wmsOtherInOrderMapper.insert(prepared);
        wmsOtherInProductService.insertProducts(products, prepared.getOtherId());
        saveOrderTrace(prepared);
        return wmsAutoOtherInOrderService.approvedBusiness(prepared.getOtherId());
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insertOne(WmsOtherInOrderVo vo) {
        WmsOtherInOrder order = prepareOrder(vo.getOtherBase());
        wmsOtherInOrderMapper.insert(order);
        wmsOtherInProductService.insertProducts(vo.getProducts(), order.getOtherId());
        saveOrderTrace(order);
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> update(WmsOtherInOrderVo vo) {
        WmsOtherInOrder existing = wmsOtherInOrderMapper.selectOrder(vo.getOtherBase().getOtherId());
        if (Objects.isNull(existing)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        // 盘盈/盘亏由盘点结果自动生成并自动生效，不允许手工编辑（身份以数据库为准）
        if (Objects.equals(existing.getBusinessType(), WmsOtherBusinessEnum.INVENTORY_PROFIT_ENTRY.getOtherBusinessType())
                || Objects.equals(existing.getBusinessType(), WmsOtherBusinessEnum.INVENTORY_LOSSES_OUTBOUND.getOtherBusinessType())) {
            return BaseResult.ofFail(CommonErrorCode.CANNOT_SUBMIT);
        }
        // 确认 Saga 未终态时禁止编辑，避免冻结报文与产品行漂移
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue(), existing.getOtherId())) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        BaseResult<Object> editable = editOrder(vo.getOtherBase());
        if (!editable.isSuccess()) {
            return editable;
        }
        wmsOtherInProductService.editProducts(vo.getProducts(), existing.getOtherId());
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        for (Long id : ids) {
            WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(id);
            if (Objects.isNull(order)) {
                continue;
            }
            if (Objects.equals(order.getBillStatus(), 2) || Objects.equals(order.getBillStatus(), 3)) {
                return BaseResult.ofFail(WmsErrorCode.COMPLETED_AND_IN_EXECUTION_DOCUMENTS_CANNOT_BE_DELETED);
            }
            wmsOtherInProductService.editProducts(List.of(), id);
            wmsOtherInOrderMapper.deleteById(id);
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(WmsOtherInOrderVo vo) {
        WmsOtherInOrder order = vo.getOtherBase();
        checkWarehouse(warehouseService.getById(order.getWarehouseId()));
        // 提交前校验入库仓库是否处于盘点期间（全盘与按商品盘点同口径整仓锁定），命中直接拦截不落执行中；
        // 盘盈其它入库不走用户提交，盈亏链路不受本校验影响
        takeStockBillService.checkWarehouse(order.getWarehouseId());
        checkWmsWarehouseSnapshot(order);
        if (Objects.isNull(order.getOtherId())) {
            order.setBillStatus(2);
            insertOne(vo);
        } else {
            WmsOtherInOrder existing = wmsOtherInOrderMapper.selectOrder(order.getOtherId());
            if (Objects.isNull(existing)) {
                return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
            }
            if (Boolean.FALSE.equals(processOperation.checkIsSubmit(order.getOtherId()))
                    || Objects.equals(existing.getBusinessType(),
                    WmsOtherBusinessEnum.INVENTORY_PROFIT_ENTRY.getOtherBusinessType())
                    || Objects.equals(existing.getBusinessType(),
                    WmsOtherBusinessEnum.INVENTORY_LOSSES_OUTBOUND.getOtherBusinessType())) {
                return BaseResult.ofFail(CommonErrorCode.CANNOT_SUBMIT);
            }
            order.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
            wmsOtherInOrderMapper.updateById(order);
            wmsOtherInProductService.editProducts(vo.getProducts(), order.getOtherId());
        }
        processOperation.createProcess(getPcsSubmitParam(order))
                .addTrigger(PcsHiTriggerEnum.AGREE, wmsAutoOtherInOrderService::approvedBusiness)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                .setStateColumn(WmsOtherInOrder::getFlowState)
                .start();
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> countermandSubmit(Long id) {
        // 确认 Saga 未终态时禁止撤回，避免完成步骤 CAS 失去单据载体
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue(), id)) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        BaseResult<Object> result = processOperation.cancel(id);
        if (result.isSuccess()) {
            WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(id);
            if (Objects.nonNull(order)) {
                order.setBillStatus(1);
                order.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
                order.setUpdateBy(SecurityUtil.getUser().getUserId());
                order.setUpdateTime(new Date());
                wmsOtherInOrderMapper.updateById(order);
            }
        }
        return result;
    }

    public PcsBizEventResult reject(Long id) {
        WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(id);
        if (Objects.nonNull(order)) {
            order.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            order.setFlowState(PcsFlowStateEnum.REJECTED.getCode());
            order.setUpdateBy(SecurityUtil.getUser().getUserId());
            order.setUpdateTime(new Date());
            wmsOtherInOrderMapper.updateById(order);
        }
        return PcsBizEventResult.success();
    }

    public BaseResult<Page<SysUserListVo>> funnelPrepared(WmsOtherReqVo reqVo) {
        setParams(reqVo);
        Page<SysUserListVo> page = wmsOtherInOrderMapper.funnelPrepared(
                reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        page.getRecords().forEach(user -> {
            if (Objects.equals(user.getUserId(), CommonConstants.SYSTEM_BY)) {
                user.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<Page<SysUserListVo>> funnelCreator(WmsOtherReqVo reqVo) {
        setParams(reqVo);
        Page<SysUserListVo> page = wmsOtherInOrderMapper.funnelCreator(
                reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        page.getRecords().forEach(user -> {
            if (Objects.equals(user.getUserId(), CommonConstants.SYSTEM_BY)) {
                user.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(page);
    }

    private static void setParams(WmsOtherReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(reqVo.getBillDateStart())) {
            reqVo.setBillDateStart(DateUtil.beginOfDay(reqVo.getBillDateStart()));
        }
        if (Objects.nonNull(reqVo.getBillDateEnd())) {
            reqVo.setBillDateEnd(DateUtil.endOfDay(reqVo.getBillDateEnd()));
        }
    }

    private WmsOtherInOrder prepareOrder(WmsOtherInOrder order) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        if (Objects.isNull(order.getOtherId())) {
            order.setOtherId(IdWorker.getId());
        }
        order.setBusinessTypeName(WmsOtherBusinessEnum.getNameByType(order.getBusinessType()));
        order.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        order.setBillType(BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue());
        order.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        order.setBillStatus(Objects.requireNonNullElse(order.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue()));
        order.setOrgId(user.getOrgId());
        order.setTenantId(user.getTenantId());
        order.setCreateBy(user.getUserId());
        order.setCreateTime(new Date());
        order.setUpdateBy(user.getUserId());
        order.setUpdateTime(new Date());
        order.setPreparedBy(Objects.requireNonNullElse(order.getPreparedBy(), user.getUserId()));
        order.setPreparedName(Objects.requireNonNullElse(order.getPreparedName(), user.getRealName()));
        order.setBillDate(new Date());
        order.setBillCode(codeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.OTHER_ENTRY_SHEET, BizSourceBillTypeEnum.OTHER_ENTRY_ORDER,
                order.getOtherId(), order.getBillCode(), order.getOrgId(), order.getTenantId())));
        return order;
    }

    private void fillBusinessTypeName(WmsOtherInOrder order) {
        order.setBusinessTypeName(WmsOtherBusinessEnum.getNameByType(order.getBusinessType()));
    }

    private BaseResult<Object> editOrder(WmsOtherInOrder order) {
        if (Objects.equals(order.getFlowState(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(order.getOtherId());
        }
        BaseResult<Object> result = processOperation.checkProcessStatusIsCanBeEdit(order.getOtherId());
        if (!result.isSuccess()) {
            return result;
        }
        if (Objects.equals(order.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            order.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        order.setBillType(BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue());
        return BaseResult.ofSuccess(wmsOtherInOrderMapper.updateById(order));
    }

    private void saveOrderTrace(WmsOtherInOrder order) {
        WmsOrderTrace trace = new WmsOrderTrace();
        trace.setId(IdWorker.getId());
        trace.setOrderType(order.getBillType());
        trace.setTraceTime(System.currentTimeMillis());
        trace.setPreOrderId(Objects.requireNonNullElse(order.getSourceBillId(), NumberConstants.LONG_ZERO));
        trace.setOrgId(order.getOrgId());
        trace.setOrderId(order.getOtherId());
        trace.setOrderCode(order.getBillCode());
        orderTraceService.insertBatch(List.of(trace));
    }

    private void checkWarehouse(SysWarehouse warehouse) {
        if (Objects.isNull(warehouse) || Objects.equals(warehouse.getWarehouseStatus(), EnableDisableEnum.DISABLE.getValue())) {
            throw new ServiceException(WmsErrorCode.E44393);
        }
        if (!NumberConstants.LONG_ZERO.equals(takeStockPlanService.verifyBillTakeStockStatus(warehouse.getWarehouseId()))) {
            throw new ServiceException(WmsErrorCode.E44394, warehouse.getWarehouseName());
        }
    }

    private void checkWmsWarehouseSnapshot(WmsOtherInOrder order) {
        WarehouseSnapshotCheckReqDto request = new WarehouseSnapshotCheckReqDto();
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        request.setWarehouseId(order.getWarehouseId());
        BaseResult<WarehouseSnapshotCheckRespDto> result = remoteWmsWarehouseService.checkWarehouseSnapshot(request);
        if (result == null) {
            throw new ServiceException(new ErrorCodeModel(500, "WMS仓库校验返回为空"));
        }
        if (!result.isSuccess()) {
            throw new ServiceException(new ErrorCodeModel(result.getCode(), result.getMsg()));
        }
        WarehouseSnapshotCheckRespDto data = result.getData();
        if (data == null || !Boolean.TRUE.equals(data.getExists()) || !Boolean.TRUE.equals(data.getEnabled())) {
            throw new ServiceException(WmsErrorCode.E44393);
        }
    }

    private PcsSubmitParam getPcsSubmitParam(WmsOtherInOrder order) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(order.getInstanceId());
        param.setFormId(order.getOtherId());
        param.setFormCode(order.getBillCode());
        param.setPreparedBy(order.getPreparedBy());
        param.setPreparedName(order.getPreparedName());
        param.setBillDate(order.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue());
        param.setBizFormData(order);
        return param;
    }
}
