package com.huake.erp.business.service.inq;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqSaleInquiryMapper;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.Objects;

/**
 * 销售询价单更新出发服务类
 *
 * @author heyangyang
 * @since 2026-01-15
 */

@Service
public class InqSaleInquiryChangeService extends ServiceImpl<InqSaleInquiryMapper, InqSaleInquiry> {

    @Resource
    private InqSaleInquiryPermissionService inqSaleInquiryPermissionService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;

    /**
     * 更新销售询价单更新时间
     *
     * @param inqSaleInquiry
     */
    public void updateInqSaleInquiryUpdateTime(Long inqSaleInquiry) {
        LambdaUpdateWrapper<InqSaleInquiry> updateWrapper = new LambdaUpdateWrapper<InqSaleInquiry>()
                .eq(InqSaleInquiry::getInquiryId, inqSaleInquiry)
                .set(InqSaleInquiry::getUpdateTime, new Date());
        update(updateWrapper);
    }

    /**
     * 根据销售询价单/采购询价单更新销售询价单的时间
     *
     * @param inquiryId 销售询价单id
     */
    public void updateInqSaleInquiryUpdateTimeByInquiryId(Long inquiryId) {
        LambdaUpdateWrapper<InqSaleInquiry> updateWrapper = new LambdaUpdateWrapper<InqSaleInquiry>()
                .eq(InqSaleInquiry::getInquiryId, inquiryId)
                .or()
                .eq(InqSaleInquiry::getPurInquiryId, inquiryId)
                .set(InqSaleInquiry::getUpdateTime, new Date());
        update(updateWrapper);
    }

    /**
     * 根据报价单信息更新销售询价单的更新时间
     *
     * @param quoteId 报价单id
     */

    public void updateInqSaleInquiryUpdateTimeByQuoteId(Long quoteId) {
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryQuoteId(quoteId);
        updateInqSaleInquiryUpdateTime(inqSaleInquiry.getInquiryId());
    }

    /**
     * 更新销售询价单的报价次数
     *
     * @param inquiryId 销售询价单的id
     */
    public void updateQuotedCount(Long inquiryId) {
        InqSaleInquiry inqSaleInquiry = getById(inquiryId);
        // 无采购询价单，无报价次数
        if (Objects.isNull(inqSaleInquiry.getPurInquiryId())) {
            return;
        }
        long count = inqPurInquiryProductQuotationService.getBaseMapper().countQuotationByInquiryId(inqSaleInquiry.getPurInquiryId());
        update(new LambdaUpdateWrapper<InqSaleInquiry>()
                .eq(InqSaleInquiry::getInquiryId, inquiryId)
                .set(InqSaleInquiry::getQuotedCount, count));
    }

    /**
     * 根据采购询价单id更新销售询价单的报价次数
     *
     * @param purInquiryId 采购询价单id
     */
    public void updateQuotedCountByPurInquiryId(Long purInquiryId) {
        InqPurInquirySheet inqPurInquirySheet = inqPurInquirySheetService.getById(purInquiryId);
        if (Objects.isNull(inqPurInquirySheet)) {
            return;
        }
        updateQuotedCount(inqPurInquirySheet.getSourceOrderId());
    }


}
