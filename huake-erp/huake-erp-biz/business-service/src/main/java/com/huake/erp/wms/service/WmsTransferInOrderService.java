package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.product.service.wms.InventorySkuSnapshotAssembler;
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
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.SysWarehousePositionService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.InTransitInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InTransitInventoryRespDto;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillProductInfoDto;
import com.huake.erp.wms.api.dto.InboundExternalBatchItemDto;
import com.huake.erp.wms.api.dto.InboundPositionItemDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptItemDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.enums.InboundBatchResolveMode;
import com.huake.erp.wms.dao.WmsTransferInOrderMapper;
import com.huake.erp.wms.dao.WmsTransferInProductDetailMapper;
import com.huake.erp.wms.dao.WmsTransferOutOrderMapper;
import com.huake.erp.wms.dao.WmsTransferOutProductDetailMapper;
import com.huake.erp.wms.dao.WmsTransferOutProductMapper;
import com.huake.erp.wms.entity.WmsTransferInOrder;
import com.huake.erp.wms.entity.WmsTransferInProductDetail;
import com.huake.erp.wms.entity.WmsTransferOutOrder;
import com.huake.erp.wms.entity.WmsTransferOutProduct;
import com.huake.erp.wms.entity.WmsTransferOutProductDetail;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionAssembler;
import com.huake.erp.wms.util.WmsTransferOrderOperateLockUtil;
import com.huake.erp.wms.vo.req.WmsActualReceiptPositionQueryReqVo;
import com.huake.erp.wms.vo.req.WmsActualReceiptProductLineReqVo;
import com.huake.erp.wms.vo.req.WmsTransferInPlacementSaveItemReqVo;
import com.huake.erp.wms.vo.req.WmsTransferInPlacementSaveReqVo;
import com.huake.erp.wms.vo.resp.WmsActualReceiptPositionRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInBatchExternalOptionRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInBatchOptionRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInPlacementDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInPlacementItemRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInPlacementSaveRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInProductRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInSourceLinePlacementQtyVo;
import com.huake.erp.wms.vo.resp.WmsTransferInSubmitItemRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInSubmitRespVo;
import com.huake.erp.wms.vo.search.WmsTransferOrderSearchVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 库存调拨入库单(WmsTransferInOrder)表服务实现类
 *
 * <p>调拨入库以调拨出库货源明细(sourceTransferDetailId/sourceLineKey)为业务身份：
 * 落位草稿按「调拨入库单 + sourceLineKey」隔离，正式提交按每个来源键分别足额落位后
 * 登记可靠派发组，由 WMS 继承原系统批次、外部批次和效期并冲减调拨在途，
 * 全部生效后完成事务按登记快照 CAS 更新单据为完成。</p>
 *
 * @author sunxk
 * @since 2023-05-24
 */
@Slf4j
@Service
public class WmsTransferInOrderService extends ServiceImpl<WmsTransferInOrderMapper, WmsTransferInOrder> {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    /**
     * 组织在途库存开关参数键：与调拨出库侧 WmsTransferOutOrderService 同一口径，
     * 上线默认不配置（关闭），出库审核按开关跳过在途形成
     */
    private static final String TRANSIT_SWITCH_KEY = "IS_ENABLED_IN_TRANSIT_INVENTORY";

    @Resource
    private WmsTransferInProductDetailService transferInProductDetailService;

    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private WmsTransferOutOrderMapper transferOutOrderMapper;

    @Resource
    private WmsTransferOutProductMapper transferOutProductMapper;

    @Resource
    private WmsTransferOutProductDetailMapper transferOutProductDetailMapper;

    @Resource
    private WmsTransferInProductDetailMapper transferInProductDetailMapper;

    @Resource
    private WmsBatchSwitchService batchSwitchService;

    @Resource
    private SysWarehouseService warehouseService;

    @Resource
    private SysWarehousePositionService warehousePositionService;

    @Resource
    private TransferRemoteService transferRemoteService;

    @Resource
    private InventorySkuSnapshotAssembler inventorySkuSnapshotAssembler;

    @Resource
    private WmsActualReceiptPositionAssembler wmsActualReceiptPositionAssembler;

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private SagaExecutor dispatchExecutor;

    @Resource
    private WmsTakeStockBillService takeStockBillService;

    @Resource
    private SysParamSettingService sysParamSettingService;

    private WmsTransferInOrder getTransferInOrder(Long orderId) {
        WmsTransferInOrder transferInOrder = baseMapper.queryById(orderId);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(transferInOrder) || !Objects.equals(transferInOrder.getOrgId(), user.getOrgId())) {
            log.error("getTransferInOrder not exists! orderId = {}", orderId);
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        return transferInOrder;
    }

    /**
     * 通过ID查询单条数据
     *
     * @param orderId 主键
     * @return 实例对象
     */
    public BaseResult<WmsTransferInOrder> queryById(Long orderId) {
        WmsTransferInOrder transferInOrder = getTransferInOrder(orderId);
        fillPositionManagement(transferInOrder);
        return BaseResult.ofSuccess(transferInOrder);
    }

    /**
     * 回填调入仓库的仓位管理开关，供前端详情 base 判断落位弹窗交互模式
     *
     * @param transferInOrder 调拨入库单（queryById 联查已带调入仓库 ID）
     */
    private void fillPositionManagement(WmsTransferInOrder transferInOrder) {
        if (JHLongUtil.isNotNullOrZero(transferInOrder.getInWarehouseId())) {
            SysWarehouse warehouse = warehouseService.getById(transferInOrder.getInWarehouseId());
            transferInOrder.setPositionManagement(warehouse == null ? null : warehouse.getPositionManagement());
        }
    }

    /**
     * 分页查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<WmsTransferInOrder>> getPage(WmsTransferOrderSearchVo searchVo) {
        searchVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<WmsTransferInOrder> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        if (searchVo.getEndTime() != null) {
            searchVo.setEndTime(DateUtil.offsetDay(searchVo.getEndTime(), 1));
        }
        return BaseResult.ofSuccess(baseMapper.getPage(page, searchVo));
    }

    /**
     * 修改数据：只编辑现有单头可编辑字段，不保存或组装批次落位、调拨在途和累计实收
     *
     * @param wmsTransferInOrder 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = WmsTransferInOrder.class, ids = "#wmsTransferInOrder.orderId",
            cascadePeopleFields = {"create_by"}, currentPeopleFields = {})
    public BaseResult<Object> update(WmsTransferInOrder wmsTransferInOrder) {
        lockTransferIn(wmsTransferInOrder.getOrderId());
        WmsTransferInOrder transferInOrder = getTransferInOrder(wmsTransferInOrder.getOrderId());
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_ITEMS_CANNOT_BE_EDITED);
        }
        boolean updated = update(new LambdaUpdateWrapper<WmsTransferInOrder>()
                .set(WmsTransferInOrder::getOrderRemarks, wmsTransferInOrder.getOrderRemarks())
                .eq(WmsTransferInOrder::getOrderId, transferInOrder.getOrderId())
                .eq(WmsTransferInOrder::getOrderStatus, transferInOrder.getOrderStatus()));
        if (!updated) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 生成库存调拨入库单（调拨出库审核通过生效时调用，无前端手工新增入口）
     *
     * @param orderId 库存调拨出库单id
     */
    public void generateTransferInOrder(Long orderId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long existing = count(new LambdaQueryWrapper<WmsTransferInOrder>()
                .eq(WmsTransferInOrder::getSourceOrderId, orderId)
                .eq(WmsTransferInOrder::getOrgId, user.getOrgId()));
        if (existing != null && existing > 0) {
            return;
        }
        WmsTransferInOrder transferInOrder = new WmsTransferInOrder();
        transferInOrder.setOrderId(IdWorker.getId());
        transferInOrder.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        // 生成库存调拨入库单编码
        transferInOrder.setOrderCode(codeRuleBillService.getCodeAndValidRepeat(
                new GeneratorCodeParamVo(SysRuleBillCodeEnum.TRANSFER_IN_ORDER,
                        BizSourceBillTypeEnum.TRANSFER_IN_ORDER, transferInOrder.getOrderId(),
                        transferInOrder.getOrderCode(), user.getOrgId(), user.getTenantId())));
        transferInOrder.setSourceOrderId(orderId);
        transferInOrder.setOrgId(user.getOrgId());
        transferInOrder.setCreateName(user.getRealName());
        transferInOrder.setOrderDate(new Date());
        baseMapper.insert(transferInOrder);
    }

    /**
     * 分页查询库存调拨入库单产品详情：以调拨出库实际货源明细为主表，同一 SKU 多批次拆行
     *
     * @param orderId 库存调拨入库单id
     * @param pageVo  分页入参
     * @return 产品分页
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Page<WmsTransferInProductRespVo>> queryInOrderPrdDetail(Long orderId, PageVO pageVo) {
        WmsTransferInOrder transferInOrder = getTransferInOrder(orderId);
        SecurityUserInfo user = SecurityUtil.getUser();
        WmsTransferOutOrder transferOutOrder = transferOutOrderMapper.selectById(transferInOrder.getSourceOrderId());
        if (Objects.isNull(transferOutOrder) || !Objects.equals(transferOutOrder.getOrgId(), user.getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.TRANSFER_OUTBOUND_ORDER_DOES_NOT_EXIST);
        }
        boolean completed = BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus());
        if (!completed) {
            bindLegacyPlacements(orderId, transferOutOrder.getOrderId());
        }
        int pageNum = pageVo.getPageNum() == null ? 1 : pageVo.getPageNum();
        int pageSize = pageVo.getPageSize() == null ? 20 : Math.min(pageVo.getPageSize(), 200);
        WmsTransferOrderSearchVo searchVo = new WmsTransferOrderSearchVo();
        searchVo.setPageNum(pageNum);
        searchVo.setPageSize(pageSize);
        searchVo.setOrgId(user.getOrgId());
        boolean batchEnabled = batchSwitchService.enabled();
        Page<WmsTransferInProductRespVo> page = baseMapper.getTransferInPrdDetailPage(
                new Page<>(pageNum, pageSize), user.getOrgId(), transferOutOrder.getOrderId(), batchEnabled, searchVo);
        List<WmsTransferInProductRespVo> records = page.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(page);
        }
        if (!batchEnabled) {
            fillSkuPlacementInfo(records, transferInOrder, transferOutOrder);
        } else if (completed) {
            fillActualReceiptInfo(records, transferInOrder, user.getOrgId());
        } else {
            fillInTransitInfo(records, transferInOrder, transferOutOrder, user);
        }
        return BaseResult.ofSuccess(page);
    }

    /**
     * 已完成调拨入库按 WMS 实际入库事实回填当前页数量和批次。
     */
    private void fillActualReceiptInfo(List<WmsTransferInProductRespVo> records,
                                       WmsTransferInOrder transferInOrder, Long orgId) {
        // 已完成单实收流水执行行存在两种口径，同一单据只命中其一，必须双锚并查：
        // 在线提交契约锚=出库货源明细行 ID（确认实收报文行身份，TX-105 行键设计）；
        // 历史迁移锚=调拨入库落位草稿行 ID（2026-10-08 历史库存迁移报文行身份）。
        // 两类锚点查询结果统一按来源明细行归并，产品行再按 sourceTransferDetailId 对位。
        List<WmsTransferInProductDetail> placements = transferInProductDetailMapper
                .queryPlacementsByInOrderId(transferInOrder.getOrderId());
        Map<Long, List<WmsActualReceiptPositionRespVo>> actualByDetail = queryActualReceiptPositions(
                orgId, transferInOrder, dualAnchorReceiptLines(placements));
        for (WmsTransferInProductRespVo item : records) {
            List<WmsActualReceiptPositionRespVo> actuals = actualByDetail
                    .getOrDefault(item.getSourceTransferDetailId(), new ArrayList<>());
            validateActualReceipt(item.getPlanTransferCount(), actuals, transferInOrder);
            BigDecimal received = sumActualQuantity(actuals);
            WmsActualReceiptPositionRespVo first = actuals.stream().findFirst().orElse(null);
            if (first != null) {
                item.setSystemBatchNo(first.getSystemBatchNo());
                item.setSystemBatchType(first.getSystemBatchType());
                item.setExternalBatchNo(first.getExternalBatchNo());
            }
            item.setFormedQty(item.getPlanTransferCount());
            item.setReceivedQty(received);
            item.setReleasedQty(ZERO);
            item.setRemainingQty(ZERO);
            item.setSavedPlacementQty(received);
            item.setPendingPlacementQty(ZERO);
            item.setPlacementCompleteFlag(true);
            fillLegacyProductFields(item, received);
        }
    }

    /**
     * 批量查询当前页在途并按货源明细行填充数量、批次信息
     *
     * @param records          产品分页行
     * @param transferInOrder  调拨入库单
     * @param transferOutOrder 调拨出库单
     * @param user             当前用户
     */
    private void fillInTransitInfo(List<WmsTransferInProductRespVo> records, WmsTransferInOrder transferInOrder,
                                   WmsTransferOutOrder transferOutOrder, SecurityUserInfo user) {
        List<Long> detailIds = records.stream().map(WmsTransferInProductRespVo::getSourceTransferDetailId)
                .distinct().toList();
        List<Long> skuPdIds = records.stream().map(WmsTransferInProductRespVo::getSkuPdId).distinct().toList();
        // 货源稳定键仅内部用于匹配在途与落位合计，不返回前端：按当前页明细 ID 批量反查
        Map<Long, String> lineKeyByDetailId = transferOutProductDetailMapper.selectBatchIds(detailIds).stream()
                .collect(Collectors.toMap(WmsTransferOutProductDetail::getId, this::ensureSourceLineKey));
        // 当前页 sourceLineKey 一次批量查询 WMS 调拨在途，禁止逐行 Remote
        List<InTransitInventoryRespDto> transits = transferRemoteService.queryInTransit(
                buildInTransitQuery(user.getOrgId(), transferOutOrder, detailIds, skuPdIds));
        Map<String, InTransitInventoryRespDto> transitByKey = transits.stream()
                .collect(Collectors.toMap(t -> transitKey(t.getTransitBillLineId(), t.getSkuPdId()),
                        Function.identity(), (a, b) -> a));
        // 已有落位合计按来源键汇总
        Map<String, BigDecimal> placementByLine = transferInProductDetailMapper
                .sumPlacementQtyBySourceLine(transferInOrder.getOrderId()).stream()
                .collect(Collectors.toMap(WmsTransferInSourceLinePlacementQtyVo::getSourceLineKey,
                        WmsTransferInSourceLinePlacementQtyVo::getPlacementQty));
        // 在途缺失降级口径：未启用在途开关的组织（上线默认关闭）出库不形成在途属设计内行为，
        // 按计划量降级展示；已启用开关却缺在途属于数据异常，维持稳定数据错误阻断
        boolean allowTransitAbsent = allowTransitAbsent();
        for (WmsTransferInProductRespVo vo : records) {
            String lineKey = lineKeyByDetailId.get(vo.getSourceTransferDetailId());
            InTransitInventoryRespDto transit = transitByKey
                    .get(transitKey(vo.getSourceTransferDetailId(), vo.getSkuPdId()));
            // 未形成在途且单据未完成时：启用在途开关的组织按稳定数据错误阻断，历史/已完成单据仅展示
            if (transit == null && StrUtil.isNotBlank(lineKey) && !allowTransitAbsent
                    && !BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_TRANSIT_NOT_FOUND);
            }
            if (transit != null) {
                vo.setFormedQty(transit.getFormedQty());
                vo.setReceivedQty(transit.getReceivedQty());
                vo.setReleasedQty(transit.getReleasedQty());
                vo.setRemainingQty(transit.getRemainingQty());
                if (StrUtil.isNotBlank(transit.getSystemBatchNo())) {
                    vo.setSystemBatchNo(transit.getSystemBatchNo());
                }
                if (StrUtil.isNotBlank(transit.getExternalBatchNo())) {
                    vo.setExternalBatchNo(transit.getExternalBatchNo());
                }
            } else {
                // 无在途降级：按计划调拨量口径展示，已收/已释放为 0，批次沿用页面行自带来源批次快照
                BigDecimal plan = vo.getPlanTransferCount() == null ? ZERO : vo.getPlanTransferCount();
                vo.setFormedQty(plan);
                vo.setReceivedQty(ZERO);
                vo.setReleasedQty(ZERO);
                vo.setRemainingQty(plan);
            }
            BigDecimal remaining = vo.getRemainingQty() == null ? ZERO : vo.getRemainingQty();
            BigDecimal saved = placementByLine.getOrDefault(lineKey, ZERO);
            vo.setSavedPlacementQty(saved);
            vo.setPendingPlacementQty(remaining.subtract(saved).max(ZERO));
            vo.setPlacementCompleteFlag(saved.compareTo(remaining) == 0 && (transit != null || allowTransitAbsent));
            fillLegacyProductFields(vo, saved);
        }
    }

    private void fillSkuPlacementInfo(List<WmsTransferInProductRespVo> records,
                                      WmsTransferInOrder transferInOrder, WmsTransferOutOrder transferOutOrder) {
        List<WmsTransferInProductDetail> placements = transferInProductDetailMapper
                .queryPlacementsByInOrderId(transferInOrder.getOrderId());
        Map<Long, BigDecimal> savedBySku = placements.stream().collect(Collectors.groupingBy(
                WmsTransferInProductDetail::getSkuPdId,
                Collectors.reducing(ZERO, WmsTransferInProductDetail::getTransferCount, BigDecimal::add)));
        for (WmsTransferInProductRespVo item : records) {
            BigDecimal planned = Objects.requireNonNullElse(item.getPlanTransferCount(), ZERO);
            BigDecimal saved = savedBySku.getOrDefault(item.getSkuPdId(), ZERO);
            item.setFormedQty(planned);
            item.setReceivedQty(BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())
                    ? planned : ZERO);
            item.setReleasedQty(ZERO);
            item.setRemainingQty(BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())
                    ? ZERO : planned);
            item.setSavedPlacementQty(BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())
                    ? planned : saved);
            item.setPendingPlacementQty(planned.subtract(saved).max(ZERO));
            item.setPlacementCompleteFlag(saved.compareTo(planned) == 0);
            item.setSystemBatchNo("");
            item.setExternalBatchNo("");
            item.setSystemBatchType(null);
            fillLegacyProductFields(item, saved);
        }
    }

    private void fillLegacyProductFields(WmsTransferInProductRespVo item, BigDecimal realTransferCount) {
        // 批次开关关闭时 SQL 按 SKU 聚合，已把老前端行 id 置为 skuPdId，此时不能用空的货源明细 ID 覆盖
        if (JHLongUtil.isNotNullOrZero(item.getSourceTransferDetailId())) {
            item.setId(item.getSourceTransferDetailId());
        }
        item.setPdCode(item.getProductCode());
        item.setPdCnName(item.getProductName());
        item.setSpecsCnName(item.getSpecification());
        item.setSkuPdCode(item.getSkuCode());
        item.setAvailableCount(item.getRemainingQty());
        item.setPlanTransferCount(item.getFormedQty() == null ? item.getPlanTransferCount() : item.getFormedQty());
        item.setRealTransferCount(realTransferCount);
        item.setInWarehouseName(item.getDestinationWarehouseName());
    }

    /**
     * 提交库存调拨入库单：按全部来源明细逐来源键校验足额落位后登记确认实收派发组，
     * 由 WMS 继承原系统批次并冲减调拨在途，成功后完成事务把单据更新为完成
     *
     * @param inOrderId 库存调拨入库单id
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = WmsTransferInOrder.class, ids = "#inOrderId",
            cascadePeopleFields = {"create_by"}, currentPeopleFields = {})
    public BaseResult<WmsTransferInSubmitRespVo> submit(Long inOrderId) {
        lockTransferIn(inOrderId);
        WmsTransferInOrder transferInOrder = getTransferInOrder(inOrderId);
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())) {
            return BaseResult.ofFail(WmsErrorCode.TRANSFER_IN_ALREADY_COMPLETED);
        }
        WmsTransferOutOrder transferOutOrder = transferOutOrderMapper.selectById(transferInOrder.getSourceOrderId());
        if (Objects.isNull(transferOutOrder)) {
            return BaseResult.ofFail(WmsErrorCode.TRANSFER_OUTBOUND_ORDER_DOES_NOT_EXIST);
        }
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(transferOutOrder.getOrderStatus())) {
            return BaseResult.ofFail(WmsErrorCode.TRANSFER_IN_SOURCE_DETAIL_NOT_FOUND);
        }
        // 确认实收会在 WMS 落库存事实，提交前校验实收仓是否处于盘点期间（全盘与按商品盘点同口径整仓锁定），
        // 命中直接拦截，避免提交后 Saga 在 WMS 侧被 51014 拒绝滞留执行中
        takeStockBillService.checkWarehouse(transferInOrder.getInWarehouseId());
        SecurityUserInfo user = SecurityUtil.getUser();

        // 全部来源明细：新数据必须具有非空 sourceLineKey 且同一调拨出库单内唯一
        List<WmsTransferOutProductDetail> sourceDetails = transferOutProductDetailMapper.selectList(
                new LambdaQueryWrapper<WmsTransferOutProductDetail>()
                        .eq(WmsTransferOutProductDetail::getOrderId, transferOutOrder.getOrderId()));
        if (CollUtil.isEmpty(sourceDetails)) {
            return BaseResult.ofFail(WmsErrorCode.TRANSFER_IN_SOURCE_DETAIL_NOT_FOUND);
        }
        Set<String> lineKeys = new HashSet<>();
        for (WmsTransferOutProductDetail sourceDetail : sourceDetails) {
            String sourceLineKey = ensureSourceLineKey(sourceDetail);
            if (!lineKeys.add(sourceLineKey)) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_SOURCE_LINE_INVALID);
            }
        }

        // 全部落位草稿按来源键分组
        List<WmsTransferInProductDetail> placements = transferInProductDetailMapper
                .queryPlacementsByInOrderId(inOrderId);
        bindLegacyPlacements(placements, sourceDetails);
        Map<String, List<WmsTransferInProductDetail>> placementByLine = placements.stream()
                .collect(Collectors.groupingBy(WmsTransferInProductDetail::getSourceLineKey));

        // 全部 sourceLineKey 一次批量查询当前 WMS 调拨在途，不得使用缓存数量
        List<InTransitInventoryRespDto> transits = transferRemoteService.queryInTransit(buildInTransitQuery(
                user.getOrgId(), transferOutOrder,
                sourceDetails.stream().map(WmsTransferOutProductDetail::getId).toList(),
                sourceDetails.stream().map(WmsTransferOutProductDetail::getSkuPdId).distinct().toList()));
        Map<String, InTransitInventoryRespDto> transitByKey = transits.stream()
                .collect(Collectors.toMap(t -> transitKey(t.getTransitBillLineId(), t.getSkuPdId()),
                        Function.identity(), (a, b) -> a));

        // 事件级冻结业务时间：取调拨入库单提交事务内刷新的更新时间，重复回调报文摘要一致
        LocalDateTime businessTime = effectiveAt(transferInOrder);
        // 组装确认实收请求：入库单据用调拨入库单自身身份（流水执行单据、系统批次与实收锚点随此身份落库），
        // WMS 按来源单（调拨出库单）、货源行和 SKU 定位唯一在途
        InboundReceiptConfirmReqDto data = buildSubmitReceiptData(user, transferInOrder, transferOutOrder, sourceDetails,
                transitByKey, placementByLine, businessTime);

        WarehouseOperationReqDto<InboundReceiptConfirmReqDto> request = new WarehouseOperationReqDto<>();
        // 操作号按提交事件唯一：同一派发组内重试复用冻结值，调整落位后重新提交生成新操作号，
        // 避免同号不同报文被 WMS 幂等摘要拦截；单据版本(updateTime)不随落位草稿变化，不能作事件版本
        request.setOperationId("ERP-TRANSFER-IN-" + inOrderId + "-" + IdWorker.getId());
        request.setOrgId(user.getOrgId());
        request.setEffectiveAt(businessTime);
        request.setData(data);
        // 登记确认实收派发组：同一事务固化报文与完成快照，事务提交后异步派发
        registerSubmitDispatch(transferInOrder, request);

        return BaseResult.ofSuccess(buildSubmitResponse(inOrderId, request.getOperationId(),
                sourceDetails, data));
    }

    /**
     * 登记调拨入库提交派发组：确认实收并冲减在途为一步远程动作，
     * 成功后完成事务按登记快照 CAS 更新单据为完成，任一环节失败由恢复任务按原报文补偿。
     *
     * @param transferInOrder 调拨入库单
     * @param request         冻结的确认实收请求
     */
    private void registerSubmitDispatch(WmsTransferInOrder transferInOrder,
                                        WarehouseOperationReqDto<InboundReceiptConfirmReqDto> request) {
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.TRANSFER_IN_ORDER.getValue(),
                transferInOrder.getOrderId())) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        TransferInSubmitContext context = new TransferInSubmitContext();
        context.setInOrderId(transferInOrder.getOrderId());
        context.setOrderStatus(transferInOrder.getOrderStatus());

        SagaStepCommand inboundStep = new SagaStepCommand();
        inboundStep.setStepNo(1);
        inboundStep.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        inboundStep.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        inboundStep.setFactLevel(SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        inboundStep.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        inboundStep.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        inboundStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        // 动作 3 被 WMS 明确拒绝时按业务失败终态关闭并释放门禁键，入库单保持已提交可撤回重提
        inboundStep.setFailureHandlerKey(TransferInboundFailureSagaHandler.HANDLER_KEY);
        inboundStep.setActionType(WmsActionTypeEnum.INBOUND.getActionType());
        inboundStep.setRequest(request);

        SagaStepCommand completionStep = new SagaStepCommand();
        completionStep.setStepNo(2);
        completionStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        completionStep.setDependsOnStepNo(1);
        completionStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        completionStep.setHandlerKey(TransferInSubmitCompletionService.HANDLER_KEY);
        completionStep.setHandlerPayload(JSON.toJSONString(context));

        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SUBMIT.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.TRANSFER_IN_ORDER.getValue());
        command.setBusinessId(transferInOrder.getOrderId());
        command.setRootBusinessId(transferInOrder.getOrderId());
        command.setBusinessCode(transferInOrder.getOrderCode());
        command.setOldStateJson(JSON.toJSONString(context));
        command.setSteps(new ArrayList<>(List.of(inboundStep, completionStep)));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
    }

    /**
     * 派发完成事务：按登记快照 CAS 更新调拨入库单为完成，与派发组终态同事务提交；
     * 已完成时幂等返回，恢复重试不会重复更新。
     *
     * @param context 登记时固化的完成上下文
     */
    public void completeSubmit(TransferInSubmitContext context) {
        WmsTransferInOrder current = getById(context.getInOrderId());
        if (current == null) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(current.getOrderStatus())) {
            return;
        }
        boolean updated = update(new LambdaUpdateWrapper<WmsTransferInOrder>()
                .set(WmsTransferInOrder::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .eq(WmsTransferInOrder::getOrderId, context.getInOrderId())
                .eq(WmsTransferInOrder::getOrderStatus, context.getOrderStatus()));
        if (!updated) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
    }

    /**
     * 组装调拨入库确认实收请求数据：收货项、外部批次项、落位项与 SKU 快照
     *
     * @param user           当前用户
     * @param transferInOrder 调拨入库单（入库单据与流水单据身份来源）
     * @param transferOutOrder 调拨出库单（来源单据与在途冲减身份来源）
     * @param sourceDetails  全部来源明细
     * @param transitByKey   在途剩余量（按来源行和 SKU 键）
     * @param placementByLine 落位草稿（按来源键分组）
     * @param businessTime   业务生效时间
     * @return 确认实收请求数据
     */
    private InboundReceiptConfirmReqDto buildSubmitReceiptData(SecurityUserInfo user,
                                                               WmsTransferInOrder transferInOrder,
                                                               WmsTransferOutOrder transferOutOrder,
                                                               List<WmsTransferOutProductDetail> sourceDetails,
                                                               Map<String, InTransitInventoryRespDto> transitByKey,
                                                               Map<String, List<WmsTransferInProductDetail>> placementByLine,
                                                               LocalDateTime businessTime) {
        List<InboundReceiptItemDto> receiptItems = new ArrayList<>();
        List<InboundExternalBatchItemDto> externalBatchItems = new ArrayList<>();
        List<InboundPositionItemDto> positionItems = new ArrayList<>();
        // 在途缺失降级：未启用在途开关的组织（上线默认关闭）出库侧跳过在途形成属设计内行为，
        // 按计划调拨量收货、在途冲销量记 0；已启用开关却缺在途属于数据异常，维持阻断
        boolean allowTransitAbsent = allowTransitAbsent();
        for (WmsTransferOutProductDetail sourceDetail : sourceDetails) {
            InTransitInventoryRespDto transit = transitByKey
                    .get(transitKey(sourceDetail.getId(), sourceDetail.getSkuPdId()));
            if (transit == null && !allowTransitAbsent) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_TRANSIT_NOT_FOUND);
            }
            List<WmsTransferInProductDetail> linePlacements = placementByLine.getOrDefault(
                    sourceDetail.getLineKey(), new ArrayList<>());
            // 每个来源键分别校验落位合计等于收货锚点（在途剩余量/计划调拨量），不允许跨来源键抵消
            BigDecimal placementQty = linePlacements.stream()
                    .map(WmsTransferInProductDetail::getTransferCount)
                    .reduce(ZERO, BigDecimal::add);
            if (transit != null && transit.getRemainingQty() == null) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_INCOMPLETE);
            }
            BigDecimal receiptQty = transitOrPlanAnchor(transit, sourceDetail);
            if (placementQty.compareTo(receiptQty) != 0) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_INCOMPLETE);
            }
            if (CollUtil.isEmpty(linePlacements)) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_INCOMPLETE);
            }
            // 复核落位仓位有效
            for (WmsTransferInProductDetail placement : linePlacements) {
                validatePosition(placement.getPositionId(), transferOutOrder.getInWarehouseId());
            }
            // 收货项：receiptCategory=1，冲减量=实收量=收货锚点（在途剩余量/计划调拨量）
            InboundBillProductInfoDto product = new InboundBillProductInfoDto();
            product.setInboundBillPdId(sourceDetail.getId());
            product.setLineKey(sourceDetail.getLineKey());
            InboundReceiptItemDto receiptItem = new InboundReceiptItemDto();
            receiptItem.setInboundBillProduct(product);
            // 在途冲减行键：WMS 按来源行（调拨出库明细 ID）预加载并定位在途记录，缺失时按行 0 查找必落空
            SourceBillProductInfoDto sourceProduct = new SourceBillProductInfoDto();
            sourceProduct.setSourceBillPdId(sourceDetail.getId());
            sourceProduct.setLineKey(sourceDetail.getLineKey());
            receiptItem.setSourceBillProduct(sourceProduct);
            receiptItem.setPdId(sourceDetail.getPdId());
            receiptItem.setSkuPdId(sourceDetail.getSkuPdId());
            receiptItem.setReceivedQuantity(receiptQty);
            receiptItem.setReceiptCategory(1);
            receiptItem.setBatchResolveMode(InboundBatchResolveMode.INHERIT_TRANSFER_OUTBOUND.getCode());
            // 在途冲销量：在途缺失降级时记 0，WMS 对冲销量为 0 的行跳过在途消费与在途流水登记
            receiptItem.setInTransitOffsetQuantity(transit == null ? ZERO : receiptQty);
            receiptItem.setBusinessTime(businessTime);
            receiptItems.add(receiptItem);
            // 落位项与外部批次项：同一来源键拆到多个目的仓位，逐落位成对生成。
            // 落位行键必须按落位草稿行唯一：WMS 为每个落位写一条 inbound_receipt_detail，
            // 唯一键 (tenant, org, operation_id, detail_key)；同一来源行拆多仓位时若沿用来源行 lineKey
            // 会在同批 INSERT 内自撞唯一键，整单转人工且业务动作键被永久占用（重提 51004）。
            // 外部批次项 detailKey 必须与对应落位项一致：Saga 成功回执校验
            // （WmsSagaParticipantAdapter#inboundLineByDetail）按批次项 detailKey→lineKey 建映射，
            // 并要求与落位项 detailKey 集合完全一一对应；两者不一致时 WMS 已入库成功
            // 回执仍恒判"与冻结请求不一致"，单据滞留修复态（DR-261010-002 实证）。
            for (WmsTransferInProductDetail placement : linePlacements) {
                String positionDetailKey = "TI-POS-" + placement.getId();
                InboundPositionItemDto positionItem = new InboundPositionItemDto();
                positionItem.setDetailKey(positionDetailKey);
                positionItem.setWarehouseId(placement.getWarehouseId());
                positionItem.setPositionId(placement.getPositionId());
                positionItem.setExternalBatchDraftKey(sourceDetail.getLineKey());
                positionItem.setSystemBatchNo(sourceDetail.getSystemBatchNo());
                positionItem.setExternalBatchNo(sourceDetail.getExternalBatchNo());
                positionItem.setQuantity(placement.getTransferCount());
                positionItems.add(positionItem);
                // 外部批次项：只携带原批次号快照供 WMS 定位已存在批次，不提交效期写入值；
                // 草稿键保持来源行 lineKey——WMS 按行草稿键归组落位、按外部批次号定位继承批次，
                // 均不消费 detailKey/数量，重复草稿键由批次号键去重兜底
                InboundExternalBatchItemDto externalBatchItem = new InboundExternalBatchItemDto();
                externalBatchItem.setDetailKey(positionDetailKey);
                InboundBillProductInfoDto externalProduct = new InboundBillProductInfoDto();
                externalProduct.setInboundBillPdId(sourceDetail.getId());
                externalProduct.setLineKey(sourceDetail.getLineKey());
                externalBatchItem.setInboundBillProduct(externalProduct);
                externalBatchItem.setExternalBatchDraftKey(sourceDetail.getLineKey());
                externalBatchItem.setExternalBatchNo(sourceDetail.getExternalBatchNo());
                // WMS 契约必填效期数据状态；调拨沿用来源批次，效期数据不适用
                externalBatchItem.setExpiryDataStatus(0);
                // WMS 契约必填外部批次数量，取该落位实收量
                externalBatchItem.setQuantity(placement.getTransferCount());
                externalBatchItems.add(externalBatchItem);
            }
        }
        InboundReceiptConfirmReqDto data = new InboundReceiptConfirmReqDto();
        InboundBillInfoDto inboundBill = new InboundBillInfoDto();
        // WMS 按入库单据类型识别"调拨入库"以继承来源系统批次；传 21(调拨入库单)而非 20(调拨出库单)。
        // 入库单据身份用调拨入库单自身：流水执行单据（业务节点三列）、系统批次与入库实收锚点随此身份落库，
        // 不得使用出库单 ID/编号（类型与编号错配，流水页无法下钻到调拨入库单）
        inboundBill.setInboundBillType(BizSourceBillTypeEnum.TRANSFER_IN_ORDER.getValue());
        inboundBill.setInboundBillId(transferInOrder.getOrderId());
        inboundBill.setInboundBillCode(transferInOrder.getOrderCode());
        inboundBill.setInboundBillCreatorId(transferInOrder.getCreateBy());
        data.setInboundBill(inboundBill);
        // 来源业务单据为调拨出库单：WMS 按来源单类型+ID 预加载并冲减调拨在途，在途冲销流水沿用来源身份
        data.setSourceBill(transferOutSourceBill(transferOutOrder));
        // 入库流水业务单据保持调拨入库单自身身份，不被 sourceBill 覆盖为出库单身份
        data.setMovementBusinessBill(transferInMovementBill(transferInOrder));
        // 调拨链路的源头单据为调拨出库单；入库流水业务单据与执行节点均为调拨入库单
        data.setOriginSourceBill(transferOutOriginBill(transferOutOrder));
        data.setReceiptItems(receiptItems);
        data.setExternalBatchItems(externalBatchItems);
        data.setPositionItems(positionItems);
        data.setSkuSnapshotItems(inventorySkuSnapshotAssembler.assemble(user.getOrgId(),
                sourceDetails.stream().map(WmsTransferOutProductDetail::getSkuPdId).distinct().toList()));
        return data;
    }

    /**
     * 组装调拨入库提交响应：按来源行回填登记的应收与冲减快照；
     * 提交为异步受理，WMS 实际实收结果以单据完成状态和库存流水为准
     *
     * @param inOrderId     调拨入库单 ID
     * @param operationId   WMS 操作 ID
     * @param sourceDetails 全部来源明细
     * @param data          冻结的确认实收请求数据
     * @return 提交响应
     */
    /**
     * 调拨链路的源头单据身份：源头即调拨出库单，入库流水源头按出库单快照落库。
     *
     * @param transferOutOrder 调拨出库单
     * @return 源头单据身份（调拨出库单）
     */
    private OriginSourceBillInfoDto transferOutOriginBill(WmsTransferOutOrder transferOutOrder) {
        OriginSourceBillInfoDto origin = new OriginSourceBillInfoDto();
        origin.setOriginSourceBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        origin.setOriginSourceBillId(transferOutOrder.getOrderId());
        origin.setOriginSourceBillCode(transferOutOrder.getOrderCode());
        origin.setOriginSourceBillCreatorId(transferOutOrder.getCreateBy());
        return origin;
    }

    /**
     * 调拨入库的来源业务单据身份：在途按调拨出库单形成，冲减定位必须使用出库单类型与 ID。
     *
     * @param transferOutOrder 调拨出库单
     * @return 来源业务单据身份（调拨出库单）
     */
    private BusinessBillInfoDto transferOutSourceBill(WmsTransferOutOrder transferOutOrder) {
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        sourceBill.setBusinessBillId(transferOutOrder.getOrderId());
        sourceBill.setBusinessBillCode(transferOutOrder.getOrderCode());
        sourceBill.setBusinessBillCreatorId(transferOutOrder.getCreateBy());
        return sourceBill;
    }

    /**
     * 调拨入库流水的业务单据覆盖身份：调拨入库单自身的类型、ID 与编号，
     * 避免 business 被 sourceBill 覆盖为调拨出库单身份。
     *
     * @param transferInOrder 调拨入库单
     * @return 入库流水业务单据身份（调拨入库单自身）
     */
    private BusinessBillInfoDto transferInMovementBill(WmsTransferInOrder transferInOrder) {
        BusinessBillInfoDto movementBill = new BusinessBillInfoDto();
        movementBill.setBusinessBillType(BizSourceBillTypeEnum.TRANSFER_IN_ORDER.getValue());
        movementBill.setBusinessBillId(transferInOrder.getOrderId());
        movementBill.setBusinessBillCode(transferInOrder.getOrderCode());
        movementBill.setBusinessBillCreatorId(transferInOrder.getCreateBy());
        return movementBill;
    }

    private WmsTransferInSubmitRespVo buildSubmitResponse(Long inOrderId, String operationId,
                                                          List<WmsTransferOutProductDetail> sourceDetails,
                                                          InboundReceiptConfirmReqDto data) {
        Map<String, InboundReceiptItemDto> receiptByLineKey = data.getReceiptItems().stream()
                .collect(Collectors.toMap(item -> item.getInboundBillProduct().getLineKey(),
                        Function.identity(), (a, b) -> a));
        WmsTransferInSubmitRespVo result = new WmsTransferInSubmitRespVo();
        result.setInOrderId(inOrderId);
        result.setOperationId(operationId);
        result.setStatus(1);
        List<WmsTransferInSubmitItemRespVo> items = new ArrayList<>();
        for (WmsTransferOutProductDetail sourceDetail : sourceDetails) {
            WmsTransferInSubmitItemRespVo item = new WmsTransferInSubmitItemRespVo();
            item.setSourceTransferDetailId(sourceDetail.getId());
            item.setSourceLineKey(sourceDetail.getLineKey());
            InboundReceiptItemDto receipt = receiptByLineKey.get(sourceDetail.getLineKey());
            item.setReceivedQty(receipt == null ? null : receipt.getReceivedQuantity());
            item.setInTransitOffsetQty(receipt == null ? null : receipt.getInTransitOffsetQuantity());
            item.setSystemBatchNo(sourceDetail.getSystemBatchNo());
            item.setExternalBatchNo(sourceDetail.getExternalBatchNo());
            item.setItemStatus(0);
            items.add(item);
        }
        result.setItems(items);
        return result;
    }

    /**
     * 库存调拨入库单取消提交：调拨入库无审批流程实例，固定返回不支持取消的稳定业务错误
     *
     * @param inOrderId 库存调拨入库单id
     * @return 取消提交结果
     */
    public BaseResult<Object> cancelSubmit(Long inOrderId) {
        this.getTransferInOrder(inOrderId);
        return BaseResult.ofFail(WmsErrorCode.TRANSFER_IN_CANCEL_NOT_SUPPORTED);
    }

    /**
     * 查询 SKU 维度在途批次下拉选项：按来源系统批次分组、嵌套外部批次，供落位弹窗双下拉使用。
     *
     * <p>数据源为该调拨单关联出库货源的 WMS 在途剩余量（继承型入库，批次只能从在途货源中选择），
     * 不是目的仓现存库存批次；批次开关关闭时返回空集合。选项携带剩余量，
     * 前端据此做"每个批次对落位合计不超过剩余量"的行级校验。</p>
     *
     * @param inOrderId 调拨入库单 ID
     * @param skuPdId   SKU ID
     * @return 系统批次分组选项
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<WmsTransferInBatchOptionRespVo>> querySkuBatchOptions(Long inOrderId, Long skuPdId) {
        // 批次开关关闭时弹窗不展示批次列，直接返回空集合，不做在途查询
        if (!batchSwitchService.enabled()) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        // 1. 校验单据与来源 SKU，批量查询在途剩余
        WmsTransferInOrder transferInOrder = getTransferInOrder(inOrderId);
        WmsTransferOutOrder transferOutOrder = requireSourceSku(transferInOrder, skuPdId);
        List<WmsTransferOutProductDetail> sources = querySourceDetailsBySku(transferOutOrder.getOrderId(), skuPdId);
        Map<String, InTransitInventoryRespDto> transitByKey =
                querySkuTransitByKey(transferInOrder, transferOutOrder, sources);
        // 2. 按系统批次分组、同批次对多来源明细合并剩余量
        return BaseResult.ofSuccess(buildBatchOptions(sources, transitByKey));
    }

    /**
     * 按来源系统批次分组构建下拉选项：同批次对多来源明细合并剩余量，保持来源创建时间顺序。
     *
     * @param sources     来源货源明细
     * @param transitByKey 按行键索引的在途记录
     * @return 系统批次分组选项
     */
    private List<WmsTransferInBatchOptionRespVo> buildBatchOptions(List<WmsTransferOutProductDetail> sources,
                                                                   Map<String, InTransitInventoryRespDto> transitByKey) {
        Map<String, WmsTransferInBatchOptionRespVo> optionsByBatch = new LinkedHashMap<>();
        Map<String, WmsTransferInBatchExternalOptionRespVo> externalsByPair = new LinkedHashMap<>();
        for (WmsTransferOutProductDetail source : sources) {
            InTransitInventoryRespDto transit = transitByKey.get(
                    transitKey(source.getId(), source.getSkuPdId()));
            // 剩余量锚点：在途缺失时按计划调拨量降级（未启用在途开关的组织）
            BigDecimal remaining = transitOrPlanAnchor(transit, source);
            String systemKey = StrUtil.nullToEmpty(source.getSystemBatchNo());
            WmsTransferInBatchOptionRespVo option = optionsByBatch.computeIfAbsent(systemKey, key -> {
                WmsTransferInBatchOptionRespVo created = new WmsTransferInBatchOptionRespVo();
                created.setSystemBatchNo(key);
                created.setSystemBatchType(source.getSystemBatchType());
                created.setRemainingQty(ZERO);
                created.setExternalBatches(new ArrayList<>());
                return created;
            });
            option.setRemainingQty(option.getRemainingQty().add(remaining));
            String pairKey = batchPairKey(source.getSystemBatchNo(), source.getExternalBatchNo());
            WmsTransferInBatchExternalOptionRespVo external = externalsByPair.computeIfAbsent(pairKey, key -> {
                WmsTransferInBatchExternalOptionRespVo created = new WmsTransferInBatchExternalOptionRespVo();
                created.setExternalBatchNo(StrUtil.nullToEmpty(source.getExternalBatchNo()));
                created.setRemainingQty(ZERO);
                // 效期挂在外部批次上，随在途查询带出；同批次对多来源明细共享同一外部批次，取首个来源即可
                created.setProductionDate(transit == null ? null : transit.getProductionDate());
                created.setExpiryDate(transit == null ? null : transit.getExpiryDate());
                option.getExternalBatches().add(created);
                return created;
            });
            external.setRemainingQty(external.getRemainingQty().add(remaining));
        }
        return new ArrayList<>(optionsByBatch.values());
    }

    /**
     * 按 SKU 查询目的仓落位草稿：批次开关关闭时按仓位聚合（不暴露隐藏批次信息），
     * 开启时返回携带来源批次只读快照的落位行。
     *
     * @param inOrderId 调拨入库单 ID
     * @param skuPdId   SKU ID
     * @return SKU 落位详情
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<WmsTransferInPlacementDetailRespVo> getSkuWarehousePosition(Long inOrderId, Long skuPdId) {
        WmsTransferInOrder transferInOrder = getTransferInOrder(inOrderId);
        if (!batchSwitchService.enabled()) {
            return getSkuAggregatedPlacement(inOrderId, skuPdId, transferInOrder);
        }
        // 已完成单的落位草稿是提交前快照（历史单据草稿批次号为空），批次与仓位以 WMS 实际实收为准
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())) {
            return getCompletedSkuActualPlacement(inOrderId, skuPdId, transferInOrder);
        }
        return getSkuBatchPlacement(inOrderId, skuPdId, transferInOrder);
    }

    /**
     * 已完成调拨入库按 SKU 查询 WMS 实际实收批次落位。
     *
     * <p>批次号、仓位与数量取实际实收（inbound_receipt_detail 按仓位×批次净额），
     * 不读提交前的落位草稿；头部门批次号在多批次时保持空串，批次信息在落位行展示。</p>
     *
     * @param inOrderId       调拨入库单 ID
     * @param skuPdId         SKU ID
     * @param transferInOrder 调拨入库单
     * @return SKU 落位详情（实际实收批次落位）
     */
    private BaseResult<WmsTransferInPlacementDetailRespVo> getCompletedSkuActualPlacement(
            Long inOrderId, Long skuPdId, WmsTransferInOrder transferInOrder) {
        WmsTransferOutOrder transferOutOrder = requireSourceSku(transferInOrder, skuPdId);
        // 双锚并查在线提交（执行行=出库明细行 ID）与历史迁移（执行行=落位草稿行 ID）两种流水口径
        List<WmsTransferInProductDetail> placements = transferInProductDetailMapper
                .queryPlacementsByInOrderId(inOrderId).stream()
                .filter(item -> skuPdId.equals(item.getSkuPdId())).toList();
        List<WmsTransferOutProductDetail> sourceDetails = querySourceDetailsBySku(transferOutOrder.getOrderId(), skuPdId);
        WmsTransferOutProductDetail first = sourceDetails.get(0);
        List<WmsActualReceiptPositionRespVo> actuals = queryActualReceiptPositions(
                SecurityUtil.getUser().getOrgId(), transferInOrder, dualAnchorReceiptLines(placements))
                .values().stream().flatMap(List::stream).toList();
        WmsTransferInPlacementDetailRespVo result = new WmsTransferInPlacementDetailRespVo();
        result.setInOrderId(inOrderId);
        result.setSourceTransferProductId(querySourceTransferProductId(transferOutOrder.getOrderId(), first.getPdId(), skuPdId));
        result.setPdId(first.getPdId());
        result.setProductName(first.getProductName());
        result.setSkuPdId(skuPdId);
        result.setDestinationWarehouseId(transferOutOrder.getInWarehouseId());
        SysWarehouse destination = warehouseService.getById(transferOutOrder.getInWarehouseId());
        result.setDestinationWarehouseName(destination == null ? null : destination.getWarehouseName());
        Set<String> batchNos = actuals.stream().map(WmsActualReceiptPositionRespVo::getSystemBatchNo)
                .filter(StrUtil::isNotBlank).collect(Collectors.toSet());
        // 单一批次头部门直接展示；多批次保持空串，批次信息在落位行展示
        result.setSystemBatchNo(batchNos.size() == 1 ? batchNos.iterator().next() : "");
        result.setExternalBatchNo("");
        BigDecimal total = sourceDetails.stream().map(WmsTransferOutProductDetail::getTransferCount)
                .filter(Objects::nonNull).reduce(ZERO, BigDecimal::add);
        BigDecimal received = sumActualQuantity(actuals);
        result.setRemainingQty(total.subtract(received).max(ZERO));
        result.setSavedPlacementQty(received);
        result.setPendingPlacementQty(ZERO);
        result.setPlacementCompleteFlag(received.compareTo(total) == 0);
        List<WmsTransferInPlacementItemRespVo> items = new ArrayList<>();
        for (WmsActualReceiptPositionRespVo actual : actuals) {
            WmsTransferInPlacementItemRespVo item = new WmsTransferInPlacementItemRespVo();
            item.setWarehouseId(actual.getWarehouseId());
            item.setWarehouseName(destination == null ? null : destination.getWarehouseName());
            item.setPositionId(actual.getPositionId());
            item.setPositionCode(actual.getPositionCode());
            // 区域/货架随仓位档案只读回显：前端按区域+货架分组展示，缺失时已完成单详情面板为空
            item.setWarehouseAreaId(actual.getWarehouseAreaId());
            item.setWarehouseAreaName(actual.getWarehouseAreaName());
            item.setWarehouseShelfId(actual.getWarehouseShelfId());
            item.setWarehouseShelfName(actual.getWarehouseShelfName());
            item.setQuantity(actual.getQuantity());
            item.setSystemBatchNo(actual.getSystemBatchNo());
            item.setExternalBatchNo(actual.getExternalBatchNo());
            item.setProductionDate(actual.getProductionDate());
            item.setExpiryDate(actual.getExpiryDate());
            item.setPositionAvailableFlag(true);
            items.add(item);
        }
        result.setPlacementItems(items);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 批次开关关闭时按 SKU 查询落位草稿：落位行仅按仓位聚合，批次与效期字段一律为空，
     * 不暴露先进先出拆分到隐藏批次行的内部快照。
     *
     * @param inOrderId       调拨入库单 ID
     * @param skuPdId         SKU ID
     * @param transferInOrder 调拨入库单
     * @return SKU 落位详情
     */
    private BaseResult<WmsTransferInPlacementDetailRespVo> getSkuAggregatedPlacement(Long inOrderId, Long skuPdId,
                                                                                     WmsTransferInOrder transferInOrder) {
        WmsTransferOutOrder transferOutOrder = requireSourceSku(transferInOrder, skuPdId);
        bindLegacyPlacements(inOrderId, transferOutOrder.getOrderId());
        List<WmsTransferOutProductDetail> sourceDetails = querySourceDetailsBySku(transferOutOrder.getOrderId(), skuPdId);
        List<WmsTransferInProductDetail> placements = transferInProductDetailMapper.getInProductDetails(inOrderId, skuPdId);
        WmsTransferOutProductDetail first = sourceDetails.get(0);
        WmsTransferInPlacementDetailRespVo result = new WmsTransferInPlacementDetailRespVo();
        result.setInOrderId(inOrderId);
        result.setSourceTransferProductId(querySourceTransferProductId(transferOutOrder.getOrderId(), first.getPdId(), skuPdId));
        result.setPdId(first.getPdId());
        result.setProductName(first.getProductName());
        result.setSkuPdId(skuPdId);
        result.setDestinationWarehouseId(transferOutOrder.getInWarehouseId());
        SysWarehouse destination = warehouseService.getById(transferOutOrder.getInWarehouseId());
        result.setDestinationWarehouseName(destination == null ? null : destination.getWarehouseName());
        result.setSystemBatchNo("");
        result.setExternalBatchNo("");
        BigDecimal total = sourceDetails.stream().map(WmsTransferOutProductDetail::getTransferCount)
                .filter(Objects::nonNull).reduce(ZERO, BigDecimal::add);
        BigDecimal saved = placements.stream().map(WmsTransferInProductDetail::getTransferCount)
                .filter(Objects::nonNull).reduce(ZERO, BigDecimal::add);
        result.setRemainingQty(total);
        result.setSavedPlacementQty(saved);
        result.setPendingPlacementQty(total.subtract(saved).max(ZERO));
        result.setPlacementCompleteFlag(saved.compareTo(total) == 0);
        result.setPlacementItems(mergeSkuPlacementItems(placements));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 批次开关开启时按 SKU 查询落位草稿：落位行携带来源系统批次、外部批次只读快照，
     * 生产/失效日期按来源行在途快照回填；剩余量取在途口径，与批次开启保存校验一致。
     *
     * @param inOrderId       调拨入库单 ID
     * @param skuPdId         SKU ID
     * @param transferInOrder 调拨入库单
     * @return SKU 落位详情
     */
    private BaseResult<WmsTransferInPlacementDetailRespVo> getSkuBatchPlacement(Long inOrderId, Long skuPdId,
                                                                               WmsTransferInOrder transferInOrder) {
        WmsTransferOutOrder transferOutOrder = requireSourceSku(transferInOrder, skuPdId);
        bindLegacyPlacements(inOrderId, transferOutOrder.getOrderId());
        List<WmsTransferOutProductDetail> sourceDetails = querySourceDetailsBySku(transferOutOrder.getOrderId(), skuPdId);
        // 全单落位联查仓位与批次快照后按 SKU 过滤，复用既有 join，不新增查询
        List<WmsTransferInProductDetail> placements = transferInProductDetailMapper.queryPlacementsByInOrderId(inOrderId)
                .stream().filter(item -> skuPdId.equals(item.getSkuPdId())).toList();
        Map<String, InTransitInventoryRespDto> transitByKey =
                querySkuTransitByKey(transferInOrder, transferOutOrder, sourceDetails);
        WmsTransferOutProductDetail first = sourceDetails.get(0);
        WmsTransferInPlacementDetailRespVo result = new WmsTransferInPlacementDetailRespVo();
        result.setInOrderId(inOrderId);
        result.setSourceTransferProductId(querySourceTransferProductId(transferOutOrder.getOrderId(), first.getPdId(), skuPdId));
        result.setPdId(first.getPdId());
        result.setProductName(first.getProductName());
        result.setSkuPdId(skuPdId);
        result.setDestinationWarehouseId(transferOutOrder.getInWarehouseId());
        SysWarehouse destination = warehouseService.getById(transferOutOrder.getInWarehouseId());
        result.setDestinationWarehouseName(destination == null ? null : destination.getWarehouseName());
        // SKU 维度存在多个来源批次，头部批次号保持空串，批次信息在落位行上展示
        result.setSystemBatchNo("");
        result.setExternalBatchNo("");
        BigDecimal total = sourceDetails.stream()
                .map(source -> transitOrPlanAnchor(
                        transitByKey.get(transitKey(source.getId(), source.getSkuPdId())), source))
                .reduce(ZERO, BigDecimal::add);
        BigDecimal saved = placements.stream().map(WmsTransferInProductDetail::getTransferCount)
                .filter(Objects::nonNull).reduce(ZERO, BigDecimal::add);
        result.setRemainingQty(total);
        result.setSavedPlacementQty(saved);
        result.setPendingPlacementQty(total.subtract(saved).max(ZERO));
        result.setPlacementCompleteFlag(saved.compareTo(total) == 0);
        result.setPlacementItems(toPlacementItemRespVos(placements, transitByKey));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 按 SKU 覆盖保存目的仓落位草稿：批次开关关闭时按来源明细先进先出拆分到隐藏批次行；
     * 开启时以入参作用域批次对收敛覆盖范围——仅覆盖该批次对的草稿，其他批次对草稿不动，
     * 空落位集合表示仅清空作用域批次对草稿。
     *
     * @param inOrderId  调拨入库单 ID
     * @param skuPdId    SKU ID
     * @param saveReqVo  作用域批次对目标落位集合
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = WmsTransferInOrder.class, ids = "#inOrderId",
            cascadePeopleFields = {"create_by"}, currentPeopleFields = {})
    public BaseResult<WmsTransferInPlacementSaveRespVo> setSkuWarehousePosition(
            Long inOrderId, Long skuPdId, WmsTransferInPlacementSaveReqVo saveReqVo) {
        lockTransferIn(inOrderId);
        WmsTransferInOrder transferInOrder = getTransferInOrder(inOrderId);
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_ITEMS_CANNOT_BE_EDITED);
        }
        if (!batchSwitchService.enabled()) {
            return saveSkuPlacement(transferInOrder, skuPdId, saveReqVo);
        }
        return saveSkuPlacementWithBatch(transferInOrder, skuPdId, saveReqVo);
    }

    /**
     * 批次开关关闭时按 SKU 保存落位草稿：完整覆盖旧草稿并按来源明细先进先出拆分到隐藏批次行，
     * 供 SKU 专用接口与老前端明细接口共用。
     *
     * @param transferInOrder 调拨入库单
     * @param skuPdId         SKU ID
     * @param saveReqVo       完整目标落位集合
     * @return 保存结果
     */
    private BaseResult<WmsTransferInPlacementSaveRespVo> saveSkuPlacement(WmsTransferInOrder transferInOrder,
                                                                          Long skuPdId,
                                                                          WmsTransferInPlacementSaveReqVo saveReqVo) {
        Long inOrderId = transferInOrder.getOrderId();
        WmsTransferOutOrder transferOutOrder = requireSourceSku(transferInOrder, skuPdId);
        List<WmsTransferOutProductDetail> sources = querySourceDetailsBySku(transferOutOrder.getOrderId(), skuPdId);
        List<WmsTransferInPlacementSaveItemReqVo> items = placementItems(saveReqVo);
        validateSkuPlacementItems(items, transferOutOrder.getInWarehouseId());
        BigDecimal requested = items.stream().map(WmsTransferInPlacementSaveItemReqVo::getEffectiveQuantity)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal available = sources.stream().map(WmsTransferOutProductDetail::getTransferCount)
                .filter(Objects::nonNull).reduce(ZERO, BigDecimal::add);
        if (requested.compareTo(available) > 0) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_QTY_EXCEEDED);
        }
        transferInProductDetailService.remove(new LambdaQueryWrapper<WmsTransferInProductDetail>()
                .eq(WmsTransferInProductDetail::getOrderId, inOrderId)
                .eq(WmsTransferInProductDetail::getSkuPdId, skuPdId));
        List<WmsTransferInProductDetail> rows = distributeSkuPlacements(inOrderId, transferOutOrder, sources, items);
        if (CollUtil.isNotEmpty(rows)) {
            transferInProductDetailService.saveBatch(rows);
        }
        // 内存行不含仓位联查快照，保存后按联查口径重查，保证响应回显仓位、区域、货架
        List<WmsTransferInProductDetail> saved = transferInProductDetailMapper.getInProductDetails(inOrderId, skuPdId);
        WmsTransferInPlacementSaveRespVo result = new WmsTransferInPlacementSaveRespVo();
        result.setInOrderId(inOrderId);
        result.setRemainingQty(available);
        result.setSavedPlacementQty(requested);
        result.setPendingPlacementQty(available.subtract(requested).max(ZERO));
        result.setPlacementCompleteFlag(requested.compareTo(available) == 0);
        result.setPlacementItems(mergeSkuPlacementItems(saved));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 批次开关开启时按 SKU 保存落位草稿：以入参作用域批次对收敛覆盖范围，仅覆盖该批次对对应来源行的草稿，
     * 其他批次对草稿不动；同仓位允许落多个批次，同仓位同批次对多行合并，批次对合计不得超过其在途剩余量；
     * placementItems 为空表示仅清空作用域批次对草稿。
     *
     * @param transferInOrder 调拨入库单
     * @param skuPdId         SKU ID
     * @param saveReqVo       作用域批次对目标落位集合
     * @return 保存结果
     */
    private BaseResult<WmsTransferInPlacementSaveRespVo> saveSkuPlacementWithBatch(WmsTransferInOrder transferInOrder,
                                                                                   Long skuPdId,
                                                                                   WmsTransferInPlacementSaveReqVo saveReqVo) {
        Long inOrderId = transferInOrder.getOrderId();
        // 1. 校验来源 SKU 与在途，批量查询在途剩余
        WmsTransferOutOrder transferOutOrder = requireSourceSku(transferInOrder, skuPdId);
        bindLegacyPlacements(inOrderId, transferOutOrder.getOrderId());
        List<WmsTransferOutProductDetail> sources = querySourceDetailsBySku(transferOutOrder.getOrderId(), skuPdId);
        List<WmsTransferInPlacementSaveItemReqVo> items = placementItems(saveReqVo);
        // 2. 作用域批次对必填：弹窗按产品行批次对录入，保存只覆盖该批次对草稿，其他批次对不动
        String scopeSystemBatchNo = StrUtil.trimToEmpty(saveReqVo.getScopeSystemBatchNo());
        String scopeExternalBatchNo = StrUtil.nullToEmpty(saveReqVo.getScopeExternalBatchNo());
        if (StrUtil.isBlank(scopeSystemBatchNo)) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_BATCH_SOURCE_NOT_FOUND);
        }
        String scopePairKey = batchPairKey(scopeSystemBatchNo, scopeExternalBatchNo);
        Map<String, InTransitInventoryRespDto> transitByKey =
                querySkuTransitByKey(transferInOrder, transferOutOrder, sources);
        // 3. 归并入参：仓位归一、数量校验、同仓位同批次对合并、仓位有效性校验；批次对必须等于作用域批次对
        List<WmsTransferInPlacementSaveItemReqVo> mergedItems =
                mergeBatchPlacementItems(items, transferOutOrder.getInWarehouseId());
        for (WmsTransferInPlacementSaveItemReqVo item : mergedItems) {
            if (!scopePairKey.equals(batchPairKey(item.getSystemBatchNo(), item.getExternalBatchNo()))) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_BATCH_SOURCE_NOT_FOUND);
            }
        }
        // 4. 按批次对定位来源明细并在途剩余内分配数量，生成落位行
        List<WmsTransferInProductDetail> rows =
                allocateBatchPlacements(inOrderId, transferOutOrder, sources, transitByKey, mergedItems);
        // 5. 作用域覆盖保存：仅删除作用域批次对对应来源行的旧草稿后批量新增，其他批次对草稿不动
        List<String> scopeLineKeys = sources.stream()
                .filter(source -> scopePairKey.equals(
                        batchPairKey(source.getSystemBatchNo(), source.getExternalBatchNo())))
                .map(WmsTransferOutProductDetail::getLineKey)
                .toList();
        if (scopeLineKeys.isEmpty()) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_BATCH_SOURCE_NOT_FOUND);
        }
        transferInProductDetailMapper.deleteByInOrderIdAndSourceLineKeys(inOrderId, scopeLineKeys);
        if (CollUtil.isNotEmpty(rows)) {
            transferInProductDetailService.saveBatch(rows);
        }
        return BaseResult.ofSuccess(
                buildBatchPlacementSaveResp(inOrderId, skuPdId, sources, transitByKey));
    }

    /**
     * 批次开启时归一并校验 SKU 落位入参：仓位空值归一 0、数量必须为正、系统批次号必填；
     * 同仓位同批次对的多行合并数量，避免命中 uk(order_id, source_line_key, position_id) 唯一键。
     *
     * @param items       入参落位集合
     * @param warehouseId 目的仓库 ID（仓位归属校验用）
     * @return 归并后的落位集合
     */
    private List<WmsTransferInPlacementSaveItemReqVo> mergeBatchPlacementItems(
            List<WmsTransferInPlacementSaveItemReqVo> items, Long warehouseId) {
        Map<String, WmsTransferInPlacementSaveItemReqVo> merged = new LinkedHashMap<>();
        for (WmsTransferInPlacementSaveItemReqVo item : items) {
            item.setPositionId(Objects.requireNonNullElse(item.getPositionId(), 0L));
            if (item.getEffectiveQuantity() == null || item.getEffectiveQuantity().compareTo(ZERO) <= 0) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_QTY_EXCEEDED);
            }
            if (StrUtil.isBlank(item.getSystemBatchNo())) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_BATCH_SOURCE_NOT_FOUND);
            }
            String key = batchPairKey(item.getSystemBatchNo(), item.getExternalBatchNo())
                    + ":" + item.getPositionId();
            WmsTransferInPlacementSaveItemReqVo exist = merged.get(key);
            if (exist == null) {
                merged.put(key, item);
            } else {
                exist.setQuantity(exist.getEffectiveQuantity().add(item.getEffectiveQuantity()));
            }
        }
        for (WmsTransferInPlacementSaveItemReqVo item : merged.values()) {
            validatePosition(item.getPositionId(), warehouseId);
        }
        return new ArrayList<>(merged.values());
    }

    /**
     * 按批次对把入参数量分配到来源明细并生成落位行：同批次对命中多条来源明细时按创建时间
     * 先进先出顺序分配；分配不满说明批次对合计超过其在途剩余量，直接拒绝保存。
     *
     * @param inOrderId      调拨入库单 ID
     * @param transferOutOrder 调拨出库单
     * @param sources        来源货源明细
     * @param transitByKey   按行键索引的在途记录
     * @param items          归并后的落位集合
     * @return 落位草稿行
     */
    private List<WmsTransferInProductDetail> allocateBatchPlacements(Long inOrderId,
                                                                    WmsTransferOutOrder transferOutOrder,
                                                                    List<WmsTransferOutProductDetail> sources,
                                                                    Map<String, InTransitInventoryRespDto> transitByKey,
                                                                    List<WmsTransferInPlacementSaveItemReqVo> items) {
        // 批次对 -> 来源明细（querySourceDetailsBySku 已按创建时间排序，天然先进先出）
        Map<String, List<WmsTransferOutProductDetail>> sourcesByPair = sources.stream()
                .collect(Collectors.groupingBy(source -> batchPairKey(
                        source.getSystemBatchNo(), source.getExternalBatchNo()),
                        LinkedHashMap::new, Collectors.toList()));
        Long sourceProductId = querySourceTransferProductId(transferOutOrder.getOrderId(),
                sources.get(0).getPdId(), sources.get(0).getSkuPdId());
        // 来源明细已分配量：同批次对多个仓位行共享同一来源的在途剩余额度
        Map<Long, BigDecimal> allocatedBySource = new LinkedHashMap<>();
        List<WmsTransferInProductDetail> rows = new ArrayList<>();
        for (WmsTransferInPlacementSaveItemReqVo item : items) {
            List<WmsTransferOutProductDetail> candidates = sourcesByPair.getOrDefault(
                    batchPairKey(item.getSystemBatchNo(), item.getExternalBatchNo()), new ArrayList<>());
            if (candidates.isEmpty()) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_BATCH_SOURCE_NOT_FOUND);
            }
            BigDecimal remainToPlace = item.getEffectiveQuantity();
            for (WmsTransferOutProductDetail source : candidates) {
                if (remainToPlace.compareTo(ZERO) <= 0) {
                    break;
                }
                // 可分配量锚点：在途缺失时按计划调拨量降级（未启用在途开关的组织）
                BigDecimal available = transitOrPlanAnchor(
                        transitByKey.get(transitKey(source.getId(), source.getSkuPdId())), source)
                        .subtract(allocatedBySource.getOrDefault(source.getId(), ZERO));
                BigDecimal allocated = available.min(remainToPlace);
                if (allocated.compareTo(ZERO) <= 0) {
                    continue;
                }
                rows.add(buildSkuPlacement(inOrderId, transferOutOrder, sourceProductId, source, item, allocated));
                allocatedBySource.merge(source.getId(), allocated, BigDecimal::add);
                remainToPlace = remainToPlace.subtract(allocated);
            }
            if (remainToPlace.compareTo(ZERO) > 0) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_QTY_EXCEEDED);
            }
        }
        return rows;
    }

    /**
     * 组装批次开启时 SKU 落位保存响应：作用域覆盖保存后按全 SKU 重查草稿（含其他批次对未改动的草稿），
     * 已保存合计与落位行均为该 SKU 口径，剩余量取在途口径，与保存校验、批次开启查询口径一致。
     *
     * @param inOrderId     调拨入库单 ID
     * @param skuPdId       SKU ID
     * @param sources       来源货源明细
     * @param transitByKey  按行键索引的在途记录
     * @return 保存响应
     */
    private WmsTransferInPlacementSaveRespVo buildBatchPlacementSaveResp(Long inOrderId, Long skuPdId,
                                                                        List<WmsTransferOutProductDetail> sources,
                                                                        Map<String, InTransitInventoryRespDto> transitByKey) {
        // 剩余量锚点：在途缺失时按计划调拨量降级（未启用在途开关的组织），与保存校验口径一致
        BigDecimal available = sources.stream()
                .map(source -> transitOrPlanAnchor(
                        transitByKey.get(transitKey(source.getId(), source.getSkuPdId())), source))
                .reduce(ZERO, BigDecimal::add);
        // 全 SKU 重查：内存行不含仓位联查快照，且需把其他批次对保留的草稿计入合计
        List<WmsTransferInProductDetail> placements = transferInProductDetailMapper
                .queryPlacementsByInOrderId(inOrderId).stream()
                .filter(item -> skuPdId.equals(item.getSkuPdId())).toList();
        BigDecimal saved = placements.stream().map(WmsTransferInProductDetail::getTransferCount)
                .filter(Objects::nonNull).reduce(ZERO, BigDecimal::add);
        WmsTransferInPlacementSaveRespVo result = new WmsTransferInPlacementSaveRespVo();
        result.setInOrderId(inOrderId);
        result.setRemainingQty(available);
        result.setSavedPlacementQty(saved);
        result.setPendingPlacementQty(available.subtract(saved).max(ZERO));
        result.setPlacementCompleteFlag(saved.compareTo(available) == 0);
        result.setPlacementItems(toPlacementItemRespVos(placements, transitByKey));
        return result;
    }

    /**
     * 按 SKU 批量查询来源明细的调拨在途并按行键建立索引；未完成单存在缺失在途时按数据错误阻断，
     * 已完成单在途已冲减，缺失按剩余 0 处理仅作只读展示。
     *
     * @param transferInOrder  调拨入库单
     * @param transferOutOrder 调拨出库单
     * @param sourceDetails    来源货源明细
     * @return 按行键（来源明细 ID + SKU ID）索引的在途记录
     */
    private Map<String, InTransitInventoryRespDto> querySkuTransitByKey(WmsTransferInOrder transferInOrder,
                                                                        WmsTransferOutOrder transferOutOrder,
                                                                        List<WmsTransferOutProductDetail> sourceDetails) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> detailIds = sourceDetails.stream().map(WmsTransferOutProductDetail::getId).toList();
        List<Long> skuPdIds = sourceDetails.stream().map(WmsTransferOutProductDetail::getSkuPdId)
                .distinct().toList();
        List<InTransitInventoryRespDto> transits = transferRemoteService.queryInTransit(
                buildInTransitQuery(user.getOrgId(), transferOutOrder, detailIds, skuPdIds));
        Map<String, InTransitInventoryRespDto> transitByKey = transits.stream().collect(
                Collectors.toMap(t -> transitKey(t.getTransitBillLineId(), t.getSkuPdId()),
                        Function.identity(), (a, b) -> a));
        // 缺在途仅对启用开关的组织按数据异常阻断：未启用（上线默认关闭）的组织出库不形成在途，
        // 这里降级返回缺失键的映射，由调用方按计划量锚点兜底
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())
                && !allowTransitAbsent()) {
            for (WmsTransferOutProductDetail source : sourceDetails) {
                if (!transitByKey.containsKey(transitKey(source.getId(), source.getSkuPdId()))) {
                    throw new ServiceException(WmsErrorCode.TRANSFER_IN_TRANSIT_NOT_FOUND);
                }
            }
        }
        return transitByKey;
    }

    /**
     * 判断在途缺失时是否允许按计划量降级：组织未启用在途开关（含参数未配置，上线默认关闭）时，
     * 调拨出库审核按开关跳过在途形成属设计内行为，入库链路按计划量锚点降级展示与提交；
     * 组织已启用开关却查不到在途属于数据异常，维持原阻断口径防止在途账务静默漂移。
     *
     * @return true 表示无在途时允许降级
     */
    private boolean allowTransitAbsent() {
        SysParamSetting setting = sysParamSettingService.getParamValueByKeyAndOrg(TRANSIT_SWITCH_KEY,
                SecurityUtil.getUser().getOrgId());
        return setting == null || !Boolean.parseBoolean(setting.getParamValue());
    }

    /**
     * 行级收货锚点：优先在途剩余量；在途缺失时回退来源明细计划调拨量（开关关闭组织的降级口径）
     *
     * @param transit 在途记录，允许为 null
     * @param source  来源货源明细
     * @return 收货锚点数量
     */
    private BigDecimal transitOrPlanAnchor(InTransitInventoryRespDto transit,
                                           WmsTransferOutProductDetail source) {
        if (transit != null && transit.getRemainingQty() != null) {
            return transit.getRemainingQty();
        }
        return source == null || source.getTransferCount() == null ? ZERO : source.getTransferCount();
    }

    /**
     * 批次对键：系统批次号 + 外部批次号（空值归一空串），用于入参定位来源明细与选项分组
     *
     * @param systemBatchNo  系统批次号
     * @param externalBatchNo 外部批次号，允许为空
     * @return 批次对键
     */
    private String batchPairKey(String systemBatchNo, String externalBatchNo) {
        return StrUtil.nullToEmpty(systemBatchNo) + ":" + StrUtil.nullToEmpty(externalBatchNo);
    }

    private WmsTransferOutOrder requireSourceSku(WmsTransferInOrder transferInOrder, Long skuPdId) {
        WmsTransferOutOrder order = transferOutOrderMapper.selectById(transferInOrder.getSourceOrderId());
        if (order == null || skuPdId == null || CollUtil.isEmpty(querySourceDetailsBySku(order.getOrderId(), skuPdId))) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_SOURCE_DETAIL_NOT_FOUND);
        }
        return order;
    }

    private List<WmsTransferOutProductDetail> querySourceDetailsBySku(Long orderId, Long skuPdId) {
        List<WmsTransferOutProductDetail> sources = transferOutProductDetailMapper.selectList(
                new LambdaQueryWrapper<WmsTransferOutProductDetail>()
                        .eq(WmsTransferOutProductDetail::getOrderId, orderId)
                        .eq(WmsTransferOutProductDetail::getSkuPdId, skuPdId));
        sources.sort(Comparator.comparing(WmsTransferOutProductDetail::getCreateTime,
                        Comparator.nullsFirst(Date::compareTo))
                .thenComparing(WmsTransferOutProductDetail::getId));
        sources.forEach(this::ensureSourceLineKey);
        return sources;
    }

    private List<WmsTransferInPlacementSaveItemReqVo> placementItems(WmsTransferInPlacementSaveReqVo request) {
        return request.getPlacementItems() != null ? request.getPlacementItems()
                : request.getProductDetails() == null ? new ArrayList<>() : request.getProductDetails();
    }

    private void validateSkuPlacementItems(List<WmsTransferInPlacementSaveItemReqVo> items, Long warehouseId) {
        Set<Long> positionIds = new HashSet<>();
        for (WmsTransferInPlacementSaveItemReqVo item : items) {
            Long positionId = Objects.requireNonNullElse(item.getPositionId(), 0L);
            item.setPositionId(positionId);
            if (!positionIds.add(positionId)) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_DUPLICATE);
            }
            if (item.getEffectiveQuantity() == null || item.getEffectiveQuantity().compareTo(ZERO) <= 0) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_QTY_EXCEEDED);
            }
            validatePosition(positionId, warehouseId);
        }
    }

    private List<WmsTransferInProductDetail> distributeSkuPlacements(
            Long inOrderId, WmsTransferOutOrder order, List<WmsTransferOutProductDetail> sources,
            List<WmsTransferInPlacementSaveItemReqVo> items) {
        List<WmsTransferInProductDetail> result = new ArrayList<>();
        int positionIndex = 0;
        BigDecimal positionRemaining = items.isEmpty() ? ZERO : items.get(0).getEffectiveQuantity();
        Long sourceProductId = querySourceTransferProductId(order.getOrderId(), sources.get(0).getPdId(), sources.get(0).getSkuPdId());
        for (WmsTransferOutProductDetail source : sources) {
            BigDecimal sourceRemaining = source.getTransferCount();
            while (sourceRemaining.compareTo(ZERO) > 0 && positionIndex < items.size()) {
                WmsTransferInPlacementSaveItemReqVo item = items.get(positionIndex);
                BigDecimal allocated = sourceRemaining.min(positionRemaining);
                result.add(buildSkuPlacement(inOrderId, order, sourceProductId, source, item, allocated));
                sourceRemaining = sourceRemaining.subtract(allocated);
                positionRemaining = positionRemaining.subtract(allocated);
                if (positionRemaining.compareTo(ZERO) == 0 && ++positionIndex < items.size()) {
                    positionRemaining = items.get(positionIndex).getEffectiveQuantity();
                }
            }
        }
        return result;
    }

    private WmsTransferInProductDetail buildSkuPlacement(Long inOrderId, WmsTransferOutOrder order,
            Long sourceProductId, WmsTransferOutProductDetail source, WmsTransferInPlacementSaveItemReqVo item,
            BigDecimal quantity) {
        WmsTransferInProductDetail placement = new WmsTransferInProductDetail();
        placement.setId(IdWorker.getId());
        placement.setOrderId(inOrderId);
        placement.setSourceTransferProductId(sourceProductId);
        placement.setSourceTransferDetailId(source.getId());
        placement.setSourceLineKey(source.getLineKey());
        placement.setWarehouseId(order.getInWarehouseId());
        placement.setPositionId(item.getPositionId());
        placement.setPdId(source.getPdId());
        placement.setProductName(source.getProductName());
        placement.setSkuPdId(source.getSkuPdId());
        placement.setTransferCount(quantity);
        placement.setSourceSystemBatchNo(source.getSystemBatchNo());
        placement.setSourceExternalBatchNo(source.getExternalBatchNo());
        placement.setOrgId(SecurityUtil.getUser().getOrgId());
        return placement;
    }

    /**
     * 批次开关关闭时把 SKU 落位草稿按仓位聚合为响应行：同仓位多行（先进先出拆分产物）合并数量，
     * 仓位、区域、货架展示字段取同仓位首行的联查快照。
     *
     * @param placements 落位草稿明细
     * @return 按仓位聚合的落位响应行
     */
    private List<WmsTransferInPlacementItemRespVo> mergeSkuPlacementItems(List<WmsTransferInProductDetail> placements) {
        Map<Long, List<WmsTransferInProductDetail>> byPosition = placements.stream().collect(
                Collectors.groupingBy(item -> Objects.requireNonNullElse(item.getPositionId(), 0L),
                        LinkedHashMap::new, Collectors.toList()));
        // 仓位存在性一次批量查询，避免循环内逐条访问数据库
        Set<Long> positionIds = byPosition.keySet().stream().filter(id -> id != 0L).collect(Collectors.toSet());
        Set<Long> existingPositionIds = positionIds.isEmpty() ? new HashSet<>()
                : warehousePositionService.listByIds(positionIds).stream()
                        .map(SysWarehousePosition::getId).collect(Collectors.toSet());
        List<WmsTransferInPlacementItemRespVo> result = new ArrayList<>();
        for (Map.Entry<Long, List<WmsTransferInProductDetail>> entry : byPosition.entrySet()) {
            // 同仓位多行取首行承载仓位、区域、货架展示字段，数量改为同仓位合计
            WmsTransferInProductDetail first = entry.getValue().get(0);
            WmsTransferInPlacementItemRespVo item = new WmsTransferInPlacementItemRespVo();
            item.setWarehouseId(first.getWarehouseId());
            item.setPositionId(entry.getKey());
            item.setPositionCode(first.getPositionCode());
            item.setWarehouseAreaId(first.getWarehouseAreaId());
            item.setWarehouseAreaName(first.getWarehouseAreaName());
            item.setWarehouseShelfId(first.getWarehouseShelfId());
            item.setWarehouseShelfName(first.getWarehouseShelfName());
            item.setQuantity(entry.getValue().stream().map(WmsTransferInProductDetail::getTransferCount)
                    .filter(Objects::nonNull).reduce(ZERO, BigDecimal::add));
            item.setPositionAvailableFlag(entry.getKey() == 0L || existingPositionIds.contains(entry.getKey()));
            result.add(item);
        }
        return result;
    }

    /**
     * 查询一个来源批次的当前在途和目的仓落位草稿
     *
     * @param inOrderId              调拨入库单id
     * @param sourceTransferDetailId 来源调拨出库货源明细 ID
     * @return 落位查询结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<WmsTransferInPlacementDetailRespVo> getWarehousePosition(Long inOrderId,
                                                                               Long sourceTransferDetailId) {
        WmsTransferInOrder transferInOrder = getTransferInOrder(inOrderId);
        WmsTransferOutOrder transferOutOrder = requireSourceDetail(inOrderId, transferInOrder,
                sourceTransferDetailId);
        SecurityUserInfo user = SecurityUtil.getUser();
        WmsTransferOutProductDetail sourceDetail = transferOutProductDetailMapper.selectById(sourceTransferDetailId);
        ensureSourceLineKey(sourceDetail);
        WmsTransferInPlacementDetailRespVo result = new WmsTransferInPlacementDetailRespVo();
        result.setInOrderId(inOrderId);
        result.setSourceTransferProductId(querySourceTransferProductId(transferOutOrder.getOrderId(),
                sourceDetail.getPdId(), sourceDetail.getSkuPdId()));
        result.setSourceTransferDetailId(sourceTransferDetailId);
        result.setSourceLineKey(sourceDetail.getLineKey());
        result.setPdId(sourceDetail.getPdId());
        result.setProductName(sourceDetail.getProductName());
        result.setSkuPdId(sourceDetail.getSkuPdId());
        result.setDestinationWarehouseId(transferOutOrder.getInWarehouseId());
        SysWarehouse destination = warehouseService.getById(transferOutOrder.getInWarehouseId());
        if (destination != null) {
            result.setDestinationWarehouseName(destination.getWarehouseName());
        }
        result.setSystemBatchNo(sourceDetail.getSystemBatchNo());
        result.setSystemBatchType(sourceDetail.getSystemBatchType());
        result.setExternalBatchNo(sourceDetail.getExternalBatchNo());

        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())) {
            // 双锚并查在线提交（执行行=出库明细行 ID）与历史迁移（执行行=落位草稿行 ID）两种流水口径
            List<WmsTransferInProductDetail> placements = transferInProductDetailMapper
                    .queryPlacementsByInOrderId(inOrderId);
            List<WmsActualReceiptPositionRespVo> actuals = queryActualReceiptPositions(user.getOrgId(),
                    transferInOrder, dualAnchorReceiptLines(placements))
                    .getOrDefault(sourceDetail.getId(), new ArrayList<>());
            validateActualReceipt(sourceDetail.getTransferCount(), actuals, transferInOrder);
            WmsActualReceiptPositionRespVo first = actuals.stream().findFirst().orElse(null);
            if (first != null) {
                result.setSystemBatchNo(first.getSystemBatchNo());
                result.setSystemBatchType(first.getSystemBatchType());
                result.setExternalBatchNo(first.getExternalBatchNo());
                result.setProductionDate(first.getProductionDate());
                result.setExpiryDate(first.getExpiryDate());
            }
            result.setPlacementItems(toActualPlacementItemRespVos(actuals,
                    transferOutOrder.getInWarehouseId(), result.getDestinationWarehouseName()));
            result.setRemainingQty(ZERO);
            result.setSavedPlacementQty(sumActualQuantity(actuals));
            result.setPendingPlacementQty(ZERO);
            result.setPlacementCompleteFlag(true);
            return BaseResult.ofSuccess(result);
        }

        bindLegacyPlacements(inOrderId, transferOutOrder.getOrderId());
        InTransitInventoryRespDto transit = queryTransitByDetail(user.getOrgId(), transferOutOrder, sourceDetail);
        // 在途缺失降级：未启用在途开关的组织（上线默认关闭）按计划调拨量锚点展示；启用开关缺在途维持阻断
        if (transit == null && !allowTransitAbsent()) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_TRANSIT_NOT_FOUND);
        }
        // 在途效期快照回填头部：与已完成单实收回填口径一致，无外部批次、未维护或无在途时为空
        if (transit != null) {
            result.setProductionDate(transit.getProductionDate());
            result.setExpiryDate(transit.getExpiryDate());
        }
        List<WmsTransferInProductDetail> placements = transferInProductDetailMapper
                .getPlacementsBySourceDetail(inOrderId, sourceTransferDetailId);
        // singletonMap 允许 null 值：无在途降级时行级效期回填自然跳过，Map.of 会抛 NPE
        result.setPlacementItems(toPlacementItemRespVos(placements,
                Collections.singletonMap(transitKey(sourceDetail.getId(), sourceDetail.getSkuPdId()), transit)));
        BigDecimal remaining = transitOrPlanAnchor(transit, sourceDetail);
        result.setRemainingQty(remaining);
        BigDecimal saved = placements.stream().map(WmsTransferInProductDetail::getTransferCount)
                .reduce(ZERO, BigDecimal::add);
        result.setSavedPlacementQty(saved);
        result.setPendingPlacementQty(remaining.subtract(saved).max(ZERO));
        result.setPlacementCompleteFlag(saved.compareTo(remaining) == 0);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 完整集合覆盖保存一个来源批次的目的仓落位草稿，不调用 WMS、不减少在途、不写库存流水
     *
     * @param inOrderId              调拨入库单id
     * @param sourceTransferDetailId 来源调拨出库货源明细 ID
     * @param saveReqVo              完整目标落位集合
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = WmsTransferInOrder.class, ids = "#inOrderId",
            cascadePeopleFields = {"create_by"}, currentPeopleFields = {})
    public BaseResult<WmsTransferInPlacementSaveRespVo> setWarehousePosition(Long inOrderId,
                                                                             Long sourceTransferDetailId,
                                                                             WmsTransferInPlacementSaveReqVo saveReqVo) {
        lockTransferIn(inOrderId);
        WmsTransferInOrder transferInOrder = getTransferInOrder(inOrderId);
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_ITEMS_CANNOT_BE_EDITED);
        }
        // 批次开关关闭时老前端行 id 即 skuPdId，按 SKU 维度覆盖保存落位
        if (!batchSwitchService.enabled()) {
            return saveSkuPlacement(transferInOrder, sourceTransferDetailId, saveReqVo);
        }
        WmsTransferOutOrder transferOutOrder = requireSourceDetail(inOrderId, transferInOrder,
                sourceTransferDetailId);
        WmsTransferOutProductDetail sourceDetail = transferOutProductDetailMapper.selectById(sourceTransferDetailId);
        ensureSourceLineKey(sourceDetail);
        bindLegacyPlacements(inOrderId, transferOutOrder.getOrderId());
        SecurityUserInfo user = SecurityUtil.getUser();
        List<WmsTransferInPlacementSaveItemReqVo> placementItems = saveReqVo.getPlacementItems() != null
                ? saveReqVo.getPlacementItems()
                : saveReqVo.getProductDetails() == null ? new ArrayList<>() : saveReqVo.getProductDetails();

        // 同一请求重复 positionId 直接报错，不在后端静默合并
        Set<Long> positionIds = new HashSet<>();
        for (WmsTransferInPlacementSaveItemReqVo item : placementItems) {
            Long positionId = Objects.requireNonNullElse(item.getPositionId(), 0L);
            item.setPositionId(positionId);
            if (!positionIds.add(positionId)) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_DUPLICATE);
            }
            if (item.getEffectiveQuantity() == null || item.getEffectiveQuantity().compareTo(ZERO) <= 0) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_QTY_EXCEEDED);
            }
        }

        // 一次查询 WMS 当前在途，校验落位合计不超过收货锚点（在途剩余量/计划调拨量）
        InTransitInventoryRespDto transit = queryTransitByDetail(user.getOrgId(), transferOutOrder,
                sourceDetail);
        // 在途缺失降级：未启用在途开关的组织（上线默认关闭）按计划调拨量锚点校验；启用开关缺在途维持阻断
        if (transit == null && !allowTransitAbsent()) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_TRANSIT_NOT_FOUND);
        }
        BigDecimal sum = placementItems.stream().map(WmsTransferInPlacementSaveItemReqVo::getEffectiveQuantity)
                .reduce(ZERO, BigDecimal::add);
        if (transit != null && transit.getRemainingQty() == null) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_QTY_EXCEEDED);
        }
        BigDecimal remainingQty = transitOrPlanAnchor(transit, sourceDetail);
        if (sum.compareTo(remainingQty) > 0) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_PLACEMENT_QTY_EXCEEDED);
        }
        // 仓位必须启用、属于目的仓库
        for (WmsTransferInPlacementSaveItemReqVo item : placementItems) {
            validatePosition(item.getPositionId(), transferOutOrder.getInWarehouseId());
        }

        // 覆盖保存：按 inOrderId + sourceLineKey 删除不再存在的旧行后批量新增
        transferInProductDetailMapper.deleteByInOrderIdAndSourceLineKey(inOrderId, sourceDetail.getLineKey());
        transferInProductDetailService.remove(new LambdaQueryWrapper<WmsTransferInProductDetail>()
                .eq(WmsTransferInProductDetail::getOrderId, inOrderId)
                .eq(WmsTransferInProductDetail::getSkuPdId, sourceDetail.getSkuPdId())
                .isNull(WmsTransferInProductDetail::getSourceTransferDetailId));
        Long sourceTransferProductId = querySourceTransferProductId(transferOutOrder.getOrderId(),
                sourceDetail.getPdId(), sourceDetail.getSkuPdId());
        List<WmsTransferInProductDetail> newDetails = new ArrayList<>();
        for (WmsTransferInPlacementSaveItemReqVo item : placementItems) {
            WmsTransferInProductDetail placement = new WmsTransferInProductDetail();
            placement.setId(IdWorker.getId());
            placement.setOrderId(inOrderId);
            placement.setSourceTransferProductId(sourceTransferProductId);
            placement.setSourceTransferDetailId(sourceTransferDetailId);
            placement.setSourceLineKey(sourceDetail.getLineKey());
            placement.setWarehouseId(transferOutOrder.getInWarehouseId());
            placement.setPositionId(item.getPositionId());
            placement.setPdId(sourceDetail.getPdId());
            placement.setProductName(sourceDetail.getProductName());
            placement.setSkuPdId(sourceDetail.getSkuPdId());
            placement.setTransferCount(item.getEffectiveQuantity());
            placement.setSourceSystemBatchNo(sourceDetail.getSystemBatchNo());
            placement.setSourceExternalBatchNo(sourceDetail.getExternalBatchNo());
            placement.setOrgId(user.getOrgId());
            newDetails.add(placement);
        }
        if (CollUtil.isNotEmpty(newDetails)) {
            transferInProductDetailService.saveBatch(newDetails);
        }

        List<WmsTransferInProductDetail> saved = transferInProductDetailMapper
                .getPlacementsBySourceDetail(inOrderId, sourceTransferDetailId);
        WmsTransferInPlacementSaveRespVo result = new WmsTransferInPlacementSaveRespVo();
        result.setInOrderId(inOrderId);
        result.setSourceTransferDetailId(sourceTransferDetailId);
        result.setSourceLineKey(sourceDetail.getLineKey());
        result.setRemainingQty(remainingQty);
        BigDecimal savedQty = saved.stream().map(WmsTransferInProductDetail::getTransferCount)
                .reduce(ZERO, BigDecimal::add);
        result.setSavedPlacementQty(savedQty);
        result.setPendingPlacementQty(remainingQty.subtract(savedQty).max(ZERO));
        result.setPlacementCompleteFlag(savedQty.compareTo(remainingQty) == 0);
        // singletonMap 允许 null 值：无在途降级时行级效期回填自然跳过，Map.of 会抛 NPE
        result.setPlacementItems(toPlacementItemRespVos(saved,
                Collections.singletonMap(transitKey(sourceDetail.getId(), sourceDetail.getSkuPdId()), transit)));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询老前端需要的落位数组，保留原接口响应结构：批次开关开启时按来源明细查询；
     * 关闭时老前端行 id 即 skuPdId，按 SKU 聚合全部来源批次的落位草稿。
     *
     * @param inOrderId              调拨入库单 ID
     * @param sourceTransferDetailId 来源货源明细 ID；批次开关关闭时为 SKU ID
     * @return 老落位数组
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<WmsTransferInProductDetail>> getLegacyWarehousePosition(
            Long inOrderId, Long sourceTransferDetailId) {
        WmsTransferInOrder transferInOrder = getTransferInOrder(inOrderId);
        // 批次开关关闭时按 SKU 维度返回按仓位聚合的落位数组
        if (!batchSwitchService.enabled()) {
            return BaseResult.ofSuccess(
                    querySkuPlacementEntities(inOrderId, sourceTransferDetailId, transferInOrder));
        }
        WmsTransferOutOrder transferOutOrder = requireSourceDetail(inOrderId, transferInOrder,
                sourceTransferDetailId);
        WmsTransferOutProductDetail sourceDetail = transferOutProductDetailMapper.selectById(sourceTransferDetailId);
        ensureSourceLineKey(sourceDetail);
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferInOrder.getOrderStatus())) {
            // 双锚并查在线提交（执行行=出库明细行 ID）与历史迁移（执行行=落位草稿行 ID）两种流水口径
            List<WmsTransferInProductDetail> placements = transferInProductDetailMapper
                    .queryPlacementsByInOrderId(inOrderId);
            List<WmsActualReceiptPositionRespVo> actuals = queryActualReceiptPositions(
                    transferInOrder.getOrgId(), transferInOrder, dualAnchorReceiptLines(placements))
                    .getOrDefault(sourceDetail.getId(), new ArrayList<>());
            validateActualReceipt(sourceDetail.getTransferCount(), actuals, transferInOrder);
            return BaseResult.ofSuccess(toActualPlacementEntities(inOrderId, transferOutOrder,
                    sourceDetail, actuals));
        }
        bindLegacyPlacements(inOrderId, transferOutOrder.getOrderId());
        List<WmsTransferInProductDetail> placements = transferInProductDetailMapper
                .getPlacementsBySourceDetail(inOrderId, sourceTransferDetailId);
        if (CollUtil.isEmpty(placements)) {
            // 历史落位没有来源明细 ID，沿用原来的入库单 + SKU 查询口径展示。
            placements = transferInProductDetailMapper.getInProductDetails(inOrderId, sourceDetail.getSkuPdId());
        }
        return BaseResult.ofSuccess(placements);
    }

    /**
     * 批次开关关闭时按 SKU 查询老前端落位数组：校验 SKU 归属后聚合该 SKU 全部来源批次的落位草稿。
     *
     * @param inOrderId       调拨入库单 ID
     * @param skuPdId         SKU ID
     * @param transferInOrder 调拨入库单
     * @return 按仓位聚合的落位展示行
     */
    private List<WmsTransferInProductDetail> querySkuPlacementEntities(Long inOrderId, Long skuPdId,
                                                                      WmsTransferInOrder transferInOrder) {
        WmsTransferOutOrder transferOutOrder = requireSourceSku(transferInOrder, skuPdId);
        bindLegacyPlacements(inOrderId, transferOutOrder.getOrderId());
        List<WmsTransferInProductDetail> placements = transferInProductDetailMapper
                .getInProductDetails(inOrderId, skuPdId);
        return mergeSkuPlacementEntities(placements);
    }

    /**
     * 将 SKU 维度落位草稿按仓位聚合为老前端展示行：先进先出拆分产生的同仓位多行合并为一行展示。
     *
     * @param placements 落位草稿明细
     * @return 按仓位聚合的展示行
     */
    private List<WmsTransferInProductDetail> mergeSkuPlacementEntities(List<WmsTransferInProductDetail> placements) {
        Map<Long, List<WmsTransferInProductDetail>> byPosition = placements.stream().collect(
                Collectors.groupingBy(item -> Objects.requireNonNullElse(item.getPositionId(), 0L),
                        LinkedHashMap::new, Collectors.toList()));
        List<WmsTransferInProductDetail> result = new ArrayList<>();
        for (Map.Entry<Long, List<WmsTransferInProductDetail>> entry : byPosition.entrySet()) {
            List<WmsTransferInProductDetail> group = entry.getValue();
            // 同仓位多行取首行承载展示字段，数量改为同仓位合计
            WmsTransferInProductDetail item = group.get(0);
            item.setTransferCount(group.stream().map(WmsTransferInProductDetail::getTransferCount)
                    .filter(Objects::nonNull).reduce(ZERO, BigDecimal::add));
            result.add(item);
        }
        return result;
    }

    /**
     * 将迁移前没有来源字段的落位绑定到唯一的同 SKU 货源行。
     *
     * @param placements   全部落位
     * @param sourceDetails 调拨出库来源行
     */
    private void bindLegacyPlacements(List<WmsTransferInProductDetail> placements,
                                      List<WmsTransferOutProductDetail> sourceDetails) {
        List<WmsTransferInProductDetail> legacyPlacements = placements.stream()
                .filter(item -> StrUtil.isBlank(item.getSourceLineKey()))
                .toList();
        if (legacyPlacements.isEmpty()) {
            return;
        }
        Map<Long, List<WmsTransferOutProductDetail>> sourcesBySku = sourceDetails.stream()
                .collect(Collectors.groupingBy(WmsTransferOutProductDetail::getSkuPdId));
        for (WmsTransferInProductDetail placement : legacyPlacements) {
            List<WmsTransferOutProductDetail> candidates = sourcesBySku
                    .getOrDefault(placement.getSkuPdId(), new ArrayList<>());
            if (candidates.size() != 1) {
                throw new ServiceException(WmsErrorCode.TRANSFER_IN_SOURCE_LINE_INVALID);
            }
            WmsTransferOutProductDetail source = candidates.get(0);
            placement.setSourceTransferDetailId(source.getId());
            placement.setSourceTransferProductId(querySourceTransferProductId(source.getOrderId(),
                    source.getPdId(), source.getSkuPdId()));
            placement.setSourceLineKey(ensureSourceLineKey(source));
            placement.setSourceSystemBatchNo(source.getSystemBatchNo());
            placement.setSourceExternalBatchNo(source.getExternalBatchNo());
        }
        transferInProductDetailService.updateBatchById(legacyPlacements);
    }

    private void bindLegacyPlacements(Long inOrderId, Long transferOutOrderId) {
        List<WmsTransferOutProductDetail> sourceDetails = transferOutProductDetailMapper.selectList(
                new LambdaQueryWrapper<WmsTransferOutProductDetail>()
                        .eq(WmsTransferOutProductDetail::getOrderId, transferOutOrderId));
        sourceDetails.forEach(this::ensureSourceLineKey);
        List<WmsTransferInProductDetail> placements = transferInProductDetailMapper
                .queryPlacementsByInOrderId(inOrderId);
        bindLegacyPlacements(placements, sourceDetails);
    }

    /**
     * 为历史调拨货源补充确定性的稳定键，新数据继续使用 WMS 返回键。
     *
     * @param sourceDetail 来源货源明细
     * @return 稳定键
     */
    private String ensureSourceLineKey(WmsTransferOutProductDetail sourceDetail) {
        if (sourceDetail == null) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_SOURCE_DETAIL_NOT_FOUND);
        }
        if (StrUtil.isNotBlank(sourceDetail.getLineKey())) {
            return sourceDetail.getLineKey();
        }
        String lineKey = "LEGACY-" + sourceDetail.getId();
        transferOutProductDetailMapper.update(null, new LambdaUpdateWrapper<WmsTransferOutProductDetail>()
                .set(WmsTransferOutProductDetail::getLineKey, lineKey)
                .eq(WmsTransferOutProductDetail::getId, sourceDetail.getId())
                .and(wrapper -> wrapper.isNull(WmsTransferOutProductDetail::getLineKey)
                        .or().eq(WmsTransferOutProductDetail::getLineKey, "")));
        sourceDetail.setLineKey(lineKey);
        return lineKey;
    }

    private void lockTransferIn(Long orderId) {
        if (!WmsTransferOrderOperateLockUtil.lock("in", orderId)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_LOCK);
        }
        WmsTransferOrderOperateLockUtil.unlockAfterTransaction("in", orderId);
    }

    /**
     * 校验来源明细属于本调拨入库单关联的调拨出库单
     *
     * @param inOrderId              调拨入库单 ID
     * @param transferInOrder        调拨入库单
     * @param sourceTransferDetailId 来源货源明细 ID
     * @return 关联调拨出库单
     */
    private WmsTransferOutOrder requireSourceDetail(Long inOrderId, WmsTransferInOrder transferInOrder,
                                                    Long sourceTransferDetailId) {
        if (sourceTransferDetailId == null || sourceTransferDetailId <= 0) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_SOURCE_DETAIL_NOT_FOUND);
        }
        WmsTransferOutOrder transferOutOrder = transferOutOrderMapper.selectById(transferInOrder.getSourceOrderId());
        if (Objects.isNull(transferOutOrder)) {
            throw new ServiceException(WmsErrorCode.TRANSFER_OUTBOUND_ORDER_DOES_NOT_EXIST);
        }
        WmsTransferOutProductDetail sourceDetail = transferOutProductDetailMapper.selectById(sourceTransferDetailId);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!Objects.equals(transferOutOrder.getOrgId(), user.getOrgId())
                || sourceDetail == null || !sourceDetail.getOrderId().equals(transferOutOrder.getOrderId())
                || !Objects.equals(sourceDetail.getOrgId(), user.getOrgId())) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_SOURCE_DETAIL_NOT_FOUND);
        }
        return transferOutOrder;
    }

    /**
     * 查询调拨出库产品行 ID（按出库单 + 产品 + SKU）
     *
     * @param outOrderId 调拨出库单 ID
     * @param pdId       产品 ID
     * @param skuPdId    SKU ID
     * @return 产品行 ID
     */
    private Long querySourceTransferProductId(Long outOrderId, Long pdId, Long skuPdId) {
        return transferOutProductMapper.selectList(new LambdaQueryWrapper<WmsTransferOutProduct>()
                        .eq(WmsTransferOutProduct::getOrderId, outOrderId)
                        .eq(WmsTransferOutProduct::getPdId, pdId)
                        .eq(WmsTransferOutProduct::getSkuPdId, skuPdId)
                        .last("limit 1"))
                .stream().findFirst().map(WmsTransferOutProduct::getId).orElse(null);
    }

    /**
     * 校验仓位存在、启用且属于目的仓库；positionId=0 表示未启用仓位管理，跳过
     *
     * @param positionId              仓位 ID
     * @param destinationWarehouseId  目的仓库 ID
     */
    private void validatePosition(Long positionId, Long destinationWarehouseId) {
        if (positionId == null || positionId == 0L) {
            return;
        }
        SysWarehousePosition position = warehousePositionService.getById(positionId);
        if (position == null || !Objects.equals(position.getWarehouseId(), destinationWarehouseId)
                || Objects.equals(EnableDisableEnum.DISABLE.getValue(), position.getStatus())) {
            throw new ServiceException(WmsErrorCode.TRANSFER_IN_POSITION_INVALID);
        }
    }

    /**
     * 按货源明细行查询唯一调拨在途
     *
     * @param orgId            组织 ID
     * @param transferOutOrder 调拨出库单
     * @param sourceDetail     货源明细行
     * @return 在途记录，不存在返回 null
     */
    private InTransitInventoryRespDto queryTransitByDetail(Long orgId, WmsTransferOutOrder transferOutOrder,
                                                                 WmsTransferOutProductDetail sourceDetail) {
        List<InTransitInventoryRespDto> transits = transferRemoteService.queryInTransit(buildInTransitQuery(
                orgId, transferOutOrder, List.of(sourceDetail.getId()), List.of(sourceDetail.getSkuPdId())));
        return transits.stream()
                .filter(t -> Objects.equals(t.getTransitBillLineId(), sourceDetail.getId())
                        && Objects.equals(t.getSkuPdId(), sourceDetail.getSkuPdId()))
                .findFirst().orElse(null);
    }

    /**
     * 组装调拨在途批量查询条件
     *
     * @param orgId            组织 ID
     * @param transferOutOrder 调拨出库单
     * @param detailIds        货源明细行 ID 集合
     * @param skuPdIds         SKU ID 集合
     * @return 在途批量查询条件
     */
    private InTransitInventoryBatchQueryReqDto buildInTransitQuery(Long orgId,
                                                                         WmsTransferOutOrder transferOutOrder,
                                                                         List<Long> detailIds,
                                                                         List<Long> skuPdIds) {
        TransitBillInfoDto transitBill = new TransitBillInfoDto();
        transitBill.setTransitBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        transitBill.setTransitBillId(transferOutOrder.getOrderId());
        transitBill.setTransitBillCode(transferOutOrder.getOrderCode());
        transitBill.setTransitBillCreatorId(transferOutOrder.getCreateBy());
        InTransitInventoryBatchQueryReqDto query = new InTransitInventoryBatchQueryReqDto();
        query.setOrgId(orgId);
        query.setTransitBills(List.of(transitBill));
        query.setTransitBillProductIds(detailIds);
        query.setInTransitInventoryTypes(List.of(3));
        query.setSkuPdIds(skuPdIds);
        return query;
    }

    private String transitKey(Long lineId, Long skuPdId) {
        return lineId + ":" + skuPdId;
    }

    /**
     * 稳定业务时间：与确认实收事件同取单据更新时间（提交事务内刷新），重复回调报文摘要一致；
     * 更新时间缺失属于数据完整性异常，直接拒绝登记并回滚提交事务。
     *
     * @param order 调拨入库单
     * @return 冻结的业务时间
     */
    private LocalDateTime effectiveAt(WmsTransferInOrder order) {
        Date updateTime = order.getUpdateTime();
        if (updateTime == null) {
            log.error("调拨入库单更新时间为空，拒绝登记确认实收 Saga，orderId={}", order.getOrderId());
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, order.getOrderCode());
        }
        return LocalDateTime.ofInstant(updateTime.toInstant(), ZoneId.systemDefault());
    }

    private Map<Long, List<WmsActualReceiptPositionRespVo>> queryActualReceiptPositions(
            Long orgId, WmsTransferInOrder transferInOrder,
            List<WmsActualReceiptProductLineReqVo> productLines) {
        // 实收锚点与提交报文的入库单据身份一致（调拨入库单自身），出库单身份已随 2026-09-17 流水单据归属修复废弃
        WmsActualReceiptPositionQueryReqVo command = WmsActualReceiptPositionQueryReqVo.ofInbound(
                orgId, BizSourceBillTypeEnum.TRANSFER_IN_ORDER.getValue(), transferInOrder.getOrderId(),
                transferInOrder.getOrderCode(), transferInOrder.getCreateBy(), productLines);
        return wmsActualReceiptPositionAssembler.queryNetPositions(command);
    }

    /**
     * 组装已完成调拨入库的实收查询行：每个来源明细行携带双锚并查。
     *
     * <p>实收流水执行行有两种口径：在线提交（确认实收报文 inboundBillPdId=出库货源明细行 ID，
     * TX-105 行键设计）与历史库存迁移（迁移报文行身份=调拨入库落位草稿行 ID）。两类锚点都以
     * 来源明细行 ID 作为归并键（productId），迁移锚通过 queryLineId 换用草稿行 ID 查询，WMS
     * 命中后仍归并回来源明细行；同一单据只有一种口径存在流水，双锚并查不会重复计量。</p>
     *
     * @param placements 调拨入库落位草稿行
     * @return 双锚实收查询行
     */
    private List<WmsActualReceiptProductLineReqVo> dualAnchorReceiptLines(
            List<WmsTransferInProductDetail> placements) {
        List<WmsActualReceiptProductLineReqVo> lines = new ArrayList<>();
        // 在线提交契约锚按来源明细行去重：同一来源行拆多个仓位草稿时只发一次，防止 WMS 逐条匹配重复发射
        Set<Long> onlineAnchoredDetails = new HashSet<>();
        for (WmsTransferInProductDetail placement : placements) {
            if (placement.getSourceTransferDetailId() == null) {
                // 历史草稿缺来源明细引用，只能按草稿行 ID 查询迁移锚流水，结果按草稿行自身归并
                lines.add(WmsActualReceiptProductLineReqVo.of(placement.getId(),
                        placement.getPdId(), placement.getSkuPdId()));
                continue;
            }
            Long sourceDetailId = placement.getSourceTransferDetailId();
            if (onlineAnchoredDetails.add(sourceDetailId)) {
                // 在线提交契约锚：流水执行行=出库货源明细行 ID
                lines.add(WmsActualReceiptProductLineReqVo.of(sourceDetailId,
                        placement.getPdId(), placement.getSkuPdId()));
            }
            // 历史迁移锚：流水执行行=落位草稿行 ID，查询行换锚、结果仍归并到来源明细行
            lines.add(WmsActualReceiptProductLineReqVo.of(sourceDetailId,
                    placement.getPdId(), placement.getSkuPdId(), placement.getId()));
        }
        return lines;
    }

    private void validateActualReceipt(BigDecimal expectedQuantity,
                                       List<WmsActualReceiptPositionRespVo> actuals,
                                       WmsTransferInOrder transferInOrder) {
        if (expectedQuantity != null && expectedQuantity.compareTo(ZERO) > 0 && CollUtil.isEmpty(actuals)) {
            throw new ServiceException(WmsErrorCode.WMS_ACTUAL_RECEIPT_MISSING, transferInOrder.getOrderCode());
        }
    }

    private BigDecimal sumActualQuantity(List<WmsActualReceiptPositionRespVo> actuals) {
        return actuals.stream().map(WmsActualReceiptPositionRespVo::getQuantity)
                .filter(Objects::nonNull).reduce(ZERO, BigDecimal::add);
    }

    private List<WmsTransferInPlacementItemRespVo> toActualPlacementItemRespVos(
            List<WmsActualReceiptPositionRespVo> actuals, Long destinationWarehouseId,
            String destinationWarehouseName) {
        List<WmsTransferInPlacementItemRespVo> result = new ArrayList<>();
        for (WmsActualReceiptPositionRespVo actual : actuals) {
            Long warehouseId = actualWarehouseId(actual, destinationWarehouseId);
            WmsTransferInPlacementItemRespVo item = new WmsTransferInPlacementItemRespVo();
            item.setWarehouseId(warehouseId);
            item.setWarehouseName(destinationWarehouseName);
            item.setPositionId(actual.getPositionId());
            item.setPositionCode(actual.getPositionCode());
            item.setWarehouseAreaId(actual.getWarehouseAreaId());
            item.setWarehouseAreaName(actual.getWarehouseAreaName());
            item.setWarehouseShelfId(actual.getWarehouseShelfId());
            item.setWarehouseShelfName(actual.getWarehouseShelfName());
            item.setQuantity(actual.getQuantity());
            // 实收行效期随 WMS 实际入库批次快照回显，与草稿行在途快照口径一致
            item.setSystemBatchNo(actual.getSystemBatchNo());
            item.setExternalBatchNo(actual.getExternalBatchNo());
            item.setProductionDate(actual.getProductionDate());
            item.setExpiryDate(actual.getExpiryDate());
            item.setPositionAvailableFlag(actual.getPositionId() == null || actual.getPositionId() == 0L
                    || actual.getPositionCode() != null);
            result.add(item);
        }
        return result;
    }

    private List<WmsTransferInProductDetail> toActualPlacementEntities(
            Long inOrderId, WmsTransferOutOrder transferOutOrder, WmsTransferOutProductDetail sourceDetail,
            List<WmsActualReceiptPositionRespVo> actuals) {
        Long sourceProductId = querySourceTransferProductId(transferOutOrder.getOrderId(),
                sourceDetail.getPdId(), sourceDetail.getSkuPdId());
        List<WmsTransferInProductDetail> result = new ArrayList<>();
        for (WmsActualReceiptPositionRespVo actual : actuals) {
            WmsTransferInProductDetail item = new WmsTransferInProductDetail();
            item.setOrderId(inOrderId);
            item.setSourceTransferProductId(sourceProductId);
            item.setSourceTransferDetailId(sourceDetail.getId());
            item.setSourceLineKey(sourceDetail.getLineKey());
            item.setWarehouseId(actualWarehouseId(actual, transferOutOrder.getInWarehouseId()));
            item.setPositionId(actual.getPositionId());
            item.setPositionCode(actual.getPositionCode());
            item.setWarehouseAreaId(actual.getWarehouseAreaId());
            item.setWarehouseShelfId(actual.getWarehouseShelfId());
            item.setPdId(sourceDetail.getPdId());
            item.setProductName(sourceDetail.getProductName());
            item.setSkuPdId(sourceDetail.getSkuPdId());
            item.setSourceSystemBatchNo(actual.getSystemBatchNo());
            item.setSourceExternalBatchNo(actual.getExternalBatchNo());
            item.setTransferCount(actual.getQuantity());
            item.setOrgId(sourceDetail.getOrgId());
            result.add(item);
        }
        return result;
    }

    private Long actualWarehouseId(WmsActualReceiptPositionRespVo actual, Long destinationWarehouseId) {
        Long warehouseId = actual.getWarehouseId() == null ? destinationWarehouseId : actual.getWarehouseId();
        if (!Objects.equals(warehouseId, destinationWarehouseId)) {
            throw new ServiceException(WmsErrorCode.WMS_ACTUAL_RECEIPT_WAREHOUSE_MISMATCH,
                    actual.getWarehouseId(), destinationWarehouseId);
        }
        return warehouseId;
    }

    /**
     * 落位实体转响应 VO：仓位存在性批量校验，批次快照只读回显，
     * 生产/失效日期按来源行在途外部批次效期快照回填（批次关闭场景不经过本方法，保持字段为空）
     *
     * @param placements   落位草稿
     * @param transitByKey 按行键（来源明细 ID + SKU ID）索引的在途记录
     * @return 落位响应列表
     */
    private List<WmsTransferInPlacementItemRespVo> toPlacementItemRespVos(
            List<WmsTransferInProductDetail> placements,
            Map<String, InTransitInventoryRespDto> transitByKey) {
        if (CollUtil.isEmpty(placements)) {
            return new ArrayList<>();
        }
        // 仓位存在性一次批量查询，避免循环内逐条访问数据库
        Set<Long> positionIds = placements.stream()
                .map(WmsTransferInProductDetail::getPositionId)
                .filter(id -> id != null && id != 0L).collect(Collectors.toSet());
        Set<Long> existingPositionIds = positionIds.isEmpty() ? new HashSet<>()
                : warehousePositionService.listByIds(positionIds).stream()
                        .map(SysWarehousePosition::getId).collect(Collectors.toSet());
        List<WmsTransferInPlacementItemRespVo> result = new ArrayList<>();
        for (WmsTransferInProductDetail placement : placements) {
            WmsTransferInPlacementItemRespVo vo = new WmsTransferInPlacementItemRespVo();
            vo.setPlacementId(placement.getId());
            vo.setWarehouseId(placement.getWarehouseId());
            vo.setPositionId(placement.getPositionId());
            vo.setPositionCode(placement.getPositionCode());
            vo.setWarehouseAreaId(placement.getWarehouseAreaId());
            vo.setWarehouseAreaName(placement.getWarehouseAreaName());
            vo.setWarehouseShelfId(placement.getWarehouseShelfId());
            vo.setWarehouseShelfName(placement.getWarehouseShelfName());
            vo.setQuantity(placement.getTransferCount());
            vo.setSystemBatchNo(placement.getSourceSystemBatchNo());
            vo.setExternalBatchNo(placement.getSourceExternalBatchNo());
            // 效期不落草稿，按来源行在途外部批次快照回填；无在途或来源未维护效期时保持为空
            InTransitInventoryRespDto transit = transitByKey.get(
                    transitKey(placement.getSourceTransferDetailId(), placement.getSkuPdId()));
            if (transit != null) {
                vo.setProductionDate(transit.getProductionDate());
                vo.setExpiryDate(transit.getExpiryDate());
            }
            vo.setPositionAvailableFlag(placement.getPositionId() == null || placement.getPositionId() == 0L
                    || existingPositionIds.contains(placement.getPositionId()));
            result.add(vo);
        }
        return result;
    }

}
