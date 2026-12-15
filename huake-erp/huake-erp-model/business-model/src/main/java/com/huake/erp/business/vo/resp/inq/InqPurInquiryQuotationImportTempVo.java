package com.huake.erp.business.vo.resp.inq;

import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 采购询价单产品报价信息导入导出表
 *
 * @author kimi
 * @since 2026-01-20
 */
@Data
@ApiModel(value = "InqPurInquiryQuotationImportExportListVo", description = "采购询价单产品报价信息导入导出表")
public class InqPurInquiryQuotationImportTempVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Map<Long, InqSaleInquiryProductSpu> productMap = new HashMap<>();
    private List<InqPurInquiryProductQuotation> addQuotationList = new ArrayList<>();
    private List<InqPurInquiryProductQuotation> editQuotationList = new ArrayList<>();
    private List<Long> syncLadderAndPackageQuotationIds = new ArrayList<>();
    private List<Long> addHistoryQuotationIds = new ArrayList<>();
    private List<String> addMessagePdNames = new ArrayList<>();
}
