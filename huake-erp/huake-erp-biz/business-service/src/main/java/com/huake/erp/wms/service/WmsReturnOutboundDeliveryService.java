package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.util.StringUtils;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.entity.BizSupplyReturnBatch;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.BizSupplyReturnBatchService;
import com.huake.erp.business.service.BizSupplyReturnCallbackService;
import com.huake.erp.business.service.wms.ReturnOutboundConfirmDispatchCompletionService;
import com.huake.erp.business.service.wms.ReturnOutboundConfirmDispatchContext;
import com.huake.erp.business.service.wms.ReturnOutboundCostSettlementSagaHandler;
import com.huake.erp.business.service.wms.ReturnOutboundFailureSagaHandler;
import com.huake.erp.business.service.wms.SupplyReturnWmsRemoteService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryPositionSel;
import com.huake.erp.pm.service.PmProductionEntryPositionSelService;
import com.huake.erp.pm.service.PmProductionEntryService;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.api.dto.AllocatedInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryWarehouseRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmReqDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.dao.WmsReturnOutboundDeliveryMapper;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsReturnOutboundDelivery;
import com.huake.erp.wms.entity.WmsReturnOutboundDeliveryProduct;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.service.inv.WmsSupplyReturnOutboundCostIntegrationService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import com.huake.erp.wms.vo.req.WmsReturnOutboundCoordinatorReqVo;
import com.huake.erp.wms.vo.req.WmsReturnOutboundDeliveryGenerateVo;
import com.huake.erp.wms.vo.req.WmsReturnOutboundDeliveryPageVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventorySkuTabRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import com.huake.erp.wms.vo.resp.WmsReturnOutboundDeliveryPageRespVo;
import com.huake.erp.wms.vo.resp.WmsReturnOutboundDeliveryVo;
import com.huake.erp.wms.vo.resp.WmsReturnOutboundPrintVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toMap;

@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.RETURN_OUTBOUND_DELIVERY, dataCode = "returnOutbound")
public class WmsReturnOutboundDeliveryService extends ServiceImpl<WmsReturnOutboundDeliveryMapper, WmsReturnOutboundDelivery> implements IBizPrintService {
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsReturnOutboundDeliveryProductService productService;
    @Resource
    private BizOrderTransPlanService orderTransPlanService;
    @Resource
    private BizSupplyReturnCallbackService bizSupplyReturnCallbackService;

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsTakeStockBillService takeStockBillService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private BizSupplyReturnBatchService bizSupplyReturnBatchService;
    @Resource
    private SupplyReturnWmsRemoteService supplyReturnWmsRemoteService;
    @Resource
    private WmsSupplyReturnOutboundCostIntegrationService supplyReturnOutboundCostIntegrationService;
    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private PmProductionEntryService pmProductionEntryService;
    @Resource
    private PmProductionEntryPositionSelService pmProductionEntryPositionSelService;

    /**
     * 查询退货出库产品在上游供应退货单中已分配的仓库、仓位和批次明细。
     *
     * <p>弹窗结构为"顶部产品信息 + SKU 页签明细"（2026-08-27 对齐拣配包装
     * allocation/detail 结构）：返参单对象承载顶部字段（产品编码、产品名称、
     * 供货商名称、订单数量、退货总数量与分配合计），`skuTabs` 承载 SKU 页签，
     * 每页签 `allocationItems` 为仓库仓位批次明细行；供货商名称与其它
     * "仓库仓位-查看"出口同源，取 SKU 档案供应商。退货出库产品行为 SKU 级，
     * 页签仅含当前行一个 SKU。</p>
     *
     * @param billId            退货出库单 ID
     * @param outboundProductId 退货出库产品行 ID
     * @return SKU 分配仓库仓位批次明细
     */
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoFromPosition(
            Long billId, Long outboundProductId) {
        WmsReturnOutboundDeliveryProduct product = productService.selectPdInfoById(outboundProductId);
        if (Objects.isNull(product) || Objects.isNull(product.getSkuPdId())
                || !Objects.equals(product.getBillId(), billId)) {
            return BaseResult.ofFail(WmsErrorCode.RETURN_OUTBOUND_PRODUCT_NOT_EXIST);
        }
        WmsReturnOutboundDelivery outbound = baseMapper.selectById(billId);
        if (Objects.isNull(outbound)) {
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        if (!isSupplyReturnType(outbound.getSourceOrderType())) {
            return BaseResult.ofFailWithArgs(WmsErrorCode.UNSUPPORT_ORDER_TYPE, outbound.getSourceOrderType());
        }

        // Allocation 在供应退货单提交时建立，被分配单据固定为上游供应退货单。
        List<BizSupplyReturnBatch> batchRows = bizSupplyReturnBatchService.listByBill(
                        outbound.getSourceOrderId(), outbound.getOrgId()).stream()
                .filter(row -> Objects.equals(row.getSkuPdId(), product.getSkuPdId()))
                .toList();
        if (CollUtil.isEmpty(batchRows)) {
            return BaseResult.ofFail(WmsErrorCode.FROZEN_PRODUCT_INVENTORY_INFORMATION_QUERY_FAILED);
        }
        List<Integer> warehouseTypes = batchRows.stream().map(BizSupplyReturnBatch::getWarehouseType)
                .filter(Objects::nonNull).distinct().toList();
        List<AllocatedInventoryWarehouseRespDto> remoteResults =
                wmsInvRemoteQueryService.allocatedInventoryWarehouseBatchQuery(
                        outbound.getOrgId(), outbound.getSourceOrderId(), List.of(product.getSkuPdId()),
                        warehouseTypes);
        AllocatedInventoryWarehouseRespDto remote = remoteResults.stream()
                .filter(item -> Objects.equals(item.getSkuPdId(), product.getSkuPdId()))
                .findFirst().orElse(null);
        if (remote == null || CollUtil.isEmpty(remote.getAllocationDetails())) {
            return BaseResult.ofFailWithArgs(WmsErrorCode.FROZEN_PRODUCT_INVENTORY_INFORMATION_QUERY_FAILED_EXT,
                    product.getSkuPdCode());
        }
        BigDecimal allocatedQuantity = remote.getAllocationDetails().stream()
                .map(item -> item.getAllocatedQuantity())
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (Objects.isNull(product.getReturnNum()) || allocatedQuantity.compareTo(product.getReturnNum()) != 0) {
            return BaseResult.ofFailWithArgs(WmsErrorCode.RETURN_OUTBOUND_ALLOCATION_INCONSISTENT,
                    product.getSkuPdCode());
        }

        List<PdSkuPageVo> skuInfos = pdInfoSkuService.getSkuInfoBySkuIds(List.of(product.getSkuPdId()));
        if (CollUtil.isEmpty(skuInfos)) {
            return BaseResult.ofFail(WmsErrorCode.SKU_INFORMATION_QUERY_FAILED);
        }

        WmsAllocatedInventoryWarehouseRespVo result = new WmsAllocatedInventoryWarehouseRespVo();
        // 顶部展示字段统一取自产品行快照，前端不再回退父页面行数据
        result.setPdId(product.getPdId());
        result.setPdCode(product.getPdCode());
        result.setPdCnName(product.getPdCnName());
        result.setMeterUnitName(product.getMeterUnitName());
        result.setOrderNum(product.getOrderNum());
        result.setReturnNum(product.getReturnNum());
        // 供货商名称与其它"仓库仓位-查看"出口同源，取 SKU 档案供应商
        result.setSupplierName(skuInfos.get(0).getSupplierName());
        // 分配合计 = 页签明细 allocatedQuantity 合计；校验已确保与退货总数量一致，待分配恒为 0
        BigDecimal pendingAllocationQty = product.getReturnNum().subtract(allocatedQuantity).max(BigDecimal.ZERO);
        result.setAllocatedQty(allocatedQuantity);
        result.setPendingAllocationQty(pendingAllocationQty);
        result.setAllocationCompleteFlag(pendingAllocationQty.signum() == 0);

        // 退货出库产品行为 SKU 级，页签仅含当前行一个 SKU
        WmsAllocatedInventorySkuTabRespVo skuTab = new WmsAllocatedInventorySkuTabRespVo();
        skuTab.setSkuPdId(product.getSkuPdId());
        skuTab.setSkuPdCode(product.getSkuPdCode());
        skuTab.setAllocatedQty(allocatedQuantity);
        skuTab.setPendingAllocationQty(pendingAllocationQty);
        skuTab.setAllocationCompleteFlag(pendingAllocationQty.signum() == 0);
        List<WmsAllocatedInventoryDetailRespVo> allocationDetails = BeanUtil.copyToList(
                remote.getAllocationDetails(), WmsAllocatedInventoryDetailRespVo.class);
        fillReturnQuantity(allocationDetails, batchRows);
        applyProductionEntryPositionDisplay(allocationDetails, batchRows);
        WmsAllocatedPositionUtil.applyBatchDisplay(allocationDetails, batchSwitchService.enabled());
        // 已提交单据按提交时间冻结剩余有效天数，取消提交后按未提交处理恢复实时口径
        WmsAllocatedPositionUtil.applyRemainingDays(allocationDetails,
                WmsAllocatedPositionUtil.toBaseDate(outbound.getSubmitDate()),
                PcsFlowStateEnum.pendingAfter(outbound.getFlowStatus()));
        skuTab.setAllocationItems(allocationDetails);
        result.setSkuTabs(List.of(skuTab));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 回填弹窗明细行的退货数量。
     *
     * <p>口径：退货数量取供应退货批次行（biz_supply_return_batch）的本次退货数量
     * return_qty，按仓库类型 + 系统批次号 + 外部批次号 与 WMS 分配明细行匹配。
     * 批次行无仓位维度，同一批次跨多仓位时每行重复展示同值，列合计可能大于退货
     * 总数量，与行级分配数量 allocatedQuantity 口径不同；同一批次来自多张入库单时
     * 按唯一键拆成多行，匹配时累加合计。</p>
     *
     * @param allocationDetails 仓库仓位批次分配明细行
     * @param batchRows         供应退货批次行
     */
    private void fillReturnQuantity(List<WmsAllocatedInventoryDetailRespVo> allocationDetails,
                                    List<BizSupplyReturnBatch> batchRows) {
        // 仓库类型 + 系统批次号 + 外部批次号 -> 本次退货数量合计；return_qty 为空的批次行不参与回填
        Map<String, BigDecimal> returnQtyByBatch = new HashMap<>();
        for (BizSupplyReturnBatch batch : batchRows) {
            if (batch.getReturnQty() != null) {
                returnQtyByBatch.merge(returnBatchKey(batch.getWarehouseType(), batch.getSystemBatchNo(),
                        batch.getExternalBatchNo()), batch.getReturnQty(), BigDecimal::add);
            }
        }
        for (WmsAllocatedInventoryDetailRespVo detail : allocationDetails) {
            detail.setReturnQuantity(returnQtyByBatch.get(returnBatchKey(detail.getWarehouseType(),
                    detail.getSystemBatchNo(), detail.getExternalBatchNo())));
        }
    }

    /**
     * 生成分批匹配键：仓库类型 + 系统批次号 + 外部批次号。
     *
     * @param warehouseType   仓库类型
     * @param systemBatchNo   系统批次号
     * @param externalBatchNo 外部批次号
     * @return 匹配键
     */
    private String returnBatchKey(Integer warehouseType, String systemBatchNo, String externalBatchNo) {
        return warehouseType + "|" + systemBatchNo + "|" + externalBatchNo;
    }

    /**
     * 生产入库单引用批次行用生产入库单的仓库仓位覆盖明细行展示。
     *
     * <p>产品口径：生产退货出的仓库仓位要与生产入库对应批次的仓库仓位保持一致。
     * WMS 分配指向的库存余额可能因销售退货等后续同批次入库落在其它仓库或无仓位
     * 余额上，弹窗展示的仓库仓位与生产入库单录入的不一致；批次行引用生产入库单时，
     * 改用生产入库单表头仓库与仓位选择记录（入库确认后的 WMS 净仓位批次）覆盖明细
     * 行的仓库仓位展示，仅影响弹窗展示口径，不改变 WMS 分配与出库扣减的库存事实。</p>
     *
     * @param allocationDetails 仓库仓位批次分配明细行
     * @param batchRows         供应退货批次行
     */
    private void applyProductionEntryPositionDisplay(List<WmsAllocatedInventoryDetailRespVo> allocationDetails,
                                                     List<BizSupplyReturnBatch> batchRows) {
        // 1. 仅处理引用生产入库单的批次行，其余入库单类型保持 WMS 分配口径
        List<BizSupplyReturnBatch> productionEntryRows = batchRows.stream()
                .filter(row -> Objects.equals(row.getInboundBillType(),
                        BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue()))
                .toList();
        if (CollUtil.isEmpty(productionEntryRows) || CollUtil.isEmpty(allocationDetails)) {
            return;
        }
        // 2. 批量加载生产入库单表头与仓位选择记录，循环内只做匹配与赋值
        List<Long> entryIds = productionEntryRows.stream().map(BizSupplyReturnBatch::getInboundBillId)
                .filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        List<Long> inboundProductIds = productionEntryRows.stream().map(BizSupplyReturnBatch::getInboundBillProductId)
                .filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        if (CollUtil.isEmpty(entryIds) || CollUtil.isEmpty(inboundProductIds)) {
            return;
        }
        Map<Long, PmProductionEntry> entryById = pmProductionEntryService.listByIds(entryIds).stream()
                .collect(toMap(PmProductionEntry::getEntryId, Function.identity(), (first, second) -> first));
        Map<Long, List<PmProductionEntryPositionSel>> positionSelsByProductId =
                pmProductionEntryPositionSelService.getProductPosByProductIds(inboundProductIds).stream()
                        .collect(groupingBy(PmProductionEntryPositionSel::getPdRelatedId));
        // 3. 批次键 -> 首个引用生产入库单的批次行；同一批次来自多张入库单时取第一条
        Map<String, BizSupplyReturnBatch> productionRowByBatchKey = new HashMap<>();
        productionEntryRows.forEach(row -> productionRowByBatchKey.putIfAbsent(
                returnBatchKey(row.getWarehouseType(), row.getSystemBatchNo(), row.getExternalBatchNo()), row));
        // 4. 逐明细行覆盖仓库仓位展示
        for (WmsAllocatedInventoryDetailRespVo detail : allocationDetails) {
            BizSupplyReturnBatch batchRow = productionRowByBatchKey.get(returnBatchKey(detail.getWarehouseType(),
                    detail.getSystemBatchNo(), detail.getExternalBatchNo()));
            if (Objects.isNull(batchRow)) {
                continue;
            }
            PmProductionEntry entry = entryById.get(batchRow.getInboundBillId());
            // 仓位选择记录按批次号精确匹配；同批次拆多仓位时取首条展示
            PmProductionEntryPositionSel positionSel = positionSelsByProductId
                    .getOrDefault(batchRow.getInboundBillProductId(), List.of()).stream()
                    .filter(sel -> Objects.equals(sel.getSystemBatchNo(), detail.getSystemBatchNo())
                            && Objects.equals(normalizedBatchNo(sel.getExternalBatchNo()),
                            normalizedBatchNo(detail.getExternalBatchNo())))
                    .findFirst().orElse(null);
            if (Objects.isNull(entry) || Objects.isNull(positionSel)) {
                // 仓库表头或仓位记录缺失时保持 WMS 分配口径展示，不部分覆盖
                continue;
            }
            detail.setWarehouseId(entry.getWarehouseId());
            detail.setWarehouseName(entry.getWarehouseName());
            detail.setPositionId(positionSel.getPositionId());
            detail.setPositionCode(positionSel.getPositionCode());
            // ERP 仓位主数据仅有编码，仓位名称与编码同源展示
            detail.setPositionName(positionSel.getPositionCode());
        }
    }

    /**
     * 外部批次号空值口径统一：仓位选择记录空批次号以空串落库，明细行侧为 null，比较前先对齐。
     *
     * @param batchNo 待规范化的批次号
     * @return 空白统一返回 null，其余原样返回
     */
    private String normalizedBatchNo(String batchNo) {
        return batchNo == null || batchNo.isBlank() ? null : batchNo;
    }

    /**
     * 编辑出库单
     *
     * @param billId 出库单id
     * @return 查询结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateOutboundDelivery(Long billId, WmsReturnOutboundDeliveryVo editVo) {
        WmsReturnOutboundDelivery outboundDelivery = selectById(billId);
        // 已完成的出库单不可修改
        if (Objects.equals(outboundDelivery.getBillStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_OUTBOUND_ORDERS_CANNOT_BE_MODIFIED);
        }
        // 出库单校验运输方案
        BizOrderTransPlanCard transPlanCard = editVo.getTransPlanCard();
        if (CollUtil.isNotEmpty(transPlanCard.getTransPlans())) {
            for (BizOrderTransPlan transPlan : transPlanCard.getTransPlans()) {
                if (ObjectUtil.hasEmpty(transPlan.getCurrencyId(), transPlan.getCurrencyName())) {
                    throw new ServiceException(WmsErrorCode.E44370);
                }
            }
        }
        WmsReturnOutboundDelivery updateOutboundDelivery = editVo.getReturnOutboundDelivery();
        // 默认协作人
        if (Objects.isNull(updateOutboundDelivery.getCooperationBy())) {
            updateOutboundDelivery.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        BeanUtil.copyProperties(updateOutboundDelivery, outboundDelivery);
        updateBillStatus(billId, outboundDelivery);
        baseMapper.updateById(outboundDelivery);
        // 出库单处理运输方案
        orderTransPlanService.transPlanManage(transPlanCard);
        // 出库单产品更新
        productService.updateProductsRemark(editVo.getProducts());
        return BaseResult.ofSuccess(outboundDelivery);
    }

    private void updateBillStatus(Long billId, WmsReturnOutboundDelivery returnOutboundDelivery) {
        if (Objects.equals(returnOutboundDelivery.getFlowStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(billId);
        }
    }

    /**
     * 出库单提交审核
     *
     * @param editVo 实体
     * @return 编辑结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsReturnOutboundDelivery.class, ids = "#billId", statusColumn = "bill_status")
    public BaseResult<Object> submit(Long billId, WmsReturnOutboundDeliveryVo editVo) {
        WmsReturnOutboundDelivery returnOutboundDelivery = selectById(billId);
        if (Objects.equals(returnOutboundDelivery.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_DOCUMENTS_CANNOT_BE_SUBMITTED);
        }
        if (Objects.equals(returnOutboundDelivery.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.DOCUMENTS_IN_EXECUTION_CANNOT_BE_SUBMITTED_AGAIN);
        }
        // 提交前反查源供应退货单的分配仓库，命中活动盘点保护则拦截（E44495）
        checkSupplyReturnStocktakeGuard(returnOutboundDelivery);
        WmsReturnOutboundDelivery editOutboundDelivery = editVo.getReturnOutboundDelivery();
        String lockKey = RedisDataKeyEnum.WMS_RETURN_OUT_BOUND_IS_OPERATING.getRealKey(editOutboundDelivery.getTenantId(), editOutboundDelivery.getOrgId(), editOutboundDelivery.getBillId());
        // 尝试获取分布式锁
        if (!RedisUtil.strSetIfAbsent(lockKey, "1", RedisDataKeyEnum.WMS_RETURN_OUT_BOUND_IS_OPERATING.getExpire())) {
            //键不存在：设置键值对，并返回 true 表示设置成功。
            //键已存在：不进行任何操作，并返回 false 表示设置失败
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_IS_BEING_OPERATED);
        }
        try {
            editOutboundDelivery.setFlowStatus(PcsFlowStateEnum.PENDING.getCode());
            editOutboundDelivery.setSubmitDate(new Date());
            BaseResult<Object> updateOutboundDelivery = updateOutboundDelivery(billId, editVo);
            if (!updateOutboundDelivery.isSuccess()) {
                return updateOutboundDelivery;
            }
            // 提交审核流程
            processOperation.createProcess(getPcsSubmitParam(returnOutboundDelivery, billId, editOutboundDelivery))
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedAfter)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectAfter)
                    .setStateColumn(WmsReturnOutboundDelivery::getFlowStatus)
                    .start();
            return BaseResult.ofSuccess(true);
        } finally {
            // 释放分布式锁
            RedisUtil.delete(lockKey);
        }
    }

    /**
     * 出库单提交前校验源供应退货单的分配仓库不存在活动盘点保护。
     *
     * <p>出库单本身无仓库字段，分配仓库随源供应退货单（动作 34 占用并按批次分配）落在 WMS。
     * 查询锚与动作 34 报文一致：占用/分配的源单与执行单据均为供应退货单自身。</p>
     *
     * @param outbound 供应退货出库单
     */
    private void checkSupplyReturnStocktakeGuard(WmsReturnOutboundDelivery outbound) {
        if (!JHLongUtil.isNotNullOrZero(outbound.getSourceOrderId())) {
            return;
        }
        BizSupplyReturn sourceOrder = bizSupplyReturnCallbackService.getById(outbound.getSourceOrderId());
        if (sourceOrder == null) {
            return;
        }
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(sourceOrder.getBillType());
        sourceBill.setBusinessBillId(sourceOrder.getId());
        sourceBill.setBusinessBillCode(sourceOrder.getBillCode());
        sourceBill.setBusinessBillCreatorId(sourceOrder.getCreateBy());
        AllocatedInventoryBatchQueryReqDto query = new AllocatedInventoryBatchQueryReqDto();
        query.setOrgId(outbound.getOrgId());
        query.setSourceBill(sourceBill);
        takeStockBillService.checkWarehousesForOutbound(
                wmsInvRemoteQueryService.allocatedInventoryBatchQuery(query).stream()
                        .map(AllocatedInventoryRespDto::getWarehouseId).filter(Objects::nonNull)
                        .collect(Collectors.toSet()));
    }

    /**
     * 获取提交参数
     *
     * @param returnOutboundDelivery 出库单
     * @param billId                 出库单ID
     * @param editOutboundDelivery   出库单
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(WmsReturnOutboundDelivery returnOutboundDelivery, Long billId, WmsReturnOutboundDelivery editOutboundDelivery) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(returnOutboundDelivery.getInstanceId());
        p.setFormId(billId);
        p.setFormCode(returnOutboundDelivery.getBillCode());
        p.setPreparedBy(editOutboundDelivery.getPreparedBy());
        p.setPreparedName(editOutboundDelivery.getPreparedName());
        p.setBillDate(editOutboundDelivery.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY.getValue());
        p.setBizFormData(editOutboundDelivery);
        return p;
    }

    /**
     * 出库单审核通过之后逻辑
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsReturnOutboundDelivery.class, ids = "#billId", statusColumn = "bill_status")
    public PcsBizEventResult approvedAfter(Long billId) {
        log.info("出库单审核通过  {}", billId);
        WmsReturnOutboundDelivery returnOutboundDelivery = baseMapper.selectById(billId);
        if (Objects.isNull(returnOutboundDelivery)) {
            log.error("出库单审核通过 afterApproved billId = {}", billId);
            return PcsBizEventResult.fail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        dealOutbound(billId, returnOutboundDelivery);
        return PcsBizEventResult.success();
    }

    /**
     * 出库单审核驳回之后逻辑
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsReturnOutboundDelivery.class, ids = "#billId", statusColumn = "bill_status")
    public PcsBizEventResult rejectAfter(Long billId) {
        log.info("出库单审核驳回 rejectAfter {}", billId);
        WmsReturnOutboundDelivery returnOutboundDelivery = baseMapper.selectById(billId);
        if (Objects.isNull(returnOutboundDelivery)) {
            log.error("出库单审核通过 afterApproved billId = {}", billId);
            return PcsBizEventResult.fail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        // 更新出库单状态 为未出库
        returnOutboundDelivery.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        returnOutboundDelivery.setBillStatus(WmsOutboundStatusEnum.UN_OUTBOUND.getValue());
        baseMapper.updateById(returnOutboundDelivery);
        return PcsBizEventResult.success();
    }

    /**
     * 出库单审核通过后：登记可靠派发组消费上游供应退货单已分配库存。
     * WMS 拣货并确认出库成功后由完成事务更新出库单已出库、完成成本结转并回写退货单完成；
     * 出库单状态更新不再放在审核事务内，避免 WMS 未扣库存但单据已标已出库。
     *
     * @param formId                 出库单id
     * @param returnOutboundDelivery 出库单信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void dealOutbound(Long formId, WmsReturnOutboundDelivery returnOutboundDelivery) {
        List<WmsReturnOutboundDeliveryProduct> products = productService.listByBillId(returnOutboundDelivery.getBillId());
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.E44378);
        }
        if (isSupplyReturnType(returnOutboundDelivery.getSourceOrderType())) {
            // 供应退货出库单：登记可靠派发组（动作 14 拣货并出库），审核事务提交后派发
            dealSupplyReturnOutbound(returnOutboundDelivery, products);
        } else {
            throw new ServiceException(WmsErrorCode.UNSUPPORT_ORDER_TYPE, returnOutboundDelivery.getSourceOrderType());
        }
    }

    /**
     * 供应退货出库单：登记可靠派发组执行 WMS 拣货并确认出库。
     *
     * @param outbound 退货出库单
     * @param products 退货出库单产品行
     */
    private void dealSupplyReturnOutbound(WmsReturnOutboundDelivery outbound,
                                          List<WmsReturnOutboundDeliveryProduct> products) {
        BizSupplyReturn sourceOrder = bizSupplyReturnCallbackService.getById(outbound.getSourceOrderId());
        if (Objects.isNull(sourceOrder)) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, outbound.getSourceOrderId());
        }
        List<BizSupplyReturnBatch> rows = bizSupplyReturnBatchService.listByBill(sourceOrder.getId());
        if (CollUtil.isEmpty(rows)) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, sourceOrder.getBillCode());
        }
        registerOutboundDispatch(sourceOrder, outbound, rows, products);
    }

    /**
     * 出库审核登记可靠派发组：PO 报文、操作号与生效时间在审核事务内一次固化，
     * 提交后同步派发一轮，异常交由恢复任务按原报文补偿。
     *
     * @param sourceOrder 供应退货单
     * @param outbound    退货出库单
     * @param rows        供应退货批次行
     * @param products    退货出库单产品行
     */
    private void registerOutboundDispatch(BizSupplyReturn sourceOrder, WmsReturnOutboundDelivery outbound,
                                          List<BizSupplyReturnBatch> rows,
                                          List<WmsReturnOutboundDeliveryProduct> products) {
        WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> request =
                supplyReturnWmsRemoteService.buildPickAndOutboundRequest(sourceOrder, outbound, rows, products);
        SagaStepCommand outboundStep = new SagaStepCommand();
        outboundStep.setStepNo(1);
        outboundStep.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        outboundStep.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        outboundStep.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        outboundStep.setExecutorKey(WmsSagaRouteEnum.PICK_AND_OUTBOUND.getValue());
        outboundStep.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        // 动作 14 已产生不可逆库存事实，不自动补偿；被 WMS 明确拒绝时按业务失败终态关闭并释放门禁键，
        // 出库单保持待出库可人工重新发起
        outboundStep.setFailurePolicy(SagaCompensationPolicyEnum.NO_COMPENSATION.getValue());
        outboundStep.setCriticalFlag(1);
        outboundStep.setFailureHandlerKey(ReturnOutboundFailureSagaHandler.HANDLER_KEY);
        outboundStep.setActionType(WmsActionTypeEnum.PICK_AND_OUTBOUND.getActionType());
        outboundStep.setRequest(request);
        ReturnOutboundConfirmDispatchContext context = new ReturnOutboundConfirmDispatchContext();
        context.setOutboundBillId(outbound.getBillId());
        context.setSourceOrderId(outbound.getSourceOrderId());
        context.setBillStatus(outbound.getBillStatus());
        context.setFlowStatus(outbound.getFlowStatus());
        context.setTargetFlowStatus(BizCommonCheckUtils.stableApprovalStatus(outbound.getInstanceId()));
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SHIP.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY.getValue());
        command.setBusinessId(outbound.getBillId());
        command.setRootBusinessId(outbound.getBillId());
        command.setBusinessCode(outbound.getBillCode());
        String contextJson = JSON.toJSONString(context);
        command.setOldStateJson(contextJson);
        SagaStepCommand costSettlementStep = new SagaStepCommand();
        costSettlementStep.setStepNo(2);
        costSettlementStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        costSettlementStep.setDependsOnStepNo(1);
        costSettlementStep.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        costSettlementStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        costSettlementStep.setHandlerKey(ReturnOutboundCostSettlementSagaHandler.HANDLER_KEY);
        costSettlementStep.setHandlerPayload(contextJson);
        SagaStepCommand costSyncStep = new SagaStepCommand();
        costSyncStep.setStepNo(3);
        costSyncStep.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        costSyncStep.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        costSyncStep.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        costSyncStep.setDependsOnStepNo(2);
        costSyncStep.setExecutorKey(WmsSagaRouteEnum.COST_SYNC.getValue());
        costSyncStep.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        costSyncStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        costSyncStep.setActionType(WmsActionTypeEnum.COST_SYNC.getActionType());
        // 操作号在首次登记时固定，请求正文由步骤 2 结转后固化绑定
        costSyncStep.setOperationId(request.getOperationId() + "-COST-SYNC");
        SagaStepCommand completionStep = new SagaStepCommand();
        completionStep.setStepNo(4);
        completionStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        completionStep.setDependsOnStepNo(3);
        completionStep.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        completionStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        completionStep.setHandlerKey(ReturnOutboundConfirmDispatchCompletionService.HANDLER_KEY);
        completionStep.setHandlerPayload(contextJson);
        command.setSteps(List.of(outboundStep, costSettlementStep, costSyncStep, completionStep));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
    }

    /**
     * 出库 Saga 步骤 2 业务：校验动作 14 回执后按实际出库事实结转成本并组装动作 21 报文。
     *
     * <p>报文交回 Saga 步骤服务固化；结转按操作号幂等，重试不会重复计算。</p>
     *
     * @param context     登记时固化的完成上下文
     * @param operationId 动作 14 的稳定操作号
     * @param response    WMS 拣货出库成功回执
     * @return 已固化的 WMS 动作 21 成本同步请求
     */
    public WarehouseOperationReqDto<CostResultSyncReqDto> settleSupplyReturnOutboundCost(
            ReturnOutboundConfirmDispatchContext context, String operationId,
            PickAndOutboundConfirmRespDto response) {
        WmsReturnOutboundDelivery outbound = baseMapper.selectById(context.getOutboundBillId());
        if (Objects.isNull(outbound)) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        BizSupplyReturn sourceOrder = bizSupplyReturnCallbackService.getById(context.getSourceOrderId());
        if (Objects.isNull(sourceOrder)) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, context.getSourceOrderId());
        }
        List<BizSupplyReturnBatch> rows = bizSupplyReturnBatchService.listByBill(sourceOrder.getId());
        List<WmsReturnOutboundDeliveryProduct> products = productService.listByBillId(outbound.getBillId());
        if (CollUtil.isEmpty(rows) || CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, sourceOrder.getBillCode());
        }
        // 1. 逐行校验 WMS 拣货、出库响应与批次行数量一致
        supplyReturnWmsRemoteService.validatePickAndOutboundResponse(operationId, rows, response);
        // 2. 按同一 operationId 查询事实并完成 FIFO/MWAM 双账结转，返回动作 21 报文
        return supplyReturnOutboundCostIntegrationService.settleForSync(
                sourceOrder, outbound, rows, products, operationId);
    }

    /**
     * 出库 Saga 步骤 4 业务：动作 21 已成功，只按登记快照 CAS 更新出库单已出库
     * 并回写供应退货单已完成，失败重试只补 ERP 状态收尾。
     *
     * @param context 登记时固化的完成上下文
     */
    public void finishSupplyReturnOutbound(ReturnOutboundConfirmDispatchContext context) {
        WmsReturnOutboundDelivery outbound = baseMapper.selectById(context.getOutboundBillId());
        if (Objects.isNull(outbound)) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        // CAS 更新出库单已出库：仅登记时状态可推进，窗口期单据被取消或人工干预时拒绝完成
        advanceOutboundStatus(context);
        // 回写供应退货单已完成、已出库
        bizSupplyReturnCallbackService.updateOutboundStatus(context.getSourceOrderId());
    }

    /**
     * 出库派发完成事务（存量两步链路兼容）：CAS 更新出库单已出库、按派发操作号完成
     * FIFO/MWAM 成本结转并直调动作 21，最后回写供应退货单已完成。
     *
     * @param context     登记时固化的完成上下文
     * @param operationId 本次派发操作号
     * @param response    WMS 拣货出库成功响应
     */
    public void completeSupplyReturnOutbound(ReturnOutboundConfirmDispatchContext context, String operationId,
                                             PickAndOutboundConfirmRespDto response) {
        WmsReturnOutboundDelivery outbound = baseMapper.selectById(context.getOutboundBillId());
        if (Objects.isNull(outbound)) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        BizSupplyReturn sourceOrder = bizSupplyReturnCallbackService.getById(context.getSourceOrderId());
        if (Objects.isNull(sourceOrder)) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, context.getSourceOrderId());
        }
        List<BizSupplyReturnBatch> rows = bizSupplyReturnBatchService.listByBill(sourceOrder.getId());
        List<WmsReturnOutboundDeliveryProduct> products = productService.listByBillId(outbound.getBillId());
        if (CollUtil.isEmpty(rows) || CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, sourceOrder.getBillCode());
        }
        // 1. 逐行校验 WMS 拣货、出库响应与批次行数量一致
        supplyReturnWmsRemoteService.validatePickAndOutboundResponse(operationId, rows, response);
        // 2. CAS 更新出库单已出库：仅登记时状态可推进，窗口期单据被取消或人工干预时拒绝完成
        advanceOutboundStatus(context);
        // 3. WMS 实物出库成功后，按同一 operationId 查询事实并完成 FIFO/MWAM 双账结转、直调动作 21。
        supplyReturnOutboundCostIntegrationService.settle(sourceOrder, outbound, rows, products, operationId);
        // 4. 回写供应退货单已完成、已出库
        bizSupplyReturnCallbackService.updateOutboundStatus(context.getSourceOrderId());
    }

    /**
     * CAS 更新出库单已出库：仅登记时状态可推进，窗口期单据被取消或人工干预时拒绝完成。
     *
     * <p>CAS 只比对单据状态快照：审批触发器执行后流程引擎会把 flow_status 推进为
     * 已通过/无流程（AGREED/EMPTY），与登记快照的“审批中”必然不一致，不能作为 CAS 条件。</p>
     */
    private void advanceOutboundStatus(ReturnOutboundConfirmDispatchContext context) {
        Integer targetFlowStatus = context.getTargetFlowStatus();
        if (targetFlowStatus == null) {
            WmsReturnOutboundDelivery current = baseMapper.selectById(context.getOutboundBillId());
            targetFlowStatus = BizCommonCheckUtils.stableApprovalStatus(current == null ? null : current.getInstanceId());
        }
        boolean updated = update(new LambdaUpdateWrapper<WmsReturnOutboundDelivery>()
                .set(WmsReturnOutboundDelivery::getBillStatus, WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())
                .set(WmsReturnOutboundDelivery::getFlowStatus, targetFlowStatus)
                .set(WmsReturnOutboundDelivery::getActualShippingDate, new Date())
                .eq(WmsReturnOutboundDelivery::getBillId, context.getOutboundBillId())
                .eq(WmsReturnOutboundDelivery::getBillStatus, context.getBillStatus()));
        if (!updated) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_IS_BEING_OPERATED);
        }
    }

    /**
     * 出库单取消提交(只能单个取消)
     *
     * @param billId 出库单id
     * @return 取消提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsReturnOutboundDelivery.class, ids = "#billId", statusColumn = "bill_status")
    public BaseResult<Object> cancelSubmit(Long billId) {
        // 1. 派发窗口期禁止取消提交：WMS 已按登记快照出库，取消会使完成 CAS 失去载体并冻结在重试中
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY.getValue(), billId)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        // 2. 已出库（含无审批流单据）禁止取消提交：库存已扣减且本链路无冲销，复位会造成二次出库
        if (!Objects.equals(selectById(billId).getBillStatus(), WmsOutboundStatusEnum.UN_OUTBOUND.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }
        // 3. 重置单据状态；无审批流单据（flow_status=EMPTY）没有流程实例可取消
        WmsReturnOutboundDelivery returnOutboundDelivery = selectById(billId);
        boolean noApproveFlowBill = Objects.equals(returnOutboundDelivery.getFlowStatus(), PcsFlowStateEnum.EMPTY.getCode());
        returnOutboundDelivery.setBillStatus(WmsOutboundStatusEnum.UN_OUTBOUND.getValue());
        returnOutboundDelivery.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.updateById(returnOutboundDelivery);
        log.info("退货出库单取消提交完成，billId={}，noApproveFlowBill={}", billId, noApproveFlowBill);
        if (noApproveFlowBill) {
            return BaseResult.ofSuccess();
        }
        // 4. 取消提交审核流程
        return processOperation.cancel(billId);
    }

    /**
     * 根据ID查询退货出库单
     *
     * @param billId 退货出库单ID
     * @return 退货出库单信息
     */
    public WmsReturnOutboundDelivery selectById(Long billId) {
        WmsReturnOutboundDelivery returnOutboundDelivery = baseMapper.selectById(billId);
        if (Objects.isNull(returnOutboundDelivery)) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        return returnOutboundDelivery;
    }

    /**
     * 通过ID查询单条数据
     *
     * @param billId 出库单id
     * @return 实例对象
     */
    public BaseResult<WmsReturnOutboundDeliveryVo> getOutboundDetail(Long billId) {
        WmsReturnOutboundDelivery returnOutboundDelivery = selectById(billId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(returnOutboundDelivery) || !Objects.equals(returnOutboundDelivery.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.E44484);
        }
        WmsReturnOutboundDeliveryVo outboundDeliveryVo = new WmsReturnOutboundDeliveryVo();
        // 出库单基本信息
        setUserName(returnOutboundDelivery);
        outboundDeliveryVo.setReturnOutboundDelivery(returnOutboundDelivery);
        // 出运计划单的运输方案
        BizOrderTransPlanCard card = orderTransPlanService.getTransPlanByBillId(returnOutboundDelivery.getBillId());
        outboundDeliveryVo.setTransPlanCard(card);
        // 出库单产品信息
        List<WmsReturnOutboundDeliveryProduct> pdList = productService.listByBillId(billId);
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(pdList, WmsReturnOutboundDeliveryProduct::getPdId, "pdMainPath");
        outboundDeliveryVo.setProducts(pdList);
        return BaseResult.ofSuccess(outboundDeliveryVo);
    }

    /**
     * 查询退货出库单列表
     *
     * @param delivery 查询条件
     * @return 退货出库单列表
     */
    public List<WmsReturnOutboundDelivery> selectList(WmsReturnOutboundDelivery delivery) {
        return baseMapper.selectList(delivery);
    }

    /**
     * 判断源单是否已生成有效退货出库单。
     */
    public boolean existsBySourceOrder(Long sourceOrderId, Integer sourceOrderType, Long orgId, Long tenantId) {
        WmsReturnOutboundDelivery query = new WmsReturnOutboundDelivery();
        query.setSourceOrderId(sourceOrderId);
        query.setSourceOrderType(sourceOrderType);
        query.setOrgId(orgId);
        query.setTenantId(tenantId);
        query.setDeleteFlag(0);
        return CollUtil.isNotEmpty(selectList(query));
    }

    private static void setQueryParam(WmsReturnOutboundDeliveryPageVo reqVo, SecurityUserInfo user) {
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (reqVo.getEndTime() != null) {
            reqVo.setEndTime(DateUtil.offsetDay(reqVo.getEndTime(), 1));
        }
    }

    /**
     * 出库单分页列表查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<WmsReturnOutboundDeliveryPageRespVo>> getPageNoPermission(WmsReturnOutboundDeliveryPageVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParam(reqVo, user);
        Page<WmsReturnOutboundDeliveryPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<WmsReturnOutboundDeliveryPageRespVo> deliveryBases = baseMapper.getPageNoPermission(page, reqVo);
        setUserName(deliveryBases.getRecords(), UserLocaleContextHolder.getLocale());
        return BaseResult.ofSuccess(deliveryBases);
    }

    /**
     * 出库单分页列表查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<WmsReturnOutboundDeliveryPageRespVo>> getOutboundPage(WmsReturnOutboundDeliveryPageVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParam(reqVo, user);
        Page<WmsReturnOutboundDeliveryPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<WmsReturnOutboundDeliveryPageRespVo> deliveryBases = baseMapper.getPage(page, reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        setUserName(deliveryBases.getRecords(), locale);
        return BaseResult.ofSuccess(deliveryBases);
    }

    public BaseResult<List<DownListVo>> funnelBusinessType(WmsReturnOutboundDeliveryPageVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParam(reqVo, user);
        List<DownListVo> data = baseMapper.funnelBusinessType(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(item ->
                item.setValue(i18nConverter.convertConstant(item.getId().intValue(), locale)));
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUser>> funnelPrepared(WmsReturnOutboundDeliveryPageVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParam(reqVo, user);
        Page<SysUser> data = baseMapper.funnelPrepared(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 退货出库单-协作人漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return List<SysUser>
     */
    public BaseResult<Page<SysUser>> funnelCooperation(WmsReturnOutboundDeliveryPageVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParam(reqVo, user);
        Page<SysUser> data = baseMapper.funnelCooperation(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(item -> {
            if (Objects.equals(item.getUserId(), NumberConstants.LONG_ZERO)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 退货出库单-销售制单人漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return List<SysUser>
     */
    public BaseResult<Page<SysUser>> funnelSalePrepared(WmsReturnOutboundDeliveryPageVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParam(reqVo, user);
        Page<SysUser> data = baseMapper.funnelSalePrepared(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(item -> {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 退货出库单-创建人漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return List<SysUser>
     */
    public BaseResult<Page<SysUser>> funnelCreator(WmsReturnOutboundDeliveryPageVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParam(reqVo, user);
        Page<SysUser> creator = baseMapper.funnelCreator(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        creator.getRecords().forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(creator);
    }

    /**
     * 设置用户名称
     *
     * @param records 数据列表
     */
    private void setUserName(List<WmsReturnOutboundDeliveryPageRespVo> records, Locale locale) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> userIdList = records.stream().map(WmsReturnOutboundDeliveryPageRespVo::getCreateBy).collect(toList());
        userIdList.addAll(records.stream().map(WmsReturnOutboundDeliveryPageRespVo::getCooperationBy).toList());
        userIdList = userIdList.stream().distinct().toList();

        List<SysUser> sysUsersList = sysUserService.listByIds(userIdList);
        Map<Long, String> userNameMap = sysUsersList.stream().collect(toMap(SysUser::getUserId, SysUser::getRealName));
        userNameMap.put(CommonConstants.SYSTEM_BY, i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));

        for (WmsReturnOutboundDeliveryPageRespVo r : records) {
            r.setCreateName(userNameMap.getOrDefault(r.getCreateBy(), StringUtils.EMPTY));
            r.setCooperationName(userNameMap.getOrDefault(r.getCooperationBy(), StringUtils.EMPTY));
        }
    }

    private void setUserName(WmsReturnOutboundDelivery deliveryBase) {
        if (Objects.isNull(deliveryBase)) {
            return;
        }
        Set<Long> userSets = Sets.newHashSet(deliveryBase.getCreateBy(), deliveryBase.getCooperationBy());
        List<SysUser> sysUsersList = sysUserService.listByIds(Lists.newArrayList(userSets));
        Map<Long, String> userNameMap = sysUsersList.stream().collect(toMap(SysUser::getUserId, SysUser::getRealName));
        deliveryBase.setCooperationName(userNameMap.getOrDefault(deliveryBase.getCooperationBy(), StringUtils.EMPTY));
        if (Objects.equals(deliveryBase.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            deliveryBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        }
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<WmsReturnOutboundDeliveryVo> result = getOutboundDetail(orderId);
        if (!result.isSuccess()) {
            return null;
        }
        WmsReturnOutboundDeliveryVo infoVo = result.getData();
        WmsReturnOutboundPrintVo printResp = new WmsReturnOutboundPrintVo();
        printResp.setFormId(orderId);
        WmsReturnOutboundDelivery deliveryBase = infoVo.getReturnOutboundDelivery();
        WmsReturnOutboundPrintVo.PrintBaseInfo printBaseInfo = new WmsReturnOutboundPrintVo.PrintBaseInfo();
        fillBaseInfo(printBaseInfo, deliveryBase, printResp);
        List<WmsReturnOutboundDeliveryProduct> products = infoVo.getProducts();
        List<WmsReturnOutboundPrintVo.PrintProductInfo> printProductInfos = new ArrayList<>();
        for (WmsReturnOutboundDeliveryProduct product : products) {
            WmsReturnOutboundPrintVo.PrintProductInfo printProductInfo = new WmsReturnOutboundPrintVo.PrintProductInfo();
            fillProductInfo(product, printProductInfo);
            printProductInfos.add(printProductInfo);
        }
        printResp.setProducts(printProductInfos);
        printResp.setPrintOrgId(deliveryBase.getOrgId());
        printResp.setPrintUserId(deliveryBase.getCreateBy());
        printResp.setOrderFlowStatus(deliveryBase.getFlowStatus());
        printResp.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(deliveryBase.getInstanceId()));
        return printResp;
    }

    private static void fillBaseInfo(WmsReturnOutboundPrintVo.PrintBaseInfo printBaseInfo,
                                     WmsReturnOutboundDelivery baseVo,
                                     WmsReturnOutboundPrintVo printResp) {
        BeanUtil.copyProperties(baseVo, printBaseInfo);
        printBaseInfo.setSourceOrderTypeName(BizSourceBillTypeEnum.getDescByValue(baseVo.getSourceOrderType()));
        printBaseInfo.setBusinessTypeName(BizSourceBillTypeEnum.getDescByValue(baseVo.getBusinessType()));
        printResp.setBase(printBaseInfo);
    }

    private void fillProductInfo(WmsReturnOutboundDeliveryProduct product,
                                 WmsReturnOutboundPrintVo.PrintProductInfo printProductInfo) {
        BeanUtil.copyProperties(product, printProductInfo);
    }

    /**
     * 协作人变更
     *
     * @param reqVo 参数
     * @return {@link BaseResult }<{@link Object }>
     */
    public BaseResult<Object> updateBatchCoordinator(WmsReturnOutboundCoordinatorReqVo reqVo) {
        List<WmsReturnOutboundDelivery> result = Lists.newArrayList();
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            // 根据订单id获取订单信息
            List<WmsReturnOutboundDelivery> returnOutboundDeliveries = listByIds(reqVo.getOrderIds());
            result.addAll(returnOutboundDeliveries);
        } else {
            WmsReturnOutboundDeliveryPageVo pageVo = reqVo.getReqVo();
            setQueryParam(pageVo, user);
            Page<WmsReturnOutboundDeliveryPageRespVo> page = new Page<>(NumberConstants.INTEGER_ONE, Integer.MAX_VALUE);
            Page<WmsReturnOutboundDeliveryPageRespVo> orderPage = baseMapper.getPage(page, pageVo);
            result.addAll(orderPage.getRecords());
        }
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess();
        }
        List<Long> idList = result.stream().map(WmsReturnOutboundDelivery::getBillId).toList();
        return QuickSqlUtil.updateBatchCoordinator(baseMapper, idList, reqVo.getCooperationBy(), ColumnUtil.getFieldNameToUnderlineCase(WmsReturnOutboundDelivery::getBillId));
    }

    /**
     * 采购退货单、生产退货单生成出库单
     *
     * @param generateVo 生成出库单参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateOutboundSheet(WmsReturnOutboundDeliveryGenerateVo generateVo) {
        log.info("generateOutboundSheet param = {}", generateVo);
        // 参数校验
        validParam(generateVo);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (isSupplyReturnType(generateVo.getSourceOrderType())
                && existsBySourceOrder(generateVo.getSourceOrderId(), generateVo.getSourceOrderType(),
                user.getOrgId(), user.getTenantId())) {
            log.info("供应退货单已生成退货出库单，跳过重复生成，sourceOrderId={}",
                    generateVo.getSourceOrderId());
            return;
        }
        WmsReturnOutboundDelivery returnOutboundDelivery = new WmsReturnOutboundDelivery();
        BeanUtil.copyProperties(generateVo, returnOutboundDelivery);
        long billId = IdWorker.getId();
        Locale locale = UserLocaleContextHolder.getLocale();
        returnOutboundDelivery.setBillId(billId);
        // 生成出库单编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.RETURN_OUTBOUND_DELIVERY, BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY,
                returnOutboundDelivery.getBillId(), returnOutboundDelivery.getBillCode(), user.getOrgId(), user.getTenantId());
        String billCode = codeRuleBillService.getCodeAndValidRepeat(paramVo);
        returnOutboundDelivery.setBillCode(billCode);
        // 单据状态 默认未出库
        returnOutboundDelivery.setBillStatus(WmsOutboundStatusEnum.UN_OUTBOUND.getValue());
        returnOutboundDelivery.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        returnOutboundDelivery.setBillDate(new Date());
        returnOutboundDelivery.setCreateBy(CommonConstants.SYSTEM_BY);
        returnOutboundDelivery.setOrgId(user.getOrgId());
        returnOutboundDelivery.setBusinessType(generateVo.getSourceOrderType());
        baseMapper.insert(returnOutboundDelivery);
        // 新增出库单产品信息
        generateVo.getProductList().forEach(product -> product.setBillId(billId));
        productService.saveBatch(generateVo.getProductList());
        // 生产退货单、采购退货单 会有运输方案
        List<BizOrderTransPlan> orderTransPlans = generateVo.getOrderTransPlans();
        if (CollUtil.isNotEmpty(orderTransPlans)) {
            orderTransPlans.forEach(trans -> {
                // 如果上游运输方案未指定币别 则按上游主单据币别进行
                if (Objects.isNull(trans.getCurrencyId())) {
                    trans.setCurrencyId(generateVo.getCurrencyId());
                    trans.setCurrencyName(generateVo.getCurrencyName());
                }
            });
            BizOrderTransPlanCard card = new BizOrderTransPlanCard();
            card.setBillId(billId);
            card.setBillType(BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY.getValue());
            card.setBillCode(returnOutboundDelivery.getBillCode());
            card.setTransPlans(orderTransPlans);
            orderTransPlanService.transPlanManage(card);
        }
        // 生成订单追溯信息
        orderTraceService.insert(BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY, billId, billCode, generateVo.getSourceOrderId());
        //增加备注传递信息保存
        List<WmsOrderRemark> remarks = new ArrayList<>();
        wmsOrderRemarkService.orderSaveAddRemark(billId, returnOutboundDelivery.getBillCode(), remarks);
    }

    /**
     * 生成出库单入参校验
     *
     * @param generateVo 生成出库单入参
     */
    private void validParam(WmsReturnOutboundDeliveryGenerateVo generateVo) {
        if (Objects.isNull(generateVo)) {
            throw new ServiceException(WmsErrorCode.E44384);
        }
        if (ObjectUtil.hasEmpty(
                generateVo.getSourceOrderId(),
                generateVo.getSourceOrderType(),
                generateVo.getSourceOrderCode(),
                generateVo.getAddresserId(),
                generateVo.getAddresserName(),
                generateVo.getCurrencyId(),
                generateVo.getCurrencyName())) {
            log.error("generateOutboundDelivery validParam has empty param {}", generateVo);
            throw new ServiceException(WmsErrorCode.E44385);
        }
    }

    /**
     * 查询退货出库单产品映射
     *
     * @param billIds 出库单id集合
     * @return 退货出库单产品映射
     */
    public Map<Long, List<WmsReturnOutboundDeliveryProduct>> getReturnOutboundPdMap(List<Long> billIds) {
        Map<Long, List<WmsReturnOutboundDeliveryProduct>> productMap = new HashMap<>();
        for (Long billId : billIds) {
            List<WmsReturnOutboundDeliveryProduct> products = getOutboundPrd(billId);
            productMap.put(billId, products);
        }
        return productMap;
    }


    /**
     * 查询出库单产品信息
     *
     * @param billId 出库单id
     * @return 实例对象
     */
    public List<WmsReturnOutboundDeliveryProduct> getOutboundPrd(Long billId) {
        WmsReturnOutboundDelivery outboundDeliveryBase = selectById(billId);
        // 出库单产品信息
        return productService.listByBillId(outboundDeliveryBase.getBillId());
    }

    private boolean isSupplyReturnType(Integer billType) {
        return Objects.equals(billType, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue())
                || Objects.equals(billType, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue());
    }


}
