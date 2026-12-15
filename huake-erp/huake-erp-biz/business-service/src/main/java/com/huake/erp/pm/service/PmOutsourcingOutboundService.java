package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizOrderTransPlanCardService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmOutsourcingOutboundMapper;
import com.huake.erp.pm.entity.PmOutsourcingIssueMaterial;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.entity.PmOutsourcingOutboundMaterial;
import com.huake.erp.pm.entity.PmOutsourcingOutboundParcel;
import com.huake.erp.pm.entity.PmOutsourcingOutboundParcelGroup;
import com.huake.erp.pm.entity.PmOutsourcingOutboundParcelGroupRelation;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.service.wms.OutsourcingAllocationQueryService;
import com.huake.erp.pm.vo.req.PmOutsourcingOutboundCoordinatorReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOutboundPageReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOutboundUpsertVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssueMaterialRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundDrawerVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundMaterialSkuVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundMaterialSpuVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundMaterialTraceSourceVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundPageRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundParcelGroupRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOutboundRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingPackingMaterialDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingWarehouseRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsOutboundSourceTraceService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 委外出库单-基础信息 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-23
 */
@Service
public class PmOutsourcingOutboundService extends ServiceImpl<PmOutsourcingOutboundMapper, PmOutsourcingOutbound> {

    private static final Long AMBIGUOUS_TRACE_LINE_ID = -1L;

    @Resource
    private SysUserService sysUserService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private BizOrderTransPlanCardService bizOrderTransPlanCardService;
    @Resource
    private PmOutsourcingPackingBaseService pmOutsourcingPackingBaseService;
    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;
    @Resource
    private PmOutsourcingOutboundMaterialService pmOutsourcingOutboundMaterialService;
    @Resource
    private PmOutsourcingOutboundParcelGroupRelationService pmOutsourcingOutboundParcelGroupRelationService;
    @Resource
    private PmOutsourcingOutboundParcelService pmOutsourcingOutboundParcelService;
    @Resource
    private PmOutsourcingOutboundParcelGroupService pmOutsourcingOutboundParcelGroupService;
    @Resource
    private PmOutsourcingIssueMaterialService pmOutsourcingIssueMaterialService;
    @Resource
    private PmOutsourcingPackingMaterialService pmOutsourcingPackingMaterialService;
    @Resource
    private WmsOutboundSourceTraceService outboundSourceTraceService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private OutsourcingAllocationQueryService outsourcingAllocationQueryService;

    /**
     * 委外出库单-基础信息分页
     *
     * @param reqVo 查询条件
     * @return 分页数据
     */
    public BaseResult<Page<PmOutsourcingOutboundPageRespVo>> page(PmOutsourcingOutboundPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setParam(reqVo, user);
        Page<PmOutsourcingOutboundPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<PmOutsourcingOutboundPageRespVo> result = baseMapper.page(page, reqVo);
        setUserName(result.getRecords(), user);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 委外出库单-基础信息新增
     *
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmOutsourcingPackingBase.class, ids = "#reqVo.outbound.sourceOrderId", statusColumn = "bill_status")
    public BaseResult<Integer> insert(PmOutsourcingOutboundUpsertVo reqVo) {
        PmOutsourcingOutbound outbound = reqVo.getOutbound();

        // 新增出库单信息
        PmOutsourcingOutbound insertOutbound = getOutbound(outbound);
        save(insertOutbound);

        // 物料以及包裹信息保存
        saveMaterialAndPackage(insertOutbound);

        // 新增运输方案
        addCards(outbound, reqVo.getTransPlanEditVo().getCards());

        // 运输方案调整
        bizOrderTransPlanCardService.disableTransEditInfo(Collections.singletonList(reqVo.getOutbound().getOrderId()), BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());

        // 增加溯源记录
        wmsOrderTraceService.insert(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND, outbound.getOutboundId(),
                outbound.getBillCode(), outbound.getSourceOrderId());

        // 增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(insertOutbound.getOutboundId(), insertOutbound.getBillCode(), reqVo.getWmsOrderRemark());

        return BaseResult.ofSuccess();
    }

    /**
     * 委外出库单-基础信息详情
     *
     * @param outboundId 委外出库单id
     * @return
     */
    public BaseResult<PmOutsourcingOutboundDetailRespVo> getDetail(Long outboundId) {
        PmOutsourcingOutbound pmOutsourcingOutbound = getById(outboundId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (pmOutsourcingOutbound == null
                || !Objects.equals(pmOutsourcingOutbound.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_OUTBOUND_NOT_EXIST);
        }

        PmOutsourcingOutboundDetailRespVo result = new PmOutsourcingOutboundDetailRespVo();
        result.setOutbound(getPmOutsourcingOutboundRespVo(pmOutsourcingOutbound));

        // 产品信息获取
        result.setMaterialList(pmOutsourcingOutboundMaterialService.selectByOutboundId(outboundId));

        // 包裹组信息返回
        result.setParcelGroupList(pmOutsourcingOutboundParcelGroupService.selectByOutboundId(outboundId));

        // 运输方案设置
        result.setTransPlanList(bizOrderTransPlanService.getTransPlanBySaleId(outboundId,
                Objects.equals(pmOutsourcingOutbound.getBillStatus(), BizOrderStatusEnum.CANCELLED.getValue())));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询委外出库单产品已保存的仓库仓位批次分配。
     *
     * <p>未完成时按委外拣配执行单据查询，已完成时按当前委外出库执行单据查询，避免同一
     * 委外订单多次拣配或多次出库时跨单据串出分配事实。返参为"外层产品信息 + SKU 页签"
     * 结构（2026-08-27 对齐拣配包装 allocation/detail），物料行为 SKU 级，页签仅含
     * 当前物料行一个 SKU。</p>
     *
     * @param outboundId 出库单 ID
     * @param materialId 出库物料行 ID
     * @return 只读仓库仓位批次明细
     */
    public BaseResult<PmOutsourcingWarehouseRespVo> queryPdInfoFromPosition(Long outboundId, Long materialId) {
        PmOutsourcingOutbound outbound = getById(outboundId);
        if (outbound == null) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_OUTBOUND_NOT_EXIST);
        }
        List<PmOutsourcingOutboundMaterial> materials = pmOutsourcingOutboundMaterialService
                .selectByOutboundId(outboundId).stream()
                .filter(item -> Objects.equals(item.getMaterialId(), materialId)).toList();
        if (materials.isEmpty()) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_MATERIAL_NOT_EXIST);
        }
        PmOutsourcingPackingBase packing = pmOutsourcingPackingBaseService.getById(outbound.getSourceOrderId());
        PmOutsourcingOrder order = pmOutsourcingOrderService.getById(outbound.getOrderId());
        if (packing == null || order == null || packing.getSourceOrderId() == null) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_POSITION_ERROR);
        }
        // pdId、skuPdId 是快照关联字段，必须走带快照 join 的查询，MyBatis-Plus 原生 list 查不出会恒为 null
        List<PmOutsourcingIssueMaterialRespVo> issueMaterials = pmOutsourcingIssueMaterialService
                .listSnapshotMaterialByIssueId(packing.getSourceOrderId());
        Map<Long, Long> orderMaterialIdByOutboundLine = new HashMap<>();
        for (PmOutsourcingOutboundMaterial material : materials) {
            List<Long> orderMaterialIds = issueMaterials.stream()
                    .filter(item -> Objects.equals(item.getPdId(), material.getPdId())
                            && Objects.equals(item.getSkuPdId(), material.getSkuPdId()))
                    .map(PmOutsourcingIssueMaterial::getOutsourcingMaterialId)
                    .filter(Objects::nonNull).distinct().toList();
            if (orderMaterialIds.size() != 1) {
                return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_POSITION_ERROR);
            }
            orderMaterialIdByOutboundLine.put(material.getMaterialId(), orderMaterialIds.get(0));
        }
        boolean completed = Objects.equals(outbound.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue());
        ExecutionBillInfoDto executionBill = new ExecutionBillInfoDto();
        executionBill.setExecutionBillType(completed ? BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue()
                : BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
        executionBill.setExecutionBillId(completed ? outboundId : packing.getOrderId());
        Map<Long, List<AllocatedInventoryRespDto>> allocations = outsourcingAllocationQueryService
                .queryByMaterialLines(order, orderMaterialIdByOutboundLine.values(), executionBill);
        // 组装"外层产品信息 + SKU 页签"结构（物料行为 SKU 级，仅含当前行一个页签）
        PmOutsourcingOutboundMaterial material = materials.get(0);
        List<AllocatedInventoryRespDto> rows = allocations.getOrDefault(
                orderMaterialIdByOutboundLine.get(material.getMaterialId()), List.of());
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
                WmsAllocatedPositionUtil.toBaseDate(outbound.getUpdateTime()),
                PcsFlowStateEnum.pendingAfter(outbound.getFlowStatus()))));
        outsourcingAllocationQueryService.applyPosition(result, rows, material.getOrderNum());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 委外出库单-基础信息编辑
     *
     * @return 编辑结果
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOutbound.class, ids = "#upsertVo.outbound.outboundId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingOutbound.class, ids = "#upsertVo.outbound.outboundId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> edit(PmOutsourcingOutboundUpsertVo upsertVo) {
        PmOutsourcingOutbound outbound = upsertVo.getOutbound();
        Long orderId = outbound.getOrderId();

        PmOutsourcingOutbound pmOutsourcingOutbound = getById(outbound.getOutboundId());

        if (!Objects.equals(outbound.getSourceOrderId(), pmOutsourcingOutbound.getSourceOrderId())) {
            // 校验是否可以新增
            ErrorCodeModel errorCodeModel = pmOutsourcingPackingBaseService.checkGenerateOutBound(outbound.getSourceOrderId(), NumberConstants.LONG_ZERO);
            if (Objects.nonNull(errorCodeModel)) {
                return BaseResult.ofFail(errorCodeModel);
            }

            // 委外订单运输方案调整
            bizOrderTransPlanCardService.disableTransEditInfo(Collections.singletonList(orderId), BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
            bizOrderTransPlanCardService.enableTransEditInfo(Collections.singletonList(pmOutsourcingOutbound.getOrderId()), BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());

            // 删除产品以及物料信息
            deleteMaterialAdnPackage(pmOutsourcingOutbound.getOutboundId());

            // 新增产品以及物料信息
            saveMaterialAndPackage(outbound);
        }

        if (Objects.isNull(outbound.getCooperationBy())) {
            outbound.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        outbound.setCreateTime(null);
        outbound.setCreateBy(null);
        updateById(outbound);

        // 原运输方案删除
        bizOrderTransPlanService.deleteByBillIds(Collections.singletonList(outbound.getOutboundId()));
        // 新运输方案新增
        addCards(outbound, upsertVo.getTransPlanEditVo().getCards());

        // 删除溯源信息
        wmsOrderTraceService.delete(outbound.getOutboundId());
        // 增加溯源记录
        wmsOrderTraceService.insert(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND, outbound.getOutboundId(),
                outbound.getBillCode(), outbound.getSourceOrderId());
        return BaseResult.ofSuccess();
    }

    /**
     * 删除委外出库单
     *
     * @param outboundIdList 委外出库单id列表
     * @return 删除结果
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOutbound.class, ids = "#outboundIdList", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingOutbound.class, ids = "#outboundIdList")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> outboundIdList) {
        if (CollUtil.isEmpty(outboundIdList)) {
            return BaseResult.ofSuccess();
        }

        List<PmOutsourcingOutbound> pmOutsourcingOutboundList = listByIds(outboundIdList);

        // 状态判断
        if (!pmOutsourcingOutboundList.stream()
                .allMatch(item -> Objects.equals(item.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        && PcsFlowStateEnum.NONE_COMMIT.getCode().equals(item.getFlowStatus()))) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_OUTBOUND_FLOW_STATE_ERROR);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 删除委外出库单信息
        QuickSqlUtil.deleteBatch(ColumnUtil.getFieldNameToUnderlineCase(PmOutsourcingOutbound::getBillCode),
                ColumnUtil.getFieldNameToUnderlineCase(PmOutsourcingOutbound::getOutboundId), outboundIdList, user.getUserId(), baseMapper);

        // 委外订单运输方案修改
        List<Long> originalOrderIdList = pmOutsourcingOutboundList.stream().map(item -> item.getOrderId()).distinct().toList();
        LambdaQueryWrapper<PmOutsourcingOutbound> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOutbound>()
                .select(PmOutsourcingOutbound::getOrderId)
                .in(PmOutsourcingOutbound::getOutboundId, outboundIdList);
        List<PmOutsourcingOutbound> outboundList = list(queryWrapper);
        List<Long> dbOrderIdList = outboundList.stream().map(PmOutsourcingOutbound::getOrderId).distinct().toList();
        // 显示差集
        Collection<Long> subtractOrderIdList = CollUtil.subtract(originalOrderIdList, dbOrderIdList);
        if (CollUtil.isNotEmpty(subtractOrderIdList)) {
            bizOrderTransPlanCardService.enableTransEditInfo(subtractOrderIdList.stream().toList(), BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        }

        // 删除溯源信息
        wmsOrderTraceService.delete(outboundIdList);

        // 删除该订单相关的所有备注
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(outboundIdList, BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue());
        return BaseResult.ofSuccess();
    }

    /**
     * 变更协作人
     *
     * @return 提交结果
     */
    public BaseResult<Object> updateBatchCoordinator(PmOutsourcingOutboundCoordinatorReqVo reqVo) {
        List<PmOutsourcingOutbound> result = Lists.newArrayList();
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            // 根据订单id获取订单信息
            List<PmOutsourcingOutbound> pmOutsourcingOutboundList = listByIds(reqVo.getOrderIds());
            result.addAll(pmOutsourcingOutboundList);
        } else {
            PmOutsourcingOutboundPageReqVo pmOutsourcingOutboundPageReqVo = reqVo.getPmOutsourcingOutboundPageReqVo();
            setParam(pmOutsourcingOutboundPageReqVo, user);
            Page<PmOutsourcingOutboundPageRespVo> page = new Page<>(NumberConstants.INTEGER_ONE, Integer.MAX_VALUE);
            Page<PmOutsourcingOutboundPageRespVo> orderPage = baseMapper.page(page, pmOutsourcingOutboundPageReqVo);
            result.addAll(orderPage.getRecords());
        }
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess();
        }
        List<Long> idList = result.stream().map(PmOutsourcingOutbound::getOutboundId).toList();
        return QuickSqlUtil.updateBatchCoordinator(baseMapper, idList, reqVo.getCooperationBy(), ColumnUtil.getFieldNameToUnderlineCase(PmOutsourcingOutbound::getOutboundId));
    }

    /**
     * 获取委外出库单的运输方案信息(存在委外订单生成的出库单获取最近出库单的运输方案  否则获取委外订单的运输方案)
     *
     * @param orderId 委外订单id
     * @return 运输方案信息
     */
    public BaseResult<List<BizOrderTransPlanCard>> getTransPlanById(Long orderId) {
        LambdaQueryWrapper<PmOutsourcingOutbound> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOutbound>()
                .select(PmOutsourcingOutbound::getOrderId, PmOutsourcingOutbound::getOutboundId)
                .eq(PmOutsourcingOutbound::getOrderId, orderId)
                .orderByDesc(PmOutsourcingOutbound::getCreateTime);
        List<PmOutsourcingOutbound> pmOutsourcingOutboundList = list(queryWrapper);
        if (CollUtil.isNotEmpty(pmOutsourcingOutboundList)) {
            PmOutsourcingOutbound pmOutsourcingOutbound = pmOutsourcingOutboundList.get(0);
            return BaseResult.ofSuccess(bizOrderTransPlanService.getTransPlanBySaleId(pmOutsourcingOutbound.getOutboundId(),
                    Objects.equals(BizOrderStatusEnum.CANCELLED.getValue(), pmOutsourcingOutbound.getBillStatus())));
        }
        PmOutsourcingOrder pmOutsourcingOrder = pmOutsourcingOrderService.getById(orderId);
        if (pmOutsourcingOrder == null) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofSuccess(bizOrderTransPlanService.getTransPlanBySaleId(orderId,
                Objects.equals(BizOrderStatusEnum.CANCELLED.getValue(), pmOutsourcingOrder.getBillStatus())));
    }

    /**
     * 获取完整产品信息以及
     *
     * @param outboundId 出库单id
     * @param materialId
     * @return 完整产品信息
     */
    public BaseResult<PmOutsourcingOutboundDrawerVo> getOutboundPdList(Long outboundId, Long materialId) {
        PmOutsourcingOutbound pmOutsourcingOutbound = getById(outboundId);
        if (Objects.isNull(pmOutsourcingOutbound)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_OUTBOUND_NOT_EXIST);
        }
        PmOutsourcingOutboundDrawerVo result = new PmOutsourcingOutboundDrawerVo();
        result.setOutbound(pmOutsourcingOutbound);
        result.setSpuList(getSpuList(pmOutsourcingOutbound, materialId));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 设置参数
     *
     * @param reqVo 查询条件
     * @param user
     */
    public void setParam(PmOutsourcingOutboundPageReqVo reqVo, SecurityUserInfo user) {
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
    }

    /**
     * 统计委外出库单源单为委外拣配的数量
     *
     * @param sourceOrderId 源单id
     * @param outboundId    出库单id
     * @return
     */
    public long countOutbound(Long sourceOrderId, Long outboundId) {
        LambdaQueryWrapper<PmOutsourcingOutbound> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOutbound>()
                .eq(PmOutsourcingOutbound::getSourceOrderId, sourceOrderId)
                .ne(!Objects.equals(outboundId, NumberConstants.LONG_ZERO), PmOutsourcingOutbound::getOutboundId, outboundId);
        return count(queryWrapper);
    }

    /**
     * 设置用户名称
     *
     * @param records 数据
     * @param user
     */
    private void setUserName(List<PmOutsourcingOutboundPageRespVo> records, SecurityUserInfo user) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> userIdList = records.stream().map(PmOutsourcingOutboundPageRespVo::getCreateBy).filter(Objects::nonNull).collect(Collectors.toList());
        userIdList.addAll(records.stream().map(PmOutsourcingOutboundPageRespVo::getCooperationBy).filter(Objects::nonNull).toList());

        List<SysUser> sysUsersList = sysUserService.listByIds(userIdList);
        Map<Long, String> userNameMap = sysUsersList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        userNameMap.put(CommonConstants.SYSTEM_BY, i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));

        for (PmOutsourcingOutboundPageRespVo r : records) {
            r.setCreateName(userNameMap.get(r.getCreateBy()));
            r.setCooperationName(userNameMap.get(r.getCooperationBy()));
        }
    }

    /**
     * 获取详情
     *
     * @param pmOutsourcingOutbound 委外出库单
     * @return PmOutsourcingOutboundRespVo 委外出库单详情
     */
    private PmOutsourcingOutboundRespVo getPmOutsourcingOutboundRespVo(PmOutsourcingOutbound pmOutsourcingOutbound) {
        PmOutsourcingOutboundRespVo pmOutsourcingOutboundRespVo = new PmOutsourcingOutboundRespVo();
        BeanUtils.copyProperties(pmOutsourcingOutbound, pmOutsourcingOutboundRespVo);

        List<Long> userIdList = Arrays.asList(pmOutsourcingOutbound.getCooperationBy(), pmOutsourcingOutbound.getCreateBy());

        List<SysUser> sysUsersList = sysUserService.listByIds(userIdList);
        Map<Long, String> userNameMap = sysUsersList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        userNameMap.put(CommonConstants.SYSTEM_BY, i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));

        pmOutsourcingOutboundRespVo.setCooperationName(userNameMap.get(pmOutsourcingOutboundRespVo.getCooperationBy()));
        pmOutsourcingOutboundRespVo.setCreateName(userNameMap.get(pmOutsourcingOutboundRespVo.getCreateBy()));
        return pmOutsourcingOutboundRespVo;
    }

    public BaseResult<Page<PmOutsourcingOutbound>> getOutboundPageNoPermission(PmOutsourcingOutboundPageReqVo searchVo) {
        searchVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(baseMapper.getListNoPermission(searchVo,
                new Page<>(searchVo.getPageNum(), searchVo.getPageSize())));
    }

    /**
     * 获取委外出库单
     *
     * @param outbound 委外出库单信息
     */
    private PmOutsourcingOutbound getOutbound(PmOutsourcingOutbound outbound) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        PmOutsourcingOutbound pmOutsourcingOutbound = new PmOutsourcingOutbound();
        BeanUtils.copyProperties(outbound, pmOutsourcingOutbound);
        pmOutsourcingOutbound.setOutboundId(IdWorker.getId());
        outbound.setOutboundId(pmOutsourcingOutbound.getOutboundId());
        // 获取编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OUTSOURCING_OUTBOUND,
                BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND,
                outbound.getOutboundId(), outbound.getBillCode(), user.getOrgId(), user.getTenantId());
        pmOutsourcingOutbound.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        outbound.setBillCode(pmOutsourcingOutbound.getBillCode());
        pmOutsourcingOutbound.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        pmOutsourcingOutbound.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        pmOutsourcingOutbound.setOrgId(user.getOrgId());
        pmOutsourcingOutbound.setTenantId(user.getTenantId());
        pmOutsourcingOutbound.setCreateBy(user.getUserId());
        pmOutsourcingOutbound.setCreateTime(new Date());
        pmOutsourcingOutbound.setUpdateBy(user.getUserId());
        pmOutsourcingOutbound.setUpdateTime(new Date());
        pmOutsourcingOutbound.setBusinessType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        return pmOutsourcingOutbound;
    }

    /**
     * 删除委外出库单 物料以及包裹信息
     *
     * @param outboundId 委外出库单id
     */
    private void deleteMaterialAdnPackage(Long outboundId) {
        // 删除委外出库单物料信息
        pmOutsourcingOutboundMaterialService.deleteByOutboundId(outboundId);

        // 获取包裹信息
        List<PmOutsourcingOutboundParcelGroupRespVo> parcelGroupList = pmOutsourcingOutboundParcelGroupService.selectByOutboundId(outboundId);
        List<Long> parcelGroupIdList = parcelGroupList.stream().map(PmOutsourcingOutboundParcelGroupRespVo::getParcelGroupId).toList();
        pmOutsourcingOutboundParcelGroupService.removeByIds(parcelGroupIdList);

        // 删除包裹、包裹组关联信息
        pmOutsourcingOutboundParcelService.deleteByGroupId(parcelGroupIdList);

        // 删除包裹关联信息表
        pmOutsourcingOutboundParcelGroupRelationService.deleteByGroupId(parcelGroupIdList);
    }

    /**
     * 新增委外出库单
     *
     * @param insertOutbound 新增委外出库单信息
     */
    private void saveMaterialAndPackage(PmOutsourcingOutbound insertOutbound) {
        // 新增产品信息
        List<PmOutsourcingOutboundMaterial> materialList = pmOutsourcingOutboundMaterialService.getMaterialByPackage(insertOutbound.getSourceOrderId());
        Map<Long, Long> materialIdMap = new HashMap<>();
        for (PmOutsourcingOutboundMaterial pmOutsourcingOutboundMaterial : materialList) {
            Long materialId = pmOutsourcingOutboundMaterial.getMaterialId();
            pmOutsourcingOutboundMaterial.setMaterialId(IdWorker.getId());
            pmOutsourcingOutboundMaterial.setOutboundId(insertOutbound.getOutboundId());
            materialIdMap.put(materialId, pmOutsourcingOutboundMaterial.getMaterialId());
        }

        // 新增包裹信息
        Map<Long, Long> groupIdMap = new HashMap<>();
        List<PmOutsourcingOutboundParcelGroup> parcelGroupList = pmOutsourcingOutboundParcelGroupService.getParcelGroupByPackage(insertOutbound.getSourceOrderId());
        for (PmOutsourcingOutboundParcelGroup pmOutsourcingOutboundParcelGroup : parcelGroupList) {
            Long parcelGroupId = pmOutsourcingOutboundParcelGroup.getParcelGroupId();
            pmOutsourcingOutboundParcelGroup.setParcelGroupId(IdWorker.getId());
            pmOutsourcingOutboundParcelGroup.setOutboundId(insertOutbound.getOutboundId());
            groupIdMap.put(parcelGroupId, pmOutsourcingOutboundParcelGroup.getParcelGroupId());
        }
        pmOutsourcingOutboundParcelGroupService.insertBatch(insertOutbound.getOutboundId(), parcelGroupList);

        // 新增包裹于包裹组关联信息
        List<Long> parcelGroupIdList = groupIdMap.keySet().stream().toList();
        List<PmOutsourcingOutboundParcel> parcelList = pmOutsourcingOutboundParcelService.getParcelByParcelGoupId(parcelGroupIdList);
        for (PmOutsourcingOutboundParcel pmOutsourcingOutboundParcel : parcelList) {
            pmOutsourcingOutboundParcel.setParcelId(IdWorker.getId());
            pmOutsourcingOutboundParcel.setParcelGroupId(groupIdMap.get(pmOutsourcingOutboundParcel.getParcelGroupId()));
        }
        pmOutsourcingOutboundParcelService.insertBatch(parcelList);

        // 新增包裹于包裹信息关联信息
        List<PmOutsourcingOutboundParcelGroupRelation> parcelGroupRelationList = pmOutsourcingOutboundParcelGroupRelationService.getParcelGroupRelationByParcelGroupId(parcelGroupIdList);
        for (PmOutsourcingOutboundParcelGroupRelation pmOutsourcingOutboundParcelGroupRelation : parcelGroupRelationList) {
            pmOutsourcingOutboundParcelGroupRelation.setParcelGroupId(groupIdMap.get(pmOutsourcingOutboundParcelGroupRelation.getParcelGroupId()));
            pmOutsourcingOutboundParcelGroupRelation.setMaterialId(materialIdMap.get(pmOutsourcingOutboundParcelGroupRelation.getMaterialId()));
        }
        pmOutsourcingOutboundParcelGroupRelationService.insertBatch(parcelGroupRelationList);

        // 重新设置产品的打包数量：包裹组关联行的 packing_num 是单个包裹内的数量，
        // 物料打包总数须乘包裹组份数后求和，口径与拣配包装保存 insertRelation 回写物料行的算法一致
        Map<Long, Integer> groupCopyNumMap = parcelGroupList.stream()
                .collect(Collectors.toMap(PmOutsourcingOutboundParcelGroup::getParcelGroupId,
                        group -> Objects.requireNonNullElse(group.getParcelGroupCopyNum(), NumberConstants.INTEGER_ONE)));
        Map<Long, List<PmOutsourcingOutboundParcelGroupRelation>> packageNumMap = parcelGroupRelationList.stream()
                .collect(Collectors.groupingBy(PmOutsourcingOutboundParcelGroupRelation::getMaterialId));
        for (PmOutsourcingOutboundMaterial pmOutsourcingOutboundMaterial : materialList) {
            List<PmOutsourcingOutboundParcelGroupRelation> pmOutsourcingOutboundParcelGroupRelations = packageNumMap.get(pmOutsourcingOutboundMaterial.getMaterialId());
            if (CollUtil.isEmpty(pmOutsourcingOutboundParcelGroupRelations)) {
                pmOutsourcingOutboundMaterial.setPackingNum(BigDecimal.ZERO);
                continue;
            }
            pmOutsourcingOutboundMaterial.setPackingNum(pmOutsourcingOutboundParcelGroupRelations.stream()
                    .map(relation -> relation.getPackingNum()
                            .multiply(BigDecimal.valueOf(groupCopyNumMap.getOrDefault(relation.getParcelGroupId(), NumberConstants.INTEGER_ONE))))
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            List<Long> parcelGroupRelationIdList = pmOutsourcingOutboundParcelGroupRelations.stream()
                    .map(PmOutsourcingOutboundParcelGroupRelation::getParcelGroupId).toList();
            String parcelGroupCode = parcelList.stream()
                    .filter(pmOutsourcingOutboundParcel -> parcelGroupRelationIdList.contains(pmOutsourcingOutboundParcel.getParcelGroupId()))
                    .map(PmOutsourcingOutboundParcel::getParcelCode).collect(Collectors.joining(StrPool.COMMA));
            pmOutsourcingOutboundMaterial.setParcelGroupCode(parcelGroupCode);
        }
        pmOutsourcingOutboundMaterialService.insertBatch(materialList);
    }

    /**
     * 添加卡片信息
     *
     * @param outbound 委外出库单信息
     * @param cards    卡片信息
     */
    private void addCards(PmOutsourcingOutbound outbound, List<BizOrderTransPlanCard> cards) {
        for (BizOrderTransPlanCard card : cards) {
            card.setCardId(null);
            card.setBillId(outbound.getOutboundId());
            card.setBillType(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue());
            card.setBillCode(outbound.getBillCode());

            for (BizOrderTransPlan transPlan : card.getTransPlans()) {
                transPlan.setCardId(null);
                transPlan.setId(null);
            }
            bizOrderTransPlanService.transPlanManage(card);
        }
    }

    /**
     * 获取产品信息
     *
     * @param outbound   委外出库单
     * @param materialId
     * @return 抽屉委外出库单产品信息
     */
    private List<PmOutsourcingOutboundMaterialSpuVo> getSpuList(PmOutsourcingOutbound outbound, Long materialId) {
        List<PmOutsourcingOutboundMaterial> pmOutsourcingOutboundMaterials = pmOutsourcingOutboundMaterialService.selectByOutboundId(outbound.getOutboundId());
        Map<Long, RemoteTraceData> remoteTraceByMaterialId = queryRemoteTrace(outbound,
                pmOutsourcingOutboundMaterials);

        Map<Long, List<PmOutsourcingOutboundMaterial>> spuIdMap =
                pmOutsourcingOutboundMaterials.stream()
                        .filter(material -> Objects.equals(materialId, material.getMaterialId()) || Objects.equals(materialId, NumberConstants.LONG_ZERO))
                        .collect(Collectors.groupingBy(PmOutsourcingOutboundMaterial::getPdId));


        List<PmOutsourcingOutboundMaterialSpuVo> spuList = Lists.newArrayList();
        for (Map.Entry<Long, List<PmOutsourcingOutboundMaterial>> entry : spuIdMap.entrySet()) {
            PmOutsourcingOutboundMaterial pmOutsourcingOutboundMaterial = entry.getValue().get(0);

            PmOutsourcingOutboundMaterialSpuVo spu = new PmOutsourcingOutboundMaterialSpuVo();
            spu.setPdCode(pmOutsourcingOutboundMaterial.getPdCode());
            spu.setPdCnName(pmOutsourcingOutboundMaterial.getPdCnName());
            spu.setPdCnModel(pmOutsourcingOutboundMaterial.getPdCnModel());
            spu.setSpecsCnName(pmOutsourcingOutboundMaterial.getSpecsCnName());

            // 合格数量
            BigDecimal qualifiedNum = entry.getValue().stream().map(material -> material.getQualifiedNum())
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            spu.setQualifiedNum(qualifiedNum);

            // 打包数量
            BigDecimal packingNum = entry.getValue().stream().map(material -> material.getPackingNum())
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            spu.setPackingNum(packingNum);

            // 包裹信息 去重显示包裹名称
            String parcelGroupCode = entry.getValue().stream().filter(material -> CharSequenceUtil.isNotBlank(material.getParcelGroupCode()))
                    .map(material -> material.getParcelGroupCode().split(StrPool.COMMA))
                    .flatMap(Arrays::stream)
                    .collect(Collectors.toSet()).stream().collect(Collectors.joining(StrPool.COMMA));
            spu.setParcelGroupCode(parcelGroupCode);

            spu.setPackingStatus(pmOutsourcingOutboundMaterial.getPackingStatus());
            spu.setSaleCode(outbound.getSaleCode());
            spu.setPdMainPath(pmOutsourcingOutboundMaterial.getPdMainPath());

            spu.setSkuList(getSkuList(outbound, entry.getValue(), remoteTraceByMaterialId));
            spuList.add(spu);
        }
        return spuList;

    }

    /**
     * 获取sku信息
     *
     * @param outbound     委外出库单
     * @param materialList 委外出库单物料信息
     * @return 委外出库单sku信息
     */
    private List<PmOutsourcingOutboundMaterialSkuVo> getSkuList(PmOutsourcingOutbound outbound,
                                                                List<PmOutsourcingOutboundMaterial> materialList,
                                                                Map<Long, RemoteTraceData> remoteTraceByMaterialId) {


        List<PmOutsourcingOutboundMaterialSkuVo> skuList = Lists.newArrayList();
        for (PmOutsourcingOutboundMaterial material : materialList) {
            PmOutsourcingOutboundMaterialSkuVo sku = new PmOutsourcingOutboundMaterialSkuVo();
            sku.setSkuPdCode(material.getSkuPdCode());
            sku.setReplenishSpecs(material.getReplenishSpecs());
            sku.setOutboundUnitPrice(material.getOutboundUnitPrice());
            sku.setOutboundCost(material.getOutboundCost());

            RemoteTraceData traceData = remoteTraceByMaterialId.get(material.getMaterialId());
            sku.setTraceSourceList(traceData == null ? Collections.emptyList() : traceData.traceSources());
            sku.setSourceTraceStatus(traceData == null ? "DATA_INCOMPLETE" : traceData.status());
            sku.setSourceTraceMessage(traceData == null ? "outbound trace line missing" : traceData.message());
            skuList.add(sku);
        }
        return skuList;


    }

    private Map<Long, RemoteTraceData> queryRemoteTrace(PmOutsourcingOutbound outbound,
                                                        List<PmOutsourcingOutboundMaterial> materials) {
        Map<Long, RemoteTraceData> result = new HashMap<>();
        if (Objects.equals(outbound.getBillStatus(), BizOrderStatusEnum.CANCELLED.getValue())) {
            materials.forEach(material -> result.put(material.getMaterialId(),
                    new RemoteTraceData(Collections.emptyList(), "EMPTY", null)));
            return result;
        }
        PmOutsourcingPackingBase packing = pmOutsourcingPackingBaseService.getById(outbound.getSourceOrderId());
        PmOutsourcingOrder order = pmOutsourcingOrderService.getById(outbound.getOrderId());
        if (packing == null || order == null || packing.getSourceOrderId() == null) {
            materials.forEach(material -> result.put(material.getMaterialId(), RemoteTraceData.incomplete("source bill snapshot incomplete")));
            return result;
        }
        // pdId、skuPdId 是快照关联字段，必须走带快照 join 的查询，MyBatis-Plus 原生 list 查不出会恒为 null
        Map<String, Long> sourceLines = uniqueLines(pmOutsourcingIssueMaterialService
                        .listSnapshotMaterialByIssueId(packing.getSourceOrderId()),
                PmOutsourcingIssueMaterial::getPdId, PmOutsourcingIssueMaterial::getSkuPdId,
                PmOutsourcingIssueMaterial::getOutsourcingMaterialId);
        boolean completed = Objects.equals(outbound.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue());
        Map<String, Long> executionLines = completed ? materialLines(materials)
                : uniqueLines(pmOutsourcingPackingMaterialService.getPackingMaterialsDetailList(List.of(packing.getOrderId())),
                PmOutsourcingPackingMaterialDetailRespVo::getPdId, PmOutsourcingPackingMaterialDetailRespVo::getSkuPdId,
                PmOutsourcingPackingMaterialDetailRespVo::getMaterialId);
        List<WmsOutboundSourceTraceService.TraceLine> lines = Lists.newArrayList();
        Map<Long, WmsOutboundSourceTraceService.TraceLine> linesByMaterialId = new HashMap<>();
        for (PmOutsourcingOutboundMaterial material : materials) {
            Long sourceLineId = sourceLines.get(skuKey(material.getPdId(), material.getSkuPdId()));
            Long executionLineId = executionLines.get(skuKey(material.getPdId(), material.getSkuPdId()));
            if (sourceLineId == null || executionLineId == null
                    || Objects.equals(sourceLineId, AMBIGUOUS_TRACE_LINE_ID)
                    || Objects.equals(executionLineId, AMBIGUOUS_TRACE_LINE_ID)
                    || material.getMaterialId() == null) {
                result.put(material.getMaterialId(), RemoteTraceData.incomplete("source or execution product line missing"));
                continue;
            }
            WmsOutboundSourceTraceService.TraceLine line = new WmsOutboundSourceTraceService.TraceLine(
                    sourceLineId, executionLineId, material.getPdId(), material.getSkuPdId());
            lines.add(line);
            linesByMaterialId.put(material.getMaterialId(), line);
        }
        if (lines.isEmpty()) {
            return result;
        }
        try {
            Map<String, List<WmsOutboundSourceTraceService.OutboundSourceTraceResult>> traces = outboundSourceTraceService.trace(
                    new WmsOutboundSourceTraceService.OutboundSourceTraceRequest(outbound.getOrgId(), sourceBill(order),
                            executionBill(completed, outbound, packing), completed, lines));
            for (Map.Entry<Long, WmsOutboundSourceTraceService.TraceLine> entry : linesByMaterialId.entrySet()) {
                List<PmOutsourcingOutboundMaterialTraceSourceVo> sources = traces.getOrDefault(entry.getValue().key(), List.of())
                        .stream().map(source -> traceSource(outbound, materials, entry.getKey(), source)).toList();
                String status = sources.stream().anyMatch(source -> !"NORMAL".equals(source.getSourceDataStatus()))
                        ? "DATA_INCOMPLETE" : sources.isEmpty() ? "EMPTY" : "NORMAL";
                result.put(entry.getKey(), new RemoteTraceData(sources, status, null));
            }
        } catch (RuntimeException exception) {
            linesByMaterialId.keySet().forEach(id -> result.put(id, RemoteTraceData.queryFailed(exception.getMessage())));
        }
        return result;
    }

    private BusinessBillInfoDto sourceBill(PmOutsourcingOrder order) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        bill.setBusinessBillId(order.getOrderId());
        bill.setBusinessBillCode(order.getBillCode());
        bill.setBusinessBillCreatorId(order.getPreparedBy());
        return bill;
    }

    private ExecutionBillInfoDto executionBill(boolean completed, PmOutsourcingOutbound outbound,
                                               PmOutsourcingPackingBase packing) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(completed ? BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue()
                : BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
        bill.setExecutionBillId(completed ? outbound.getOutboundId() : packing.getOrderId());
        bill.setExecutionBillCode(completed ? outbound.getBillCode() : packing.getBillCode());
        bill.setExecutionBillCreatorId(completed ? outbound.getPreparedBy() : packing.getPreparedBy());
        return bill;
    }

    private Map<String, Long> materialLines(List<PmOutsourcingOutboundMaterial> materials) {
        return uniqueLines(materials, PmOutsourcingOutboundMaterial::getPdId,
                PmOutsourcingOutboundMaterial::getSkuPdId, PmOutsourcingOutboundMaterial::getMaterialId);
    }

    private <T> Map<String, Long> uniqueLines(List<T> rows,
                                              java.util.function.Function<T, Long> pdId,
                                              java.util.function.Function<T, Long> skuPdId,
                                              java.util.function.Function<T, Long> lineId) {
        Map<String, Long> result = new HashMap<>();
        for (T row : rows) {
            Long id = lineId.apply(row);
            String key = skuKey(pdId.apply(row), skuPdId.apply(row));
            if (id == null || key == null) {
                continue;
            }
            result.merge(key, id, (left, right) -> Objects.equals(left, right) ? left : AMBIGUOUS_TRACE_LINE_ID);
        }
        return result;
    }

    private String skuKey(Long pdId, Long skuPdId) {
        return pdId == null || skuPdId == null ? null : pdId + ":" + skuPdId;
    }

    private PmOutsourcingOutboundMaterialTraceSourceVo traceSource(PmOutsourcingOutbound outbound,
                                                                   List<PmOutsourcingOutboundMaterial> materials,
                                                                   Long materialId,
                                                                   WmsOutboundSourceTraceService.OutboundSourceTraceResult source) {
        PmOutsourcingOutboundMaterial material = materials.stream()
                .filter(item -> Objects.equals(item.getMaterialId(), materialId)).findFirst().orElseThrow();
        PmOutsourcingOutboundMaterialTraceSourceVo result = new PmOutsourcingOutboundMaterialTraceSourceVo();
        result.setSaleId(outbound.getSaleId());
        result.setSaleCode(outbound.getSaleCode());
        result.setSaleType(outbound.getSaleType());
        result.setSaleCreateName(outbound.getSaleCreateName());
        result.setSkuPdId(material.getSkuPdId());
        result.setOrderCount(material.getOrderNum());
        result.setTraceOrderId(source.sourceOrderId());
        result.setTraceOrderCode(source.sourceOrderCode());
        result.setTraceOrderType(source.sourceOrderType());
        result.setTracePreparedName(source.sourcePreparedName());
        result.setOutboundCount(source.quantity());
        result.setEntryUnitPrice(source.entryUnitPrice());
        result.setEntryCost(source.entryCost());
        result.setSourceDataStatus(source.sourceDataStatus());
        result.setStandardInboundBillCount(source.standardInboundBillCount());
        result.setSystemBatchCount(source.systemBatchCount());
        result.setEntryUnitPriceComplete(source.entryUnitPriceComplete());
        result.setEntryCostComplete(source.entryCostComplete());
        return result;
    }

    private record RemoteTraceData(List<PmOutsourcingOutboundMaterialTraceSourceVo> traceSources,
                                   String status, String message) {
        private static RemoteTraceData incomplete(String message) {
            return new RemoteTraceData(Collections.emptyList(), "DATA_INCOMPLETE", message);
        }

        private static RemoteTraceData queryFailed(String message) {
            return new RemoteTraceData(Collections.emptyList(), "QUERY_FAILED", message);
        }
    }

}
