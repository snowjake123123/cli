package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizEcommerceOrderBaseMapper;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderProduct;
import com.huake.erp.business.entity.BizEcommerceOrderProductSku;
import com.huake.erp.business.enums.BizEcommerceOrderLogActionEnum;
import com.huake.erp.business.enums.BizEcommerceOrderTypeEnum;
import com.huake.erp.business.enums.BizOrderDeliveryDateTypeEnum;
import com.huake.erp.business.enums.BizOrderOutboundStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.business.vo.req.BizEcommerceOrderAddReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderBaseAdd;
import com.huake.erp.business.vo.req.BizEcommerceOrderCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderCostItemReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderEditReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderFinancialInfoVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderLogisticsInfoVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderPageReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderProcessReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderProductPageReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderProductReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderProductSkuReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderSkuListReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderUpsertVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderCoordinatorTargetVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderDetailVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderProductRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderSkuRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountResp;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.SysContactMapper;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 电商订单服务
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Service
public class BizEcommerceOrderService extends ServiceImpl<BizEcommerceOrderBaseMapper, BizEcommerceOrderBase> {

    private static final Long ONLINE_ORDER_COUNTRY_ID = 1L;
    private static final String ONLINE_ORDER_COUNTRY_NAME = "中国";

    @Resource
    private BizEcommerceOrderProductService bizEcommerceOrderProductService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private CrmCustomerBaseService customerBaseService;
    @Resource
    private CrmCustomerDetailService customerDetailService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;
    @Resource
    private SysContactMapper sysContactMapper;
    @Resource
    @Lazy
    private BizEcommerceOrderService selfService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private BizEcommerceOrderQueryService bizEcommerceOrderQueryService;
    @Resource
    private BizEcommerceOrderAmountService bizEcommerceOrderAmountService;
    @Resource
    private BizEcommerceOrderLogService bizEcommerceOrderLogService;
    @Resource
    private BizEcommerceOrderListLogService bizEcommerceOrderListLogService;
    @Resource
    @Lazy
    private BizEcommerceOrderProcessService bizEcommerceOrderProcessService;
    @Resource
    private EcommerceOrderReservationSagaService ecommerceOrderReservationSagaService;

    /**
     * 电商订单新增
     *
     * @param reqVo 新增入参
     * @return 订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> insert(BizEcommerceOrderAddReqVo reqVo) {
        return insert(reqVo, null);
    }

    private BaseResult<String> insert(BizEcommerceOrderAddReqVo reqVo, Long instanceId) {
        BaseResult<Object> checkResult = checkSaveReqVo(reqVo, false);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(checkResult.errorCode(), checkResult.getArgs());
        }
        BizEcommerceOrderUpsertVo upsertVo = buildUpsertVo(reqVo, instanceId);
        bizEcommerceOrderProductService.fillProductAmounts(upsertVo.getOrderProducts());
        BaseResult<String> saveResult = selfService.insert(upsertVo);
        if (!saveResult.isSuccess()) {
            return saveResult;
        }
        // 新建订单只记录主单创建日志，产品和费用初始明细不拆分写时间轴。
        bizEcommerceOrderAmountService.refreshOrderCostAndAmount(Long.valueOf(saveResult.getData()), reqVo.getOrderCosts(), false);
        return saveResult;
    }

    /**
     * 流程服务保存新增单据入口
     *
     * @param reqVo      新增入参
     * @param instanceId 流程id
     * @return 订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> insertForProcess(BizEcommerceOrderAddReqVo reqVo, Long instanceId) {
        return insert(reqVo, instanceId);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> insert(BizEcommerceOrderUpsertVo reqVo) {
        if (Objects.isNull(reqVo) || Objects.isNull(reqVo.getOrderBase())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (Boolean.FALSE.equals(reqVo.getIsTemp()) && CollUtil.isEmpty(reqVo.getOrderProducts())) {
            return BaseResult.ofFail(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
        }

        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        BizEcommerceOrderBase base = reqVo.getOrderBase();
        base.setOrderId(IdWorker.getId());
        base.setOrgId(simpleUser.getOrgId());
        if (!JHLongUtil.isNotNullOrZero(base.getPreparedBy())) {
            base.setPreparedBy(simpleUser.getUserId());
            base.setPreparedName(simpleUser.getRealName());
        }
        base.setIsTemp(Boolean.TRUE.equals(reqVo.getIsTemp()));
        if (Objects.isNull(base.getFlowStatus())) {
            base.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        if (Objects.isNull(base.getOrderStatus())) {
            base.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        if (Objects.isNull(base.getOutboundStatus())) {
            base.setOutboundStatus(BizOrderOutboundStatusEnum.UN_OUTBOUND.getValue());
        }
        if (Objects.isNull(base.getReceiptStatus())) {
            base.setReceiptStatus(BizReceiptStatusEnum.UN_RECEIPT.getValue());
        }
        if (Objects.isNull(base.getReceiptAmount())) {
            base.setReceiptAmount(BigDecimal.ZERO);
        }
        base.setOrderCode(generateBillCode(base, simpleUser));
        save(base);
        bizEcommerceOrderProductService.saveOrderProducts(base.getOrderId(), base.getOrderType(), reqVo.getOrderProducts(), reqVo.getIsTemp());
        saveOrderTrace(base);
        bizEcommerceOrderListLogService.recordListChange(null, base, BizOrderOperateTypeEnum.INSERT);
        bizEcommerceOrderLogService.recordOperationLog(base, BizEcommerceOrderLogActionEnum.CREATE);
        return BaseResult.ofSuccess(String.valueOf(base.getOrderId()));
    }

    /**
     * 电商订单修改
     *
     * @param reqVo 修改入参
     * @return 订单id
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizEcommerceOrderBase.class, ids = "#reqVo.orderBase.orderId")
    public BaseResult<String> edit(BizEcommerceOrderEditReqVo reqVo) {
        return edit(reqVo, null);
    }

    private BaseResult<String> edit(BizEcommerceOrderAddReqVo reqVo, Long instanceId) {
        return edit(reqVo, instanceId, false);
    }

    private BaseResult<String> editForSubmit(BizEcommerceOrderAddReqVo reqVo, Long instanceId) {
        return edit(reqVo, instanceId, true);
    }

    /**
     * 流程服务保存编辑单据入口
     *
     * @param reqVo      编辑入参
     * @param instanceId 流程id
     * @return 订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> editForProcess(BizEcommerceOrderAddReqVo reqVo, Long instanceId) {
        return edit(reqVo, instanceId);
    }

    /**
     * 流程服务提交链路保存已审核待提交单据入口
     *
     * @param reqVo      编辑入参
     * @param instanceId 流程id
     * @return 订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> editForSubmitProcess(BizEcommerceOrderAddReqVo reqVo, Long instanceId) {
        return editForSubmit(reqVo, instanceId);
    }

    private BaseResult<String> edit(BizEcommerceOrderAddReqVo reqVo, Long instanceId, boolean allowSubmittedEdit) {
        BaseResult<Object> checkResult = checkSaveReqVo(reqVo, true);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(checkResult.errorCode(), checkResult.getArgs());
        }
        BizEcommerceOrderUpsertVo upsertVo = buildUpsertVo(reqVo, instanceId);
        bizEcommerceOrderProductService.fillProductAmounts(upsertVo.getOrderProducts());
        return selfService.editWithLog(upsertVo, reqVo.getOrderCosts(), allowSubmittedEdit);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> editWithLog(BizEcommerceOrderUpsertVo reqVo,
                                          List<BizEcommerceOrderCostItemReqVo> orderCosts) {
        return editWithLog(reqVo, orderCosts, false);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> editWithLog(BizEcommerceOrderUpsertVo reqVo,
                                          List<BizEcommerceOrderCostItemReqVo> orderCosts,
                                          boolean allowSubmittedEdit) {
        BaseResult<String> saveResult = edit(reqVo, allowSubmittedEdit);
        if (!saveResult.isSuccess()) {
            return saveResult;
        }
        bizEcommerceOrderAmountService.refreshOrderCostAndAmount(Long.valueOf(saveResult.getData()), orderCosts, true);
        return saveResult;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> edit(BizEcommerceOrderUpsertVo reqVo) {
        return edit(reqVo, false);
    }

    private BaseResult<String> edit(BizEcommerceOrderUpsertVo reqVo, boolean allowSubmittedEdit) {
        if (Objects.isNull(reqVo) || Objects.isNull(reqVo.getOrderBase()) || !JHLongUtil.isNotNullOrZero(reqVo.getOrderBase().getOrderId())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (Boolean.FALSE.equals(reqVo.getIsTemp()) && CollUtil.isEmpty(reqVo.getOrderProducts())) {
            return BaseResult.ofFail(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
        }
        BizEcommerceOrderBase dbBase = getEditOrderBase(reqVo.getOrderBase().getOrderId());
        if (Objects.isNull(dbBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (ecommerceOrderReservationSagaService.isActive(dbBase.getOrderType(), dbBase.getOrderId())) {
            return BaseResult.ofFail(CommonErrorCode.FORBID_EDIT);
        }
        if (isSubmitted(dbBase) && (!allowSubmittedEdit || !isApprovedWaitingSubmit(dbBase))) {
            return BaseResult.ofFail(CommonErrorCode.FORBID_EDIT);
        }

        BizEcommerceOrderBase updateBase = reqVo.getOrderBase();
        updateBase.setOrderCode(CharSequenceUtil.isBlank(updateBase.getOrderCode()) ? dbBase.getOrderCode() : updateBase.getOrderCode());
        updateBase.setOrderType(Objects.nonNull(updateBase.getOrderType()) ? updateBase.getOrderType() : dbBase.getOrderType());
        updateBase.setOrgId(dbBase.getOrgId());
        updateBase.setIsTemp(Boolean.TRUE.equals(reqVo.getIsTemp()));
        updateBase.setFlowStatus(dbBase.getFlowStatus());
        updateBase.setOrderStatus(dbBase.getOrderStatus());
        if (Objects.isNull(updateBase.getOutboundStatus())) {
            updateBase.setOutboundStatus(dbBase.getOutboundStatus());
        }
        if (Objects.isNull(updateBase.getReceiptStatus())) {
            updateBase.setReceiptStatus(dbBase.getReceiptStatus());
        }
        if (Objects.isNull(updateBase.getReceiptAmount())) {
            updateBase.setReceiptAmount(dbBase.getReceiptAmount());
        }
        updateById(updateBase);
        bizEcommerceOrderLogService.recordOrderAreaChangeLogs(dbBase, updateBase);
        bizEcommerceOrderProductService.saveOrUpdateOrderProducts(updateBase.getOrderId(), updateBase.getOrderType(), reqVo.getOrderProducts(), reqVo.getIsTemp());
        refreshOrderTrace(updateBase);
        return BaseResult.ofSuccess(String.valueOf(updateBase.getOrderId()));
    }

    public void updateReceiptInfos(List<BizEcommerceOrderBase> updateEntityList) {
        baseMapper.updateReceiptInfos(updateEntityList);
    }

    public BaseResult<BizEcommerceOrderDetailVo> detail(Long id) {
        return bizEcommerceOrderQueryService.detail(id);
    }

    public BaseResult<Page<BizEcommerceOrderProductRespVo>> findProducts(BizEcommerceOrderProductPageReqVo reqVo) {
        return bizEcommerceOrderQueryService.findProducts(reqVo);
    }

    public BaseResult<Page<BizEcommerceOrderPageRespVo>> page(BizEcommerceOrderPageReqVo reqVo) {
        return bizEcommerceOrderQueryService.page(reqVo);
    }

    public BaseResult<BizSaleOrderProductCountResp> findListCorrelationQuantity(BizEcommerceOrderPageReqVo reqVo) {
        return bizEcommerceOrderQueryService.findListCorrelationQuantity(reqVo);
    }

    public BaseResult<Page<DeptIdName>> funnelDept(BizEcommerceOrderPageReqVo reqVo) {
        return bizEcommerceOrderQueryService.funnelDept(reqVo);
    }

    public BaseResult<Page<UserIdName>> creators(BizEcommerceOrderPageReqVo reqVo) {
        return bizEcommerceOrderQueryService.creators(reqVo);
    }

    public BaseResult<Page<UserIdName>> prepared(BizEcommerceOrderPageReqVo reqVo) {
        return bizEcommerceOrderQueryService.prepared(reqVo);
    }

    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizEcommerceOrderBase.class, ids = "#reqVo.orderInfo.orderBase.orderId")
    public BaseResult<Object> approve(BizEcommerceOrderProcessReqVo reqVo) {
        return bizEcommerceOrderProcessService.approve(reqVo);
    }

    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizEcommerceOrderBase.class, ids = "#reqVo.orderInfo.orderBase.orderId")
    public BaseResult<Object> submit(BizEcommerceOrderProcessReqVo reqVo) {
        return bizEcommerceOrderProcessService.submit(reqVo);
    }

    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizEcommerceOrderBase.class, ids = "#id")
    public BaseResult<Object> cancel(Long id) {
        return bizEcommerceOrderProcessService.cancel(id);
    }

    /**
     * 电商订单协作人批量调整
     *
     * @param reqVo 调整入参
     * @return 调整结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateBatchCoordinator(BizEcommerceOrderCoordinatorReqVo reqVo) {
        if (Objects.isNull(reqVo) || Objects.isNull(reqVo.getEditType())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        List<BizEcommerceOrderCoordinatorTargetVo> orderList;
        if (Objects.equals(reqVo.getEditType(), 1)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            BizEcommerceOrderPageReqVo pageReqVo = new BizEcommerceOrderPageReqVo();
            pageReqVo.setIds(reqVo.getOrderIds());
            if (Objects.nonNull(reqVo.getReqVo())) {
                // 勾选批量调整沿用当前列表权限范围
                pageReqVo.setPermissionScope(reqVo.getReqVo().getPermissionScope());
            }
            orderList = bizEcommerceOrderQueryService.listCoordinatorTargets(pageReqVo);
        } else {
            orderList = bizEcommerceOrderQueryService.listCoordinatorTargets(reqVo.getReqVo());
        }
        if (CollUtil.isEmpty(orderList)) {
            return BaseResult.ofSuccess();
        }

        for (BizEcommerceOrderCoordinatorTargetVo target : orderList) {
            selfService.updateCoordinatorForLog(target.getOrderId(), reqVo.getCooperationBy());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 协作人变更日志记录
     *
     * @param orderId       订单id
     * @param cooperationBy 协作人id
     * @return 处理结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateCoordinatorForLog(Long orderId, Long cooperationBy) {
        BizEcommerceOrderBase oldBase = getCoordinatorLogOrderBase(orderId);
        if (Objects.isNull(oldBase)) {
            return BaseResult.ofSuccess();
        }
        Long normalizedCooperationBy = JHLongUtil.isNotNullOrZero(cooperationBy) ? cooperationBy : null;
        if (Objects.equals(oldBase.getCooperationBy(), normalizedCooperationBy)) {
            return BaseResult.ofSuccess();
        }
        boolean updated = update(new LambdaUpdateWrapper<BizEcommerceOrderBase>()
                .set(BizEcommerceOrderBase::getCooperationBy, normalizedCooperationBy)
                .eq(BizEcommerceOrderBase::getOrderId, orderId));
        if (updated) {
            bizEcommerceOrderLogService.recordCoordinatorChangeLog(oldBase, normalizedCooperationBy);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 撤回审核后回写提交审计字段
     *
     * @param orderId    订单id
     * @param flowStatus 流程状态
     * @return 处理结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> clearSubmitAuditForLog(Long orderId, Integer flowStatus) {
        return bizEcommerceOrderProcessService.clearSubmitAuditForLog(orderId, flowStatus);
    }

    public PcsBizEventResult approved(Long formId) {
        return bizEcommerceOrderProcessService.approved(formId);
    }

    public PcsBizEventResult rejected(Long formId) {
        return bizEcommerceOrderProcessService.rejected(formId);
    }

    /**
     * 电商订单删除前置校验
     *
     * @param idList 订单id列表
     * @return 校验结果
     */
    public BaseResult<String> checkDelete(List<Long> idList) {
        BaseResult<List<BizEcommerceOrderBase>> checkResult = checkDeleteData(idList);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(checkResult.errorCode(), checkResult.getArgs());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 电商订单删除
     *
     * @param idList 订单id列表
     * @return 删除数量
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> del(List<Long> idList) {
        BaseResult<List<BizEcommerceOrderBase>> checkResult = checkDeleteData(idList);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(checkResult.errorCode(), checkResult.getArgs());
        }
        List<BizEcommerceOrderBase> orderList = checkResult.getData();
        if (CollUtil.isEmpty(orderList)) {
            return BaseResult.ofSuccess(0);
        }
        for (BizEcommerceOrderBase order : orderList) {
            bizEcommerceOrderProductService.removeOrderProducts(order.getOrderId(), order.getOrderType());
            bizEcommerceOrderListLogService.recordListDeleteChange(order);
            bizEcommerceOrderLogService.recordOperationLog(order, BizEcommerceOrderLogActionEnum.DELETE);
        }
        bizCostService.deleteByBillIds(orderList.stream().map(BizEcommerceOrderBase::getOrderId).toList());
        List<Long> orderIds = orderList.stream().map(BizEcommerceOrderBase::getOrderId).toList();
        boolean removed = removeByIds(orderIds);
        if (removed) {
            wmsOrderTraceService.delete(orderIds);
        }
        return BaseResult.ofSuccess(removed ? orderList.size() : 0);
    }

    public BaseResult<Map<Long, List<BizEcommerceOrderSkuRespVo>>> skuList(BizEcommerceOrderSkuListReqVo reqVo) {
        return bizEcommerceOrderQueryService.skuList(reqVo);
    }

    private boolean isSubmitted(BizEcommerceOrderBase base) {
        if (Objects.isNull(base)) {
            return false;
        }
        if (JHLongUtil.isNotNullOrZero(base.getOutboundBillId())) {
            return true;
        }
        if (Objects.equals(base.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())
            || Objects.equals(base.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            return true;
        }
        return Objects.equals(base.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
               || Objects.equals(base.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode());
    }

    /**
     * 已审批通过且尚未生成出库单的单据，允许提交链路内部保存本次表单差异。
     */
    private boolean isApprovedWaitingSubmit(BizEcommerceOrderBase base) {
        return Objects.nonNull(base)
               && !JHLongUtil.isNotNullOrZero(base.getOutboundBillId())
               && Objects.equals(base.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode());
    }

    /**
     * 查询编辑电商订单所需主表字段
     *
     * @param orderId 订单id
     * @return 订单主表
     */
    private BizEcommerceOrderBase getEditOrderBase(Long orderId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<BizEcommerceOrderBase>()
                .select(BizEcommerceOrderBase::getOrderId,
                        BizEcommerceOrderBase::getOrderCode,
                        BizEcommerceOrderBase::getOrderType,
                        BizEcommerceOrderBase::getOrderDate,
                        BizEcommerceOrderBase::getFlowStatus,
                        BizEcommerceOrderBase::getOrderStatus,
                        BizEcommerceOrderBase::getOutboundStatus,
                        BizEcommerceOrderBase::getReceiptStatus,
                        BizEcommerceOrderBase::getReceiptAmount,
                        BizEcommerceOrderBase::getOutboundBillId,
                        BizEcommerceOrderBase::getCustomerName,
                        BizEcommerceOrderBase::getCustomerUser,
                        BizEcommerceOrderBase::getCustomerNumber,
                        BizEcommerceOrderBase::getValidityPeriod,
                        BizEcommerceOrderBase::getDeliveryDateType,
                        BizEcommerceOrderBase::getDeliveryDate,
                        BizEcommerceOrderBase::getDay,
                        BizEcommerceOrderBase::getCurrencyName,
                        BizEcommerceOrderBase::getShippingTypeName,
                        BizEcommerceOrderBase::getPreparedBy,
                        BizEcommerceOrderBase::getPreparedName,
                        BizEcommerceOrderBase::getCooperationBy,
                        BizEcommerceOrderBase::getRemark,
                        BizEcommerceOrderBase::getAddressLabel,
                        BizEcommerceOrderBase::getCountryName,
                        BizEcommerceOrderBase::getProvinceName,
                        BizEcommerceOrderBase::getCityName,
                        BizEcommerceOrderBase::getDetailAddress,
                        BizEcommerceOrderBase::getBankAccountType,
                        BizEcommerceOrderBase::getAccountName,
                        BizEcommerceOrderBase::getBankAccount,
                        BizEcommerceOrderBase::getBankOfDeposit,
                        BizEcommerceOrderBase::getOrgId)
                .eq(BizEcommerceOrderBase::getOrderId, orderId));
    }

    /**
     * 查询列表状态记录所需主表字段
     *
     * @param orderId 订单id
     * @return 订单主表
     */
    private BizEcommerceOrderBase getListChangeOrderBase(Long orderId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<BizEcommerceOrderBase>()
                .select(BizEcommerceOrderBase::getOrderId,
                        BizEcommerceOrderBase::getOrderCode,
                        BizEcommerceOrderBase::getOrderType,
                        BizEcommerceOrderBase::getOrderStatus)
                .eq(BizEcommerceOrderBase::getOrderId, orderId));
    }

    /**
     * 查询协作人变更日志所需字段
     */
    private BizEcommerceOrderBase getCoordinatorLogOrderBase(Long orderId) {
        if (!JHLongUtil.isNotNullOrZero(orderId)) {
            return null;
        }
        return baseMapper.selectOne(new LambdaQueryWrapper<BizEcommerceOrderBase>()
                .select(BizEcommerceOrderBase::getOrderId,
                        BizEcommerceOrderBase::getCooperationBy)
                .eq(BizEcommerceOrderBase::getOrderId, orderId));
    }

    /**
     * 删除前统一校验，避免删除接口与前置校验接口口径不一致
     *
     * @param idList 订单id列表
     * @return 校验后的订单数据
     */
    private BaseResult<List<BizEcommerceOrderBase>> checkDeleteData(List<Long> idList) {
        List<Long> normalizedIdList = normalizeDeleteIdList(idList);
        if (CollUtil.isEmpty(normalizedIdList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        // 删除校验与删除动作仅依赖必要字段，避免整行查询
        List<BizEcommerceOrderBase> orderList = list(new LambdaQueryWrapper<BizEcommerceOrderBase>()
                .select(BizEcommerceOrderBase::getOrderId,
                        BizEcommerceOrderBase::getOrderCode,
                        BizEcommerceOrderBase::getOrderType,
                        BizEcommerceOrderBase::getPreparedBy,
                        BizEcommerceOrderBase::getCooperationBy,
                        BizEcommerceOrderBase::getOrderStatus,
                        BizEcommerceOrderBase::getFlowStatus)
                .in(BizEcommerceOrderBase::getOrderId, normalizedIdList));
        if (CollUtil.isEmpty(orderList) || orderList.size() != normalizedIdList.size()) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (orderList.stream().anyMatch(order -> ecommerceOrderReservationSagaService
                .isActive(order.getOrderType(), order.getOrderId()))) {
            return BaseResult.ofFail(CommonErrorCode.FORBID_EDIT);
        }
        // 删除权限口径：仅制单人及其上级，或协作人。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Set<Long> deletePreparedByScope = buildDeletePreparedByScope(simpleUser);
        boolean hasNoDeletePermission = orderList.stream()
                .anyMatch(order -> !hasDeletePermission(order, simpleUser.getUserId(), deletePreparedByScope));
        if (hasNoDeletePermission) {
            return BaseResult.ofFail(BusinessCenterErrorCode.ECOM_ORDER_DELETE_PERMISSION_DENIED);
        }
        if (orderList.stream().anyMatch(order -> !canDeleteByStatus(order))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.ECOM_ORDER_ONLY_DRAFT_DELETABLE);
        }
        return BaseResult.ofSuccess(orderList);
    }

    /**
     * 标准化删除订单id，避免重复id影响存在性校验。
     *
     * @param idList 原始订单id列表
     * @return 标准化后的订单id列表
     */
    private List<Long> normalizeDeleteIdList(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return Collections.emptyList();
        }
        return idList.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * 电商订单删除状态校验：仅未完成且未提交/审核驳回的单据允许删除。
     *
     * @param orderBase 订单
     * @return 是否允许删除
     */
    private boolean canDeleteByStatus(BizEcommerceOrderBase orderBase) {
        if (Objects.isNull(orderBase)) {
            return false;
        }
        if (!Objects.equals(orderBase.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            return false;
        }
        Integer flowStatus = orderBase.getFlowStatus();
        return Objects.isNull(flowStatus)
               || Objects.equals(flowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
               || Objects.equals(flowStatus, PcsFlowStateEnum.REJECTED.getCode())
               || Objects.equals(flowStatus, PcsFlowStateEnum.EMPTY.getCode());
    }

    /**
     * 构建电商订单删除制单人权限范围：本人及直属下属。
     *
     * @param simpleUser 当前用户
     * @return 制单人权限范围
     */
    private Set<Long> buildDeletePreparedByScope(SimpleUserInfo simpleUser) {
        Set<Long> deletePreparedByScope = new LinkedHashSet<>();
        if (Objects.isNull(simpleUser) || !JHLongUtil.isNotNullOrZero(simpleUser.getUserId())) {
            return deletePreparedByScope;
        }
        deletePreparedByScope.add(simpleUser.getUserId());
        Set<Long> subordinateIds = sysUserQueryService.selectUserAsLeader(simpleUser.getUserId(), simpleUser.getOrgId());
        if (CollUtil.isNotEmpty(subordinateIds)) {
            deletePreparedByScope.addAll(subordinateIds);
        }
        return deletePreparedByScope;
    }

    /**
     * 电商订单删除权限校验：仅制单人及其上级，或协作人可以删除。
     *
     * @param orderBase             订单
     * @param currentUserId         当前用户id
     * @param deletePreparedByScope 制单人权限范围
     * @return 是否有删除权限
     */
    private boolean hasDeletePermission(BizEcommerceOrderBase orderBase, Long currentUserId, Set<Long> deletePreparedByScope) {
        if (Objects.isNull(orderBase) || !JHLongUtil.isNotNullOrZero(currentUserId)) {
            return false;
        }
        if (Objects.equals(orderBase.getCooperationBy(), currentUserId)) {
            return true;
        }
        return JHLongUtil.isNotNullOrZero(orderBase.getPreparedBy())
               && CollUtil.isNotEmpty(deletePreparedByScope)
               && deletePreparedByScope.contains(orderBase.getPreparedBy());
    }

    /**
     * 保存前统一校验
     *
     * @param reqVo          保存入参
     * @param requireOrderId 是否强制要求订单id
     * @return 校验结果
     */
    private BaseResult<Object> checkSaveReqVo(BizEcommerceOrderAddReqVo reqVo, boolean requireOrderId) {
        if (Objects.isNull(reqVo) || Objects.isNull(reqVo.getOrderBase())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        BizEcommerceOrderBaseAdd orderBase = reqVo.getOrderBase();
        if (requireOrderId && !JHLongUtil.isNotNullOrZero(orderBase.getOrderId())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (!isValidOrderType(orderBase.getOrderType())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39571);
        }
        if (Boolean.TRUE.equals(reqVo.getIsTemp())) {
            return BaseResult.ofSuccess();
        }
        BaseResult<Object> baseCheckResult = checkSaveBase(orderBase, reqVo.getLogisticsInfo(), reqVo.getFinancialInfo());
        if (!baseCheckResult.isSuccess()) {
            return baseCheckResult;
        }
        if (CollUtil.isEmpty(reqVo.getOrderProducts())) {
            return BaseResult.ofFail(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
        }
        return bizEcommerceOrderProductService.checkProductSku(reqVo.getOrderProducts());
    }

    /**
     * 保存基本信息校验
     *
     * @param orderBase     基础信息
     * @param logisticsInfo 物流信息
     * @param financialInfo 财务信息
     * @return 校验结果
     */
    private BaseResult<Object> checkSaveBase(BizEcommerceOrderBaseAdd orderBase,
                                             BizEcommerceOrderLogisticsInfoVo logisticsInfo,
                                             BizEcommerceOrderFinancialInfoVo financialInfo) {
        if (Objects.isNull(orderBase)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (Objects.isNull(orderBase.getOrderDate())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39572);
        }
        if (Objects.isNull(orderBase.getValidityPeriod())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39573);
        }
        if (Objects.isNull(orderBase.getDeliveryDateType())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39574);
        }
        if (!JHLongUtil.isNotNullOrZero(orderBase.getCurrencyId())
            || CharSequenceUtil.isBlank(orderBase.getCurrencyName())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39578);
        }
        BizEcommerceOrderTypeEnum orderTypeEnum = BizEcommerceOrderTypeEnum.getByValue(orderBase.getOrderType());
        if (Objects.isNull(orderTypeEnum)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39571);
        }
        BizOrderDeliveryDateTypeEnum deliveryDateTypeEnum = BizOrderDeliveryDateTypeEnum.getByValue(orderBase.getDeliveryDateType());
        if (Objects.isNull(deliveryDateTypeEnum)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39575);
        }
        if (Objects.equals(deliveryDateTypeEnum, BizOrderDeliveryDateTypeEnum.SPECIFY_DATE)
            && Objects.isNull(orderBase.getDeliveryDate())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39576);
        }
        if (!Objects.equals(deliveryDateTypeEnum, BizOrderDeliveryDateTypeEnum.SPECIFY_DATE)
            && (Objects.isNull(orderBase.getDay()) || orderBase.getDay() <= 0)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39577);
        }
        if (Objects.equals(orderTypeEnum, BizEcommerceOrderTypeEnum.CROSS_BORDER_ORDER)) {
            if (Objects.isNull(logisticsInfo) || CharSequenceUtil.isBlank(logisticsInfo.getCountryName())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.E39580);
            }
        }
        if (Objects.nonNull(financialInfo)
            && JHLongUtil.isNotNullOrZero(financialInfo.getAccountId())
            && CharSequenceUtil.isBlank(financialInfo.getAccountName())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39581);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 按客户主档、详情和联系人补齐订单客户快照
     *
     * @param orderBase 订单主表
     */
    private void fillCustomerSnapshot(BizEcommerceOrderBase orderBase) {
        fillCustomerBaseSnapshot(orderBase);
        fillCustomerDetailSnapshot(orderBase);
        fillCustomerContactSnapshot(orderBase);
    }

    /**
     * 按客户主档补齐客户基础快照
     *
     * @param orderBase 订单主表
     */
    private void fillCustomerBaseSnapshot(BizEcommerceOrderBase orderBase) {
        if (Objects.isNull(orderBase)) {
            return;
        }
        Long customerId = orderBase.getCustomerId();
        if (!JHLongUtil.isNotNullOrZero(customerId)) {
            return;
        }
        CrmCustomerBase customerBase = customerBaseService.getOne(new LambdaQueryWrapper<CrmCustomerBase>()
                .select(CrmCustomerBase::getCustomerId, CrmCustomerBase::getCustomerCode,
                        CrmCustomerBase::getCustomerName, CrmCustomerBase::getCustomerShortName)
                .eq(CrmCustomerBase::getCustomerId, customerId));
        if (Objects.isNull(customerBase)) {
            return;
        }
        orderBase.setCustomerCode(customerBase.getCustomerCode());
        orderBase.setCustomerName(customerBase.getCustomerName());
        orderBase.setCustomerShortName(customerBase.getCustomerShortName());
        orderBase.setOriginalCustomerId(customerId);
    }

    /**
     * 按客户详情补齐客户国家和客户城市
     *
     * @param orderBase 订单主表
     */
    private void fillCustomerDetailSnapshot(BizEcommerceOrderBase orderBase) {
        if (Objects.isNull(orderBase)) {
            return;
        }
        Long customerId = orderBase.getCustomerId();
        if (!JHLongUtil.isNotNullOrZero(customerId)) {
            return;
        }
        CrmCustomerDetail customerDetail = customerDetailService.getOne(new LambdaQueryWrapper<CrmCustomerDetail>()
                .select(CrmCustomerDetail::getCustomerId, CrmCustomerDetail::getCountryName, CrmCustomerDetail::getCityName)
                .eq(CrmCustomerDetail::getCustomerId, customerId));
        if (Objects.isNull(customerDetail)) {
            return;
        }
        orderBase.setCustomerCountryName(customerDetail.getCountryName());
        orderBase.setCustomerCity(customerDetail.getCityName());
    }

    /**
     * 按联系人补齐联系人快照
     *
     * @param orderBase 订单主表
     */
    private void fillCustomerContactSnapshot(BizEcommerceOrderBase orderBase) {
        if (Objects.isNull(orderBase)) {
            return;
        }
        Long customerId = orderBase.getCustomerId();
        Long customerUserId = orderBase.getCustomerUserId();
        if (!JHLongUtil.isNotNullOrZero(customerId) || !JHLongUtil.isNotNullOrZero(customerUserId)) {
            return;
        }
        SysContact contact = sysContactMapper.getSimpleContactOne(customerUserId);
        if (Objects.isNull(contact) || !Objects.equals(contact.getModuleId(), customerId)) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<ContactTypeFiledValue> contactTypeList = contactTypeFiledValueService.list(new LambdaQueryWrapper<ContactTypeFiledValue>()
                .select(ContactTypeFiledValue::getContactId, ContactTypeFiledValue::getAuxId,
                        ContactTypeFiledValue::getContactTypeCode, ContactTypeFiledValue::getValue)
                .eq(ContactTypeFiledValue::getContactId, customerUserId)
                .eq(ContactTypeFiledValue::getOrgId, simpleUser.getOrgId())
                .eq(ContactTypeFiledValue::getContactTypeCode, ContactTypeCodeConstants.PHONE)
                .orderByDesc(ContactTypeFiledValue::getAuxId));
        orderBase.setCustomerUser(contact.getContactName());
        orderBase.setCustomerNumber(getCustomerPhone(contactTypeList));
    }

    /**
     * 获取联系人手机号
     *
     * @param contactTypeList 联系方式列表
     * @return 手机号
     */
    private String getCustomerPhone(List<ContactTypeFiledValue> contactTypeList) {
        if (CollUtil.isEmpty(contactTypeList)) {
            return "";
        }
        return contactTypeList.stream()
                .map(ContactTypeFiledValue::getValue)
                .filter(CharSequenceUtil::isNotBlank)
                .findFirst()
                .orElse("");
    }

    /**
     * 新请求结构转内部保存结构
     *
     * @param reqVo      保存入参
     * @param instanceId 流程id
     * @return 内部保存对象
     */
    private BizEcommerceOrderUpsertVo buildUpsertVo(BizEcommerceOrderAddReqVo reqVo, Long instanceId) {
        BizEcommerceOrderUpsertVo upsertVo = new BizEcommerceOrderUpsertVo();
        upsertVo.setIsTemp(reqVo.getIsTemp());
        upsertVo.setOrderBase(buildSaveBase(reqVo, instanceId));
        upsertVo.setOrderProducts(convertOrderProducts(reqVo.getOrderProducts()));
        return upsertVo;
    }

    /**
     * 组装保存主表
     *
     * @param reqVo      保存入参
     * @param instanceId 流程id
     * @return 主表数据
     */
    private BizEcommerceOrderBase buildSaveBase(BizEcommerceOrderAddReqVo reqVo, Long instanceId) {
        BizEcommerceOrderBase saveBase = new BizEcommerceOrderBase();
        BeanUtil.copyProperties(reqVo.getOrderBase(), saveBase);
        fillCustomerSnapshot(saveBase);
        if (Objects.nonNull(reqVo.getLogisticsInfo())) {
            BeanUtil.copyProperties(reqVo.getLogisticsInfo(), saveBase);
        }
        fillOnlineOrderCountry(saveBase);
        if (Objects.nonNull(reqVo.getFinancialInfo())) {
            BeanUtil.copyProperties(reqVo.getFinancialInfo(), saveBase);
        }
        if (JHLongUtil.isNotNullOrZero(instanceId)) {
            saveBase.setInstanceId(instanceId);
        }
        saveBase.setIsTemp(Boolean.TRUE.equals(reqVo.getIsTemp()));
        return saveBase;
    }

    /**
     * 在线订单物流国家固定为中国
     *
     * @param saveBase 主表数据
     */
    private void fillOnlineOrderCountry(BizEcommerceOrderBase saveBase) {
        if (Objects.isNull(saveBase)
            || !Objects.equals(saveBase.getOrderType(), BizEcommerceOrderTypeEnum.ONLINE_ORDER.getValue())) {
            return;
        }
        saveBase.setCountryId(ONLINE_ORDER_COUNTRY_ID);
        saveBase.setCountryName(ONLINE_ORDER_COUNTRY_NAME);
    }

    /**
     * 转换产品入参
     *
     * @param orderProducts 产品入参
     * @return 产品实体
     */
    private List<BizEcommerceOrderProduct> convertOrderProducts(List<BizEcommerceOrderProductReqVo> orderProducts) {
        if (CollUtil.isEmpty(orderProducts)) {
            return Collections.emptyList();
        }
        List<BizEcommerceOrderProduct> result = new ArrayList<>(orderProducts.size());
        for (BizEcommerceOrderProductReqVo productReqVo : orderProducts) {
            if (Objects.isNull(productReqVo)) {
                continue;
            }
            BizEcommerceOrderProduct product = new BizEcommerceOrderProduct();
            BeanUtil.copyProperties(productReqVo, product);
            product.setOffShelfFlagSnapshot(productReqVo.getOffShelfFlag());
            product.setSkuList(convertOrderProductSkus(productReqVo.getSkuList()));
            result.add(product);
        }
        return result;
    }

    /**
     * 转换产品SKU入参
     *
     * @param skuReqVos SKU入参
     * @return SKU实体
     */
    private List<BizEcommerceOrderProductSku> convertOrderProductSkus(List<BizEcommerceOrderProductSkuReqVo> skuReqVos) {
        if (CollUtil.isEmpty(skuReqVos)) {
            return Collections.emptyList();
        }
        List<BizEcommerceOrderProductSku> result = new ArrayList<>(skuReqVos.size());
        for (BizEcommerceOrderProductSkuReqVo skuReqVo : skuReqVos) {
            if (Objects.isNull(skuReqVo)) {
                continue;
            }
            BizEcommerceOrderProductSku sku = new BizEcommerceOrderProductSku();
            BeanUtil.copyProperties(skuReqVo, sku);
            sku.setSkuPdId(skuReqVo.getSkuPdId());
            // 电商订单SKU备货方式暂固定为库存，当前阶段不支持前端修改。
            sku.setStockType(BizPdStockUpEnum.REPERTORY.getStockUp());
            result.add(sku);
        }
        return result;
    }

    /**
     * 判断订单类型是否合法
     *
     * @param orderType 订单类型
     * @return 是否合法
     */
    private boolean isValidOrderType(Integer orderType) {
        return Objects.nonNull(BizEcommerceOrderTypeEnum.getByValue(orderType));
    }

    private String generateBillCode(BizEcommerceOrderBase base, SimpleUserInfo simpleUser) {
        BizSourceBillTypeEnum billTypeEnum = getOrderBillType(base.getOrderType());
        SysRuleBillCodeEnum codeEnum = getCodeRuleEnum(base.getOrderType());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(codeEnum, billTypeEnum, base.getOrderId(), base.getOrderCode(),
                simpleUser.getOrgId(), simpleUser.getTenantId());
        return codeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    /**
     * 金额空值转零，避免出库生成时空指针
     *
     * @param value 原值
     * @return 处理后值
     */
    private BigDecimal defaultBigDecimal(BigDecimal value) {
        return Objects.nonNull(value) ? value : BigDecimal.ZERO;
    }

    private BizSourceBillTypeEnum getOrderBillType(Integer orderType) {
        return getOrderTypeEnum(orderType).getBillTypeEnum();
    }

    /**
     * 保存电商订单轨迹根节点
     *
     * @param orderBase 电商订单
     */
    private void saveOrderTrace(BizEcommerceOrderBase orderBase) {
        if (Objects.isNull(orderBase) || !JHLongUtil.isNotNullOrZero(orderBase.getOrderId())) {
            return;
        }
        wmsOrderTraceService.insert(getOrderBillType(orderBase.getOrderType()),
                orderBase.getOrderId(), orderBase.getOrderCode(), null);
    }

    /**
     * 刷新电商订单轨迹根节点，兼容草稿切换订单类型
     *
     * @param orderBase 电商订单
     */
    private void refreshOrderTrace(BizEcommerceOrderBase orderBase) {
        if (Objects.isNull(orderBase) || !JHLongUtil.isNotNullOrZero(orderBase.getOrderId())) {
            return;
        }
        wmsOrderTraceService.delete(orderBase.getOrderId());
        saveOrderTrace(orderBase);
    }

    private SysRuleBillCodeEnum getCodeRuleEnum(Integer orderType) {
        return getOrderTypeEnum(orderType).getCodeRuleEnum();
    }

    /**
     * 获取电商订单类型枚举
     *
     * @param orderType 订单类型
     * @return 电商订单类型枚举
     */
    private BizEcommerceOrderTypeEnum getOrderTypeEnum(Integer orderType) {
        BizEcommerceOrderTypeEnum orderTypeEnum = BizEcommerceOrderTypeEnum.getByValue(orderType);
        if (Objects.isNull(orderTypeEnum)) {
            throw new ServiceException(BusinessCenterErrorCode.E39571);
        }
        return orderTypeEnum;
    }
}
