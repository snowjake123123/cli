package com.huake.erp.pm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizProductionOrderProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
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
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.pm.dao.PmProductionEntryMapper;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryPositionSel;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.vo.req.PmProductionEntryBatchEditReqVo;
import com.huake.erp.pm.vo.req.PmProductionEntryReqVo;
import com.huake.erp.pm.vo.req.PmProductionEntryUpsertVo;
import com.huake.erp.pm.vo.resp.PmProductionEntryDetailRespVo;
import com.huake.erp.pm.vo.resp.PmProductionEntryPageRespVo;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoInventoryService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.SysWarehousePositionService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionStatusEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionAssembler;
import com.huake.erp.wms.service.WmsBatchSwitchService;
import com.huake.erp.wms.service.WmsInQualityInspectionService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsTakeStockBillService;
import com.huake.erp.wms.util.WmsBatchDimensionValidator;
import com.huake.erp.wms.util.WmsInboundBatchDisplayUtil;
import com.huake.erp.wms.vo.req.WmsActualReceiptPositionQueryReqVo;
import com.huake.erp.wms.vo.req.WmsActualReceiptProductLineReqVo;
import com.huake.erp.wms.vo.req.WmsInQualityInspectionGenerateVo;
import com.huake.erp.wms.vo.req.WmsInspectionEntryVo;
import com.huake.erp.wms.vo.req.WmsOrderProductSelVo;
import com.huake.erp.wms.vo.req.WmsTransferOrderVo;
import com.huake.erp.wms.vo.resp.WmsActualReceiptPositionRespVo;
import com.huake.erp.wms.vo.resp.trace.WmsEntryTraceProductVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 生产入库单基础信息表(PmProductionEntry)表服务实现类
 *
 * @author kimi
 * @since 2025-07-10
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.PRODUCTION_ENTRY_SHEET, dataCode = "productionEntry")
public class PmProductionEntryService extends ServiceImpl<PmProductionEntryMapper, PmProductionEntry>
        implements IService<PmProductionEntry> {

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;
    @Resource
    private BizProductionOrderBaseMapper productionOrderBaseMapper;
    @Resource
    private BizProductionOrderProductService productionOrderProductService;

    @Resource
    private PmAutoProductionEntryService pmAutoProductionEntryService;
    @Resource
    private WmsTakeStockBillService takeStockBillService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private BizProductionOrderBaseService bizProductionOrderBaseService;
    @Resource
    private PmProductionEntryProductService productService;
    @Resource
    private PmProductionEntryPositionSelService productPositionSelService;
    @Resource
    private PdInfoInventoryService pdInfoInventoryService;
    @Resource
    private WmsInQualityInspectionService inQualityInspectionService;
    @Resource
    private SysWarehousePositionService warehousePositionService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsActualReceiptPositionAssembler wmsActualReceiptPositionAssembler;
    @Resource
    private WmsBatchSwitchService wmsBatchSwitchService;

    private static void setData(PmProductionEntryReqVo reqVo, SecurityUserInfo user) {
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(reqVo.getCreateTimeEnd())) {
            reqVo.setCreateTimeEnd(DateUtil.endOfDay(reqVo.getCreateTimeEnd()));
        }
    }

    /**
     * 通过ID查询单条数据
     *
     * @return 实例对象
     */
    public BaseResult<PmProductionEntryDetailRespVo> getInfo(Long id) {
        PmProductionEntryDetailRespVo info = new PmProductionEntryDetailRespVo();
        PmProductionEntry byId = getById(id);
        if (Objects.isNull(byId)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        setCreateName(byId);

        List<PmProductionEntryProduct> productList = productService.getPdList(id);
        if (CollUtil.isNotEmpty(productList)
                && Objects.equals(byId.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            applyWmsActualPositions(byId, productList);
        } else {
            Integer status = byId.getFlowState();
            if (CollUtil.isNotEmpty(productList)
                    && (Objects.equals(PcsFlowStateEnum.REJECTED.getCode(), status)
                    || Objects.equals(PcsFlowStateEnum.NONE_COMMIT.getCode(), status))) {
                SysWarehouse warehouse = warehouseService.getById(byId.getWarehouseId());
                if (Objects.isNull(warehouse) || Objects.equals(warehouse.getWarehouseStatus(),
                        EnableDisableEnum.DISABLE.getValue())) {
                    byId.setWarehouseId(null);
                    byId.setWarehouseName(null);
                    productList.forEach(p -> p.setPositionSelList(CollUtil.newArrayList()));
                } else {
                    positionFilter(productList);
                }
            }
        }
        boolean batchEnabled = wmsBatchSwitchService.enabled();
        if (!batchEnabled) {
            productList.forEach(product -> {
                product.setSystemBatchNo(null);
                product.setPositionSelList(
                        WmsInboundBatchDisplayUtil.mergeProductionPositions(product.getPositionSelList()));
            });
        }
        info.setEntry(byId);
        info.setProducts(productList);
        return BaseResult.ofSuccess(info);
    }

    private void setCreateName(PmProductionEntry byId) {
        Locale locale = UserLocaleContextHolder.getLocale();
        if (Objects.nonNull(byId.getCreateBy())) {
            if (Objects.equals(byId.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                byId.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            } else {
                SysUser sysUser = userQueryService.getUserById(byId.getCreateBy());
                if (Objects.nonNull(sysUser)) {
                    byId.setCreateName(sysUser.getRealName());
                }
            }
        }
        if (Objects.equals(byId.getPreparedBy(), CommonConstants.SYSTEM_BY)) {
            byId.setPreparedName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale));
        }
        if (Objects.nonNull(byId.getCooperationBy())) {
            if (Objects.equals(byId.getCooperationBy(), NumberConstants.LONG_ZERO)) {
                byId.setCooperationName("");
            } else {
                SysUser sysUser = userQueryService.getUserById(byId.getCooperationBy());
                if (Objects.nonNull(sysUser)) {
                    byId.setCooperationName(sysUser.getRealName());
                }
            }
        }
        byId.setEntryTypeName(i18nConverter.convertConstant(WmsEntryTypeEnum.getI18nKeyByType(byId.getEntryType()), locale));
        byId.setSourceBillTypeName(i18nConverter.convertConstant(byId.getSourceBillType(), locale));
    }

    /**
     * 分页查询
     *
     * @return 查询结果
     */

    public BaseResult<Page<PmProductionEntryPageRespVo>> getWmsProductionEntryByList(PmProductionEntryReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<PmProductionEntryPageRespVo> page = baseMapper.getWmsProductionEntryList(reqVo,
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        if (CollUtil.isNotEmpty(page.getRecords())) {
            Locale locale = UserLocaleContextHolder.getLocale();
            String systemPreparo = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
            String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale);
            page.getRecords().forEach(r -> {
                r.setEntryTypeName(i18nConverter.convertConstant(WmsEntryTypeEnum.getI18nKeyByType(r.getEntryType()), locale));
                r.setSourceBillTypeName(i18nConverter.convertConstant(r.getSourceBillType(), locale));
                if (Objects.equals(r.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                    r.setCreateName(systemCreator);
                }
                if (Objects.equals(r.getPreparedBy(), CommonConstants.SYSTEM_BY)) {
                    r.setPreparedName(systemPreparo);
                }
            });
        }
        return BaseResult.ofSuccess(page);
    }

    /**
     * 修改数据
     *
     * @param id       主键
     * @param upsertVo 修改入参
     * @return 实例对象
     */

    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmProductionEntry.class, ids = "#upsertVo.entry.entryId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmProductionEntry.class, ids = "#upsertVo.entry.entryId")
    public BaseResult<Object> edit(Long id, PmProductionEntryUpsertVo upsertVo) {
        saleQuantityGate.holdEntries(BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(), List.of(upsertVo.getEntry().getEntryId()));

        PmProductionEntry base = upsertVo.getEntry();
        PmProductionEntry entryBase = baseMapper.selectById(base.getEntryId());
        if (Objects.isNull(entryBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        List<PmProductionEntryProduct> products = upsertVo.getProducts();
        Integer dbInspectionStatus = entryBase.getInspectionStatus();
        //将审核驳回的流程改为未提交
        if (Objects.equals(processOperation.getFlowStateMap(CollUtil.toList(base.getEntryId())).get(base.getEntryId()),
                PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(base.getEntryId());
        }
        //校验是否可修改
        BaseResult<Object> checkProcessResult = processOperation
                .checkProcessStatusIsCanBeEdit(base.getEntryId());
        if (!checkProcessResult.isSuccess()) {
            return checkProcessResult;
        }

        if (Objects.equals(BizOrderStatusEnum.EXECUTE.getValue(), entryBase.getBillStatus())
                && Objects.equals(base.getFlowState(), PcsFlowStateEnum.NONE_COMMIT.getCode())) {
            base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        BeanUtil.copyProperties(base, entryBase);
        // 生产入库固定关联生产任务单，避免请求漏传或覆盖源单类型。
        entryBase.setSourceBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        // 保留已送检状态，兼容质检开关调整与既有换货重检
        entryBase.setInspectionStatus(resolveSaveInspectionStatus(dbInspectionStatus, base));
        if (Objects.isNull(entryBase.getCooperationBy())) {
            entryBase.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        // 检验状态变化时回滚本次操作，避免覆盖新状态或重复生成检验单
        if (!update(entryBase, new LambdaUpdateWrapper<PmProductionEntry>()
                .eq(PmProductionEntry::getEntryId, entryBase.getEntryId())
                .eq(dbInspectionStatus != null, PmProductionEntry::getInspectionStatus, dbInspectionStatus)
                .isNull(dbInspectionStatus == null, PmProductionEntry::getInspectionStatus))) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        if (CollUtil.isNotEmpty(products)) {
            // 保存即校验数量与仓位（与提交同口径），校验失败不得保存
            // 质检拆分单（次品/赠品）已不继承父实收批次（TX-097 下线），仓位系统批次由 WMS 收货时新建
            checkProduct(products, base.getWarehouseId());
            productService.editProducts(products, base.getEntryId());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 通过主键删除数据
     *
     * @param idList 主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmProductionEntry.class, ids = "#idList  ", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmProductionEntry.class, ids = "#idList")
    public BaseResult<Boolean> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<PmProductionEntry> entryBases = listByIds(idList);
        //
        if (entryBases.stream().anyMatch(base -> !Objects.equals(base.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue()))) {
            return BaseResult.ofFail(WmsErrorCode.THERE_ARE_ONGOING_BUSINESS_INBOUND_DOCUMENTS);
        }
        if (entryBases.stream().anyMatch(base ->
                Objects.equals(base.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        && Objects.equals(base.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType())
                        && !Objects.equals(base.getInspectionStatus(), WmsInspectionStatusEnum.NO_INSPECTION.getValue())
                        && !Objects.equals(base.getInspectionStatus(), WmsInspectionStatusEnum.EMPTY.getValue())
                        && Objects.nonNull(base.getInspectionStatus()))) {
            return BaseResult.ofFail(PmErrorCode.THERE_ARE_DOCUMENTS_THAT_HAVE_BEEN_SUBMITTED_FOR_INSPECTION_OR_HAVE_BEEN_INSPECTED);
        }
        if (entryBases.stream().anyMatch(f -> Boolean.TRUE.equals(f.getOrderFreezeStatus()))) {
            throw new ServiceException(OrderCancelErrorCode.EXIST_CANCEL_FREEZING);
        }
        //删除溯源记录
        orderTraceService.delete(idList);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(idList, BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue());
        return BaseResult.ofSuccess(removeByIds(idList));
    }

    public Page<BizProductionOrderBase> selectOrder(PageVO pageVO) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        LambdaQueryWrapper<BizProductionOrderBase> queryWrapper = new LambdaQueryWrapper<BizProductionOrderBase>()
                .eq(BizProductionOrderBase::getOrgId, user.getOrgId())
                .eq(BizProductionOrderBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue())
                .in(BizProductionOrderBase::getFlowStatus,
                        CollUtil.toList(PcsFlowStateEnum.AGREED.getCode(),
                                PcsFlowStateEnum.EMPTY.getCode()))
                .in(BizProductionOrderBase::getOrderStatus,
                        CollUtil.toList(BizOrderStatusEnum.CLOSED.getValue(),
                                BizOrderStatusEnum.EXECUTE.getValue(),
                                BizOrderStatusEnum.COMPLETED.getValue()));
        if (CharSequenceUtil.isNotBlank(pageVO.getKeyword())) {
            queryWrapper.like(BizProductionOrderBase::getOrderCode, pageVO.getKeyword())
                    .like(BizProductionOrderBase::getSaleCode, pageVO.getKeyword())
                    .like(BizProductionOrderBase::getPreparedName, pageVO.getKeyword())
                    .like(BizProductionOrderBase::getSaleCreateName, pageVO.getKeyword());
        }
        return bizProductionOrderBaseService.page(new Page<>(pageVO.getPageNum(), pageVO.getPageSize()),
                queryWrapper);
    }

    public Page<PmProductionEntryProduct> selectPd(WmsOrderProductSelVo selVo) {
        Page<PmProductionEntryProduct> productPage = baseMapper.selectPd(selVo,
                new Page<>(selVo.getPageNum(), selVo.getPageSize()));
        if (Objects.isNull(selVo.getSourceOrderId())) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        BizProductionOrderBase bizProductionOrderBase = productionOrderBaseMapper.selectById(selVo.getSourceOrderId());
        if (Objects.isNull(bizProductionOrderBase)) {
            return null;
        }
        List<PmProductionEntryProduct> records = productPage.getRecords();
        productService.setCategoryName(records);
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, PmProductionEntryProduct::getPdId, "pdMainPath");
        if (Objects.isNull(bizProductionOrderBase.getSaleId()) || Objects.isNull(bizProductionOrderBase.getSourceOrderId())) {
            return productPage;
        }
        // 按各张供货计划单计算可补占的库存数量；同一销售拆成多张计划时，
        // 不能把其他计划的已入库量扣到本计划，否则会误算无需补占。
        Map<Long, BigDecimal> supplyPdMap = buildSupplyPlanPdMap(bizProductionOrderBase.getSourceOrderId());
        Map<Long, BigDecimal> entryInCountMap = buildSupplyPlanEntryInCountMap(
                bizProductionOrderBase.getSourceOrderId(), supplyPdMap.keySet());
        records.forEach(product -> {
            if (supplyPdMap.containsKey(product.getSkuPdId())) {
                // 本次需冻结数量=需冻结总数量-已入库数量（已冻结）
                BigDecimal needFreezeNum = supplyPdMap.get(product.getSkuPdId())
                        .subtract(entryInCountMap.getOrDefault(product.getSkuPdId(), BigDecimal.ZERO));
                if (needFreezeNum.compareTo(BigDecimal.ZERO) < 0) {
                    needFreezeNum = BigDecimal.ZERO;
                }
                product.setNeedFreezeNum(needFreezeNum);
            }
        });
        productPage.setRecords(records);
        return productPage;
    }

    /**
     * 按供货计划归集生产备货预算，避免混入采购、委外及库存备货。
     *
     * @param supplyPlanId 供货计划单 ID
     * @return 各 SKU 标品与赠品的生产备货总量
     */
    private Map<Long, BigDecimal> buildSupplyPlanPdMap(Long supplyPlanId) {
        Map<Long, BigDecimal> supplyPdMap = MapUtil.newHashMap();
        if (Objects.isNull(supplyPlanId)) {
            return supplyPdMap;
        }
        List<BizSupplyPlanProduct> supplyPlanProducts = supplyPlanProductService.listBySupplyPlanId(supplyPlanId);
        if (CollUtil.isNotEmpty(supplyPlanProducts)) {
            supplyPlanProducts.stream().flatMap(p -> p.getSkuList().stream()).forEach(p -> {
                // 仅统计生产备货，同一 SKU 多行的标品和赠品预算累加。
                if (!BizPdStockUpEnum.productionStockUp().contains(p.getStockUp())) {
                    return;
                }
                supplyPdMap.merge(p.getSkuPdId(),
                        AmountUtil.add(p.getSkuNormalQuantity(), p.getSkuGiveawayQuantity()), BigDecimal::add);
            });
        }
        return supplyPdMap;
    }

    /**
     * 仅扣减本供货计划的已入库量，拆出的其他供货计划不得占用本单预算。
     *
     * @param supplyPlanId 供货计划单 ID
     * @param skuIds 本单生产备货 SKU 集合
     * @return 各 SKU 已入库数量
     */
    private Map<Long, BigDecimal> buildSupplyPlanEntryInCountMap(Long supplyPlanId, Set<Long> skuIds) {
        if (Objects.isNull(supplyPlanId) || CollUtil.isEmpty(skuIds)) {
            return MapUtil.newHashMap();
        }
        List<BizProductionOrderProduct> entryInCounts = productionOrderBaseMapper
                .queryEntryInCountBySupplyPlanId(supplyPlanId, skuIds);
        return entryInCounts.stream()
                .filter(item -> Objects.nonNull(item.getSkuPdId()) && Objects.nonNull(item.getActualNum()))
                .collect(Collectors.toMap(BizProductionOrderProduct::getSkuPdId,
                        BizProductionOrderProduct::getActualNum, BigDecimal::add));
    }

    /**
     * 送检
     *
     * @param upsertVo rucan
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmProductionEntry.class, ids = "#upsertVo.entry.entryId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmProductionEntry.class, ids = "#upsertVo.entry.entryId")
    public BaseResult<Object> sendInspection(PmProductionEntryUpsertVo upsertVo) {
        log.info("entryOrder sendInspection, upsertVo:{}", upsertVo);
        List<PmProductionEntryProduct> products = upsertVo.getProducts();
        PmProductionEntry productionEntry = upsertVo.getEntry();
        // 送检会保存父单并传递来源类型，必须先由后端确定。
        productionEntry.setSourceBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        Locale locale = UserLocaleContextHolder.getLocale();

        if (productionEntry.getEntryId() == null || productionEntry.getEntryId() == 0) {
            productionEntry.setInspectionStatus(WmsInspectionStatusEnum.SUBMITTED_INSPECTION.getValue());
            productionEntry.setEntryId(IdWorker.getId());
            BaseResult<Object> addResult = add(upsertVo, BizOrderSourceEnum.CREATE.getValue());
            if (!addResult.isSuccess()) {
                return addResult;
            }

        } else {
            PmProductionEntry base = getById(productionEntry.getEntryId());
            // 生成入库检验单
            BaseResult<Object> result = checkInspection(base, upsertVo.getProducts(), productionEntry);
            if (!result.isSuccess()) {
                return result;
            }
            Integer dbInspectionStatus = base.getInspectionStatus();
            BeanUtil.copyProperties(productionEntry, base);
            if (Objects.isNull(productionEntry.getCooperationBy())) {
                base.setCooperationBy(NumberConstants.LONG_ZERO);
            }
            base.setInspectionStatus(WmsInspectionStatusEnum.SUBMITTED_INSPECTION.getValue());
            // 检验状态变化时回滚本次操作，避免覆盖新状态或重复生成检验单
            if (!update(base, new LambdaUpdateWrapper<PmProductionEntry>()
                    .eq(PmProductionEntry::getEntryId, base.getEntryId())
                    .eq(dbInspectionStatus != null, PmProductionEntry::getInspectionStatus, dbInspectionStatus)
                    .isNull(dbInspectionStatus == null, PmProductionEntry::getInspectionStatus))) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            productService.editProducts(products, base.getEntryId());
        }
        //全部免檢則直接为已检验已合格,无需生成检验单
        Set<Long> pdIds = products.stream().map(PmProductionEntryProduct::getPdId).collect(Collectors.toSet());
        List<PdInfoInventory> inventoryByPdIds = pdInfoInventoryService
                .getInventoryByPdIds(CollUtil.newArrayList(pdIds));
        if ((CollUtil.isEmpty(inventoryByPdIds) || inventoryByPdIds.size() != pdIds.size())) {
            throw new ServiceException(ProductErrorCode.E59307);
        }
        if (inventoryByPdIds.stream().allMatch(p -> Objects.equals(p.getInWarehouseType(),
                WmsInspectionTypeEnum.FREE_INSPECTION.getValue()))
                && !Objects.equals(productionEntry.getSourceBillType(),
                BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue())) {
            List<WmsInspectionEntryVo> entryVos = CollUtil.trans(products, p -> {
                WmsInspectionEntryVo entryVo = new WmsInspectionEntryVo();
                entryVo.setPdId(p.getPdId());
                entryVo.setSkuPdId(p.getSkuPdId());
                entryVo.setQualifiedNum(p.getArrivalCount());
                entryVo.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
                return entryVo;
            }).stream().collect(Collectors.toList());
            // 回填入库单数据
            pmAutoProductionEntryService.inspectionEntry(productionEntry.getEntryId(), entryVos);
            return BaseResult.ofSuccess(i18nConverter.convertConstant(WmsErrorCode.IN_QUALITY_INSPECTION_ALL_FREE_PRODUCTS.getCode(), locale));
        }
        WmsInQualityInspectionGenerateVo generateVo = new WmsInQualityInspectionGenerateVo();
        generateVo.setSourceBillId(productionEntry.getEntryId());
        generateVo.setSourceBillCode(productionEntry.getBillCode());
        generateVo.setEntrySourceType(productionEntry.getSourceBillType());
        generateVo.setSourceBillType(BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue());
        generateVo.setEntryType(productionEntry.getEntryType());
        generateVo.setSourceBillUserName(productionEntry.getPreparedName());
        generateVo.setSourceBillUserId(productionEntry.getPreparedBy());
        inQualityInspectionService.generateInQualityInspection(generateVo);
        return BaseResult.ofSuccess(i18nConverter.convertConstant(WmsErrorCode.PLEASE_START_THE_QUALITY_INSPECTION.getCode(), locale));

    }

    /**
     * 仅本次入库数量均为零时允许换货重检，避免旧页面回退已检验状态。
     *
     * @param currentStatus 库中检验状态
     * @param request 页面单头
     * @return 允许保存的检验状态
     */
    private Integer resolveSaveInspectionStatus(Integer currentStatus, PmProductionEntry request) {
        if (Objects.equals(currentStatus, WmsInspectionStatusEnum.VERIFIED.getValue())
                && Objects.equals(request.getInspectionStatus(), WmsInspectionStatusEnum.NO_INSPECTION.getValue())) {
            List<PmProductionEntryProduct> savedProducts = productService.list(new LambdaQueryWrapper<PmProductionEntryProduct>()
                    .select(PmProductionEntryProduct::getEntryCount)
                    .eq(PmProductionEntryProduct::getOrderId, request.getEntryId()));
            if (CollUtil.isEmpty(savedProducts) || savedProducts.stream().anyMatch(p ->
                    p.getEntryCount() != null && p.getEntryCount().compareTo(BigDecimal.ZERO) != 0)) {
                return currentStatus;
            }
        }
        return WmsInspectionStatusEnum.resolveSaveStatus(currentStatus, request.getInspectionStatus());
    }

    private BaseResult<Object> checkInspection(PmProductionEntry base,
                                               List<PmProductionEntryProduct> products,
                                               PmProductionEntry newEntry) {
        if (ObjectUtil.isNull(base)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        if (Boolean.TRUE.equals(base.getOrderFreezeStatus())) {
            throw new ServiceException(OrderCancelErrorCode.CANCEL_FREEZING);
        }
        if (CollUtil.isEmpty(products)) {
            return BaseResult.ofFail(WmsErrorCode.CANNOT_SEND_FOR_INSPECTION_PD_EMPTY);
        }
        if (Objects.equals(base.getInspectionStatus(), WmsInspectionStatusEnum.SUBMITTED_INSPECTION.getValue())
                || (Objects.equals(base.getInspectionStatus(), WmsInspectionStatusEnum.VERIFIED.getValue())
                && !Objects.equals(resolveSaveInspectionStatus(base.getInspectionStatus(), newEntry),
                        WmsInspectionStatusEnum.NO_INSPECTION.getValue()))) {
            return BaseResult.ofFail(WmsErrorCode.CURRENT_DOCUMENTS_HAVE_BEEN_SENT_FOR_INSPECTION);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 新增生产入库单，源单类型统一由后端设置为生产任务单。
     *
     * @param upsertVo 入库主单与产品信息
     * @param source 单据来源
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> add(PmProductionEntryUpsertVo upsertVo, Integer source) {
        PmProductionEntry base = upsertVo.getEntry();
        base.setSourceBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<Object> result = orderCheck(base.getSourceBillId());
        if (!result.isSuccess()) {
            return result;
        }
        List<PmProductionEntryProduct> products = upsertVo.getProducts();
        if (BizCommonCheckUtils.isNewOrder(base.getEntryId())) {
            base.setEntryId(IdWorker.getId());
        }
        if (Objects.isNull(base.getCooperationBy())) {
            base.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        base.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCTION_ENTRY_SHEET,
                BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET, base.getEntryId(), base.getBillCode(), user.getOrgId(), user.getTenantId())));
        base.setOrgId(user.getOrgId());
        base.setTenantId(user.getTenantId());
        base.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        if (Objects.isNull(base.getBillStatus())) {
            base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        base.setSource(source);
        base.setBillDate(new Date());
        products.forEach(p -> {
            p.setEntryUnitPrice(BigDecimal.ZERO);
            p.setEntryCost(BigDecimal.ZERO);
        });

        int insertResult = baseMapper.insert(base);
        // 如果是新增
        boolean isCreate = Objects.equals(source, BizOrderSourceEnum.CREATE.getValue());
        // 保存入库单关联产品&更新入库产品库存信息
        productService.saveEntryProductAndFreightSpaces(isCreate, products, base.getEntryId());
        orderTraceService.insert(BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET, base.getEntryId(), base.getBillCode(), base.getSourceBillId());
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(base.getEntryId(), base.getBillCode(), upsertVo.getWmsOrderRemark());
        return BaseResult.ofSuccess(insertResult);
    }

    /**
     * 获取是否开启超量入库
     *
     * @return true开启false否
     */
    public BaseResult<Boolean> getExcessStorageParams() {
        String paramKey = SysParamKeyEnum.ALLOW_EXCESS_PUT_STORAGE.getParamKey();
        Long orgId = SecurityUtil.getUser().getOrgId();
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(paramKey, orgId);
        return BaseResult.ofSuccess(Boolean.valueOf(paramSetting.getParamValue()));
    }

    /**
     * 获取是否开启超量入库
     *
     * @return true开启false否
     */
    public Boolean getInQualityParams() {
        String paramKey = SysParamKeyEnum.IN_QUALITY_INSPECTION.getParamKey();
        Long orgId = SecurityUtil.getUser().getOrgId();
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(paramKey, orgId);
        return Boolean.valueOf(paramSetting.getParamValue());
    }

    /**
     * 查询源制单人
     *
     * @return 制单人
     */
    public BaseResult<List<SysUserListVo>> getPrepared(PmProductionEntryReqVo wmsProductionEntry) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(wmsProductionEntry, user);
        List<SysUserListVo> data = baseMapper.getPrepared(wmsProductionEntry);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 查询源制单人
     *
     * @return 制单人
     */
    public BaseResult<List<SysUserListVo>> getSourceCreate(PmProductionEntryReqVo wmsProductionEntry) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(wmsProductionEntry, user);
        List<SysUserListVo> data = baseMapper.getSourceCreate(wmsProductionEntry);
        Locale locale = UserLocaleContextHolder.getLocale();
        String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, locale);
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(nullStr);
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 查询协作人
     *
     * @return 协作人
     */
    public BaseResult<List<SysUserListVo>> cooper(PmProductionEntryReqVo wmsProductionEntry) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(wmsProductionEntry, user);
        List<SysUserListVo> data = baseMapper.cooper(wmsProductionEntry);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 查询创建人
     *
     * @return 创建人
     */
    public BaseResult<List<SysUserListVo>> creator(PmProductionEntryReqVo wmsProductionEntry) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(wmsProductionEntry, user);
        List<SysUserListVo> creator = baseMapper.creator(wmsProductionEntry);
        Locale locale = UserLocaleContextHolder.getLocale();
        creator.forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(creator);
    }


    public BaseResult<Page<PmProductionEntryProduct>> getProductPage(Long id, PageVO pageVO) {
        PmProductionEntry base = getById(id);
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        Page<PmProductionEntryProduct> resultPage = productService.getPdPage(id,
                new Page<>(pageVO.getPageNum(), pageVO.getPageSize()));
        List<PmProductionEntryProduct> currentProducts = resultPage.getRecords();
        if (CollUtil.isNotEmpty(currentProducts)
                && Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            applyWmsActualPositions(base, currentProducts);
        } else {
            productService.fillPositions(currentProducts);
            Integer status = processOperation.getFlowStateMap(CollUtil.toList(id)).get(id);
            if (CollUtil.isNotEmpty(currentProducts) && (Objects.equals(PcsFlowStateEnum.NONE_COMMIT.getCode(), status)
                    || Objects.equals(PcsFlowStateEnum.REJECTED.getCode(), status))) {
                SysWarehouse warehouse = warehouseService.getById(base.getWarehouseId());
                if (Objects.nonNull(warehouse) && Objects.equals(warehouse.getWarehouseStatus(),
                        EnableDisableEnum.DISABLE.getValue())) {
                    positionFilter(currentProducts);
                }
            }
        }
        if (!wmsBatchSwitchService.enabled()) {
            currentProducts.forEach(product -> {
                product.setSystemBatchNo(null);
                product.setPositionSelList(
                        WmsInboundBatchDisplayUtil.mergeProductionPositions(product.getPositionSelList()));
            });
        }
        return BaseResult.ofSuccess(resultPage);
    }

    /**
     * 过滤被禁用仓位、获取主键集合
     *
     * @param productList 产品
     */
    private Set<Long> positionFilter(List<PmProductionEntryProduct
            > productList) {
        Set<Long> delIds = new HashSet<>();
        List<PmProductionEntryPositionSel> positionSelections = productList.stream()
                .filter(p -> CollUtil.isNotEmpty(p.getPositionSelList()))
                .flatMap(p -> p.getPositionSelList().stream())
                .toList();
        Set<Long> positionIds = positionSelections.stream()
                .map(PmProductionEntryPositionSel::getPositionId)
                .filter(Objects::nonNull)
                .filter(id -> id > 0)
                .collect(Collectors.toSet());
        Set<Long> invalidPositionIds = new HashSet<>(positionIds);
        if (CollUtil.isNotEmpty(positionIds)) {
            List<SysWarehousePosition> positions = warehousePositionService.listByIds(positionIds);
            Set<Long> existingPositionIds = positions.stream().map(SysWarehousePosition::getId).collect(Collectors.toSet());
            invalidPositionIds.removeAll(existingPositionIds);
            invalidPositionIds.addAll(positions.stream()
                    .filter(p -> Objects.equals(EnableDisableEnum.DISABLE.getValue(), p.getStatus()))
                    .map(SysWarehousePosition::getId)
                    .collect(Collectors.toSet()));
        }
        productList.forEach(p -> {
            List<PmProductionEntryPositionSel> freightSpaces = p.getPositionSelList();
            if (CollUtil.isEmpty(freightSpaces)) {
                return;
            }
            delIds.addAll(freightSpaces.stream()
                    .filter(f -> Objects.nonNull(f.getPositionId()) && f.getPositionId() > 0
                            && invalidPositionIds.contains(f.getPositionId()))
                    .map(PmProductionEntryPositionSel::getPositionSelId)
                    .toList());
            p.setPositionSelList(freightSpaces.stream()
                    .filter(f -> f.getPositionId() != null && (f.getPositionId() == 0 || !invalidPositionIds.contains(f.getPositionId())))
                    .toList());
        });
        return delIds;
    }

    /**
     * 已完成生产入库单以 WMS 实际入库落位为事实来源，按仓位、系统批次、外部批次汇总后替换产品行的本地落位。
     *
     * <p>超量入库拆分的合成行实收一并查询并归并回产品行，避免仓位数量缺少超量部分。</p>
     */
    private void applyWmsActualPositions(PmProductionEntry entry, List<PmProductionEntryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 查询行只传产品行本身：超量拆分冻结合成行由 queryNetPositionsWithFrozenOverLines 内部统一补入，
        // 调用方预补会使合成行查询两次、超量部分在仓位数量中翻倍多计
        WmsActualReceiptPositionQueryReqVo command = WmsActualReceiptPositionQueryReqVo.of(entry.getOrgId(),
                BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(), entry.getEntryId(), entry.getBillCode(),
                entry.getPreparedBy(), products.stream().map(product -> WmsActualReceiptProductLineReqVo.of(
                        product.getId(), product.getPdId(), product.getSkuPdId())).toList());
        Map<Long, List<WmsActualReceiptPositionRespVo>> positionByProduct =
                wmsActualReceiptPositionAssembler.queryNetPositionsWithFrozenOverLines(command);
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
            List<PmProductionEntryPositionSel> positionSels = productPositions.stream().map(position -> {
                PmProductionEntryPositionSel sel = new PmProductionEntryPositionSel();
                sel.setPdRelatedId(product.getId());
                sel.setOrderId(entry.getEntryId());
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

    public BaseResult<List<PmProductionEntryPositionSel>> getProductPos(Long pdRelatedId) {
        return BaseResult.ofSuccess(productPositionSelService.getProductPos(pdRelatedId));

    }

    /**
     * 修改单据审核状态位审核驳回
     *
     * @param orderId 单据id
     * @return 任务执行是否成功
     */
    @CancelOrderOperateCheck(objClass = PmProductionEntry.class, ids = "#orderId", statusColumn = "bill_status")
    public PcsBizEventResult reject(Long orderId) {
        log.info("Modify the document review status bit review rejected, orderId:{}", orderId);
        update(new LambdaUpdateWrapper<PmProductionEntry>()
                .set(PmProductionEntry::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(PmProductionEntry::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(PmProductionEntry::getEntryId, orderId));
        return PcsBizEventResult.success();
    }

    /**
     * 提交入库单，检验状态发生并发变化时回滚本次保存。
     *
     * @param upsertVo 提交入参
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmProductionEntry.class, ids = "#id", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmProductionEntry.class, ids = "#id")
    public BaseResult<Object> submit(PmProductionEntryUpsertVo upsertVo) {
        saleQuantityGate.holdEntries(BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(), List.of(upsertVo.getEntry().getEntryId()));

        log.info("entry submit...,params：{}", upsertVo);
        PmProductionEntry entryBase = upsertVo.getEntry();
        entryBase.setSourceBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        // 校验当前是否有盘点单正在盘点,如果有则不允许提交
        RecordTimeUtil.task("entry submit task..");
        RecordTimeUtil.start("entry check warehouse..");
        // 全盘判断该仓库是否已结束盘点
        takeStockBillService.checkWarehouse(entryBase.getWarehouseId());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("entry update base...");
        List<PmProductionEntryProduct> products = upsertVo.getProducts();
        if (CollUtil.isEmpty(products)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_PRODUCT_NOT_EMPTY);
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("entry check product...");
        // 质检拆分单（次品/赠品）已不继承父实收批次（TX-097 下线），与采购入库提交同口径
        checkProduct(products, entryBase.getWarehouseId());
        RecordTimeUtil.stop();
        String lockKey = RedisDataKeyEnum.PM_ENTRY_IS_OPERATING.getRealKey(entryBase.getTenantId(), entryBase.getOrgId(), entryBase.getEntryId());
        // 尝试获取分布式锁
        if (Boolean.FALSE.equals(RedisUtil.strSetIfAbsent(lockKey, "1", RedisDataKeyEnum.PM_ENTRY_IS_OPERATING.getExpire()))) {
            //键不存在：设置键值对,并返回 true 表示设置成功。
            //键已存在：不进行任何操作,并返回 false 表示设置失败
            return BaseResult.ofFail(WmsErrorCode.PM_ENTRY_IS_BEING_OPERATED);
        }

        try {
            if (BizCommonCheckUtils.isNewOrder(entryBase.getEntryId())) {
                log.info("entry direction submit...");
                entryBase.setEntryId(IdWorker.getId());
                entryBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
                BaseResult<Object> addResult = add(upsertVo, BizOrderSourceEnum.CREATE.getValue());
                if (!addResult.isSuccess()) {
                    return addResult;
                }
            } else {
                PmProductionEntry base = baseMapper.selectById(entryBase.getEntryId());
                //校验已删除数据
                BaseResult<Object> result = checkSubmitEntry(base);
                if (!result.isSuccess()) {
                    return result;
                }
                //  2023/4/4 更新数据入库
                entryBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
                Integer dbInspectionStatus = base.getInspectionStatus();
                BeanUtil.copyProperties(entryBase, base);
                base.setInspectionStatus(resolveSaveInspectionStatus(dbInspectionStatus, entryBase));
                entryBase.setInspectionStatus(base.getInspectionStatus());
                if (Objects.isNull(base.getCooperationBy())) {
                    base.setCooperationBy(NumberConstants.LONG_ZERO);
                }
                // 检验状态变化时回滚本次操作，避免覆盖新状态或重复生成检验单
                if (!update(base, new LambdaUpdateWrapper<PmProductionEntry>()
                        .eq(PmProductionEntry::getEntryId, base.getEntryId())
                        .eq(dbInspectionStatus != null, PmProductionEntry::getInspectionStatus, dbInspectionStatus)
                        .isNull(dbInspectionStatus == null, PmProductionEntry::getInspectionStatus))) {
                    throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
                }
            }
            RecordTimeUtil.start("entry product update unit price...");
            updateUnitPrice(entryBase, products);
            RecordTimeUtil.stop();
            RecordTimeUtil.start("entry submit process...");
            // 提交审核
            processOperation
                    // 创建流程参数 流程ID, 单据ID, 单据编码, 单据类型, 单据数据
                    .createProcess(getPcsSubmitParam(entryBase))
                    // 内置触发器 - 通过, 多个触发器add多次
                    .addTrigger(PcsHiTriggerEnum.AGREE, pmAutoProductionEntryService::entryApprovedBusiness)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                    .setStateColumn(PmProductionEntry::getFlowState)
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

    private void checkProduct(List<PmProductionEntryProduct> products, Long warehouseId) {
        log.info("entry submit checkProduct,products:{}", products);
        if (products.stream().map(PmProductionEntryProduct::getEntryCount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(WmsErrorCode.ENTER_INVENTORY_TOTAL_COUNT_ZERO_ERROR);
        }
        SysWarehouse warehouse = warehouseService.getById(warehouseId);
        if (Objects.isNull(warehouse) || Objects.equals(EnableDisableEnum.DISABLE.getValue(),
                warehouse.getWarehouseStatus())) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
        }
        boolean positionManagementEnabled = Objects.equals(EnableDisableEnum.ENABLE.getValue(),
                warehouse.getPositionManagement());
        if (positionManagementEnabled && products.stream().anyMatch(p ->
                Objects.nonNull(p.getEntryCount())
                        && p.getEntryCount().compareTo(BigDecimal.ZERO) > 0
                        && (CollUtil.isEmpty(p.getPositionSelList())
                        || p.getPositionSelList().stream().anyMatch(position ->
                        Objects.isNull(position.getPositionId()) || position.getPositionId() <= 0)))) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
        }
        products.forEach(p -> {
            List<PmProductionEntryPositionSel> freightSpaceList = p.getPositionSelList();
            if (CollUtil.isNotEmpty(freightSpaceList)) {
                if (positionManagementEnabled && freightSpaceList.stream().anyMatch(position ->
                        Objects.isNull(position.getPositionId()) || position.getPositionId() <= 0)) {
                    throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
                }
                BigDecimal count = freightSpaceList.stream().map(PmProductionEntryPositionSel::getCount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                if (Objects.nonNull(p.getEntryCount()) && p.getEntryCount().compareTo(count) != 0) {
                    throw new ServiceException(WmsErrorCode.PD_SELECT_POS_TOTAL_COUNT_ERROR, p.getPdCode());
                }
                // 批次管理关闭时不管理批次，跳过同仓位外部批次查重与批次效期一致性校验（44950）；
                // 同一仓位（含未启用仓位管理的仓库级 0 仓位）不允许输入相同的外部批次号（44956）；
                // 开启时同一批次（系统+外部批次号，含空批次号）的生产/失效日期必须一致，口径与 WMS 外部批次效期快照对齐
                if (wmsBatchSwitchService.enabled()) {
                    WmsBatchDimensionValidator.checkPositionExternalBatchDuplicate(freightSpaceList,
                            PmProductionEntryPositionSel::getPositionId, PmProductionEntryPositionSel::getExternalBatchNo);
                    WmsBatchDimensionValidator.checkExternalBatchExpiry(freightSpaceList,
                            PmProductionEntryPositionSel::getSystemBatchNo, PmProductionEntryPositionSel::getExternalBatchNo,
                            PmProductionEntryPositionSel::getProductionDate, PmProductionEntryPositionSel::getExpiryDate,
                            p.getPdCode());
                }
            }
        });

    }

    private BaseResult<Object> checkSubmitEntry(PmProductionEntry base) {
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(WmsErrorCode.ENTRY_NOT_EXIST);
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
            return BaseResult.ofFail(WmsErrorCode.NOT_SUBMITTED);
        }
        return BaseResult.ofSuccess();
    }

    private void updateUnitPrice(PmProductionEntry entryBase, List<PmProductionEntryProduct> products) {
        // 根据sourceBillId查询委外订单下已入库的产品列表
        List<PmProductionEntryProduct> alreadyEntryProducts = productService.listAlreadyEntryProductsBySourceBillId(entryBase.getSourceBillId());
        Map<Long, BigDecimal> alreadyEntryCostMap = new HashMap<>(alreadyEntryProducts.size());
        if (CollUtil.isNotEmpty(alreadyEntryProducts)) {
            // 已入库产品成本合计
            alreadyEntryCostMap = alreadyEntryProducts.stream().collect(Collectors
                    .toMap(PmProductionEntryProduct::getSkuPdId, PmProductionEntryProduct::getEntryCost, AmountUtil::add));
        }
        // 根据sourceBillId查询委外订单产品信息
        List<BizProductionOrderProduct> purchaseOrderProducts = productionOrderProductService.getBizProductionOrderProductByOrderId(entryBase.getSourceBillId());
        Map<Long, BigDecimal> outsourcingProducts = purchaseOrderProducts.stream().collect(Collectors
                .toMap(BizProductionOrderProduct::getSkuPdId, BizProductionOrderProduct::getWarehouseCost));
        for (PmProductionEntryProduct p : products) {
            if (NumberUtil.equals(p.getEntryCount(), BigDecimal.ZERO)) {
                p.setEntryCost(BigDecimal.ZERO);
                p.setEntryUnitPrice(BigDecimal.ZERO);
                continue;
            }
            BigDecimal alreadyEntryCost = alreadyEntryCostMap.getOrDefault(p.getSkuPdId(), BigDecimal.ZERO);
            BigDecimal purchaseOrderProductAmount = outsourcingProducts.getOrDefault(p.getSkuPdId(), BigDecimal.ZERO);
            if (Objects.isNull(purchaseOrderProductAmount)) {
                throw new ServiceException(WmsErrorCode.E44326);
            }
            //剩余委外成本
            BigDecimal remainingPurchaseCost = AmountUtil.subtract(purchaseOrderProductAmount, alreadyEntryCost);
            //如果剩余采购成本小于等于零，则设置入库成本、成本货值、成本单价、入库单价为零
            if (NumberUtil.isLessOrEqual(remainingPurchaseCost, BigDecimal.ZERO)) {
                p.setEntryCost(BigDecimal.ZERO);
                p.setEntryUnitPrice(BigDecimal.ZERO);
                continue;
            }  //计算超量和刚好已入库产品、入库单价、入库成本
            if (p.getEntryCount().compareTo(p.getUnEntryCount()) >= 0) {
                //入库成本=剩余委外成本
                BigDecimal formatCost = settingAmountFormat(remainingPurchaseCost);
                p.setEntryCost(formatCost);
                //入库单价=剩余委外成本/入库数量
                BigDecimal entryUnitPrice =
                        remainingPurchaseCost.divide(p.getEntryCount(), NumberConstants.SEVEN, RoundingMode.DOWN);
                BigDecimal formatUnitPrice = settingAmountFormat(entryUnitPrice);
                p.setEntryUnitPrice(formatUnitPrice);
            } else {
                //部分入库 剩余委外成本/待入库数量=入库单价
                BigDecimal entryUnitPrice = AmountUtil.divideSevenPlaces(remainingPurchaseCost, p.getUnEntryCount());
                BigDecimal unitPrice = settingAmountFormat(entryUnitPrice);
                p.setEntryUnitPrice(unitPrice);
                //入库成本=入库单价*入库数量
                BigDecimal cost = AmountUtil.multiplySevenPlaces(entryUnitPrice, p.getEntryCount());
                BigDecimal formatCost = settingAmountFormat(cost);
                p.setEntryCost(formatCost);
            }
        }
        productService.editProducts(products, entryBase.getEntryId());

    }

    /**
     * 获取提交流程参数
     *
     * @param entryBase 入库单
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(PmProductionEntry entryBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(entryBase.getInstanceId());
        p.setFormId(entryBase.getEntryId());
        p.setFormCode(entryBase.getBillCode());
        p.setPreparedBy(entryBase.getPreparedBy());
        p.setPreparedName(entryBase.getPreparedName());
        p.setBillDate(entryBase.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue());
        p.setBizFormData(entryBase);
        return p;
    }

    /**
     * 取消提交入库单(只能单个取消)
     *
     * @param id 主键
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmProductionEntry.class, ids = "#id", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmProductionEntry.class, ids = "#id")
    public BaseResult<Object> countermandSubmit(Long id) {
        BaseResult<Object> cancel = processOperation.cancel(id);
        if (cancel.isSuccess()) {
            update(new LambdaUpdateWrapper<PmProductionEntry>()
                    .set(PmProductionEntry::getBillStatus,
                            BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(PmProductionEntry::getFlowState,
                            PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .eq(PmProductionEntry::getEntryId, id));
        }
        return cancel;
    }

    public List<WmsEntryTraceProductVo> traceRecord(Long purchaseId) {
        return null;
    }

    /**
     * 采购、生产任务单生成入库单
     *
     * @param transferOrderVo 转单入参
     */
    @Transactional(rollbackFor = Exception.class)
    public void transferEntryOrder(WmsTransferOrderVo transferOrderVo) {
        log.info("entry transfer the order,{}", transferOrderVo);
        PmProductionEntry entryBase = new PmProductionEntry();
        entryBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        PmProductionEntryUpsertVo upsertVo = new PmProductionEntryUpsertVo();
        if (Objects.equals(transferOrderVo.getSourceBillType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())) {
            //  生产任务单数据获取
            upsertVo = buildProductionWmsEntryUpsert(transferOrderVo.getSourceBillId(), entryBase);
        }
        if (Objects.isNull(upsertVo)) {
            throw new ServiceException(WmsErrorCode.ORDER_DATA_ERROR_CONNOT_GENERATE_ENTRY_ORDER);
        }
        add(upsertVo, BizOrderSourceEnum.GENERATE.getValue());
    }

    private PmProductionEntryUpsertVo buildProductionWmsEntryUpsert(Long sourceBillId,
                                                                    PmProductionEntry entryBase) {
        BizProductionOrderBase bizProductionOrderBase = productionOrderBaseMapper.selectById(sourceBillId);
        if (Objects.isNull(bizProductionOrderBase)) {
            return null;
        }
        Map<Long, BigDecimal> supplyPdMap = buildSupplyPlanPdMap(bizProductionOrderBase.getSourceOrderId());
        Map<Long, BigDecimal> entryInCountMap = buildSupplyPlanEntryInCountMap(
                bizProductionOrderBase.getSourceOrderId(), supplyPdMap.keySet());
        buildProductionTransfer(bizProductionOrderBase, entryBase);
        entryBase.setSourceBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        entryBase.setSourceBillTypeName(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getDesc());
        entryBase.setInspectionStatus(WmsInspectionStatusEnum.EMPTY.getValue());
        entryBase.setCreateBy(CommonConstants.SYSTEM_BY);
        entryBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        entryBase.setPreparedName(null);
        entryBase.setSaleOrderId(bizProductionOrderBase.getSaleId());
        entryBase.setSaleOrderCode(bizProductionOrderBase.getSaleCode());
        entryBase.setSaleOrderCreateBy(bizProductionOrderBase.getSaleCreateBy());
        entryBase.setSaleOrderCreateName(bizProductionOrderBase.getSaleCreateName());
        entryBase.setSourceBillPreparedId(bizProductionOrderBase.getPreparedBy());
        entryBase.setSourceBillPreparedName(bizProductionOrderBase.getPreparedName());
        PmProductionEntryUpsertVo upsertVo = new PmProductionEntryUpsertVo();
        upsertVo.setEntry(entryBase);
        List<PmProductionEntryProduct> products = buildProductionProducts(sourceBillId, supplyPdMap, entryInCountMap);
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.E44324);
        }
        upsertVo.setProducts(products);
        return upsertVo;
    }

    private List<PmProductionEntryProduct> buildProductionProducts(Long sourceOrderId,
                                                                  Map<Long, BigDecimal> supplyPdMap,
                                                                  Map<Long, BigDecimal> entryInCountMap) {
        List<BizProductionOrderProduct> orderProducts = productionOrderProductService
                .getBizProductionOrderProductByOrderId(sourceOrderId);
        if (CollUtil.isEmpty(orderProducts)) {
            return CollUtil.newArrayList();
        }
        List<PmProductionEntryProduct> products = new ArrayList<>(orderProducts.size());
        orderProducts.forEach(op -> {
            PmProductionEntryProduct product = new PmProductionEntryProduct();
            BeanUtil.copyProperties(op, product);
            product.setPdCnName(op.getPdCnName());
            product.setPdCnModel(op.getPdCnModel());
            product.setSpecsCnName(op.getSpecsCnName());
            product.setProductionNum(op.getProductionNum());
            product.setMeterUnitName(op.getMeterUnitName());
            product.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
            // 生产数量-实际数量=dai入库数量
            BigDecimal waitingEntryCount = op.getProductionNum()
                    .subtract(Objects.isNull(op.getActualNum()) ? BigDecimal.ZERO : op.getActualNum());
            if (waitingEntryCount.compareTo(BigDecimal.ZERO) < NumberConstants.INTEGER_ZERO) {
                waitingEntryCount = BigDecimal.ZERO;
            }
            product.setEntryCount(waitingEntryCount);
            product.setQualifiedNum(waitingEntryCount);
            product.setArrivalCount(waitingEntryCount);
            product.setUnEntryCount(waitingEntryCount);
            // 需冻结量=供货计划该 SKU 剩余可入库量（计划数量-计划已入库量）
            if (supplyPdMap.containsKey(op.getSkuPdId())) {
                BigDecimal remainingPdNum = supplyPdMap.get(op.getSkuPdId())
                        .subtract(entryInCountMap.getOrDefault(op.getSkuPdId(), BigDecimal.ZERO));
                product.setNeedFreezeNum(remainingPdNum.max(BigDecimal.ZERO));
            }
            products.add(product);
        });
        BigDecimal reduce = products.stream().map(PmProductionEntryProduct::getEntryCount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (reduce.compareTo(BigDecimal.ZERO) == 0) {
            return CollUtil.newArrayList();
        }
        return products;
    }

    private void buildProductionTransfer(BizProductionOrderBase bizProductionOrderBase, PmProductionEntry entryBase) {
        entryBase.setEntryId(IdWorker.getId());
        entryBase.setOrgId(bizProductionOrderBase.getOrgId());
        entryBase.setSourceBillId(bizProductionOrderBase.getId());
        entryBase.setSourceBillPreparedId(bizProductionOrderBase.getPreparedBy());
        entryBase.setSourceBillPreparedName(bizProductionOrderBase.getPreparedName());
        entryBase.setSourceBillCode(bizProductionOrderBase.getOrderCode());
        entryBase.setProDeptName(bizProductionOrderBase.getDeptName());
        entryBase.setProDeptId(null);
        entryBase.setEstimatedDeliveryDate(bizProductionOrderBase.getEstimatedDeliveryDate());
        entryBase.setBillDate(new Date());
        entryBase.setEntryType(WmsEntryTypeEnum.NORM.getEntryType());
        entryBase.setEntryTypeName(WmsEntryTypeEnum.NORM.getEntryTypeName());
    }


    public BaseResult<Object> orderCheck(Long orderId) {
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<PmProductionEntry>()
                .eq(PmProductionEntry::getSourceBillId, orderId)
                .ne(PmProductionEntry::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .ne(PmProductionEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .eq(PmProductionEntry::getOrgId, SecurityUtil.getUser().getOrgId()));
        if (count > NumberConstants.INTEGER_ZERO) {
            return BaseResult.ofFail(WmsErrorCode.THERE_ARE_INBOUND_ORDERS_IN_PROGRESS_OR_INCOMPLETE);
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateBatchCoordinator(PmProductionEntryBatchEditReqVo reqVo) {
        if (Objects.isNull(reqVo.getCooperationBy())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.PLEASE_SELECT_COLLABORATOR);
        }
        List<Long> orderIds = reqVo.getOrderIds();
        LambdaUpdateWrapper<PmProductionEntry> wrapper = new LambdaUpdateWrapper<>();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(orderIds)) {
                return BaseResult.ofFail(WmsErrorCode.PLEASE_SELECT_THE_PRODUCTION_TASK_ORDER);
            }
            wrapper.in(PmProductionEntry::getEntryId, orderIds);
        } else {
            PmProductionEntryReqVo pageReqVo = reqVo.getReqVo();
            pageReqVo.setPageNum(NumberConstants.ONE);
            pageReqVo.setPageSize(Integer.MAX_VALUE);
            Page<PmProductionEntryPageRespVo> data = getWmsProductionEntryByList(pageReqVo).getData();
            List<PmProductionEntryPageRespVo> records = data.getRecords();
            if (CollUtil.isEmpty(records)) {
                return BaseResult.ofFail(PmErrorCode.CORRESPONDING_PRODUCTION_TASK_ORDER_WAS_NOT_FOUND);
            }
            wrapper.in(PmProductionEntry::getEntryId,
                    records.stream().map(PmProductionEntryPageRespVo::getEntryId).toList());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        wrapper.set(PmProductionEntry::getCooperationBy, reqVo.getCooperationBy());
        wrapper.set(PmProductionEntry::getUpdateTime, new Date());
        wrapper.eq(PmProductionEntry::getOrgId, user.getOrgId());
        wrapper.set(PmProductionEntry::getUpdateBy, user.getUserId());
        return BaseResult.ofSuccess(update(wrapper));
    }
}
