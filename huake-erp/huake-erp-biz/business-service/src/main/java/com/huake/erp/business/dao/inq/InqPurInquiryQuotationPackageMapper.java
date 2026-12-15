package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryQuotationPackage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 采购询价单产品报价信息包装信息表(InqPurInquiryQuotationPackage)表实体类(InqPurInquiryQuotationPackage)表数据库访问层
 *
 * @author kimi
 * @since 2026-01-07
 */
@Mapper
public interface InqPurInquiryQuotationPackageMapper extends BaseMapper<InqPurInquiryQuotationPackage> {

    @Update("UPDATE biz_inq_pur_inquiry_quotation_package " +
            "SET is_print_data = CASE WHEN id = #{packageId} THEN TRUE ELSE FALSE END " +
            "WHERE quotation_pd_id = #{quotationPdId}")
    void setPackagePrintData(@Param("packageId") Long packageId, @Param("quotationPdId") Long quotationPdId);
}
