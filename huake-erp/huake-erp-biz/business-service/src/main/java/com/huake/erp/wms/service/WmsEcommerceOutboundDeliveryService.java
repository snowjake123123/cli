package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizEcommerceOutboundBaseMapper;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderProduct;
import com.huake.erp.business.entity.BizEcommerceOutboundBase;
import com.huake.erp.business.entity.BizEcommerceOutboundProduct;
import com.huake.erp.business.entity.BizEcommerceOutboundProductSku;
import com.huake.erp.business.entity.BizEcommerceOutboundTransport;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.service.BizEcommerceOrderProductService;
import com.huake.erp.business.service.BizEcommerceOrderService;
import com.huake.erp.business.service.BizEcommerceOrderStatusRefreshService;
import com.huake.erp.business.service.BizEcommerceOutboundProductService;
import com.huake.erp.business.service.BizEcommerceOutboundProductSkuService;
import com.huake.erp.business.service.BizEcommerceOutboundTransportService;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.util.BizEcommerceOutboundSubmitUtil;
import com.huake.erp.business.vo.req.BizEcommerceOutboundEditReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOutboundLogisticsInfoVo;
import com.huake.erp.business.vo.req.BizEcommerceOutboundPageReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOutboundTransportVo;
import com.huake.erp.business.vo.req.pd.snapshot.CommonSpuSnapshotConvertUtil;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundBaseDetailRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundDetailRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundLogisticsInfoRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundPageRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundProductRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundProductSkuRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundTodoUserVo;
import com.huake.erp.business.vo.resp.BizEcommerceOutboundTransportRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.AllocatedInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryWarehouseRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.CostContextDto;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmItemDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmItemRespDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmReqDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmRespDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.internal.model.EcommerceOutboundCostLines;
import com.huake.erp.wms.internal.model.EcommerceOutboundSagaContext;
import com.huake.erp.wms.service.inv.WmsCostResultSyncService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.service.inv.WmsInventoryCostOrchestrationService;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostEventCommand;
import com.huake.erp.wms.service.inv.model.CostEventType;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import com.huake.erp.wms.service.inv.model.CostSettlementResult;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventorySkuTabRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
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
import java.util.stream.Collectors;

/**
 * 电商出库单服务
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Service
@Slf4j
public class WmsEcommerceOutboundDeliveryService
        extends ServiceImpl<BizEcommerceOutboundBaseMapper, BizEcommerceOutboundBase> {

    private static final int PERMISSION_SCOPE_MINE = 1;
    private static final int PERMISSION_SCOPE_TEAM = 2;
    private static final int MAX_PAGE_SIZE = 200;
    private static final int INVENTORY_STOCK_UP_TYPE = 0;

    @Resource
    private BizEcommerceOutboundProductService bizEcommerceOutboundProductService;
    @Resource
    private BizEcommerceOutboundProductSkuService bizEcommerceOutboundProductSkuService;
    @Resource
    private BizEcommerceOutboundTransportService bizEcommerceOutboundTransportService;
    @Resource
    private BizEcommerceOrderService bizEcommerceOrderService;
    @Resource
    private BizEcommerceOrderProductService bizEcommerceOrderProductService;
    @Resource
    private BizProductSpuSnapshotService bizProductSpuSnapshotService;
    @Resource
    private BizProductSkuSnapshotService bizProductSkuSnapshotService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private WmsInventoryCostOrchestrationService costOrchestrationService;
    @Resource
    private WmsCostResultSyncService costResultSyncService;
    @Resource
    private EcommerceOutboundSagaService ecommerceOutboundSagaService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizEcommerceOrderStatusRefreshService bizEcommerceOrderStatusRefreshService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsTakeStockBillService takeStockBillService;

    /**
     * 电商出库单分页
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<BizEcommerceOutboundPageRespVo>> page(BizEcommerceOutboundPageReqVo reqVo) {
        BizEcommerceOutboundPageReqVo pageReqVo = initPageReqVo(reqVo);
        Page<BizEcommerceOutboundPageRespVo> page = baseMapper.page(new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize()), pageReqVo);
        fillPageTodoUser(page.getRecords());
        fillPagePreparedName(page.getRecords());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 按当前页出库单补齐待审核人，避免分页主查询全表聚合
     *
     * @param respList 页面数据
     */
    private void fillPageTodoUser(List<BizEcommerceOutboundPageRespVo> respList) {
        if (CollUtil.isEmpty(respList)) {
            return;
        }
        List<Long> billIds = respList.stream()
                .map(BizEcommerceOutboundPageRespVo::getBillId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(billIds)) {
            return;
        }
        List<BizEcommerceOutboundTodoUserVo> todoUserList = baseMapper.listTodoUsersByBillIds(billIds);
        if (CollUtil.isEmpty(todoUserList)) {
            return;
        }
        Map<Long, String> todoUserMap = todoUserList.stream()
                .filter(vo -> JHLongUtil.isNotNullOrZero(vo.getBillId()))
                .filter(vo -> CharSequenceUtil.isNotBlank(vo.getTodoUser()))
                .collect(Collectors.toMap(
                        BizEcommerceOutboundTodoUserVo::getBillId,
                        BizEcommerceOutboundTodoUserVo::getTodoUser,
                        (v1, v2) -> v1
                ));
        for (BizEcommerceOutboundPageRespVo respVo : respList) {
            respVo.setTodoUser(todoUserMap.get(respVo.getBillId()));
        }
    }

    private void fillPagePreparedName(List<BizEcommerceOutboundPageRespVo> respList) {
        if (CollUtil.isEmpty(respList)) {
            return;
        }
        String systemPreparedName = getSystemPreparedName();
        for (BizEcommerceOutboundPageRespVo respVo : respList) {
            if (Objects.equals(respVo.getPreparedBy(), CommonConstants.SYSTEM_BY)) {
                respVo.setPreparedName(systemPreparedName);
            }
        }
    }

    /**
     * 制单人漏斗
     *
     * @param reqVo 查询条件
     * @return 制单人分页
     */
    public BaseResult<Page<UserIdName>> funnelPrepared(BizEcommerceOutboundPageReqVo reqVo) {
        BizEcommerceOutboundPageReqVo funnelReqVo = initFunnelReqVo(reqVo);
        Page<UserIdName> page = baseMapper.funnelPrepared(
                new Page<>(funnelReqVo.getPageNum(), funnelReqVo.getPageSize()), funnelReqVo);
        fillSystemPreparedName(page.getRecords());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 源制单人漏斗
     *
     * @param reqVo 查询条件
     * @return 源制单人分页
     */
    public BaseResult<Page<UserIdName>> funnelSourcePrepared(BizEcommerceOutboundPageReqVo reqVo) {
        BizEcommerceOutboundPageReqVo funnelReqVo = initFunnelReqVo(reqVo);
        Page<UserIdName> page = baseMapper.funnelSourcePrepared(
                new Page<>(funnelReqVo.getPageNum(), funnelReqVo.getPageSize()), funnelReqVo);
        fillSystemPreparedName(page.getRecords());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 电商出库单详情
     *
     * @param billId 单据id
     * @return 详情
     */
    public BaseResult<BizEcommerceOutboundDetailRespVo> detail(Long billId) {
        if (!JHLongUtil.isNotNullOrZero(billId)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        BizEcommerceOutboundBase outboundBase = getById(billId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(outboundBase)
                || !Objects.equals(outboundBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }

        BizEcommerceOutboundDetailRespVo respVo = new BizEcommerceOutboundDetailRespVo();
        respVo.setOutboundBase(buildDetailBase(outboundBase));
        respVo.setProductList(buildProductRespList(billId));
        respVo.setLogisticsInfo(buildLogisticsInfo(outboundBase));
        respVo.setTransportList(buildTransportVoList(bizEcommerceOutboundTransportService.listByOutboundId(billId)));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 查询电商出库单产品仓库仓位信息
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（2026-08-27 对齐拣配包装
     * allocation/detail），每页签 `allocationItems` 承载该 SKU 的明细行；
     * 电商出库单发货数量按当前 SKU 行数量展示，不提供拣配数量。</p>
     *
     * @param billId            单据id
     * @param outboundProductId 产品行id
     * @return 仓库仓位信息
     */
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoFromPosition(
            Long billId, Long outboundProductId) {
        if (!JHLongUtil.isNotNullOrZero(billId) || !JHLongUtil.isNotNullOrZero(outboundProductId)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        BizEcommerceOutboundBase outboundBase = getById(billId);
        if (Objects.isNull(outboundBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        BizEcommerceOutboundProduct product = bizEcommerceOutboundProductService.getById(outboundProductId);
        if (Objects.isNull(product) || !Objects.equals(product.getOutboundId(), billId)) {
            return BaseResult.ofFail(WmsErrorCode.PRODUCT_INFORMATION_QUERY_FAILED);
        }
        // 补齐产品行 SPU 快照联查字段（产品编码、产品名称、计量单位），供外层展示
        fillProductSnapshot(Collections.singletonList(product));
        List<BizEcommerceOutboundProductSku> productSkuInfos = bizEcommerceOutboundProductSkuService
                .listByOutboundProductIds(Collections.singletonList(outboundProductId));
        fillSkuSnapshot(productSkuInfos);
        if (CollUtil.isEmpty(productSkuInfos)) {
            return BaseResult.ofFail(WmsErrorCode.SKU_INFORMATION_QUERY_FAILED);
        }
        Set<Long> skuPdIds = productSkuInfos.stream()
                .map(BizEcommerceOutboundProductSku::getSkuPdId)
                .filter(JHLongUtil::isNotNullOrZero)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(skuPdIds)) {
            return BaseResult.ofFail(WmsErrorCode.SKU_INFORMATION_QUERY_FAILED);
        }
        List<AllocatedInventoryWarehouseRespDto> remoteResults =
                wmsInvRemoteQueryService.allocatedInventoryWarehouseBatchQuery(
                        outboundBase.getOrgId(), outboundBase.getSourceBillId(),
                        new ArrayList<>(skuPdIds), List.of(WarehouseTypeEnum.STANDARD.getValue()));
        Map<Long, AllocatedInventoryWarehouseRespDto> remoteBySku = remoteResults.stream()
                .collect(Collectors.toMap(AllocatedInventoryWarehouseRespDto::getSkuPdId,
                        item -> item, (left, right) -> left));
        // 外层为产品行维度静态信息；供应商名称取 SKU 快照去重唯一值，不一致时置空，同时逐页签填充各自 SKU 的供货商供前端展示
        List<String> supplierNames = productSkuInfos.stream()
                .map(BizEcommerceOutboundProductSku::getSupplierName)
                .filter(CharSequenceUtil::isNotBlank).distinct().toList();
        WmsAllocatedInventoryWarehouseRespVo result = new WmsAllocatedInventoryWarehouseRespVo();
        result.setPdId(product.getPdId());
        result.setPdCode(product.getPdCode());
        result.setPdCnName(product.getPdCnName());
        result.setMeterUnitName(product.getMeterUnitName());
        result.setSupplierName(supplierNames.size() == 1 ? supplierNames.get(0) : null);
        // 页签顺序保持 SKU 行顺序，发货数量（SKU 行数量）下沉页签
        List<WmsAllocatedInventorySkuTabRespVo> skuTabs = new ArrayList<>(productSkuInfos.size());
        boolean batchManagementEnabled = batchSwitchService.enabled();
        BigDecimal totalAllocatedQty = BigDecimal.ZERO;
        BigDecimal totalSendNum = BigDecimal.ZERO;
        for (BizEcommerceOutboundProductSku productSkuInfo : productSkuInfos) {
            WmsAllocatedInventorySkuTabRespVo skuTab = new WmsAllocatedInventorySkuTabRespVo();
            skuTab.setSkuPdId(productSkuInfo.getSkuPdId());
            skuTab.setSkuPdCode(productSkuInfo.getSkuPdCode());
            // 页签携带当前 SKU 自己的供货商名称，多 SKU 供货商不一致时前端按页签切换展示
            skuTab.setSupplierName(productSkuInfo.getSupplierName());
            // 电商出库单发货数量按当前SKU行数量展示，不提供拣配数量。
            skuTab.setSendNum(defaultBigDecimal(productSkuInfo.getSkuQuantity()));
            AllocatedInventoryWarehouseRespDto remote = remoteBySku.get(productSkuInfo.getSkuPdId());
            List<WmsAllocatedInventoryDetailRespVo> allocationItems =
                    remote == null || CollUtil.isEmpty(remote.getAllocationDetails())
                            ? Collections.emptyList()
                            : BeanUtil.copyToList(remote.getAllocationDetails(), WmsAllocatedInventoryDetailRespVo.class);
            WmsAllocatedPositionUtil.applyBatchDisplay(allocationItems, batchManagementEnabled);
            // 已提交单据按提交时间冻结剩余有效天数，撤销提交后按未提交处理恢复实时口径
            WmsAllocatedPositionUtil.applyRemainingDays(allocationItems,
                    WmsAllocatedPositionUtil.toBaseDate(outboundBase.getSubmitDate()),
                    PcsFlowStateEnum.pendingAfter(outboundBase.getFlowStatus()));
            BigDecimal allocatedQty = allocationItems.stream()
                    .map(WmsAllocatedInventoryDetailRespVo::getAllocatedQuantity)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            skuTab.setAllocatedQty(allocatedQty);
            skuTab.setAllocationItems(allocationItems);
            skuTabs.add(skuTab);
            totalSendNum = totalSendNum.add(skuTab.getSendNum());
            totalAllocatedQty = totalAllocatedQty.add(allocatedQty);
        }
        // 外层发货数量=各页签发货数量之和；电商出库无拣配口径，拣配数量保持为空
        result.setSendNum(totalSendNum);
        result.setAllocatedQty(totalAllocatedQty);
        result.setSkuTabs(skuTabs);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 电商出库单编辑
     *
     * @param reqVo 编辑入参
     * @return 处理结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(BizEcommerceOutboundEditReqVo reqVo) {
        BaseResult<BizEcommerceOutboundBase> checkResult = checkEditReq(reqVo, false);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFail(checkResult.getCode(), checkResult.getMsg());
        }
        Long billId = checkResult.getData().getBillId();
        if (!BizEcommerceOutboundSubmitUtil.getOperateLock(billId)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ORDER_LOCK);
        }
        BizEcommerceOutboundSubmitUtil.releaseOperateLockAfterTransaction(billId);

        checkResult = checkEditReq(reqVo, false);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFail(checkResult.getCode(), checkResult.getMsg());
        }
        BizEcommerceOutboundBase outboundBase = checkResult.getData();
        if (hasActiveEcommerceOutboundSaga(outboundBase.getBillId())) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        claimPreparedIfSystem(outboundBase);
        BaseResult<Object> applyResult = applyEdit(reqVo, outboundBase, false);
        if (!applyResult.isSuccess()) {
            return applyResult;
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 电商出库单提交
     *
     * @param reqVo 提交入参
     * @return 处理结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(BizEcommerceOutboundEditReqVo reqVo) {
        log.info("开始提交电商出库单，outboundBillId={}", reqVo == null ? null : reqVo.getBillId());
        // 1. 先按单据 ID 串行化提交；锁内优先识别已受理 Saga，再校验可提交状态。
        if (reqVo == null || !JHLongUtil.isNotNullOrZero(reqVo.getBillId())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Long billId = reqVo.getBillId();
        if (!BizEcommerceOutboundSubmitUtil.getOperateLock(billId)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ORDER_LOCK);
        }
        BizEcommerceOutboundSubmitUtil.releaseOperateLockAfterTransaction(billId);

        BizEcommerceOutboundBase currentBase = getById(billId);
        if (currentBase == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (hasActiveEcommerceOutboundSaga(billId)) {
            log.info("电商出库单已有活动 Saga，重复提交幂等返回，outboundBillId={}", billId);
            return BaseResult.ofSuccess();
        }
        BaseResult<BizEcommerceOutboundBase> checkResult = checkEditReq(reqVo, true);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFail(checkResult.getCode(), checkResult.getMsg());
        }
        BizEcommerceOutboundBase outboundBase = checkResult.getData();
        // 提交前按来源电商订单的分配事实反查仓库，校验是否处于盘点期间（全盘与按商品盘点同口径整仓锁定），
        // 命中直接拦截，避免出库 Saga 在 WMS 侧被 51014 拒绝滞留执行中
        checkEcommerceAllocationStocktakeGuard(outboundBase);
        // 2. 固化提交快照与状态，审核通过后或事务提交后再派发 WMS。
        claimPreparedIfSystem(outboundBase);
        BaseResult<Object> applyResult = applyEdit(reqVo, outboundBase, true);
        if (!applyResult.isSuccess()) {
            return applyResult;
        }
        BizEcommerceOutboundBase latestBase = getById(outboundBase.getBillId());
        if (Objects.isNull(latestBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (!updateSubmitDateIfStateUnchanged(latestBase)) {
            throw new ServiceException(CommonErrorCode.CANNOT_SUBMIT);
        }
        latestBase = getById(latestBase.getBillId());
        if (Objects.isNull(latestBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (JHLongUtil.isNotNullOrZero(latestBase.getInstanceId())) {
            if (!updatePendingIfStateUnchanged(latestBase)) {
                throw new ServiceException(CommonErrorCode.CANNOT_SUBMIT);
            }
            latestBase = getById(latestBase.getBillId());
            if (Objects.isNull(latestBase)) {
                return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
            }
            processOperation.createProcess(getPcsSubmitParam(latestBase))
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                    .setStateColumn(BizEcommerceOutboundBase::getFlowStatus)
                    .start();
            log.info("电商出库单已提交审批，outboundBillId={}", latestBase.getBillId());
            return BaseResult.ofSuccess();
        }
        // 未开启审核时登记动作 14，事务提交后由 Saga 执行器推进。
        registerEcommerceOutboundSaga(latestBase, PcsFlowStateEnum.EMPTY.getCode());
        log.info("电商出库单已登记出库 Saga，outboundBillId={}", latestBase.getBillId());
        return BaseResult.ofSuccess();
    }

    /**
     * 电商出库单撤销审核
     *
     * @param billId 单据id
     * @return 处理结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelSubmit(Long billId) {
        if (!JHLongUtil.isNotNullOrZero(billId)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (!BizEcommerceOutboundSubmitUtil.getOperateLock(billId)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ORDER_LOCK);
        }
        BizEcommerceOutboundSubmitUtil.releaseOperateLockAfterTransaction(billId);

        BizEcommerceOutboundBase outboundBase = getById(billId);
        if (Objects.isNull(outboundBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (hasActiveEcommerceOutboundSaga(billId)) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        // 电商出库单没有冻结字段，只允许审核中且未出库的单据撤销审核
        if (!Objects.equals(outboundBase.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || !Objects.equals(outboundBase.getBillStatus(), WmsOutboundStatusEnum.UN_OUTBOUND.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }

        BaseResult<Object> cancelResult = processOperation.cancel(billId);
        if (!cancelResult.isSuccess()) {
            return cancelResult;
        }

        rollbackSubmit(outboundBase, PcsFlowStateEnum.NONE_COMMIT.getCode());
        return BaseResult.ofSuccess();
    }

    /**
     * 审核通过回调
     *
     * @param billId 单据id
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approved(Long billId) {
        log.info("开始处理电商出库单审批通过回调，outboundBillId={}", billId);
        if (!JHLongUtil.isNotNullOrZero(billId)) {
            return PcsBizEventResult.fail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (!BizEcommerceOutboundSubmitUtil.getOperateLock(billId)) {
            return PcsBizEventResult.fail(BusinessCenterErrorCode.BIZ_ORDER_LOCK);
        }
        BizEcommerceOutboundSubmitUtil.releaseOperateLockAfterTransaction(billId);

        BizEcommerceOutboundBase outboundBase = getById(billId);
        if (Objects.isNull(outboundBase)) {
            return PcsBizEventResult.fail(CommonErrorCode.NOT_EXIST);
        }
        if (Objects.equals(outboundBase.getBillStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())) {
            return PcsBizEventResult.success();
        }
        if (hasActiveEcommerceOutboundSaga(outboundBase.getBillId())) {
            log.info("电商出库单已有活动 Saga，审批通过回调幂等返回，outboundBillId={}", billId);
            return PcsBizEventResult.success();
        }
        if (!Objects.equals(outboundBase.getBillStatus(), WmsOutboundStatusEnum.UN_OUTBOUND.getValue())
                || (!Objects.equals(outboundBase.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                && !Objects.equals(outboundBase.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode()))) {
            return PcsBizEventResult.fail(CommonErrorCode.OPERATION_ERROR);
        }
        registerEcommerceOutboundSaga(outboundBase, PcsFlowStateEnum.AGREED.getCode());
        log.info("电商出库单审批通过已登记出库 Saga，outboundBillId={}", billId);
        return PcsBizEventResult.success();
    }

    /**
     * 审核驳回回调
     *
     * @param billId 单据id
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long billId) {
        if (!JHLongUtil.isNotNullOrZero(billId)) {
            return PcsBizEventResult.fail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (!BizEcommerceOutboundSubmitUtil.getOperateLock(billId)) {
            return PcsBizEventResult.fail(BusinessCenterErrorCode.BIZ_ORDER_LOCK);
        }
        BizEcommerceOutboundSubmitUtil.releaseOperateLockAfterTransaction(billId);

        BizEcommerceOutboundBase outboundBase = getById(billId);
        if (Objects.isNull(outboundBase)) {
            return PcsBizEventResult.fail(CommonErrorCode.NOT_EXIST);
        }
        if (Objects.equals(outboundBase.getBillStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())) {
            return PcsBizEventResult.success();
        }
        if (hasActiveEcommerceOutboundSaga(outboundBase.getBillId())) {
            return PcsBizEventResult.fail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        rollbackSubmit(outboundBase, PcsFlowStateEnum.REJECTED.getCode());
        return PcsBizEventResult.success();
    }

    private BizEcommerceOutboundPageReqVo initPageReqVo(BizEcommerceOutboundPageReqVo reqVo) {
        BizEcommerceOutboundPageReqVo pageReqVo = Objects.nonNull(reqVo) ? reqVo : new BizEcommerceOutboundPageReqVo();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        pageReqVo.setUserId(simpleUser.getUserId());
        pageReqVo.setOrgId(simpleUser.getOrgId());
        initPageParam(pageReqVo);
        initPreparedPermission(pageReqVo, simpleUser);
        if (Objects.nonNull(pageReqVo.getBillTimeStart())) {
            pageReqVo.setBillTimeStart(DateUtil.beginOfDay(pageReqVo.getBillTimeStart()));
        }
        if (Objects.nonNull(pageReqVo.getBillTimeEnd())) {
            pageReqVo.setBillTimeEnd(DateUtil.endOfDay(pageReqVo.getBillTimeEnd()));
        }
        return pageReqVo;
    }

    private BizEcommerceOutboundPageReqVo initFunnelReqVo(BizEcommerceOutboundPageReqVo reqVo) {
        BizEcommerceOutboundPageReqVo funnelReqVo = new BizEcommerceOutboundPageReqVo();
        if (Objects.nonNull(reqVo)) {
            BeanUtil.copyProperties(reqVo, funnelReqVo);
        }
        // 漏斗候选项不被任一用户漏斗已选条件联动缩窄
        funnelReqVo.setPreparedByList(null);
        funnelReqVo.setSourcePreparedByList(null);
        return initPageReqVo(funnelReqVo);
    }

    private void initPageParam(BizEcommerceOutboundPageReqVo pageReqVo) {
        if (Objects.isNull(pageReqVo.getPageNum()) || pageReqVo.getPageNum() < 1) {
            pageReqVo.setPageNum(CommonConstants.DEFAULT_PAGE_NUM);
        }
        if (Objects.isNull(pageReqVo.getPageSize()) || pageReqVo.getPageSize() < 1) {
            pageReqVo.setPageSize(CommonConstants.DEFAULT_PAGE_SIZE);
        }
        if (pageReqVo.getPageSize() > MAX_PAGE_SIZE) {
            pageReqVo.setPageSize(MAX_PAGE_SIZE);
        }
    }

    private void initPreparedPermission(BizEcommerceOutboundPageReqVo pageReqVo, SimpleUserInfo simpleUser) {
        if (!Objects.equals(pageReqVo.getPermissionScope(), PERMISSION_SCOPE_TEAM)) {
            pageReqVo.setPermissionScope(PERMISSION_SCOPE_MINE);
        }
        SecurityUserInfo securityUser = SecurityUtil.getUser();
        if (Objects.nonNull(securityUser) && securityUser.isOrgGeneralManager()) {
            pageReqVo.setUserIdsPermission(null);
            return;
        }

        if (Objects.equals(pageReqVo.getPermissionScope(), PERMISSION_SCOPE_TEAM)) {
            pageReqVo.setUserIdsPermission(null);
            return;
        }

        // 我的：当前人 + 系统制单；团队：交由 @DataScope 按当前菜单数据权限过滤。
        List<Long> userIdsPermission = new ArrayList<>(2);
        userIdsPermission.add(simpleUser.getUserId());
        userIdsPermission.add(CommonConstants.SYSTEM_BY);
        pageReqVo.setUserIdsPermission(userIdsPermission);
    }

    private void fillSystemPreparedName(List<UserIdName> data) {
        if (CollUtil.isEmpty(data)) {
            return;
        }
        String systemPreparedName = getSystemPreparedName();
        for (UserIdName item : data) {
            if (Objects.equals(item.getUserId(), CommonConstants.SYSTEM_BY)) {
                item.setRealName(systemPreparedName);
            }
        }
    }

    private String getSystemPreparedName() {
        Locale locale = UserLocaleContextHolder.getLocale();
        return i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
    }

    private BaseResult<BizEcommerceOutboundBase> checkEditReq(BizEcommerceOutboundEditReqVo reqVo, boolean submit) {
        if (Objects.isNull(reqVo) || !JHLongUtil.isNotNullOrZero(reqVo.getBillId())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        BizEcommerceOutboundBase outboundBase = getById(reqVo.getBillId());
        if (Objects.isNull(outboundBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (Objects.equals(outboundBase.getBillStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())) {
            return BaseResult.ofFail(submit ? CommonErrorCode.CANNOT_SUBMIT : CommonErrorCode.FORBID_EDIT);
        }
        if (Objects.equals(outboundBase.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(submit ? CommonErrorCode.CANNOT_SUBMIT : CommonErrorCode.FORBID_EDIT);
        }
        return BaseResult.ofSuccess(outboundBase);
    }

    private void claimPreparedIfSystem(BizEcommerceOutboundBase outboundBase) {
        if (Objects.isNull(outboundBase) || !Objects.equals(outboundBase.getPreparedBy(), CommonConstants.SYSTEM_BY)) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        update(new LambdaUpdateWrapper<BizEcommerceOutboundBase>()
                .set(BizEcommerceOutboundBase::getPreparedBy, simpleUser.getUserId())
                .set(BizEcommerceOutboundBase::getPreparedName, simpleUser.getRealName())
                .eq(BizEcommerceOutboundBase::getBillId, outboundBase.getBillId())
                .eq(BizEcommerceOutboundBase::getPreparedBy, CommonConstants.SYSTEM_BY));
        outboundBase.setPreparedBy(simpleUser.getUserId());
        outboundBase.setPreparedName(simpleUser.getRealName());
    }

    private BaseResult<Object> applyEdit(BizEcommerceOutboundEditReqVo reqVo, BizEcommerceOutboundBase outboundBase, boolean submit) {
        LambdaUpdateWrapper<BizEcommerceOutboundBase> updateWrapper = buildEditableStateUpdateWrapper(outboundBase);
        boolean updateBase = false;
        Integer originalFlowStatus = outboundBase.getFlowStatus();
        updateBillStatus(outboundBase.getBillId(), outboundBase);
        updateWrapper.set(BizEcommerceOutboundBase::getUpdateTime, new Date());
        updateWrapper.set(BizEcommerceOutboundBase::getUpdateBy, SecurityUtil.getOriginSimpleUser().getUserId());
        if (!Objects.equals(originalFlowStatus, outboundBase.getFlowStatus())) {
            updateWrapper.set(BizEcommerceOutboundBase::getFlowStatus, outboundBase.getFlowStatus());
            updateBase = true;
        }
        if (Objects.nonNull(reqVo.getOutboundBase())) {
            updateWrapper.set(BizEcommerceOutboundBase::getBillDate, reqVo.getOutboundBase().getBillDate());
            updateWrapper.set(BizEcommerceOutboundBase::getInstanceId, reqVo.getOutboundBase().getInstanceId());
            updateWrapper.set(BizEcommerceOutboundBase::getRemark, reqVo.getOutboundBase().getRemark());
            updateBase = true;
        }
        if (Objects.nonNull(reqVo.getLogisticsInfo())) {
            BizEcommerceOutboundLogisticsInfoVo logisticsInfo = reqVo.getLogisticsInfo();
            updateWrapper.set(BizEcommerceOutboundBase::getCountryId, logisticsInfo.getCountryId())
                    .set(BizEcommerceOutboundBase::getCountryName, logisticsInfo.getCountryName())
                    .set(BizEcommerceOutboundBase::getProvinceId, logisticsInfo.getProvinceId())
                    .set(BizEcommerceOutboundBase::getProvinceName, logisticsInfo.getProvinceName())
                    .set(BizEcommerceOutboundBase::getCityId, logisticsInfo.getCityId())
                    .set(BizEcommerceOutboundBase::getCityName, logisticsInfo.getCityName())
                    .set(BizEcommerceOutboundBase::getDetailAddress, logisticsInfo.getDetailAddress());
            updateBase = true;
        }
        if (!updateBase && Objects.nonNull(reqVo.getTransportList())) {
            // 只有运输信息变更时，也通过主表状态条件更新兜底，避免晚到编辑覆盖提交结果。
            updateWrapper.set(BizEcommerceOutboundBase::getFlowStatus, outboundBase.getFlowStatus());
            updateBase = true;
        }
        if (updateBase) {
            boolean updateResult = update(updateWrapper);
            if (!updateResult) {
                return BaseResult.ofFail(submit ? CommonErrorCode.CANNOT_SUBMIT : CommonErrorCode.FORBID_EDIT);
            }
        }

        if (Objects.nonNull(reqVo.getTransportList())) {
            bizEcommerceOutboundTransportService.removeByOutboundId(outboundBase.getBillId());
            List<BizEcommerceOutboundTransport> transportList = new ArrayList<>(reqVo.getTransportList().size());
            int sort = 1;
            for (BizEcommerceOutboundTransportVo transportVo : reqVo.getTransportList()) {
                if (Objects.isNull(transportVo)) {
                    continue;
                }
                BizEcommerceOutboundTransport transport = new BizEcommerceOutboundTransport();
                BeanUtil.copyProperties(transportVo, transport);
                transport.setId(IdWorker.getId());
                transport.setOutboundId(outboundBase.getBillId());
                transport.setSort(Objects.nonNull(transportVo.getSort()) ? transportVo.getSort() : sort++);
                transportList.add(transport);
            }
            bizEcommerceOutboundTransportService.saveBatchIfPresent(transportList);
        }
        return BaseResult.ofSuccess();
    }

    private LambdaUpdateWrapper<BizEcommerceOutboundBase> buildEditableStateUpdateWrapper(BizEcommerceOutboundBase outboundBase) {
        return new LambdaUpdateWrapper<BizEcommerceOutboundBase>()
                .eq(BizEcommerceOutboundBase::getBillId, outboundBase.getBillId())
                .eq(BizEcommerceOutboundBase::getBillStatus, outboundBase.getBillStatus())
                .eq(BizEcommerceOutboundBase::getFlowStatus, outboundBase.getFlowStatus())
                .ne(BizEcommerceOutboundBase::getBillStatus, WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())
                .ne(BizEcommerceOutboundBase::getFlowStatus, PcsFlowStateEnum.PENDING.getCode());
    }

    private void updateBillStatus(Long billId, BizEcommerceOutboundBase outboundBase) {
        if (!Objects.equals(outboundBase.getFlowStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
            return;
        }
        processOperation.disable(billId);
        outboundBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
    }

    private boolean updateSubmitDateIfStateUnchanged(BizEcommerceOutboundBase outboundBase) {
        return update(buildEditableStateUpdateWrapper(outboundBase)
                .set(BizEcommerceOutboundBase::getSubmitDate, new Date()));
    }

    private boolean updatePendingIfStateUnchanged(BizEcommerceOutboundBase outboundBase) {
        return update(buildEditableStateUpdateWrapper(outboundBase)
                .set(BizEcommerceOutboundBase::getFlowStatus, PcsFlowStateEnum.PENDING.getCode()));
    }

    private boolean updateCompletedIfStateUnchanged(BizEcommerceOutboundBase outboundBase, Integer targetFlowStatus) {
        return update(new LambdaUpdateWrapper<BizEcommerceOutboundBase>()
                .set(BizEcommerceOutboundBase::getFlowStatus, targetFlowStatus)
                .set(BizEcommerceOutboundBase::getBillStatus, WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())
                .eq(BizEcommerceOutboundBase::getBillId, outboundBase.getBillId())
                .eq(BizEcommerceOutboundBase::getBillStatus, outboundBase.getBillStatus())
                .and(wrapper -> wrapper
                        .eq(BizEcommerceOutboundBase::getFlowStatus, outboundBase.getFlowStatus())
                        .or()
                        .eq(BizEcommerceOutboundBase::getFlowStatus, targetFlowStatus))
                .ne(BizEcommerceOutboundBase::getBillStatus, WmsOutboundStatusEnum.ALL_OUTBOUND.getValue()));
    }

    /**
     * 在单据提交或审批通过的本地事务内登记电商出库动作 14。
     *
     * <p>本方法不得直接调用 WMS。请求、成本明细和完成上下文一次性冻结并与单据状态一同提交，
     * 事务提交后才由 Saga 执行器发送 WMS 请求。</p>
     *
     * @param outboundBase 已通过状态校验的电商出库单
     * @param targetFlowStatus 成本同步成功后写入的审批状态
     */
    private void registerEcommerceOutboundSaga(BizEcommerceOutboundBase outboundBase,
                                               Integer targetFlowStatus) {
        if (hasActiveEcommerceOutboundSaga(outboundBase.getBillId())) {
            return;
        }
        prepareAndRegisterEcommerceOutboundSaga(outboundBase, targetFlowStatus);
    }

    /**
     * 基于提交时的单据与 SKU 快照准备动作 14 请求和成本上下文。
     */
    private void prepareAndRegisterEcommerceOutboundSaga(
            BizEcommerceOutboundBase outboundBase, Integer targetFlowStatus) {
        BizEcommerceOrderBase orderBase = bizEcommerceOrderService.getById(outboundBase.getSourceBillId());
        List<BizEcommerceOutboundProductSku> skuList = loadOutboundSkuList(outboundBase, orderBase);
        EcommerceOutboundCostLines lines = buildEcommerceOutboundCostLines(outboundBase,
                loadSourceOrderProductMap(outboundBase, orderBase), skuList);
        ExecutionBillInfoDto executionBill = buildExecutionBill(outboundBase);
        PickAndOutboundConfirmReqDto data = new PickAndOutboundConfirmReqDto();
        BusinessBillInfoDto sourceBill = buildSourceBill(outboundBase);
        data.setSourceBill(sourceBill);
        // 源头单据=出库单所属电商订单，与来源业务单据同一身份
        data.setOriginSourceBill(toOriginSourceBill(sourceBill));
        data.setExecutionBill(executionBill);
        // 动作 24 分配流水的节点单据为电商订单自身，查找分配必须按该身份匹配，不能缺省沿用出库单
        data.setAllocationExecutionBill(allocationExecutionBill(outboundBase));
        data.setPickAndOutboundBatchId("ERP-ECOM-PO-" + outboundBase.getBillId());
        data.setItems(lines.getItems());
        CostContextDto costContext = new CostContextDto();
        costContext.setCostMethod(0);
        costContext.setCurrency(orderBase.getCurrencyName());
        data.setCostContext(costContext);
        WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> request = new WarehouseOperationReqDto<>();
        // Saga 步骤落库前固定 operationId，后续 WMS 重试与结果查询均复用该操作号。
        request.setOperationId("ERP-ECOM-PO-" + IdWorker.getId());
        request.setOrgId(outboundBase.getOrgId());
        request.setEffectiveAt(java.time.LocalDateTime.now());
        request.setData(data);
        EcommerceOutboundSagaContext context = buildSagaContext(outboundBase, targetFlowStatus,
                orderBase.getCurrencyName(), lines.getExpectedLines(), lines.getAmountLines(), executionBill);
        ecommerceOutboundSagaService.register(outboundBase.getBillId(), outboundBase.getBillCode(),
                request, context);
    }

    /**
     * 查询并校验提交时的出库 SKU 快照，防止派发报文缺少可重试的业务明细。
     */
    private List<BizEcommerceOutboundProductSku> loadOutboundSkuList(
            BizEcommerceOutboundBase outboundBase, BizEcommerceOrderBase orderBase) {
        if (orderBase == null) {
            throw invalidOutboundData(outboundBase, "找不到来源电商订单: " + outboundBase.getSourceBillId());
        }
        if (CharSequenceUtil.isBlank(orderBase.getCurrencyName())) {
            throw invalidOutboundData(outboundBase, "来源订单缺少币种");
        }
        List<BizEcommerceOutboundProductSku> skuList = bizEcommerceOutboundProductSkuService
                .listByOutboundId(outboundBase.getBillId());
        fillSkuSnapshot(skuList);
        if (CollUtil.isEmpty(skuList)) {
            throw invalidOutboundData(outboundBase, "没有出库 SKU 明细");
        }
        return skuList;
    }

    /**
     * 按 SPU 快照 ID 建立来源订单产品索引，重复快照不能形成可校验的成本结转行。
     */
    private Map<Long, BizEcommerceOrderProduct> loadSourceOrderProductMap(
            BizEcommerceOutboundBase outboundBase, BizEcommerceOrderBase orderBase) {
        return bizEcommerceOrderProductService.listByOrderId(orderBase.getOrderId()).stream()
                .collect(Collectors.toMap(BizEcommerceOrderProduct::getSpuSnapshotId, product -> product,
                        (left, right) -> {
                            throw invalidOutboundData(outboundBase, "来源订单存在重复 SPU 快照: "
                                    + left.getSpuSnapshotId());
                        }));
    }

    /**
     * 按来源电商订单分配事实反查仓库并校验是否处于盘点期间。
     *
     * <p>电商订单提交时已按动作 24 建立占用与分配，分配仓库随分配行落在 WMS；
     * 与出库查找同锚（占用单据=来源电商订单）查询后取仓库集合。 </p>
     *
     * @param outboundBase 电商出库单
     */
    private void checkEcommerceAllocationStocktakeGuard(BizEcommerceOutboundBase outboundBase) {
        if (!JHLongUtil.isNotNullOrZero(outboundBase.getSourceBillId())) {
            return;
        }
        AllocatedInventoryBatchQueryReqDto query = new AllocatedInventoryBatchQueryReqDto();
        query.setOrgId(outboundBase.getOrgId());
        query.setSourceBill(buildSourceBill(outboundBase));
        takeStockBillService.checkWarehousesForOutbound(
                wmsInvRemoteQueryService.allocatedInventoryBatchQuery(query).stream()
                        .map(AllocatedInventoryRespDto::getWarehouseId).filter(Objects::nonNull)
                        .collect(Collectors.toSet()));
    }

    /**
     * 组装动作 14 中固化的来源单据身份快照。
     */
    private BusinessBillInfoDto buildSourceBill(BizEcommerceOutboundBase outboundBase) {
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(outboundBase.getSourceBillType());
        sourceBill.setBusinessBillId(outboundBase.getSourceBillId());
        sourceBill.setBusinessBillCode(outboundBase.getSourceBillCode());
        sourceBill.setBusinessBillCreatorId(outboundBase.getSourcePreparedBy());
        return sourceBill;
    }

    /**
     * 组装动作 14 和动作 21 共用的执行单据身份快照。
     */
    private ExecutionBillInfoDto buildExecutionBill(BizEcommerceOutboundBase outboundBase) {
        ExecutionBillInfoDto executionBill = new ExecutionBillInfoDto();
        executionBill.setExecutionBillType(BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET.getValue());
        executionBill.setExecutionBillId(outboundBase.getBillId());
        executionBill.setExecutionBillCode(outboundBase.getBillCode());
        executionBill.setExecutionBillCreatorId(outboundBase.getPreparedBy());
        return executionBill;
    }

    /**
     * 分配查找使用的执行单据身份：与动作 24 分配流水的节点单据同为来源电商订单。
     *
     * <p>WMS 按分配流水（动作 5）的节点单据反查分配明细，电商订单提交时分配节点
     * 落电商订单自身，动作 14 查找分配必须按该身份匹配，否则命中不到已分配的货源。</p>
     *
     * @param outboundBase 电商出库单
     * @return 分配查找执行单据身份（来源电商订单）
     */
    private ExecutionBillInfoDto allocationExecutionBill(BizEcommerceOutboundBase outboundBase) {
        ExecutionBillInfoDto executionBill = new ExecutionBillInfoDto();
        executionBill.setExecutionBillType(outboundBase.getSourceBillType());
        executionBill.setExecutionBillId(outboundBase.getSourceBillId());
        executionBill.setExecutionBillCode(outboundBase.getSourceBillCode());
        executionBill.setExecutionBillCreatorId(outboundBase.getSourcePreparedBy());
        return executionBill;
    }

    /**
     * 将来源业务单据身份映射为源头单据身份：电商出库链路的源头单据即所属电商订单。
     *
     * @param sourceBill 来源业务单据身份
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto toOriginSourceBill(BusinessBillInfoDto sourceBill) {
        if (sourceBill == null) {
            return null;
        }
        OriginSourceBillInfoDto originSourceBill = new OriginSourceBillInfoDto();
        originSourceBill.setOriginSourceBillType(sourceBill.getBusinessBillType());
        originSourceBill.setOriginSourceBillId(sourceBill.getBusinessBillId());
        originSourceBill.setOriginSourceBillCode(sourceBill.getBusinessBillCode());
        originSourceBill.setOriginSourceBillCreatorId(sourceBill.getBusinessBillCreatorId());
        return originSourceBill;
    }

    /**
     * 将出库 SKU 快照转换为动作 14 明细和成本结转行。
     */
    private EcommerceOutboundCostLines buildEcommerceOutboundCostLines(BizEcommerceOutboundBase outboundBase,
                                                                        Map<Long, BizEcommerceOrderProduct> orderProductMap,
                                                                        List<BizEcommerceOutboundProductSku> skuList) {
        List<PickAndOutboundConfirmItemDto> items = new ArrayList<>(skuList.size());
        List<CostExpectedLine> expectedLines = new ArrayList<>(skuList.size());
        List<CostBusinessAmountLine> amountLines = new ArrayList<>(skuList.size());
        Set<String> lineKeys = new HashSet<>();
        // 源头单据=出库单所属电商订单，整单明细共用同一身份
        OriginSourceBillInfoDto originSourceBill = toOriginSourceBill(buildSourceBill(outboundBase));
        for (BizEcommerceOutboundProductSku sku : skuList) {
            BigDecimal quantity = defaultBigDecimal(sku.getSkuQuantity());
            BizEcommerceOrderProduct orderProduct = orderProductMap.get(sku.getSpuSnapshotId());
            if (!JHLongUtil.isNotNullOrZero(sku.getId())) {
                throw invalidOutboundData(outboundBase, "出库 SKU 行缺少 ID, skuSnapshotId=" + sku.getSkuSnapshotId());
            }
            if (!JHLongUtil.isNotNullOrZero(sku.getPdId())) {
                throw invalidOutboundData(outboundBase, "出库 SKU 快照缺少产品 ID, skuLineId=" + sku.getId()
                        + ", skuSnapshotId=" + sku.getSkuSnapshotId());
            }
            if (!JHLongUtil.isNotNullOrZero(sku.getSkuPdId())) {
                throw invalidOutboundData(outboundBase, "出库 SKU 快照缺少 SKU 产品 ID, skuLineId=" + sku.getId()
                        + ", skuSnapshotId=" + sku.getSkuSnapshotId());
            }
            if (quantity.signum() <= 0) {
                throw invalidOutboundData(outboundBase, "出库 SKU 数量必须大于 0, skuLineId=" + sku.getId()
                        + ", quantity=" + quantity);
            }
            if (orderProduct == null) {
                throw invalidOutboundData(outboundBase, "出库 SKU 找不到来源订单产品行, skuLineId=" + sku.getId()
                        + ", spuSnapshotId=" + sku.getSpuSnapshotId());
            }
            String lineKey = String.valueOf(sku.getId());
            if (!lineKeys.add(lineKey)) {
                throw invalidOutboundData(outboundBase, "出库 SKU 行键重复: " + lineKey);
            }
            SourceBillProductInfoDto sourceProduct = new SourceBillProductInfoDto();
            sourceProduct.setSourceBillPdId(orderProduct.getId());
            sourceProduct.setLineKey(lineKey);
            ExecutionBillProductInfoDto executionProduct = new ExecutionBillProductInfoDto();
            executionProduct.setExecutionBillPdId(sku.getId());
            executionProduct.setLineKey(lineKey);

            PickAndOutboundConfirmItemDto item = new PickAndOutboundConfirmItemDto();
            item.setSourceBillProduct(sourceProduct);
            item.setExecutionBillProduct(executionProduct);
            item.setPdId(sku.getPdId());
            item.setSkuPdId(sku.getSkuPdId());
            item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
            item.setPickAndOutboundQuantity(quantity);
            item.setOriginSourceBill(originSourceBill);
            items.add(item);

            CostExpectedLine expectedLine = new CostExpectedLine();
            expectedLine.setLineKey(lineKey);
            expectedLine.setSourceLineId(orderProduct.getId());
            expectedLine.setExecutionLineId(sku.getId());
            expectedLine.setPdId(sku.getPdId());
            expectedLine.setSkuPdId(sku.getSkuPdId());
            expectedLine.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
            expectedLine.setExpectedQuantity(quantity);
            expectedLines.add(expectedLine);
            CostBusinessAmountLine amountLine = new CostBusinessAmountLine();
            amountLine.setLineKey(lineKey);
            amountLine.setBusinessAmount(BigDecimal.ZERO);
            amountLines.add(amountLine);
        }
        EcommerceOutboundCostLines lines = new EcommerceOutboundCostLines();
        lines.setItems(items);
        lines.setExpectedLines(expectedLines);
        lines.setAmountLines(amountLines);
        return lines;
    }

    /**
     * 动作 14 成功后的 ERP 成本步骤：校验 WMS 出库事实、结转双账成本并返回动作 21 请求。
     *
     * <p>由 Saga 本地步骤事务调用，所有输入均来自已持久化的请求、WMS 结果和完成上下文；
     * 任何一步失败均回滚本完成事务，恢复任务仅重试本阶段而不会再次发送动作 14。</p>
     *
     * @param context 动作 14 登记时固化的上下文
     * @param operationId 动作 14 的稳定操作号
     * @param request 已落库的动作 14 请求
     * @param response WMS 成功回执
     */
    public WarehouseOperationReqDto<CostResultSyncReqDto> settleEcommerceOutboundCost(
            EcommerceOutboundSagaContext context, String operationId,
            WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> request,
            PickAndOutboundConfirmRespDto response) {
        log.info("开始结转电商出库成本，outboundBillId={}，operationId={}",
                context == null ? null : context.getOutboundBillId(), operationId);
        validatePickAndOutboundResult(request, response);
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.OUTBOUND);
        command.setOperationId(operationId);
        command.setCurrency(context.getCurrency());
        command.setTenantId(context.getTenantId());
        command.setOrgId(context.getOrgId());
        command.setExpectedLines(context.getExpectedLines());
        command.setBusinessAmountLines(context.getBusinessAmountLines());
        CostSettlementResult result = costOrchestrationService.settleOutbound(command);
        WarehouseOperationReqDto<CostResultSyncReqDto> costSyncRequest = costResultSyncService
                .buildRequest(command, result, context.getExecutionBill());
        log.info("电商出库成本结转完成，outboundBillId={}，operationId={}",
                context.getOutboundBillId(), operationId);
        return costSyncRequest;
    }

    /**
     * 动作 21 成功后的 ERP 状态完成处理。
     *
     * @param context 动作 21 登记时固化的状态快照
     */
    public void completeEcommerceOutboundStatus(EcommerceOutboundSagaContext context) {
        log.info("开始完成电商出库动作21状态回写，outboundBillId={}",
                context == null ? null : context.getOutboundBillId());
        BizEcommerceOutboundBase outboundBase = getById(context.getOutboundBillId());
        if (outboundBase == null) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        if (Objects.equals(outboundBase.getBillStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())) {
            if (Objects.equals(outboundBase.getFlowStatus(), context.getTargetFlowStatus())) {
                return;
            }
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        BizEcommerceOutboundBase expected = new BizEcommerceOutboundBase();
        expected.setBillId(context.getOutboundBillId());
        expected.setBillStatus(context.getBillStatus());
        expected.setFlowStatus(context.getFlowStatus());
        if (!updateCompletedIfStateUnchanged(expected, context.getTargetFlowStatus())) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        BizEcommerceOutboundBase latestBase = getById(context.getOutboundBillId());
        if (latestBase != null) {
            bizEcommerceOrderStatusRefreshService.refreshByOutbound(latestBase);
        }
        log.info("电商出库动作21状态回写完成，outboundBillId={}", context.getOutboundBillId());
    }

    /**
     * 组装电商出库 Saga 所需的不可变业务上下文。
     */
    private EcommerceOutboundSagaContext buildSagaContext(BizEcommerceOutboundBase outboundBase,
                                                            Integer targetFlowStatus, String currency,
                                                            List<CostExpectedLine> expectedLines,
                                                            List<CostBusinessAmountLine> amountLines,
                                                            ExecutionBillInfoDto executionBill) {
        EcommerceOutboundSagaContext context = new EcommerceOutboundSagaContext();
        context.setOutboundBillId(outboundBase.getBillId());
        context.setBillStatus(outboundBase.getBillStatus());
        context.setFlowStatus(outboundBase.getFlowStatus());
        context.setTargetFlowStatus(targetFlowStatus);
        context.setCurrency(currency);
        context.setTenantId(outboundBase.getTenantId());
        context.setOrgId(outboundBase.getOrgId());
        context.setExpectedLines(expectedLines);
        context.setBusinessAmountLines(amountLines);
        context.setExecutionBill(executionBill);
        return context;
    }

    /**
     * 判断出库动作 14 是否已经在活动 Saga 中，避免重复提交、重复审批再次生成操作号。
     */
    private boolean hasActiveEcommerceOutboundSaga(Long outboundBillId) {
        return ecommerceOutboundSagaService.isActive(outboundBillId);
    }

    private void validatePickAndOutboundResult(
            WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> request,
            PickAndOutboundConfirmRespDto response) {
        // 包级校验：请求或响应缺失属于远程空数据；再依次校验操作号与回执行数，保持原短路判定顺序
        if (request == null || request.getData() == null || response == null) {
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        } else if (!Objects.equals(request.getOperationId(), response.getOperationId())) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_OPERATION_MISMATCH,
                    request.getOperationId(), response.getOperationId());
        } else if (response.getItems() == null
                || response.getItems().size() != request.getData().getItems().size()) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH,
                    request.getData().getItems().size(), response.getItems() == null ? 0 : response.getItems().size());
        }
        Map<String, PickAndOutboundConfirmItemDto> requestItems = request.getData().getItems().stream()
                .collect(Collectors.toMap(item -> item.getSourceBillProduct().getLineKey(), item -> item));
        Set<String> responseKeys = new HashSet<>();
        for (PickAndOutboundConfirmItemRespDto item : response.getItems()) {
            PickAndOutboundConfirmItemDto expected = requestItems.get(item.getLineKey());
            // 行级校验：按原条件顺序依次判定行键匹配、重复返回、拣货数量、出库数量与处理状态
            if (expected == null) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, item.getLineKey());
            } else if (!responseKeys.add(item.getLineKey())) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, item.getLineKey());
            } else if (item.getPickedQuantity() == null
                    || item.getPickedQuantity().compareTo(expected.getPickAndOutboundQuantity()) != 0) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH,
                        item.getLineKey(), expected.getPickAndOutboundQuantity(), item.getPickedQuantity());
            } else if (item.getOutboundQuantity() == null
                    || item.getOutboundQuantity().compareTo(expected.getPickAndOutboundQuantity()) != 0) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH,
                        item.getLineKey(), expected.getPickAndOutboundQuantity(), item.getOutboundQuantity());
            } else if (!Objects.equals(item.getStatus(), 1)) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_STATUS_INVALID,
                        item.getLineKey(), item.getStatus());
            }
        }
        if (responseKeys.size() != requestItems.size()) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH,
                    requestItems.size(), responseKeys.size());
        }
    }

    private void rollbackSubmit(BizEcommerceOutboundBase outboundBase, Integer flowStatus) {
        update(new LambdaUpdateWrapper<BizEcommerceOutboundBase>()
                .set(BizEcommerceOutboundBase::getFlowStatus, flowStatus)
                .set(BizEcommerceOutboundBase::getBillStatus, WmsOutboundStatusEnum.UN_OUTBOUND.getValue())
                .set(BizEcommerceOutboundBase::getSubmitDate, null)
                .eq(BizEcommerceOutboundBase::getBillId, outboundBase.getBillId()));
        BizEcommerceOutboundBase latestBase = getById(outboundBase.getBillId());
        if (Objects.nonNull(latestBase)) {
            bizEcommerceOrderStatusRefreshService.refreshByOutbound(latestBase);
        }
    }

    private BizEcommerceOutboundBaseDetailRespVo buildDetailBase(BizEcommerceOutboundBase outboundBase) {
        BizEcommerceOutboundBaseDetailRespVo respVo = new BizEcommerceOutboundBaseDetailRespVo();
        BeanUtil.copyProperties(outboundBase, respVo);
        if (Objects.equals(respVo.getPreparedBy(), CommonConstants.SYSTEM_BY)) {
            respVo.setPreparedName(getSystemPreparedName());
        }
        return respVo;
    }

    private BizEcommerceOutboundLogisticsInfoRespVo buildLogisticsInfo(BizEcommerceOutboundBase outboundBase) {
        BizEcommerceOutboundLogisticsInfoRespVo respVo = new BizEcommerceOutboundLogisticsInfoRespVo();
        BeanUtil.copyProperties(outboundBase, respVo);
        return respVo;
    }

    private List<BizEcommerceOutboundProductRespVo> buildProductRespList(Long billId) {
        List<BizEcommerceOutboundProduct> productList = bizEcommerceOutboundProductService.listByOutboundId(billId);
        if (CollUtil.isEmpty(productList)) {
            return Collections.emptyList();
        }
        fillProductSnapshot(productList);
        List<Long> productIds = productList.stream().map(BizEcommerceOutboundProduct::getId).toList();
        List<BizEcommerceOutboundProductSku> skuList = bizEcommerceOutboundProductSkuService.listByOutboundProductIds(productIds);
        fillSkuSnapshot(skuList);
        Map<Long, List<BizEcommerceOutboundProductSku>> skuMap = skuList.stream()
                .collect(Collectors.groupingBy(BizEcommerceOutboundProductSku::getOutboundProductId, LinkedHashMap::new, Collectors.toList()));
        List<BizEcommerceOutboundProductRespVo> respList = new ArrayList<>(productList.size());
        for (BizEcommerceOutboundProduct product : productList) {
            BizEcommerceOutboundProductRespVo respVo = new BizEcommerceOutboundProductRespVo();
            BeanUtil.copyProperties(product, respVo);
            respVo.setOrderNum(product.getOrderQuantity());
            respVo.setSendNum(product.getOrderQuantity());
            respVo.setSkuList(buildSkuRespList(skuMap.getOrDefault(product.getId(), Collections.emptyList())));
            respList.add(respVo);
        }
        return respList;
    }

    private List<BizEcommerceOutboundProductSkuRespVo> buildSkuRespList(List<BizEcommerceOutboundProductSku> skuList) {
        if (CollUtil.isEmpty(skuList)) {
            return Collections.emptyList();
        }
        List<BizEcommerceOutboundProductSkuRespVo> respList = new ArrayList<>(skuList.size());
        for (BizEcommerceOutboundProductSku sku : skuList) {
            BizEcommerceOutboundProductSkuRespVo respVo = new BizEcommerceOutboundProductSkuRespVo();
            BeanUtil.copyProperties(sku, respVo);
            respList.add(respVo);
        }
        return respList;
    }

    private List<BizEcommerceOutboundTransportRespVo> buildTransportVoList(List<BizEcommerceOutboundTransport> transportList) {
        if (CollUtil.isEmpty(transportList)) {
            return Collections.emptyList();
        }
        List<BizEcommerceOutboundTransportRespVo> respList = new ArrayList<>(transportList.size());
        for (BizEcommerceOutboundTransport transport : transportList) {
            BizEcommerceOutboundTransportRespVo respVo = new BizEcommerceOutboundTransportRespVo();
            BeanUtil.copyProperties(transport, respVo);
            respList.add(respVo);
        }
        return respList;
    }

    private void fillProductSnapshot(List<BizEcommerceOutboundProduct> products) {
        List<Long> snapshotIds = products.stream()
                .map(BizEcommerceOutboundProduct::getSpuSnapshotId)
                .filter(JHLongUtil::isNotNullOrZero)
                .toList();
        if (CollUtil.isEmpty(snapshotIds)) {
            return;
        }
        List<BizProductSpuSnapshot> snapshotList = bizProductSpuSnapshotService.querySpuSnapshotByIds(snapshotIds);
        CommonSpuSnapshotConvertUtil.convert(snapshotList, products);
    }

    private void fillSkuSnapshot(List<BizEcommerceOutboundProductSku> skuList) {
        if (CollUtil.isEmpty(skuList)) {
            return;
        }
        List<Long> snapshotIds = skuList.stream()
                .map(BizEcommerceOutboundProductSku::getSkuSnapshotId)
                .filter(JHLongUtil::isNotNullOrZero)
                .toList();
        if (CollUtil.isEmpty(snapshotIds)) {
            return;
        }
        Map<Long, BizProductSkuSnapshot> snapshotMap = bizProductSkuSnapshotService.querySkuSnapshotByIds(snapshotIds).stream()
                .collect(Collectors.toMap(BizProductSkuSnapshot::getSkuSnapshotId, snapshot -> snapshot));
        for (BizEcommerceOutboundProductSku sku : skuList) {
            BizProductSkuSnapshot snapshot = snapshotMap.get(sku.getSkuSnapshotId());
            if (Objects.isNull(snapshot)) {
                continue;
            }
            BeanUtil.copyProperties(snapshot, sku);
        }
    }

    private PcsSubmitParam getPcsSubmitParam(BizEcommerceOutboundBase outboundBase) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(outboundBase.getInstanceId());
        param.setUserId(simpleUser.getUserId());
        param.setFormId(outboundBase.getBillId());
        param.setFormCode(outboundBase.getBillCode());
        param.setPreparedBy(outboundBase.getPreparedBy());
        param.setPreparedName(outboundBase.getPreparedName());
        param.setBillDate(outboundBase.getBillDate());
        param.setBillName(BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET.getDesc());
        param.setBillType(BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET.getValue());
        param.setSourceBillType(BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET.getValue());
        param.setBizFormData(outboundBase);
        return param;
    }

    private BigDecimal defaultBigDecimal(BigDecimal value) {
        return Objects.nonNull(value) ? value : BigDecimal.ZERO;
    }

    private ServiceException invalidOutboundData(BizEcommerceOutboundBase outboundBase, String message) {
        String bill = outboundBase == null ? "" : "出库单=" + outboundBase.getBillCode() + "(" + outboundBase.getBillId() + ")，";
        return new ServiceException(new ErrorCodeModel(500, bill + message));
    }
}
