package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.resp.trace.BizPurchaseTraceInvoiceStubVo;
import com.huake.erp.fms.dao.FmsInvoiceStubWriteOffDetailMapper;
import com.huake.erp.fms.entity.FmsInvoiceStubWriteOffDetail;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubFlatDTO;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubViewVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 发票存根核销明细表(FmsInvoiceStubWriteOffDetail)表服务实现类
 *
 * @author kimi
 * @since 2026-06-11
 */
@Service
public class FmsInvoiceStubWriteOffDetailService extends ServiceImpl<FmsInvoiceStubWriteOffDetailMapper, FmsInvoiceStubWriteOffDetail> {

    /**
     * 根据存根ID查询核销明细列表（仅有效）
     *
     * @param invoiceStubId 存根ID
     * @return 核销明细列表
     */
    public List<FmsInvoiceStubWriteOffDetail> listByStubIdOnlyValid(Long invoiceStubId) {
        return baseMapper.listByStubId(invoiceStubId, 1);
    }

    /**
     * 根据存根ID批量逻辑删除核销明细
     *
     * @param invoiceStubIds 存根ID列表
     */
    public void deleteByStubIds(List<Long> invoiceStubIds) {
        if (CollUtil.isEmpty(invoiceStubIds)) {
            return;
        }
        baseMapper.deleteByStubIds(invoiceStubIds);
    }

    /**
     * 根据单个存根ID逻辑删除核销明细
     *
     * @param invoiceStubId 存根ID
     */
    public void deleteByStubId(Long invoiceStubId) {
        deleteByStubIds(Collections.singletonList(invoiceStubId));
    }

    public boolean checkExistingWriteOffRecord(Long invoiceStubId) {
        return CollUtil.isNotEmpty(baseMapper.listByStubId(invoiceStubId, 1));
    }

    public List<FmsOutputInvoiceStubViewVo> getRelInvoiceStubBySaleOrderId(Long invoiceId, Integer invoiceOrderType, Long saleOrderId, Integer saleOrderType, Integer source) {
        Integer sourceInvoiceOrderType = 0;
        if (BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 2;
        } else if (BizSourceBillTypeEnum.INPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 1;
        }

        return baseMapper.getRelInvoiceStubBySaleOrderId(invoiceId, sourceInvoiceOrderType, saleOrderId, saleOrderType, source);
    }


    public List<FmsOutputInvoiceStubViewVo> getRelInvoiceStubForSaleTrace(Integer invoiceOrderType, Long saleOrderId, Integer saleOrderType) {

        Integer sourceInvoiceOrderType = 0;
        if (BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 2;
        } else if (BizSourceBillTypeEnum.INPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 1;
        }

        return baseMapper.getRelInvoiceStubForSaleTrace(sourceInvoiceOrderType, saleOrderId, saleOrderType);
    }

    public List<FmsOutputInvoiceStubFlatDTO> getRelInvoiceStubForEdit(List<FmsOutputInvoice> fmsOutputInvoices, Integer invoiceOrderType, Long orgId) {
        Integer sourceInvoiceOrderType = 0;
        if (BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 2;
        } else if (BizSourceBillTypeEnum.INPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 1;
        }

        return baseMapper.getRelInvoiceStubForEdit(fmsOutputInvoices, sourceInvoiceOrderType, orgId);
    }

    public List<FmsOutputInvoiceStubFlatDTO> getRelInvoiceStubForEditForInput(List<FmsInputInvoice> fmsInputInvoices, Integer invoiceOrderType, Long orgId) {
        if (CollUtil.isEmpty(fmsInputInvoices)) {
            return Collections.emptyList();
        }
        Integer sourceInvoiceOrderType = 0;
        if (BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 2;
        } else if (BizSourceBillTypeEnum.INPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 1;
        }

        return baseMapper.getRelInvoiceStubForEditForInput(fmsInputInvoices, sourceInvoiceOrderType, orgId);
    }

    public List<FmsInvoiceStubWriteOffDetail> getRelInvoiceStubForView(List<Long> invoiceSubIds, Long invoiceId, Integer invoiceOrderType, Long orgId, Integer source) {
        Integer sourceInvoiceOrderType = 0;
        if (BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 2;
        } else if (BizSourceBillTypeEnum.INPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 1;
        }

        LambdaQueryWrapper<FmsInvoiceStubWriteOffDetail> eq = new LambdaQueryWrapper<FmsInvoiceStubWriteOffDetail>()
                .in(FmsInvoiceStubWriteOffDetail::getInvoiceStubId, invoiceSubIds)
                .eq(FmsInvoiceStubWriteOffDetail::getSourceInvoiceType, sourceInvoiceOrderType)
                .eq(FmsInvoiceStubWriteOffDetail::getSourceInvoiceId, invoiceId)
                .eq(FmsInvoiceStubWriteOffDetail::getOrgId, orgId)
                .eq(FmsInvoiceStubWriteOffDetail::getStatus, 1)
                .eq(FmsInvoiceStubWriteOffDetail::getOffsetFlag, 0);
        return baseMapper.selectList(eq);
    }

    public List<FmsInvoiceStubWriteOffDetail> getRelInvoiceStubWriteOffDetailForSaleTrace(List<Long> invoiceSubIds,
                                                                                          Integer invoiceOrderType,
                                                                                          Long orderId, Integer orderType,
                                                                                          Long orgId) {
        Integer sourceInvoiceOrderType = 0;
        if (BizSourceBillTypeEnum.OUTPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 2;
        } else if (BizSourceBillTypeEnum.INPUT_INVOICE.getValue().equals(invoiceOrderType)) {
            sourceInvoiceOrderType = 1;
        }

        return baseMapper.selectList(new LambdaQueryWrapper<FmsInvoiceStubWriteOffDetail>()
                .in(FmsInvoiceStubWriteOffDetail::getInvoiceStubId, invoiceSubIds)
                .eq(FmsInvoiceStubWriteOffDetail::getSourceInvoiceType, sourceInvoiceOrderType)
                .eq(FmsInvoiceStubWriteOffDetail::getSourceOrderId, orderId)
                .eq(FmsInvoiceStubWriteOffDetail::getSourceOrderType, orderType)
                .eq(FmsInvoiceStubWriteOffDetail::getOrgId, orgId)
                .eq(FmsInvoiceStubWriteOffDetail::getStatus, 1)
                .eq(FmsInvoiceStubWriteOffDetail::getOffsetFlag, 0));
    }

    public List<FmsInvoiceStubWriteOffDetail> getWriteOffDetailByStubIds(List<Long> updateStubsIds) {
        if (CollUtil.isEmpty(updateStubsIds)) {
            return Collections.emptyList();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInvoiceStubWriteOffDetail>()
                .in(FmsInvoiceStubWriteOffDetail::getInvoiceStubId, updateStubsIds));
    }

    /**
     * 采购订单跟踪-查询进项发票核销关联的发票存根
     *
     * @param purchaseIds 采购订单id列表
     * @param orgId       组织id
     * @return 发票存根列表
     */
    public List<BizPurchaseTraceInvoiceStubVo> getRelInvoiceStubForPurchaseTrace(List<Long> purchaseIds, Long orgId) {
        if (CollUtil.isEmpty(purchaseIds)) {
            return Collections.emptyList();
        }
        return baseMapper.getRelInvoiceStubForPurchaseTrace(purchaseIds, 1,
                BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), orgId);
    }
}
