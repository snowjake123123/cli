package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.service.wms.PurchaseInTransitDispatchService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.service.FmsInputInvoiceService;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.system.dao.SysParamSettingMapper;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.SysContractService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 采购订单审核触发业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-08-24
 */
@Service
public class BizPurchaseOrderApproveService {

    @Resource
    private SysContractService sysContractService;


    @Resource
    private BizPurchaseOrderApproveService selfService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private PurchaseInTransitDispatchService purchaseInTransitDispatchService;
    @Resource
    private FmsInputInvoiceService fmsInputInvoiceService;
    @Resource
    private SysParamSettingMapper sysParamSettingMapper;

    /**
     * 采购订单审核通过触发方法
     *
     * @param formId 采购订单id
     * @return 是否成功
     */
    public PcsBizEventResult pass(Long formId) {
        selfService.purchaseAgree(formId);
        return PcsBizEventResult.success();
    }


    /**
     * 采购订单审批同意
     *
     * @param purchaseId 采购订单id
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PURCHASE_ORDER, operateType = BizOrderOperateTypeEnum.APPROVAL_AGREE, ids = "#purchaseId")
    @Transactional(rollbackFor = Exception.class)
    public void purchaseAgree(Long purchaseId) {
        // 更新母单审核状态
        purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(BizPurchaseOrderBase::getUpdateTime, new Date())
                .set(BizPurchaseOrderBase::getFlowState, PcsFlowStateEnum.AGREED.getCode())
                .eq(BizPurchaseOrderBase::getOrderId, purchaseId)
                .or()
                .eq(BizPurchaseOrderBase::getMasterOrderId, purchaseId));
        // 提交与审批均按落库状态判断合同生成，避免受流程顺序影响。
        sysContractService.tryGenerateBusinessContract(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), purchaseId, false);

    }

    /**
     * 采购订单提交后业务：在本提交事务内登记 WMS 在途可靠派发，事务提交后同步派发；
     * WMS 全部成功后由完成事务生成入库单，结果未知或完成失败由恢复任务按原报文补偿，
     * 避免“在途已形成、入库单生成失败”的跨服务不一致。
     *
     * @param formId 母单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void proceedAfterSubmission(Long formId) {
        purchaseInTransitDispatchService.dispatchPurchaseSubmit(formId);
        // 获取子单
        List<BizPurchaseOrderBase> purchaseOrderBases = purchaseOrderService
                .list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                        .eq(BizPurchaseOrderBase::getMasterOrderId, formId));
        if (CollUtil.isNotEmpty(purchaseOrderBases)) {
            for (BizPurchaseOrderBase e : purchaseOrderBases) {
                // 生成进项发票（失败抛异常，整体回滚）
                SysParamSetting autoStartParamSetting = sysParamSettingMapper.getByParamKeyAndOrgId(
                        SysParamKeyEnum.PURCHASE_SUBMIT.getParamKey(), e.getOrgId());
                if (ObjectUtil.isNotNull(autoStartParamSetting) && Boolean.TRUE.equals(Boolean.valueOf(autoStartParamSetting.getParamValue()))) {
                    fmsInputInvoiceService.generateInputInvoiceFromPurchase(e.getOrderId(), e.getOrderId(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), e.getOrderCode());
                }
            }
        } else {
            BizPurchaseOrderBase orderBase = purchaseOrderService.getById(formId);
            // 生成进项发票（失败抛异常，整体回滚）
            if (ObjectUtil.isNotNull(orderBase)) {
                SysParamSetting autoStartParamSetting = sysParamSettingMapper.getByParamKeyAndOrgId(
                        SysParamKeyEnum.PURCHASE_SUBMIT.getParamKey(), orderBase.getOrgId());
                if (ObjectUtil.isNotNull(autoStartParamSetting) && Boolean.TRUE.equals(Boolean.valueOf(autoStartParamSetting.getParamValue()))) {
                    fmsInputInvoiceService.generateInputInvoiceFromPurchase(formId,
                            orderBase.getOrderId(),
                            BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(),
                            orderBase.getOrderCode());
                }
            }
        }
    }

    /**
     * 采购订单审核驳回触发方法
     *
     * @param formId 母单id
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long formId) {
        purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                .set(BizPurchaseOrderBase::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(BizPurchaseOrderBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(BizPurchaseOrderBase::getUpdateTime, new Date())
                .eq(BizPurchaseOrderBase::getOrderId, formId)
                .or()
                .eq(BizPurchaseOrderBase::getMasterOrderId, formId));
        purchaseOrderService.clearSubmitDate(formId);
        return PcsBizEventResult.success();
    }

}
