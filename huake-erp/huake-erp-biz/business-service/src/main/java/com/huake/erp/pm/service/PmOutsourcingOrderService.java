package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.util.StringUtils;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizLabelTypeEnum;
import com.huake.erp.business.enums.BizOrderComplateStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizDownstreamOrderGuardService;
import com.huake.erp.business.service.BizOrderDefinitionService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.business.vo.req.BizOrderTransPlanEditVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.service.BizLabelService;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizLabelAddVo;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmOutsourcingOrderMapper;
import com.huake.erp.pm.dao.PmOutsourcingPackingMaterialMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOrderPayment;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import com.huake.erp.pm.service.wms.OutsourcingAllocationQueryService;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderCoordinatorReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderMaterialUpsertVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderPageReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderProductUpsertVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderUpsertVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderBaseRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderMaterialDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderPageRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingWarehouseRespVo;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 委外订单-基础信息 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Service
@Slf4j
public class PmOutsourcingOrderService extends ServiceImpl<PmOutsourcingOrderMapper, PmOutsourcingOrder> {
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private PmOutsourcingOrderProductService pmOutsourcingOrderProductService;
    @Resource
    private PmOutsourcingOrderMaterialService pmOutsourcingOrderMaterialService;
    @Resource
    private PmOutsourcingOrderFinanceService pmOutsourcingOrderFinanceService;
    @Resource
    private PmOutsourcingOrderLogisticsService pmOutsourcingOrderLogisticsService;
    @Resource
    private PmOutsourcingOrderPaymentService pmOutsourcingOrderPaymentService;
    @Resource
    private BizOrderDefinitionService bizOrderDefinitionService;
    @Resource
    private PmOutsourcingOrderTradeService pmOutsourcingOrderTradeService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private BpSupplierArchivesService bpSupplierArchivesService;
    @Resource
    private OutsourcingAllocationQueryService outsourcingAllocationQueryService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private BizLabelService bizLabelService;
    @Resource
    private BizDownstreamOrderGuardService downstreamOrderGuardService;
    @Resource
    private PmOutsourcingPackingMaterialMapper outsourcingPackingMaterialMapper;

    /**
     * 委外订单-分页数据获取
     *
     * @param reqVo 查询条件
     * @return 分页数据
     */
    public BaseResult<Page<PmOutsourcingOrderPageRespVo>> page(PmOutsourcingOrderPageReqVo reqVo) {
        Page<PmOutsourcingOrderPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        setParam(reqVo, user);
        Page<PmOutsourcingOrderPageRespVo> result = baseMapper.page(page, reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        setUserName(result.getRecords(), locale);
        bizLabelService.setLabelByObjIds(result.getRecords(),
                PmOutsourcingOrderPageRespVo::getOrderId, BizLabelTypeEnum.ORDER_LABEL.getType(), "labels");
        return BaseResult.ofSuccess(result);
    }

    /**
     * 委外订单新增
     *
     * @param reqVo 请求参数
     * @return BaseResult<PmOutsourcingOrderDetailRespVo>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(PmOutsourcingOrderUpsertVo reqVo) {
        ErrorCodeModel errorCodeModel = checkData(reqVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        PmOutsourcingOrder order = getOrder(reqVo.getOrder(), user);
        save(order);
        bizLabelService.addTag(new BizLabelAddVo().withObjId(order.getOrderId())
                .withObjType(BizLabelTypeEnum.ORDER_LABEL.getType())
                .withLabels(reqVo.getLabels()));
        // 委外订单-产品信息增加
        pmOutsourcingOrderProductService.insertBatch(order, reqVo.getOrderProductList());

        // 委外订单 - 物料信息
        pmOutsourcingOrderMaterialService.insertBatch(order.getOrderId(), reqVo.getOrderMaterialList());

        // 委外订单 - 财务信息
        pmOutsourcingOrderFinanceService.insert(order.getOrderId(), reqVo.getFinance());

        // 委外订单 - 物流信息
        pmOutsourcingOrderLogisticsService.insert(order.getOrderId(), reqVo.getLogistics());

        // 委外订单-交易信息
        pmOutsourcingOrderTradeService.insert(order.getOrderId(), reqVo.getTrade());

        // 委外订单-付款信息
        pmOutsourcingOrderPaymentService.insertBatch(order.getOrderId(), reqVo.getPaymentList());

        // 付款方式
        bizOrderDefinitionService.upsert(order.getOrderId(), BizSourceBillTypeEnum.OUTSOURCING_ORDER, reqVo.getDefinition());

        // 费用信息
        handleCost(order.getOrderId(), reqVo.getCost());

        //附件信息
        sysFileService.updateFileRelated(reqVo.getFileReq(), order.getOrderId());

        // 获取运输方案信息新增
        BizOrderTransPlanCard bizOrderTransPlanCard = getOrderTransPlanCard(order);
        if (Objects.nonNull(bizOrderTransPlanCard)) {
            bizOrderTransPlanService.saveCardAndPlan(Collections.singletonList(bizOrderTransPlanCard));
        }

        // 增加溯源记录
        wmsOrderTraceService.insert(BizSourceBillTypeEnum.OUTSOURCING_ORDER, order.getOrderId(),
                order.getBillCode(), order.getSourceOrderId());

        // 增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(order.getOrderId(), order.getBillCode(), reqVo.getWmsOrderRemark());

        // 返回新单主键，供静默生成场景直接组装详情，避免通过溯源记录反查新单。
        return BaseResult.ofSuccess(order.getOrderId());
    }

    /**
     * 检查并获取委外订单
     *
     * @param orderId 委外订单id
     * @return 委外订单
     */
    public PmOutsourcingOrder checkAndGetOrder(Long orderId) {
        PmOutsourcingOrder pmOutsourcingOrder = getById(orderId);
        if (Objects.nonNull(pmOutsourcingOrder)) {
            return pmOutsourcingOrder;
        }
        throw new ServiceException(PmErrorCode.PM_OUTSOURCING_NOT_EXIST);
    }

    /**
     * 委外订单详情
     *
     * @param orderId 委外订单id
     * @return 委外订单详情
     */
    public BaseResult<PmOutsourcingOrderBaseRespVo> detail(Long orderId) {
        PmOutsourcingOrder pmOutsourcingOrder = checkAndGetOrder(orderId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (!Objects.equals(pmOutsourcingOrder.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(PmErrorCode.PM_OUTSOURCING_NOT_EXIST);
        }

        // 订单信息
        PmOutsourcingOrderBaseRespVo detail = new PmOutsourcingOrderBaseRespVo();
        detail.setOrder(getPmOutsourcingOrderDetailRespVo(pmOutsourcingOrder));

        // 委外订单-产品信息增加
        detail.setProductList(pmOutsourcingOrderProductService.getProductByOrderId(orderId));

        // 委外订单 - 物料信息
        detail.setMaterialList(pmOutsourcingOrderMaterialService.getPmOutsourcingMaterialStockPriceByOrderId(orderId));

        // 委外订单 - 财务信息
        detail.setFinance(pmOutsourcingOrderFinanceService.getFinanceByOrderId(orderId));

        // 委外订单 - 物流信息
        detail.setLogistics(pmOutsourcingOrderLogisticsService.getLogisticsByOrderId(orderId));

        // 委外订单-交易信息
        detail.setTrade(pmOutsourcingOrderTradeService.getTradeByOrderId(orderId));

        // 委外订单-付款信息
        detail.setPaymentList(pmOutsourcingOrderPaymentService.getPaymentByOrderId(orderId));

        // 释义信息
        detail.setDefinition(bizOrderDefinitionService.getDefinitionOrDefault(orderId));

        // 费用信息
        detail.setCosts(bizCostService.getCostListByBillId(orderId));

        //附件信息
        detail.setAttachments(fileRelatedSearchService.getFullFileByObjId(orderId));
        bizLabelService.setLabelByObjId(detail,
                orderId, BizLabelTypeEnum.ORDER_LABEL.getType(), "labels");
        return BaseResult.ofSuccess(detail);
    }

    /**
     * 委外订单修改
     *
     * @param reqVo 委外订单修改参数
     * @return BaseResult<PmOutsourcingOrderDetailRespVo
     **/

    @CancelOrderOperateCheck(objClass = PmOutsourcingOrder.class, ids = "#reqVo.order.orderId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingOrder.class, ids = "#reqVo.order.orderId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PmOutsourcingOrderBaseRespVo> edit(PmOutsourcingOrderUpsertVo reqVo) {
        ErrorCodeModel errorCodeModel = checkData(reqVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        PmOutsourcingOrder order = reqVo.getOrder();

        PmOutsourcingOrder pmOutsourcingOrder = checkAndGetOrder(order.getOrderId());

        // 校验是否可以修改
        errorCodeModel = checkOrderData(pmOutsourcingOrder, reqVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        PmOutsourcingOrder updOrder = new PmOutsourcingOrder();
        BeanUtils.copyProperties(order, updOrder);
        updOrder.setUpdateBy(user.getUserId());
        updOrder.setUpdateTime(new Date());
        updOrder.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        pmOutsourcingOrder.setCreateTime(null);
        pmOutsourcingOrder.setCreateBy(null);
        if (Objects.isNull(updOrder.getCooperationBy())) {
            updOrder.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        updateById(updOrder);
        bizLabelService.addTag(new BizLabelAddVo().withObjId(order.getOrderId())
                .withObjType(BizLabelTypeEnum.ORDER_LABEL.getType())
                .withLabels(reqVo.getLabels()));
        // 委外订单-产品信息增加
        pmOutsourcingOrderProductService.updateBatch(order, reqVo.getOrderProductList());

        // 委外订单 - 物料信息
        pmOutsourcingOrderMaterialService.updateBatch(order.getOrderId(), reqVo.getOrderMaterialList());

        // 委外订单 - 财务信息
        pmOutsourcingOrderFinanceService.edit(order.getOrderId(), reqVo.getFinance());

        // 委外订单 - 物流信息
        pmOutsourcingOrderLogisticsService.edit(order.getOrderId(), reqVo.getLogistics());

        // 委外订单-交易信息
        pmOutsourcingOrderTradeService.edit(order.getOrderId(), reqVo.getTrade());

        // 委外订单-付款信息
        pmOutsourcingOrderPaymentService.edit(order.getOrderId(), reqVo.getPaymentList());

        // 释义
        bizOrderDefinitionService.upsert(order.getOrderId(), BizSourceBillTypeEnum.OUTSOURCING_ORDER, reqVo.getDefinition());

        // 费用信息
        handleCost(order.getOrderId(), reqVo.getCost());

        //附件信息
        sysFileService.updateFileRelated(reqVo.getFileReq(), order.getOrderId());

        // 增加溯源记录
        if (order.getSource().equals(0)) {
            wmsOrderTraceService.delete(order.getOrderId());
            wmsOrderTraceService.insert(BizSourceBillTypeEnum.OUTSOURCING_ORDER, order.getOrderId(),
                    order.getBillCode(), order.getSourceOrderId());
        }
        wmsOrderTraceService.insert(BizSourceBillTypeEnum.OUTSOURCING_ORDER, order.getOrderId(),
                order.getBillCode(), order.getSourceOrderId());

        return BaseResult.ofSuccess();
    }

    /**
     * 委外订单删除
     *
     * @param orderIds 委外订单ID
     * @return BaseResult<Boolean>
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOrder.class, ids = "#orderIds", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingOrder.class, ids = "#orderIds")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> del(List<Long> orderIds) {
        //校验审核状态为未提交才可以删除
        List<PmOutsourcingOrder> orderBases =
                baseMapper.selectList(new LambdaQueryWrapper<PmOutsourcingOrder>()
                        .in(PmOutsourcingOrder::getOrderId, orderIds));
        if (ObjectUtil.notEqual(orderIds.size(), orderBases.size())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_DELETE);
        }

        if (orderBases.stream().anyMatch(order -> downstreamOrderGuardService.hasDownstream(order.getOrderId()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_HAS_DOWNSTREAM_CANNOT_DELETE);
        }

        // 存在自动流转的,不允许被删除 ps：取消上游生成不能删除逻辑 by leibingyang confimed
//        if (orderBases.stream().anyMatch(order -> order.getSource().equals(1))) {
//            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_AUTOMATIC_CIRCU_NOT_REMOVE);
//        }

        List<Integer> processStatus = orderBases.stream()
                .filter(item -> item.getFlowStatus().equals(PcsFlowStateEnum.PENDING.getCode())
                        || item.getFlowStatus().equals(PcsFlowStateEnum.AGREED.getCode())
                        || item.getFlowStatus().equals(PcsFlowStateEnum.EMPTY.getCode()))
                .map(PmOutsourcingOrder::getFlowStatus).toList();
        if (processStatus.contains(PcsFlowStateEnum.PENDING.getCode())
                || processStatus.contains(PcsFlowStateEnum.EMPTY.getCode())
                || processStatus.contains(PcsFlowStateEnum.AGREED.getCode())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_DEL_STATUS_ERROR);
        }

        this.removeBatchByIds(orderIds);

        // 更改当前节点为父节点的子级节点成为顶级节点
        wmsOrderTraceService.updateChildTraceParentId(orderIds);
        // 删除溯源记录
        wmsOrderTraceService.delete(orderIds);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(orderIds, BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        return BaseResult.ofSuccess();
    }

    /**
     * 委外订单变更协作人
     *
     * @param reqVo 委外订单信息
     * @return BaseResult<Boolean>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateBatchCoordinator(PmOutsourcingOrderCoordinatorReqVo reqVo) {
        List<PmOutsourcingOrder> result = Lists.newArrayList();
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(CommonErrorCode.OPERATE_IS_EMPTY_INVALID);
            }
            // 根据订单id获取订单信息
            List<PmOutsourcingOrder> orderBaseList = listByIds(reqVo.getOrderIds());
            result.addAll(orderBaseList);
        } else {
            PmOutsourcingOrderPageReqVo orderSelVo = reqVo.getReqVo();
            setParam(orderSelVo, user);
            Page<PmOutsourcingOrderPageRespVo> page = new Page<>(NumberConstants.INTEGER_ONE, Integer.MAX_VALUE);
            Page<PmOutsourcingOrderPageRespVo> pmOutsourcingOrderPageRespVoPage = baseMapper.page(page, orderSelVo);
            result.addAll(pmOutsourcingOrderPageRespVoPage.getRecords());
        }
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess();
        }
        List<Long> idList = result.stream().map(PmOutsourcingOrder::getOrderId).toList();
        return QuickSqlUtil.updateBatchCoordinator(baseMapper, idList, reqVo.getCooperationBy(), ColumnUtil.getFieldNameToUnderlineCase(PmOutsourcingOrder::getOrderId));
    }

    /**
     * 获取产品仓库仓位信息
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（2026-08-27 对齐拣配包装
     * allocation/detail）。委外订单物料行为 SKU 级，页签仅含当前物料行一个 SKU，
     * 每页签 `allocationItems` 承载明细行。拣配数量取该物料行下游已完成拣配单的
     * 确认拣配合计，尚无完成拣配时保持空由前端展示为"-"；发货数量不赋值
     * （新增/编辑发料单视角尚无出库概念）。</p>
     *
     * @param orderId    委外订单id
     * @param materialId 物料id
     * @return 仓库仓位信息
     */
    public BaseResult<PmOutsourcingWarehouseRespVo> queryPdInfoFromPosition(Long orderId, Long materialId) {
        PmOutsourcingOrder pmOutsourcingOrder = checkAndGetOrder(orderId);
        // 查询产品信息
        List<PmOutsourcingOrderMaterialDetailRespVo> materialList = pmOutsourcingOrderMaterialService.getPmOutsourcingMaterialByOrderId(orderId);
        materialList = materialList.stream().filter(materialTmp -> materialTmp.getMaterialId().equals(materialId)).toList();
        if (CollUtil.isEmpty(materialList)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_MATERIAL_NOT_EXIST);
        }

        Map<Long, List<AllocatedInventoryRespDto>> allocationsByLine = outsourcingAllocationQueryService
                .queryByMaterialLines(pmOutsourcingOrder,
                        materialList.stream().map(PmOutsourcingOrderMaterialDetailRespVo::getMaterialId).toList());
        if (allocationsByLine.isEmpty()) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_MATERIAL_PRODUCT_FREEZE_NOT_EXIST);
        }

        //获取产品档案sku信息
        List<Long> skuPdIds = materialList.stream().map(PmOutsourcingOrderMaterialDetailRespVo::getSkuPdId).toList();
        List<PdSkuPageVo> skuPageVos = pdInfoSkuService.getSkuInfoBySkuIds(skuPdIds);
        if (CollUtil.isEmpty(skuPageVos)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_MATERIAL_PRODUCT_SEL_ERROR);
        }
        Map<Long, String> supplierNameMap = skuPageVos.stream()
                .collect(Collectors.toMap(PdSkuPageVo::getSkuPdId, PdSkuPageVo::getSupplierName));
        // 组装"外层产品信息 + SKU 页签"结构（物料行为 SKU 级，仅含当前行一个页签）
        PmOutsourcingOrderMaterialDetailRespVo productSkuInfo = materialList.get(0);
        List<AllocatedInventoryRespDto> allocations = allocationsByLine.get(productSkuInfo.getMaterialId());
        if (CollUtil.isEmpty(allocations)) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_MATERIAL_PRODUCT_FREEZE_NOT_EXIST);
        }
        PmOutsourcingWarehouseRespVo result = new PmOutsourcingWarehouseRespVo();
        result.setPdId(productSkuInfo.getPdId());
        result.setPdCode(productSkuInfo.getPdCode());
        result.setPdCnName(productSkuInfo.getPdCnName());
        result.setMeterUnitName(productSkuInfo.getMeterUnitName());
        result.setOrderNum(productSkuInfo.getIssueMaterialQuantity());
        result.setSupplierName(supplierNameMap.get(productSkuInfo.getSkuPdId()));
        result.setSkuTabs(List.of(outsourcingAllocationQueryService.buildSkuTab(
                productSkuInfo.getSkuPdId(), productSkuInfo.getSkuPdCode(), allocations,
                outsourcingAllocationQueryService.batchManagementEnabled(),
                WmsAllocatedPositionUtil.toBaseDate(pmOutsourcingOrder.getUpdateTime()),
                PcsFlowStateEnum.pendingAfter(pmOutsourcingOrder.getFlowStatus()))));
        // 待分配数量按委外订单物料行的发料需求计算
        outsourcingAllocationQueryService.applyPosition(result, allocations,
                productSkuInfo.getIssueMaterialQuantity());
        // 拣配数量覆盖实时"已拣待发"口径：取该委外订单物料行下游已完成拣配单的确认拣配合计，
        // 尚无完成拣配时置空由前端展示为"-"（新增发料单尚未拣配的场景）
        BigDecimal pickedQuantity = outsourcingPackingMaterialMapper.sumCompletedSendNumByOrderMaterial(
                productSkuInfo.getMaterialId(), productSkuInfo.getSkuPdId());
        result.setPickedQuantity(pickedQuantity != null && pickedQuantity.compareTo(BigDecimal.ZERO) > 0
                ? pickedQuantity : null);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取运输方案信息
     *
     * @param orderId 委外订单id
     * @return 运输方案信息
     */
    public BaseResult<List<BizOrderTransPlanCard>> getTransPlanById(Long orderId) {
        PmOutsourcingOrder pmOutsourcingOrder = checkAndGetOrder(orderId);
        List<BizOrderTransPlanCard> transPlans = bizOrderTransPlanService.getTransPlanBySaleId(pmOutsourcingOrder.getOrderId(),
                Objects.equals(pmOutsourcingOrder.getBillStatus(), BizOrderStatusEnum.CANCELLED.getValue()));
        // 排序
        transPlans.sort(Comparator.comparing(BizOrderTransPlanCard::getCardId));
        return BaseResult.ofSuccess(transPlans);
    }

    /**
     * 修改运输方案信息
     *
     * @param transPlanEditVo 修改参数
     * @return 修改结果
     */
    public BaseResult<Object> editTransPlan(BizOrderTransPlanEditVo transPlanEditVo) {
        Long orderId = transPlanEditVo.getCards().stream().map(BizOrderTransPlanCard::getBillId).findFirst().orElse(0L);
        // 校验订单是否存在
        checkAndGetOrder(orderId);

        // 无运输方案新增一个默认为空的运输方案
        BizOrderTransPlanCard transPlanCard = bizOrderTransPlanService.getTransPlanByBillId(orderId);
        // 运输方案不能编辑
        if (Objects.nonNull(transPlanCard)) {
            if (BooleanUtil.isFalse(transPlanCard.getIsSaleOrderModifiable())) {
                return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_TRANS_EDIT_ERROR);
            }

            // 设置运输方案主键信息
            BizOrderTransPlan bizOrderTransPlan = transPlanCard.getTransPlans().stream().findFirst().orElse(null);
            List<BizOrderTransPlan> transPlanList = transPlanEditVo.getCards().stream().findFirst().map(BizOrderTransPlanCard::getTransPlans)
                    .stream().findFirst().orElse(null);
            if (Objects.nonNull(bizOrderTransPlan) && CollUtil.isNotEmpty(transPlanList)) {
                transPlanList.get(0).setId(bizOrderTransPlan.getId());
            }
        }

        List<BizOrderTransPlanCard> cards = transPlanEditVo.getCards();
        for (BizOrderTransPlanCard card : cards) {
            card.setIsSaleOrderBatchEdit(Boolean.TRUE);
            bizOrderTransPlanService.transPlanManage(card);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 设置参数
     *
     * @param reqVo 查询条件
     * @param user
     */
    public void setParam(PmOutsourcingOrderPageReqVo reqVo, SecurityUserInfo user) {
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
    }

    /**
     * 获取委外订单的发料状态
     *
     * @param orderId 委外订单id
     * @return 物料信息
     */
    public void updateOutsourcingIssueStatus(Long orderId) {
        PmOutsourcingOrder pmOutsourcingOrder = getById(orderId);
        if (Objects.isNull(pmOutsourcingOrder)) {
            return;
        }
        // 获取物料信息
        List<PmOutsourcingOrderMaterialDetailRespVo> materialList = pmOutsourcingOrderMaterialService.getPmOutsourcingMaterialByOrderId(orderId);
        if (materialList.stream().allMatch(item ->
                Objects.nonNull(item.getReceiveIssueMaterialQuantity()) && Objects.nonNull(item.getIssueMaterialQuantity())
                        && item.getReceiveIssueMaterialQuantity().compareTo(item.getIssueMaterialQuantity()) >= 0)) {
            pmOutsourcingOrder.setIssueMaterialStatus(BizOrderComplateStatusEnum.COMPLETED.getValue());
        } else if (materialList.stream().anyMatch(item -> Objects.nonNull(item.getReceiveIssueMaterialQuantity()) && item.getReceiveIssueMaterialQuantity().compareTo(BigDecimal.ZERO) > 0)) {
            pmOutsourcingOrder.setIssueMaterialStatus(BizOrderComplateStatusEnum.PARTIALLY_COMPLETED.getValue());
        }
        updateById(pmOutsourcingOrder);
    }

    /**
     * 更新委外订单状态
     *
     * @param outsourcingOrderBase 委外订单
     */
    public void updateOutsourcingStatus(PmOutsourcingOrder outsourcingOrderBase) {
        log.info("触发更新委外订单的状态：{}", JSON.toJSONString(outsourcingOrderBase));
        if (!Objects.equals(outsourcingOrderBase.getEntryStatus(), WmsEntryStatusEnum.IS_ENTRY.getEntryStatus())) {
            log.info("入库状态 != 已入库 单据状态不变");
            return;
        }
        if (!Objects.equals(outsourcingOrderBase.getPaymentStatus(), BizOrderComplateStatusEnum.COMPLETED.getValue())) {
            log.info("付款状态 != 已付款 单据状态不变");
            return;
        }
        LambdaUpdateWrapper<PmOutsourcingOrder> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingOrder>()
                .set(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(PmOutsourcingOrder::getUpdateTime, new Date())
                .eq(PmOutsourcingOrder::getOrderId, outsourcingOrderBase.getOrderId());
        update(updateWrapper);
    }

    /**
     * 根据源订单id获取委外订单(只获取自动生成的)
     *
     * @param sourceOrderId 源单id
     * @return 委外订单
     */
    public List<PmOutsourcingOrder> getOutsourcingOrderBySourceOrderId(Long sourceOrderId) {
        LambdaQueryWrapper<PmOutsourcingOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PmOutsourcingOrder::getSourceOrderId, sourceOrderId);
        wrapper.ne(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue());
        wrapper.ne(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.CLOSED.getValue());
        return super.list(wrapper);
    }

    /**
     * 根据多个源订单id批量获取委外订单(只获取自动生成的)
     *
     * @param sourceOrderIds 源单id集合
     * @return 委外订单
     */
    public List<PmOutsourcingOrder> getOutsourcingOrderBySourceOrderIds(List<Long> sourceOrderIds) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<PmOutsourcingOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(PmOutsourcingOrder::getSourceOrderId, sourceOrderIds);
        wrapper.ne(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue());
        wrapper.ne(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.CLOSED.getValue());
        return super.list(wrapper);
    }

    /**
     * 根据源订单id获取委外订单（含已作废/已关闭口径）。
     *
     * <p>作废冲销收尾反查下游时，级联事务已把委外订单翻成已作废，公用排除口径
     * 会恒查空误判纯库存出运，须用本口径（与采购/生产含作废版本对齐）。</p>
     *
     * @param sourceOrderId 源单id
     * @return 委外订单
     */
    public List<PmOutsourcingOrder> getOutsourcingBySourceOrderId(Long sourceOrderId) {
        LambdaQueryWrapper<PmOutsourcingOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PmOutsourcingOrder::getSourceOrderId, sourceOrderId);
        return super.list(wrapper);
    }

    /**
     * 委外订单新增时运输方案自动生成
     *
     * @param order 委外订单
     * @return 委外订单的运输方案
     */
    public BizOrderTransPlanCard getOrderTransPlanCard(PmOutsourcingOrder order) {
        if (Objects.isNull(order)) {
            return null;
        }
        // 运输方案卡片
        BizOrderTransPlanCard bizOrderTransPlanCard = new BizOrderTransPlanCard();
        bizOrderTransPlanCard.setCardId(IdWorker.getId());
        bizOrderTransPlanCard.setBillId(order.getOrderId());
        bizOrderTransPlanCard.setBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        bizOrderTransPlanCard.setBillCode(order.getBillCode());
        bizOrderTransPlanCard.setUpdateTime(new Date());
        bizOrderTransPlanCard.setOrgId(order.getOrgId());
        bizOrderTransPlanCard.setTenantId(order.getTenantId());
        bizOrderTransPlanCard.setIsFromSaleOrder(false);
        bizOrderTransPlanCard.setIsSaleOrderModifiable(true);

        // 运输方案
        BizOrderTransPlan bizOrderTransPlan = new BizOrderTransPlan();
        bizOrderTransPlan.setId(IdWorker.getId());
        bizOrderTransPlan.setCardId(bizOrderTransPlanCard.getCardId());
        bizOrderTransPlan.setTransportationModeId(0);
        bizOrderTransPlan.setRecipient(order.getSupplierName());

        // 收件人、收件邮箱、收件人电话  默认联系人的 信息
        List<SysContactVo> sysContactList = sysContactService.getContactAndFieldValueByModuleIds(Collections.singletonList(order.getSupplierId()));
        SysContactVo defaultContact = sysContactList.stream().filter(contact -> Objects.equals(DefaultStatusEnum.THE_DEFAULT.getKey(), contact.getIsDefault()))
                .findFirst().orElse(null);
        if (Objects.nonNull(defaultContact)) {
            bizOrderTransPlan.setAddressee(defaultContact.getContactName());
            bizOrderTransPlan.setReceivingMail(defaultContact.getCommonMail());

            // 设置收件电话
            defaultContact.getContactTypeList().stream().filter(contactType -> Objects.equals(ContactTypeCodeConstants.PHONE, contactType.getContactTypeCode()))
                    .findFirst().ifPresent(contactType -> bizOrderTransPlan.setReceivingNumber(contactType.getValue()));
        }

        List<BpSupplierArchivesDetails> bpSupplierArchivesDetails = bpSupplierArchivesService.selectDetailsBySupplierIds(Collections.singletonList(order.getSupplierId()));
        // 非生产单位的委外订单 收件地址 默认是供货商档案的生产地址
        if (!Objects.equals(order.getSourceOrderType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue()) && CollUtil.isNotEmpty(bpSupplierArchivesDetails)) {
            BpSupplierArchivesDetails detail = bpSupplierArchivesDetails.get(0);
            bizOrderTransPlan.setReceivingAddress(detail.getProductionAddress());
            bizOrderTransPlan.setPostalCode(detail.getPostCode());
        }
        bizOrderTransPlanCard.setTransPlans(Collections.singletonList(bizOrderTransPlan));
        return bizOrderTransPlanCard;
    }

    /**
     * 其他单据选单操作
     *
     * @param pageVO 查询条件
     * @return 符合条件的单子
     */
    public BaseResult<Page<PmOutsourcingOrder>> selectOrder(PageVO pageVO) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        LambdaQueryWrapper<PmOutsourcingOrder> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOrder>()
                .eq(PmOutsourcingOrder::getOrgId, user.getOrgId())
                .eq(PmOutsourcingOrder::getDeleteFlag, NormalDeleteEnum.NORMAL.getValue())
                .in(PmOutsourcingOrder::getFlowStatus,
                        CollUtil.toList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode()))
                .in(PmOutsourcingOrder::getBillStatus,
                        CollUtil.toList(BizOrderStatusEnum.CLOSED.getValue(), BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue()));
        if (CharSequenceUtil.isNotBlank(pageVO.getKeyword())) {
            queryWrapper.and(q -> q.like(PmOutsourcingOrder::getBillCode, pageVO.getKeyword())
                    .or().like(PmOutsourcingOrder::getSaleCode, pageVO.getKeyword())
                    .or().like(PmOutsourcingOrder::getPreparedName, pageVO.getKeyword())
                    .or().like(PmOutsourcingOrder::getSaleCreateName, pageVO.getKeyword()));
        }
        queryWrapper.orderByDesc(PmOutsourcingOrder::getCreateTime).orderByDesc(PmOutsourcingOrder::getOrderId);
        return BaseResult.ofSuccess(this.page(new Page<>(pageVO.getPageNum(), pageVO.getPageSize()), queryWrapper));
    }

    /**
     * 判断是否主单 从供货计划单生成的单据是主单，其他的都是非主单信息
     *
     * @param billId 下游单据的单据id
     * @return 是否主单
     */
    public boolean masterBill(Long billId) {
        // 通过订单朔源 查询委外订单信息
        List<WmsOrderTrace> wmsOrderTraces = wmsOrderTraceService.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                Lists.newArrayList(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue()), billId);

        if (CollUtil.isEmpty(wmsOrderTraces)) {
            return false;
        }
        Long tranceOrderId = wmsOrderTraces.get(0).getOrderId();
        PmOutsourcingOrder pmOutsourcingOrder = getById(tranceOrderId);
        if (Objects.isNull(pmOutsourcingOrder)) {
            return false;
        }

        // 判断是否是主单
        return Objects.equals(BizSourceBillTypeEnum.SUPPLY_PLAN.getValue(), pmOutsourcingOrder.getSourceOrderType());
    }

    /**
     * 设置用户名称
     *
     * @param records 数据列表
     * @param locale  语言版本
     */
    private void setUserName(List<PmOutsourcingOrderPageRespVo> records, Locale locale) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> userIdList = records.stream().map(PmOutsourcingOrderPageRespVo::getCreateBy).collect(Collectors.toList());
        userIdList.addAll(records.stream().map(PmOutsourcingOrderPageRespVo::getCooperationBy).toList());
        userIdList = userIdList.stream().distinct().toList();

        List<SysUser> sysUsersList = sysUserService.listByIds(userIdList);
        Map<Long, String> userNameMap = sysUsersList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));

        for (PmOutsourcingOrderPageRespVo r : records) {
            r.setCreateName(userNameMap.getOrDefault(r.getCreateBy(), StringUtils.EMPTY));
            if (Objects.equals(r.getCreateBy(), NumberConstants.LONG_MINUS_ONE)) {
                r.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
            r.setCooperationName(userNameMap.getOrDefault(r.getCooperationBy(), StringUtils.EMPTY));
        }
    }

    /**
     * 设置委外订单信息
     *
     * @param order 委外订单
     * @param user  用户信息
     * @return 委外订单
     */
    private PmOutsourcingOrder getOrder(PmOutsourcingOrder order, SecurityUserInfo user) {
        order.setOrderId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OUTSOURCING_ORDER,
                BizSourceBillTypeEnum.OUTSOURCING_ORDER, order.getOrderId(), order.getBillCode(), user.getOrgId(), user.getTenantId());
        order.setBillCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        order.setCreateBy(user.getUserId());
        order.setCreateTime(new Date());
        // 静默生成场景会提前设置来源为自动生成，手工新增才使用新建来源。
        if (Objects.isNull(order.getSource())) {
            order.setSource(0);
        }
        order.setOrgId(user.getOrgId());
        return order;
    }

    /**
     * 费用信息处理
     *
     * @param id   生产任务单主键id
     * @param cost 费用信息封装
     */
    private void handleCost(Long id, BizCostManageVo cost) {
        if (Objects.isNull(cost)) {
            return;
        }
        cost.setBillId(id);
        bizCostService.costManage(cost);
    }

    /**
     * 获取委外订单详情
     *
     * @param pmOutsourcingOrder 委外订单
     * @return 委外订单详情
     */
    private PmOutsourcingOrderDetailRespVo getPmOutsourcingOrderDetailRespVo(PmOutsourcingOrder pmOutsourcingOrder) {
        PmOutsourcingOrderDetailRespVo pmOutsourcingOrderDetailRespVo = new PmOutsourcingOrderDetailRespVo();
        BeanUtils.copyProperties(pmOutsourcingOrder, pmOutsourcingOrderDetailRespVo);
        List<Long> userIdList = Stream.of(pmOutsourcingOrder.getCreateBy(), pmOutsourcingOrder.getCooperationBy()).filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isNotEmpty(userIdList)) {
            List<SysUser> sysUsersList = sysUserService.listByIds(userIdList);
            Map<Long, String> userNameMap = sysUsersList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
            pmOutsourcingOrderDetailRespVo.setCreateName(userNameMap.getOrDefault(pmOutsourcingOrderDetailRespVo.getCreateBy(), StringUtils.EMPTY));
            if (Objects.equals(pmOutsourcingOrderDetailRespVo.getCreateBy(), NumberConstants.LONG_MINUS_ONE)) {
                pmOutsourcingOrderDetailRespVo.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
            }
            pmOutsourcingOrderDetailRespVo.setCooperationName(userNameMap.getOrDefault(pmOutsourcingOrderDetailRespVo.getCooperationBy(), StringUtils.EMPTY));
        }
        return pmOutsourcingOrderDetailRespVo;
    }


    /**
     * 校验数据
     *
     * @param reqVo 请求参数
     * @return 校验结果
     */
    private ErrorCodeModel checkData(PmOutsourcingOrderUpsertVo reqVo) {
        if (CollUtil.isNotEmpty(reqVo.getPaymentList())) {
            BigDecimal total = reqVo.getPaymentList().stream().map(PmOutsourcingOrderPayment::getPercentage)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (total.compareTo(NumberConstants.DECIMAL_ONE_HUNDRED) != 0) {
                return PmErrorCode.PM_OUTSOURCING_PAYMENT_RATIO_ERROR;
            }
        }

        List<PmOutsourcingOrderProductUpsertVo> orderProductList = reqVo.getOrderProductList();
        if (CollUtil.isNotEmpty(orderProductList)) {
            Map<Long, List<PmOutsourcingOrderProductUpsertVo>> productSkuPdIdMap = orderProductList.stream().collect(Collectors.groupingBy(PmOutsourcingOrderProductUpsertVo::getSkuPdId));
            if (productSkuPdIdMap.entrySet().stream().anyMatch(entry -> entry.getValue().size() > 1)) {
                return PmErrorCode.PM_OUTSOURCING_PRODUCT_ERROR;
            }
        }

        List<PmOutsourcingOrderMaterialUpsertVo> orderMaterialList = reqVo.getOrderMaterialList();
        if (CollUtil.isNotEmpty(orderMaterialList)) {
            Map<String, List<PmOutsourcingOrderMaterialUpsertVo>> skuIdBomIdMap = orderMaterialList.stream().collect(Collectors.groupingBy(PmOutsourcingOrderMaterialUpsertVo::getSkuBomKey));
            if (skuIdBomIdMap.entrySet().stream().anyMatch(entry -> entry.getValue().size() > 1)) {
                return PmErrorCode.PM_OUTSOURCING_MATERIAL_ERROR;
            }
        }

        return null;
    }

    /**
     * 校验当前单据信息
     *
     * @param pmOutsourcingOrder 委外订单
     * @param reqVo
     * @return 校验结果
     */
    private ErrorCodeModel checkOrderData(PmOutsourcingOrder pmOutsourcingOrder, PmOutsourcingOrderUpsertVo reqVo) {
        if (Objects.isNull(pmOutsourcingOrder)) {
            return PmErrorCode.PM_OUTSOURCING_NOT_EXIST;
        }
        List<Integer> flowStateList = Arrays.asList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.PENDING.getCode(), PcsFlowStateEnum.EMPTY.getCode());
        if (flowStateList.contains(pmOutsourcingOrder.getFlowStatus())) {
            return PmErrorCode.PM_OUTSOURCING_EDIT_FLOW_ERROR;
        }

        // 产品校验 自动流转的产品不能进行调整且数量不能小于初始数量
        if (Objects.equals(pmOutsourcingOrder.getSource(), 1)) {
            List<PmOutsourcingOrderProduct> dbProductList = pmOutsourcingOrderProductService.getProductByOrderId(pmOutsourcingOrder.getOrderId());
            if (dbProductList.size() != reqVo.getOrderProductList().size()) {
                return PmErrorCode.PM_OUTSOURCING_PRODUCT_NUM_ERROR;
            }

            // 校验产品初始化数量是否符合
            Map<Long, BigDecimal> productionNumMap = reqVo.getOrderProductList().stream().collect(Collectors.toMap(PmOutsourcingOrderProduct::getSkuPdId, PmOutsourcingOrderProduct::getProductionNum));
            for (PmOutsourcingOrderProduct dbProduct : dbProductList) {
                BigDecimal productionNum = productionNumMap.get(dbProduct.getSkuPdId());
                if (Objects.isNull(productionNum)) {
                    return PmErrorCode.PM_OUTSOURCING_PRODUCT_NUM_ERROR;
                }
                if (productionNum.compareTo(dbProduct.getSaleNum()) < 0) {
                    return PmErrorCode.PM_OUTSOURCING_PRODUCT_NUM_COMPARE_ERROR;
                }
            }

        }
        return null;
    }

    /**
     * 委外订单选单
     *
     * @param page  分页参数
     * @param reqVO 查询参数
     * @return 分页数据
     */
    public Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page, FmsApplyBillSelectBillReqVO reqVO) {
        return baseMapper.choiceBill(page, reqVO);
    }


}
