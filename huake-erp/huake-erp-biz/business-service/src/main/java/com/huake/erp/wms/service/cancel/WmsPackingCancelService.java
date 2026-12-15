package com.huake.erp.wms.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.cancel.IOrderRevokeService;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.business.vo.resp.MessageBillResp;
import com.huake.erp.common.annotation.RevokeHandler;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.wms.api.dto.PickCancelReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.dao.WmsPackingBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.enums.WmsCheckStatusEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.enums.WmsPackingStatusEnum;
import com.huake.erp.wms.service.PackingPickSagaService;
import com.huake.erp.wms.service.WmsInvoiceAllocationSupport;
import com.huake.erp.wms.service.WmsInvoiceService;
import com.huake.erp.wms.service.WmsPackingBaseService;
import com.huake.erp.wms.service.WmsPackingOperationLockService;
import com.huake.erp.wms.service.WmsPackingParcelGroupService;
import com.huake.erp.wms.service.WmsPackingProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 拣配包装单作废实现类
 *
 * @author jiangzc
 * @since 2024-11-13
 */
@Service
@Slf4j
@RevokeHandler(billType = BizSourceBillTypeEnum.PACKING_SHEET)
public class WmsPackingCancelService extends ServiceImpl<WmsPackingBaseMapper, WmsPackingBase> implements IOrderRevokeService {

    @Resource
    private WmsDeclarationDocumentsCancelService declarationDocumentsCancelService;
    @Resource
    private WmsOutboundDeliveryCancelService outboundDeliveryCancelService;
    @Resource
    private WmsOutQualityInspectionCancelService outQualityInspectionCancelService;
    @Resource
    private WmsPackingBaseService wmsPackingBaseService;
    @Resource
    private WmsPackingProductService wmsPackingProductService;
    @Resource
    private WmsInvoiceService wmsInvoiceService;
    @Resource
    private WmsPackingOperationLockService packingOperationLockService;
    @Resource
    private PackingPickSagaService packingPickSagaService;
    @Resource
    private WmsPackingParcelGroupService wmsPackingParcelGroupService;
    @Resource
    private WmsInvoiceAllocationSupport invoiceAllocationSupport;

    /**
     * 订单作废-根据出运计划单id列表获取拣配包装单制单人数据集合
     *
     * @param invoiceIds  出运计划单id列表
     * @param saleOrderId 发起作废的销售订单id
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(List<Long> invoiceIds, Long saleOrderId) {
        if (CollUtil.isEmpty(invoiceIds)) {
            return CollUtil.newArrayList();
        }
        List<WmsPackingBase> wmsPackingBases = baseMapper.selectList(new LambdaQueryWrapper<WmsPackingBase>()
                .in(WmsPackingBase::getSourceOrderId, invoiceIds)
                .ne(WmsPackingBase::getPreparedBy, CommonConstants.SYSTEM_BY));
        if (CollUtil.isEmpty(wmsPackingBases)) {
            return new ArrayList<>();
        }
        List<BizOrderCreatorVO> result = Lists.newArrayList();
        for (WmsPackingBase packingBase : wmsPackingBases) {
            BizOrderCreatorVO vo = new BizOrderCreatorVO();
            vo.setOrderId(packingBase.getPackingId());
            vo.setOrderType(BizSourceBillTypeEnum.PACKING_SHEET.getValue());
            vo.setOrderCode(packingBase.getBillCode());
            vo.setCreateBy(packingBase.getPreparedBy());
            vo.setCreateName(packingBase.getPreparedName());
            result.add(vo);
        }

        List<Integer> orderStatus = Arrays.asList(BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue());
        Set<Long> packingIds = wmsPackingBases.stream()
                .filter(item -> orderStatus.contains(item.getBillStatus()))
                .map(WmsPackingBase::getPackingId).collect(Collectors.toSet());
        log.info("拣配包装单查询制单人数据，已完成或执行中的拣配包装单id：{}", packingIds);
        if (CollUtil.isNotEmpty(packingIds)) {
            List<BizOrderCreatorVO> outboundDeliveryCreators = outboundDeliveryCancelService.getOrderCreatorList(packingIds);
            result.addAll(outboundDeliveryCreators);
            log.info("出库单制作人查询完成，创建人数量：{}", outboundDeliveryCreators.size());

            List<BizOrderCreatorVO> orderCreatorList = declarationDocumentsCancelService.getOrderCreatorList(packingIds);
            result.addAll(orderCreatorList);
            log.info("单证制作人查询完成，创建人数量：{}", orderCreatorList.size());
        }
        return result;
    }


    /**
     * 订单关闭-根据出运计划单id列表获取拣配包装单制单人数据集合
     *
     * @param invoiceIds  出运计划单id列表
     * @param saleOrderId 发起作废的销售订单id
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorByClose(List<Long> invoiceIds, Long saleOrderId) {
        if (CollUtil.isEmpty(invoiceIds)) {
            return CollUtil.newArrayList();
        }
        List<WmsPackingBase> wmsPackingBases = baseMapper.selectList(new LambdaQueryWrapper<WmsPackingBase>()
                .in(WmsPackingBase::getSourceOrderId, invoiceIds)
                .ne(WmsPackingBase::getPreparedBy, CommonConstants.SYSTEM_BY));
        if (CollUtil.isEmpty(wmsPackingBases)) {
            return new ArrayList<>();
        }
        List<BizOrderCreatorVO> result = Lists.newArrayList();
        for (WmsPackingBase packingBase : wmsPackingBases) {
            // 关闭 需要过滤掉已完成出运计划单
            if (BizOrderStatusEnum.COMPLETED.getValue().equals(packingBase.getBillStatus())) {
                continue;
            }
            BizOrderCreatorVO vo = new BizOrderCreatorVO();
            vo.setOrderId(packingBase.getPackingId());
            vo.setOrderType(BizSourceBillTypeEnum.PACKING_SHEET.getValue());
            vo.setOrderCode(packingBase.getBillCode());
            vo.setCreateBy(packingBase.getPreparedBy());
            vo.setCreateName(packingBase.getPreparedName());
            result.add(vo);
        }

        List<Integer> orderStatus = Arrays.asList(BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue());
        Set<Long> packingIds = wmsPackingBases.stream()
                .filter(item -> orderStatus.contains(item.getBillStatus()))
                .map(WmsPackingBase::getPackingId).collect(Collectors.toSet());
        log.info("拣配包装单查询制单人数据，已完成或执行中的拣配包装单id：{}", packingIds);
        if (CollUtil.isNotEmpty(packingIds)) {
            List<BizOrderCreatorVO> outboundDeliveryCreators = outboundDeliveryCancelService.getCloseSourceOrderCreatorList(saleOrderId);
            result.addAll(outboundDeliveryCreators);
            log.info("出库单制作人查询完成，创建人数量：{}", outboundDeliveryCreators.size());

            List<BizOrderCreatorVO> orderCreatorList = declarationDocumentsCancelService.getOrderCreatorByClose(packingIds);
            result.addAll(orderCreatorList);
            log.info("单证制作人查询完成，创建人数量：{}", orderCreatorList.size());
        }
        return result;
    }

    /**
     * 根据出运计划单id冻结拣配包装单
     *
     * @param invoiceIds 出运计划单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> invoiceIds) {
        log.info("WmsPackingCancelService::freezeOrderWithBackward: {}", invoiceIds);
        if (CollUtil.isEmpty(invoiceIds)) {
            return;
        }
        List<WmsPackingBase> wmsPackingBases =
                baseMapper.selectList(new LambdaQueryWrapper<WmsPackingBase>().in(WmsPackingBase::getSourceOrderId, invoiceIds));
        if (CollUtil.isEmpty(wmsPackingBases)) {
            return;
        }
        update(new LambdaUpdateWrapper<WmsPackingBase>()
                .set(WmsPackingBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(WmsPackingBase::getSourceOrderId, invoiceIds));

        //引用下游单据
        List<Integer> orderStatus = Arrays.asList(BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue());
        Set<Long> packingIds = wmsPackingBases.stream()
                .filter(item -> orderStatus.contains(item.getBillStatus()))
                .map(WmsPackingBase::getPackingId).collect(Collectors.toSet());
        log.info("拣配包装单冻结数据，已完成或执行中的拣配包装单id：{}", packingIds);
        if (CollUtil.isNotEmpty(packingIds)) {
            outboundDeliveryCancelService.freezeOrderWithBackward(CollUtil.newArrayList(packingIds), BizSourceBillTypeEnum.PACKING_SHEET.getValue());
            declarationDocumentsCancelService.freezeOrder(packingIds);
        }
        outQualityInspectionCancelService.freezeOrder(wmsPackingBases.stream()
                .map(WmsPackingBase::getPackingId).collect(Collectors.toList()));
    }

    /**
     * 根据出运计划单id解冻拣配包装单
     *
     * @param invoiceIds 出运计划单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> invoiceIds) {
        log.info("WmsPackingCancelService::unFreezeOrderWithBackward: {}", invoiceIds);
        if (CollUtil.isEmpty(invoiceIds)) {
            return;
        }
        List<WmsPackingBase> wmsPackingBases =
                baseMapper.selectList(new LambdaQueryWrapper<WmsPackingBase>().in(WmsPackingBase::getSourceOrderId, invoiceIds));
        if (CollUtil.isEmpty(wmsPackingBases)) {
            return;
        }
        update(new LambdaUpdateWrapper<WmsPackingBase>()
                .set(WmsPackingBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(WmsPackingBase::getSourceOrderId, invoiceIds));

        //引用下游单据
        Set<Long> packingIds = wmsPackingBases.stream().map(WmsPackingBase::getPackingId).collect(Collectors.toSet());
        log.info("拣配包装单解冻数据，已完成或执行中的拣配包装单id：{}", packingIds);
        outboundDeliveryCancelService.unFreezeOrderWithBackward(CollUtil.newArrayList(packingIds), BizSourceBillTypeEnum.PACKING_SHEET.getValue());
        declarationDocumentsCancelService.unFreezeOrder(packingIds);
        outQualityInspectionCancelService.unFreezeOrder(Lists.newArrayList(packingIds));
    }

    /**
     * 执行作废操作
     *
     * @param invoiceBases    出运计划单
     * @param operateTypeEnum 操作类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(List<WmsInvoiceBase> invoiceBases, BizOrderOperateTypeEnum operateTypeEnum, String operateName) {
        cancelOrder(invoiceBases, operateTypeEnum, operateName, List.of());
    }

    /**
     * 作废出运计划相关单据时，检查未结束任务，但排除本事务已登记的冲销任务。
     *
     * @param invoiceBases    出运计划单
     * @param operateTypeEnum 操作类型
     * @param excludeSagaIds  本事务已登记的冲销任务ID，检查未结束任务时排除
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(List<WmsInvoiceBase> invoiceBases, BizOrderOperateTypeEnum operateTypeEnum,
                            String operateName, List<Long> excludeSagaIds) {
        List<Long> invoiceIds = invoiceBases.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        log.info("WmsPackingCancelService::cancelOrder: {}", invoiceIds);
        if (CollUtil.isEmpty(invoiceIds)) {
            return;
        }
        List<WmsPackingBase> wmsPackingBases = baseMapper.selectList(new LambdaQueryWrapper<WmsPackingBase>().in(WmsPackingBase::getSourceOrderId, invoiceIds));
        if (CollUtil.isEmpty(wmsPackingBases)) {
            return;
        }
        guardPackingMutation(wmsPackingBases, excludeSagaIds);
        // 需要跟随出运计划单作废的拣配包装单
        List<WmsPackingBase> pcList = Lists.newArrayList(wmsPackingBases);
        List<Long> packIds = wmsPackingBases.stream().map(WmsPackingBase::getPackingId).collect(Collectors.toList());
        LambdaUpdateWrapper<WmsPackingBase> updateWrapper = new LambdaUpdateWrapper<WmsPackingBase>()
                .set(WmsPackingBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(WmsPackingBase::getPackingId, packIds);
        Boolean isClose = operateTypeEnum.isClose();
        List<Long> completeInvoiceIds = invoiceBases.stream().filter(item ->
                BizOrderStatusEnum.COMPLETED.getValue().equals(item.getBillStatus())).map(WmsInvoiceBase::getInvoiceId).toList();
        if (isClose && CollUtil.isNotEmpty(completeInvoiceIds)) {
            // 如果是关闭 排除已完成
            updateWrapper.notIn(WmsPackingBase::getSourceOrderId, completeInvoiceIds);
            pcList = pcList.stream().filter(item -> !completeInvoiceIds.contains(item.getSourceOrderId())).toList();
        }
        update(updateWrapper);

        //引用下游单据
        List<Integer> orderStatus = Arrays.asList(BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue());
        Set<Long> packingIds = wmsPackingBases.stream()
                .filter(item -> orderStatus.contains(item.getBillStatus()))
                .map(WmsPackingBase::getPackingId).collect(Collectors.toSet());
        log.info("拣配包装单作废数据，已完成或执行中的拣配包装单id：{}", packingIds);
        if (CollUtil.isNotEmpty(packingIds)) {
            if (isClose) {
                outboundDeliveryCancelService.sourceCloseOrderCancel(CollUtil.newArrayList(packingIds), BizSourceBillTypeEnum.PACKING_SHEET.getValue(), operateName);
            } else {
                outboundDeliveryCancelService.cancelOrder(CollUtil.newArrayList(packingIds), BizSourceBillTypeEnum.PACKING_SHEET.getValue(), operateTypeEnum, operateName);
            }
        }
        if (isClose) {
            outQualityInspectionCancelService.cancelOrder(pcList, operateTypeEnum);
            declarationDocumentsCancelService.cancelOrder(pcList.stream().map(WmsPackingBase::getPackingId).collect(Collectors.toSet()));
        } else {
            outQualityInspectionCancelService.cancelOrder(wmsPackingBases, operateTypeEnum);
            declarationDocumentsCancelService.cancelOrder(Sets.newHashSet(packIds));
        }
    }


    public void checkOrderCancel(Set<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum) throws ServiceException {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<WmsPackingBase> entryBases = list(new LambdaQueryWrapper<WmsPackingBase>()
                .in(WmsPackingBase::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        Set<Long> entryIds = entryBases.stream().map(WmsPackingBase::getPackingId).collect(Collectors.toSet());
        outboundDeliveryCancelService.checkOrderCancel(entryIds, operateTypeEnum);
    }

    /**
     * 根据上游单据校验下游单据是否存在已完成的数据
     *
     * @param sourceOrderIds
     * @return
     */
    public boolean checkRevoke(List<Long> sourceOrderIds) {
        List<WmsPackingBase> packingBases = list(new LambdaQueryWrapper<WmsPackingBase>()
                .in(WmsPackingBase::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(packingBases)) {
            return false;
        }
        return packingBases.stream().anyMatch(packingBase ->
                BizOrderStatusEnum.COMPLETED.getValue().equals(packingBase.getBillStatus()));
    }


    /**
     * 按出运计划单ID撤销拣配包装单及下游单据；检查未结束任务时排除当前撤回任务。
     *
     * @param invoiceIds 出运计划单ID列表
     * @param messageBillRespList 消息单据响应列表
     * @param excludeSagaId 当前撤回任务ID，检查未结束任务时排除
     */
    @Transactional(rollbackFor = Exception.class)
    public void doRevokeByInvoiceIds(List<Long> invoiceIds, List<MessageBillResp> messageBillRespList,
                                     Long excludeSagaId) {
        log.info("根据出运计划单ID撤销拣配包装单 invoiceIds = {}", invoiceIds);
        if (CollUtil.isEmpty(invoiceIds)) {
            return;
        }
        // 查询拣配包装单
        List<WmsPackingBase> packingBases = list(new LambdaQueryWrapper<WmsPackingBase>()
                .in(WmsPackingBase::getSourceOrderId, invoiceIds));
        if (CollUtil.isEmpty(packingBases)) {
            return;
        }
        guardPackingMutation(packingBases,
                excludeSagaId == null ? List.of() : List.of(excludeSagaId));
        // 获取拣配包装单ID集合
        List<Long> packingIds = packingBases.stream().map(WmsPackingBase::getPackingId).collect(Collectors.toList());
        // 删除下游出库检验单
        outQualityInspectionCancelService.doRevokeByPackingIds(packingIds, messageBillRespList);
        // 删除拣配包装单id集合
        wmsPackingBaseService.physicalDelete(packingIds, excludeSagaId);
        // 增加删除的信息
        packingBases.forEach(item -> messageBillRespList.add(
                new MessageBillResp(BizSourceBillTypeEnum.PACKING_SHEET.getValue(), item.getPreparedBy(), item.getBillCode())));
    }

    @Override
    public BaseResult<Object> doCheckRevoke(Long orderId, Integer orderType) {
        // 已作废的装箱单不能发起撤回
        WmsPackingBase wmsPackingBase = getById(orderId);
        if (Objects.isNull(wmsPackingBase)) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_EXIST);
        }
        if (BizOrderStatusEnum.CANCELLED.getValue().equals(wmsPackingBase.getBillStatus())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }
        // 下游关联 销售出库单 为"未完成"才可以撤回 , 不可撤回错误提示：存在待审核或已提交的下游单据,无法撤回!
        List<WmsOutboundDeliveryBase> outboundDeliveryBaseList = outboundDeliveryCancelService.getOutBoundDeliveryByPackingId(orderId, orderType);
        long count = outboundDeliveryBaseList.stream().filter(item -> !BizOrderStatusEnum.UN_COMPLETED.getValue().equals(item.getBillStatus())).count();
        if (count > 0) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }
        return BaseResult.ofSuccess();
    }


    @Override
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PACKING_SHEET, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#orderId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> doRevoke(Long orderId, Integer orderType) {
        WmsPackingBase wmsPackingBase = baseMapper.selectById(orderId);
        if (wmsPackingBase == null) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_EXIST);
        }
        guardPackingMutation(List.of(wmsPackingBase));
        // 1. 调用原撤回方法清理下游单据，保留来源出运计划单和库存历史记录。
        // 删除报关单证
        declarationDocumentsCancelService.deleteDeclarationDocumentsBySourceInfo(orderId, orderType);

        // 删除销售出库单
        outboundDeliveryCancelService.deleteOutboundDeliveryBySourceInfo(orderId, orderType);

        // 删除出库检验单
        outQualityInspectionCancelService.deleteOutQualityInspectionBySourceInfo(orderId);

        // 2. 回退打包状态并清理旧包裹，后续由原生成入口重新打包。
        wmsInvoiceService.rollBackPackingStatus(wmsPackingBase.getSourceOrderId());

        // 当前单据回退到未完成、未提交，送检状态 回退到未送检
        wmsPackingBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());

        //根据产品信息设置产品的检验状态
        wmsPackingBase.setCheckStatus(WmsCheckStatusEnum.UN_INSPECTION.getValue());
        List<WmsPackingProduct> packingProductInfos = wmsPackingProductService.getPackingProductInfos(orderId);
        if (packingProductInfos.stream().allMatch(info ->
                Objects.equals(info.getOutWarehouseType(), WmsInspectionTypeEnum.FREE_INSPECTION.getValue()))) {
            wmsPackingBase.setCheckStatus(WmsCheckStatusEnum.EXEMPT_INSPECTION.getValue());
        }
        packingProductInfos.forEach(info -> {
            info.setPackingStatus(WmsPackingStatusEnum.UN_PACKING.getValue());
            info.setPackingNum(BigDecimal.ZERO);
            if (!Objects.equals(info.getOutWarehouseType(), WmsInspectionTypeEnum.FREE_INSPECTION.getValue())) {
                info.setQualifiedNum(BigDecimal.ZERO);
            }
        });
        wmsPackingProductService.updateBatchById(packingProductInfos);
        // 删除包裹组信息(包裹信息、关联关系)
        wmsPackingParcelGroupService.deleteParcelsByGroups(packingProductInfos);
        updateById(wmsPackingBase);
        log.info("拣配本地单据及打包状态已撤回，packingId={}", orderId);

        // 撤回必须回退 WMS 已拣事实：首次提交的动作 7 已把分配推进到已拣待发，不登记动作 8 撤销拣货，
        // 再次提交时无行可拣会报 44602；无已拣事实（如从未提交）时跳过登记。
        // 跨销售订单合并单按订单拆分撤销请求，各自占用身份与幂等操作号
        List<WarehouseOperationReqDto<PickCancelReqDto>> pickCancelRequests =
                invoiceAllocationSupport.buildPackingPickCancelRequests(wmsPackingBase);
        if (CollUtil.isNotEmpty(pickCancelRequests)) {
            packingPickSagaService.registerCancel(pickCancelRequests, wmsPackingBase);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 锁定作废或撤销涉及的全部拣配单，并阻断已经登记动作 7 的执行中单据。
     *
     * @param packingBases 待变更的拣配包装单
     */
    private void guardPackingMutation(List<WmsPackingBase> packingBases) {
        guardPackingMutation(packingBases, List.of());
    }

    /**
     * 锁定作废或撤销涉及的全部拣配单；存在未结束的确认拣货任务（动作7）时拒绝操作，检查时可排除本事务登记的冲销任务。
     *
     * @param packingBases 待变更的拣配包装单
     * @param excludeSagaIds 本事务已登记的冲销任务ID，检查未结束任务时排除
     */
    private void guardPackingMutation(List<WmsPackingBase> packingBases, List<Long> excludeSagaIds) {
        packingOperationLockService.acquireAll(packingBases);
        List<Long> packingIds = packingBases.stream().map(WmsPackingBase::getPackingId)
                .distinct().sorted().toList();
        if (packingPickSagaService.isProcessing(packingIds, excludeSagaIds)) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
    }
}
