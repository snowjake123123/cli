package com.huake.erp.business.vo.resp.inq;

import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.product.vo.resp.PdSkuRespVo;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 供货商校验参数封装类
 * 用于 supplierCheckAndIsSync 方法的参数封装
 */
@Data
@AllArgsConstructor
public class SupplierCheckParamVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    // 基础配置
    private Map<String, String> importMessageMap; // 导入提示语映射
    private boolean isAllAuth; // 是否有全量权限

    // 导入数据相关
    private InqPurInquiryQuotationImportTempVo tempVo; // 导入临时VO
    private InqPurInquiryQuotationImportExportListVo importVo; // 单行导入VO
    private InqPurInquiryQuotationImportExportListVo tablePd; // 表中产品报价VO
    private InqSaleInquiryProductSpu inquiryProduct; // 询价产品SPU

    // 业务缓存映射
    private Map<String, BpSupplierArchivesBase> supplierArchivesBaseMap; // 供货商档案映射
    private Map<String, InqPurInquiryQuotationImportExportListVo> supplierQuotationMap; // 供货商报价映射
    private List<InqPurInquiryQuotationImportExportListVo> maybeDuplicatePdQuotations; // 导入产品报价映射
    private Map<String, PdSkuRespVo> skuInfoByPdIdsMap; // SKU信息映射

    // 结果收集
    private List<ImportResult> results; // 错误结果列表
    private InqPurInquiryProductQuotation inquiryProductQuotation; // 报价实体（需赋值）
}
