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
import com.huake.erp.common.tools.util.PageUtil;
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
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysWarehouseI18nConvertService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckItemDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckItemRespDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckReqDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckRespDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.StocktakeGuardStatusQueryReqDto;
import com.huake.erp.wms.api.dto.StocktakeGuardStatusRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import com.huake.erp.wms.dao.WmsOtherOutOrderMapper;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.entity.WmsOtherOutPositionSel;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import com.huake.erp.wms.enums.WmsOtherBusinessEnum;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.vo.req.WmsInvStatsParam;
import com.huake.erp.wms.vo.req.WmsOtherOutOrderVo;
import com.huake.erp.wms.vo.resp.WmsOtherPrintVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvStatsCount;
import com.huake.erp.wms.vo.search.WmsOtherReqVo;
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
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.OTHER_OUTBOUND_SHEET, dataCode = "otherOutbound")
public class WmsOtherOutOrderService implements IBizPrintService {
    @Resource
    private WmsOtherOutOrderMapper wmsOtherOutOrderMapper;
    @Resource
    private WmsOtherOutProductService wmsOtherOutProductService;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private WmsTakeStockPlanService takeStockPlanService;
    @Resource
    private WmsTakeStockBillService takeStockBillService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsAutoOtherOutOrderService wmsAutoOtherOutOrderService;
    @Resource
    private WmsOtherOutOperationService wmsOtherOutOperationService;
    @Resource
    private WmsOtherOutOperationLockService operationLockService;
    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private WmsOtherInventorySupportService wmsOtherInventorySupportService;
    @Resource
    private SysWarehouseI18nConvertService sysWarehouseI18nConvertService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;
    @Resource
    private WmsOrderTraceService orderTraceService;

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        WmsOtherOutOrder order = wmsOtherOutOrderMapper.selectOrder(orderId);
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
        BaseResult<WmsOtherOutOrderVo> result = getDetail(orderId);
        if (!result.isSuccess() || result.getData() == null || result.getData().getOtherBase() == null) {
            return null;
        }
        WmsOtherOutOrder order = result.getData().getOtherBase();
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
        for (WmsOtherOutProduct product : result.getData().getProducts()) {
            WmsOtherPrintVo.PrintProductInfo item = new WmsOtherPrintVo.PrintProductInfo();
            item.setPdCode(product.getPdCode());
            item.setPdCnName(product.getPdCnName());
            item.setPdCnModel(product.getPdCnModel());
            item.setWarehouseName(order.getWarehouseName());
            item.setCount(product.getOutCount() == null ? null : product.getOutCount().stripTrailingZeros().toPlainString());
            item.setUnitPrice(product.getOutboundUnitPrice());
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

    public BaseResult<Page<WmsOtherOutOrder>> getOrderPage(WmsOtherReqVo reqVo) {
        setParams(reqVo);
        Page<WmsOtherOutOrder> page = wmsOtherOutOrderMapper.selectPageByReq(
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
                page.getRecords(), WmsOtherOutOrder::getWarehouseId, WmsOtherOutOrder::setWarehouseName);
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<Page<WmsOtherOutProduct>> getProductPage(Long orderId, PageVO pageVO) {
        if (Objects.isNull(wmsOtherOutOrderMapper.selectOrder(orderId))) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        WmsOtherOutOrder order = wmsOtherOutOrderMapper.selectOrder(orderId);
        List<WmsOtherOutProduct> products = wmsOtherOutProductService.getProductListByOrderId(orderId);
        fillProductPositions(order, products);
        sysWarehouseI18nConvertService.convertWarehouseI18nName(
                products, WmsOtherOutProduct::getWarehouseId, WmsOtherOutProduct::setWarehouseName);
        return BaseResult.ofSuccess(PageUtil.getPage(products, pageVO.getPageNum(), pageVO.getPageSize()));
    }

    public BaseResult<WmsOtherOutProduct> productDetail(Long id) {
        WmsOtherOutProduct product = wmsOtherOutProductService.getProductById(id);
        if (Objects.isNull(product)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        wmsOtherInventorySupportService.fillPositionDisplayFields(product.getPositionSelList());
        return BaseResult.ofSuccess(product);
    }

    public BaseResult<WmsOtherOutOrderVo> getDetail(Long orderId) {
        WmsOtherOutOrder order = wmsOtherOutOrderMapper.selectOrder(orderId);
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
                Collections.singletonList(order), WmsOtherOutOrder::getWarehouseId, WmsOtherOutOrder::setWarehouseName);
        List<WmsOtherOutProduct> products = wmsOtherOutProductService.getProductListByOrderId(orderId);
        fillProductPositions(order, products);
        WmsOtherOutOrderVo vo = new WmsOtherOutOrderVo();
        vo.setOtherBase(order);
        vo.setProducts(products);
        return BaseResult.ofSuccess(vo);
    }

    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult createCompletedFromInventory(WmsOtherOutOrder order,
                                                           List<WmsOtherOutProduct> products) {
        SysWarehouse warehouse = warehouseService.getById(order.getWarehouseId());
        if (!Objects.equals(order.getBusinessType(), WmsOtherBusinessEnum.INVENTORY_LOSSES_OUTBOUND.getOtherBusinessType())) {
            wmsOtherInventorySupportService.checkOutboundProducts(warehouse, products);
        }
        // 盘亏自动生成的单据仍需经过动作 25、成本和动作 21 Saga，不能提前标记为已完成。
        order.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
        order.setFlowState(PcsFlowStateEnum.AGREED.getCode());
        Long preparedBy = order.getPreparedBy();
        String preparedName = order.getPreparedName();
        WmsOtherOutOrder prepared = prepareOrder(order);
        prepared.setCreateBy(CommonConstants.SYSTEM_CREATE_BY);
        prepared.setPreparedBy(preparedBy);
        prepared.setPreparedName(preparedName);
        wmsOtherOutOrderMapper.insert(prepared);
        wmsOtherOutProductService.insertProducts(products, prepared.getOtherId());
        saveOrderTrace(prepared);
        return wmsAutoOtherOutOrderService.approvedBusiness(prepared.getOtherId());
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insertOne(WmsOtherOutOrderVo vo) {
        normalizeLegacyFreightSpace(vo);
        WmsOtherOutOrder order = prepareOrder(vo.getOtherBase());
        wmsOtherOutOrderMapper.insert(order);
        wmsOtherOutProductService.insertProducts(vo.getProducts(), order.getOtherId());
        saveOrderTrace(order);
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> update(WmsOtherOutOrderVo vo) {
        normalizeLegacyFreightSpace(vo);
        WmsOtherOutOrder existing = wmsOtherOutOrderMapper.selectOrder(vo.getOtherBase().getOtherId());
        if (Objects.isNull(existing)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        operationLockService.acquire(existing.getTenantId(), existing.getOrgId(), existing.getOtherId());
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue(), existing.getOtherId())) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        BaseResult<Object> editable = editOrder(vo.getOtherBase());
        if (!editable.isSuccess()) {
            return editable;
        }
        wmsOtherOutProductService.editProducts(vo.getProducts(), existing.getOtherId());
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        for (Long id : ids) {
            WmsOtherOutOrder order = wmsOtherOutOrderMapper.selectOrder(id);
            if (Objects.isNull(order)) {
                continue;
            }
            operationLockService.acquire(order.getTenantId(), order.getOrgId(), order.getOtherId());
            if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue(), order.getOtherId())) {
                return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
            }
            if (Objects.equals(order.getBillStatus(), 2) || Objects.equals(order.getBillStatus(), 3)) {
                return BaseResult.ofFail(WmsErrorCode.COMPLETED_AND_IN_EXECUTION_DOCUMENTS_CANNOT_BE_DELETED);
            }
            wmsOtherOutProductService.editProducts(List.of(), id);
            wmsOtherOutOrderMapper.deleteById(id);
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(WmsOtherOutOrderVo vo) {
        normalizeLegacyFreightSpace(vo);
        WmsOtherOutOrder order = vo.getOtherBase();
        if (order.getOtherId() != null) {
            WmsOtherOutOrder initial = wmsOtherOutOrderMapper.selectOrder(order.getOtherId());
            if (initial == null) {
                return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
            }
            operationLockService.acquire(initial.getTenantId(), initial.getOrgId(), initial.getOtherId());
        }
        SysWarehouse warehouse = warehouseService.getById(order.getWarehouseId());
        checkWarehouse(warehouse);
        // 提交前校验出库仓库是否处于盘点期间（全盘与按商品盘点同口径整仓锁定），命中直接拦截不落执行中
        takeStockBillService.checkWarehouseForOutbound(order.getWarehouseId());
        if (Objects.isNull(order.getOtherId())) {
            order.setBillStatus(2);
            insertOne(vo);
            order = wmsOtherOutOrderMapper.selectOrder(vo.getOtherBase().getOtherId());
        } else {
            WmsOtherOutOrder existing = wmsOtherOutOrderMapper.selectOrder(order.getOtherId());
            if (Objects.isNull(existing)) {
                return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
            }
            if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue(), existing.getOtherId())) {
                return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
            }
            if (Boolean.FALSE.equals(processOperation.checkIsSubmit(order.getOtherId()))
                    || Objects.equals(existing.getBusinessType(),
                    WmsOtherBusinessEnum.INVENTORY_PROFIT_ENTRY.getOtherBusinessType())
                    || Objects.equals(existing.getBusinessType(),
                    WmsOtherBusinessEnum.INVENTORY_LOSSES_OUTBOUND.getOtherBusinessType())) {
                return BaseResult.ofFail(CommonErrorCode.CANNOT_SUBMIT);
            }
            order.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
            wmsOtherOutOrderMapper.updateById(order);
            wmsOtherOutProductService.editProducts(vo.getProducts(), order.getOtherId());
        }
        // 提交前按「现存 - SKU跨仓占用」口径校验出库仓库库存，不足时优先给出需求文案提示
        validWarehouseSubmitStock(order, warehouse);
        // 普通其它出库和盘亏统一由审批通过回调登记动作 25；提交事务内不提前写入 WMS。
        processOperation.createProcess(getPcsSubmitParam(order))
                .addTrigger(PcsHiTriggerEnum.AGREE, wmsAutoOtherOutOrderService::approvedBusiness)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                .setStateColumn(WmsOtherOutOrder::getFlowState)
                .start();
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> countermandSubmit(Long id) {
        WmsOtherOutOrder order = wmsOtherOutOrderMapper.selectOrder(id);
        if (order != null) {
            operationLockService.acquire(order.getTenantId(), order.getOrgId(), order.getOtherId());
            if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue(), order.getOtherId())) {
                return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
            }
            // 仅审批流在途（PENDING）允许取消提交：开启审批流时提交即置执行中，但出库登记要等审核通过回调才触发；
            // 审核通过/未开启审批流（出库事实已形成）或已完成单据禁止取消提交，复位会造成二次出库
            if (!Objects.equals(order.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
            }
        }
        BaseResult<Object> result = processOperation.cancel(id);
        if (result.isSuccess()) {
            order = wmsOtherOutOrderMapper.selectOrder(id);
            if (Objects.nonNull(order)) {
                order.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
                order.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
                order.setUpdateBy(SecurityUtil.getUser().getUserId());
                order.setUpdateTime(new Date());
                wmsOtherOutOrderMapper.updateById(order);
            }
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long id) {
        WmsOtherOutOrder order = wmsOtherOutOrderMapper.selectOrder(id);
        if (Objects.nonNull(order)) {
            operationLockService.acquire(order.getTenantId(), order.getOrgId(), order.getOtherId());
            if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue(), order.getOtherId())) {
                return PcsBizEventResult.fail(WmsErrorCode.WMS_SAGA_PROCESSING);
            }
            order.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            order.setFlowState(PcsFlowStateEnum.REJECTED.getCode());
            order.setUpdateBy(SecurityUtil.getUser().getUserId());
            order.setUpdateTime(new Date());
            wmsOtherOutOrderMapper.updateById(order);
        }
        return PcsBizEventResult.success();
    }

    public BaseResult<Page<SysUserListVo>> funnelPrepared(WmsOtherReqVo reqVo) {
        setParams(reqVo);
        Page<SysUserListVo> page = wmsOtherOutOrderMapper.funnelPrepared(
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
        Page<SysUserListVo> page = wmsOtherOutOrderMapper.funnelCreator(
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

    /**
     * 提交前按 WMS 可占用量口径校验出库仓库维度库存。
     *
     * <p>复用 WMS checkReservableQuantity 只读查询并锚定出库仓库（warehouseId），按指定仓库范围的
     * 可分配货源口径校验（现存扣除过期批次与分配、拣货、锁定等占用；被盘点仓库的库存同样计入，盘点保护不影响可用口径；
     * 但指定被盘点仓库出库会在动作 25 的 WMS 入口被整仓拦截并返回 51014，自动推荐模式也不会从被盘点仓库选货），
     * 该口径与动作 25 写侧在同一仓库内拆分货源完全一致，须不小于产品行的出库数量，不足时抛 E44493。
     * 仅按仓库类型组织维度聚合校验会放行「组织内其他仓库有库存、出库仓库不足」的提交，
     * 异步动作 25 必被 WMS 以 51007 拒绝并使出库单滞留执行中。
     * 本校验为提交事务内的只读预检，与异步占用登记之间存在时间窗，
     * 实际占用登记仍由 WMS 侧强校验兜底。</p>
     *
     * @param order     其他出库单（产品行已保存）
     * @param warehouse 出库仓库
     */
    private void validWarehouseSubmitStock(WmsOtherOutOrder order, SysWarehouse warehouse) {
        // 1. 重查产品行，与占用登记一致按行比对可占用量
        List<WmsOtherOutProduct> products =
                wmsOtherOutProductService.getProductListByOrderId(order.getOtherId());
        List<WmsOtherOutProduct> checkRows = CollUtil.emptyIfNull(products).stream()
                .filter(product -> product != null && product.getSkuPdId() != null
                        && product.getOutCount() != null)
                .toList();
        if (checkRows.isEmpty()) {
            return;
        }
        // 2. 复用 WMS 可占用量校验，占用单据身份与占用登记一致（其他出库单自身，公共备货）
        SecurityUserInfo user = SecurityUtil.getUser();
        ReservationBillInfoDto reservationBill = new ReservationBillInfoDto();
        reservationBill.setReservationBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        reservationBill.setReservationBillId(order.getOtherId());
        reservationBill.setReservationBillCode(order.getBillCode());
        reservationBill.setReservationBillCreatorId(user.getUserId());
        ReservableQuantityCheckReqDto checkRequest = new ReservableQuantityCheckReqDto();
        checkRequest.setOrgId(user.getOrgId());
        // 其他出库包含过期库存：报损/盘亏出库对象可能是过期批次，预检口径与出库放行一致
        checkRequest.setIncludeExpiredInventory(true);
        List<ReservableQuantityCheckItemDto> items = new ArrayList<>();
        for (WmsOtherOutProduct product : checkRows) {
            ReservableQuantityCheckItemDto item = new ReservableQuantityCheckItemDto();
            item.setRequestKey(String.valueOf(product.getSkuPdId()));
            item.setReservationBill(reservationBill);
            ReservationBillProductInfoDto billProduct = new ReservationBillProductInfoDto();
            billProduct.setReservationBillPdId(Objects.nonNull(product.getId())
                    ? product.getId() : NumberConstants.LONG_ZERO);
            billProduct.setLineKey(String.valueOf(product.getSkuPdId()));
            item.setReservationBillProduct(billProduct);
            item.setPdId(product.getPdId());
            item.setSkuPdId(product.getSkuPdId());
            item.setWarehouseType(warehouse.getWarehouseType());
            // 锚定出库仓库：动作 25 只在指定仓库内拆分货源出库，预检按同一仓库范围校验，防止组织维度跨仓聚合放行
            item.setWarehouseId(order.getWarehouseId());
            item.setStockUpType(NumberConstants.INTEGER_ZERO);
            item.setTargetReservationQuantity(product.getOutCount());
            items.add(item);
        }
        checkRequest.setItems(items);
        ReservableQuantityCheckRespDto checkResult =
                wmsInvRemoteQueryService.checkReservableQuantity(checkRequest);
        // 3. 指定出库仓库可分配量不足（或组织维度可占用量不足）时，抛出带需求文案的库存不足提示；
        // 提示数量优先取指定仓库可分配量，与动作 25 写侧货源拆分口径一致
        Map<Long, WmsOtherOutProduct> productBySku = checkRows.stream()
                .collect(Collectors.toMap(WmsOtherOutProduct::getSkuPdId,
                        product -> product, (left, right) -> left));
        for (ReservableQuantityCheckItemRespDto item : checkResult.getItems()) {
            if (Boolean.TRUE.equals(item.getOrganizationEnough())
                    && Boolean.TRUE.equals(item.getSpecifiedRangeEnough())) {
                continue;
            }
            WmsOtherOutProduct product = productBySku.get(item.getSkuPdId());
            String productName = Objects.nonNull(product) ? product.getPdCnName() : null;
            BigDecimal availableQty = Objects.requireNonNullElse(item.getSpecifiedRangeAllocatableQty(),
                    Objects.requireNonNullElse(item.getOrganizationReservableQty(), BigDecimal.ZERO));
            throw new ServiceException(WmsErrorCode.E44493,
                    Objects.nonNull(productName) && !productName.isBlank()
                            ? productName : String.valueOf(item.getSkuPdId()),
                    availableQty.stripTrailingZeros().toPlainString());
        }
    }

    private void fillAvailableStock(WmsOtherOutOrder order, List<WmsOtherOutProduct> products) {
        if (CollUtil.isEmpty(products)
                || !(Objects.equals(order.getFlowState(), PcsFlowStateEnum.REJECTED.getCode())
                || Objects.equals(order.getFlowState(), PcsFlowStateEnum.NONE_COMMIT.getCode()))) {
            return;
        }
        // 仓库维度统计不限定仓位，返回整仓可用库存供产品行回显
        List<WmsInvStatsParam> warehouseParams = products.stream()
                .map(product -> buildInvStatsParam(order, product, false)).toList();
        Map<String, WmsInvStatsCount> warehouseStock =
                wmsInvRemoteQueryService.querySkuWarehouseInventoryStats(warehouseParams, null);
        // 仓位维度统计必须携带产品行已保存的仓位范围：远程契约在未传仓位时聚合到 positionId=0，
        // 按真实仓位拼 key 全部查不到，会导致编辑回显的仓位明细被整体过滤为空
        List<WmsInvStatsParam> positionParams = products.stream()
                .map(product -> buildInvStatsParam(order, product, true)).toList();
        Map<String, WmsInvStatsCount> positionStock =
                wmsInvRemoteQueryService.querySkuWarehousePositionInventoryStats(positionParams, null);
        for (WmsOtherOutProduct product : products) {
            WmsInvStatsCount stock = warehouseStock.get(product.groupBySkuPdWhs());
            product.setAvailableStock(Objects.nonNull(stock) ? stock.getAvlCount() : BigDecimal.ZERO);
            if (CollUtil.isEmpty(product.getPositionSelList())) {
                continue;
            }
            List<WmsOtherOutPositionSel> availablePositions = new ArrayList<>();
            for (WmsOtherOutPositionSel position : product.getPositionSelList()) {
                WmsInvStatsCount positionCount = positionStock.get(
                        product.groupBySkuPdWhsPos(position.getPositionId()));
                // 仓位行 avlCount 口径为可用库存（最大可使用量）；可用为 0 的仓位行不回显
                if (Objects.nonNull(positionCount) && positionCount.getAvlCount().compareTo(BigDecimal.ZERO) > 0) {
                    position.setAvlCount(positionCount.getAvlCount());
                    availablePositions.add(position);
                }
            }
            product.setPositionSelList(availablePositions);
        }
    }

    /**
     * 组装库存统计查询参数。
     *
     * @param order        其他出库单主表
     * @param product      产品行
     * @param withPosition 是否携带产品行已保存的仓位范围；仓位维度统计必须携带，否则远程聚合到 positionId=0
     * @return 库存统计查询参数
     */
    private WmsInvStatsParam buildInvStatsParam(WmsOtherOutOrder order, WmsOtherOutProduct product,
                                                boolean withPosition) {
        WmsInvStatsParam param = new WmsInvStatsParam();
        param.setWarehouseId(order.getWarehouseId());
        param.setSkuPdId(product.getSkuPdId());
        // 其他出库可用量包含过期库存（报损/盘亏对象可能是过期批次），与候选、预检、出库放行口径一致
        param.setIncludeExpiredInventory(true);
        if (withPosition && CollUtil.isNotEmpty(product.getPositionSelList())) {
            param.setPositionId(product.getPositionSelList().stream()
                    .map(WmsOtherOutPositionSel::getPositionId).toList());
        }
        return param;
    }

    private void fillProductPositions(WmsOtherOutOrder order, List<WmsOtherOutProduct> products) {
        // 开启审批流时提交即置执行中，但 WMS 分配要等审批通过（AGREE 触发 approvedBusiness）才登记；
        // 审批未通过期间（如审批中）不能用空分配快照覆盖行上已保存的仓位选择，回显 wms_other_out_position_sel
        if ((Objects.equals(order.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                || Objects.equals(order.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                && Boolean.TRUE.equals(PcsFlowStateEnum.agree(order.getFlowState()))) {
                wmsOtherOutOperationService.fillAllocatedPositions(order, products);
        } else {
            fillAvailableStock(order, products);
        }
        products.forEach(product ->
                wmsOtherInventorySupportService.fillPositionDisplayFields(product.getPositionSelList()));
    }

    /**
     * 兼容旧前端仓位明细字段名：freightSpaceList 转入 positionSelList，行内 freightSpaceId 对齐 positionId。
     *
     * @param vo 单据入参
     */
    private void normalizeLegacyFreightSpace(WmsOtherOutOrderVo vo) {
        if (CollUtil.isEmpty(vo.getProducts())) {
            return;
        }
        for (WmsOtherOutProduct product : vo.getProducts()) {
            if (CollUtil.isEmpty(product.getPositionSelList()) && CollUtil.isNotEmpty(product.getFreightSpaceList())) {
                product.setPositionSelList(product.getFreightSpaceList());
            }
            if (CollUtil.isEmpty(product.getPositionSelList())) {
                continue;
            }
            product.getPositionSelList().forEach(position -> {
                if (position.getPositionId() == null && position.getFreightSpaceId() != null) {
                    position.setPositionId(position.getFreightSpaceId());
                }
            });
        }
    }

    private WmsOtherOutOrder prepareOrder(WmsOtherOutOrder order) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        if (Objects.isNull(order.getOtherId())) {
            order.setOtherId(IdWorker.getId());
        }
        order.setBusinessTypeName(WmsOtherBusinessEnum.getNameByType(order.getBusinessType()));
        order.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        order.setBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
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
                SysRuleBillCodeEnum.OTHER_OUTBOUND_SHEET, BizSourceBillTypeEnum.OTHER_OUT_ORDER,
                order.getOtherId(), order.getBillCode(), order.getOrgId(), order.getTenantId())));
        return order;
    }

    private BaseResult<Object> editOrder(WmsOtherOutOrder order) {
        if (Objects.equals(order.getFlowState(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(order.getOtherId());
        }
        BaseResult<Object> result = processOperation.checkProcessStatusIsCanBeEdit(order.getOtherId());
        if (!result.isSuccess()
                || Objects.equals(order.getBusinessType(), WmsOtherBusinessEnum.INVENTORY_PROFIT_ENTRY.getOtherBusinessType())
                || Objects.equals(order.getBusinessType(), WmsOtherBusinessEnum.INVENTORY_LOSSES_OUTBOUND.getOtherBusinessType())) {
            return result;
        }
        if (Objects.equals(order.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            order.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        order.setBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        return BaseResult.ofSuccess(wmsOtherOutOrderMapper.updateById(order));
    }

    private void saveOrderTrace(WmsOtherOutOrder order) {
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

    private void fillBusinessTypeName(WmsOtherOutOrder order) {
        order.setBusinessTypeName(WmsOtherBusinessEnum.getNameByType(order.getBusinessType()));
    }

    private void checkWarehouse(SysWarehouse warehouse) {
        if (Objects.isNull(warehouse) || Objects.equals(warehouse.getWarehouseStatus(), EnableDisableEnum.DISABLE.getValue())) {
            throw new ServiceException(WmsErrorCode.E44393);
        }
        if (!NumberConstants.LONG_ZERO.equals(takeStockPlanService.verifyBillTakeStockStatus(warehouse.getWarehouseId()))) {
            throw new ServiceException(WmsErrorCode.E44394, warehouse.getWarehouseName());
        }
        // 提交时点以 WMS 盘点保护为准做同口径校验：ERP 盘点单状态与 WMS 保护建立存在时序差，
        // 保护已建立而盘点单状态未落库时，提前拦截避免审批通过后动作 25 被 WMS 拒绝导致单据卡执行中
        checkWmsStocktakeGuard(SecurityUtil.getUser().getOrgId(), warehouse.getWarehouseId(),
                warehouse.getWarehouseName());
    }

    /**
     * 校验仓库在 WMS 侧不存在活动盘点保护。
     *
     * <p>实时查询 WMS 盘点保护（权威口径），保护中直接报错阻断，由调用方决定阻断场景；
     * 查询结果异常或 WMS 返回失败时一并报错，不在保护状态未知的情况下放行后续出库动作。</p>
     *
     * @param orgId         业务组织 ID
     * @param warehouseId   仓库 ID
     * @param warehouseName 仓库名称，用于报错文案
     */
    private void checkWmsStocktakeGuard(Long orgId, Long warehouseId, String warehouseName) {
        StocktakeGuardStatusQueryReqDto query = new StocktakeGuardStatusQueryReqDto();
        query.setOrgId(orgId);
        query.setWarehouseId(warehouseId);
        BaseResult<StocktakeGuardStatusRespDto> result = remoteWmsOperateService.stocktakeGuardStatus(query);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new ServiceException(result == null
                    ? WmsErrorCode.E44394 : result.errorCode(), warehouseName);
        }
        if (Objects.equals(result.getData().getGuardStatus(), 0)) {
            throw new ServiceException(WmsErrorCode.E44394, warehouseName);
        }
    }

    private PcsSubmitParam getPcsSubmitParam(WmsOtherOutOrder order) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(order.getInstanceId());
        param.setFormId(order.getOtherId());
        param.setFormCode(order.getBillCode());
        param.setPreparedBy(order.getPreparedBy());
        param.setPreparedName(order.getPreparedName());
        param.setBillDate(order.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        param.setBizFormData(order);
        return param;
    }
}
