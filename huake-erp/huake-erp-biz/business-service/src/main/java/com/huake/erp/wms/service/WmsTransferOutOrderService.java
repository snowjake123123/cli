package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.req.PdReqVo;
import com.huake.erp.product.vo.resp.ProductSkuListResp;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaExecutor;
import com.huake.erp.saga.SagaRegisterCommand;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaTransactionSupport;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaInstanceStatusEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.SysWarehouseI18nConvertService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.api.dto.AllocationCancelItemDto;
import com.huake.erp.wms.api.dto.AllocationCancelReqDto;
import com.huake.erp.wms.api.dto.AllocationCandidateReqDto;
import com.huake.erp.wms.api.dto.AllocationCandidateRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.CostContextDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateItemDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateReqDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.api.dto.PickConfirmItemDto;
import com.huake.erp.wms.api.dto.PickConfirmReqDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckItemDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckItemRespDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckReqDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckRespDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.ReservationReleaseItemDto;
import com.huake.erp.wms.api.dto.ReservationReleaseReqDto;
import com.huake.erp.wms.api.dto.ReserveAndDetailAllocateItemDto;
import com.huake.erp.wms.api.dto.ReserveAndDetailAllocateReqDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmItemDto;
import com.huake.erp.wms.api.dto.ShipmentConfirmReqDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.dao.WmsTransferOutOrderMapper;
import com.huake.erp.wms.dao.WmsTransferOutProductMapper;
import com.huake.erp.wms.entity.WmsTransferOutOrder;
import com.huake.erp.wms.entity.WmsTransferOutProduct;
import com.huake.erp.wms.entity.WmsTransferOutProductDetail;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import com.huake.erp.wms.util.WmsTransferOrderOperateLockUtil;
import com.huake.erp.wms.vo.req.WmsTransferOutOrderVo;
import com.huake.erp.wms.vo.req.WmsTransferOutProductDetailVo;
import com.huake.erp.wms.vo.req.WmsTransferOutWarehouseQueryReqVo;
import com.huake.erp.wms.vo.req.WmsTransferOutWarehouseSaveItemReqVo;
import com.huake.erp.wms.vo.req.WmsTransferOutWarehouseSaveReqVo;
import com.huake.erp.wms.vo.resp.WmsTransferOutInvPosVo;
import com.huake.erp.wms.vo.resp.WmsTransferOutOrderDetailVo;
import com.huake.erp.wms.vo.resp.WmsTransferOutProductVo;
import com.huake.erp.wms.vo.resp.WmsTransferOutWarehouseDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferOutWarehouseRespVo;
import com.huake.erp.wms.vo.search.WmsTransferOrderSearchVo;
import com.huake.erp.wms.vo.search.WmsTransferOutInvPdReq;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 库存调拨出库单(WmsTransferOutOrder)表服务实现类
 *
 * @author sunxk
 * @since 2023-05-24
 */
@Slf4j
@Service
public class WmsTransferOutOrderService extends ServiceImpl<WmsTransferOutOrderMapper, WmsTransferOutOrder> {

    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsTransferOutProductService transferOutProductService;
    @Resource
    private WmsTransferOutProductDetailService transferOutProductDetailService;
    @Resource
    private WmsTransferInOrderService transferInOrderService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private WmsTransferOutOrderMapper transferOutOrderMapper;
    @Resource
    private WmsTransferOutProductMapper transferOutProductMapper;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysWarehouseI18nConvertService sysWarehouseI18nConvertService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;
    @Resource
    private WmsTakeStockBillService takeStockBillService;
    /** 是否启用在途库存参数 key */
    private static final String TRANSIT_SWITCH_KEY = "IS_ENABLED_IN_TRANSIT_INVENTORY";

    /** 调拨取消分配、释放占用统一原因码 */
    private static final int TRANSFER_RELEASE_REASON = 1;
    private static final int INVENTORY_STOCK_UP_TYPE = 0;

    /**
     * 通过ID查询单条数据
     *
     * @param orderId 库存调拨出库单id
     * @return 实例对象
     */
    public BaseResult<WmsTransferOutOrderDetailVo> queryOutOrderDetail(Long orderId) {
        WmsTransferOutOrderDetailVo transferOutOrderDetailVo = new WmsTransferOutOrderDetailVo();
        WmsTransferOutOrder transferOutOrder = getTransferOutOrder(orderId);
        sysWarehouseI18nConvertService.convertWarehouseI18nName(Collections.singletonList(transferOutOrder), WmsTransferOutOrder::getOutWarehouseId, WmsTransferOutOrder::setOutWarehouseName);
        sysWarehouseI18nConvertService.convertWarehouseI18nName(Collections.singletonList(transferOutOrder), WmsTransferOutOrder::getInWarehouseId, WmsTransferOutOrder::setInWarehouseName);
        transferOutOrderDetailVo.setBase(transferOutOrder);
        List<WmsTransferOutProductVo> records = transferOutProductMapper.getTransferOutOrderPrdPage(orderId);
        if (CollUtil.isNotEmpty(records)) {
            pdhandle(transferOutOrder, records);
        }
        transferOutOrderDetailVo.setProducts(records);
        return BaseResult.ofSuccess(transferOutOrderDetailVo);
    }

    /**
     * 详情产品行后置处理：补充调拨仓库名称、可用库存与实际调拨数量。
     * 可用库存与新增选择界面、提交校验同口径：调出仓库公共池可分配量（专采与已占用库存不可调拨；
     * 包含过期批次——调拨出库可出过期库存）；
     * 批次管理关闭时，仓位查看明细按仓位聚合，不对外展示批次字段。
     *
     * @param transferOutOrder 库存调拨出库单
     * @param records          产品行数据
     */
    private void pdhandle(WmsTransferOutOrder transferOutOrder, List<WmsTransferOutProductVo> records) {
        SecurityUserInfo user = SecurityUtil.getUser();
        SysWarehouse warehouse = requireActiveWarehouse(transferOutOrder.getOutWarehouseId());
        boolean batchManagementEnabled = batchSwitchService.enabled();
        for (WmsTransferOutProductVo productVo : records) {
            // 设置调拨仓库名称
            productVo.setOutWarehouseName(transferOutOrder.getOutWarehouseName());
            // availableCount 与选择界面（invAvlPd）、提交校验（E44442）同口径：公共池可分配量，
            // 专采与已占用库存不计入；候选查询按单 SKU 契约，详情产品行数量有限，逐行查询
            BigDecimal avlCount = queryCandidates(user.getOrgId(), null, productVo.getSkuPdId(), warehouse).stream()
                    .map(AllocationCandidateRespDto::getAllocatableQty)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            productVo.setAvailableCount(avlCount);
            List<WmsTransferOutProductDetail> details = productVo.getDetails();
            if (CollUtil.isNotEmpty(details)) {
                BigDecimal realTransferCount = details.stream()
                        .map(WmsTransferOutProductDetail::getTransferCount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                productVo.setRealTransferCount(realTransferCount);
                // 批次管理关闭时按仓位聚合明细，系统批次、外部批次置空
                if (!batchManagementEnabled) {
                    productVo.setDetails(aggregateDetailsByPositionWhenBatchDisabled(details));
                }
            } else {
                productVo.setRealTransferCount(BigDecimal.ZERO);
            }
        }
    }

    /**
     * 批次管理关闭时按仓位聚合调拨出库明细。
     *
     * <p>单据可能在批次开关开启时保存了批次明细，开关关闭后仓位查看不再区分批次：
     * 同仓位数量累加，系统批次、系统批次类型、外部批次统一置空。</p>
     *
     * @param details 单个产品已保存的明细
     * @return 按仓位聚合后的明细
     */
    private List<WmsTransferOutProductDetail> aggregateDetailsByPositionWhenBatchDisabled(
            List<WmsTransferOutProductDetail> details) {
        Map<Long, WmsTransferOutProductDetail> rowsByPosition = new LinkedHashMap<>();
        for (WmsTransferOutProductDetail detail : details) {
            Long positionId = Objects.requireNonNullElse(detail.getPositionId(), 0L);
            WmsTransferOutProductDetail current = rowsByPosition.get(positionId);
            if (current == null) {
                detail.setPositionId(positionId);
                detail.setSystemBatchNo(null);
                detail.setSystemBatchType(null);
                detail.setExternalBatchNo(null);
                rowsByPosition.put(positionId, detail);
                continue;
            }
            current.setTransferCount(Objects.requireNonNullElse(current.getTransferCount(), BigDecimal.ZERO)
                    .add(Objects.requireNonNullElse(detail.getTransferCount(), BigDecimal.ZERO)));
        }
        return new ArrayList<>(rowsByPosition.values());
    }


    /**
     * 获取库存调拨出库单
     *
     * @param orderId 库存调拨出库单id
     * @return #{@link WmsTransferOutOrder}
     */
    public WmsTransferOutOrder getTransferOutOrder(Long orderId) {
        WmsTransferOutOrder transferOutOrder = transferOutOrderMapper.queryById(orderId);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(transferOutOrder) || !Objects.equals(transferOutOrder.getOrgId(), user.getOrgId())) {
            log.error("WmsTransferOutOrder not exists! orderId = {}", orderId);
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        return transferOutOrder;
    }

    /**
     * 查询调拨出库 SKU 的全部可选货源。
     *
     * <p>仓位管理关闭时统一返回仓位 0；批次管理关闭时按仓位汇总。</p>
     *
     * @param req 查询条件
     * @return 实例对象
     */
    public Page<WmsTransferOutProductVo> pageInvAvlPd(WmsTransferOutInvPdReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        SysWarehouse warehouse = requireActiveWarehouse(req.getWarehouseId());
        List<AllocationCandidateRespDto> candidates = queryCandidates(user.getOrgId(), null, null, warehouse);
        // SKU 筛选仍按可分配量 > 0（无货可调的 SKU 不进选择列表），展示值与单据详情同口径：
        // 按候选可分配量汇总（最大可使用量，已扣除过期与分配、拣货等占用）
        Map<Long, BigDecimal> availableBySku = candidates.stream()
                .filter(candidate -> candidate.getAllocatableQty() != null
                        && candidate.getAllocatableQty().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.groupingBy(AllocationCandidateRespDto::getSkuPdId,
                        Collectors.mapping(AllocationCandidateRespDto::getAllocatableQty,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
        // 产品ID集合
        Set<Long> skuPdIds = availableBySku.keySet();
        if (CollUtil.isEmpty(skuPdIds)) {
            return new Page<>(req.getPageNum(), req.getPageSize());
        }
        // 查询业务需要的数据，pdIdList作为其中一个查询条件
        PdReqVo pdReqVo = BeanUtil.copyProperties(req, PdReqVo.class);
        pdReqVo.setOrgId(user.getOrgId());
        pdReqVo.setSkuPdIds(skuPdIds);
        pdReqVo.setKeyword(req.getKeyword());
        Page<ProductSkuListResp> pdPage = pdInfoSpuService.findSkuPds(pdReqVo, true);

        Page<WmsTransferOutProductVo> page = new Page<>();
        BeanUtil.copyProperties(pdPage, page, "records");

        List<WmsTransferOutProductVo> list = new ArrayList<>();
        for (ProductSkuListResp pd : pdPage.getRecords()) {
            BigDecimal availableCount = availableBySku.get(pd.getSkuPdId());
            if (availableCount == null) {
                throw new ServiceException(WmsErrorCode.E44439, pd.getPdCnName(), pd.getSkuPdCode());
            }
            WmsTransferOutProductVo v = BeanUtil.copyProperties(pd, WmsTransferOutProductVo.class);
            v.setPdId(pd.getPdId());
            v.setSkuPdId(pd.getSkuPdId());
            v.setAvailableCount(availableCount);
            list.add(v);
        }
        page.setRecords(list);
        return page;
    }

    /**
     * 分页查询库存调拨出库单的库存产品- 查询仓库的所有产品
     * 可用数量>0的在售产品（包括下架产品）
     *
     * @param req 查询条件
     * @return 实例对象
     */
    public List<WmsTransferOutInvPosVo> pageInvAvlPos(WmsTransferOutInvPdReq req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        SysWarehouse warehouse = requireActiveWarehouse(req.getWarehouseId());
        List<AllocationCandidateRespDto> candidates = queryCandidates(
                user.getOrgId(), req.getPdId(), req.getSkuPdId(), warehouse);
        return aggregateCandidatesByPosition(candidates, isPositionManagementEnabled(warehouse),
                batchSwitchService.enabled());
    }

    /**
     * 分页查询库存调拨出库单产品详情
     *
     * @param orderId 库存调拨出库单id
     * @return 实例对象
     */
    public BaseResult<Page<WmsTransferOutProductVo>> queryOutOrderPrdDetail(Long orderId, PageVO pageVo) {
        WmsTransferOutOrder transferOutOrder = getTransferOutOrder(orderId);
        Page<WmsTransferOutProduct> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        Page<WmsTransferOutProductVo> orderPrdPage = transferOutProductMapper.getTransferOutOrderPrdPage(page, orderId);
        List<WmsTransferOutProductVo> records = orderPrdPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(orderPrdPage);
        }
        pdhandle(transferOutOrder, records);
        return BaseResult.ofSuccess(orderPrdPage);
    }


    /**
     * 分页查询库存调拨出库单
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<WmsTransferOutOrder>> getTransferOutOrderPage(WmsTransferOrderSearchVo searchVo) {
        searchVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (searchVo.getEndTime() != null) {
            searchVo.setEndTime(DateUtil.offsetDay(searchVo.getEndTime(), 1));
        }
        Page<WmsTransferOutOrder> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        Page<WmsTransferOutOrder> pageResult = transferOutOrderMapper.getPage(page, searchVo);
        sysWarehouseI18nConvertService.convertWarehouseI18nName(pageResult.getRecords(), WmsTransferOutOrder::getInWarehouseId, WmsTransferOutOrder::setInWarehouseName);
        sysWarehouseI18nConvertService.convertWarehouseI18nName(pageResult.getRecords(), WmsTransferOutOrder::getOutWarehouseId, WmsTransferOutOrder::setOutWarehouseName);
        return BaseResult.ofSuccess(pageResult);
    }

    /**
     * 修改数据
     *
     * @param orderId    库存调拨出库单id
     * @param outOrderVo 库存调拨出库单编辑入参
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = WmsTransferOutOrder.class, ids = "#orderId",
            cascadePeopleFields = {"create_by"}, currentPeopleFields = {})
    public BaseResult<Object> edit(Long orderId, WmsTransferOutOrderVo outOrderVo) {
        return edit(orderId, outOrderVo, false);
    }

    /**
     * 编辑库存调拨出库单（保存与提交共用）。
     *
     * @param orderId          库存调拨出库单id
     * @param outOrderVo       库存调拨出库单编辑入参
     * @param validateInventory 是否校验仓位库存并拆分批次；保存草稿传 false，提交传 true
     * @return 实例对象
     */
    private BaseResult<Object> edit(Long orderId, WmsTransferOutOrderVo outOrderVo, boolean validateInventory) {
        lockTransferOut(orderId);
        WmsTransferOutOrder transferOutOrder = getTransferOutOrder(orderId);
        guardTransferOutState(transferOutOrder);
        // 已完成的库存调拨出库单不能编辑
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferOutOrder.getOrderStatus())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_INVENTORY_TRANSFER_OUTBOUND_ORDER_CANNOT_BE_EDITED);
        }
        CopyOptions copyOptions = new CopyOptions();
        copyOptions.ignoreNullValue();
        Integer originalApprovalStatus = transferOutOrder.getApprovalStatus();
        Integer originalOrderStatus = transferOutOrder.getOrderStatus();
        Long originalOrgId = transferOutOrder.getOrgId();
        Long originalTenantId = transferOutOrder.getTenantId();
        BeanUtil.copyProperties(outOrderVo, transferOutOrder, copyOptions);
        // 前端沿用老实体字段入参，但单据身份、组织和状态只能由后端流转。
        transferOutOrder.setOrderId(orderId);
        transferOutOrder.setOrderStatus(originalOrderStatus);
        transferOutOrder.setApprovalStatus(originalApprovalStatus);
        transferOutOrder.setOrgId(originalOrgId);
        transferOutOrder.setTenantId(originalTenantId);
        // 同仓调拨仅限开启仓位管理的仓库（仓位间调拨），编辑后仓库以合并结果为准，按出库仓仓位管理开关前置拦截
        if (JHLongUtil.isNotNullOrZero(transferOutOrder.getInWarehouseId())
                && Objects.equals(transferOutOrder.getOutWarehouseId(), transferOutOrder.getInWarehouseId())) {
            SysWarehouse editOutWarehouse = warehouseService.getById(transferOutOrder.getOutWarehouseId());
            if (editOutWarehouse == null || !isPositionManagementEnabled(editOutWarehouse)) {
                throw new ServiceException(WmsErrorCode.TRANSFER_OUT_SAME_WAREHOUSE);
            }
        }
        // 审核驳回状态下 流程状态改为未提交
        if (Objects.equals(originalApprovalStatus, PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(orderId);
        }
        transferOutOrderMapper.updateById(transferOutOrder);
        // 修改库存调拨出库单产品信息
        transferOutOrderPrdManage(orderId, outOrderVo, validateInventory);
        return BaseResult.ofSuccess(orderId);
    }

    /**
     * 在编辑前以旧状态条件占位更新，阻止晚到请求覆盖已经流转的单据。
     *
     * @param order 单据当前快照
     */
    private void guardTransferOutState(WmsTransferOutOrder order) {
        LambdaUpdateWrapper<WmsTransferOutOrder> wrapper = new LambdaUpdateWrapper<WmsTransferOutOrder>()
                .set(WmsTransferOutOrder::getOrderStatus, order.getOrderStatus())
                .eq(WmsTransferOutOrder::getOrderId, order.getOrderId())
                .eq(WmsTransferOutOrder::getOrderStatus, order.getOrderStatus());
        if (order.getApprovalStatus() == null) {
            wrapper.isNull(WmsTransferOutOrder::getApprovalStatus);
        } else {
            wrapper.eq(WmsTransferOutOrder::getApprovalStatus, order.getApprovalStatus());
        }
        if (!update(wrapper)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
    }


    private void transferOutOrderPrdManage(Long orderId, WmsTransferOutOrderVo transferOutOrderVo,
                                           boolean validateInventory) {
        // 库存调拨出库单产品参数校验
        List<WmsTransferOutProduct> products = transferOutOrderVo.getProducts();
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(
                    WmsErrorCode.PLEASE_SELECT_THE_PRODUCT_INFORMATION_OF_THE_INVENTORY_TRANSFER_OUTBOUND_ORDER);
        }
        log.info("Start to update the product information of the incoming order,orderId:{}", orderId);
        List<Long> upIds = new ArrayList<>();
        // 本次新增行生成的 id 集合：新增行赋 id 后不能混入“待更新行”的归属校验，否则新单保存会误报无效数据
        List<Long> insertIds = new ArrayList<>();
        List<WmsTransferOutProduct> oldDatas = transferOutProductService.queryOutProductByOutOrderId(orderId);
        List<Long> oldIds = oldDatas.stream().map(WmsTransferOutProduct::getId).toList();
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isNotEmpty(products)) {
            List<WmsTransferOutProduct> insertDatas = products.stream().filter(d -> Objects.isNull(d.getId())
                            || Objects.equals(d.getId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                insertDatas.forEach(p -> {
                    p.setOrderId(orderId);
                    p.setId(IdWorker.getId());
                    p.setOrgId(user.getOrgId());
                    p.setTenantId(user.getTenantId());
                    insertIds.add(p.getId());
                });
                transferOutProductService.saveBatch(insertDatas);
            }
            List<WmsTransferOutProduct> updateDatas = products.stream().filter(d -> Objects.nonNull(d.getId())
                            && !Objects.equals(d.getId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(updateDatas)) {
                // 仅校验“非本次新增”的待更新行，防止新单保存时新增行被误判为越权行
                if (updateDatas.stream()
                        .filter(product -> !insertIds.contains(product.getId()))
                        .anyMatch(product -> !oldIds.contains(product.getId()))) {
                    // 收集不属于本单的产品行 id，保留原 anyMatch 短路判定后补充定位信息
                    List<Long> orphanIds = updateDatas.stream()
                            .filter(product -> !insertIds.contains(product.getId()))
                            .map(WmsTransferOutProduct::getId)
                            .filter(id -> !oldIds.contains(id))
                            .toList();
                    throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, orderId, orphanIds);
                }
                updateDatas.forEach(product -> {
                    product.setOrderId(orderId);
                    product.setOrgId(user.getOrgId());
                    product.setTenantId(user.getTenantId());
                });
                transferOutProductService.updateBatchById(updateDatas);
                upIds = updateDatas.stream().map(WmsTransferOutProduct::getId).toList();
            }
        }
        Collection<Long> delIds = CollUtil.subtract(oldIds, upIds);
        if (CollUtil.isNotEmpty(delIds)) {
            transferOutProductService.removeByIds(delIds);
        }
        updateFreightSpaces(products.stream().filter(p -> CollUtil.isNotEmpty(p.getDetails())).toList(),
                orderId, validateInventory);
    }

    /**
     * 新增库存调拨出库单
     *
     * @param outOrderVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(WmsTransferOutOrderVo outOrderVo) {
        return insert(outOrderVo, false);
    }

    /**
     * 新增库存调拨出库单（保存与提交共用）。
     *
     * @param outOrderVo       实例对象
     * @param validateInventory 是否校验仓位库存并拆分批次；保存草稿传 false，提交传 true
     * @return 实例对象
     */
    private BaseResult<Object> insert(WmsTransferOutOrderVo outOrderVo, boolean validateInventory) {
        if (CollUtil.isEmpty(outOrderVo.getProducts())) {
            return BaseResult.ofFail(WmsErrorCode.PLEASE_SELECT_THE_PRODUCT_INFORMATION_OF_THE_INVENTORY_TRANSFER_OUTBOUND_ORDER);
        }
        Long outWarehouseId = outOrderVo.getOutWarehouseId();
        SysWarehouse warehouse = warehouseService.getById(outWarehouseId);
        if (Objects.isNull(warehouse) || Objects.equals(NormalDeleteEnum.DELETED.getKey(), warehouse.getDeleteFlag())
                || Objects.equals(EnableDisableEnum.DISABLE.getValue(), warehouse.getWarehouseStatus())) {
            throw new ServiceException(WmsErrorCode.E44467);
        }
        // 同仓调拨仅限开启仓位管理的仓库（仓位间调拨），未开启仓位管理的仓库同仓调拨无意义，前置拦截
        if (JHLongUtil.isNotNullOrZero(outWarehouseId)
                && Objects.equals(outWarehouseId, outOrderVo.getInWarehouseId())
                && !isPositionManagementEnabled(warehouse)) {
            throw new ServiceException(WmsErrorCode.TRANSFER_OUT_SAME_WAREHOUSE);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        outOrderVo.setOrgId(user.getOrgId());
        long orderId = IdWorker.getId();
        outOrderVo.setOrderId(orderId);
        outOrderVo.setOrderCode(codeRuleBillService.getCodeAndValidRepeat(
                new GeneratorCodeParamVo(SysRuleBillCodeEnum.TRANSFER_OUT_ORDER,
                        BizSourceBillTypeEnum.TRANSFER_OUT_ORDER, outOrderVo.getOrderId(),
                        outOrderVo.getOrderCode(), user.getOrgId(), user.getTenantId())));
        outOrderVo.setCreateName(user.getRealName());
        outOrderVo.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        outOrderVo.setApprovalStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        outOrderVo.setOrderDate(new Date());
        transferOutOrderMapper.insert(outOrderVo);

        // 保存库存调拨出库单新增的产品信息
        transferOutOrderPrdManage(orderId, outOrderVo, validateInventory);
        // 生成订单追踪记录
        orderTraceService.insert(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER, orderId,
                outOrderVo.getOrderCode(), null);
        return BaseResult.ofSuccess(outOrderVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateFreightSpaces(List<WmsTransferOutProduct> products, Long orderId, boolean validateInventory) {
        log.info("Start to update the freight space information of the incoming order,orderId:{}", products);
        WmsTransferOutOrder transferOutOrder = getTransferOutOrder(orderId);
        transferOutProductDetailService.remove(new LambdaQueryWrapper<WmsTransferOutProductDetail>()
                .eq(WmsTransferOutProductDetail::getOrderId, orderId));
        if (CollUtil.isEmpty(products)) {
            return;
        }
        Long tenantId = SecurityUtil.getUser().getTenantId();
        Long orgId = SecurityUtil.getUser().getOrgId();
        products.forEach(p -> {
            List<WmsTransferOutProductDetail> details = p.getDetails();
            if (CollUtil.isEmpty(details)) {
                throw new ServiceException(WmsErrorCode.E44468, p.getProductName());
            }
            details = validPrdInventory(transferOutOrder, p, details, validateInventory);
            for (WmsTransferOutProductDetail fs : details) {
                fs.setId(IdWorker.getId());
                fs.setOrderId(orderId);
                fs.setOrgId(orgId);
                fs.setTenantId(tenantId);
                if (!fs.getSkuPdId().equals(p.getSkuPdId())) {
                    throw new ServiceException(WmsErrorCode.E44469);
                }
            }
            p.setDetails(details);
        });
        // 过滤掉空列表，转为一维列表
        List<WmsTransferOutProductDetail> details = products.stream()
                .filter(p -> CollUtil.isNotEmpty(p.getDetails()))
                .flatMap(p -> p.getDetails().stream())
                .toList();
        // 如果 details 不为空，则批量插入
        if (CollUtil.isNotEmpty(details)) {
            transferOutProductDetailService.saveBatch(details);
        }
    }

    @SuppressWarnings("deprecation")
    private List<AllocationCandidateRespDto> queryCandidates(Long orgId, Long pdId, Long skuPdId,
                                                                    SysWarehouse warehouse) {
        AllocationCandidateReqDto request = new AllocationCandidateReqDto();
        request.setOrgId(orgId);
        request.setPdId(pdId);
        request.setSkuPdId(skuPdId);
        request.setWarehouseType(warehouse.getWarehouseType());
        request.setWarehouseIds(Collections.singletonList(warehouse.getWarehouseId()));
        // 调拨出库包含过期库存：过期批次可选可出，不受禁止过期库存参数拦截（WMS 侧按标志统一裁定查询口径）
        request.setIncludeExpiredInventory(true);
        return wmsInvRemoteQueryService.allocationCandidate(request);
    }

    private List<WmsTransferOutInvPosVo> aggregateCandidatesByPosition(
            List<AllocationCandidateRespDto> candidates, boolean positionManagementEnabled,
            boolean batchManagementEnabled) {
        return aggregateCandidatesByPosition(candidates, positionManagementEnabled,
                batchManagementEnabled, null, false);
    }

    private List<WmsTransferOutInvPosVo> aggregateCandidatesByPosition(
            List<AllocationCandidateRespDto> candidates, boolean positionManagementEnabled,
            boolean batchManagementEnabled, LocalDate submittedDate, boolean submitted) {
        Map<String, WmsTransferOutInvPosVo> grouped = new LinkedHashMap<>();
        for (AllocationCandidateRespDto candidate : candidates) {
            if (candidate.getAllocatableQty() == null
                    || candidate.getAllocatableQty().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            Long positionId = positionManagementEnabled ? candidate.getPositionId() : 0L;
            String key = batchManagementEnabled
                    ? allocationKey(candidate.getPdId(), candidate.getSkuPdId(), null, positionId,
                            Objects.toString(candidate.getSystemBatchNo(), ""),
                            Objects.toString(candidate.getExternalBatchNo(), ""))
                    : allocationKey(candidate.getPdId(), candidate.getSkuPdId(), null, positionId, null, null);
            WmsTransferOutInvPosVo target = grouped.computeIfAbsent(key, ignored -> {
                WmsTransferOutInvPosVo row = new WmsTransferOutInvPosVo();
                row.setPdId(candidate.getPdId());
                row.setSkuPdId(candidate.getSkuPdId());
                row.setPositionId(positionId);
                row.setPositionCode(positionManagementEnabled ? candidate.getPositionCode() : null);
                row.setPositionName(positionManagementEnabled ? candidate.getPositionName() : null);
                if (batchManagementEnabled) {
                    row.setSystemBatchNo(candidate.getSystemBatchNo());
                    row.setSystemBatchType(candidate.getSystemBatchType());
                    row.setExternalBatchNo(candidate.getExternalBatchNo());
                    row.setProductionDate(candidate.getProductionDate());
                    row.setExpiryDate(candidate.getExpiryDate());
                    row.setRemainingDays(WmsAllocatedPositionUtil.resolveRemainingDays(
                            candidate.getExpiryDate(), candidate.getRemainingDays(), submittedDate, submitted));
                    // 已提交单据效期状态与剩余天数同基准日重判，未提交保持实时判定
                    Integer frozenStatus = WmsAllocatedPositionUtil.resolveExpiryStatus(
                            candidate.getExpiryDate(), submittedDate, submitted);
                    row.setExpiryStatus(frozenStatus != null ? frozenStatus : candidate.getExpiryStatus());
                }
                row.setAvlCount(BigDecimal.ZERO);
                return row;
            });
            // avlCount 展示口径为可用库存（候选可分配量汇总，最大可使用量），前端列头配「包含占用库存」问号提示
            target.setAvlCount(target.getAvlCount().add(candidate.getAllocatableQty()));
        }
        return new ArrayList<>(grouped.values());
    }

    /**
     * 查询调拨出库单产品的批次候选及已保存明细。
     *
     * @param req 查询入参
     * @return 弹窗数据
     */
    public BaseResult<WmsTransferOutWarehouseRespVo> queryWarehouseDetail(WmsTransferOutWarehouseQueryReqVo req) {
        WmsTransferOutOrder order = getTransferOutOrder(req.getOrderId());
        WmsTransferOutProduct product = requireTransferOutProduct(req.getOrderId(), req.getProductId());
        SysWarehouse warehouse = requireActiveWarehouse(order.getOutWarehouseId());
        boolean positionManagementEnabled = isPositionManagementEnabled(warehouse);
        boolean batchManagementEnabled = batchSwitchService.enabled();
        List<AllocationCandidateRespDto> candidates = queryCandidates(SecurityUtil.getUser().getOrgId(),
                product.getPdId(), product.getSkuPdId(), warehouse);
        List<WmsTransferOutProductDetail> savedDetails =
                transferOutProductDetailService.getOutProductDetails(req.getOrderId(), product.getSkuPdId());
        WmsTransferOutWarehouseRespVo response = new WmsTransferOutWarehouseRespVo();
        response.setProductName(product.getProductName());
        response.setPlannedTransferQty(product.getPlanTransferCount());
        BigDecimal transferred = queryTransferredOutQty(order, product, savedDetails);
        response.setTransferredOutQty(transferred);
        response.setRemainingTransferQty(Objects.requireNonNullElse(product.getPlanTransferCount(), BigDecimal.ZERO)
                .subtract(transferred).max(BigDecimal.ZERO));
        response.setPositionManagementEnabled(positionManagementEnabled);
        // 已提交单据按提交时点冻结剩余有效天数：调拨出库单无提交时间字段，以更新时间作为提交时点近似
        LocalDate submittedDate = WmsAllocatedPositionUtil.toBaseDate(order.getUpdateTime());
        boolean submitted = PcsFlowStateEnum.pendingAfter(order.getApprovalStatus());
        response.setCandidateDetails(aggregateCandidatesByPosition(
                candidates, positionManagementEnabled, batchManagementEnabled, submittedDate, submitted));
        response.setSavedDetails(toWarehouseDetailResp(
                savedDetails, candidates, positionManagementEnabled, batchManagementEnabled,
                submittedDate, submitted));
        return BaseResult.ofSuccess(response);
    }

    /**
     * 覆盖保存调拨出库单产品的精确仓位批次明细。
     *
     * @param req 保存入参
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> saveWarehouseDetail(WmsTransferOutWarehouseSaveReqVo req) {
        lockTransferOut(req.getOrderId());
        WmsTransferOutOrder order = getTransferOutOrder(req.getOrderId());
        ensureNoActiveTransferOutDispatch(req.getOrderId());
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(order.getOrderStatus())
                || (!PcsFlowStateEnum.NONE_COMMIT.getCode().equals(order.getApprovalStatus())
                && !PcsFlowStateEnum.REJECTED.getCode().equals(order.getApprovalStatus()))) {
            return BaseResult.ofFailWithArgs(WmsErrorCode.SELECTED_ORDER_CANNOT_EDIT, order.getOrderCode());
        }
        WmsTransferOutProduct product = requireTransferOutProduct(req.getOrderId(), req.getProductId());
        SysWarehouse warehouse = requireActiveWarehouse(order.getOutWarehouseId());
        boolean positionManagementEnabled = isPositionManagementEnabled(warehouse);
        boolean batchManagementEnabled = batchSwitchService.enabled();
        List<WmsTransferOutWarehouseSaveItemReqVo> items = req.getDetails();
        if (CollUtil.isEmpty(items)) {
            throw new ServiceException(WmsErrorCode.TRANSFER_OUT_DETAIL_EMPTY);
        }
        List<AllocationCandidateRespDto> candidates = queryCandidates(SecurityUtil.getUser().getOrgId(),
                product.getPdId(), product.getSkuPdId(), warehouse);
        Map<String, AllocationCandidateRespDto> candidateMap = candidates.stream()
                .filter(item -> item.getAllocatableQty() != null
                        && item.getAllocatableQty().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.toMap(item -> candidateKey(item, positionManagementEnabled), item -> item,
                        (left, right) -> left, LinkedHashMap::new));
        Set<String> selected = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        List<WmsTransferOutProductDetail> details = new ArrayList<>();
        List<WmsTransferOutProductDetail> batchDisabledSources = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        for (WmsTransferOutWarehouseSaveItemReqVo item : items) {
            if (item == null || item.getTransferCount() == null
                    || item.getTransferCount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ServiceException(WmsErrorCode.E44362, product.getProductName());
            }
            if (positionManagementEnabled && (item.getPositionId() == null || item.getPositionId() <= 0)) {
                throw new ServiceException(WmsErrorCode.E44468, product.getProductName());
            }
            if (batchManagementEnabled && StrUtil.isBlank(item.getSystemBatchNo())) {
                throw new ServiceException(WmsErrorCode.WMS_BATCH_REQUIRED, product.getProductName());
            }
            Long positionId = positionManagementEnabled ? item.getPositionId() : 0L;
            if (!batchManagementEnabled && StrUtil.isBlank(item.getSystemBatchNo())) {
                WmsTransferOutProductDetail source = new WmsTransferOutProductDetail();
                source.setPositionId(positionId);
                source.setTransferCount(item.getTransferCount());
                source.setPdId(product.getPdId());
                source.setSkuPdId(product.getSkuPdId());
                batchDisabledSources.add(source);
                total = total.add(item.getTransferCount());
                continue;
            }
            String key = allocationKey(product.getPdId(), product.getSkuPdId(), null, positionId,
                    Objects.toString(item.getSystemBatchNo(), ""), Objects.toString(item.getExternalBatchNo(), ""));
            if (!selected.add(key)) {
                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED, order.getOrderCode(), key);
            }
            AllocationCandidateRespDto candidate = candidateMap.get(key);
            // 保存不校验库存数量；候选缺失（批次已失效等）时按录入批次原样落库，提交时统一校验
            String systemBatchNo = Objects.toString(
                    candidate != null ? candidate.getSystemBatchNo() : item.getSystemBatchNo(), "");
            String externalBatchNo = Objects.toString(
                    candidate != null ? candidate.getExternalBatchNo() : item.getExternalBatchNo(), "");
            total = total.add(item.getTransferCount());
            WmsTransferOutProductDetail detail = new WmsTransferOutProductDetail();
            detail.setId(IdWorker.getId());
            detail.setOrderId(order.getOrderId());
            detail.setLineKey(buildTransferOutLineKey(product.getId(), warehouse.getWarehouseId(), positionId,
                    systemBatchNo, externalBatchNo));
            detail.setWarehouseId(warehouse.getWarehouseId());
            detail.setPositionId(positionId);
            detail.setPdId(product.getPdId());
            detail.setProductName(product.getProductName());
            detail.setSkuPdId(product.getSkuPdId());
            detail.setSystemBatchNo(systemBatchNo);
            detail.setSystemBatchType(candidate != null ? candidate.getSystemBatchType() : null);
            detail.setExternalBatchNo(externalBatchNo);
            detail.setTransferCount(item.getTransferCount());
            detail.setOrgId(user.getOrgId());
            detail.setTenantId(user.getTenantId());
            details.add(detail);
        }
        if (CollUtil.isNotEmpty(batchDisabledSources)) {
            // 批次关闭时一次性按全部仓位约束拆批次，避免逐行拆分重复占用同一候选。
            details.addAll(normalizeProductDetails(order, product, batchDisabledSources, false));
        }
        BigDecimal planned = Objects.requireNonNullElse(product.getPlanTransferCount(), BigDecimal.ZERO);
        List<WmsTransferOutProductDetail> savedDetails =
                transferOutProductDetailService.getOutProductDetails(req.getOrderId(), product.getSkuPdId());
        BigDecimal transferred = queryTransferredOutQty(order, product, savedDetails);
        if (total.compareTo(planned.subtract(transferred).max(BigDecimal.ZERO)) > 0) {
            throw new ServiceException(WmsErrorCode.TRANSFER_OUT_PLAN_QTY_EXCEEDED);
        }
        details.forEach(detail -> {
            if (detail.getId() == null) {
                detail.setId(IdWorker.getId());
            }
            detail.setOrgId(user.getOrgId());
            detail.setTenantId(user.getTenantId());
        });
        transferOutProductDetailService.remove(new LambdaQueryWrapper<WmsTransferOutProductDetail>()
                .eq(WmsTransferOutProductDetail::getOrderId, req.getOrderId())
                .eq(WmsTransferOutProductDetail::getPdId, product.getPdId())
                .eq(WmsTransferOutProductDetail::getSkuPdId, product.getSkuPdId()));
        if (!transferOutProductDetailService.saveBatch(details)) {
            // 抛出异常触发事务回滚，避免旧明细已删除但新明细未保存。
            throw new ServiceException(WmsErrorCode.WMS_BILL_DETAIL_SAVE_FAILED, req.getOrderId());
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 派发期间禁止覆盖货源快照。
     *
     * @param orderId 调拨出库单 ID
     */
    private void ensureNoActiveTransferOutDispatch(Long orderId) {
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue(), orderId)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    /**
     * 从 WMS 实际出库事实汇总当前产品已调拨出库数。
     *
     * @param order        调拨出库单
     * @param product      调拨产品行
     * @param savedDetails 当前产品已保存货源行
     * @return 已实际出库数量
     */
    private BigDecimal queryTransferredOutQty(WmsTransferOutOrder order, WmsTransferOutProduct product,
                                              List<WmsTransferOutProductDetail> savedDetails) {
        if (CollUtil.isEmpty(savedDetails)) {
            return BigDecimal.ZERO;
        }
        OutboundExecutionInventoryBatchQueryReqDto request = new OutboundExecutionInventoryBatchQueryReqDto();
        request.setOrgId(order.getOrgId());
        request.setSourceBill(toSourceBill(order));
        request.setExecutionBill(toExecutionBill(order));
        request.setExecutionBillProductIds(savedDetails.stream()
                .map(WmsTransferOutProductDetail::getId).filter(Objects::nonNull).distinct().toList());
        request.setSkuPdIds(List.of(product.getSkuPdId()));
        request.setIncludeClosed(Boolean.TRUE);
        return wmsInvRemoteQueryService.outboundExecutionInventoryBatchQuery(request).stream()
                .map(OutboundExecutionInventoryRespDto::getOutboundQty)
                .filter(Objects::nonNull)
                .filter(quantity -> quantity.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private WmsTransferOutProduct requireTransferOutProduct(Long orderId, Long productId) {
        WmsTransferOutProduct product = transferOutProductMapper.selectById(productId);
        if (product == null || !Objects.equals(orderId, product.getOrderId())) {
            throw new ServiceException(WmsErrorCode.PRODUCT_INFORMATION_OF_THE_TRANSFER_OUTBOUND_ORDER_DOES_NOT_EXIST);
        }
        Long sameSkuCount = transferOutProductMapper.selectCount(new LambdaQueryWrapper<WmsTransferOutProduct>()
                .eq(WmsTransferOutProduct::getOrderId, orderId)
                .eq(WmsTransferOutProduct::getPdId, product.getPdId())
                .eq(WmsTransferOutProduct::getSkuPdId, product.getSkuPdId()));
        if (sameSkuCount == null || sameSkuCount != 1L) {
            // 旧货源表没有产品行外键，重复 SKU 无法安全区分归属，必须阻断覆盖保存。
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_PRODUCT_AMBIGUOUS,
                    orderId, product.getPdId() + ":" + product.getSkuPdId());
        }
        return product;
    }

    private List<WmsTransferOutWarehouseDetailRespVo> toWarehouseDetailResp(
            List<WmsTransferOutProductDetail> details, List<AllocationCandidateRespDto> candidates,
            boolean positionManagementEnabled, boolean batchManagementEnabled,
            LocalDate submittedDate, boolean submitted) {
        Map<String, AllocationCandidateRespDto> candidateMap = candidates.stream()
                .collect(Collectors.toMap(item -> candidateKey(item, positionManagementEnabled), item -> item,
                        (left, right) -> left, LinkedHashMap::new));
        List<WmsTransferOutWarehouseDetailRespVo> rows = details.stream().map(detail -> {
            WmsTransferOutWarehouseDetailRespVo row = new WmsTransferOutWarehouseDetailRespVo();
            row.setPositionId(positionManagementEnabled ? detail.getPositionId() : 0L);
            AllocationCandidateRespDto candidate = candidateMap.get(allocationKey(detail.getPdId(), detail.getSkuPdId(),
                    null, row.getPositionId(), detail.getSystemBatchNo(), detail.getExternalBatchNo()));
            row.setPositionCode(candidate == null ? detail.getPositionCode() : candidate.getPositionCode());
            row.setPositionName(candidate == null ? null : candidate.getPositionName());
            if (batchManagementEnabled) {
                row.setSystemBatchNo(detail.getSystemBatchNo());
                row.setSystemBatchType(detail.getSystemBatchType());
                row.setExternalBatchNo(detail.getExternalBatchNo());
            }
            row.setTransferCount(detail.getTransferCount());
            if (candidate != null && batchManagementEnabled) {
                row.setProductionDate(candidate.getProductionDate());
                row.setExpiryDate(candidate.getExpiryDate());
                row.setRemainingDays(WmsAllocatedPositionUtil.resolveRemainingDays(
                        candidate.getExpiryDate(), candidate.getRemainingDays(), submittedDate, submitted));
                // 已提交单据效期状态与剩余天数同基准日重判，未提交保持实时判定
                Integer frozenStatus = WmsAllocatedPositionUtil.resolveExpiryStatus(
                        candidate.getExpiryDate(), submittedDate, submitted);
                row.setExpiryStatus(frozenStatus != null ? frozenStatus : candidate.getExpiryStatus());
                row.setAvailableQty(candidate.getAllocatableQty());
            }
            return row;
        }).toList();
        if (batchManagementEnabled) {
            return rows;
        }
        Map<Long, BigDecimal> availableByPosition = candidates.stream()
                .filter(candidate -> candidate.getAllocatableQty() != null)
                .collect(Collectors.groupingBy(
                        candidate -> candidatePositionId(candidate, positionManagementEnabled),
                        LinkedHashMap::new,
                        Collectors.mapping(AllocationCandidateRespDto::getAllocatableQty,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
        Map<Long, WmsTransferOutWarehouseDetailRespVo> rowsByPosition = new LinkedHashMap<>();
        for (WmsTransferOutWarehouseDetailRespVo row : rows) {
            WmsTransferOutWarehouseDetailRespVo current = rowsByPosition.putIfAbsent(row.getPositionId(), row);
            if (current != null) {
                current.setTransferCount(Objects.requireNonNullElse(current.getTransferCount(), BigDecimal.ZERO)
                        .add(Objects.requireNonNullElse(row.getTransferCount(), BigDecimal.ZERO)));
            }
        }
        rowsByPosition.forEach((positionId, row) -> row.setAvailableQty(availableByPosition.get(positionId)));
        return new ArrayList<>(rowsByPosition.values());
    }

    private void validPrdDetail(List<WmsTransferOutProductDetail> productDetails) {
        if (CollUtil.isEmpty(productDetails)) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Map<String, List<WmsTransferOutProductDetail>> grouped = productDetails.stream().collect(Collectors.groupingBy(
                detail -> detail.getPdId() + ":" + detail.getSkuPdId() + ":" + detail.getWarehouseId()));
        for (List<WmsTransferOutProductDetail> details : grouped.values()) {
            WmsTransferOutProductDetail first = details.get(0);
            SysWarehouse warehouse = requireActiveWarehouse(first.getWarehouseId());
            validateCandidateQuantities(details, queryCandidates(user.getOrgId(), first.getPdId(),
                    first.getSkuPdId(), warehouse), isPositionManagementEnabled(warehouse));
        }
    }

    private void validateCandidateQuantities(List<WmsTransferOutProductDetail> details,
                                             List<AllocationCandidateRespDto> candidates,
                                             boolean positionManagementEnabled) {
        Map<String, BigDecimal> available = new HashMap<>();
        for (AllocationCandidateRespDto candidate : candidates) {
            if (candidate.getAllocatableQty() == null || candidate.getAllocatableQty().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            available.merge(candidateKey(candidate, positionManagementEnabled), candidate.getAllocatableQty(),
                    BigDecimal::add);
        }
        Set<String> selected = new HashSet<>();
        for (WmsTransferOutProductDetail detail : details) {
            if (detail.getTransferCount() == null || detail.getTransferCount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ServiceException(WmsErrorCode.E44362, detail.getSkuPdId());
            }
            Long positionId = positionManagementEnabled ? detail.getPositionId() : 0L;
            String systemBatchNo = Objects.toString(detail.getSystemBatchNo(), "");
            String externalBatchNo = Objects.toString(detail.getExternalBatchNo(), "");
            if (StrUtil.isBlank(systemBatchNo)) {
                throw new ServiceException(WmsErrorCode.WMS_BATCH_REQUIRED, detail.getSkuPdId());
            }
            String key = allocationKey(detail.getPdId(), detail.getSkuPdId(), null, positionId,
                    systemBatchNo, externalBatchNo);
            if (!selected.add(key)) {
                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED, detail.getPdId(), key);
            }
            BigDecimal quantity = available.getOrDefault(key, BigDecimal.ZERO);
            if (detail.getTransferCount().compareTo(quantity) > 0) {
                // 文案为固定提示，不带占位参数
                throw new ServiceException(WmsErrorCode.E44442);
            }
        }
    }

    private String allocationKey(Long pdId, Long skuPdId, Long warehouseId, Long positionId,
                                 String systemBatchNo, String externalBatchNo) {
        return String.join(":", Objects.toString(pdId, ""), Objects.toString(skuPdId, ""),
                Objects.toString(warehouseId, ""), Objects.toString(positionId, ""),
                Objects.toString(systemBatchNo, ""), Objects.toString(externalBatchNo, ""));
    }

    private SysWarehouse requireActiveWarehouse(Long warehouseId) {
        SysWarehouse warehouse = warehouseService.getById(warehouseId);
        if (warehouse == null || Objects.equals(NormalDeleteEnum.DELETED.getKey(), warehouse.getDeleteFlag())) {
            throw new ServiceException(WmsErrorCode.E44441);
        }
        return warehouse;
    }

    private boolean isPositionManagementEnabled(SysWarehouse warehouse) {
        return Objects.equals(EnableDisableEnum.ENABLE.getValue(), warehouse.getPositionManagement());
    }

    /**
     * 校验前端选择的仓位数量，并按 WMS 候选顺序拆分到具体系统批次。
     *
     * @param transferOutOrder   调拨出库单
     * @param transferOutProduct 调拨出库产品行
     * @param details            前端选择的仓位或精确批次
     * @return 写入调拨货源明细表的具体批次行
     */
    private List<WmsTransferOutProductDetail> normalizeProductDetails(WmsTransferOutOrder transferOutOrder,
                                                                       WmsTransferOutProduct transferOutProduct,
                                                                       List<WmsTransferOutProductDetail> details) {
        return normalizeProductDetails(transferOutOrder, transferOutProduct, details, true);
    }

    /**
     * 校验前端选择的仓位数量，并按 WMS 候选顺序拆分到具体系统批次。
     *
     * <p>未填调拨数量（null 或小于等于 0）的货源行直接跳过，不落库也不报错：
     * 前端弹窗在未开启仓位管理的仓库会把批次候选行自动全选进表格，用户仅对需要调拨的行填写数量，
     * 空数量行随单提交属正常入参而非无效数据。</p>
     *
     * <p>{@code validateInventory=false} 为保存草稿口径：不查询候选、不校验库存数量，
     * 仓位行按录入原样落库（精确批次行保留批次字段，按仓位行批次置空），
     * 库存校验与批次拆分统一推迟到提交执行。</p>
     *
     * @param transferOutOrder   调拨出库单
     * @param transferOutProduct 调拨出库产品行
     * @param details            前端选择的仓位或精确批次
     * @param validateInventory  是否校验库存并拆分批次；保存传 false，提交传 true
     * @return 写入调拨货源明细表的具体批次行
     */
    private List<WmsTransferOutProductDetail> normalizeProductDetails(WmsTransferOutOrder transferOutOrder,
                                                                       WmsTransferOutProduct transferOutProduct,
                                                                       List<WmsTransferOutProductDetail> details,
                                                                       boolean validateInventory) {
        if (CollUtil.isEmpty(details)) {
            throw new ServiceException(WmsErrorCode.E44468, transferOutProduct.getProductName());
        }
        SysWarehouse warehouse = requireActiveWarehouse(transferOutOrder.getOutWarehouseId());
        boolean positionManagementEnabled = isPositionManagementEnabled(warehouse);
        boolean batchManagementEnabled = batchSwitchService.enabled();
        Map<String, AllocationCandidateRespDto> candidateByKey = new LinkedHashMap<>();
        Map<String, BigDecimal> remainingByKey = new LinkedHashMap<>();
        if (validateInventory) {
            List<AllocationCandidateRespDto> candidates = queryCandidates(SecurityUtil.getUser().getOrgId(),
                    transferOutProduct.getPdId(), transferOutProduct.getSkuPdId(), warehouse);
            for (AllocationCandidateRespDto candidate : candidates) {
                if (candidate.getAllocatableQty() == null
                        || candidate.getAllocatableQty().compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                if (StrUtil.isBlank(candidate.getSystemBatchNo())) {
                    throw new ServiceException(WmsErrorCode.WMS_CANDIDATE_BATCH_NO_MISSING,
                            transferOutProduct.getProductName());
                }
                String key = candidateKey(candidate, positionManagementEnabled);
                candidateByKey.putIfAbsent(key, candidate);
                remainingByKey.merge(key, candidate.getAllocatableQty(), BigDecimal::add);
            }
        }
        List<WmsTransferOutProductDetail> normalized = new ArrayList<>();
        Set<String> requestedKeys = new HashSet<>();
        Set<String> normalizedKeys = new HashSet<>();
        for (WmsTransferOutProductDetail detail : details) {
            if (positionManagementEnabled && (detail.getPositionId() == null || detail.getPositionId() <= 0)) {
                throw new ServiceException(WmsErrorCode.E44468, transferOutProduct.getProductName());
            }
            // 前端仓位批次弹窗在未开启仓位管理的仓库会自动全选批次行，未填调拨数量的空行直接跳过，不作为无效数据报错
            if (detail.getTransferCount() == null || detail.getTransferCount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            Long positionId = positionManagementEnabled ? detail.getPositionId() : 0L;
            boolean exactBatch = batchManagementEnabled && StrUtil.isNotBlank(detail.getSystemBatchNo());
            String requestKey = exactBatch
                    ? allocationKey(transferOutProduct.getPdId(), transferOutProduct.getSkuPdId(), null, positionId,
                    detail.getSystemBatchNo(), Objects.toString(detail.getExternalBatchNo(), ""))
                    : "POSITION:" + positionId;
            if (!requestedKeys.add(requestKey)) {
                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED,
                        transferOutProduct.getProductName(), requestKey);
            }
            if (exactBatch) {
                if (!validateInventory) {
                    // 保存草稿：不校验库存，精确批次行按录入原样落库
                    normalized.add(toDraftDetail(detail, transferOutOrder, transferOutProduct, warehouse,
                            positionId, true));
                    continue;
                }
                AllocationCandidateRespDto candidate = candidateByKey.get(requestKey);
                BigDecimal available = remainingByKey.getOrDefault(requestKey, BigDecimal.ZERO);
                if (candidate == null || detail.getTransferCount().compareTo(available) > 0) {
                    // 文案为固定提示，不带占位参数
                    throw new ServiceException(WmsErrorCode.E44442);
                }
                normalized.add(toNormalizedDetail(detail, transferOutOrder, transferOutProduct, warehouse,
                        positionId, candidate, detail.getTransferCount(), normalizedKeys));
                remainingByKey.put(requestKey, available.subtract(detail.getTransferCount()));
                continue;
            }

            if (!validateInventory) {
                // 保存草稿：不校验库存、不拆批次，按仓位行原样落库
                normalized.add(toDraftDetail(detail, transferOutOrder, transferOutProduct, warehouse,
                        positionId, false));
                continue;
            }

            BigDecimal available = candidateByKey.entrySet().stream()
                    .filter(entry -> Objects.equals(candidatePositionId(entry.getValue(), positionManagementEnabled),
                            positionId))
                    .map(entry -> remainingByKey.getOrDefault(entry.getKey(), BigDecimal.ZERO))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (detail.getTransferCount().compareTo(available) > 0) {
                // 文案为固定提示，不带占位参数
                throw new ServiceException(WmsErrorCode.E44442);
            }
            BigDecimal quantityToAllocate = detail.getTransferCount();
            for (Map.Entry<String, AllocationCandidateRespDto> entry : candidateByKey.entrySet()) {
                if (quantityToAllocate.compareTo(BigDecimal.ZERO) <= 0
                        || !Objects.equals(candidatePositionId(entry.getValue(), positionManagementEnabled), positionId)) {
                    continue;
                }
                BigDecimal candidateRemaining = remainingByKey.getOrDefault(entry.getKey(), BigDecimal.ZERO);
                BigDecimal allocated = quantityToAllocate.min(candidateRemaining);
                if (allocated.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                normalized.add(toNormalizedDetail(detail, transferOutOrder, transferOutProduct, warehouse,
                        positionId, entry.getValue(), allocated, normalizedKeys));
                remainingByKey.put(entry.getKey(), candidateRemaining.subtract(allocated));
                quantityToAllocate = quantityToAllocate.subtract(allocated);
            }
        }
        return normalized;
    }

    /**
     * 将前端仓位数量转换成 WMS 可识别的具体批次货源行。
     *
     * @param source             前端货源行
     * @param transferOutOrder   调拨出库单
     * @param transferOutProduct 调拨出库产品行
     * @param warehouse          调出仓库
     * @param positionId         规范化后的仓位 ID
     * @param candidate          WMS 具体批次候选
     * @param transferCount      本批次分摊数量
     * @param normalizedKeys     本次已生成的批次键
     * @return 具体批次货源行
     */
    private WmsTransferOutProductDetail toNormalizedDetail(WmsTransferOutProductDetail source,
                                                            WmsTransferOutOrder transferOutOrder,
                                                            WmsTransferOutProduct transferOutProduct,
                                                            SysWarehouse warehouse, Long positionId,
                                                            AllocationCandidateRespDto candidate,
                                                            BigDecimal transferCount,
                                                            Set<String> normalizedKeys) {
        String systemBatchNo = Objects.toString(candidate.getSystemBatchNo(), "");
        String externalBatchNo = Objects.toString(candidate.getExternalBatchNo(), "");
        String key = allocationKey(transferOutProduct.getPdId(), transferOutProduct.getSkuPdId(), null,
                positionId, systemBatchNo, externalBatchNo);
        if (!normalizedKeys.add(key)) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED,
                    transferOutProduct.getProductName(), key);
        }
        WmsTransferOutProductDetail detail = new WmsTransferOutProductDetail();
        BeanUtil.copyProperties(source, detail);
        detail.setOrderId(transferOutOrder.getOrderId());
        detail.setWarehouseId(warehouse.getWarehouseId());
        detail.setPositionId(positionId);
        detail.setPdId(transferOutProduct.getPdId());
        detail.setSkuPdId(transferOutProduct.getSkuPdId());
        detail.setProductName(transferOutProduct.getProductName());
        detail.setSystemBatchNo(systemBatchNo);
        detail.setSystemBatchType(candidate.getSystemBatchType());
        detail.setExternalBatchNo(externalBatchNo);
        detail.setTransferCount(transferCount);
        detail.setLineKey(buildTransferOutLineKey(transferOutProduct.getId(), warehouse.getWarehouseId(),
                positionId, systemBatchNo, externalBatchNo));
        return detail;
    }

    /**
     * 保存草稿时按录入原样生成仓位货源行，不校验库存、不拆分批次。
     *
     * @param source             前端货源行
     * @param transferOutOrder   调拨出库单
     * @param transferOutProduct 调拨出库产品行
     * @param warehouse          调出仓库
     * @param positionId         规范化后的仓位 ID
     * @param withBatch          是否保留批次字段；精确批次行 true，按仓位行 false
     * @return 草稿仓位货源行
     */
    private WmsTransferOutProductDetail toDraftDetail(WmsTransferOutProductDetail source,
                                                      WmsTransferOutOrder transferOutOrder,
                                                      WmsTransferOutProduct transferOutProduct,
                                                      SysWarehouse warehouse, Long positionId, boolean withBatch) {
        WmsTransferOutProductDetail detail = new WmsTransferOutProductDetail();
        BeanUtil.copyProperties(source, detail);
        detail.setOrderId(transferOutOrder.getOrderId());
        detail.setWarehouseId(warehouse.getWarehouseId());
        detail.setPositionId(positionId);
        detail.setPdId(transferOutProduct.getPdId());
        detail.setSkuPdId(transferOutProduct.getSkuPdId());
        detail.setProductName(transferOutProduct.getProductName());
        if (withBatch) {
            detail.setSystemBatchNo(Objects.toString(source.getSystemBatchNo(), ""));
            detail.setExternalBatchNo(Objects.toString(source.getExternalBatchNo(), ""));
        } else {
            detail.setSystemBatchNo("");
            detail.setExternalBatchNo("");
        }
        detail.setTransferCount(source.getTransferCount());
        detail.setLineKey(buildTransferOutLineKey(transferOutProduct.getId(), warehouse.getWarehouseId(),
                positionId, detail.getSystemBatchNo(), detail.getExternalBatchNo()));
        return detail;
    }

    /**
     * 生成 WMS 候选的业务匹配键。
     */
    private String candidateKey(AllocationCandidateRespDto candidate, boolean positionManagementEnabled) {
        return allocationKey(candidate.getPdId(), candidate.getSkuPdId(), null,
                candidatePositionId(candidate, positionManagementEnabled), candidate.getSystemBatchNo(),
                candidate.getExternalBatchNo());
    }

    /**
     * 未启用仓位管理时统一使用老字段值 0。
     */
    private Long candidatePositionId(AllocationCandidateRespDto candidate, boolean positionManagementEnabled) {
        return positionManagementEnabled ? candidate.getPositionId() : 0L;
    }

    private String buildTransferOutLineKey(Long productId, Long warehouseId, Long positionId,
                                           String systemBatchNo, String externalBatchNo) {
        return DigestUtil.sha256Hex(allocationKey(productId, null, warehouseId, positionId,
                systemBatchNo, externalBatchNo));
    }

    /**
     * 提交库存调拨出库单
     *
     * @param orderId    库存调拨出库单id
     * @param outOrderVo 库存调拨出库单编辑入参
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = WmsTransferOutOrder.class, ids = "#orderId",
            cascadePeopleFields = {"create_by"}, currentPeopleFields = {})
    public BaseResult<Object> submit(Long orderId, WmsTransferOutOrderVo outOrderVo) {
        // 提交时 如果不存在先保存
        WmsTransferOutOrder transferOutOrder = transferOutOrderMapper.queryById(orderId);
        if (transferOutOrder != null) {
            lockTransferOut(orderId);
            transferOutOrder = transferOutOrderMapper.queryById(orderId);
        }
        BaseResult<Object> baseResult;
        if (Objects.isNull(transferOutOrder) && NumberUtil.equals(orderId, NumberConstants.LONG_ZERO)) {
            baseResult = insert(outOrderVo, true);
            if (baseResult.isSuccess()) {
                outOrderVo = (WmsTransferOutOrderVo) baseResult.getData();
                orderId = outOrderVo.getOrderId();
                lockTransferOut(orderId);
            }
        } else {
            baseResult = this.edit(orderId, outOrderVo, true);
        }
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        transferOutOrder = transferOutOrderMapper.queryById(orderId);

        // 提交事务内登记动作 35（占用+分配）前校验调出仓是否处于盘点期间（全盘与按商品盘点同口径整仓锁定），
        // 命中直接拦截，避免提交后 Saga 在 WMS 侧被 51014 拒绝滞留执行中
        takeStockBillService.checkWarehouseForOutbound(transferOutOrder.getOutWarehouseId());
        // 校验库存调拨出库单产品仓位库存有效性
        List<WmsTransferOutProductDetail> outProductDetails = batchValidPrdInventory(transferOutOrder);
        // 仓库维度「现存 - SKU跨仓占用」预检后置于仓位/批次粒度校验：调拨数量超出仓位可用数时优先返回 44442 仓位级文案，
        // 组织可占用量不足（跨仓占用挤占）仍由 44492 拦截
        validWarehouseSubmitStock(outOrderVo, transferOutOrder);
        // 提交前校验每个产品已调拨出库数量（仓位明细合计）与计划调拨出库数量一致，不一致时禁止提交
        validTransferCountMatchPlan(orderId, outProductDetails);
        outOrderVo.setCreateBy(transferOutOrder.getCreateBy());
        // 逆向释放或审核派发未终态时禁止再次提交，避免新占用分配与在途释放互相覆盖
        ensureNoActiveTransferOutDispatch(orderId);
        // 提交事务只登记动作 35；未开启审核时由动作 35 成功后的本地步骤登记出库，避免 SHIP 抢跑
        registerReserveAndAllocate(transferOutOrder, outProductDetails,
                NumberConstants.LONG_ZERO.equals(outOrderVo.getInstanceId()));
        // 流程必须在请求线程创建；关闭未审批自动 AGREE，由占用分配完成步骤接管
        processOperation.createProcess(getPcsSubmitParam(outOrderVo, orderId))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedAfter)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectAfter)
                .setStateColumn(WmsTransferOutOrder::getApprovalStatus)
                .setAutoAgreeIfNoApprove(false)
                .start();
        return BaseResult.ofSuccess();
    }

    /**
     * 在提交事务内登记按指定仓库、仓位和批次占用分配（动作 35）。
     *
     * @param transferOutOrder 调拨出库单
     * @param outProductDetails 冻结货源明细
     * @param autoDispatch 无审核时是否在动作 35 成功后登记出库
     */
    private void registerReserveAndAllocate(WmsTransferOutOrder transferOutOrder,
                                            List<WmsTransferOutProductDetail> outProductDetails,
                                            boolean autoDispatch) {
        WarehouseOperationReqDto<ReserveAndDetailAllocateReqDto> request =
                buildReserveAndDetailAllocateRequest(transferOutOrder, outProductDetails);
        List<SagaStepCommand> steps = new ArrayList<>();
        steps.add(buildDetailCommand(WmsActionTypeEnum.RESERVE_AND_DETAIL_ALLOCATE,
                request, 0, transferOutOrder.getOrderId()));
        if (autoDispatch) {
            SagaStepCommand completion = new SagaStepCommand();
            completion.setStepNo(2);
            completion.setStepType(SagaStepTypeEnum.LOCAL.getValue());
            completion.setDependsOnStepNo(1);
            completion.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
            completion.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
            completion.setHandlerKey(TransferOutAllocationCompletionService.HANDLER_KEY);
            completion.setHandlerPayload(String.valueOf(transferOutOrder.getOrderId()));
            steps.add(completion);
        }
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.ALLOCATE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        command.setBusinessId(transferOutOrder.getOrderId());
        command.setRootBusinessId(transferOutOrder.getOrderId());
        command.setBusinessCode(transferOutOrder.getOrderCode());
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
    }

    private WarehouseOperationReqDto<ReserveAndDetailAllocateReqDto> buildReserveAndDetailAllocateRequest(
            WmsTransferOutOrder transferOutOrder, List<WmsTransferOutProductDetail> outProductDetails) {
        SysWarehouse warehouse = requireActiveWarehouse(transferOutOrder.getOutWarehouseId());
        SecurityUserInfo user = SecurityUtil.getUser();
        ReserveAndDetailAllocateReqDto data = new ReserveAndDetailAllocateReqDto();
        data.setSourceBill(toSourceBill(transferOutOrder));
        // 调拨占用/分配的源头单据即调拨出库单，与来源业务单据同一身份，直接复用
        data.setOriginSourceBill(toOriginSourceBill(transferOutOrder));
        // 调拨出库包含过期库存：过期批次可出，候选与预检放行口径一致
        data.setIncludeExpiredInventory(true);
        List<ReserveAndDetailAllocateItemDto> items = new ArrayList<>();
        for (WmsTransferOutProductDetail detail : outProductDetails) {
            ReserveAndDetailAllocateItemDto item = new ReserveAndDetailAllocateItemDto();
            item.setSourceBillProduct(toSourceBillProduct(detail));
            item.setPdId(detail.getPdId());
            item.setSkuPdId(detail.getSkuPdId());
            item.setWarehouseType(warehouse.getWarehouseType());
            item.setWarehouseId(transferOutOrder.getOutWarehouseId());
            item.setPositionId(detail.getPositionId());
            item.setSystemBatchNo(detail.getSystemBatchNo());
            item.setExternalBatchNo(detail.getExternalBatchNo());
            item.setTargetReservationQuantity(detail.getTransferCount());
            item.setTargetAllocationQuantity(detail.getTransferCount());
            items.add(item);
        }
        data.setItems(items);
        WarehouseOperationReqDto<ReserveAndDetailAllocateReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId("ERP-TRANSFER-OUT-ALLOC", transferOutOrder));
        request.setOrgId(user.getOrgId());
        request.setEffectiveAt(effectiveAt(transferOutOrder));
        request.setData(data);
        return request;
    }

    /**
     * 调拨出库审核通过生效：同一事务内登记出库与调拨在途可靠派发，事务提交后同步派发；
     * WMS 全部成功后由完成事务更新单据状态并生成调拨入库单，任一环节失败由恢复任务按原报文补偿
     *
     * @param orderId    调拨出库单id
     * @param outOrderVo 调拨出库单信息
     */
    public void dealTransferOutOrder(Long orderId, WmsTransferOutOrder outOrderVo) {
        SysWarehouse warehouse = warehouseService.getById(outOrderVo.getOutWarehouseId());
        if (Objects.isNull(warehouse)) {
            throw new ServiceException(WmsErrorCode.E44440);
        }
        List<WmsTransferOutProductDetail> outProductDetails =
                transferOutProductDetailService.getOutProductDetailsByOrderId(orderId);
        if (CollUtil.isEmpty(outProductDetails)) {
            throw new ServiceException(WmsErrorCode.TRANSFER_OUT_DETAIL_EMPTY);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        registerApprovalDispatch(outOrderVo, warehouse, outProductDetails, user);
    }

    /**
     * 审核事务内登记出库与在途派发组：报文、操作号与生效时间一次固化，提交后同步派发
     *
     * @param outOrderVo        调拨出库单
     * @param warehouse         来源仓库
     * @param outProductDetails 货源明细
     * @param user              当前用户
     */
    private void registerApprovalDispatch(WmsTransferOutOrder outOrderVo, SysWarehouse warehouse,
                                          List<WmsTransferOutProductDetail> outProductDetails,
                                          SecurityUserInfo user) {
        // 1. 事件级冻结生效时间：与操作号同取审核事务内刷新的更新时间，同事件全部明细共用
        LocalDateTime effectiveAt = effectiveAt(outOrderVo);
        List<SagaStepCommand> details = new ArrayList<>();
        // 2. 审核通过先整单确认拣配：分配数量从未拣转入已拣待发并补记拣配流水，
        //    与其他出库链路（占用→分配→拣配→出库）的流水阶段对齐
        details.add(buildDetailCommand(WmsActionTypeEnum.PICK,
                buildPickRequest(outOrderVo, outProductDetails, user, effectiveAt), 0, outOrderVo.getOrderId()));
        // 3. 出库明细：扣减来源仓库存（拣配成功后从已拣待发扣减）
        details.add(buildDetailCommand(WmsActionTypeEnum.OUTBOUND,
                buildShipmentRequest(outOrderVo, outProductDetails, user, effectiveAt), 1, outOrderVo.getOrderId()));
        // 4. 组织启用在途时按货源行形成调拨在途
        if (isTransitEnabled(user)) {
            details.add(buildDetailCommand(WmsActionTypeEnum.TRANSIT,
                    buildTransitFormRequest(outOrderVo, warehouse, outProductDetails, user, effectiveAt),
                    2, outOrderVo.getOrderId()));
        }
        // 5. 登记派发组并注册提交后同步派发
        SagaInstance saga = sagaService.register(
                buildApprovalRegisterCommand(outOrderVo, details));
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
    }

    /**
     * 组装审核派发登记命令：完成上下文与单据状态快照在事务内固化
     */
    private SagaRegisterCommand buildApprovalRegisterCommand(WmsTransferOutOrder outOrderVo,
                                                                    List<SagaStepCommand> details) {
        TransferOutDispatchContext context = new TransferOutDispatchContext();
        context.setOrderId(outOrderVo.getOrderId());
        context.setOrderStatus(outOrderVo.getOrderStatus());
        context.setApprovalStatus(outOrderVo.getApprovalStatus());
        context.setTargetApprovalStatus(BizCommonCheckUtils.stableApprovalStatus(outOrderVo.getInstanceId()));
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SHIP.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        command.setBusinessId(outOrderVo.getOrderId());
        command.setRootBusinessId(outOrderVo.getOrderId());
        command.setBusinessCode(outOrderVo.getOrderCode());
        command.setOldStateJson(JSON.toJSONString(context));
        SagaStepCommand completionStep = new SagaStepCommand();
        completionStep.setStepNo(details.size() + 1);
        completionStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        completionStep.setDependsOnStepNo(details.size());
        completionStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        completionStep.setHandlerKey(TransferOutDispatchCompletionService.HANDLER_KEY);
        completionStep.setHandlerPayload(JSON.toJSONString(context));
        details.add(completionStep);
        command.setSteps(details);
        return command;
    }

    /**
     * 组装单条派发明细命令
     */
    private SagaStepCommand buildDetailCommand(WmsActionTypeEnum actionType,
                                                        WarehouseOperationReqDto<?> request,
                                                        int shardNo, Long orderId) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(shardNo + 1);
        step.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        step.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        step.setFactLevel(WmsActionTypeEnum.RESERVE_AND_DETAIL_ALLOCATE == actionType
                ? SagaFactLevelEnum.REVERSIBLE_ALLOCATION.getValue()
                : WmsActionTypeEnum.PICK == actionType
                ? SagaFactLevelEnum.PICKED.getValue()
                : SagaFactLevelEnum.IRREVERSIBLE_INVENTORY.getValue());
        if (WmsActionTypeEnum.RESERVE_AND_DETAIL_ALLOCATE != actionType) {
            step.setCriticalFlag(1);
        }
        step.setExecutorKey(WmsSagaRouteEnum.ACTION.getValue());
        step.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        step.setDependsOnStepNo(shardNo == 0 ? null : shardNo);
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        if (WmsActionTypeEnum.RESERVE_AND_DETAIL_ALLOCATE == actionType) {
            step.setFailureHandlerKey(TransferAllocationFailureSagaHandler.HANDLER_KEY);
        } else if (WmsActionTypeEnum.PICK == actionType || WmsActionTypeEnum.OUTBOUND == actionType
                || WmsActionTypeEnum.TRANSIT == actionType) {
            step.setFailureHandlerKey(TransferOutboundFailureSagaHandler.HANDLER_KEY);
        }
        step.setActionType(actionType.getActionType());
        step.setRequest(request);
        return step;
    }

    /**
     * 派发完成事务：按登记快照 CAS 更新单据为已完成并生成调拨入库单，
     * 与派发组终态在同一个事务中提交，恢复重试不会重复生成
     *
     * @param context 登记时固化的完成上下文
     */
    public void completeApproval(TransferOutDispatchContext context) {
        Integer targetApprovalStatus = context.getTargetApprovalStatus();
        if (targetApprovalStatus == null) {
            WmsTransferOutOrder current = transferOutOrderMapper.queryById(context.getOrderId());
            targetApprovalStatus = BizCommonCheckUtils.stableApprovalStatus(
                    current == null ? null : current.getInstanceId());
        }
        boolean updated = update(new LambdaUpdateWrapper<WmsTransferOutOrder>()
                .set(WmsTransferOutOrder::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(WmsTransferOutOrder::getApprovalStatus, targetApprovalStatus)
                .set(WmsTransferOutOrder::getUpdateTime, new Date())
                .eq(WmsTransferOutOrder::getOrderId, context.getOrderId())
                .eq(WmsTransferOutOrder::getOrderStatus, context.getOrderStatus())
                .eq(WmsTransferOutOrder::getApprovalStatus, context.getApprovalStatus()));
        if (!updated) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        transferInOrderService.generateTransferInOrder(context.getOrderId());
    }

    /**
     * 组装审核通过整单确认拣配请求（PICK，分配数量从未拣转入已拣待发并记拣配流水）
     *
     * <p>调拨的占用、分配节点单据均为调拨出库单本身，拣配占用单据复用同一身份；
     * 分配明细未绑定执行行（execution_line_id=0），WMS 按预留行匹配，执行行仅用于
     * 拣配流水与拣货记录溯源。操作号与出库、在途同取审核事务内刷新的更新时间，
     * 重试按原操作号幂等复用。</p>
     *
     * @param outOrderVo        调拨出库单
     * @param outProductDetails 货源明细
     * @param user              当前用户
     * @param effectiveAt       事件冻结的库存生效时间
     * @return 已冻结的整单确认拣配请求
     */
    private WarehouseOperationReqDto<PickConfirmReqDto> buildPickRequest(WmsTransferOutOrder outOrderVo,
                                                                         List<WmsTransferOutProductDetail> outProductDetails,
                                                                         SecurityUserInfo user,
                                                                         LocalDateTime effectiveAt) {
        PickConfirmReqDto data = new PickConfirmReqDto();
        // 调拨占用与分配的节点单据即调拨出库单，拣配占用单据直接复用同一身份
        data.setReservationBill(toReservationBill(outOrderVo));
        // 拣配流水执行单据与出库执行单据保持同身份，便于按单追溯完整阶段流水
        data.setExecutionBill(toExecutionBill(outOrderVo));
        data.setPickBatchId(operationId("ERP-TRANSFER-OUT-PICK-BATCH", outOrderVo));
        List<PickConfirmItemDto> items = new ArrayList<>();
        for (WmsTransferOutProductDetail detail : outProductDetails) {
            PickConfirmItemDto item = new PickConfirmItemDto();
            item.setReservationBillProduct(toReservationBillProduct(detail));
            // 执行行身份沿用货源明细行，与出库明细行一致
            item.setExecutionBillProduct(toExecutionBillProduct(detail));
            item.setPdId(detail.getPdId());
            item.setSkuPdId(detail.getSkuPdId());
            item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
            item.setPickQuantity(detail.getTransferCount());
            items.add(item);
        }
        data.setPickItems(items);
        WarehouseOperationReqDto<PickConfirmReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId("ERP-TRANSFER-OUT-PICK", outOrderVo));
        request.setOrgId(user.getOrgId());
        request.setEffectiveAt(effectiveAt);
        request.setData(data);
        return request;
    }

    /**
     * 组装审核出库确认请求（OUTBOUND，扣减来源仓库存，按货源行定位已分配批次）
     *
     * @param outOrderVo        调拨出库单
     * @param outProductDetails 货源明细
     * @param user              当前用户
     * @param effectiveAt       事件冻结的库存生效时间
     */
    private WarehouseOperationReqDto<ShipmentConfirmReqDto> buildShipmentRequest(WmsTransferOutOrder outOrderVo,
                                                                                 List<WmsTransferOutProductDetail> outProductDetails,
                                                                                 SecurityUserInfo user,
                                                                                 LocalDateTime effectiveAt) {
        ShipmentConfirmReqDto data = new ShipmentConfirmReqDto();
        data.setSourceBill(toSourceBill(outOrderVo));
        // 调拨确认出库的源头单据即调拨出库单，与来源业务单据同一身份，直接复用
        data.setOriginSourceBill(toOriginSourceBill(outOrderVo));
        // WMS 确认出库契约必填实际出库单据，否则校验失败返回 51001
        data.setExecutionBill(toExecutionBill(outOrderVo));
        List<ShipmentConfirmItemDto> items = new ArrayList<>();
        for (WmsTransferOutProductDetail detail : outProductDetails) {
            ShipmentConfirmItemDto item = new ShipmentConfirmItemDto();
            item.setSourceBillProduct(toSourceBillProduct(detail));
            // WMS 确认出库明细要求实际出库产品行，契约必填，否则 WMS 校验失败返回 51001
            item.setExecutionBillProduct(toExecutionBillProduct(detail));
            item.setPdId(detail.getPdId());
            item.setSkuPdId(detail.getSkuPdId());
            item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
            item.setOutboundQuantity(detail.getTransferCount());
            items.add(item);
        }
        data.setShipmentItems(items);
        // WMS 确认出库契约必填成本上下文（成本方法 0 移动平均，币种随组织本位币）
        CostContextDto costContext = new CostContextDto();
        costContext.setCostMethod(0);
        costContext.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        data.setCostContext(costContext);
        WarehouseOperationReqDto<ShipmentConfirmReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId("ERP-TRANSFER-OUT-SHIP", outOrderVo));
        request.setOrgId(user.getOrgId());
        request.setEffectiveAt(effectiveAt);
        request.setData(data);
        return request;
    }

    /**
     * 组装审核通过按货源行形成调拨在途请求（TRANSIT）
     *
     * @param outOrderVo        调拨出库单
     * @param warehouse         来源仓库
     * @param outProductDetails 货源明细
     * @param user              当前用户
     * @param effectiveAt       事件冻结的库存生效时间
     */
    private WarehouseOperationReqDto<InTransitInventoryCreateReqDto> buildTransitFormRequest(
            WmsTransferOutOrder outOrderVo, SysWarehouse warehouse,
            List<WmsTransferOutProductDetail> outProductDetails,
            SecurityUserInfo user, LocalDateTime effectiveAt) {
        InTransitInventoryCreateReqDto data = new InTransitInventoryCreateReqDto();
        data.setTransitBill(toTransitBill(outOrderVo));
        List<InTransitInventoryCreateItemDto> items = new ArrayList<>();
        for (WmsTransferOutProductDetail detail : outProductDetails) {
            InTransitInventoryCreateItemDto item = new InTransitInventoryCreateItemDto();
            item.setTransitBillProduct(toSourceBillProduct(detail));
            // 调拨在途形成的源头单据即调拨出库单，逐行携带同一源头身份
            item.setOriginSourceBill(toOriginSourceBill(outOrderVo));
            item.setInTransitInventoryType(3);
            item.setPdId(detail.getPdId());
            item.setSkuPdId(detail.getSkuPdId());
            item.setWarehouseType(warehouse.getWarehouseType());
            item.setSourceWarehouseId(outOrderVo.getOutWarehouseId());
            item.setDestinationWarehouseId(outOrderVo.getInWarehouseId());
            item.setSourceSystemBatchNo(detail.getSystemBatchNo());
            item.setSourceExternalBatchNo(detail.getExternalBatchNo());
            item.setFormedQuantity(detail.getTransferCount());
            item.setLinkedSupplyPlanQuantity(BigDecimal.ZERO);
            items.add(item);
        }
        data.setInTransitItems(items);
        WarehouseOperationReqDto<InTransitInventoryCreateReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId("ERP-TRANSFER-OUT-TRANSIT", outOrderVo));
        request.setOrgId(user.getOrgId());
        request.setEffectiveAt(effectiveAt);
        request.setData(data);
        return request;
    }

    /**
     * 是否已启用在途库存参数
     *
     * @param user 当前用户
     * @return true 启用
     */
    private boolean isTransitEnabled(SecurityUserInfo user) {
        SysParamSetting setting = sysParamSettingService.getParamValueByKeyAndOrg(TRANSIT_SWITCH_KEY,
                user.getOrgId());
        return setting != null && Boolean.parseBoolean(setting.getParamValue());
    }


    /**
     * 库存调拨出库单审核通过之后逻辑
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedAfter(Long orderId) {
        log.info("TransferOutOrder approved after {}", orderId);
        lockTransferOut(orderId);
        WmsTransferOutOrder transferOutOrder = this.getTransferOutOrder(orderId);
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferOutOrder.getOrderStatus())) {
            return PcsBizEventResult.success();
        }
        SagaInstance allocation = lastAllocateSaga(orderId);
        if (allocation != null && allocation.getActiveBusinessKey() != null) {
            return PcsBizEventResult.fail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        if (allocation != null && SagaInstanceStatusEnum.FAILED.getValue().equals(allocation.getSagaStatus())) {
            return PcsBizEventResult.fail(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        dealTransferOutOrder(orderId, transferOutOrder);
        return PcsBizEventResult.success();
    }


    /**
     * 库存调拨出库单审核拒绝之后逻辑：登记驳回逆向派发组，
     * WMS 取消分配与释放占用全部成功后由完成事务按快照回落单据状态
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejectAfter(Long orderId) {
        log.info("TransferOutOrder reject after {}", orderId);
        lockTransferOut(orderId);
        WmsTransferOutOrder transferOutOrder = this.getTransferOutOrder(orderId);
        if (PcsFlowStateEnum.REJECTED.getCode().equals(transferOutOrder.getApprovalStatus())) {
            return PcsBizEventResult.success();
        }
        // 登记驳回逆向派发组：取消分配、释放占用串行执行，完成后 CAS 回落审批与单据状态
        registerReverseDispatch(transferOutOrder, true);
        return PcsBizEventResult.success();
    }


    /**
     * 库存调拨出库单取消提交(只能单个取消)
     *
     * @param orderId 出库单id
     * @return 取消提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = WmsTransferOutOrder.class, ids = "#orderId",
            cascadePeopleFields = {"create_by"}, currentPeopleFields = {})
    public BaseResult<Object> cancelSubmit(Long orderId) {
        lockTransferOut(orderId);
        WmsTransferOutOrder transferOutOrder = this.getTransferOutOrder(orderId);
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferOutOrder.getOrderStatus())) {
            return BaseResult.ofFail(WmsErrorCode.TRANSFER_IN_CANCEL_NOT_SUPPORTED);
        }
        if (PcsFlowStateEnum.NONE_COMMIT.getCode().equals(transferOutOrder.getApprovalStatus())) {
            return BaseResult.ofSuccess();
        }
        ensureNoActiveTransferOutDispatch(orderId);
        boolean updated = update(new LambdaUpdateWrapper<WmsTransferOutOrder>()
                .set(WmsTransferOutOrder::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(WmsTransferOutOrder::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(WmsTransferOutOrder::getOrderId, orderId)
                .eq(WmsTransferOutOrder::getOrderStatus, transferOutOrder.getOrderStatus())
                .eq(WmsTransferOutOrder::getApprovalStatus, transferOutOrder.getApprovalStatus()));
        if (!updated) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        BaseResult<Object> baseResult = processOperation.cancel(orderId);
        if (!baseResult.isSuccess()) {
            throw new ServiceException(new ErrorCodeModel(baseResult.getCode(), baseResult.getMsg()));
        }
        registerReverseDispatch(transferOutOrder, false);
        return baseResult;
    }

    /**
     * 登记驳回或取消提交的逆向派发组：先取消未拣货分配再释放占用，报文、操作号与生效时间一次固化，
     * 提交后异步派发，任一环节失败由恢复任务按原报文补偿。
     *
     * @param transferOutOrder 调拨出库单（状态为触发事件前快照）
     * @param withCompletion   是否追加完成事务（驳回场景本地回落在 WMS 成功后执行）
     */
    private void registerReverseDispatch(WmsTransferOutOrder transferOutOrder, boolean withCompletion) {
        ensureNoActiveTransferOutDispatch(transferOutOrder.getOrderId());
        TransferOutReverseContext context = new TransferOutReverseContext();
        context.setOrderId(transferOutOrder.getOrderId());
        context.setOrderStatus(transferOutOrder.getOrderStatus());
        context.setApprovalStatus(transferOutOrder.getApprovalStatus());
        SagaInstance allocation = lastAllocateSaga(transferOutOrder.getOrderId());
        if (allocation != null && SagaInstanceStatusEnum.FAILED.getValue().equals(allocation.getSagaStatus())) {
            log.info("调拨提交占用已明确失败，跳过空占用释放，orderId={}", transferOutOrder.getOrderId());
            if (withCompletion) {
                completeReject(context);
            }
            return;
        }
        List<WmsTransferOutProductDetail> outProductDetails =
                transferOutProductDetailService.getOutProductDetailsByOrderId(transferOutOrder.getOrderId());
        if (CollUtil.isEmpty(outProductDetails)) {
            if (withCompletion) {
                completeReject(context);
            }
            return;
        }
        SysWarehouse warehouse = requireActiveWarehouse(transferOutOrder.getOutWarehouseId());
        SecurityUserInfo user = SecurityUtil.getUser();
        LocalDateTime effectiveAt = effectiveAt(transferOutOrder);
        List<SagaStepCommand> steps = new ArrayList<>();
        steps.add(buildDetailCommand(WmsActionTypeEnum.ALLOCATION_CANCEL,
                buildAllocationCancelRequest(transferOutOrder, outProductDetails, user, effectiveAt), 0,
                transferOutOrder.getOrderId()));
        steps.add(buildDetailCommand(WmsActionTypeEnum.RESERVATION_RELEASE,
                buildReservationReleaseRequest(transferOutOrder, warehouse, outProductDetails, user, effectiveAt),
                1, transferOutOrder.getOrderId()));
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.REVOKE.getEventType());
        command.setBusinessType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        command.setBusinessId(transferOutOrder.getOrderId());
        command.setRootBusinessId(transferOutOrder.getOrderId());
        command.setBusinessCode(transferOutOrder.getOrderCode());
        command.setOldStateJson(JSON.toJSONString(context));
        if (withCompletion) {
            SagaStepCommand completionStep = new SagaStepCommand();
            completionStep.setStepNo(steps.size() + 1);
            completionStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
            completionStep.setDependsOnStepNo(steps.size());
            completionStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
            completionStep.setHandlerKey(TransferOutRejectCompletionService.HANDLER_KEY);
            completionStep.setHandlerPayload(JSON.toJSONString(context));
            steps.add(completionStep);
        }
        command.setSteps(steps);
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
    }

    /**
     * 无审核调拨在动作 35 成功后登记出库和在途派发。
     *
     * @param orderId 调拨出库单 ID
     */
    public void dispatchAfterAllocation(Long orderId) {
        lockTransferOut(orderId);
        WmsTransferOutOrder order = getTransferOutOrder(orderId);
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(order.getOrderStatus())) {
            dealTransferOutOrder(orderId, order);
        }
    }

    /**
     * 动作 35 明确失败时，将无审核单据从流程空状态回落为未提交。
     *
     * @param orderId 调拨出库单 ID
     */
    public void completeAllocationFailure(Long orderId) {
        update(new LambdaUpdateWrapper<WmsTransferOutOrder>()
                .set(WmsTransferOutOrder::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(WmsTransferOutOrder::getOrderId, orderId)
                .eq(WmsTransferOutOrder::getApprovalStatus, PcsFlowStateEnum.EMPTY.getCode()));
    }

    private SagaInstance lastAllocateSaga(Long orderId) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        return sagaService.getOne(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue())
                .eq(SagaInstance::getBusinessId, orderId)
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.ALLOCATE.getEventType())
                .eq(SagaInstance::getOrgId, orgId)
                .orderByDesc(SagaInstance::getId)
                .last("limit 1"));
    }

    /**
     * 驳回完成事务：按登记快照 CAS 回落审批与单据状态，与派发组终态同事务提交；
     * 已回落时幂等返回，恢复重试不会重复更新。
     *
     * @param context 登记时固化的完成上下文
     */
    public void completeReject(TransferOutReverseContext context) {
        WmsTransferOutOrder current = getById(context.getOrderId());
        if (current == null) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        if (PcsFlowStateEnum.REJECTED.getCode().equals(current.getApprovalStatus())) {
            return;
        }
        boolean updated = update(new LambdaUpdateWrapper<WmsTransferOutOrder>()
                .set(WmsTransferOutOrder::getApprovalStatus, PcsFlowStateEnum.REJECTED.getCode())
                .set(WmsTransferOutOrder::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(WmsTransferOutOrder::getOrderId, context.getOrderId())
                .eq(WmsTransferOutOrder::getOrderStatus, context.getOrderStatus())
                .eq(WmsTransferOutOrder::getApprovalStatus, context.getApprovalStatus()));
        if (!updated) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
    }

    /**
     * 组装取消未拣货分配请求（ALLOCATION_CANCEL，驳回或取消提交时执行）
     *
     * @param transferOutOrder  调拨出库单
     * @param outProductDetails 货源明细
     * @param user              当前用户
     * @param effectiveAt       事件冻结的库存生效时间
     * @return 取消分配请求
     */
    private WarehouseOperationReqDto<AllocationCancelReqDto> buildAllocationCancelRequest(
            WmsTransferOutOrder transferOutOrder, List<WmsTransferOutProductDetail> outProductDetails,
            SecurityUserInfo user, LocalDateTime effectiveAt) {
        AllocationCancelReqDto cancelData = new AllocationCancelReqDto();
        cancelData.setReservationBill(toReservationBill(transferOutOrder));
        cancelData.setExecutionBill(toExecutionBill(transferOutOrder));
        cancelData.setCancelReasonCode(TRANSFER_RELEASE_REASON);
        List<AllocationCancelItemDto> cancelItems = new ArrayList<>();
        for (WmsTransferOutProductDetail detail : outProductDetails) {
            AllocationCancelItemDto item = new AllocationCancelItemDto();
            item.setReservationBillProduct(toReservationBillProduct(detail));
            item.setExecutionBillProduct(toExecutionBillProduct(detail));
            item.setPdId(detail.getPdId());
            item.setSkuPdId(detail.getSkuPdId());
            item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
            item.setCancelQuantity(detail.getTransferCount());
            cancelItems.add(item);
        }
        cancelData.setCancelItems(cancelItems);
        WarehouseOperationReqDto<AllocationCancelReqDto> cancelRequest = new WarehouseOperationReqDto<>();
        cancelRequest.setOperationId(operationId("ERP-TRANSFER-OUT-CANCEL", transferOutOrder));
        cancelRequest.setOrgId(user.getOrgId());
        cancelRequest.setEffectiveAt(effectiveAt);
        cancelRequest.setData(cancelData);
        return cancelRequest;
    }

    /**
     * 组装释放占用请求（RESERVATION_RELEASE，取消分配成功后执行）
     *
     * @param transferOutOrder  调拨出库单
     * @param warehouse         来源仓库
     * @param outProductDetails 货源明细
     * @param user              当前用户
     * @param effectiveAt       事件冻结的库存生效时间
     * @return 释放占用请求
     */
    private WarehouseOperationReqDto<ReservationReleaseReqDto> buildReservationReleaseRequest(
            WmsTransferOutOrder transferOutOrder, SysWarehouse warehouse,
            List<WmsTransferOutProductDetail> outProductDetails,
            SecurityUserInfo user, LocalDateTime effectiveAt) {
        ReservationReleaseReqDto releaseData = new ReservationReleaseReqDto();
        releaseData.setReservationBill(toReservationBill(transferOutOrder));
        releaseData.setReleaseReasonCode(TRANSFER_RELEASE_REASON);
        List<ReservationReleaseItemDto> releaseItems = new ArrayList<>();
        for (WmsTransferOutProductDetail detail : outProductDetails) {
            ReservationReleaseItemDto item = new ReservationReleaseItemDto();
            item.setReservationBillProduct(toReservationBillProduct(detail));
            item.setPdId(detail.getPdId());
            item.setSkuPdId(detail.getSkuPdId());
            item.setWarehouseType(warehouse.getWarehouseType());
            item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
            item.setReleaseQuantity(detail.getTransferCount());
            releaseItems.add(item);
        }
        releaseData.setReleaseItems(releaseItems);
        WarehouseOperationReqDto<ReservationReleaseReqDto> releaseRequest = new WarehouseOperationReqDto<>();
        releaseRequest.setOperationId(operationId("ERP-TRANSFER-OUT-RELEASE", transferOutOrder));
        releaseRequest.setOrgId(user.getOrgId());
        releaseRequest.setEffectiveAt(effectiveAt);
        releaseRequest.setData(releaseData);
        return releaseRequest;
    }

    private void lockTransferOut(Long orderId) {
        if (!WmsTransferOrderOperateLockUtil.lock("out", orderId)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_LOCK);
        }
        WmsTransferOrderOperateLockUtil.unlockAfterTransaction("out", orderId);
    }

    private String operationId(String prefix, WmsTransferOutOrder order) {
        Date updateTime = order.getUpdateTime();
        return prefix + "-" + order.getOrderId() + "-" + (updateTime == null ? 0L : updateTime.getTime());
    }

    /**
     * 稳定生效时间：与操作号同取单据更新时间（提交/审核/撤回事务内刷新），
     * 重复回调摘要一致才能幂等复用；更新时间缺失属于数据完整性异常，直接拒绝并回滚业务事务。
     */
    private LocalDateTime effectiveAt(WmsTransferOutOrder order) {
        Date updateTime = order.getUpdateTime();
        if (updateTime == null) {
            log.error("调拨出库单更新时间为空，拒绝派发或登记 Saga，orderId={}", order.getOrderId());
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, order.getOrderCode());
        }
        return LocalDateTime.ofInstant(updateTime.toInstant(), ZoneId.systemDefault());
    }


    /**
     * 删除库存调拨出库单
     *
     * @param orderId 库存调拨出库单id
     * @return 删除是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteByOrderId(Long orderId) {
        WmsTransferOutOrder transferOutOrder = getTransferOutOrder(orderId);
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferOutOrder.getOrderStatus())) {
            return BaseResult.ofFail(WmsErrorCode.INVENTORY_TRANSFER_OUTBOUND_ORDER_CANNOT_BE_DELETED);
        }
        // 派发组未终态时禁止删除，避免完成事务 CAS 失败重试失去单据载体
        ensureNoActiveTransferOutDispatch(orderId);
        // 审核驳回后的单据业务上已回落到未提交（占用与分配已释放），先弃用流程再删除，
        // 与国内/出口/赠品等单据作废前调用 disable 的口径一致；审批中仍阻断删除
        if (PcsFlowStateEnum.REJECTED.getCode().equals(transferOutOrder.getApprovalStatus())) {
            BaseResult<Object> disableResult = processOperation.disable(orderId);
            if (!disableResult.isSuccess()) {
                return disableResult;
            }
        }
        // 提交审核的不能删除
        BaseResult<Object> checkProcessResult =
                processOperation.checkProcessStatusIsCanBeDel(Lists.newArrayList(orderId));
        if (!checkProcessResult.isSuccess()) {
            return checkProcessResult;
        }
        // 删除库存调拨出库单
        baseMapper.deleteById(orderId);

        //删除溯源记录
        orderTraceService.delete(orderId);
        // 删除库存调拨出库单 产品信息
        Map<String, Object> columnMap = new HashMap<>();
        columnMap.put("order_id", orderId);
        transferOutProductMapper.deleteByMap(columnMap);
        transferOutProductDetailService.remove(new LambdaQueryWrapper<WmsTransferOutProductDetail>()
                .in(WmsTransferOutProductDetail::getOrderId, orderId));
        return BaseResult.ofSuccess(Boolean.TRUE);
    }


    /**
     * 库存调拨出库单产品仓库仓位出库数量设置
     *
     * @param orderId         库存调拨出库单id
     * @param id              库存调拨出库单没个产品对应的主键id 不是产品id
     * @param productDetailVo 库存调拨出库单产品仓库仓位设置编辑入参
     * @return 编辑结果
     */
    public BaseResult<Boolean> setWarehousePosition(Long orderId, Long id,
                                                    WmsTransferOutProductDetailVo productDetailVo) {

        WmsTransferOutOrder transferOutOrder = getTransferOutOrder(orderId);
        // 已完成的库存调拨出库单不能编辑
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(transferOutOrder.getOrderStatus())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_INVENTORY_TRANSFER_OUTBOUND_ORDER_CANNOT_BE_EDITED);
        }
        // 库存调拨出库单产品信息
        WmsTransferOutProduct transferOutProduct = transferOutProductMapper.selectById(id);
        if (Objects.isNull(transferOutProduct)) {
            return BaseResult.ofFail(WmsErrorCode.PRODUCT_INFORMATION_OF_THE_TRANSFER_OUTBOUND_ORDER_DOES_NOT_EXIST);
        }
        List<WmsTransferOutProductDetail> productDetails = validPrdInventory(transferOutOrder,
                transferOutProduct, productDetailVo.getTransferOutProductDetails(), false);
        // 封装入库数据
        SecurityUserInfo user = SecurityUtil.getUser();
        for (WmsTransferOutProductDetail productDetail : productDetails) {
            productDetail.setId(IdWorker.getId());
            productDetail.setOrderId(orderId);
            productDetail.setOrgId(user.getOrgId());
        }
        // 先删除后插入
        transferOutProductDetailService.deleteByOrderIdAndSkuPdId(orderId, transferOutProduct.getSkuPdId());
        // 库存调拨出库单产品仓库仓位出库数量设置
        return BaseResult.ofSuccess(transferOutProductDetailService.saveBatch(productDetails));
    }

    /**
     * 校验产品仓位库存有效性。
     *
     * @param transferOutOrder   库存调拨出库单信息
     * @param transferOutProduct 库存调拨出库单产品信息
     * @param productDetails     产品仓位库存设置数值
     * @param validateInventory  是否校验库存并拆分批次；保存草稿传 false，提交传 true
     * @return 校验并拆分后的具体批次货源行
     */
    private List<WmsTransferOutProductDetail> validPrdInventory(WmsTransferOutOrder transferOutOrder,
                                                                 WmsTransferOutProduct transferOutProduct,
                                                                 List<WmsTransferOutProductDetail> productDetails,
                                                                 boolean validateInventory) {
        return normalizeProductDetails(transferOutOrder, transferOutProduct, productDetails, validateInventory);
    }


    /**
     * 批量校验产品仓位库存有效性
     *
     * @param transferOutOrder 库存调拨出库单
     */
    private List<WmsTransferOutProductDetail> batchValidPrdInventory(WmsTransferOutOrder transferOutOrder) {
        List<WmsTransferOutProductDetail> productDetails =
                transferOutProductDetailService.getOutProductDetailsByOrderId(transferOutOrder.getOrderId());
        if (CollUtil.isEmpty(productDetails)) {
            throw new ServiceException(WmsErrorCode.E44443);
        }
        validPrdDetail(productDetails);
        return productDetails;
    }

    /**
     * 提交时校验产品已调拨出库数量与计划调拨出库数量一致。
     *
     * <p>已调拨出库数量与详情页实时口径一致：按产品 + SKU 汇总仓位货源明细的调拨数量。
     * 已调拨数量少于计划时允许保存草稿但禁止提交，超出计划数量同样禁止提交，
     * 避免向 WMS 登记与计划调拨数量不符的占用分配量。</p>
     *
     * @param orderId        库存调拨出库单id
     * @param productDetails 已通过仓位库存校验的货源明细
     */
    private void validTransferCountMatchPlan(Long orderId, List<WmsTransferOutProductDetail> productDetails) {
        List<WmsTransferOutProduct> products = transferOutProductService.queryOutProductByOutOrderId(orderId);
        // 按产品 + SKU 汇总仓位明细调拨数量，与详情页已调拨出库数量的合计口径一致
        Map<String, BigDecimal> realCountMap = productDetails.stream()
                .collect(Collectors.groupingBy(
                        detail -> detail.getPdId() + ":" + detail.getSkuPdId(),
                        Collectors.mapping(WmsTransferOutProductDetail::getTransferCount,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
        for (WmsTransferOutProduct product : products) {
            BigDecimal planCount = Objects.requireNonNullElse(product.getPlanTransferCount(), BigDecimal.ZERO);
            BigDecimal realCount = realCountMap.getOrDefault(product.getPdId() + ":" + product.getSkuPdId(),
                    BigDecimal.ZERO);
            if (planCount.compareTo(realCount) != 0) {
                throw new ServiceException(WmsErrorCode.E44494, product.getProductName(), realCount, planCount);
            }
        }
    }

    /**
     * 提交前按 WMS 可占用量口径校验调出仓库维度库存。
     *
     * <p>复用 WMS checkReservableQuantity 只读查询并锚定调出仓库（warehouseId），按指定仓库范围的
     * 可分配货源口径校验（现存扣除过期批次与分配、拣货、锁定等占用；被盘点仓库的库存同样计入，盘点保护不影响可用口径；
     * 但指定被盘点仓库调拨出库会在动作 35 的 WMS 入口被整仓拦截并返回 51014），
     * 该口径与动作 35 写侧在同一仓库内拆分货源完全一致，须不小于产品行的计划调拨数量，不足时抛 E44492。
     * 仅按仓库类型组织维度聚合校验会放行「组织内其他仓库有库存、调出仓库不足」的提交，
     * 异步动作 35 必被 WMS 以 51007 拒绝并使调拨出库单滞留执行中。
     * 本校验后置于保存与仓位批次粒度校验执行：调拨数量超出仓位/批次可用数时优先返回 E44442 仓位级文案，
     * 仓库范围可分配量不足时才由 E44492 拦截；
     * 预检与异步占用登记之间存在时间窗，动作 35 写侧校验仍为权威闸门。</p>
     *
     * @param outOrderVo       调拨出库单提交入参
     * @param transferOutOrder 已存在的调拨出库单快照，可空；入参仓库为空时回退取其调出仓库
     */
    private void validWarehouseSubmitStock(WmsTransferOutOrderVo outOrderVo,
                                           WmsTransferOutOrder transferOutOrder) {
        // 1. 汇总需校验的产品行，与动作35一致按行比对可占用量
        List<WmsTransferOutProduct> products = CollUtil.emptyIfNull(outOrderVo.getProducts()).stream()
                .filter(product -> product != null && product.getSkuPdId() != null
                        && product.getPlanTransferCount() != null)
                .toList();
        Long outWarehouseId = Objects.nonNull(outOrderVo.getOutWarehouseId()) ? outOrderVo.getOutWarehouseId()
                : (Objects.nonNull(transferOutOrder) ? transferOutOrder.getOutWarehouseId() : null);
        if (products.isEmpty() || Objects.isNull(outWarehouseId)) {
            return;
        }
        // 2. 复用 WMS 可占用量校验，占用单据身份与动作35登记一致（调拨出库单自身，公共备货）
        SecurityUserInfo user = SecurityUtil.getUser();
        SysWarehouse warehouse = requireActiveWarehouse(outWarehouseId);
        Long orderId = Objects.nonNull(outOrderVo.getOrderId()) ? outOrderVo.getOrderId()
                : NumberConstants.LONG_ZERO;
        ReservationBillInfoDto reservationBill = new ReservationBillInfoDto();
        reservationBill.setReservationBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        reservationBill.setReservationBillId(orderId);
        reservationBill.setReservationBillCode(outOrderVo.getOrderCode());
        reservationBill.setReservationBillCreatorId(user.getUserId());
        ReservableQuantityCheckReqDto checkRequest = new ReservableQuantityCheckReqDto();
        checkRequest.setOrgId(user.getOrgId());
        // 调拨出库包含过期库存：预检与动作 35 占用登记写侧放行口径一致
        checkRequest.setIncludeExpiredInventory(true);
        List<ReservableQuantityCheckItemDto> items = new ArrayList<>();
        for (WmsTransferOutProduct product : products) {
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
            // 锚定调出仓库：动作 35 只在调出仓库内拆分货源，预检按同一仓库范围校验，防止组织维度跨仓聚合放行
            item.setWarehouseId(outWarehouseId);
            item.setStockUpType(NumberConstants.INTEGER_ZERO);
            item.setTargetReservationQuantity(product.getPlanTransferCount());
            items.add(item);
        }
        checkRequest.setItems(items);
        ReservableQuantityCheckRespDto checkResult =
                wmsInvRemoteQueryService.checkReservableQuantity(checkRequest);
        // 3. 指定调出仓库可分配量不足（或组织维度可占用量不足）时，抛出带需求文案的库存不足提示；
        // 提示数量优先取指定仓库可分配量，与动作 35 写侧货源拆分口径一致
        Map<Long, WmsTransferOutProduct> productBySku = products.stream()
                .collect(Collectors.toMap(WmsTransferOutProduct::getSkuPdId, product -> product,
                        (left, right) -> left));
        for (ReservableQuantityCheckItemRespDto item : checkResult.getItems()) {
            if (Boolean.TRUE.equals(item.getOrganizationEnough())
                    && Boolean.TRUE.equals(item.getSpecifiedRangeEnough())) {
                continue;
            }
            WmsTransferOutProduct product = productBySku.get(item.getSkuPdId());
            BigDecimal availableQty = Objects.requireNonNullElse(item.getSpecifiedRangeAllocatableQty(),
                    Objects.requireNonNullElse(item.getOrganizationReservableQty(), BigDecimal.ZERO));
            throw new ServiceException(WmsErrorCode.E44492,
                    Objects.nonNull(product) && StrUtil.isNotBlank(product.getProductName())
                            ? product.getProductName() : String.valueOf(item.getSkuPdId()),
                    availableQty.stripTrailingZeros().toPlainString());
        }
    }


    /**
     * 查询库存调拨出库单产品仓库仓位出库数量设置
     *
     * @param orderId 库存调拨出库单id
     * @param id      库存调拨出库单没个产品对应的主键id 不是产品id
     * @return 编辑结果
     */
    public BaseResult<List<WmsTransferOutProductDetail>> getWarehousePosition(Long orderId, Long id) {
        getTransferOutOrder(orderId);
        // 库存调拨出库单产品信息
        WmsTransferOutProduct transferOutProduct = transferOutProductMapper.selectById(id);
        if (Objects.isNull(transferOutProduct)) {
            return BaseResult.ofFail(WmsErrorCode.PRODUCT_INFORMATION_OF_THE_TRANSFER_OUTBOUND_ORDER_DOES_NOT_EXIST);
        }
        return BaseResult.ofSuccess(transferOutProductDetailService.getOutProductDetails(orderId, transferOutProduct.getSkuPdId()));
    }

    /**
     * 来源单据身份：调拨出库单
     *
     * @param transferOutOrder 调拨出库单
     * @return 来源单据
     */
    private BusinessBillInfoDto toSourceBill(WmsTransferOutOrder transferOutOrder) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        bill.setBusinessBillId(transferOutOrder.getOrderId());
        bill.setBusinessBillCode(transferOutOrder.getOrderCode());
        bill.setBusinessBillCreatorId(transferOutOrder.getCreateBy());
        return bill;
    }

    /**
     * 调拨链路的源头单据身份：源头即调拨出库单，与来源业务单据同一身份，直接复用。
     *
     * @param transferOutOrder 调拨出库单
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto toOriginSourceBill(WmsTransferOutOrder transferOutOrder) {
        OriginSourceBillInfoDto origin = new OriginSourceBillInfoDto();
        origin.setOriginSourceBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        origin.setOriginSourceBillId(transferOutOrder.getOrderId());
        origin.setOriginSourceBillCode(transferOutOrder.getOrderCode());
        origin.setOriginSourceBillCreatorId(transferOutOrder.getCreateBy());
        return origin;
    }

    /**
     * 在途来源单据身份：调拨出库单
     *
     * @param transferOutOrder 调拨出库单
     * @return 在途来源单据
     */
    private TransitBillInfoDto toTransitBill(WmsTransferOutOrder transferOutOrder) {
        TransitBillInfoDto bill = new TransitBillInfoDto();
        bill.setTransitBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        bill.setTransitBillId(transferOutOrder.getOrderId());
        bill.setTransitBillCode(transferOutOrder.getOrderCode());
        bill.setTransitBillCreatorId(transferOutOrder.getCreateBy());
        return bill;
    }

    /**
     * 占用单据身份：调拨出库单
     *
     * @param transferOutOrder 调拨出库单
     * @return 占用单据
     */
    private ReservationBillInfoDto toReservationBill(WmsTransferOutOrder transferOutOrder) {
        ReservationBillInfoDto bill = new ReservationBillInfoDto();
        bill.setReservationBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        bill.setReservationBillId(transferOutOrder.getOrderId());
        bill.setReservationBillCode(transferOutOrder.getOrderCode());
        bill.setReservationBillCreatorId(transferOutOrder.getCreateBy());
        return bill;
    }

    /**
     * 执行单据身份：调拨出库单（执行角色）
     *
     * @param transferOutOrder 调拨出库单
     * @return 执行单据
     */
    private ExecutionBillInfoDto toExecutionBill(WmsTransferOutOrder transferOutOrder) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        bill.setExecutionBillId(transferOutOrder.getOrderId());
        bill.setExecutionBillCode(transferOutOrder.getOrderCode());
        bill.setExecutionBillCreatorId(transferOutOrder.getCreateBy());
        return bill;
    }

    /**
     * 来源产品行身份：以货源明细行为稳定身份
     *
     * @param detail 货源明细
     * @return 来源产品行
     */
    private SourceBillProductInfoDto toSourceBillProduct(WmsTransferOutProductDetail detail) {
        SourceBillProductInfoDto product = new SourceBillProductInfoDto();
        product.setSourceBillPdId(detail.getId());
        product.setLineKey(detail.getLineKey());
        return product;
    }

    /**
     * 占用产品行身份：以货源明细行为稳定身份
     *
     * @param detail 货源明细
     * @return 占用产品行
     */
    private ReservationBillProductInfoDto toReservationBillProduct(WmsTransferOutProductDetail detail) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(detail.getId());
        product.setLineKey(detail.getLineKey());
        return product;
    }

    /**
     * 执行产品行身份：以货源明细行为稳定身份
     *
     * @param detail 货源明细
     * @return 执行产品行
     */
    private ExecutionBillProductInfoDto toExecutionBillProduct(WmsTransferOutProductDetail detail) {
        ExecutionBillProductInfoDto product = new ExecutionBillProductInfoDto();
        product.setExecutionBillPdId(detail.getId());
        product.setLineKey(detail.getLineKey());
        return product;
    }

    /**
     * 获取pcs提交参数
     *
     * @param outOrderVo 出库单
     * @param orderId    订单id
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(WmsTransferOutOrderVo outOrderVo, Long orderId) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(outOrderVo.getInstanceId());
        p.setFormId(orderId);
        p.setFormCode(outOrderVo.getOrderCode());
        p.setPreparedBy(outOrderVo.getCreateBy());
        p.setPreparedName(outOrderVo.getCreateName());
        p.setBillDate(outOrderVo.getOrderDate());
        p.setBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        p.setBizFormData(outOrderVo);
        return p;
    }

}
