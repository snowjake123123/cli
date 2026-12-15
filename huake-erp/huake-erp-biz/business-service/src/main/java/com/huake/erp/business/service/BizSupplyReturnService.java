package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.dao.BizSupplyReturnMapper;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.entity.BizSupplyReturnBatch;
import com.huake.erp.business.entity.BizSupplyReturnProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.CountryCurrencyEnum;
import com.huake.erp.business.service.wms.SupplyReturnSubmitDispatchCompletionService;
import com.huake.erp.business.service.wms.SupplyReturnSubmitDispatchContext;
import com.huake.erp.business.service.wms.SupplyReturnSubmitFailureSagaHandler;
import com.huake.erp.business.service.wms.SupplyReturnWmsRemoteService;
import com.huake.erp.business.vo.req.BizSupplyReturnListReq;
import com.huake.erp.business.vo.resp.BizSupplyReturnAllocatedBatchVo;
import com.huake.erp.business.vo.resp.BizSupplyReturnListResp;
import com.huake.erp.business.vo.resp.BizSupplyReturnVo;
import com.huake.erp.business.vo.resp.trace.BizPurchaseReturnTraceVo;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.BizOrderPreAuthorizeService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.ReqParamUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizOrderPreAuthorizeVo;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.SourceBillVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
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
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckItemRespDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckRespDto;
import com.huake.erp.wms.api.dto.ReserveAndBatchAllocateReqDto;
import com.huake.erp.wms.api.dto.ReserveAndBatchAllocateRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsReturnOutboundDeliveryProduct;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.enums.WmsSagaRouteEnum;
import com.huake.erp.wms.service.WmsBatchSwitchService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsReturnOutboundDeliveryService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.vo.req.WmsReturnOutboundDeliveryGenerateVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 采购/生产-退货单(BizSupplyReturn)表服务实现类
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Service("bizSupplyReturnService")
@FileObjTypeData(objType = {FileObjTypeEnum.PRODUCTION_RETURN_ORDER, FileObjTypeEnum.PURCHASE_RETURN_ORDER})
public class BizSupplyReturnService extends ServiceImpl<BizSupplyReturnMapper, BizSupplyReturn> implements IFileObjService {

    @Resource
    private BizSupplyReturnProductService bizSupplyReturnProductService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsReturnOutboundDeliveryService returnOutboundDeliveryService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;
    @Resource
    private BizSupplyReturnBatchService bizSupplyReturnBatchService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private SupplyReturnWmsRemoteService supplyReturnWmsRemoteService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private SagaExecutor dispatchExecutor;
    @Resource
    private BizOrderPreAuthorizeService preAuthorizeService;

    /**
     * 查询已完成的采购/生产-退货单
     *
     * @param sourceBillType 单据类型 42-采购退货单 43-生产退货单
     * @return 查询结果
     */
    public List<SourceBillVo> getCompletedSupplyReturns(Integer sourceBillType) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return baseMapper.getCompletedSupplyReturns(user.getOrgId(), sourceBillType);
    }

    /**
     * 列表-分页查询
     *
     * @param req 查询条件
     * @return 结果
     */
    public Page<BizSupplyReturnListResp> pageAll(BizSupplyReturnListReq req) {
        ReqParamUtil.format(req, BizSupplyReturnListResp.class);
        Page<BizSupplyReturnListResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        return baseMapper.pageAll(req, page);
    }

    /**
     * 删除
     *
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_UNSELECTED_DATA);
        }
        List<String> billCodeList = this.baseMapper.getCannotBeDelete(idList);
        if (CollUtil.isNotEmpty(billCodeList)) {
            throw new ServiceException(
                    BusinessCenterErrorCode.E39484,
                    CollUtil.join(billCodeList, StrPool.COMMA));
        }
        // 派发窗口期禁止删除：WMS 已按登记快照占用分配，删除草稿会使完成事务失去 ERP 锚点且无法修复。
        List<String> dispatchingCodeList = this.listByIds(idList).stream()
                .filter(bill -> !Boolean.TRUE.equals(bill.getDeleteFlag())
                        && isSupplyReturnType(bill.getBillType())
                        && sagaService.existsActiveSaga(bill.getBillType(), bill.getId()))
                .map(BizSupplyReturn::getBillCode)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(dispatchingCodeList)) {
            throw new ServiceException(
                    BusinessCenterErrorCode.E39724,
                    CollUtil.join(dispatchingCodeList, StrPool.COMMA));
        }
        bizSupplyReturnProductService.deleteAllByBill(idList);
        Long orgId = SecurityUtil.getUser().getOrgId();
        // 物理删除供应退货批次明细；删除资格仅由上方 SQL 判定。
        idList.forEach(billId -> bizSupplyReturnBatchService.getBaseMapper().deleteByBill(billId, orgId));
        this.baseMapper.update(new LambdaUpdateWrapper<BizSupplyReturn>()
                .in(BizSupplyReturn::getId, idList)
                .set(BizSupplyReturn::getDeleteFlag, true));
        //删除溯源记录
        orderTraceService.delete(idList);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(idList, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue());
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(idList, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue());
        return BaseResult.ofSuccess();
    }


    /**
     * 保存
     *
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(BizSupplyReturnVo req) {
        return doSave(req, false);
    }

    /**
     * 保存草稿，提交复用同一保存逻辑。
     *
     * <p>提交流程跳过活动派发组门禁：重复提交登记时按幂等摘要复用原派发组，属设计行为，
     * 不能被 E39724 拦截。</p>
     *
     * @param req        参数
     * @param submitFlow 是否提交流程内部调用
     * @return 结果
     */
    private BaseResult<Long> doSave(BizSupplyReturnVo req, boolean submitFlow) {
        BizSupplyReturn base = req.getBase();
        boolean isInsert = false;
        if (Objects.isNull(base.getId())) {
            // 新增
            isInsert = true;
            insertSet(base);
        } else {
            BizSupplyReturn persisted = validateSupplyReturnEditable(base.getId());
            if (!submitFlow) {
                validateNoActiveSubmitDispatch(persisted);
            }
            noChange(base);
            if (persisted != null) {
                // 主表 UPDATE 已由 noChange 将组织字段置空排除，不允许前端改写；
                // 但批次明细等子表落库仍依赖组织上下文，须从持久化行回填，
                // 否则批次行 org_id 为空且数据库列无默认值，插入直接失败
                base.setOrgId(persisted.getOrgId());
                base.setTenantId(persisted.getTenantId());
            }
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        base.setUpdateBy(user.getUserId());
        base.setUpdateName(user.getRealName());
        base.setUpdateTime(new Date());
        this.saveOrUpdate(req.getBase());

        List<BizSupplyReturnProduct> productList = req.getProductList();
        if (CollUtil.isNotEmpty(productList)) {
            productList.forEach(pd -> {
                pd.setBillId(base.getId());
                pd.setBillType(base.getBillType());
            });
            bizSupplyReturnProductService.saveForBill(base.getId(), productList);
        }
        if (CollUtil.isEmpty(productList) && !isInsert) {
            // 如果修改时没有产品信息，需要删除原有的产品
            bizSupplyReturnProductService.deleteAllByBill(Lists.newArrayList(base.getId()));
        }

        if (isInsert) {
            // 添加订单溯源
            addOrderTrace(base);
            //增加备注传递信息保存
            wmsOrderRemarkService.orderSaveAddRemark(base.getId(), base.getBillCode(), req.getWmsOrderRemark());
        }
        // 采购/生产退货单：保存供应退货批次明细（草稿）。
        if (Objects.equals(base.getBillType(), BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue())
                || Objects.equals(base.getBillType(), BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())) {
            bizSupplyReturnBatchService.saveBatches(base, productList, flattenBatchList(productList));
        }
        return BaseResult.ofSuccess(base.getId());
    }

    /**
     * 将产品行内三类批次展开为批次表保存结构。
     *
     * @param productList 已保存的产品行
     * @return 扁平批次列表
     */
    private List<BizSupplyReturnBatch> flattenBatchList(List<BizSupplyReturnProduct> productList) {
        List<BizSupplyReturnBatch> batches = new ArrayList<>();
        if (CollUtil.isEmpty(productList)) {
            return batches;
        }
        for (BizSupplyReturnProduct product : productList) {
            addProductBatches(batches, product, product.getNormBatchList(), WarehouseTypeEnum.STANDARD);
            addProductBatches(batches, product, product.getGiftBatchList(), WarehouseTypeEnum.GIVEAWAYS);
            addProductBatches(batches, product, product.getInferiorBatchList(), WarehouseTypeEnum.DEFECTIVE);
        }
        return batches;
    }

    private void addProductBatches(List<BizSupplyReturnBatch> target, BizSupplyReturnProduct product,
                                   List<BizSupplyReturnBatch> source, WarehouseTypeEnum warehouseType) {
        if (CollUtil.isEmpty(source)) {
            return;
        }
        for (BizSupplyReturnBatch batch : source) {
            batch.setProductId(product.getId());
            batch.setWarehouseType(warehouseType.getValue());
            target.add(batch);
        }
    }


    /**
     * 新增时初始化的字段
     *
     * @param base 基本信息
     */
    private void insertSet(BizSupplyReturn base) {
        if (CharSequenceUtil.isBlank(base.getSourceBillCode())) {
            throw new ServiceException(BusinessCenterErrorCode.E39429);
        }
        base.setId(IdWorker.getId());
        base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        base.setFlowState(PcsFlowStateEnum.EMPTY.getCode());
        base.setOutboundStatus(WmsOutboundStatusEnum.UN_OUTBOUND.getValue());
        base.setBillDate(new Date());

        SecurityUserInfo user = SecurityUtil.getUser();
        // 生成编码并校验
        if (Objects.equals(base.getBillType(), BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue())) {
            // 采购退货单
            base.setSourceBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
            base.setSourceBillTypeName(BizSourceBillTypeEnum.PURCHASE_ORDER.getDesc());
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PURCHASE_RETURN, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER,
                    base.getId(), base.getBillCode(), user.getOrgId(), user.getTenantId());
            base.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        } else if (Objects.equals(base.getBillType(), BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())) {
            // 生产退货单
            base.setSourceBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
            base.setSourceBillTypeName(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getDesc());
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCTION_RETURN, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER,
                    base.getId(), base.getBillCode(), user.getOrgId(), user.getTenantId());
            base.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        }
        if (Objects.isNull(base.getCurrencyId())) {
            base.setCurrencyId(Long.valueOf(CountryCurrencyEnum.CNY.getCurrencyId()));
            base.setCurrencyName(CountryCurrencyEnum.CNY.getCurrencyNameEn());
        }
        base.setCreateBy(user.getUserId());
        base.setCreateName(user.getRealName());
        base.setCreateTime(new Date());
        base.setOrgId(user.getOrgId());
        base.setDeleteFlag(false);
    }

    /**
     * 保存时不做变更的字段
     *
     * @param base 基本信息
     */
    private void noChange(BizSupplyReturn base) {
        base.setBillStatus(null);
        base.setFlowState(null);
        base.setOutboundStatus(null);
        base.setSourceBillType(null);
        base.setSourceBillTypeName(null);
        base.setBillDate(null);
        base.setCreateBy(null);
        base.setCreateName(null);
        base.setCreateTime(null);
        base.setOrgId(null);
    }

    /**
     * 添加订单溯源
     *
     * @param base 基本信息
     */
    private void addOrderTrace(BizSupplyReturn base) {
        // 采购退货单
        BizSourceBillTypeEnum orderType = BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER;
        if (Objects.equals(base.getBillType(), BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())) {
            // 生产退货单
            orderType = BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER;
        }
        wmsOrderTraceService.insert(orderType, base.getId(), base.getBillCode(), base.getSourceBillId());
    }

    /**
     * 详情查询
     *
     * @param id       主键
     * @param billType 供应退货单类型
     * @return 结果
     */
    public BaseResult<BizSupplyReturnVo> getDetail(Long id, Integer billType) {
        // 1. 校验单据存在、类型和当前组织，防止采购与生产详情入口串单。
        BizSupplyReturn base = detailBase(id, billType);
        boolean draft = Objects.equals(base.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue());
        boolean queryActualAllocation = isActualAllocationStatus(base.getBillStatus());
        // 2. 未完成挂载 ERP 草稿；执行中、已完成先只查产品，再挂载 WMS 实际分配。
        List<BizSupplyReturnProduct> productList = bizSupplyReturnProductService.listByBillWithReturnedCount(
                id, billType, draft, !queryActualAllocation);
        if (queryActualAllocation) {
            List<BizSupplyReturnAllocatedBatchVo> allocations =
                    bizSupplyReturnBatchService.queryAllocatedBatches(id, billType);
            bizSupplyReturnProductService.attachAllocatedBatchLists(base, productList, allocations);
        }

        BizSupplyReturnVo vo = new BizSupplyReturnVo();
        vo.setBase(base);
        vo.setProductList(productList);
        // 关闭批次组织三组批次行只保留数量，批次值置空；开关值不随详情下发
        boolean batchEnabled = batchSwitchService.enabled();
        if (!batchEnabled) {
            productList.forEach(this::clearProductBatchValues);
        }
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 批次关闭组织详情展示时清空产品行三组批次行与实际分配行的批次身份字段。
     */
    private void clearProductBatchValues(BizSupplyReturnProduct product) {
        clearBatchList(product.getNormBatchList());
        clearBatchList(product.getGiftBatchList());
        clearBatchList(product.getInferiorBatchList());
    }

    private void clearBatchList(List<BizSupplyReturnBatch> batches) {
        if (CollUtil.isEmpty(batches)) {
            return;
        }
        batches.forEach(row -> {
            row.setSystemBatchNo("");
            row.setExternalBatchNo("");
            row.setInboundBillCode(null);
            row.setInboundBillId(null);
            row.setInboundBillType(null);
            row.setInboundBillProductId(null);
        });
    }

    private BizSupplyReturn detailBase(Long id, Integer billType) {
        if (!JHLongUtil.isNotNullOrZero(id)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        BizSupplyReturn base = this.getById(id);
        if (base == null || Boolean.TRUE.equals(base.getDeleteFlag())
                || !Objects.equals(base.getBillType(), billType)
                || !Objects.equals(base.getOrgId(), simpleUser.getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        BizOrderPreAuthorizeVo authorizeVo = new BizOrderPreAuthorizeVo();
        authorizeVo.setCreateBy(base.getCreateBy());
        authorizeVo.setOrderId(base.getId());
        authorizeVo.setOrderType(base.getBillType());
        if (!Boolean.TRUE.equals(preAuthorizeService.checkCurrentMenu(authorizeVo))) {
            throw new ServiceException(BusinessCenterErrorCode.NO_PERMISSION_TO_VIEW_THIS_DOCUMENT);
        }
        return base;
    }

    private boolean isActualAllocationStatus(Integer billStatus) {
        return Objects.equals(billStatus, BizOrderStatusEnum.EXECUTE.getValue())
                || Objects.equals(billStatus, BizOrderStatusEnum.COMPLETED.getValue());
    }


    /**
     * 提交
     *
     * @param req 参数
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> submit(BizSupplyReturnVo req) {
        validateSupplyReturnSubmitStatus(req);
        BaseResult<Long> rs = doSave(req, true);
        if (!rs.isSuccess()) {
            return rs;
        }
        Long id = rs.getData();
        BizSupplyReturn base = this.getById(id);
        List<BizSupplyReturnProduct> productList = bizSupplyReturnProductService.listByBillWithReturnedCount(
                base.getId(), base.getBillType(), Objects.equals(base.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue()));
        if (CollUtil.isEmpty(productList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39430);
        }
        // 采购/生产退货统一按批次占用、指定批次分配并生成退货出库单。
        if (Objects.equals(base.getBillType(), BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue())
                || Objects.equals(base.getBillType(), BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())) {
            submitSupplyReturn(base, productList);
            return BaseResult.ofSuccess(base.getId());
        }
        throw new ServiceException(BusinessCenterErrorCode.E39430);
    }


    /**
     * 供应退货单提交：批次校验 -> 登记可靠派发组（WMS 按指定批次占用分配）-> 完成事务生成退货出库单。
     *
     * <p>RA 报文与生效时间在提交事务内一次固化，WMS 结果未知由恢复任务同 operationId 重试；
     * 全部成功后由完成事务置执行中并生成退货出库单，不再出现同步调用成功后本地失败无法恢复的情况。</p>
     *
     * @param base        供应退货单
     * @param productList 产品行
     */
    private void submitSupplyReturn(BizSupplyReturn base, List<BizSupplyReturnProduct> productList) {
        String lockKey = RedisDataKeyEnum.SUPPLY_RETURN_IS_OPERATING
                .getRealKey(base.getTenantId(), base.getOrgId(), base.getBillType(), base.getId());
        if (!RedisUtil.strSetIfAbsent(lockKey, "1", RedisDataKeyEnum.SUPPLY_RETURN_IS_OPERATING.getExpire())) {
            throw new ServiceException(BusinessCenterErrorCode.E39728);
        }
        try {
            BizSupplyReturn current = this.getById(base.getId());
            if (current == null || !Objects.equals(current.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.E39430);
            }
            // 1. 读取草稿批次行
            List<BizSupplyReturnBatch> batchRows = bizSupplyReturnBatchService.listByBill(base.getId());
            if (CollUtil.isEmpty(batchRows)) {
                throw new ServiceException(BusinessCenterErrorCode.E39722);
            }
            // 2. 重新现查 WMS 实收与历史已退，防止草稿保存后批次事实发生变化
            bizSupplyReturnBatchService.validateAndRefreshForSubmit(base, batchRows);
            // 3. 使用刷新后的事实校验数量、产品行和品级合计
            validateBatchRows(base, productList, batchRows);
            // 3.5 同步预检 WMS 可占用量与指定批次可分配量（复用 checkReservableQuantity，与动作 34 写侧同一口径）：
            // 确定性拒绝在登记派发组前拦截，避免提交成功后单据静默停留未完成；预检与异步派发之间
            // 存在时间窗，写侧校验仍为权威闸门
            validateReservableBeforeDispatch(base, productList, batchRows);
            // 4. 登记可靠派发组（动作 34 占用并按指定批次分配），提交事务提交后派发
            registerSubmitDispatch(current, batchRows);
        } finally {
            RedisUtil.delete(lockKey);
        }
    }

    /**
     * 供应退货提交登记可靠派发组：报文、操作号与生效时间在提交事务内一次固化，
     * 提交后同步派发一轮，异常交由恢复任务按原报文补偿。
     *
     * @param base      供应退货单
     * @param batchRows 校验刷新后的批次行
     */
    private void registerSubmitDispatch(BizSupplyReturn base, List<BizSupplyReturnBatch> batchRows) {
        if (base.getUpdateTime() == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, base.getBillCode());
        }
        // 与确定性操作号共同取提交事务内保存的业务版本，重复登记摘要保持稳定
        LocalDateTime effectiveAt = LocalDateTime.ofInstant(base.getUpdateTime().toInstant(),
                java.time.ZoneId.of("Asia/Shanghai"));
        WarehouseOperationReqDto<ReserveAndBatchAllocateReqDto> request =
                supplyReturnWmsRemoteService.buildReserveAndAllocateRequest(base, batchRows, effectiveAt);
        SagaStepCommand remoteStep = new SagaStepCommand();
        remoteStep.setStepNo(1);
        remoteStep.setStepType(SagaStepTypeEnum.REMOTE.getValue());
        remoteStep.setTargetService(WmsSagaRouteEnum.TARGET_SERVICE.getValue());
        remoteStep.setFactLevel(SagaFactLevelEnum.REVERSIBLE_ALLOCATION.getValue());
        remoteStep.setExecutorKey(WmsSagaRouteEnum.RESERVE_AND_BATCH_ALLOCATE.getValue());
        remoteStep.setQueryExecutorKey(WmsSagaRouteEnum.OPERATION_RESULT.getValue());
        remoteStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        // 动作 34 被 WMS 明确拒绝（可用量不足、批次事实变化等）时按业务失败终态关闭并释放门禁键，
        // 单据保持提交前状态，人工调整草稿后可取消提交重新校验
        remoteStep.setFailureHandlerKey(SupplyReturnSubmitFailureSagaHandler.HANDLER_KEY);
        remoteStep.setActionType(WmsActionTypeEnum.SUPPLY_RETURN_RESERVE_BATCH_ALLOCATE.getActionType());
        remoteStep.setRequest(request);
        SupplyReturnSubmitDispatchContext context = new SupplyReturnSubmitDispatchContext();
        context.setBillId(base.getId());
        context.setBillType(base.getBillType());
        context.setBatchQtySnapshot(batchRows.stream().collect(Collectors.toMap(
                BizSupplyReturnBatch::getId, row -> Objects.requireNonNullElse(row.getReturnQty(), BigDecimal.ZERO))));
        SagaRegisterCommand command = new SagaRegisterCommand();
        command.setBusinessEventType(SagaBusinessEventTypeEnum.SUBMIT.getEventType());
        command.setBusinessType(base.getBillType());
        command.setBusinessId(base.getId());
        command.setRootBusinessId(base.getId());
        command.setBusinessCode(base.getBillCode());
        command.setOldStateJson(JSON.toJSONString(context));
        SagaStepCommand completionStep = new SagaStepCommand();
        completionStep.setStepNo(2);
        completionStep.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        completionStep.setDependsOnStepNo(1);
        completionStep.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        completionStep.setHandlerKey(SupplyReturnSubmitDispatchCompletionService.HANDLER_KEY);
        completionStep.setHandlerPayload(JSON.toJSONString(context));
        command.setSteps(List.of(remoteStep, completionStep));
        SagaInstance saga = sagaService.register(command);
        SagaTransactionSupport.afterCommit(() -> dispatchExecutor.executeSaga(saga.getId()));
    }

    /**
     * 提交派发完成事务：批次行未被修改时 CAS 置执行中并生成退货出库单，
     * 与派发组终态在同一个事务中提交，恢复重试不会重复推进或重复生成。
     *
     * @param context     登记时固化的完成上下文
     * @param operationId 本次派发操作号
     * @param response    WMS 占用分配成功响应
     */
    public void completeSubmit(SupplyReturnSubmitDispatchContext context, String operationId,
                               ReserveAndBatchAllocateRespDto response) {
        // 1. 重读批次行并与登记快照比对，提交后完成前草稿被修改时拒绝完成，转人工处理
        List<BizSupplyReturnBatch> batchRows = bizSupplyReturnBatchService.listByBill(context.getBillId());
        validateBatchRowsUnchanged(context, batchRows);
        // 2. 逐行校验 WMS 占用、分配响应与登记批次行数量一致
        supplyReturnWmsRemoteService.validateReserveResponse(operationId, batchRows, response);
        // 3. CAS 置执行中：仅登记时未完成状态可推进，防止完成前单据被人工干预
        boolean updated = this.update(new LambdaUpdateWrapper<BizSupplyReturn>()
                .set(BizSupplyReturn::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .eq(BizSupplyReturn::getId, context.getBillId())
                .eq(BizSupplyReturn::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue()));
        if (!updated) {
            throw new ServiceException(BusinessCenterErrorCode.E39430);
        }
        // 4. 生成退货出库单：内部 existsBySourceOrder Guard 与数据库有效来源唯一键防重复生成
        createOutboundOrder(context.getBillId(), bizSupplyReturnProductService.listByBillWithReturnedCount(
                context.getBillId(), context.getBillType(), true));
    }

    /**
     * 完成事务比对当前批次行与登记快照一致，不一致抛出稳定错误交由恢复任务重试或转人工。
     */
    private void validateBatchRowsUnchanged(SupplyReturnSubmitDispatchContext context,
                                            List<BizSupplyReturnBatch> batchRows) {
        Map<Long, BigDecimal> snapshot = context.getBatchQtySnapshot();
        if (batchRows == null || batchRows.size() != snapshot.size()) {
            throw new ServiceException(BusinessCenterErrorCode.E39727, "");
        }
        for (BizSupplyReturnBatch row : batchRows) {
            BigDecimal expected = snapshot.get(row.getId());
            if (expected == null
                    || expected.compareTo(Objects.requireNonNullElse(row.getReturnQty(), BigDecimal.ZERO)) != 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39727, row.getSystemBatchNo());
            }
        }
    }

    /**
     * 供应退货单只允许未完成状态提交，避免重复请求再次占用或生成退货出库单。
     */
    private void validateSupplyReturnSubmitStatus(BizSupplyReturnVo req) {
        BizSupplyReturn requestBase = req.getBase();
        if (requestBase == null || requestBase.getId() == null) {
            return;
        }
        BizSupplyReturn persisted = this.getById(requestBase.getId());
        if (persisted != null
                && isSupplyReturnType(persisted.getBillType())
                && !Objects.equals(persisted.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39430);
        }
    }

    /**
     * 已存在的供应退货单只有未完成状态允许保存。
     *
     * @param billId 单据ID
     * @return 持久化的供应退货单，单据不存在时返回 null
     */
    private BizSupplyReturn validateSupplyReturnEditable(Long billId) {
        BizSupplyReturn persisted = this.getById(billId);
        if (persisted != null
                && isSupplyReturnType(persisted.getBillType())
                && !Objects.equals(persisted.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39729);
        }
        return persisted;
    }

    /**
     * 登记派发组非终态期间禁止编辑草稿：WMS 已按登记快照占用分配，
     * 草稿被改写会导致完成事务快照比对永久失败且无法自动修复，必须 fail-fast。
     *
     * @param persisted 持久化的供应退货单
     */
    private void validateNoActiveSubmitDispatch(BizSupplyReturn persisted) {
        if (persisted != null && isSupplyReturnType(persisted.getBillType())
                && sagaService.existsActiveSaga(persisted.getBillType(), persisted.getId())) {
            throw new ServiceException(BusinessCenterErrorCode.E39724, persisted.getBillCode());
        }
    }

    /**
     * 校验批次行：非零、不超可退、与产品行品级合计一致、无重复
     *
     * @param base        供应退货单
     * @param productList 产品行
     * @param batchRows   批次行
     */
    private void validateBatchRows(BizSupplyReturn base, List<BizSupplyReturnProduct> productList,
                                   List<BizSupplyReturnBatch> batchRows) {
        Map<Long, BizSupplyReturnProduct> productById = productList.stream()
                .filter(product -> Objects.nonNull(product.getId()))
                .collect(Collectors.toMap(BizSupplyReturnProduct::getId, Function.identity(), (left, right) -> {
                    throw new ServiceException(BusinessCenterErrorCode.E39721, left.getSkuPdCode());
                }));
        Set<String> rowKeys = new HashSet<>();
        Map<Long, BigDecimal> totalByProduct = new HashMap<>();
        for (BizSupplyReturnBatch row : batchRows) {
            if (Objects.equals(base.getBillType(), BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())
                    && !Objects.equals(row.getWarehouseType(), WarehouseTypeEnum.STANDARD.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.E39727, row.getWarehouseType());
            }
            String rowKey = row.getInboundBillProductId() + ":" + row.getWarehouseType() + ":"
                    + row.getSystemBatchNo() + ":" + row.getExternalBatchNo();
            if (!rowKeys.add(rowKey)) {
                throw new ServiceException(BusinessCenterErrorCode.E39726);
            }
            if (Objects.isNull(row.getReturnQty()) || row.getReturnQty().signum() <= 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39433, row.getSkuPdId());
            }
            if (NumberUtil.isGreater(
                    Objects.requireNonNullElse(row.getReturnedQty(), BigDecimal.ZERO).add(row.getReturnQty()),
                    Objects.requireNonNullElse(row.getInboundQty(), BigDecimal.ZERO))) {
                throw new ServiceException(BusinessCenterErrorCode.E39723, row.getSystemBatchNo());
            }
            BizSupplyReturnProduct product = productById.get(row.getProductId());
            if (Objects.isNull(product)) {
                throw new ServiceException(BusinessCenterErrorCode.E39721, row.getSkuPdId());
            }
            totalByProduct.merge(row.getProductId(), row.getReturnQty(), BigDecimal::add);
        }
        for (BizSupplyReturnProduct product : productList) {
            if (Objects.requireNonNullElse(totalByProduct.get(product.getId()), BigDecimal.ZERO).signum() <= 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39725, product.getSkuPdCode());
            }
        }
    }

    private boolean isSupplyReturnType(Integer billType) {
        return Objects.equals(billType, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue())
                || Objects.equals(billType, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue());
    }

    /**
     * 提交登记派发组前同步预检 WMS 可占用量与指定批次可分配量。
     *
     * <p>复用 WMS checkReservableQuantity 只读查询，占用/分配放行口径与动作 34 写侧完全一致
     * （含源头链路准入声明）；组织维度或指定批次任一不足即抛 E39730 阻断提交。
     * 预检与异步派发之间存在时间窗，写侧校验仍为权威闸门。</p>
     *
     * @param base        供应退货单
     * @param productList 退货单产品行（用于错误提示产品编码）
     * @param batchRows   已刷新的批次行
     */
    private void validateReservableBeforeDispatch(BizSupplyReturn base, List<BizSupplyReturnProduct> productList,
                                                  List<BizSupplyReturnBatch> batchRows) {
        ReservableQuantityCheckRespDto resp = wmsInvRemoteQueryService.checkReservableQuantity(
                supplyReturnWmsRemoteService.buildReservableCheckRequest(base, batchRows));
        Map<Long, String> skuCodeBySkuId = productList.stream()
                .filter(product -> Objects.nonNull(product.getSkuPdId()))
                .collect(Collectors.toMap(BizSupplyReturnProduct::getSkuPdId,
                        product -> Objects.requireNonNullElse(product.getSkuPdCode(), ""),
                        (left, right) -> left));
        for (ReservableQuantityCheckItemRespDto item : resp.getItems()) {
            // 组织维度必须充足；指定范围字段为 null 表示该行未携带批次条件，不参与判定
            boolean orgEnough = Boolean.TRUE.equals(item.getOrganizationEnough());
            boolean batchEnough = !Boolean.FALSE.equals(item.getSpecifiedRangeEnough());
            if (orgEnough && batchEnough) {
                continue;
            }
            throw new ServiceException(BusinessCenterErrorCode.E39730,
                    Objects.requireNonNullElse(skuCodeBySkuId.get(item.getSkuPdId()), item.getSkuPdId()));
        }
    }


    /**
     * 生成出库单
     *
     * @param id 退货单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void createOutboundOrder(Long id, List<BizSupplyReturnProduct> productList) {
        BizSupplyReturn base = this.getById(id);
        if (isSupplyReturnType(base.getBillType())
                && returnOutboundDeliveryService.existsBySourceOrder(base.getId(), base.getBillType(),
                base.getOrgId(), base.getTenantId())) {
            return;
        }
        WmsReturnOutboundDeliveryGenerateVo vo = new WmsReturnOutboundDeliveryGenerateVo();
        vo.setSourceOrderId(base.getId());
        vo.setSourceOrderType(base.getBillType());
        vo.setSourceOrderCode(base.getBillCode());
        vo.setSourceOrderPreparedBy(base.getCreateBy());
        vo.setSourceOrderPreparedName(base.getCreateName());
        // 生产退货获取当前供货商
        if (base.getBillType().equals(BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())) {
            BaseResult<BpSupplierArchivesBase> supplierArchivesBaseBaseResult = supplierArchivesService.findManufacturer();
            if (supplierArchivesBaseBaseResult.isSuccess()) {
                BpSupplierArchivesBase supplierArchivesBase = supplierArchivesBaseBaseResult.getData();
                base.setSupplierId(supplierArchivesBase.getSupplierId());
                base.setSupplierCode(supplierArchivesBase.getSupplierCode());
                base.setSupplierName(supplierArchivesBase.getSupplierName());
            }
        }
        vo.setSupplierId(base.getSupplierId());
        vo.setSupplierCode(base.getSupplierCode());
        vo.setSupplierName(base.getSupplierName());
        vo.setAddresserId(base.getCreateBy());
        vo.setAddresserName(base.getCreateName());
        if (Objects.isNull(base.getCurrencyId())) {
            vo.setCurrencyId(Long.valueOf(CountryCurrencyEnum.CNY.getCurrencyId()));
            vo.setCurrencyName(CountryCurrencyEnum.CNY.getCurrencyNameEn());
        } else {
            vo.setCurrencyId(base.getCurrencyId());
            vo.setCurrencyName(base.getCurrencyName());
        }
        List<BizOrderTransPlan> orderTransPlans = new ArrayList<>();
        // 运输方案
        BizOrderTransPlan tp = new BizOrderTransPlan();
        tp.setTransportationModeId(BizSchemeNameEnum.RETURN_ADDRESS.getValue());
        tp.setRecipient(base.getSupplierName());
        tp.setAddressee(base.getContactName());
        tp.setReceivingNumber(base.getReturnPhone());
        tp.setReceivingAddress(base.getReturnAddress());
        tp.setCurrencyId(vo.getCurrencyId());
        tp.setCurrencyName(vo.getCurrencyName());
        orderTransPlans.add(tp);
        // 获取采购/生产的源销售订单信息（仅一层上游）
//        List<WmsOrderTrace> saleOrders = orderTraceService.getFirst(id);
//        if (CollUtil.isNotEmpty(saleOrders) && (saleOrders.get(0).getOrderType().equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())
//                || saleOrders.get(0).getOrderType().equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()))) {
//            Object[] saleOrderInfo = getSaleCodeAndCreateBy(saleOrders.get(0));
//            vo.setSaleId(saleOrders.get(0).getOrderId());
//            vo.setSaleCode((String) saleOrderInfo[0]);
//            vo.setSaleCreateBy((Long) saleOrderInfo[1]);
//            vo.setSaleCreateName((String) saleOrderInfo[2]);
//        }
        if (base.getSourceBillType().equals(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())) {
            BizProductionOrderBase byId = productionOrderBaseService.getById(base.getSourceBillId());
            if (byId != null) {
                vo.setSaleId(byId.getSaleId());
                vo.setSaleCode(byId.getSaleCode());
                vo.setSaleCreateBy(byId.getSaleCreateBy());
                vo.setSaleCreateName(byId.getSaleCreateName());
                vo.setSaleType(byId.getSaleType());
            }
        } else if (base.getSourceBillType().equals(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            BizPurchaseOrderBase byId = purchaseQueryService.getById(base.getSourceBillId());
            if (byId != null) {
                vo.setSaleId(byId.getSaleOrderId());
                vo.setSaleCode(byId.getSaleOrderCode());
                vo.setSaleCreateBy(byId.getSaleOrderCreateBy());
                vo.setSaleCreateName(byId.getSaleOrderBy());
                vo.setSaleType(byId.getSaleOrderType());
            }
        }
        vo.setOrderTransPlans(orderTransPlans);
        // 构建出库单商品信息
        buildWmsOutboundDeliveryProduct(vo, base, productList);
        returnOutboundDeliveryService.generateOutboundSheet(vo);
    }

    /**
     * 选单
     *
     * @param reqVo 查询参数
     * @return 选单列表
     */
    public Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                         FmsApplyBillSelectBillReqVO reqVo) {
        return baseMapper.choiceBill(page, reqVo);
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<BizSupplyReturn> manages = this.list(new LambdaQueryWrapper<BizSupplyReturn>()
                .in(BizSupplyReturn::getId, ids));
        for (BizSupplyReturn info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getBillCode());
            model.setObjId(info.getId());
            codes.add(model);
        }
        return codes;
    }

    public List<BizSupplyReturn> getSupplyReturnsByPurchaseId(Long purchaseId) {
        LambdaQueryWrapper<BizSupplyReturn> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizSupplyReturn::getSourceBillId, purchaseId);
        wrapper.eq(BizSupplyReturn::getSourceBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        return list(wrapper);
    }

    /**
     * 查询采购订单退货轨迹
     *
     * @param purchaseIds 采购订单id
     * @return #{@link BizPurchaseReturnTraceVo}
     */
    public List<BizPurchaseReturnTraceVo> getPurchaseReturnsTrace(List<Long> purchaseIds) {
        return baseMapper.getSupplyReturnsByPurchaseId(purchaseIds);
    }

    private void buildWmsOutboundDeliveryProduct(WmsReturnOutboundDeliveryGenerateVo generateVo,
                                                 BizSupplyReturn base,
                                                 List<BizSupplyReturnProduct> productList) {
        Map<Long, BigDecimal> returnQtyByProduct = bizSupplyReturnBatchService.listByBill(base.getId()).stream()
                .collect(Collectors.groupingBy(BizSupplyReturnBatch::getProductId,
                        Collectors.reducing(BigDecimal.ZERO, BizSupplyReturnBatch::getReturnQty,
                                (left, right) -> left.add(Objects.requireNonNullElse(right, BigDecimal.ZERO)))));
        List<WmsReturnOutboundDeliveryProduct> products = Lists.newArrayList();
        for (BizSupplyReturnProduct supplyReturnProduct : productList) {
            WmsReturnOutboundDeliveryProduct returnOutboundDeliveryProduct = new WmsReturnOutboundDeliveryProduct();
            BeanUtil.copyProperties(supplyReturnProduct, returnOutboundDeliveryProduct);
            returnOutboundDeliveryProduct.setId(IdWorker.getId());
            returnOutboundDeliveryProduct.setReturnNum(
                    returnQtyByProduct.getOrDefault(supplyReturnProduct.getId(), BigDecimal.ZERO));
            returnOutboundDeliveryProduct.setTenantId(base.getTenantId());
            products.add(returnOutboundDeliveryProduct);
        }
        generateVo.setProductList(products);
    }

    /**
     * 获取销售订单单据编号、制单人、制单人名称
     *
     * @return [单据编号、制单人、制单人名称]
     */
    private Object[] getSaleCodeAndCreateBy(WmsOrderTrace orderTrace) {
        String saleCode = "";
        Long saleCreateBy = 0L;
        String saleCreateName = "";
        Long orderId = orderTrace.getOrderId();
        if (Objects.equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), orderTrace.getOrderType())) {
            // 内销订单
            BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(orderId);
            saleCode = domesticOrderBase.getOrderCode();
            saleCreateBy = domesticOrderBase.getPreparedBy();
            saleCreateName = domesticOrderBase.getPreparedName();
        }
        if (Objects.equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), orderTrace.getOrderType())) {
            // 出口订单
            BizExportOrderBase exportOrderBase = exportOrderBaseService.checkAndGetOrder(orderId);
            saleCode = exportOrderBase.getCode();
            saleCreateBy = exportOrderBase.getPreparedBy();
            saleCreateName = exportOrderBase.getPreparedName();
        }
        return new Object[]{saleCode, saleCreateBy, saleCreateName};
    }

}

