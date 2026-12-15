package com.huake.erp.wms.service.cancel;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.enums.BizOrderRelateTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizAutoGenerationOrderService;
import com.huake.erp.business.service.cancel.IOrderRevokeService;
import com.huake.erp.business.util.MessageRevokeUtil;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.resp.MessageBillResp;
import com.huake.erp.common.annotation.RevokeHandler;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.internal.model.InvoiceRevokeSagaContext;
import com.huake.erp.wms.internal.model.InvoiceRevokeSagaPlan;
import com.huake.erp.wms.internal.model.InvoiceRevokeStateSnapshot;
import com.huake.erp.wms.service.InvoiceRevokePlanService;
import com.huake.erp.wms.service.InvoiceRevokeSagaService;
import com.huake.erp.wms.service.WmsInvoiceProductService;
import com.huake.erp.wms.service.WmsInvoiceProductSkuService;
import com.huake.erp.wms.service.WmsInvoiceQueryService;
import com.huake.erp.wms.service.WmsInvoiceService;
import com.huake.erp.wms.service.WmsInvoiceSourceLockService;
import com.huake.erp.wms.vo.resp.WmsSentProductInfoRespVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 出运计划单作废处理服务类
 *
 * @author heyangyang
 * @since 2024-11-13
 */
@Service
@Slf4j
@RevokeHandler(billType = BizSourceBillTypeEnum.WMS_INVOICE_SHEET)
public class WmsInvoiceCancelService extends ServiceImpl<WmsInvoiceBaseMapper, WmsInvoiceBase> implements IOrderRevokeService {

    @Resource
    private WmsPackingCancelService packingCancelService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsOutboundDeliveryCancelService outboundDeliveryCancelService;
    @Resource
    private WmsDeclarationDocumentsCancelService declarationDocumentsCancelService;
    @Resource
    private WmsInvoiceQueryService wmsInvoiceQueryService;
    @Resource
    private WmsInvoiceProductService wmsInvoiceProductService;
    @Resource
    private WmsInvoiceProductSkuService wmsInvoiceProductSkuService;
    @Resource
    private WmsPackingCancelService wmsPackingCancelService;
    @Resource
    private WmsDeclarationDocumentsCancelService wmsDeclarationDocumentsCancelService;
    @Resource
    private WmsOutboundDeliveryCancelService wmsOutboundDeliveryCancelService;
    @Resource
    private WmsInvoiceService wmsInvoiceService;
    @Resource
    private WmsInvoiceSourceLockService wmsInvoiceSourceLockService;
    @Resource
    private InvoiceRevokePlanService invoiceRevokePlanService;
    @Resource
    private InvoiceRevokeSagaService invoiceRevokeSagaService;
    @Resource
    private BizAutoGenerationOrderService bizAutoGenerationOrderService;

    /**
     * 出运计划单校验是否可以发起作废
     *
     * @param sourceOrderId   发货单ID
     * @param sourceOrderType 发货单类型
     * @param operateTypeEnum 操作类型
     */
    public void checkOrderCancel(Long sourceOrderId, Integer sourceOrderType, BizOrderOperateTypeEnum operateTypeEnum) throws ServiceException {
        List<WmsInvoiceBase> wmsInvoiceBaseList = wmsInvoiceQueryService.queryInvoiceList(Collections.singletonList(sourceOrderId), sourceOrderType);
        if (CollUtil.isEmpty(wmsInvoiceBaseList)) {
            return;
        }
        // 校验是否存在合并的出运计划单
        if (wmsInvoiceBaseList.stream().anyMatch(WmsInvoiceBase::getIsMerged)) {
            if (BizOrderOperateTypeEnum.CANCEL.equals(operateTypeEnum)) {
                throw new ServiceException(OrderCancelErrorCode.ORDER_INVOICE_HAS_MERGER_FORBID_CANCEL);
            }
            if (BizOrderOperateTypeEnum.CLOSED.equals(operateTypeEnum)) {
                throw new ServiceException(OrderCancelErrorCode.ORDER_PURCHASE_HAS_MERGER_FORBID_CLOSE);
            }
        }
        // 校验下游关联订单是否存在冻结状态
        Set<Long> invoiceIds = wmsInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toSet());
        // 拣配包装单
        packingCancelService.checkOrderCancel(invoiceIds, operateTypeEnum);
        // 出库单
        outboundDeliveryCancelService.checkOrderCancel(invoiceIds, operateTypeEnum);
    }

    /**
     * 订单作废-据销售订单获取出运计划单制单人数据集合
     *
     * @param saleId          销售订单ID
     * @param sourceOrderType 销售订单类型
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Long saleId, Integer sourceOrderType) {
        LambdaQueryWrapper<WmsInvoiceBase> queryWrapper =
                new LambdaQueryWrapper<WmsInvoiceBase>()
                        .eq(WmsInvoiceBase::getSaleId, saleId)
                        .eq(WmsInvoiceBase::getSaleType, sourceOrderType)
                        .ne(WmsInvoiceBase::getCreateBy, CommonConstants.SYSTEM_BY)
                        .eq(WmsInvoiceBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<WmsInvoiceBase> wmsInvoiceBaseList = list(queryWrapper);

        List<BizOrderCreatorVO> result = Lists.newArrayList();
        for (WmsInvoiceBase wmsInvoiceBase : wmsInvoiceBaseList) {
            BizOrderCreatorVO vo = new BizOrderCreatorVO();
            vo.setOrderId(wmsInvoiceBase.getInvoiceId());
            vo.setOrderType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
            vo.setOrderCode(wmsInvoiceBase.getBillCode());
            vo.setCreateBy(wmsInvoiceBase.getCreateBy());
            vo.setCreateName(wmsInvoiceBase.getCreateName());
            result.add(vo);
        }
        List<Long> invoiceDownstreamId = getInvoiceDownstreamId(wmsInvoiceBaseList);
        if (CollUtil.isNotEmpty(invoiceDownstreamId)) {
            // 拣配包装单
            List<BizOrderCreatorVO> packingCreateResult = packingCancelService.getOrderCreatorList(invoiceDownstreamId, saleId);
            log.info("拣配包装单的制单人数据已获取");
            if (CollUtil.isNotEmpty(packingCreateResult)) {
                result.addAll(packingCreateResult);
            }
            // 出库单
            List<BizOrderCreatorVO> outboundDeliveryCreateResult = outboundDeliveryCancelService.getOrderCreatorList(Sets.newHashSet(invoiceDownstreamId));
            log.info("出运计划单 - 出库单的制单人数据已获取");
            if (CollUtil.isNotEmpty(outboundDeliveryCreateResult)) {
                result.addAll(outboundDeliveryCreateResult);
            }
            // 报关单
            List<BizOrderCreatorVO> orderCreatorList = declarationDocumentsCancelService.getOrderCreatorList(Sets.newHashSet(invoiceDownstreamId));
            log.info("单证制作人查询完成，创建人数量：{}", orderCreatorList.size());
            if (CollUtil.isNotEmpty(orderCreatorList)) {
                result.addAll(orderCreatorList);
            }

        }
        return result;
    }

    /**
     * 订单关闭-根据销售订单获取出运计划单制单人数据集合
     *
     * @param saleId          销售订单ID
     * @param sourceOrderType 销售订单类型
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorByClose(Long saleId, Integer sourceOrderType) {
        LambdaQueryWrapper<WmsInvoiceBase> queryWrapper =
                new LambdaQueryWrapper<WmsInvoiceBase>()
                        .eq(WmsInvoiceBase::getSaleId, saleId)
                        .eq(WmsInvoiceBase::getSaleType, sourceOrderType)
                        .ne(WmsInvoiceBase::getCreateBy, CommonConstants.SYSTEM_BY)
                        .eq(WmsInvoiceBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<WmsInvoiceBase> wmsInvoiceBaseList = list(queryWrapper);
        List<BizOrderCreatorVO> result = Lists.newArrayList();
        for (WmsInvoiceBase wmsInvoiceBase : wmsInvoiceBaseList) {
            // 关闭 需要过滤掉已完成、已作废的出运计划单
            if (BizOrderStatusEnum.COMPLETED.getValue().equals(wmsInvoiceBase.getBillStatus())
                || BizOrderStatusEnum.CANCELLED.getValue().equals(wmsInvoiceBase.getBillStatus())) {
                continue;
            }
            BizOrderCreatorVO vo = new BizOrderCreatorVO();
            vo.setOrderId(wmsInvoiceBase.getInvoiceId());
            vo.setOrderType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
            vo.setOrderCode(wmsInvoiceBase.getBillCode());
            vo.setCreateBy(wmsInvoiceBase.getCreateBy());
            vo.setCreateName(wmsInvoiceBase.getCreateName());
            result.add(vo);
        }
        List<Long> invoiceDownstreamId = getInvoiceDownstreamId(wmsInvoiceBaseList);
        if (CollUtil.isNotEmpty(invoiceDownstreamId)) {
            List<BizOrderCreatorVO> packingCreateResult = packingCancelService.getOrderCreatorByClose(invoiceDownstreamId, saleId);
            log.info("拣配包装单的制单人数据已获取");
            if (CollUtil.isNotEmpty(packingCreateResult)) {
                result.addAll(packingCreateResult);
            }
            List<BizOrderCreatorVO> outboundDeliveryCreators = outboundDeliveryCancelService.getCloseSourceOrderCreatorList(saleId);
            result.addAll(outboundDeliveryCreators);
            log.info("出运计划单-出库单制作人查询完成，创建人数量：{}", outboundDeliveryCreators.size());

            List<BizOrderCreatorVO> orderCreatorList = declarationDocumentsCancelService.getOrderCreatorByClose(Sets.newHashSet(invoiceDownstreamId));
            result.addAll(orderCreatorList);
            log.info("出运计划单-单证制作人查询完成，创建人数量：{}", orderCreatorList.size());
        }
        return result;
    }

    /**
     * 出运计划单作废中处理
     *
     * @param saleId          源单ID
     * @param sourceOrderType 源单类型
     */
    public void freezeOrderWithBackward(Long saleId, Integer sourceOrderType) {
        log.info("wmsInvoice freezeOrderWithBackward saleId = {} sourceOrderType = {}", saleId, sourceOrderType);
        List<WmsInvoiceBase> wmsInvoiceBaseList = getInvoiceBaseBySaleOrder(saleId, sourceOrderType);
        if (CollUtil.isEmpty(wmsInvoiceBaseList)) {
            return;
        }

        List<Long> invoiceDownstreamIdList = getInvoiceDownstreamId(wmsInvoiceBaseList);
        if (CollUtil.isNotEmpty(invoiceDownstreamIdList)) {
            packingCancelService.freezeOrderWithBackward(Sets.newHashSet(invoiceDownstreamIdList));
            log.info("拣配包装单作废中处理");
            outboundDeliveryCancelService.freezeOrderWithBackward(invoiceDownstreamIdList, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
            log.info("出运计划单-出库单作废中处理");
            declarationDocumentsCancelService.freezeOrder(new HashSet<>(invoiceDownstreamIdList));
            log.info("出运计划单-报关单作废中处理");
        }

        // 冻结出运计划单
        List<Long> invoiceFreezeIdList = wmsInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        LambdaUpdateWrapper<WmsInvoiceBase> updateWrapper = new LambdaUpdateWrapper<WmsInvoiceBase>()
                .set(WmsInvoiceBase::getOrderFreezeStatus, Boolean.TRUE)
                .set(WmsInvoiceBase::getUpdateTime, System.currentTimeMillis())
                .in(WmsInvoiceBase::getInvoiceId, invoiceFreezeIdList);
        update(updateWrapper);
    }

    /**
     * 出运计划单取消作废处理
     *
     * @param saleId          源单ID
     * @param sourceOrderType 源单类型
     */
    public void unFreezeOrderWithBackward(Long saleId, Integer sourceOrderType) {
        List<WmsInvoiceBase> wmsInvoiceBaseList = getInvoiceBaseBySaleOrder(saleId, sourceOrderType);
        if (CollUtil.isEmpty(wmsInvoiceBaseList)) {
            return;
        }

        List<Long> invoiceDownstreamIdList = getInvoiceDownstreamId(wmsInvoiceBaseList);
        if (CollUtil.isNotEmpty(invoiceDownstreamIdList)) {
            packingCancelService.unFreezeOrderWithBackward(Sets.newHashSet(invoiceDownstreamIdList));
            log.info("拣配包装单取消冻结");
            outboundDeliveryCancelService.unFreezeOrderWithBackward(invoiceDownstreamIdList, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
            log.info("出运计划单-出库单取消冻结");
            declarationDocumentsCancelService.unFreezeOrder(new HashSet<>(invoiceDownstreamIdList));
            log.info("出运计划单-报关单取消冻结");
        }

        // 冻结出运计划单
        List<Long> invoiceFreezeIdList = wmsInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        LambdaUpdateWrapper<WmsInvoiceBase> updateWrapper = new LambdaUpdateWrapper<WmsInvoiceBase>()
                .set(WmsInvoiceBase::getOrderFreezeStatus, Boolean.FALSE)
                .set(WmsInvoiceBase::getUpdateTime, System.currentTimeMillis())
                .in(WmsInvoiceBase::getInvoiceId, invoiceFreezeIdList);
        update(updateWrapper);
    }

    /**
     * 关闭出运计划单并返回本次登记的阶段量清理 Saga，供释放占用等待。
     *
     * @param saleId          销售单号id
     * @param sourceOrderType 单据类型
     * @param operateName 操作人名称
     * @return 本次登记的全部关闭清理 Saga ID；无出运计划或清理任务时为空
     */
    public List<Long> doCloseOrder(Long saleId, Integer sourceOrderType, String operateName) {
        BizOrderOperateTypeEnum operateTypeEnum = BizOrderOperateTypeEnum.CLOSED;
        log.info("WmsInvoiceCancelService::doCloseOrder: saleId = {} operateType = {}", saleId, operateTypeEnum);
        // 1、查询销售订单关联的所有出运计划单
        List<WmsInvoiceBase> wmsInvoiceBaseList = getInvoiceBaseBySaleOrder(saleId, sourceOrderType);
        if (CollUtil.isEmpty(wmsInvoiceBaseList)) {
            log.warn("WmsInvoiceCancelService::doCloseOrder wmsInvoiceBaseList is Empty!");
            return List.of();
        }
        // 2、作废下游拣配包装单以及拣配包装单下游单据
        List<Long> closeSagaIds = List.of();
        List<WmsInvoiceBase> invoiceBases = getInvoiceBaseDownstream(wmsInvoiceBaseList);
        if (CollUtil.isNotEmpty(invoiceBases)) {
            List<Long> invoiceIdList = invoiceBases.stream().map(WmsInvoiceBase::getInvoiceId).toList();
            // 先登记清理 Saga 后清理拣配单：门禁须排除本事务登记的实例，否则自锁
            closeSagaIds = wmsInvoiceService.closeRemoteAllocations(invoiceIdList);
            packingCancelService.cancelOrder(invoiceBases, operateTypeEnum, operateName, closeSagaIds);
            outboundDeliveryCancelService.sourceCloseOrderCancel(invoiceIdList, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), operateName);
            declarationDocumentsCancelService.cancelOrder(new HashSet<>(invoiceIdList));
        }

        // 作废出运计划单
        List<Long> invoiceFreezeIdList = wmsInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        LambdaUpdateWrapper<WmsInvoiceBase> updateWrapper = new LambdaUpdateWrapper<WmsInvoiceBase>()
                .set(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .set(WmsInvoiceBase::getUpdateTime, System.currentTimeMillis())
                .in(WmsInvoiceBase::getInvoiceId, invoiceFreezeIdList)
                .ne(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        update(updateWrapper);

        // 待审核的出运计划单 取消审核
        List<Long> invoicePendingIdList = wmsInvoiceBaseList.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsInvoiceBase::getInvoiceId).toList();
        if (CollUtil.isNotEmpty(invoicePendingIdList)) {
            // 批量取消提交审批流
            processOperation.batchCancel(invoicePendingIdList);
            update(new LambdaUpdateWrapper<WmsInvoiceBase>()
                    .set(WmsInvoiceBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(WmsInvoiceBase::getInvoiceId, invoicePendingIdList)
            );
        }
        return closeSagaIds;
    }

    /**
     * 出运计划单作废
     *
     * @param saleId          销售单号id
     * @param sourceOrderType 单据类型
     * @param operateType     操作类型
     * @return 本次登记的出运撤销 Saga ID 集合，供下游入库冲销作前置等待
     */
    @Transactional(rollbackFor = Exception.class)
    public List<Long> doCancelOrder(Long saleId, Integer sourceOrderType, BizOrderOperateTypeEnum operateType, String operateName) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        wmsInvoiceSourceLockService.acquire(user.getTenantId(), user.getOrgId(), sourceOrderType, saleId);
        List<WmsInvoiceBase> wmsInvoiceBaseList = getInvoiceBaseBySaleOrder(saleId, sourceOrderType);
        List<Long> invoiceIds = wmsInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        return doCancelOrder(wmsInvoiceBaseList, invoiceIds, operateType, operateName);
    }

    /**
     * 出运计划单作废
     *
     * @param wmsInvoiceBaseList 出运计划单
     * @param invoiceIds         出运计划单id集合,方便接入操作记录
     * @param operateTypeEnum    操作类型
     * @return 本次登记的出运撤销 Saga ID 集合，无下游冲销登记时为空
     */
    public List<Long> doCancelOrder(List<WmsInvoiceBase> wmsInvoiceBaseList, List<Long> invoiceIds, BizOrderOperateTypeEnum operateTypeEnum, String operateName) {
        log.info("WmsInvoiceCancelService::doCancelOrder: invoiceIds = {} operateType = {}", invoiceIds, operateTypeEnum);
        if (CollUtil.isEmpty(wmsInvoiceBaseList)) {
            log.warn("WmsInvoiceCancelService::doCancelOrder wmsInvoiceBaseList is Empty!");
            return List.of();
        }

        List<Long> revokeSagaIds = List.of();
        List<WmsInvoiceBase> invoiceDownstreamIdList = getInvoiceBaseDownstream(wmsInvoiceBaseList);
        if (CollUtil.isNotEmpty(invoiceDownstreamIdList)) {
            List<Long> invoiceIdList = invoiceDownstreamIdList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
            // 先登记冲销 Saga 后清理拣配单：门禁须排除本事务登记的实例，否则自锁
            revokeSagaIds = wmsInvoiceService.cancelRemoteAllocations(invoiceIdList);
            packingCancelService.cancelOrder(invoiceDownstreamIdList, operateTypeEnum, operateName, revokeSagaIds);
            log.info("拣配包装单作废中");
            outboundDeliveryCancelService.cancelOrder(invoiceIdList, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), operateTypeEnum, operateName);
            declarationDocumentsCancelService.cancelOrder(new HashSet<>(invoiceIdList));
        }

        // 作废并解冻出运计划单
        List<Long> invoiceFreezeIdList = wmsInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        LambdaUpdateWrapper<WmsInvoiceBase> updateWrapper = new LambdaUpdateWrapper<WmsInvoiceBase>()
                .set(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .set(WmsInvoiceBase::getUpdateTime, System.currentTimeMillis())
                .in(WmsInvoiceBase::getInvoiceId, invoiceFreezeIdList);
        if (operateTypeEnum.isClose()) {
            updateWrapper.ne(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        update(updateWrapper);

        // 待审核的出运计划单 取消审核
        List<Long> invoicePendingIdList = wmsInvoiceBaseList.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsInvoiceBase::getInvoiceId).toList();
        if (CollUtil.isNotEmpty(invoicePendingIdList)) {
            // 批量取消提交审批流
            processOperation.batchCancel(invoicePendingIdList);
            update(new LambdaUpdateWrapper<WmsInvoiceBase>()
                    .set(WmsInvoiceBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(WmsInvoiceBase::getInvoiceId, invoicePendingIdList)
            );
        }
        return revokeSagaIds;
    }

    /**
     * 根据销售订单信息获取出运计划单信息
     *
     * @param saleId          销售订单id
     * @param sourceOrderType 销售订单类型
     */
    private List<WmsInvoiceBase> getInvoiceBaseBySaleOrder(Long saleId, Integer sourceOrderType) {
        // 查询出对应的出运计划单
        List<WmsInvoiceBase> wmsInvoiceBaseList = this.list(new LambdaQueryWrapper<WmsInvoiceBase>()
                .select(WmsInvoiceBase::getInvoiceId, WmsInvoiceBase::getBillCode, WmsInvoiceBase::getIsMerged, WmsInvoiceBase::getBillStatus,
                        WmsInvoiceBase::getFlowState, WmsInvoiceBase::getCreateBy, WmsInvoiceBase::getRemark)
                .eq(WmsInvoiceBase::getSaleId, saleId)
                .eq(WmsInvoiceBase::getSaleType, sourceOrderType)
                .eq(WmsInvoiceBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (wmsInvoiceBaseList.stream().anyMatch(WmsInvoiceBase::getIsMerged)) {
            throw new ServiceException(WmsErrorCode.E44300);
        }
        return wmsInvoiceBaseList;
    }

    /**
     * 根据上游订单信息获取出运计划单信息
     *
     * @param sourceOrderId 销售订单id
     */
    public List<WmsInvoiceBase> getInvoiceBaseBySourceOrderId(Long sourceOrderId) {
        // 查询出对应的出运计划单
        LambdaQueryWrapper<WmsInvoiceBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WmsInvoiceBase::getSourceOrderId, sourceOrderId)
                .eq(WmsInvoiceBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .ne(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .ne(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.CLOSED.getValue());
        return super.list(wrapper);
    }

    /**
     * 获取出运计划单下游ID集合
     *
     * @param list 出运计划单集合
     * @return 出运计划单下游ID集合
     */
    private List<Long> getInvoiceDownstreamId(List<WmsInvoiceBase> list) {
        return list.stream()
                .filter(item -> Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), item.getBillStatus()) || PcsFlowStateEnum.agree(item.getFlowState()))
                .map(WmsInvoiceBase::getInvoiceId).toList();
    }

    /**
     * 获取出运计划单下游集合
     *
     * @param list 出运计划单集合
     * @return 出运计划单下游ID集合
     */
    private List<WmsInvoiceBase> getInvoiceBaseDownstream(List<WmsInvoiceBase> list) {
        return list.stream()
                .filter(item -> Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), item.getBillStatus()) || PcsFlowStateEnum.agree(item.getFlowState())).toList();
    }

    /**
     * 校验供货计划单发起的撤回出运计划单是否满足撤回条件
     *
     * @param sourceOrderId 源单ID（供货计划单ID）
     */
    public void doCheckRevokeBySaleOrderId(Long sourceOrderId) {
        // 校验订单是否可撤回
        List<WmsInvoiceBase> invoiceBases = getInvoiceBaseBySourceOrderId(sourceOrderId);
        if (CollUtil.isEmpty(invoiceBases)) {
            return;
        }
        // 校验单据状态
        for (WmsInvoiceBase orderBase : invoiceBases) {
            if (Boolean.TRUE.equals(orderBase.getIsMerged())) {
                log.error("the invoiceBase is beMerger can't revoke! invoiceType = {} isMerged = {}", orderBase.getInvoiceType(), orderBase.getIsMerged());
                throw new ServiceException(WmsErrorCode.E44300);
            }
            // 未完成、未审核
            if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(orderBase.getBillStatus())
                && !PcsFlowStateEnum.NONE_COMMIT.getCode().equals(orderBase.getFlowState())) {
                log.error("the invoiceBase is not un_completed can't revoke! billStatus = {} flowState = {}", orderBase.getBillStatus(), orderBase.getFlowState());
                throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
            }
        }
    }

    /**
     * 供货计划单-撤回-获取下游出运计划单制单人
     *
     * @param invoiceOrderBases 出运计划单
     * @return #{@return BizOrderCreatorVO}
     */
    public List<BizOrderCreatorVO> getOrderCreatorBySupplyPlan(List<WmsInvoiceBase> invoiceOrderBases) {
        if (CollUtil.isEmpty(invoiceOrderBases)) {
            return new ArrayList<>();
        }
        return invoiceOrderBases.stream().filter(v -> !CommonConstants.SYSTEM_BY.equals(v.getCreateBy())).map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getInvoiceId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getCreateBy());
            bizOrderCreatorVo.setCreateName(e.getCreateName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());
    }

    /**
     * 供货计划单-撤回-撤回出运计划单
     *
     * @param wmsInvoiceBases     出运计划单的信息
     * @param invoiceIds          出运计划单id
     * @param messageBillRespList 需要发消息的单据
     */
    public void doRevokeBySupplyPlan(List<WmsInvoiceBase> wmsInvoiceBases, List<Long> invoiceIds, List<MessageBillResp> messageBillRespList) {
        if (CollUtil.isEmpty(wmsInvoiceBases)) {
            return;
        }
        wmsInvoiceService.cancelRemoteAllocations(invoiceIds);
        wmsInvoiceService.physicalDelete(invoiceIds);
        // 增加删除的信息
        wmsInvoiceBases.forEach(invoice -> messageBillRespList.add(new MessageBillResp(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), invoice.getCreateBy(), invoice.getBillCode())));
    }

    /**
     * 撤回校验
     *
     * @param sourceOrderId 源单id
     * @return 是否可以撤回
     */
    @Override
    public BaseResult<Object> doCheckRevoke(Long sourceOrderId, Integer sourceOrderType) {
        WmsInvoiceBase wmsInvoiceBase = getById(sourceOrderId);
        if (Objects.isNull(wmsInvoiceBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        Integer billStatus = wmsInvoiceBase.getBillStatus();
        // 非已完成的费用报销单不能发起撤回
        if (!Arrays.asList(BizOrderStatusEnum.EXECUTE.getValue()).contains(billStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }

        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(billStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_SUBMIT_FORBID_REVOKE);
        }

        // 校验拣配包装单是否存在已完成
        boolean productionOrderBases = wmsPackingCancelService.checkRevoke(Collections.singletonList(sourceOrderId));
        if (productionOrderBases) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }

        // 校验销售出库单是否存在已完成的
        boolean declarationDocumentsBases = wmsOutboundDeliveryCancelService.checkRevoke(Collections.singletonList(sourceOrderId));
        if (declarationDocumentsBases) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 需要做特殊处理，撤回之后，重新生成未审批通过的出运计划单需要进行删除操作
     * 将未完成单子中的产品进行合并到撤回的单子中
     * 存在多种场景
     * 单个出运计划单，重新生成的单个出运计划单是未完成的
     * 单个出运计划单，重新生成的单个出运计划单进行合并且是未完成的
     * 多个出运计划单撤回，生成的下游单据是单个的情况
     * 多个出运计划单撤回，下游的单据也是合并的出运计划单
     * <p>
     * 总体逻辑是下游单据未审批的，需要将产品进行，如果是合并的单子，则进行拆带，如果存在原单子号的情况下，则源单单号不变
     * 出运计划单a，b，c合并成abc了，重新生成的出运计划单b,c,d进行合并成bcd了，第一个单子撤回了，则b,c 未完成的产品合并到abc，d则单独拆出来且单号不变，逻辑大体都是按照这个逻辑来处理
     *
     * @param sourceOrderId   源单ID
     * @param sourceOrderType 源单类型
     * @return 是否撤回成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInvoiceBase.class, ids = "#sourceOrderId", statusColumn = "bill_status")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.WMS_INVOICE_SHEET, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#sourceOrderId")
    public BaseResult<Object> doRevoke(Long sourceOrderId, Integer sourceOrderType) {
        WmsInvoiceBase wmsInvoiceBase = baseMapper.queryDetail(sourceOrderId);
        if (Objects.isNull(wmsInvoiceBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        List<WmsInvoiceBase> sourceInvoices = Objects.equals(wmsInvoiceBase.getInvoiceType(),
                BizOrderRelateTypeEnum.MERGE.getValue()) ? wmsInvoiceBase.getChildren() : List.of(wmsInvoiceBase);
        if (CollUtil.isEmpty(sourceInvoices)) {
            throw new ServiceException(WmsErrorCode.WMS_MERGE_CHILDREN_MISSING, wmsInvoiceBase.getBillCode());
        }
        wmsInvoiceSourceLockService.acquire(sourceInvoices);
        // 撤回幂等只认 REVOKE 事件；其它库存链路活动时必须显式阻断，不能把撤回请求吞成成功。
        if (invoiceRevokeSagaService.isRevokeActive(sourceOrderId)) {
            log.info("普通销售出运计划撤回已存在活动 Saga，幂等返回，invoiceId={}", sourceOrderId);
            return BaseResult.ofSuccess();
        }
        if (invoiceRevokeSagaService.isActive(sourceOrderId)) {
            log.info("普通销售出运计划仍有库存链路 Saga 在处理，阻断撤回，invoiceId={}", sourceOrderId);
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        InvoiceRevokeSagaPlan plan = invoiceRevokePlanService.build(wmsInvoiceBase, sourceInvoices);
        invoiceRevokeSagaService.register(plan);
        return BaseResult.ofSuccess();

    }

    /**
     * 动作 40 成功后的 ERP 撤回完成步骤。
     *
     * <p>该方法只处理 ERP 本地事实：校验登记时旧状态、清理下游单据、回退出运计划状态并
     * 执行原有拆并单整理。WMS 库存写操作已经在动作 40 关键步骤中完成，重试本方法不会再次
     * 触发库存变更。</p>
     *
     * @param context 撤回 Saga 固化上下文
     * @param sagaId 当前撤回 Saga 实例 ID，清理下游时活动门禁排除自身
     */
    @Transactional(rollbackFor = Exception.class)
    public void completeRevokeSaga(InvoiceRevokeSagaContext context, Long sagaId) {
        if (context == null || context.getRootInvoiceId() == null) {
            log.warn("普通销售出运计划撤回 Saga 固化上下文缺失，sagaId={}", sagaId);
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        if (CollUtil.isEmpty(context.getInvoiceIds())) {
            log.warn("普通销售出运计划撤回 Saga 固化上下文缺少单据集合，sagaId={}，rootInvoiceId={}",
                    sagaId, context.getRootInvoiceId());
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        WmsInvoiceBase invoice = baseMapper.queryDetail(context.getRootInvoiceId());
        List<WmsInvoiceBase> lockedInvoices = baseMapper.queryList(context.getInvoiceIds());
        if (invoice == null || CollUtil.isEmpty(lockedInvoices)
                || lockedInvoices.size() != context.getInvoiceIds().size()) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        List<WmsInvoiceBase> initialLockedInvoices = lockedInvoices;
        wmsInvoiceSourceLockService.acquire(initialLockedInvoices);
        invoice = baseMapper.queryDetail(context.getRootInvoiceId());
        lockedInvoices = baseMapper.queryList(context.getInvoiceIds());
        if (invoice == null || CollUtil.isEmpty(lockedInvoices)
                || lockedInvoices.size() != context.getInvoiceIds().size()) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (!sameSourceIdentities(initialLockedInvoices, lockedInvoices)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        if (allRevokeStatesCompleted(lockedInvoices)) {
            log.info("普通销售出运计划撤回 ERP 完成状态已存在，幂等返回，invoiceId={}",
                    context.getRootInvoiceId());
            return;
        }
        List<MessageBillResp> messageBillRespList = new ArrayList<>();
        wmsPackingCancelService.doRevokeByInvoiceIds(context.getInvoiceIds(), messageBillRespList, sagaId);
        wmsDeclarationDocumentsCancelService.doRevokeByInvoiceIds(context.getInvoiceIds(), messageBillRespList);
        // 直发出库单由出运计划审批自动生成、不在拣配链清理范围内，撤回时必须一并删除；
        // 残留的未出库直发单没有重新驱动入口，会永久挂在出库单列表。
        outboundDeliveryCancelService.deleteDirectOutboundByInvoiceIds(context.getInvoiceIds());
        // 重置为未提交前必须先收口全部流程实例：审批中的取消提交，已审批通过等终态走弃用流程；
        // 否则遗留的有效流程会拦截重新提交（E1003 该单据已提交过）
        lockedInvoices.forEach(item -> closeProcessBeforeReset(item.getInvoiceId()));
        List<Long> sourceOrderIdList = getSaleIdByInvoice(invoice);
        List<WmsInvoiceBase> obtainInvoiceBases = getObtainInvoice(sourceOrderIdList, invoice);
        handlerChangeInvoiceIdList(obtainInvoiceBases);
        handlerMergeProduct(invoice);
        handlerRemoveInvoiceIdList(obtainInvoiceBases);
        if (CollUtil.isNotEmpty(messageBillRespList) && context.getOperator() != null) {
            MessageRevokeUtil.pushRevokeMsg(BizSourceBillTypeEnum.WMS_INVOICE_SHEET, invoice.getInvoiceId(),
                    invoice.getBillCode(), context.getOperator(), messageBillRespList);
        }
        // 回退状态后继续同步供货；同一事务整体提交后，该状态才作为恢复重试的幂等标记。
        updateRevokeStatusBySnapshot(context);
        // 原单可能只有 SPU，后续供货新增的 SKU 也可能在刚清理的同源待发单中。
        // 状态回退后再按供货聚合恢复，否则旧审批状态会让本单仍被当作历史承载单而无法补行。
        // 与状态回退处于同一事务，补行失败时整体回滚，不留下已撤回但缺 SKU 的完成状态。
        lockedInvoices.stream()
                .filter(item -> Objects.equals(item.getInvoiceType(), BizOrderRelateTypeEnum.NORMAL.getValue()))
                .map(WmsInvoiceBase::getSourceOrderId).filter(Objects::nonNull).distinct()
                .forEach(bizAutoGenerationOrderService::rebuildRevokedInvoiceBySourceOrder);
        log.info("普通销售出运计划撤回 ERP 完成，invoiceId={}，sagaInvoiceIds={}", invoice.getInvoiceId(),
                context.getInvoiceIds());
    }

    /**
     * 撤回重置出运计划单为未提交前先收口其流程实例，避免单据改回未提交后遗留有效流程，
     * 后续重新提交被"该单据已提交过"拦截形成死锁（TX-134，收口模式同 TX-108）。
     *
     * <p>审批中的流程直接取消提交；已到终态（审核通过、审批拒绝）无法取消时改走弃用流程；
     * 两者都失败且已无拦截重新提交的有效流程（如流程实例本就不存在）时视为已收口。
     * 仍存在拦截重提的有效流程时抛错回滚整个撤回完成事务，由 Saga 步骤重试，
     * 避免制造"单据未提交、流程有效"的双源脱节。</p>
     *
     * @param invoiceId 出运计划单 ID
     */
    private void closeProcessBeforeReset(Long invoiceId) {
        if (processOperation.cancel(invoiceId).isSuccess()
                || processOperation.disable(invoiceId).isSuccess()) {
            return;
        }
        if (!processOperation.existsActiveExecution(invoiceId)) {
            return;
        }
        log.error("出运计划撤回重置为未提交前流程收口失败，invoiceId={}", invoiceId);
        throw new ServiceException(WmsErrorCode.INVOICE_REVOKE_PROCESS_CLOSE_FAILED);
    }

    /**
     * 按每张根单/子单登记时的旧状态一次性执行 CAS，避免合并单状态差异导致漏更新。
     */
    private void updateRevokeStatusBySnapshot(InvoiceRevokeSagaContext context) {
        if (CollUtil.isEmpty(context.getStateSnapshots())) {
            log.warn("普通销售出运计划撤回状态快照缺失，rootInvoiceId={}", context.getRootInvoiceId());
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        List<InvoiceRevokeStateSnapshot> snapshots = context.getStateSnapshots().stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(InvoiceRevokeStateSnapshot::invoiceId, snapshot -> snapshot,
                        (left, right) -> left, java.util.LinkedHashMap::new))
                .values().stream().toList();
        if (snapshots.size() != context.getInvoiceIds().stream().distinct().count()) {
            log.warn("普通销售出运计划撤回状态快照数与锁定单据数不一致，rootInvoiceId={}，snapshotCount={}，invoiceCount={}",
                    context.getRootInvoiceId(), snapshots.size(), context.getInvoiceIds().size());
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        baseMapper.updateRevokeStatuses(snapshots, BizOrderStatusEnum.UN_COMPLETED.getValue(),
                PcsFlowStateEnum.NONE_COMMIT.getCode());
        List<WmsInvoiceBase> current = baseMapper.selectBatchIds(snapshots.stream()
                .map(InvoiceRevokeStateSnapshot::invoiceId).toList());
        boolean completed = current.size() == snapshots.size()
                && current.stream().allMatch(invoice ->
                Objects.equals(invoice.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        && Objects.equals(invoice.getFlowState(), PcsFlowStateEnum.NONE_COMMIT.getCode()));
        if (!completed) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    /**
     * 校验锁定前后的来源集合未漂移，避免恢复时使用未被锁保护的业务范围。
     */
    private boolean sameSourceIdentities(List<WmsInvoiceBase> before, List<WmsInvoiceBase> after) {
        Set<String> beforeKeys = before.stream().map(this::sourceIdentity).collect(Collectors.toSet());
        Set<String> afterKeys = after.stream().map(this::sourceIdentity).collect(Collectors.toSet());
        return beforeKeys.equals(afterKeys);
    }

    private boolean allRevokeStatesCompleted(List<WmsInvoiceBase> invoices) {
        return invoices.stream().allMatch(invoice ->
                Objects.equals(invoice.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        && Objects.equals(invoice.getFlowState(), PcsFlowStateEnum.NONE_COMMIT.getCode()));
    }

    private String sourceIdentity(WmsInvoiceBase invoice) {
        return invoice.getSourceOrderType() + ":" + invoice.getSourceOrderId();
    }

    /**
     * 根据出运计划单获取销售订单信息
     *
     * @param wmsInvoiceBase 出运计划单
     * @return 销售订单集合
     */
    public List<Long> getSaleIdByInvoice(WmsInvoiceBase wmsInvoiceBase) {
        if (Objects.equals(wmsInvoiceBase.getInvoiceType(), BizOrderRelateTypeEnum.NORMAL.getValue())) {
            return Collections.singletonList(wmsInvoiceBase.getSourceOrderId());
        }
        LambdaQueryWrapper<WmsInvoiceBase> lambdaQueryWrapper = new LambdaQueryWrapper<WmsInvoiceBase>()
                .eq(WmsInvoiceBase::getParentId, wmsInvoiceBase.getInvoiceId());
        List<WmsInvoiceBase> childWmsInvoiceBaseList = list(lambdaQueryWrapper);
        return childWmsInvoiceBaseList.stream().map(WmsInvoiceBase::getSourceOrderId).toList();
    }

    /**
     * 获取拆分出来的单子需要处理的出运计划单
     *
     * @param sourceOrderIdList 源单单据
     * @param wmsInvoiceBase    出运计划单
     * @return 需要处理的出运计划单
     */
    private List<WmsInvoiceBase> getObtainInvoice(List<Long> sourceOrderIdList, WmsInvoiceBase wmsInvoiceBase) {
        if (CollUtil.isEmpty(sourceOrderIdList)) {
            return new ArrayList<>();
        }
        // 根据销售订单 查询未完成的出运计划单 / 执行中，待审核的出运计划单
        LambdaQueryWrapper<WmsInvoiceBase> lambdaQueryWrapper = new LambdaQueryWrapper<WmsInvoiceBase>()
                .in(WmsInvoiceBase::getSourceOrderId, sourceOrderIdList)
                .in(WmsInvoiceBase::getBillStatus, Arrays.asList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue()))
                .in(WmsInvoiceBase::getFlowState, Arrays.asList(PcsFlowStateEnum.PENDING.getCode(), PcsFlowStateEnum.NONE_COMMIT.getCode()))
                .ne(WmsInvoiceBase::getInvoiceId, wmsInvoiceBase.getInvoiceId())
                .ne(WmsInvoiceBase::getParentId, wmsInvoiceBase.getInvoiceId());
        return list(lambdaQueryWrapper);
    }

    /**
     * 获取需要删除的出运计划单id集合
     *
     * @param obtainInvoiceBases 需要处理的出运计划单
     */
    private void handlerRemoveInvoiceIdList(List<WmsInvoiceBase> obtainInvoiceBases) {
        List<Long> removeIdList = obtainInvoiceBases.stream().map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toList());
        removeIdList.addAll(obtainInvoiceBases.stream().map(WmsInvoiceBase::getParentId).filter(invoiceId -> !Objects.equals(invoiceId, NumberConstants.LONG_ZERO)).toList());
        wmsInvoiceService.physicalDelete(removeIdList);
    }

    /**
     * 获取需要更改父节点的出运计划单id
     *
     * @param obtainInvoiceBases 出运计划单集合
     */
    private void handlerChangeInvoiceIdList(List<WmsInvoiceBase> obtainInvoiceBases) {
        List<Long> parentIds = obtainInvoiceBases.stream().map(WmsInvoiceBase::getParentId).filter(invoiceId -> !Objects.equals(invoiceId, NumberConstants.LONG_ZERO)).toList();
        if (CollUtil.isEmpty(parentIds)) {
            return;
        }

        // 所有的出运计划单id
        List<Long> invoiceIdList = obtainInvoiceBases.stream().map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toList());

        LambdaUpdateWrapper<WmsInvoiceBase> lambdaUpdateWrapper = new LambdaUpdateWrapper<WmsInvoiceBase>()
                .set(WmsInvoiceBase::getParentId, NumberConstants.LONG_ZERO)
                .set(WmsInvoiceBase::getInvoiceType, BizOrderRelateTypeEnum.NORMAL.getValue())
                .set(WmsInvoiceBase::getIsMerged, NumberConstants.ZERO)
                .in(WmsInvoiceBase::getParentId, parentIds)
                .notIn(WmsInvoiceBase::getInvoiceId, invoiceIdList);
        update(lambdaUpdateWrapper);
    }


    /**
     * 合并出运计划单的产品以及产品sku信息
     *
     * @param wmsInvoiceBase     出运计划单
     */
    private void handlerMergeProduct(WmsInvoiceBase wmsInvoiceBase) {
        List<WmsInvoiceBase> childInvoiceBases = Lists.newArrayList();
        if (Objects.equals(wmsInvoiceBase.getInvoiceType(), BizOrderRelateTypeEnum.MERGE.getValue())) {
            LambdaQueryWrapper<WmsInvoiceBase> queryWrapper = new LambdaQueryWrapper<WmsInvoiceBase>()
                    .eq(WmsInvoiceBase::getParentId, wmsInvoiceBase.getInvoiceId());
            childInvoiceBases.addAll(list(queryWrapper));
        }
        // 根据销售订单集合获取供货计划单的产品信息
        List<Long> sourceOrderIdList = Lists.newArrayList(wmsInvoiceBase.getSourceOrderId());
        if (CollUtil.isNotEmpty(childInvoiceBases)) {
            sourceOrderIdList = childInvoiceBases.stream().map(WmsInvoiceBase::getSourceOrderId).toList();
        }
        // 已发产品数量获取、
//        Map<String, BigDecimal> sentProductCountMap = getSendProductCountMap(sourceOrderIdList, wmsInvoiceBase.getInvoiceId());
        List<WmsSentProductInfoRespVo> productInfoRespVoList = baseMapper.selectSentProductInfoBySourceOrderIdList(sourceOrderIdList, wmsInvoiceBase.getInvoiceId());

        // 存在冻结数量的产品填充产品信息
        Map<String, BigDecimal> frozenProductCountMap = getFrozenProductCountMap(wmsInvoiceBase);

        // 获取本单的计划发货数量由  saleId + skuPdId + stockUp 组成唯一键
        Map<String, WmsInvoiceProductSku> plannedShipmentCountMap = getPlannedShipmentCount(wmsInvoiceBase.getInvoiceId());

        // 获取当前出运计划单产品信息
        List<WmsInvoiceProduct> currentProductList = getInvoiceProduct(wmsInvoiceBase);

        // 新增的产品信息
        List<WmsInvoiceProduct> wmsInvoiceProducts = handlerGetAddInvoiceProduct(wmsInvoiceBase, childInvoiceBases,
                currentProductList, productInfoRespVoList, frozenProductCountMap, plannedShipmentCountMap);

        // 删除原产品信息数据
        handlerRemoveInvoiceProduct(wmsInvoiceBase, childInvoiceBases);

        // 新增产品信息
        handlerAddInvoiceProduct(wmsInvoiceProducts);
    }

    /**
     * 获取销售订单冻结数量
     *
     * @param wmsInvoiceBase 出运计划单
     * @return 销售订单的冻结数量
     */
    private Map<String, BigDecimal> getFrozenProductCountMap(WmsInvoiceBase wmsInvoiceBase) {
        List<WmsInvoiceProduct> productList = wmsInvoiceProductService.queryByOrderId(wmsInvoiceBase.getInvoiceId());
        wmsInvoiceService.setPdCount(productList, wmsInvoiceBase);
        Map<String, BigDecimal> result = new HashMap<>();
        for (WmsInvoiceProduct product : productList) {
            for (WmsInvoiceProductSku sku : product.getSkuList()) {
                String key = getProductKey(product.getSaleId(), sku.getSkuPdId(), sku.getStockUp());
                result.merge(key, Objects.requireNonNullElse(sku.getSkuFreezeCount(), BigDecimal.ZERO),
                        BigDecimal::add);
            }
        }
        return result;
    }

    /**
     * 删除出运计划单的产品以及产品sku信息
     *
     * @param wmsInvoiceBase    出运计划单
     * @param childInvoiceBases 合并的子单信息
     */
    private void handlerRemoveInvoiceProduct(WmsInvoiceBase wmsInvoiceBase, List<WmsInvoiceBase> childInvoiceBases) {
        List<Long> invoiceIds = Lists.newArrayList(wmsInvoiceBase.getInvoiceId());
        invoiceIds.addAll(childInvoiceBases.stream().map(WmsInvoiceBase::getInvoiceId).toList());
        // 删除产品sku信息
        wmsInvoiceProductSkuService.deleteByInvoiceIdList(invoiceIds);
        // 删除产品信息
        wmsInvoiceProductService.deleteByInvoiceIdList(invoiceIds);
    }

    /**
     * 获取出运计划单的计划发货数量
     *
     * @param invoiceId 出运计划单信息
     * @return 计划发货数量
     */
    private Map<String, WmsInvoiceProductSku> getPlannedShipmentCount(Long invoiceId) {
        BaseResult<List<WmsInvoiceProduct>> listBaseResult = wmsInvoiceService.queryProductsAll(invoiceId);
        Map<String, WmsInvoiceProductSku> plannedShipmentCountMap = Maps.newHashMap();
        if (!listBaseResult.isSuccess()) {
            return plannedShipmentCountMap;
        }
        List<WmsInvoiceProduct> productList = listBaseResult.getData();

        for (WmsInvoiceProduct wmsInvoiceProduct : productList) {
            for (WmsInvoiceProductSku wmsInvoiceProductSku : wmsInvoiceProduct.getSkuList()) {
                String key = getProductKey(wmsInvoiceProduct.getSaleId(), wmsInvoiceProductSku.getSkuPdId(), wmsInvoiceProductSku.getStockUp());
                plannedShipmentCountMap.put(key, wmsInvoiceProductSku);
            }
        }
        return plannedShipmentCountMap;
    }

    /**
     * 获取产品唯一键
     *
     * @param saleId  销售订单ID
     * @param skuPdId 产品skuID
     * @param stockUp 数量
     * @return 产品唯一键
     */
    private String getProductKey(Long saleId, Long skuPdId, Integer stockUp) {
        Integer exactStockUp = stockUp == null ? BizPdStockUpEnum.REPERTORY.getStockUp() : stockUp;
        return saleId + "_" + skuPdId + "_" + exactStockUp;
    }

    /**
     * 添加出运计划单的产品以及产品sku信息
     *
     * @param wmsInvoiceBase          出运计划单
     * @param childInvoiceBases       合并的子单信息
     * @param currentProductList      需要处理的产品信息
     * @param productInfoRespVoList   已发产品数量
     * @param frozenProductCountMap   冻结产品数量
     * @param plannedShipmentCountMap 计划发货数量
     * @return 产品信息
     */
    private List<WmsInvoiceProduct> handlerGetAddInvoiceProduct(WmsInvoiceBase wmsInvoiceBase, List<WmsInvoiceBase> childInvoiceBases, List<WmsInvoiceProduct> currentProductList,
                                                                List<WmsSentProductInfoRespVo> productInfoRespVoList, Map<String, BigDecimal> frozenProductCountMap,
                                                                Map<String, WmsInvoiceProductSku> plannedShipmentCountMap) {
        // 非合并单
        if (CollUtil.isEmpty(childInvoiceBases)) {
            return getWmsInvoiceProducts(wmsInvoiceBase, currentProductList, productInfoRespVoList, frozenProductCountMap, plannedShipmentCountMap);
        }
        List<WmsInvoiceProduct> productList = Lists.newArrayList();

        Map<Long, List<WmsInvoiceProduct>> productMap = currentProductList.stream().collect(Collectors.groupingBy(WmsInvoiceProduct::getSaleId));

        for (WmsInvoiceBase childInvoiceBase : childInvoiceBases) {
            List<WmsInvoiceProduct> wmsInvoiceProducts = productMap.get(childInvoiceBase.getSaleId());
            if (CollUtil.isEmpty(wmsInvoiceProducts)) {
                continue;
            }
            productList.addAll(getWmsInvoiceProducts(childInvoiceBase, wmsInvoiceProducts, productInfoRespVoList, frozenProductCountMap, plannedShipmentCountMap));
        }

        List<WmsInvoiceProduct> wmsInvoiceProducts = Lists.newArrayList();
        for (WmsInvoiceProduct invoiceProduct : productList) {
            WmsInvoiceProduct addProduct = new WmsInvoiceProduct();
            BeanUtil.copyProperties(invoiceProduct, addProduct);

            addProduct.setInvoiceProductId(IdWorker.getId());
            addProduct.setInvoiceId(wmsInvoiceBase.getInvoiceId());
            List<WmsInvoiceProductSku> skuList = BeanUtil.copyToList(invoiceProduct.getSkuList(), WmsInvoiceProductSku.class);
            skuList.forEach(sku -> sku.setInvoiceProductId(addProduct.getInvoiceProductId()));
            addProduct.setSkuList(skuList);
            wmsInvoiceProducts.add(addProduct);
        }

        productList.addAll(wmsInvoiceProducts);
        // 合并单调整
        return productList;
    }

    /**
     * 获取出运计划单的产品信息
     *
     * @param wmsInvoiceBase          出运计划单信息
     * @param currentProductList      产品信息
     * @param productInfoRespVoList   发送产品信息
     * @param frozenProductCountMap   冻结产品信息
     * @param plannedShipmentCountMap 撤回产品的产品数量回填数据
     * @return 需要添加的产品信息
     */
    private List<WmsInvoiceProduct> getWmsInvoiceProducts(WmsInvoiceBase wmsInvoiceBase, List<WmsInvoiceProduct> currentProductList, List<WmsSentProductInfoRespVo> productInfoRespVoList,
                                                          Map<String, BigDecimal> frozenProductCountMap, Map<String, WmsInvoiceProductSku> plannedShipmentCountMap) {
        List<WmsInvoiceProduct> productList = Lists.newArrayList();
        for (WmsInvoiceProduct wmsInvoiceProduct : currentProductList) {
            List<WmsInvoiceProductSku> skuList = getProductSku(wmsInvoiceProduct, productInfoRespVoList, frozenProductCountMap, plannedShipmentCountMap);
            // 原本就没有sku桶的spu行（货未到的产品）要原样写回：本方法是"删光再建"，跳过一次就等于把这条行永久删掉。
            // 原本有sku、撤回后算不出sku的行仍按旧语义丢弃
            if (CollUtil.isEmpty(skuList) && CollUtil.isNotEmpty(wmsInvoiceProduct.getSkuList())) {
                continue;
            }
            WmsInvoiceProduct addProduct = new WmsInvoiceProduct();
            BeanUtil.copyProperties(wmsInvoiceProduct, addProduct);
            addProduct.setInvoiceProductId(IdWorker.getId());
            addProduct.setInvoiceId(wmsInvoiceBase.getInvoiceId());
            skuList.forEach(sku -> sku.setInvoiceProductId(addProduct.getInvoiceProductId()));
            addProduct.setAmount(skuList.stream().map(WmsInvoiceProductSku::getAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
            addProduct.setBcAmount(skuList.stream().map(WmsInvoiceProductSku::getBcAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
            addProduct.setSkuList(skuList);
            productList.add(addProduct);
        }
        return productList;
    }

    /**
     * 获取出运计划单产品信息
     *
     * @param wmsInvoiceBase 出运计划单
     * @return 产品信息
     */
    private List<WmsInvoiceProduct> getInvoiceProduct(WmsInvoiceBase wmsInvoiceBase) {
        List<WmsInvoiceProduct> invoiceProductList = Lists.newArrayList();
        List<Long> invoiceIdList = Lists.newArrayList();
        if (Objects.equals(BizOrderRelateTypeEnum.MERGE.getValue(), wmsInvoiceBase.getInvoiceType())) {
            LambdaQueryWrapper<WmsInvoiceBase> queryWrapper = new LambdaQueryWrapper<WmsInvoiceBase>()
                    .select(WmsInvoiceBase::getInvoiceId)
                    .eq(WmsInvoiceBase::getParentId, wmsInvoiceBase.getInvoiceId());
            List<WmsInvoiceBase> childerInvoiceList = list(queryWrapper);
            invoiceIdList = childerInvoiceList.stream().map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toList());
        } else {
            invoiceIdList.add(wmsInvoiceBase.getInvoiceId());
        }

        List<WmsInvoiceProduct> productList = wmsInvoiceProductService.queryByOrderIdsForRebuild(invoiceIdList);

        for (WmsInvoiceProduct wmsInvoiceProduct : productList) {
            List<WmsInvoiceProductSku> skuList = wmsInvoiceProduct.getSkuList();
            WmsInvoiceProduct product = getCurrentProduct(invoiceProductList, wmsInvoiceProduct);

            for (WmsInvoiceProductSku wmsInvoiceProductSku : skuList) {
                WmsInvoiceProductSku productSku = product.getSkuList().stream()
                        .filter(sku -> Objects.equals(sku.getSkuSnapshotId(), wmsInvoiceProductSku.getSkuSnapshotId()))
                        .filter(sku -> Objects.equals(sku.getStockUp(), wmsInvoiceProductSku.getStockUp()))
                        .findFirst().orElse(null);
                if (Objects.isNull(productSku)) {
                    product.getSkuList().add(wmsInvoiceProductSku);
                }
            }
        }
        return invoiceProductList;
    }

    /**
     * 产品信息
     *
     * @param invoiceProductList 需要返回的产品信息
     * @param wmsInvoiceProduct  出运计划单产品信息
     * @return 需要补充的出运计划单
     */
    private WmsInvoiceProduct getCurrentProduct(List<WmsInvoiceProduct> invoiceProductList, WmsInvoiceProduct wmsInvoiceProduct) {
        WmsInvoiceProduct wmsInvoiceProductTmp = invoiceProductList.stream().filter(product -> Objects.equals(product.getSaleId(), wmsInvoiceProduct.getSaleId()))
                .filter(product -> Objects.equals(product.getSpuSnapshotId(), wmsInvoiceProduct.getSpuSnapshotId()))
                .findFirst().orElse(null);
        if (Objects.nonNull(wmsInvoiceProductTmp)) {
            return wmsInvoiceProductTmp;
        }
        invoiceProductList.add(wmsInvoiceProduct);
        wmsInvoiceProduct.setSkuList(Lists.newArrayList());
        return wmsInvoiceProduct;
    }

    /**
     * 获取出运计划单产品sku信息
     *
     * @param wmsInvoiceProduct       出运计划单产品信息
     * @param productInfoRespVoList   出运计划单已发货数量信息
     * @param frozenProductCountMap   出运计划单冻结产品数量信息
     * @param plannedShipmentCountMap 计划发货数量信息
     * @return 符合产品条件的sku信息列表
     */
    private List<WmsInvoiceProductSku> getProductSku(WmsInvoiceProduct wmsInvoiceProduct, List<WmsSentProductInfoRespVo> productInfoRespVoList,
                                                     Map<String, BigDecimal> frozenProductCountMap, Map<String, WmsInvoiceProductSku> plannedShipmentCountMap) {

        Map<String, BigDecimal> sentProductCountMap = new HashMap<>();
        Map<String, BigDecimal> sentNormalQuantityMap = new HashMap<>();
        Map<String, BigDecimal> sentGiveawayQuantityMap = new HashMap<>();
        if (CollUtil.isNotEmpty(productInfoRespVoList)) {
            for (WmsSentProductInfoRespVo wmsSentProductInfoRespVo : productInfoRespVoList) {
                String key = getProductKey(wmsSentProductInfoRespVo.getSaleId(), wmsSentProductInfoRespVo.getSkuPdId(), wmsSentProductInfoRespVo.getStockUp());
                BigDecimal sentProductCount = sentProductCountMap.getOrDefault(key, BigDecimal.ZERO);
                sentProductCountMap.put(key, AmountUtil.add(carriedQuantity(wmsSentProductInfoRespVo), sentProductCount));

                BigDecimal sentNormalProductCount = sentNormalQuantityMap.getOrDefault(key, BigDecimal.ZERO);
                sentNormalQuantityMap.put(key, AmountUtil.add(wmsSentProductInfoRespVo.getNormalQuantity(), sentNormalProductCount));

                BigDecimal sentGiveawayProductCount = sentGiveawayQuantityMap.getOrDefault(key, BigDecimal.ZERO);
                sentGiveawayQuantityMap.put(key, AmountUtil.add(wmsSentProductInfoRespVo.getGiveawayQuantity(), sentGiveawayProductCount));

            }
        }

        List<WmsInvoiceProductSku> result = new ArrayList<>();
        for (WmsInvoiceProductSku wmsInvoiceProductSku : wmsInvoiceProduct.getSkuList()) {
            String key = getProductKey(wmsInvoiceProduct.getSaleId(), wmsInvoiceProductSku.getSkuPdId(), wmsInvoiceProductSku.getStockUp());
            // 已发货数量
            BigDecimal sentProductCount = sentProductCountMap.getOrDefault(key, BigDecimal.ZERO);
            // 冻结数量
            BigDecimal frozenProductCount = frozenProductCountMap.getOrDefault(key, BigDecimal.ZERO);

            // 已全部发货且无冻结数量时，忽略当前sku
            if (wmsInvoiceProductSku.getSkuOrderNum().compareTo(sentProductCount) <= 0 && frozenProductCount.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }
            // 计划发货数量
            WmsInvoiceProductSku addProductSku = new WmsInvoiceProductSku();
            BeanUtil.copyProperties(wmsInvoiceProductSku, addProductSku);
            addProductSku.setInvoiceProductSkuId(null);
            addProductSku.setInvoiceProductId(null);
            // 新行不继承旧行的冻结状态，冻结相关数量清零
            addProductSku.setSkuFreezeCount(BigDecimal.ZERO);
            addProductSku.setSkuFreezeDirectDeliveryNum(BigDecimal.ZERO);
            addProductSku.setSkuFreezeNonDirectDeliveryNum(BigDecimal.ZERO);
            // 已发数量按 release v5.20.0 标品/赠品拆分口径回填
            addProductSku.setSkuSentCount(sentProductCount);
            addProductSku.setSkuSentNormalQuantity(sentNormalQuantityMap.getOrDefault(key, BigDecimal.ZERO));
            addProductSku.setSkuSentGiveawayQuantity(sentGiveawayQuantityMap.getOrDefault(key, BigDecimal.ZERO));
            addProductSku.setSkuShouldBeCount(addProductSku.getSkuOrderNum().subtract(addProductSku.getSkuSentCount()));
            addProductSku.setAmount(BigDecimal.ZERO);
            addProductSku.setBcAmount(BigDecimal.ZERO);

            WmsInvoiceProductSku productSku = plannedShipmentCountMap.get(key);
            if (Objects.nonNull(productSku)) {
                addProductSku.setSkuPlannedShipmentCount(productSku.getSkuPlannedShipmentCount());
                addProductSku.setDirectDeliveryNum(productSku.getDirectDeliveryNum());
                addProductSku.setNonDirectDeliveryNum(productSku.getNonDirectDeliveryNum());
                addProductSku.setAmount(productSku.getAmount());
                addProductSku.setBcAmount(productSku.getBcAmount());
            }
            // 无量的备货方式占位行计划/直发/非直发为空，空值归零落库，
            // 避免下一轮撤回重建把 NULL 行原样传递导致下游查询空指针
            addProductSku.setSkuPlannedShipmentCount(
                    Objects.requireNonNullElse(addProductSku.getSkuPlannedShipmentCount(), BigDecimal.ZERO));
            addProductSku.setDirectDeliveryNum(
                    Objects.requireNonNullElse(addProductSku.getDirectDeliveryNum(), BigDecimal.ZERO));
            addProductSku.setNonDirectDeliveryNum(
                    Objects.requireNonNullElse(addProductSku.getNonDirectDeliveryNum(), BigDecimal.ZERO));
            result.add(addProductSku);
        }
        return result;
    }

    /**
     * 其他生效出运单的已承载数量。
     * 执行中已审批单按本单已发送量（标品+赠品）承载，为0时不占位；
     * 已完成单按实际出库（标品+赠品）承载，实际出库为空的历史单退回计划口径；
     * 未完成单按直发+非直发计划占位，拆分数量为空时退回计划发货数量。
     *
     * @param wmsSentProductInfoRespVo 其他生效出运单sku汇总行
     * @return 已承载数量
     */
    private BigDecimal carriedQuantity(WmsSentProductInfoRespVo wmsSentProductInfoRespVo) {
        BigDecimal actualSent = AmountUtil.add(wmsSentProductInfoRespVo.getNormalQuantity(),
                wmsSentProductInfoRespVo.getGiveawayQuantity());
        if (Objects.equals(BizOrderStatusEnum.EXECUTE.getValue(), wmsSentProductInfoRespVo.getBillStatus())) {
            return actualSent;
        }
        if (Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), wmsSentProductInfoRespVo.getBillStatus())
                && actualSent.compareTo(BigDecimal.ZERO) > 0) {
            return actualSent;
        }
        BigDecimal splitQuantity = AmountUtil.add(wmsSentProductInfoRespVo.getDirectDeliveryNum(),
                wmsSentProductInfoRespVo.getNonDirectDeliveryNum());
        return splitQuantity.compareTo(BigDecimal.ZERO) > 0
                ? splitQuantity : AmountUtil.add(wmsSentProductInfoRespVo.getSkuPlannedShipmentCount());
    }

    /**
     * 新增出运计划单产品信息
     *
     * @param wmsInvoiceProducts 新增出运计划单产品信息
     */
    private void handlerAddInvoiceProduct(List<WmsInvoiceProduct> wmsInvoiceProducts) {
        if (CollUtil.isEmpty(wmsInvoiceProducts)) {
            return;
        }
        // 产品信息新增
        wmsInvoiceProductService.saveBatch(wmsInvoiceProducts);

        // sku合并数据增加
        List<WmsInvoiceProductSku> skuList = wmsInvoiceProducts.stream().flatMap(pd -> pd.getSkuList().stream()).toList();
        wmsInvoiceProductSkuService.saveBatch(skuList);
    }
}
