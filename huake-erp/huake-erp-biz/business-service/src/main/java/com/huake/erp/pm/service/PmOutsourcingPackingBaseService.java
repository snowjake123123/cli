package com.huake.erp.pm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizSaleOrderService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizSaleOrderPageVo;
import com.huake.erp.business.vo.resp.BizSaleOrderPageRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.pm.dao.PmOutsourcingPackingBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingIssue;
import com.huake.erp.pm.entity.PmOutsourcingIssueMaterial;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.entity.PmOutsourcingPackingMaterial;
import com.huake.erp.pm.entity.PmOutsourcingPackingParcel;
import com.huake.erp.pm.entity.PmOutsourcingPackingParcelGroup;
import com.huake.erp.pm.service.wms.OutsourcingAllocationQueryService;
import com.huake.erp.pm.service.wms.OutsourcingPackingSagaContext;
import com.huake.erp.pm.service.wms.OutsourcingPackingWmsService;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.pm.vo.req.PmOutsourcingGenerateReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingCoordinatorReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingInitDataReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingPageReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingParcelGroupUpsertVo;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingUpsertVo;
import com.huake.erp.pm.vo.resp.PmOutsourcePackingPageVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssueMaterialRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssuePageRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingPackingDetailGenerateRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingPackingDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingPackingMaterialDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingPackingParcelGroupRelationResp;
import com.huake.erp.pm.vo.resp.PmOutsourcingWarehouseRespVo;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoInventoryService;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProductSku;
import com.huake.erp.wms.entity.WmsOutQualityInspectionSourceProducer;
import com.huake.erp.wms.enums.WmsCheckStatusEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.enums.WmsPackingStatusEnum;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import com.huake.erp.wms.service.WmsOutQualityInspectionService;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionVo;
import com.huake.erp.wms.vo.req.WmsPackingInspectionReq;
import com.huake.erp.workflow.util.process.ProcessOperation;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2025-08-21
 */
@Service
public class PmOutsourcingPackingBaseService extends ServiceImpl<PmOutsourcingPackingBaseMapper, PmOutsourcingPackingBase>
        implements IService<PmOutsourcingPackingBase> {

    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private BizSaleOrderService bizSaleOrderService;

    @Resource
    private PdInfoInventoryService pdInfoInventoryService;

    @Resource
    private WmsOrderTraceService wmsOrderTraceService;

    @Resource
    private PmOutsourcingPackingMaterialService outsourcingPackingMaterialService;

    @Resource
    private PmOutsourcingPackingParcelGroupRelationService outsourcingPackingParcelGroupRelationService;

    @Resource
    private PmOutsourcingPackingParcelGroupService outsourcingPackingParcelGroupService;

    @Resource
    private PmOutsourcingPackingParcelService outsourcingPackingParcelService;

    @Resource
    private PmOutsourcingIssueService outsourcingIssueService;

    @Resource
    private PmOutsourcingIssueMaterialService outsourcingIssueMaterialService;

    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;

    @Resource
    private ProcessOperation processOperation;
    @Resource
    private PmOutsourcingOutboundService pmOutsourcingOutboundService;

    @Resource
    private WmsOutQualityInspectionService outQualityInspectionService;

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsOutQualityInspectionService wmsOutQualityInspectionService;
    @Resource
    private OutsourcingPackingWmsService outsourcingPackingWmsService;
    @Resource
    private OutsourcingAllocationQueryService outsourcingAllocationQueryService;
    @Resource
    private SagaCoordinatorService sagaService;

    public Boolean getOutQualityParams() {
        String paramKey = SysParamKeyEnum.OUT_QUALITY_INSPECTION.getParamKey();
        Long orgId = SecurityUtil.getUser().getOrgId();
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(paramKey, orgId);
        return Boolean.valueOf(paramSetting.getParamValue());
    }

    private static void setParamBeforeCheck(PmOutsourcingPackingPageReqVo reqVo, SecurityUserInfo user) {
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (Objects.nonNull(reqVo.getOrderTimeEnd())) {
            reqVo.setOrderTimeEnd(DateUtil.endOfDay(reqVo.getOrderTimeEnd()));
        }
    }

    public BaseResult<Page<PmOutsourcePackingPageVo>> getPage(PmOutsourcingPackingPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<PmOutsourcePackingPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        setParamBeforeCheck(reqVo, user);
        Page<PmOutsourcePackingPageVo> result = baseMapper.getPage(page, reqVo);
        if (CollUtil.isEmpty(result.getRecords())) {
            return BaseResult.ofSuccess(result);
        }
        setUserName(result);
        return BaseResult.ofSuccess(result);
    }

    private void setUserName(Page<PmOutsourcePackingPageVo> result) {
        List<PmOutsourcePackingPageVo> records = result.getRecords();
        List<Long> createUserIds = records.stream().map(PmOutsourcePackingPageVo::getCreateBy).collect(Collectors.toList());
        List<Long> cooperationByIds = records.stream().map(PmOutsourcePackingPageVo::getCooperationBy).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(cooperationByIds)) {
            createUserIds.addAll(cooperationByIds);
        }
        List<Long> sysUserIds = createUserIds.stream().distinct().toList();
        List<SysUser> sysUsersList = sysUserService.listByIds(sysUserIds);
        Map<Long, String> userNameMap = sysUsersList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        userNameMap.put(CommonConstants.SYSTEM_BY, i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        for (PmOutsourcePackingPageVo record : records) {
            record.setCreateName(userNameMap.getOrDefault(record.getCreateBy(), StringUtils.EMPTY));
            record.setCooperationName(userNameMap.getOrDefault(record.getCooperationBy(), StringUtils.EMPTY));
        }
    }

    public BaseResult<List<SysUser>> funnelPrepared(PmOutsourcingPackingPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setParamBeforeCheck(reqVo, user);
        List<SysUser> data = baseMapper.funnelPrepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<SysUser>> funnelCoordinator(PmOutsourcingPackingPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setParamBeforeCheck(reqVo, user);
        List<SysUser> data = baseMapper.funnelCoordinator(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<SysUser>> funnelSourcePrepared(PmOutsourcingPackingPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setParamBeforeCheck(reqVo, user);
        List<SysUser> data = baseMapper.funnelSourcePrepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<BpCarrierArchivesBase>> funnelOutsourcingCarrier(PmOutsourcingPackingPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setParamBeforeCheck(reqVo, user);
        List<BpCarrierArchivesBase> data = baseMapper.funnelOutsourcingCarrier(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item -> {
            if (Objects.equals(item.getCarrierId(), NumberConstants.LONG_ZERO)) {
                item.setCarrierName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<SysUser>> funnelCreator(PmOutsourcingPackingPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setParamBeforeCheck(reqVo, user);
        List<SysUser> creator = baseMapper.funnelCreator(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        creator.forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(creator);
    }


    public BaseResult<PmOutsourcingPackingDetailRespVo> detail(Long orderId) {
        PmOutsourcingPackingDetailRespVo detailRespVo = new PmOutsourcingPackingDetailRespVo();

        // 基础信息
        PmOutsourcingPackingBase packingBase = baseMapper.selectById(orderId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (ObjectUtil.isNull(packingBase)
                || !Objects.equals(packingBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_PACKING_NOT_EXIST);
        }
        List<Long> userIdList = new ArrayList<>();
        Long createBy = packingBase.getCreateBy();
        Long cooperationBy = packingBase.getCooperationBy();
        userIdList.add(createBy);
        if (ObjectUtil.isNotNull(cooperationBy)) {
            userIdList.add(cooperationBy);
        }

        List<SysUser> sysUsersList = sysUserService.listByIds(userIdList);
        Map<Long, String> userNameMap = sysUsersList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        userNameMap.put(CommonConstants.SYSTEM_BY, i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));

        packingBase.setCreateName(userNameMap.get(packingBase.getCreateBy()));
        packingBase.setCooperationName(userNameMap.get(packingBase.getCooperationBy()));

        detailRespVo.setBase(packingBase);

        // 物料信息
        List<PmOutsourcingPackingMaterialDetailRespVo> materialsDetailList = outsourcingPackingMaterialService.getPackingMaterialsDetailList(Collections.singletonList(orderId));
        detailRespVo.setMaterialList(materialsDetailList);

        // 包装信息
        List<PmOutsourcingPackingParcelGroupUpsertVo> parcelGroups = outsourcingPackingParcelGroupService.getParcelGroupsByPackingId(orderId);
        detailRespVo.setParcelGroupList(parcelGroups);

        return BaseResult.ofSuccess(detailRespVo);
    }

    /**
     * 查询委外拣配单产品已保存的仓库仓位批次分配。
     *
     * <p>分配事实挂在委外订单物料行，拣配物料行仅保存产品快照，因此先通过来源委外发料单
     * 找到对应委外订单物料行，再按产品 SKU 组装当前产品的全部有效分配。返参为
     * "外层产品信息 + SKU 页签"结构（2026-08-27 对齐拣配包装 allocation/detail），
     * 物料行为 SKU 级，页签仅含当前物料行一个 SKU。</p>
     *
     * @param packingId  拣配单 ID
     * @param materialId 拣配物料行 ID
     * @return 只读仓库仓位批次明细
     */
    public BaseResult<PmOutsourcingWarehouseRespVo> queryPdInfoFromPosition(Long packingId, Long materialId) {
        PmOutsourcingPackingBase packing = getById(packingId);
        if (packing == null) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_PACKING_NOT_EXIST);
        }
        List<PmOutsourcingPackingMaterialDetailRespVo> materials =
                outsourcingPackingMaterialService.getPackingMaterialsDetailList(List.of(packingId)).stream()
                        .filter(item -> Objects.equals(item.getMaterialId(), materialId)).toList();
        if (materials.isEmpty()) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_MATERIAL_NOT_EXIST);
        }
        PmOutsourcingOrder order = outsourcingOrderService.getById(packing.getOutsourceOrderId());
        if (order == null || packing.getSourceOrderId() == null) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_POSITION_ERROR);
        }
        // pdId、skuPdId 是快照关联字段，必须走带快照 join 的查询，MyBatis-Plus 原生 list 查不出会恒为 null
        List<PmOutsourcingIssueMaterialRespVo> issueMaterials = outsourcingIssueMaterialService
                .listSnapshotMaterialByIssueId(packing.getSourceOrderId());
        Map<Long, Long> orderMaterialIdByPackingLine = new HashMap<>();
        for (PmOutsourcingPackingMaterialDetailRespVo material : materials) {
            List<Long> orderMaterialIds = issueMaterials.stream()
                    .filter(item -> Objects.equals(item.getPdId(), material.getPdId())
                            && Objects.equals(item.getSkuPdId(), material.getSkuPdId()))
                    .map(PmOutsourcingIssueMaterial::getOutsourcingMaterialId)
                    .filter(Objects::nonNull).distinct().toList();
            if (orderMaterialIds.size() != 1) {
                return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_POSITION_ERROR);
            }
            orderMaterialIdByPackingLine.put(material.getMaterialId(), orderMaterialIds.get(0));
        }
        ExecutionBillInfoDto executionBill = new ExecutionBillInfoDto();
        executionBill.setExecutionBillType(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
        executionBill.setExecutionBillId(packing.getOrderId());
        executionBill.setExecutionBillCode(packing.getBillCode());
        executionBill.setExecutionBillCreatorId(packing.getPreparedBy());
        Map<Long, List<AllocatedInventoryRespDto>> allocations =
                outsourcingAllocationQueryService.queryByMaterialLines(
                        order, orderMaterialIdByPackingLine.values(), executionBill);
        // 组装"外层产品信息 + SKU 页签"结构（物料行为 SKU 级，仅含当前行一个页签）
        PmOutsourcingPackingMaterialDetailRespVo material = materials.get(0);
        List<AllocatedInventoryRespDto> rows = allocations.getOrDefault(
                orderMaterialIdByPackingLine.get(material.getMaterialId()), List.of());
        PmOutsourcingWarehouseRespVo result = new PmOutsourcingWarehouseRespVo();
        result.setPdId(material.getPdId());
        result.setPdCode(material.getPdCode());
        result.setPdCnName(material.getPdCnName());
        result.setMeterUnitName(material.getMeterUnitName());
        result.setSupplierName(material.getSupplierName());
        result.setOrderNum(material.getOrderNum());
        result.setShipmentNum(material.getSendNum());
        result.setSkuTabs(List.of(outsourcingAllocationQueryService.buildSkuTab(
                material.getSkuPdId(), material.getSkuPdCode(), rows,
                outsourcingAllocationQueryService.batchManagementEnabled(),
                WmsAllocatedPositionUtil.toBaseDate(packing.getUpdateTime()),
                PcsFlowStateEnum.pendingAfter(packing.getFlowStatus()))));
        outsourcingAllocationQueryService.applyPosition(result, rows, material.getOrderNum());
        return BaseResult.ofSuccess(result);
    }

    @CancelOrderOperateCheck(objClass = PmOutsourcingIssue.class, ids = "#reqVo.sourceOrderId", statusColumn = "bill_status")
    public BaseResult<PmOutsourcingPackingDetailRespVo> initData(PmOutsourcingPackingInitDataReqVo reqVo) {

        PmOutsourcingPackingDetailRespVo detailRespVo = new PmOutsourcingPackingDetailRespVo();
        Long sourceOrderId = reqVo.getSourceOrderId();

        // 添加前置校验
        PmOutsourcingIssue issue = outsourcingIssueService.getById(sourceOrderId);
        if (ObjectUtil.isNull(issue)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_ISSUE_NOT_EXIST);
        }
        if (!BizOrderStatusEnum.EXECUTE.getValue().equals(issue.getBillStatus())
                || Boolean.TRUE.equals(issue.getOrderFreezeStatus())
                || !(PcsFlowStateEnum.AGREED.getCode().equals(issue.getFlowStatus()) || PcsFlowStateEnum.EMPTY.getCode().equals(issue.getFlowStatus()))) {
            return BaseResult.ofFail(PmErrorCode.STATUS_NOT_SUPPORT_CREATE_PACKING_ORDER);
        }
        // 关联销售订单状态
        if (saleStatusCheck(issue.getSaleId(), issue.getSaleType(), issue.getSourceOrderId())) {
            return BaseResult.ofFail(PmErrorCode.SALES_ORDER_STATUS_NOT_SUPPORT);
        }
        // 关联的委外发料单是否生成过委外拣配单
        if (duplicateCheck(issue.getIssueId(), reqVo.getOutsourcingPackingId())) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_PACKING_EXIST);
        }

        // 初始化基础信息
        PmOutsourcingPackingBase base = new PmOutsourcingPackingBase();

        buidBaseInfo(base, sourceOrderId, issue);

        // 从委外订单 运输方案中获取 承运商信息
        fillCarrierInfo(base, issue.getSourceOrderId());

        // 初始化产品信息
        List<PmOutsourcingIssueMaterialRespVo> issueMaterials = outsourcingIssueMaterialService.listMaterialByIssueId(sourceOrderId);

        //获取基于SPU的库存相关信息
        List<Long> pdIds = issueMaterials.stream().filter(item -> item.getIssueMaterialQuantity() != null
                && item.getIssueMaterialQuantity().compareTo(BigDecimal.ZERO) > 0).map(PmOutsourcingIssueMaterial::getPdId).toList();
        List<PdInfoInventory> inventoryList = pdInfoInventoryService.getInventoryByPdIds(pdIds);
        // 产品检验状态
        Map<Long, PdInfoInventory> inventoryMap = inventoryList.stream()
                .collect(Collectors.toMap(PdInfoInventory::getPdId, Function.identity()));

        Map<Long, List<PmOutsourcingIssueMaterial>> skuPdMap = issueMaterials.stream()
                // 过滤：发料数量 > 0 且非 null
                .filter(item -> item.getIssueMaterialQuantity() != null
                        && item.getIssueMaterialQuantity().compareTo(BigDecimal.ZERO) > 0)
                // 防止 skuPdId 为 null 导致 NPE
                .filter(item -> item.getSkuPdId() != null)
                // 按 skuPdId 分组
                .collect(Collectors.groupingBy(PmOutsourcingIssueMaterial::getSkuPdId));
        List<PmOutsourcingPackingMaterialDetailRespVo> materialList = new ArrayList<>();
        for (Map.Entry<Long, List<PmOutsourcingIssueMaterial>> longListEntry : skuPdMap.entrySet()) {
            PmOutsourcingPackingMaterialDetailRespVo material = new PmOutsourcingPackingMaterialDetailRespVo();

            List<PmOutsourcingIssueMaterial> value = longListEntry.getValue();
            PmOutsourcingIssueMaterial pmOutsourcingIssueMaterial = value.get(0);
            BeanUtil.copyProperties(pmOutsourcingIssueMaterial, material);
            material.setMaterialId(IdWorker.getId());
            material.setSpuSnapshotId(pmOutsourcingIssueMaterial.getSpuSnapshotId());
            material.setSkuSnapshotId(pmOutsourcingIssueMaterial.getSkuSnapshotId());
            material.setOrderId(issue.getSourceOrderId());
            material.setSupplierId(pmOutsourcingIssueMaterial.getSupplierId());
            material.setSupplierName(pmOutsourcingIssueMaterial.getSupplierName());

            // 订单数量等于发货数量总和
            BigDecimal orderQuantity = value.stream().map(PmOutsourcingIssueMaterial::getOrderQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
            material.setOrderNum(orderQuantity);

            // 发货数量等于发货数量总和
            BigDecimal sendNum = value.stream().map(PmOutsourcingIssueMaterial::getIssueMaterialQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
            material.setSendNum(sendNum);

            material.setPackingStatus(WmsPackingStatusEnum.UN_PACKING.getValue());

            // 设置出库检验方式及抽检比例
            PdInfoInventory pdInfoInventory = inventoryMap.get(pmOutsourcingIssueMaterial.getPdId());
            if (Objects.nonNull(pdInfoInventory)) {
                Integer outWarehouseType = pdInfoInventory.getOutWarehouseType();
                material.setOutWarehouseType(outWarehouseType);
                if (WmsInspectionTypeEnum.PART_INSPECTION.getValue().equals(outWarehouseType)) {
                    material.setProportion(pdInfoInventory.getOutWarehouseProportion());
                }
            }
            materialList.add(material);
        }

        // 产品缩略图填充
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (PmOutsourcingPackingMaterialDetailRespVo packingMaterialDetailRespVo : materialList) {
            packingMaterialDetailRespVo.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(packingMaterialDetailRespVo.getPdId(), org.apache.commons.lang3.StringUtils.EMPTY));
        }

        // 设置单据检验状态
        base.setCheckStatus(WmsCheckStatusEnum.UN_INSPECTION.getValue());
        if (materialList.stream().allMatch(info ->
                Objects.equals(info.getOutWarehouseType(), WmsInspectionTypeEnum.FREE_INSPECTION.getValue()))) {
            base.setCheckStatus(WmsCheckStatusEnum.EXEMPT_INSPECTION.getValue());
        }
        detailRespVo.setBase(base);
        detailRespVo.setMaterialList(materialList);

        return BaseResult.ofSuccess(detailRespVo);
    }

    private static void buidBaseInfo(PmOutsourcingPackingBase base, Long sourceOrderId, PmOutsourcingIssue issue) {
        base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        base.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        base.setOrderFreezeStatus(Boolean.FALSE);
        base.setSourceOrderId(sourceOrderId);
        base.setSourceOrderCode(issue.getBillCode());
        base.setSourceOrderType(BizSourceBillTypeEnum.OUTSOURCING_ISSUE.getValue());
        base.setSourceOrderPreparedBy(issue.getPreparedBy());
        base.setSourceOrderPreparedName(issue.getPreparedName());
        base.setOutsourceOrderId(issue.getSourceOrderId());
        base.setOutsourceOrderCode(issue.getSourceOrderCode());
        base.setSaleId(issue.getSaleId());
        base.setSaleCode(issue.getSaleCode());
        base.setSaleType(issue.getSaleType());
        base.setSaleCreateBy(issue.getSaleCreateBy());
        base.setSaleCreateName(issue.getSaleCreateName());

        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();
        base.setPreparedBy(originalUser.getUserId());
        base.setPreparedName(originalUser.getRealName());

        base.setCreateBy(originalUser.getUserId());
        base.setCreateName(originalUser.getRealName());
        base.setCreateTime(new Date());
    }

    private void fillCarrierInfo(PmOutsourcingPackingBase base, Long sourceOrderId) {
        BaseResult<List<BizOrderTransPlanCard>> result = outsourcingOrderService.getTransPlanById(sourceOrderId);
        if (!result.isSuccess()) {
            return;
        }

        List<BizOrderTransPlanCard> cards = result.getData();
        if (CollUtil.isEmpty(cards)) {
            return;
        }

        List<BizOrderTransPlan> plans = cards.get(0).getTransPlans();
        if (CollUtil.isEmpty(plans)) {
            return;
        }

        BizOrderTransPlan plan = plans.get(0);
        base.setCarrierId(plan.getCarrierId());
        base.setCarrierName(plan.getCarrierName());
    }

    @CancelOrderOperateCheck(objClass = PmOutsourcingIssue.class, ids = "#updateReq.base.sourceOrderId", statusColumn = "bill_status")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> insert(PmOutsourcingPackingUpsertVo updateReq) {
        PmOutsourcingPackingBase base = updateReq.getBase();
        // 校验
        // 关联销售订单状态
        if (saleStatusCheck(base.getSaleId(), base.getSaleType(), base.getOutsourceOrderId())) {
            return BaseResult.ofFail(PmErrorCode.SALES_ORDER_STATUS_NOT_SUPPORT);
        }
        // 关联的委外发料单是否生成过委外拣配单
        if (duplicateCheck(base.getSourceOrderId(), base.getOrderId())) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_PACKING_EXIST);
        }
        //校验状态必须为跳过检验/免检/已通过，才能打包裹
        if (CollUtil.isNotEmpty(updateReq.getParcelGroupList())
                && (WmsCheckStatusEnum.UN_INSPECTION.getValue().equals(base.getCheckStatus())
                || WmsCheckStatusEnum.SUBMITTED_INSPECTION.getValue().equals(base.getCheckStatus()))) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_UN_TESTED);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();

        long packingId = IdWorker.getId();
        base.setOrderId(packingId);
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OUTSOURCING_PACKING, BizSourceBillTypeEnum.OUTSOURCING_PACKING,
                packingId, base.getBillCode(), user.getOrgId(), user.getTenantId());
        base.setBillCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        base.setOrgId(user.getOrgId());
        base.setCreateTime(new Date());
        baseMapper.insert(base);

        // 产品信息
        List<PmOutsourcingPackingMaterial> meterialList = saveNewMeterilasAndPackageInfos(updateReq, packingId);

        // 保存物料信息
        outsourcingPackingMaterialService.saveBatch(meterialList);

        // 溯源信息
        wmsOrderTraceService.insert(BizSourceBillTypeEnum.OUTSOURCING_PACKING, base.getOrderId(),
                base.getBillCode(), base.getSourceOrderId());

        // 增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(packingId, base.getBillCode(), updateReq.getWmsOrderRemark());

        return BaseResult.ofSuccess(packingId);
    }

    @NotNull
    private List<PmOutsourcingPackingMaterial> saveNewMeterilasAndPackageInfos(PmOutsourcingPackingUpsertVo updateReq, long packingId) {
        List<PmOutsourcingPackingMaterial> meterialList = updateReq.getMeterialList();
        for (PmOutsourcingPackingMaterial material : meterialList) {
            material.setPackingId(packingId);
        }

        // 包裹信息新增
        if (CollUtil.isNotEmpty(updateReq.getParcelGroupList())) {
            List<PmOutsourcingPackingParcelGroup> packingParcelGroups = new ArrayList<>();
            List<PmOutsourcingPackingParcel> packingParcels = new ArrayList<>();
            Map<Long, List<PmOutsourcingPackingParcelGroupRelationResp>> relationMap = new HashMap<>();
            Map<Long, Integer> groupCopyNumMap = new HashMap<>();

            // 对新增包裹组、包裹及产品关联信息进行组装
            fillParcelGroupAndParcel(updateReq, packingId, packingParcelGroups, groupCopyNumMap, packingParcels, relationMap);

            // 新增包装信息
            outsourcingPackingParcelGroupService.saveBatch(packingParcelGroups);
            // 新增包裹信息
            outsourcingPackingParcelService.saveBatch(packingParcels);

            // 新增物料与包装关联信息
            outsourcingPackingParcelGroupRelationService.insertRelation(groupCopyNumMap, meterialList, relationMap);
        }
        return meterialList;
    }

    private static void fillParcelGroupAndParcel(PmOutsourcingPackingUpsertVo updateReq,
                                                 long packingId,
                                                 List<PmOutsourcingPackingParcelGroup> packingParcelGroups,
                                                 Map<Long, Integer> groupCopyNumMap,
                                                 List<PmOutsourcingPackingParcel> packingParcels,
                                                 Map<Long, List<PmOutsourcingPackingParcelGroupRelationResp>> relationMap) {
        if (CollUtil.isNotEmpty(updateReq.getParcelGroupList())) {
            List<PmOutsourcingPackingParcelGroupUpsertVo> parcelGroups = updateReq.getParcelGroupList().stream()
                    .sorted(Comparator.comparingInt(PmOutsourcingPackingParcelGroupUpsertVo::getSort)).toList();
            AtomicInteger atomicInteger = new AtomicInteger(0);
            for (PmOutsourcingPackingParcelGroupUpsertVo packingParcel : parcelGroups) {
                // 对包裹组重新组装
                PmOutsourcingPackingParcelGroup packingParcelGroup = new PmOutsourcingPackingParcelGroup();
                BeanUtil.copyProperties(packingParcel, packingParcelGroup);
                long parcelGroupId = IdWorker.getId();
                packingParcelGroup.setParcelGroupId(parcelGroupId);
                packingParcelGroup.setPackingId(packingId);
                if (ObjectUtil.isNotNull(packingParcelGroup.getHeight()) && ObjectUtil.isNotNull(packingParcelGroup.getWidth())
                        && ObjectUtil.isNotNull(packingParcelGroup.getLength())) {
                    BigDecimal volume = packingParcelGroup.getWidth().multiply(packingParcelGroup.getLength())
                            .multiply(packingParcelGroup.getHeight()).divide(NumberConstants.DECIMAL_ONE_BILLION);
                    packingParcelGroup.setVolume(volume.toPlainString());
                }
                packingParcelGroups.add(packingParcelGroup);
                groupCopyNumMap.put(parcelGroupId, packingParcelGroup.getParcelGroupCopyNum());

                // 组装新包裹
                Integer parcelGroupCopyNum = packingParcelGroup.getParcelGroupCopyNum();
                for (int i = 0; i < parcelGroupCopyNum; i++) {
                    PmOutsourcingPackingParcel parcel = new PmOutsourcingPackingParcel();
                    parcel.setParcelGroupId(packingParcelGroup.getParcelGroupId());
                    parcel.setParcelCode("包裹" + atomicInteger.incrementAndGet());
                    packingParcels.add(parcel);
                }

                // 组装产品关联信息
                if (CollUtil.isNotEmpty(packingParcel.getRelations())) {
                    relationMap.put(packingParcelGroup.getParcelGroupId(), packingParcel.getRelations());
                }
            }
        }
    }

    private boolean saleStatusCheck(Long saleId, Integer saleType, Long outsourcingOrderId) {
        if (ObjectUtil.isNull(saleId) || ObjectUtil.isNull(saleType)) {
            return false;
        }
        // 对应的委外订单的源单必须是供货计划单才需要校验
        if (outsourcingOrderService.masterBill(outsourcingOrderId)) {
            // 判断出口/内销订单
            Integer saleInfoStatus = bizSaleOrderService.getSaleOrderStatus(saleId, saleType);
            if (BizOrderStatusEnum.CLOSED.getValue().equals(saleInfoStatus) && !BizOrderStatusEnum.TO_CLOSE.getValue().equals(saleInfoStatus)) {
                return true;
            }
        }
        return false;
    }

    private boolean duplicateCheck(Long sourceOrderId, Long outsourcingPackingOrderId) {
        LambdaQueryWrapper<PmOutsourcingPackingBase> eq = new LambdaQueryWrapper<PmOutsourcingPackingBase>()
                .eq(PmOutsourcingPackingBase::getSourceOrderId, sourceOrderId)
                .eq(PmOutsourcingPackingBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        if (!BizCommonCheckUtils.isNewOrder(outsourcingPackingOrderId)) {
            eq.ne(PmOutsourcingPackingBase::getOrderId, outsourcingPackingOrderId);
        }
        List<PmOutsourcingPackingBase> packingBases = baseMapper.selectList(eq);

        if (CollUtil.isNotEmpty(packingBases)) {
            return true;
        }
        return false;
    }

    @CancelOrderOperateCheck(objClass = PmOutsourcingPackingBase.class, ids = "#updateReq.base.orderId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingPackingBase.class, ids = "#updateReq.base.orderId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> update(PmOutsourcingPackingUpsertVo updateReq) {
        PmOutsourcingPackingBase base = updateReq.getBase();
        PmOutsourcingPackingBase packingBase = baseMapper.selectById(base.getOrderId());
        if (ObjectUtil.isNull(packingBase)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_PACKING_NOT_EXIST);
        }

        //校验状态必须为跳过检验/免检/已通过，才能打包裹
        if (CollUtil.isNotEmpty(updateReq.getParcelGroupList())
                && (WmsCheckStatusEnum.UN_INSPECTION.getValue().equals(base.getCheckStatus())
                || WmsCheckStatusEnum.SUBMITTED_INSPECTION.getValue().equals(base.getCheckStatus()))) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_UN_TESTED);
        }

        // 如果切换了源单，需要做一下逻辑判断
        if (ObjectUtil.notEqual(base.getSourceOrderId(), packingBase.getSourceOrderId())) {
            // 关联销售订单状态
            if (saleStatusCheck(base.getSaleId(), base.getSaleType(), base.getOutsourceOrderId())) {
                return BaseResult.ofFail(PmErrorCode.SALES_ORDER_STATUS_NOT_SUPPORT);
            }
            // 关联的委外发料单是否生成过委外拣配单
            if (duplicateCheck(base.getSourceOrderId(), packingBase.getOrderId())) {
                return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_PACKING_EXIST);
            }
        }

        packingBase.setBillDate(base.getBillDate());
        packingBase.setInstanceId(base.getInstanceId());
        packingBase.setCooperationBy(base.getCooperationBy());
        packingBase.setCheckStatus(base.getCheckStatus());
        packingBase.setRemark(base.getRemark());
        packingBase.setPreparedBy(base.getPreparedBy());
        packingBase.setPreparedName(base.getPreparedName());

        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();
        packingBase.setUpdateBy(originalUser.getUserId());
        packingBase.setUpdateTime(new Date());
        if (Objects.isNull(base.getCooperationBy())) {
            packingBase.setCooperationBy(NumberConstants.LONG_ZERO);
        }

        // 如果切换了源单，产品需要重新关联
        if (ObjectUtil.notEqual(base.getSourceOrderId(), packingBase.getSourceOrderId())) {
            packingBase.setSourceOrderId(base.getSourceOrderId());
            packingBase.setSourceOrderCode(base.getSourceOrderCode());
            packingBase.setSourceOrderType(base.getSourceOrderType());
            packingBase.setSourceOrderPreparedBy(base.getSourceOrderPreparedBy());
            packingBase.setSourceOrderPreparedName(base.getSourceOrderPreparedName());
            // 删除历史关联关系
            outsourcingPackingParcelGroupService.deleteAllParcelAndParcelGroupByOrderIds(Collections.singletonList(packingBase.getOrderId()));
            outsourcingPackingMaterialService.deleteAllMaterialByOrderIds(Collections.singletonList(packingBase.getOrderId()));
            // 删除溯源信息
            wmsOrderTraceService.delete(packingBase.getOrderId());
            // 新增新的产品信息和包装信息
            List<PmOutsourcingPackingMaterial> materialList = saveNewMeterilasAndPackageInfos(updateReq, packingBase.getOrderId());
            outsourcingPackingMaterialService.saveOrUpdateBatch(materialList);
            // 更新溯源信息
            wmsOrderTraceService.insert(BizSourceBillTypeEnum.OUTSOURCING_PACKING, base.getOrderId(),
                    base.getBillCode(), base.getSourceOrderId());

        } else {
            //
            List<PmOutsourcingPackingParcelGroup> packingParcelGroups = new ArrayList<>();
            List<PmOutsourcingPackingParcel> packingParcels = new ArrayList<>();
            Map<Long, List<PmOutsourcingPackingParcelGroupRelationResp>> relationMap = new HashMap<>();
            Map<Long, Integer> groupCopyNumMap = new HashMap<>();
            if (CollUtil.isNotEmpty(updateReq.getParcelGroupList())) {
                List<PmOutsourcingPackingParcelGroupUpsertVo> parcelGroups = updateReq.getParcelGroupList().stream()
                        .sorted(Comparator.comparingInt(PmOutsourcingPackingParcelGroupUpsertVo::getSort)).toList();
                AtomicInteger atomicInteger = new AtomicInteger(0);
                for (PmOutsourcingPackingParcelGroupUpsertVo packingParcel : parcelGroups) {
                    // 对包裹组重新组装
                    buildPackingParcelGroupAndRelation(packingParcel, packingParcelGroups, groupCopyNumMap, atomicInteger, packingParcels, relationMap);
                }
                //更新包裹组、包裹信息
                outsourcingPackingParcelGroupService.resetParcelGroupAndParcel(base.getOrderId(), packingParcelGroups, packingParcels);

                // 更新物料与包裹的关联关系
                List<PmOutsourcingPackingMaterial> materialList = outsourcingPackingMaterialService.getPackingMaterials(base.getOrderId());
                outsourcingPackingParcelGroupRelationService.updateRelations(relationMap, groupCopyNumMap, materialList);

                // 更新产品信息
                outsourcingPackingMaterialService.updateBatchById(materialList);
            } else {
                // 清空了历史包裹组信息
                outsourcingPackingParcelGroupService.deleteAllParcelAndParcelGroupByOrderIds(Collections.singletonList(packingBase.getOrderId()));
                outsourcingPackingMaterialService.rollBackMaterials(packingBase.getOrderId());
            }

        }
        baseMapper.updateById(packingBase);

        return BaseResult.ofSuccess(base.getOrderId());
    }

    private static void buildPackingParcelGroupAndRelation(PmOutsourcingPackingParcelGroupUpsertVo packingParcel,
                                                           List<PmOutsourcingPackingParcelGroup> packingParcelGroups,
                                                           Map<Long, Integer> groupCopyNumMap,
                                                           AtomicInteger atomicInteger,
                                                           List<PmOutsourcingPackingParcel> packingParcels,
                                                           Map<Long, List<PmOutsourcingPackingParcelGroupRelationResp>> relationMap) {
        PmOutsourcingPackingParcelGroup packingParcelGroup = new PmOutsourcingPackingParcelGroup();
        BeanUtil.copyProperties(packingParcel, packingParcelGroup);
        long parcelGroupId = IdWorker.getId();
        packingParcelGroup.setParcelGroupId(parcelGroupId);
        if (ObjectUtil.isNotNull(packingParcelGroup.getHeight()) && ObjectUtil.isNotNull(packingParcelGroup.getWidth())
                && ObjectUtil.isNotNull(packingParcelGroup.getLength())) {
            BigDecimal volume = packingParcelGroup.getWidth().multiply(packingParcelGroup.getLength())
                    .multiply(packingParcelGroup.getHeight()).divide(NumberConstants.DECIMAL_ONE_BILLION);
            packingParcelGroup.setVolume(volume.toPlainString());
        }
        packingParcelGroups.add(packingParcelGroup);
        groupCopyNumMap.put(parcelGroupId, packingParcelGroup.getParcelGroupCopyNum());

        // 组装新包裹
        Integer parcelGroupCopyNum = packingParcelGroup.getParcelGroupCopyNum();
        for (int i = 0; i < parcelGroupCopyNum; i++) {
            PmOutsourcingPackingParcel parcel = new PmOutsourcingPackingParcel();
            parcel.setParcelGroupId(packingParcelGroup.getParcelGroupId());
            parcel.setParcelCode("包裹" + atomicInteger.incrementAndGet());
            packingParcels.add(parcel);
        }

        // 组装产品关联信息
        if (CollUtil.isNotEmpty(packingParcel.getRelations())) {
            relationMap.put(packingParcelGroup.getParcelGroupId(), packingParcel.getRelations());
        }
    }


    /**
     * 提交委外拣配单。
     *
     * <p>先执行单据编辑保存与全打包、数量一致、状态校验，全部通过后置单据为执行中
     * 并发起审批流；审批通过触发动作 7 确认拣货 Saga。</p>
     *
     * @param updateReq 委外拣配单保存请求
     * @return 提交结果
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingPackingBase.class, ids = "#updateReq.base.orderId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingPackingBase.class, ids = "#updateReq.base.orderId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> submit(PmOutsourcingPackingUpsertVo updateReq) {
        // 1. 前置校验
        BaseResult<Long> result = prdCheck(updateReq);
        if (Objects.nonNull(result)) {
            // 前置回滚
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return result;
        }
        Long orderId = updateReq.getBase().getOrderId();
        // 提交前按委外订单分配事实反查仓库，校验是否处于盘点期间（全盘与按商品盘点同口径整仓锁定），
        // 命中直接拦截，避免审批通过后拣货 Saga 在 WMS 侧被 51014 拒绝滞留执行中
        PmOutsourcingPackingBase packingBase = getById(orderId);
        if (Objects.nonNull(packingBase)) {
            outsourcingAllocationQueryService.checkOrderAllocationStocktakeGuard(
                    outsourcingOrderService.getById(packingBase.getOutsourceOrderId()));
        }

        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();
        // 修改当前单据状态
        LambdaUpdateWrapper<PmOutsourcingPackingBase> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .set(PmOutsourcingPackingBase::getFlowStatus, PcsFlowStateEnum.PENDING.getCode())
                .set(PmOutsourcingPackingBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(PmOutsourcingPackingBase::getUpdateBy, originalUser.getUserId())
                .set(PmOutsourcingPackingBase::getUpdateTime, new Date())
                .eq(PmOutsourcingPackingBase::getOrderId, orderId);
        update(updateWrapper);

        // 提交审批
        processOperation.createProcess(buildPcsSubmitParam(orderId))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(PmOutsourcingPackingBase::getFlowStatus)
                .start();
        return BaseResult.ofSuccess();
    }


    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmOutsourcingPackingBase.class, ids = "#orderId", statusColumn = "bill_status")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OUTSOURCING_PACKING, operateType = BizOrderOperateTypeEnum.APPROVAL_AGREE, ids = "#orderId")
    public PcsBizEventResult approved(Long orderId) {
        PmOutsourcingPackingBase packingBase = baseMapper.selectById(orderId);
        if (ObjectUtil.isNull(packingBase)) {
            return PcsBizEventResult.fail(PmErrorCode.PM_OUTSOURCING_PACKING_NOT_EXIST);
        }
        // 已有活动 Saga 时按幂等成功返回，避免流程重触发重复登记
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue(), orderId)) {
            return PcsBizEventResult.success();
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 审核事务内登记两步骤 Saga（动作 7 拣货 -> ERP 完成），提交后再驱动 WMS 确认拣货
        outsourcingPackingWmsService.registerConfirmPick(packingBase, user.getUserId());
        return PcsBizEventResult.success();
    }

    /**
     * 新两步链路完成处理：动作 7 已成功，按登记快照旧状态 CAS 完成拣配单状态收尾。
     *
     * <p>CAS 只比对单据状态快照：审批触发器执行后流程引擎会把 flow_status 推进为
     * 已通过/无流程（AGREED/EMPTY），与登记快照的“审批中”必然不一致，不能作为 CAS 条件。</p>
     *
     * @param context 审核登记时固化的完成上下文
     */
    public void finishApproved(OutsourcingPackingSagaContext context) {
        Integer targetFlowStatus = context.getTargetFlowStatus();
        if (targetFlowStatus == null) {
            PmOutsourcingPackingBase current = baseMapper.selectById(context.getOrderId());
            targetFlowStatus = BizCommonCheckUtils.stableApprovalStatus(current == null ? null : current.getInstanceId());
        }
        boolean updated = update(new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .set(PmOutsourcingPackingBase::getFlowStatus, targetFlowStatus)
                .set(PmOutsourcingPackingBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(PmOutsourcingPackingBase::getUpdateBy, context.getOperatorId())
                .set(PmOutsourcingPackingBase::getUpdateTime, new Date())
                .eq(PmOutsourcingPackingBase::getOrderId, context.getOrderId())
                .eq(PmOutsourcingPackingBase::getBillStatus, context.getBillStatus()));
        if (!updated) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmOutsourcingPackingBase.class, ids = "#orderId", statusColumn = "bill_status")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OUTSOURCING_PACKING, operateType = BizOrderOperateTypeEnum.APPROVAL_REJECT, ids = "#orderId")
    public PcsBizEventResult rejected(Long orderId) {
        PmOutsourcingPackingBase packingBase = baseMapper.selectById(orderId);
        if (ObjectUtil.isNull(packingBase)) {
            return PcsBizEventResult.fail(PmErrorCode.PM_OUTSOURCING_PACKING_NOT_EXIST);
        }

        // 修改单据状态以及审核状态
        LambdaUpdateWrapper<PmOutsourcingPackingBase> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .set(PmOutsourcingPackingBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(PmOutsourcingPackingBase::getFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .set(PmOutsourcingPackingBase::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .set(PmOutsourcingPackingBase::getUpdateTime, new Date())
                .eq(PmOutsourcingPackingBase::getOrderId, orderId);
        update(updateWrapper);

        return PcsBizEventResult.success();
    }

    @Transactional(rollbackFor = Exception.class)
    /**
     * 取消提交委外拣配单。
     *
     * <p>有审批流单据要求处于审批中；无审批流单据（flow_status=EMPTY）没有流程实例可取消，
     * 仅执行中（Saga 已终态失败或未登记）允许撤回，已完成的历史单据不放行。</p>
     *
     * @param orderId 委外拣配单id
     * @return 取消提交结果
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingPackingBase.class, ids = "#orderId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingPackingBase.class, ids = "#orderId")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OUTSOURCING_PACKING, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#orderId")
    public BaseResult<Object> cancelSubmit(Long orderId) {
        // 1. 校验单据存在与可撤回状态：无审批流单据放行 EMPTY+执行中，有审批流单据仅放行审批中
        PmOutsourcingPackingBase packingBase = baseMapper.selectById(orderId);
        if (ObjectUtil.isNull(packingBase)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_PACKING_NOT_EXIST);
        }

        // 2. 无审批流单据提交后 flow_status 为 EMPTY 且没有流程实例可取消：
        // 仅执行中（Saga 已终态失败或未登记）允许撤回，已完成的历史单据不放行
        boolean noApproveFlowBill = Objects.equals(packingBase.getFlowStatus(), PcsFlowStateEnum.EMPTY.getCode());
        if (!noApproveFlowBill) {
            if (!Objects.equals(packingBase.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
            }
        } else if (!Objects.equals(packingBase.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }
        // 3. WMS 结果未知或 Saga 未终态时禁止撤回，避免重复登记拣配
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue(), orderId)) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }

        // 4. 有审批流单据取消流程实例后重置单据状态
        if (!noApproveFlowBill) {
            BaseResult<Object> cancel = processOperation.cancel(orderId);
            if (!cancel.isSuccess()) {
                return cancel;
            }
        }

        LambdaUpdateWrapper<PmOutsourcingPackingBase> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .set(PmOutsourcingPackingBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(PmOutsourcingPackingBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(PmOutsourcingPackingBase::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .set(PmOutsourcingPackingBase::getUpdateTime, new Date())
                .eq(PmOutsourcingPackingBase::getOrderId, orderId);
        update(updateWrapper);

        return BaseResult.ofSuccess();
    }

    @CancelOrderOperateCheck(objClass = PmOutsourcingPackingBase.class, ids = "#orderId", statusColumn = "bill_status")
    public BaseResult<Object> checkDelete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofSuccess();
        }
        List<PmOutsourcingPackingBase> packingBases = listByIds(ids);
        // 状态判断
        if (!packingBases.stream()
                .allMatch(item -> Objects.equals(item.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        && PcsFlowStateEnum.NONE_COMMIT.getCode().equals(item.getFlowStatus()))) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_PACKING_FLOW_STATE_ERROR);
        }

        // 判断是否存在下游单据，如果存在不允许删除
        if (wmsOutQualityInspectionService.isOutQualityInspection(ids)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_PACKING_HAS_INSPECTION);
        }
        return BaseResult.ofSuccess();
    }


    @CancelOrderOperateCheck(objClass = PmOutsourcingPackingBase.class, ids = "#orderId", statusColumn = "bill_status")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        BaseResult<Object> baseResult = checkDelete(ids);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }

        // 删除包裹组及包裹信息
        outsourcingPackingParcelGroupService.deleteAllParcelAndParcelGroupByOrderIds(ids);
        // 删除物料信息
        outsourcingPackingMaterialService.deleteAllMaterialByOrderIds(ids);

        // 删除基础信息
        baseMapper.deleteByIds(ids);

        // 删除溯源信息
        wmsOrderTraceService.delete(ids);

        // 删除内部备注信息
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
        return BaseResult.ofSuccess();
    }


    private PcsSubmitParam buildPcsSubmitParam(Long orderId) {
        PmOutsourcingPackingBase packingBase = baseMapper.selectById(orderId);
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(packingBase.getInstanceId());
        p.setFormId(packingBase.getOrderId());
        p.setFormCode(packingBase.getBillCode());
        p.setPreparedBy(packingBase.getPreparedBy());
        p.setPreparedName(packingBase.getPreparedName());
        p.setBillDate(packingBase.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
        p.setBizFormData(packingBase);
        return p;
    }

    private BaseResult<Long> prdCheck(PmOutsourcingPackingUpsertVo updateReq) {
        PmOutsourcingPackingBase base = updateReq.getBase();
        Long orderId = base.getOrderId();
        if (BizCommonCheckUtils.isNewOrder(base.getOrderId())) {
            BaseResult<Long> insertResult = insert(updateReq);
            if (!insertResult.isSuccess()) {
                return insertResult;
            }
            orderId = insertResult.getData();
        } else {
            BaseResult<Long> updateResult = update(updateReq);
            if (!updateResult.isSuccess()) {
                return updateResult;
            }
        }

        // 所有商品信息必须为全打包
        PmOutsourcingPackingBase packingBase = baseMapper.selectById(orderId);
        List<PmOutsourcingPackingMaterial> packingMaterials = outsourcingPackingMaterialService.getPackingMaterials(orderId);
        Set<Integer> collect = packingMaterials.stream()
                .map(PmOutsourcingPackingMaterial::getPackingStatus).collect(Collectors.toSet());
        if (collect.contains(WmsPackingStatusEnum.UN_PACKING.getValue())
                || collect.contains(WmsPackingStatusEnum.PART_PACKING.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_MUST_ALL_PACKED);
        }
        // 校验产品发货数量和打包数量必须是一致的才能提交
        if (packingMaterials.stream().anyMatch(item -> item.getSendNum().compareTo(item.getPackingNum()) != 0)) {
            return BaseResult.ofFail(WmsErrorCode.PARCEL_PRODUCT_PACK_NUMBER_ERROR);
        }
        // 校验单据状态不能是已完成状态
        if (packingBase.getBillStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())
                || packingBase.getBillStatus().equals(BizOrderStatusEnum.EXECUTE.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_ALLOWED_SUBMIT);
        }
        return null;
    }

    /**
     * 委外拣配单送检，按拣配物料行生成出库检验单。
     *
     * <p>组织开启批次管理时按 WMS 分配事实把物料数量按 系统批次+外部批次 拆为多行批次行，
     * 批次字段只读快照落库；批次关闭或分配明细缺失时保持 SKU 单行。</p>
     *
     * @param idList 委外拣配单 id 集合
     * @return 送检是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> inspection(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_NOT_EXIST);
        }
        List<PmOutsourcingPackingBase> packingBases = baseMapper
                .selectList(new LambdaQueryWrapper<PmOutsourcingPackingBase>().in(PmOutsourcingPackingBase::getOrderId, idList));
        if (!ObjectUtil.equals(packingBases.size(), idList.size())) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_PACKING_DATA_ERROR);
        }
        List<Integer> list = packingBases.stream()
                .map(PmOutsourcingPackingBase::getCheckStatus)
                .filter(checkStatus -> checkStatus.equals(WmsCheckStatusEnum.UN_INSPECTION.getValue())).toList();
        if (!ObjectUtil.equals(packingBases.size(), list.size())) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_PACKING_NOT_ALLOWED_INSPECTION);
        }

        // 构建出库检验单数据
        List<PmOutsourcingPackingMaterialDetailRespVo> allPackingMaterials = outsourcingPackingMaterialService.getPackingMaterialsDetailList(idList);
        Map<Long, List<PmOutsourcingPackingMaterialDetailRespVo>> orderMaterialsMap =
                allPackingMaterials.stream().collect(Collectors.groupingBy(PmOutsourcingPackingMaterialDetailRespVo::getPackingId));

        List<WmsOutQualityInspectionVo> inspectionVos = new ArrayList<>();
        for (PmOutsourcingPackingBase packingBase : packingBases) {
            packingBase.setCheckStatus(WmsCheckStatusEnum.SUBMITTED_INSPECTION.getValue());

            WmsOutQualityInspectionVo inspectionVo = new WmsOutQualityInspectionVo();
            //出库检验单基础信息
            WmsOutQualityInspection inspection = new WmsOutQualityInspection();
            inspection.setInspectionId(IdWorker.getId());
            inspection.setSourceBillType(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
            inspection.setSourceInspectionId(packingBase.getOrderId());
            inspectionVo.setInspection(inspection);

            //出库检验单源制单人信息
            WmsOutQualityInspectionSourceProducer sourceProducer = new WmsOutQualityInspectionSourceProducer();
            sourceProducer.setSourceBillUserId(packingBase.getPreparedBy());
            sourceProducer.setSourceBillUserName(packingBase.getPreparedName());
            inspectionVo.setProducers(CollUtil.newArrayList(sourceProducer));

            List<PmOutsourcingPackingMaterialDetailRespVo> packingMaterials = orderMaterialsMap.get(packingBase.getOrderId());
            // 组织开启批次管理时按 WMS 分配事实拆批次行，与仓库仓位查看弹窗同口径（按本拣配单执行收敛）
            Map<String, List<AllocatedInventoryRespDto>> allocationsBySku = outsourcingAllocationQueryService.batchManagementEnabled()
                    ? loadInspectionAllocationsBySku(packingBase, packingMaterials)
                    : Map.of();
            List<WmsOutQualityInspectionProduct> spuList = Lists.newArrayList();
            for (PmOutsourcingPackingMaterialDetailRespVo packingMaterial : packingMaterials) {
                buildWmsOutQualityInspectionProduct(spuList, packingBase, packingMaterial, allocationsBySku);
            }
            inspectionVo.setProducts(spuList);
            inspectionVos.add(inspectionVo);
        }

        //修改拣配包装单状态
        updateBatchById(packingBases);

        return outQualityInspectionService.generateWmsOutQualityInspection(inspectionVos);
    }

    /**
     * 送检批次拆行按拣配物料 SKU 归组委外订单物料行的 WMS 分配明细。
     *
     * <p>委外分配挂在委外订单物料行（发料占用）名下，lineKey 即 {@code outsourcingMaterialId}；
     * 查询按本拣配单执行单据收敛，与仓库仓位查看弹窗同口径，先由来源发料单的物料行建立
     * SKU 与分配行的对应，再整单一次查询。</p>
     *
     * @param packingBase      委外拣配单
     * @param packingMaterials 委外拣配物料行
     * @return SKU 键（pdId:skuPdId）对应的分配明细
     */
    private Map<String, List<AllocatedInventoryRespDto>> loadInspectionAllocationsBySku(
            PmOutsourcingPackingBase packingBase, List<PmOutsourcingPackingMaterialDetailRespVo> packingMaterials) {
        if (packingBase.getOutsourceOrderId() == null || packingBase.getSourceOrderId() == null) {
            return Map.of();
        }
        PmOutsourcingOrder order = outsourcingOrderService.getById(packingBase.getOutsourceOrderId());
        if (order == null) {
            return Map.of();
        }
        // pdId、skuPdId 是快照关联字段，必须走带快照 join 的查询，MyBatis-Plus 原生 list 查不出会恒为 null
        List<PmOutsourcingIssueMaterialRespVo> issueMaterials = outsourcingIssueMaterialService
                .listSnapshotMaterialByIssueId(packingBase.getSourceOrderId());
        Set<Long> lineIds = issueMaterials.stream().map(PmOutsourcingIssueMaterial::getOutsourcingMaterialId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<String> packingSkuKeys = packingMaterials.stream()
                .map(material -> material.getPdId() + ":" + material.getSkuPdId())
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (lineIds.isEmpty() || packingSkuKeys.isEmpty()) {
            return Map.of();
        }
        // 按本拣配单执行收敛：分配写入时的执行单据即委外拣配单，收敛后为本次送检的分配事实
        ExecutionBillInfoDto executionBill = new ExecutionBillInfoDto();
        executionBill.setExecutionBillType(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
        executionBill.setExecutionBillId(packingBase.getOrderId());
        executionBill.setExecutionBillCode(packingBase.getBillCode());
        executionBill.setExecutionBillCreatorId(packingBase.getPreparedBy());
        Map<Long, List<AllocatedInventoryRespDto>> byLine =
                outsourcingAllocationQueryService.queryByMaterialLines(order, lineIds, executionBill);
        Map<String, List<AllocatedInventoryRespDto>> bySku = new HashMap<>();
        for (PmOutsourcingIssueMaterialRespVo issueMaterial : issueMaterials) {
            String skuKey = issueMaterial.getPdId() + ":" + issueMaterial.getSkuPdId();
            if (issueMaterial.getOutsourcingMaterialId() == null || !packingSkuKeys.contains(skuKey)) {
                continue;
            }
            List<AllocatedInventoryRespDto> rows = byLine.getOrDefault(issueMaterial.getOutsourcingMaterialId(), List.of());
            bySku.computeIfAbsent(skuKey, ignored -> new ArrayList<>()).addAll(rows);
        }
        return bySku;
    }

    /**
     * 构建出库检验单产品与 SKU 行数据。
     *
     * <p>组织开启批次管理时按 WMS 分配事实把物料数量按 系统批次+外部批次 拆为多行，
     * 批次字段只读快照落库，拆行规则由
     * {@link WmsOutQualityInspectionService#splitInspectionSkuRowsByAllocation}
     * 统一实现（按占比分摊、不做数量强平校验，兼容委外分批发料/拣配）；
     * 批次管理关闭或分配明细缺失时保持单行，批次字段留空。</p>
     *
     * @param spuList         出库检验单产品集合（逐产品追加）
     * @param packingBase     委外拣配单
     * @param productInfo     委外拣配物料行
     * @param allocationsBySku SKU 键（pdId:skuPdId）对应的 WMS 分配明细（批次关闭时为空 Map）
     */
    private void buildWmsOutQualityInspectionProduct(List<WmsOutQualityInspectionProduct> spuList,
                                                     PmOutsourcingPackingBase packingBase,
                                                     PmOutsourcingPackingMaterialDetailRespVo productInfo,
                                                     Map<String, List<AllocatedInventoryRespDto>> allocationsBySku) {
        WmsOutQualityInspectionProduct product = new WmsOutQualityInspectionProduct();
        product.setId(IdWorker.getId());
        product.setSpuSnapshotId(productInfo.getSpuSnapshotId());
        product.setPackingProductId(productInfo.getMaterialId());
        product.setOutWarehouseType(productInfo.getOutWarehouseType());
        product.setSourceBillId(packingBase.getOrderId());
        product.setSourceBillCode(packingBase.getBillCode());
        WmsOutQualityInspectionProductSku template = new WmsOutQualityInspectionProductSku();
        template.setInspectionProductId(product.getId());
        template.setSkuSnapshotId(productInfo.getSkuSnapshotId());
        template.setProportion(productInfo.getProportion());
        template.setOrderNum(productInfo.getSendNum());
        template.setShipmentQuantityNum(productInfo.getSendNum());
        List<AllocatedInventoryRespDto> allocations =
                allocationsBySku.get(productInfo.getPdId() + ":" + productInfo.getSkuPdId());
        List<WmsOutQualityInspectionProductSku> skuList = CollUtil.isNotEmpty(allocations)
                ? outQualityInspectionService.splitInspectionSkuRowsByAllocation(template, allocations)
                : CollUtil.newArrayList(template);
        product.setSkuList(skuList);
        spuList.add(product);
    }


    public void updateQualifiedNum(WmsPackingInspectionReq req) {
        List<PmOutsourcingPackingMaterial> packingMaterials = outsourcingPackingMaterialService.getPackingMaterials(req.getPackingId());
        List<WmsPackingInspectionReq.PdQualifiedNum> pdIdAndQualifiedNum = req.getPdIdAndQualifiedNum();
        Map<Long, BigDecimal> map = pdIdAndQualifiedNum.stream().collect(Collectors
                .toMap(WmsPackingInspectionReq.PdQualifiedNum::getPackingProductId,
                        WmsPackingInspectionReq.PdQualifiedNum::getQualifiedNum));

        //过滤处产品需要修改的参数
        List<PmOutsourcingPackingMaterial> needUpdateEntities = packingMaterials.stream()
                .filter(item -> map.containsKey(item.getMaterialId())).toList();

        for (PmOutsourcingPackingMaterial product : needUpdateEntities) {
            if (ObjectUtil.isNotNull(product.getQualifiedNum())) {
                if (product.getQualifiedNum().compareTo(product.getSendNum()) < 0) {
                    BigDecimal add = product.getQualifiedNum().add(map.get(product.getMaterialId()));
                    product.setQualifiedNum(add);
                }
            } else {
                product.setQualifiedNum(map.get(product.getMaterialId()));
            }
        }
        outsourcingPackingMaterialService.updateBatchById(needUpdateEntities);
    }

    public void updatePackingStatus(Long orderId) {
        baseMapper.update(new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .set(PmOutsourcingPackingBase::getCheckStatus, WmsCheckStatusEnum.VERIFIED.getValue())
                .eq(PmOutsourcingPackingBase::getOrderId, orderId));
    }

    /**
     * 选单操作
     *
     * @param pageVO 查询条件
     * @return 订单列表
     */
    public BaseResult<Page<PmOutsourcingPackingBase>> selectOrder(PageVO pageVO) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        LambdaQueryWrapper<PmOutsourcingPackingBase> queryWrapper = new LambdaQueryWrapper<PmOutsourcingPackingBase>()
                .eq(PmOutsourcingPackingBase::getOrgId, user.getOrgId())
                .eq(PmOutsourcingPackingBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue())
                .eq(PmOutsourcingPackingBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        if (CharSequenceUtil.isNotBlank(pageVO.getKeyword())) {
            queryWrapper.and(q ->
                    q.like(PmOutsourcingPackingBase::getBillCode, pageVO.getKeyword())
                            .or().like(PmOutsourcingPackingBase::getSaleCode, pageVO.getKeyword())
                            .or().like(PmOutsourcingPackingBase::getPreparedName, pageVO.getKeyword())
                            .or().like(PmOutsourcingPackingBase::getSaleCreateName, pageVO.getKeyword()));
        }
        queryWrapper.orderByDesc(PmOutsourcingPackingBase::getCreateTime).orderByDesc(PmOutsourcingPackingBase::getOrderId);
        return BaseResult.ofSuccess(this.page(new Page<>(pageVO.getPageNum(), pageVO.getPageSize()), queryWrapper));
    }

    @CancelOrderOperateCheck(objClass = PmOutsourcingPackingBase.class, ids = "#reqVo.orderId", statusColumn = "bill_status")
    public BaseResult<PmOutsourcingPackingDetailGenerateRespVo> generateOutBoundCheck(PmOutsourcingGenerateReqVo reqVo) {
        ErrorCodeModel errorCodeModel = checkGenerateOutBound(reqVo.getOrderId(), reqVo.getTargetOrderId());
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        PmOutsourcingPackingDetailGenerateRespVo result = new PmOutsourcingPackingDetailGenerateRespVo();
        BeanUtil.copyProperties(detail(reqVo.getOrderId()).getData(), result);
        Long outsourceOrderId = result.getBase().getOutsourceOrderId();
        if (Objects.isNull(outsourceOrderId)) {
            // 通过订单朔源 查询委外订单信息
            List<WmsOrderTrace> wmsOrderTraces = wmsOrderTraceService.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                    Lists.newArrayList(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue()), reqVo.getOrderId());

            if (CollUtil.isNotEmpty(wmsOrderTraces)) {
                outsourceOrderId = wmsOrderTraces.get(0).getOrderId();
            }
        }
        result.setPmOutsourcingOrder(outsourcingOrderService.getById(outsourceOrderId));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 出库检验单生成校验
     *
     * @param orderId    出库检验单
     * @param outboundId
     * @return 错误码
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingPackingBase.class, ids = "#orderId", statusColumn = "bill_status")
    public ErrorCodeModel checkGenerateOutBound(Long orderId, Long outboundId) {
        PmOutsourcingPackingBase outsourcingPackingBase = baseMapper.selectById(orderId);
        if (ObjectUtil.isNull(outsourcingPackingBase)) {
            return PmErrorCode.PM_OUTSOURCING_PACKING_NOT_EXIST;
        }

        // 单据状态判断
        if (!Objects.equals(outsourcingPackingBase.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            return PmErrorCode.PM_OUTSOURCING_PACKING_NOT_ALLOWED_CREATE;
        }

        // 销售订单状态判断
        if (outsourcingOrderService.masterBill(orderId)) {
            Long saleId = outsourcingPackingBase.getSaleId();
            // 判断出口/内销订单
            BizSaleOrderPageVo orderPage = new BizSaleOrderPageVo();
            orderPage.setIds(Collections.singletonList(saleId));
            orderPage.setOrgId(SecurityUtil.getUser().getOrgId());
            orderPage.setSaleType(outsourcingPackingBase.getSaleType());
            orderPage.setDocumentStatusList(Arrays.asList(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.COMPLETED.getValue()));
            Page<BizSaleOrderPageRespVo> bizSaleOrderPageRespVoPage = bizSaleOrderService.pageData(orderPage);
            if (CollUtil.isEmpty(bizSaleOrderPageRespVoPage.getRecords())) {
                return PmErrorCode.PM_OUTSOURCING_PACKING_SELECT_SALE_ORDER_ERROR;
            }
        }

        // 校验是否生成下游委外出库单
        long countOutbound = pmOutsourcingOutboundService.countOutbound(orderId, outboundId);
        if (countOutbound > 0) {
            return PmErrorCode.PM_OUTSOURCING_PACKING_HAS_GENERATED_OUTBOUND;
        }
        return null;
    }


    public BaseResult<Page<PmOutsourcingIssue>> issueSelectList(PageVO reqVo) {
        Page<PmOutsourcingIssuePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Long orgId = SecurityUtil.getUser().getOrgId();
        reqVo.setOrgId(orgId);
        Page<PmOutsourcingIssue> pmOutsourcingIssues = outsourcingIssueService.packingSelectUsefulList(page, reqVo);
        return BaseResult.ofSuccess(pmOutsourcingIssues);
    }

    public BaseResult<Object> updateBatchCoordinator(PmOutsourcingPackingCoordinatorReqVo reqVo) {
        List<Long> orderIdList = Lists.newArrayList();
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            // 根据订单id获取订单信息
            List<PmOutsourcingPackingBase> pmOutsourcingIssueList = listByIds(reqVo.getOrderIds());
            if (CollUtil.isNotEmpty(pmOutsourcingIssueList)) {
                orderIdList.addAll(pmOutsourcingIssueList.stream().map(PmOutsourcingPackingBase::getOrderId).toList());
            }
        } else {
            PmOutsourcingPackingPageReqVo packingPageReqVo = reqVo.getReqVo();
            setParamBeforeCheck(packingPageReqVo, user);
            Page<PmOutsourcePackingPageVo> page = new Page<>(NumberConstants.INTEGER_ONE, Integer.MAX_VALUE);
            Page<PmOutsourcePackingPageVo> orderPage = baseMapper.getPage(page, packingPageReqVo);
            if (CollUtil.isEmpty(orderPage.getRecords())) {
                orderIdList.addAll(orderPage.getRecords().stream().map(PmOutsourcePackingPageVo::getOrderId).toList());
            }
        }
        if (CollUtil.isEmpty(orderIdList)) {
            return BaseResult.ofSuccess();
        }
        return QuickSqlUtil.updateBatchCoordinator(baseMapper, orderIdList, reqVo.getCooperationBy(), ColumnUtil.getFieldNameToUnderlineCase(PmOutsourcingPackingBase::getOrderId));
    }
}
