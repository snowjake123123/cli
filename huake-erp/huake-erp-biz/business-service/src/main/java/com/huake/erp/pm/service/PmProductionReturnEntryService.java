package com.huake.erp.pm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.pm.dao.PmProductionReturnEntryMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.pm.entity.PmProductionReturnEntryPositionSel;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import com.huake.erp.pm.service.wms.PmProductionReturnCostIntegrationService;
import com.huake.erp.pm.service.wms.PmProductionReturnEntryRemoteService;
import com.huake.erp.pm.service.wms.PmProductionReturnEntryRemoteStateService;
import com.huake.erp.pm.service.wms.PmProductionReturnEntryReturnableBatchService;
import com.huake.erp.pm.vo.req.PmProductionReturnEntryBatchEditReqVo;
import com.huake.erp.pm.vo.req.PmProductionReturnEntryReqVo;
import com.huake.erp.pm.vo.req.PmProductionReturnEntryUpsertVo;
import com.huake.erp.pm.vo.req.PmProductionReturnableBatchReqVo;
import com.huake.erp.pm.vo.resp.PmProductionReturnEntryDetailVo;
import com.huake.erp.pm.vo.resp.PmProductionReturnEntryVo;
import com.huake.erp.pm.vo.resp.PmProductionReturnableBatchRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysWarehousePositionService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.service.EntryInboundSagaService;
import com.huake.erp.wms.service.EntrySagaContext;
import com.huake.erp.wms.service.ProductionReturnEntryCompletionSagaHandler;
import com.huake.erp.wms.service.wms.WmsEntryRemoteService;
import com.huake.erp.wms.service.WmsBatchSwitchService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsTakeStockBillService;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionAssembler;
import com.huake.erp.wms.vo.req.WmsActualReceiptPositionQueryReqVo;
import com.huake.erp.wms.vo.req.WmsActualReceiptProductLineReqVo;
import com.huake.erp.wms.vo.resp.WmsActualReceiptPositionRespVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 生产退料入库单服务
 *
 * @author xiaokang
 * @since 2025-07-18
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.PRODUCTION_RETURN_ENTRY_SHEET, dataCode = "productionReturnEntry")
public class PmProductionReturnEntryService extends ServiceImpl<PmProductionReturnEntryMapper, PmProductionReturnEntry> {

    @Resource
    private PmProductionReturnEntryProductService returnEntryProductService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private SysWarehousePositionService warehousePositionService;
    @Resource
    private WmsTakeStockBillService takeStockBillService;
    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;
    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private PmProductionReturnEntryReturnableBatchService returnableBatchService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private PmProductionReturnEntryRemoteService returnEntryRemoteService;
    @Resource
    private PmProductionReturnEntryRemoteStateService returnEntryRemoteStateService;
    @Resource
    private PmProductionReturnCostIntegrationService returnCostIntegrationService;
    @Resource
    private PmProductionReturnEntryMaterialService returnEntryMaterialService;
    @Resource
    private WmsActualReceiptPositionAssembler wmsActualReceiptPositionAssembler;
    @Resource
    private EntryInboundSagaService entryInboundSagaService;

    private static void setData(PmProductionReturnEntryReqVo reqVo, SecurityUserInfo user) {
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(reqVo.getCreateTimeEnd())) {
            reqVo.setCreateTimeEnd(DateUtil.endOfDay(reqVo.getCreateTimeEnd()));
        }
        if (ObjectUtil.isNotNull(reqVo.getCreateTimeStart())) {
            reqVo.setCreateTimeStart(DateUtil.beginOfDay(reqVo.getCreateTimeStart()));
        }
    }


    /**
     * 获取源制单人
     *
     * @param reqVo 查询参数
     * @return 源制单人
     */
    public List<SysUserListVo> getSourceCreator(PmProductionReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUserListVo> data = baseMapper.getSourceCreator(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return data;
    }

    public List<SysUserListVo> getCreator(PmProductionReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUserListVo> creator = baseMapper.getCreator(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        creator.forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return creator;
    }

    /**
     * 查询制单人列表
     *
     * @return 制单人列表
     */
    public List<SysUserListVo> getPrepared(PmProductionReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUserListVo> data = baseMapper.getPrepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return data;
    }

    /**
     * 查询协作人列表
     *
     * @return 协作人列表
     */
    public List<SysUserListVo> getCooperation(PmProductionReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        if (reqVo.getCooperationList().stream().anyMatch(v -> v.equals(NumberConstants.LONG_ZERO))) {
            reqVo.setCooperationNull(true);
        }
        List<SysUserListVo> data = baseMapper.getCooperation(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return data;
    }

    /**
     * 查询退料人列表
     *
     * @return 退料人列表
     */
    public List<SysUserListVo> getReturner(PmProductionReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUserListVo> data = baseMapper.getReturner(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return data;
    }

    /**
     * 查询退料部门列表
     *
     * @return 退料部门列表
     */
    public List<DownListVo> getDept(PmProductionReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<DownListVo> data = baseMapper.getDept(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getId(), NumberConstants.LONG_ZERO)) {
                item.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return data;
    }

    /**
     * 列表查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<PmProductionReturnEntryVo>> getPage(PmProductionReturnEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<PmProductionReturnEntryVo> reqPage = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<PmProductionReturnEntryVo> voPage = baseMapper.getPage(reqPage, reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        voPage.getRecords().forEach(r -> {
            r.setEntryTypeName(WmsEntryTypeEnum.getNameByType(r.getEntryType()));
            r.setSourceBillTypeName(BizSourceBillTypeEnum.getDescByValue(r.getSourceBillType()));
            if (Objects.equals(r.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                r.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(voPage);
    }


    /**
     * 获取详情
     *
     * @param id 主键
     * @return 详情
     */
    public BaseResult<PmProductionReturnEntryDetailVo> getDetail(Long id) {
        // 组织参与查询条件，其它组织的单号查不到即按无数据处理
        PmProductionReturnEntryVo returnEntryVo = baseMapper.queryByEntryId(id, SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(returnEntryVo)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (Objects.equals(returnEntryVo.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            returnEntryVo.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        }
        returnEntryVo.setEntryTypeName(WmsEntryTypeEnum.getNameByType(returnEntryVo.getEntryType()));
        returnEntryVo.setSourceBillTypeName(BizSourceBillTypeEnum.getDescByValue(returnEntryVo.getSourceBillType()));
        List<PmProductionReturnEntryProduct> productList = returnEntryProductService.getEntryProductList(id);
        // 仓位管理开关随详情下发实时值，前端直接判断仓库是否启用仓位，无需再调开关查询接口
        SysWarehouse warehouse = warehouseService.getById(returnEntryVo.getWarehouseId());
        returnEntryVo.setPositionManagementEnabled(Objects.nonNull(warehouse)
                && Objects.equals(EnableDisableEnum.ENABLE.getValue(), warehouse.getPositionManagement()));
        Integer status = returnEntryVo.getFlowState();
        if (CollUtil.isNotEmpty(productList)
                && Objects.equals(returnEntryVo.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            applyWmsActualPositions(returnEntryVo, productList);
        } else if (CollUtil.isNotEmpty(productList)
                && (Objects.equals(PcsFlowStateEnum.REJECTED.getCode(), status)
                || Objects.equals(PcsFlowStateEnum.NONE_COMMIT.getCode(), status))) {
            if (Objects.isNull(warehouse) || Objects.equals(warehouse.getWarehouseStatus(),
                    EnableDisableEnum.DISABLE.getValue())) {
                returnEntryVo.setWarehouseId(null);
                returnEntryVo.setWarehouseName(null);
                productList.forEach(p -> p.setFreightSpaceList(CollUtil.newArrayList()));
            } else {
                positionFilter(productList);
            }
        }
        PmProductionReturnEntryDetailVo info = new PmProductionReturnEntryDetailVo();
        // 已完成单据展示 WMS 实际入库事实；其它状态继续展示 ERP 保存的选择和实时可退量。
        if (!Objects.equals(returnEntryVo.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            returnableBatchService.applyLiveValues(returnEntryVo, productList);
        }
        // 关闭批次组织仓位行的批次值置空，前端不感知批次；开关值不随详情下发
        if (!batchSwitchService.enabled()) {
            productList.forEach(product -> {
                if (CollUtil.isNotEmpty(product.getFreightSpaceList())) {
                    product.getFreightSpaceList().forEach(this::clearPositionBatchFields);
                }
            });
        }
        info.setEntry(returnEntryVo);
        info.setProducts(productList);
        return BaseResult.ofSuccess(info);
    }

    /**
     * 批次关闭组织详情展示时清空仓位行的批次身份与快照字段。
     * 已完成单据的批次身份在 WMS 实际入库回填后落在非 source 主字段上，
     * 必须与 source 字段一并清空，否则前端按 source 优先、主字段兜底取值时仍会展示批次。
     */
    private void clearPositionBatchFields(PmProductionReturnEntryPositionSel position) {
        position.setSourceReturnableBatchKey("");
        position.setSourceWarehouseType(null);
        position.setSourceSystemBatchNo("");
        position.setSourceSystemBatchType(null);
        position.setSourceExternalBatchNo("");
        position.setSourceProductionDate(null);
        position.setSourceExpiryDate(null);
        position.setSystemBatchNo("");
        position.setSystemBatchType(null);
        position.setExternalBatchNo("");
        position.setProductionDate(null);
        position.setExpiryDate(null);
        position.setActualShipmentQuantitySnapshot(null);
        position.setReturnedQuantitySnapshot(null);
        position.setReturnableQuantitySnapshot(null);
    }

    /**
     * 已完成退料入库单按 WMS 实际入库结果替换本地草稿落位。
     */
    private void applyWmsActualPositions(PmProductionReturnEntry entry,
                                         List<PmProductionReturnEntryProduct> products) {
        WmsActualReceiptPositionQueryReqVo command = WmsActualReceiptPositionQueryReqVo.of(entry.getOrgId(),
                BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue(), entry.getEntryId(),
                entry.getBillCode(), entry.getPreparedBy(), products.stream()
                        .map(product -> WmsActualReceiptProductLineReqVo.of(product.getId(), product.getPdId(),
                                product.getSkuPdId())).toList());
        Map<Long, List<WmsActualReceiptPositionRespVo>> positionsByProduct =
                wmsActualReceiptPositionAssembler.queryNetPositions(command);
        products.forEach(product -> {
            List<WmsActualReceiptPositionRespVo> positions = positionsByProduct.get(product.getId());
            if (CollUtil.isEmpty(positions)) {
                product.setFreightSpaceList(new ArrayList<>());
                return;
            }
            product.setFreightSpaceList(positions.stream().map(position -> {
                PmProductionReturnEntryPositionSel sel = new PmProductionReturnEntryPositionSel();
                sel.setOrderId(entry.getEntryId());
                sel.setPdRelatedId(product.getId());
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
                sel.setWarehouseAreaName(position.getWarehouseAreaName());
                sel.setWarehouseShelfName(position.getWarehouseShelfName());
                return sel;
            }).toList());
        });
    }


    /**
     * 详情展示时过滤已禁用仓位的仓位行
     *
     * @param productList 产品
     */
    private void positionFilter(List<PmProductionReturnEntryProduct> productList) {
        //转化为一维列表
        List<PmProductionReturnEntryPositionSel> freightSpaceList = productList.stream()
                .filter(p -> CollUtil.isNotEmpty(p.getFreightSpaceList()))
                .flatMap(p -> p.getFreightSpaceList().stream())
                .toList();
        // 如果没有选仓位就跳过
        if (CollUtil.isEmpty(freightSpaceList)) {
            return;
        }
        //获取所有仓位id
        Set<Long> fIds = freightSpaceList.stream().map(PmProductionReturnEntryPositionSel::getPositionId)
                .filter(positionId -> positionId != null && positionId > 0).collect(Collectors.toSet());

        // positionId=0 是未启用仓位管理时的合法仓库级落位，不查询也不过滤。
        if (CollUtil.isEmpty(fIds)) {
            return;
        }

        //查询仓位
        List<SysWarehousePosition> positions = warehousePositionService.listByIds(fIds);
        if (CollUtil.isEmpty(positions)) {
            // 仓位数据已不存在时清空全部仓位行
            productList.forEach(p -> p.setFreightSpaceList(new ArrayList<>()));
            return;
        }
        //过滤已禁用仓位
        positions = positions.stream().filter(p -> Objects.equals(EnableDisableEnum.DISABLE.getValue(), p.getStatus())).toList();
        if (CollUtil.isEmpty(positions)) {
            return;
        }
        //删除已禁用仓位,保留启用仓位
        Set<Long> disabledIds = positions.stream().map(SysWarehousePosition::getId).collect(Collectors.toSet());
        productList.forEach(p -> {
            List<PmProductionReturnEntryPositionSel> freightSpaces = p.getFreightSpaceList();
            if (CollUtil.isEmpty(freightSpaces)) {
                return;
            }
            p.setFreightSpaceList(freightSpaces.stream()
                    .filter(f -> !disabledIds.contains(f.getPositionId())).toList());
        });
    }


    /**
     * 校验来源单据是否存在执行中或未完成的退料入库单。
     *
     * @param orderId 来源单据 ID
     * @return 校验结果
     */
    public BaseResult<Object> orderCheck(Long orderId) {
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<PmProductionReturnEntry>()
                .eq(PmProductionReturnEntry::getSourceBillId, orderId)
                .ne(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .ne(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .eq(PmProductionReturnEntry::getOrgId, SecurityUtil.getUser().getOrgId()));
        if (count > NumberConstants.INTEGER_ZERO) {
            return BaseResult.ofFail(PmErrorCode.PM_SOURCE_DOCUMENT_IS_IN_EXECUTION_OR_UNFINISHED);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 新增退料入库单
     *
     * @param upsertVo 退料入库单参数
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(PmProductionReturnEntryUpsertVo upsertVo) {
        // 1. 校验来源单据并初始化单据编码、组织与状态字段。
        log.info("新增退料入库单，sourceBillId：{}", upsertVo.getEntry().getSourceBillId());
        PmProductionReturnEntry base = upsertVo.getEntry();
        BaseResult<Object> result = orderCheck(base.getSourceBillId());
        if (!result.isSuccess()) {
            return result;
        }
        List<PmProductionReturnEntryProduct> products = upsertVo.getProducts();
        if (BizCommonCheckUtils.isNewOrder(base.getEntryId())) {
            // 预生成退料入库单 ID：单据编码规则与产品行、溯源信息需在落库前引用新单主键
            base.setEntryId(IdWorker.getId());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        base.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCTION_RETURN_ENTRY_SHEET,
                BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET, base.getEntryId(), base.getBillCode(), user.getOrgId(), user.getTenantId())));
        base.setOrgId(user.getOrgId());
        base.setTenantId(user.getTenantId());
        base.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        // 保存场景兜底未完成状态；新单直接提交场景 submit 已显式设置执行中，此处不得覆盖，
        // 否则完成回写的“执行中→已完成”状态 CAS 恒不命中，单据永久停留未完成（TX-118）
        if (Objects.isNull(base.getBillStatus())) {
            base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        base.setSource(BizOrderSourceEnum.CREATE.getValue());
        base.setBillDate(new Date());

        // 2. 回填来源单据信息（生产任务单/委外订单）。
        if (Objects.isNull(base.getCooperationBy())) {
            base.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        if (BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue().equals(base.getSourceBillType())) {
            BizProductionOrderBase taskSheet = productionOrderBaseService.getProductionOrderById(base.getSourceBillId());
            if (taskSheet == null) {
                return BaseResult.ofFail(WmsErrorCode.ENTRY_RETURN_PRODUCT_NOT_EXIST);
            }
            base.setSourceBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
            base.setSourceBillCode(taskSheet.getOrderCode());
            base.setSourceBillId(taskSheet.getId());
            base.setSourceBillPreparedId(taskSheet.getPreparedBy());
            base.setSourceBillPreparedName(taskSheet.getPreparedName());
        } else if (BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue().equals(base.getSourceBillType())) {
            PmOutsourcingOrder outsourcingOrder = outsourcingOrderService.getById(base.getSourceBillId());
            if (outsourcingOrder == null) {
                return BaseResult.ofFail(WmsErrorCode.ENTRY_RETURN_PRODUCT_NOT_EXIST);
            }
            base.setSourceBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
            base.setSourceBillCode(outsourcingOrder.getBillCode());
            base.setSourceBillId(outsourcingOrder.getOrderId());
            base.setSourceBillPreparedId(outsourcingOrder.getPreparedBy());
            base.setSourceBillPreparedName(outsourcingOrder.getPreparedName());
        }

        // 3. 保存产品行、溯源与备注信息并落库主表。
        // 保存退料入库单关联产品&更新入库产品库存信息
        returnEntryProductService.saveEntryProductAndFreightSpaces(products, base.getEntryId(), base);
        orderTraceService.insert(BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET, base.getEntryId(), base.getBillCode(), base.getSourceBillId());
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(base.getEntryId(), base.getBillCode(), upsertVo.getWmsOrderRemark());
        log.info("新增退料入库单完成，entryId：{}，billCode：{}", base.getEntryId(), base.getBillCode());
        return BaseResult.ofSuccess(baseMapper.insert(base));
    }


    /**
     * 编辑退料入库单
     *
     * @param id       退料入库单ID
     * @param upsertVo 退料入库单参数
     * @return 编辑结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmProductionReturnEntry.class, ids = "#upsertVo.entry.entryId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmProductionReturnEntry.class, ids = "#upsertVo.entry.entryId")
    public BaseResult<Object> edit(Long id, PmProductionReturnEntryUpsertVo upsertVo) {
        log.info("编辑退料入库单，entryId：{}", id);
        // 1. 校验单据存在与流程可编辑状态，驳回流程重置为未提交。
        PmProductionReturnEntry entryBase = baseMapper.selectById(id);
        if (Objects.isNull(entryBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        PmProductionReturnEntry base = upsertVo.getEntry();
        Long entryId = base.getEntryId();
        List<PmProductionReturnEntryProduct> products = upsertVo.getProducts();

        //将审核驳回的流程改为未提交
        if (Objects.equals(processOperation.getFlowStateMap(CollUtil.toList(entryId)).get(entryId), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(entryId);
        }
        //校验是否可修改
        BaseResult<Object> checkProcessResult = processOperation.checkProcessStatusIsCanBeEdit(entryId);
        if (!checkProcessResult.isSuccess()) {
            return checkProcessResult;
        }

        if (Objects.equals(BizOrderStatusEnum.EXECUTE.getValue(), entryBase.getBillStatus())
                && Objects.equals(base.getFlowState(), PcsFlowStateEnum.NONE_COMMIT.getCode())) {
            base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        // 2. 更新主表并重建产品行，空产品列表也进入重建流程清理旧明细。
        if (Objects.isNull(base.getCooperationBy())) {
            base.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        BeanUtil.copyProperties(base, entryBase);
        baseMapper.updateById(entryBase);
        // 空产品列表也必须进入重建流程，确保用户删除全部产品时旧明细和落位被清理。
        returnEntryProductService.editProducts(products == null ? new ArrayList<>() : products, entryId, entryBase);
        log.info("编辑退料入库单完成，entryId：{}", id);
        return BaseResult.ofSuccess();
    }


    /**
     * 删除退料入库单
     *
     * @param idList 退料入库单ID列表
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        log.info("删除退料入库单，entryIds：{}", idList);
        List<PmProductionReturnEntry> entryBases = listByIds(idList);
        if (entryBases.stream().anyMatch(base -> !Objects.equals(base.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue()))) {
            return BaseResult.ofFail(PmErrorCode.THERE_ARE_DOCUMENTS_THAT_ARE_NOT_ALLOWED_TO_BE_DELETED);
        }
        if (entryBases.stream().anyMatch(f -> Boolean.TRUE.equals(f.getOrderFreezeStatus()))) {
            throw new ServiceException(OrderCancelErrorCode.EXIST_CANCEL_FREEZING);
        }
        //删除溯源记录
        orderTraceService.delete(idList);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(idList, BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue());
        log.info("删除退料入库单完成，count：{}", idList.size());
        return BaseResult.ofSuccess(removeByIds(idList));
    }


    /**
     * 提交退料入库单
     *
     * @param upsertVo 退料入库单参数
     * @return 提交结果
     */
    @CancelOrderOperateCheck(objClass = PmProductionReturnEntry.class, ids = "#upsertVo.entry.entryId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmProductionReturnEntry.class, ids = "#upsertVo.entry.entryId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(PmProductionReturnEntryUpsertVo upsertVo) {
        log.info("production return entry submit... params：{}", upsertVo);
        PmProductionReturnEntry entryBase = upsertVo.getEntry();
        // 1. 校验仓库是否盘点中与产品行合法性，并获取提交分布式锁。
        // 校验当前是否有盘点单正在盘点,如果有则不允许提交
        RecordTimeUtil.task("production return entry submit task..");
        RecordTimeUtil.start("production return entry check warehouse..");
        // 全盘判断该仓库是否已结束盘点
        takeStockBillService.checkWarehouse(entryBase.getWarehouseId());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("production return entry check product...");
        List<PmProductionReturnEntryProduct> products = upsertVo.getProducts();
        checkProduct(products, entryBase.getWarehouseId());
        RecordTimeUtil.stop();
        String lockKey = RedisDataKeyEnum.PM_RETURN_ENTRY_IS_OPERATING.getRealKey(entryBase.getTenantId(), entryBase.getOrgId(), entryBase.getEntryId());
        // 尝试获取分布式锁
        if (Boolean.FALSE.equals(RedisUtil.strSetIfAbsent(lockKey, "1", RedisDataKeyEnum.PM_RETURN_ENTRY_IS_OPERATING.getExpire()))) {
            //键不存在：设置键值对,并返回 true 表示设置成功。
            //键已存在：不进行任何操作,并返回 false 表示设置失败
            return BaseResult.ofFail(WmsErrorCode.PM_RETURN_ENTRY_IS_BEING_OPERATED);
        }

        // 2. 新单直接新增落库，旧单校验后更新为执行中。
        try {
            if (BizCommonCheckUtils.isNewOrder(entryBase.getEntryId())) {
                log.info("production return entry direction submit...");
                // 预生成退料入库单 ID：直接提交场景下单据编码与产品行需在落库前引用新单主键
                entryBase.setEntryId(IdWorker.getId());
                entryBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
                BaseResult<Object> addResult = insert(upsertVo);
                if (!addResult.isSuccess()) {
                    return addResult;
                }
            } else {
                PmProductionReturnEntry base = baseMapper.selectById(entryBase.getEntryId());
                //校验已删除数据
                BaseResult<Object> result = checkSubmitEntry(base);
                if (!result.isSuccess()) {
                    return result;
                }
                entryBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
                BeanUtil.copyProperties(entryBase, base);
                baseMapper.updateById(base);
            }
            // 3. 重建产品行并提交审核流程。
            RecordTimeUtil.start("production return entry product update product...");
            PmProductionReturnEntry persisted = getById(entryBase.getEntryId());
            returnEntryProductService.editProducts(products, entryBase.getEntryId(), persisted);
            RecordTimeUtil.stop();
            RecordTimeUtil.start("production return entry submit process...");
            // 提交审核
            processOperation
                    // 创建流程参数 流程ID, 单据ID, 单据编码, 单据类型, 单据数据
                    .createProcess(getPcsSubmitParam(entryBase))
                    // 内置触发器 - 通过, 多个触发器add多次
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::entryApprovedBusiness)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                    .setStateColumn(PmProductionReturnEntry::getFlowState)
                    // 启动流程
                    .start();
            RecordTimeUtil.stop();
            RecordTimeUtil.printAndClear();
            return BaseResult.ofSuccess();
        } finally {
            // 释放分布式锁
            RedisUtil.delete(lockKey);
        }
    }

    /**
     * 查询退料可选的原实际出库批次列表。
     *
     * @param request 查询参数
     * @return 可退批次列表
     */
    public BaseResult<List<PmProductionReturnableBatchRespVo>> returnableBatchList(
            PmProductionReturnableBatchReqVo request) {
        return returnableBatchService.list(request);
    }

    /**
     * 审批通过业务：锁来源物料行并复核批次快照后登记确认入库 Saga。
     *
     * @param formId 退料入库单 ID
     * @return 流程事件结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmProductionReturnEntry.class, ids = "#formId", statusColumn = "bill_status")
    public PcsBizEventResult entryApprovedBusiness(Long formId) {
        log.info("production return entryApprovedBusiness formId：{}", formId);
        // 1. 校验单据并过滤可退料产品行。
        PmProductionReturnEntry base = getById(formId);
        if (Objects.isNull(base)) {
            throw new ServiceException(WmsErrorCode.ENTRY_RETURN_PRODUCT_NOT_EXIST);
        }
        RecordTimeUtil.task("production return entry approved business...");
        List<PmProductionReturnEntryProduct> oldProducts = returnEntryProductService.getEntryProductList(formId);
        List<PmProductionReturnEntryProduct> products = filterEntryProducts(oldProducts);
        if (CollUtil.isEmpty(products)) {
            // 无可退料产品行时保持原同步语义：抛错回滚整个审核事务
            throw new ServiceException(PmErrorCode.RETURN_ENTRY_PRODUCTS_EMPTY);
        }
        // 2. 锁定来源物料行并复核可退批次快照。
        returnEntryMaterialService.lockSourceMaterialRows(base, products);
        returnableBatchService.refreshAndValidate(base, products);
        // 3. 预生成 WMS 操作号并登记确认入库 Saga。
        String operationId = returnEntryRemoteStateService.prepareInboundOperation(formId);
        base.setWmsInboundOperationId(operationId);
        // 入库日期为日期粒度时补齐时分秒并回写，库存生效时间不再落在零点
        stampReturnEntryEffectiveTime(base);
        WarehouseOperationReqDto<InboundReceiptConfirmReqDto> request =
                returnEntryRemoteService.prepareConfirm(base, products);
        // 审核事务内登记确认 Saga（确认入库 -> ERP 完成回写），提交后再派发 WMS；
        // WMS 失败不再阻断审核事务，由 Saga 按原操作号重试或转人工修复。
        entryInboundSagaService.registerPreparedConfirm(WmsActionTypeEnum.INBOUND, request,
                BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue(), base.getEntryId(), base.getBillCode(),
                ProductionReturnEntryCompletionSagaHandler.HANDLER_KEY, JSON.toJSONString(returnSagaContext(base)));

        // 来源物料累计退料量只在完成回写（completeReturnEntryAfterConfirm -> adjust）累计一次；
        // 此处不得提前累计（TX-119：release 合并把提交侧回写带回后与完成回写双重累计，
        // 且撤回提交不回退，会导致重复累计与虚增），可退量校验走退料单批次明细，不依赖物料行退料字段。
        RecordTimeUtil.printAndClear();
        log.info("production return entryApprovedBusiness finished，formId：{}，operationId：{}", formId, operationId);
        return PcsBizEventResult.success();
    }

    /**
     * 退料入库单入库日期补齐时分秒并回写：零点入库日期按“业务日期当天 + 当前时分秒”
     * 回写单据，本次与后续重复组装报文读取同一落库值，库存生效时间不落在零点。
     *
     * @param base 退料入库单
     */
    private void stampReturnEntryEffectiveTime(PmProductionReturnEntry base) {
        Date stamped = WmsEntryRemoteService.ensureTimeOfDay(base.getEntryDate());
        if (stamped == base.getEntryDate()) {
            return;
        }
        base.setEntryDate(stamped);
        update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                .eq(PmProductionReturnEntry::getEntryId, base.getEntryId())
                .set(PmProductionReturnEntry::getEntryDate, stamped));
    }

    /**
     * 确认入库成功后的 ERP 完成链路：回执一致性校验、退料成本结转、产品成本回写、
     * 来源物料累计退料量回填、入库单状态 CAS 推进和远程状态标记。
     *
     * <p>由退料入库完成 Saga 步骤调用，全部数据从库内重读，重试幂等。</p>
     *
     * @param entryId 入库单 ID
     * @param resultData 确认回执还原对象
     */
    @Transactional(rollbackFor = Exception.class)
    public void completeReturnEntryAfterConfirm(Long entryId, Object resultData) {
        PmProductionReturnEntry base = getById(entryId);
        if (Objects.isNull(base)) {
            throw new ServiceException(WmsErrorCode.ENTRY_RETURN_PRODUCT_NOT_EXIST);
        }
        if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            log.info("退料入库已完成，完成步骤幂等跳过，entryId={}", entryId);
            return;
        }
        // 1. 重读单据与产品行，校验确认回执与操作号一致。
        List<PmProductionReturnEntryProduct> oldProducts = returnEntryProductService.getEntryProductList(entryId);
        List<PmProductionReturnEntryProduct> products = filterEntryProducts(oldProducts);
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(PmErrorCode.RETURN_ENTRY_PRODUCTS_EMPTY);
        }
        InboundReceiptConfirmRespDto response = returnEntryRemoteService.toConfirmResult(resultData);
        returnEntryRemoteService.validateConfirmResponse(base.getWmsInboundOperationId(), response, products);
        // 2. 成本结转、产品成本回写、来源物料回填与状态 CAS 推进。
        try {
            returnCostIntegrationService.settle(base, products);
            if (!returnEntryProductService.updateBatchById(products)) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            returnEntryMaterialService.adjust(base, products, BigDecimal.ONE);
            // 状态 CAS：执行中 -> 已完成，并按流程配置恢复稳定审核状态（启用审批为已通过，
            // 未启用审批为无审批），避免完成后审核状态停留在审批中；被并发作废时条件更新失败进入人工修复
            boolean completed = update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                    .set(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                    .set(PmProductionReturnEntry::getFlowState, BizCommonCheckUtils.stableApprovalStatus(base.getInstanceId()))
                    .eq(PmProductionReturnEntry::getEntryId, entryId)
                    .eq(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue()));
            if (!completed) {
                // CAS 不命中说明单据状态已被并发改变（如作废/关闭），与成本结转数据无关，
                // 使用专属错误码避免误导向成本排障（TX-118）
                throw new ServiceException(WmsErrorCode.RETURN_ENTRY_STATUS_CHANGED_ON_COMPLETION);
            }
            returnEntryRemoteStateService.clearFailureAndMarkSuccess(entryId);
        } catch (RuntimeException exception) {
            returnEntryRemoteStateService.recordFailure(entryId, exception);
            throw exception;
        }
        log.info("退料入库完成回写结束，entryId：{}", entryId);
    }

    /**
     * 冲销入库与门禁提交成功后的 ERP 冲销收尾：退料冲销成本结转、清除本地操作保护
     * 记录并标记远程状态成功。
     *
     * <p>由退料冲销收尾 Saga 步骤调用；作废事务已先行回退来源物料累计退料量并作废单据。</p>
     *
     * @param entryId 入库单 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void finishReturnReverse(Long entryId) {
        log.info("退料入库冲销收尾开始，entryId：{}", entryId);
        PmProductionReturnEntry base = getById(entryId);
        if (Objects.isNull(base)) {
            throw new ServiceException(WmsErrorCode.ENTRY_RETURN_PRODUCT_NOT_EXIST);
        }
        if (base.getWmsReverseOperationId() == null || base.getWmsReverseOperationId().isBlank()) {
            throw new ServiceException(PmErrorCode.RETURN_ENTRY_REVERSE_OPERATION_ID_MISSING);
        }
        List<PmProductionReturnEntryProduct> products = returnEntryProductService.getEntryProductList(entryId);
        try {
            returnCostIntegrationService.settleReverse(base, products, base.getWmsReverseOperationId());
            returnEntryRemoteStateService.clearGuardOperation(entryId);
            returnEntryRemoteStateService.clearFailureAndMarkSuccess(entryId);
        } catch (RuntimeException exception) {
            returnEntryRemoteStateService.recordFailure(entryId, exception);
            throw exception;
        }
        log.info("退料入库冲销收尾完成，entryId：{}", entryId);
    }

    /**
     * 筛出本次实际退料的产品行。
     */
    private List<PmProductionReturnEntryProduct> filterEntryProducts(List<PmProductionReturnEntryProduct> oldProducts) {
        return oldProducts.stream().filter(p -> Objects.nonNull(p.getEntryCount())
                && p.getEntryCount().compareTo(BigDecimal.ZERO) > 0).toList();
    }

    /**
     * 组装退料入库单 Saga 冻结上下文。
     */
    private EntrySagaContext returnSagaContext(PmProductionReturnEntry base) {
        EntrySagaContext context = new EntrySagaContext();
        context.setEntryId(base.getEntryId());
        context.setBillCode(base.getBillCode());
        context.setTenantId(base.getTenantId());
        context.setOrgId(base.getOrgId());
        context.setEntryBillType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue());
        context.setSourceBillType(base.getSourceBillType());
        return context;
    }

    /**
     * 取消提交
     *
     * @param id 主键
     * @return 结果
     */
    @CancelOrderOperateCheck(objClass = PmProductionReturnEntry.class, ids = "#id", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmProductionReturnEntry.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> countermandSubmit(Long id) {
        log.info("退料入库单取消提交，entryId：{}", id);
        PmProductionReturnEntry base = getById(id);
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_RETURN_PRODUCT_NOT_EXIST);
        }
        BaseResult<Object> cancel = processOperation.cancel(id);
        if (cancel.isSuccess()) {
            update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                    .set(PmProductionReturnEntry::getBillStatus,
                            BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(PmProductionReturnEntry::getFlowState,
                            PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .eq(PmProductionReturnEntry::getEntryId, id));
        }
        log.info("退料入库单取消提交完成，entryId：{}，success：{}", id, cancel.isSuccess());
        return cancel;
    }


    /**
     * 修改单据审核状态位审核驳回
     *
     * @param orderId 单据id
     * @return 任务执行是否成功
     */
    @CancelOrderOperateCheck(objClass = PmProductionReturnEntry.class, ids = "#orderId", statusColumn = "bill_status")
    public PcsBizEventResult reject(Long orderId) {
        log.info("Modify the document status bit reject, orderId:{}", orderId);
        update(new LambdaUpdateWrapper<PmProductionReturnEntry>()
                .set(PmProductionReturnEntry::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(PmProductionReturnEntry::getEntryId, orderId));
        return PcsBizEventResult.success();
    }


    private void checkProduct(List<PmProductionReturnEntryProduct> products, Long warehouseId) {
        log.info("production return entry submit checkProduct,products:{}", products);
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.ENTRY_RETURN_PRODUCT_NOT_EMPTY);
        }
        if (products.stream().map(PmProductionReturnEntryProduct::getEntryCount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(WmsErrorCode.ENTER_INVENTORY_TOTAL_COUNT_ZERO_ERROR);
        }
        SysWarehouse warehouse = warehouseService.getById(warehouseId);
        if (Objects.isNull(warehouse) || Objects.equals(EnableDisableEnum.DISABLE.getValue(),
                warehouse.getWarehouseStatus())) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
        }
        if (Objects.equals(EnableDisableEnum.ENABLE.getValue(),
                warehouse.getPositionManagement()) && products.stream().anyMatch(p ->
                Objects.nonNull(p.getEntryCount())
                        && p.getEntryCount().compareTo(BigDecimal.ZERO) > 0
                        && CollUtil.isEmpty(p.getFreightSpaceList()))) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
        }
        products.forEach(p -> {
            List<PmProductionReturnEntryPositionSel> freightSpaceList = p.getFreightSpaceList();
            if (CollUtil.isNotEmpty(freightSpaceList)) {
                BigDecimal count = freightSpaceList.stream().map(PmProductionReturnEntryPositionSel::getCount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                if (Objects.nonNull(p.getEntryCount()) && p.getEntryCount().compareTo(count) != 0) {
                    throw new ServiceException(WmsErrorCode.PD_SELECT_POS_TOTAL_COUNT_ERROR, p.getPdCode());
                }
            }
        });

    }


    private BaseResult<Object> checkSubmitEntry(PmProductionReturnEntry base) {
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_RETURN_PRODUCT_NOT_EXIST);
        }
        if (Boolean.TRUE.equals(base.getOrderFreezeStatus())) {
            throw new ServiceException(OrderCancelErrorCode.CANCEL_FREEZING);
        }
        if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_DOCUMENTS_CANNOT_BE_SUBMITTED);
        }
        if (Objects.equals(base.getFlowState(), PcsFlowStateEnum.AGREED.getCode())
                || Objects.equals(base.getFlowState(), PcsFlowStateEnum.EMPTY.getCode())
                || Objects.equals(base.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(PmErrorCode.DOCUMENTS_PENDING_REVIEW_OR_ALREADY_REVIEWED_CANNOT_BE_SUBMITTED);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 批量修改退料入库单协作人
     *
     * @param reqVo 批量修改退料入库单协作人参数
     * @return 批量修改结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateBatchCoordinator(PmProductionReturnEntryBatchEditReqVo reqVo) {
        // 1. 校验协作人并按勾选或筛选结果收敛目标单据范围。
        if (Objects.isNull(reqVo.getCooperationBy())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.PLEASE_SELECT_COLLABORATOR);
        }
        log.info("批量修改退料入库单协作人，cooperationBy：{}", reqVo.getCooperationBy());
        List<Long> orderIds = reqVo.getOrderIds();
        LambdaUpdateWrapper<PmProductionReturnEntry> wrapper = new LambdaUpdateWrapper<>();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(orderIds)) {
                return BaseResult.ofFail(PmErrorCode.PLEASE_SELECT_THE_MATERIAL_RETURN_RECEIPT);
            }
            wrapper.in(PmProductionReturnEntry::getEntryId, orderIds);
        } else {
            PmProductionReturnEntryReqVo pageReqVo = reqVo.getReqVo();
            pageReqVo.setPageNum(NumberConstants.ONE);
            pageReqVo.setPageSize(Integer.MAX_VALUE);
            Page<PmProductionReturnEntryVo> data = getPage(pageReqVo).getData();
            List<PmProductionReturnEntryVo> records = data.getRecords();
            if (CollUtil.isEmpty(records)) {
                return BaseResult.ofFail(PmErrorCode.CORRESPONDING_MATERIAL_RETURN_RECEIPT_WAS_NOT_FOUND);
            }
            wrapper.in(PmProductionReturnEntry::getEntryId,
                    records.stream().map(PmProductionReturnEntryVo::getEntryId).toList());
        }
        // 2. 批量更新协作人与审计字段。
        SecurityUserInfo user = SecurityUtil.getUser();
        wrapper.set(PmProductionReturnEntry::getCooperationBy, reqVo.getCooperationBy());
        wrapper.set(PmProductionReturnEntry::getUpdateTime, new Date());
        wrapper.set(PmProductionReturnEntry::getUpdateBy, user.getUserId());
        wrapper.eq(PmProductionReturnEntry::getOrgId, user.getOrgId());
        boolean updated = update(wrapper);
        log.info("批量修改退料入库单协作人完成，updated：{}", updated);
        return BaseResult.ofSuccess(updated);
    }


    /**
     * 获取提交流程参数
     *
     * @param entryBase 入库单
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(PmProductionReturnEntry entryBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(entryBase.getInstanceId());
        p.setFormId(entryBase.getEntryId());
        p.setFormCode(entryBase.getBillCode());
        p.setPreparedBy(entryBase.getPreparedBy());
        p.setPreparedName(entryBase.getPreparedName());
        p.setBillDate(entryBase.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue());
        p.setBizFormData(entryBase);
        return p;
    }

}
