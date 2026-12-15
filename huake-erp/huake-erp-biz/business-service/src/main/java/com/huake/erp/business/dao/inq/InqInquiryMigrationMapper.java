package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.BizInquiryResult;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.BizSaleInquiryReceiveRelate;
import com.huake.erp.business.entity.BizSaleInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSku;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import com.huake.erp.business.entity.purchase.BizPurInquirySheet;
import com.huake.erp.business.entity.purchase.BizPurInquirySkuLadderPrice;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 询价单数据迁移mapper
 *
 * @author heyangyang
 * @since 2026-04-08
 */
@Mapper
public interface InqInquiryMigrationMapper extends JhBaseMapper<InqSaleInquiry> {

    /**
     * 查询历史询价单
     *
     * @param orgId 组织Id
     * @return 询价单
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleInquirySheet> selectHistoryInquiry(@Param("orgId") Long orgId);

    /**
     * 查询历史询价单产品信息
     *
     * @param bizSaleInquirySheetIdList 询价单Id列表
     * @return 询价单产品信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleInquiryProduct> selectHistoryInquiryProduct(@Param("bizSaleInquirySheetIdList") List<Long> bizSaleInquirySheetIdList);

    /**
     * 查询历史询价单报价信息
     *
     * @param bizSaleInquirySheetIdList 询价单Id列表
     * @return 询价单报价信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizInquiryResult> selectHistoryInquiryQuotation(@Param("bizSaleInquirySheetIdList") List<Long> bizSaleInquirySheetIdList);

    /**
     * 询价单收件人信息
     *
     * @param bizSaleInquiryIdList 询价单Id列表
     * @return 询价单收件人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleInquiryReceiveRelate> selectHistoryInquiryReceiveRelate(@Param("bizSaleInquiryIdList") List<Long> bizSaleInquiryIdList);

    /**
     * 查询客户基础信息
     *
     * @param customerIdList 客户Id列表
     * @return 客户基础信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerBase> selectCustomerBaseByCustomerIds(@Param("customerIdList") List<Long> customerIdList);

    /**
     * 询价单客户信息
     *
     * @param customerIdList 客户Id列表
     * @return 客户信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerDetail> selectCustomerDetailByCustomerIds(@Param("customerIdList") List<Long> customerIdList);

    /**
     * 询价单采购产品信息
     *
     * @param saleInquirieIdList 询价单Id列表
     * @return 询价单采购产品信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizPurInquiryProductSpu> selectBizPurInquiryProduct(@Param("saleInquirieIdList") List<Long> saleInquirieIdList);

    /**
     * 询价单采购单信息
     *
     * @param purInquiryIdList 采购单Id列表
     * @return 询价单采购单信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizPurInquirySheet> selectPurInquirySheet(@Param("purInquiryIdList") List<Long> purInquiryIdList);

    /**
     * 询价单历史采购产品信息
     *
     * @param bizSaleInquirySheetIdList 询价单Id列表
     * @return 询价单历史采购产品信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizPurInquiryProductSpu> selectHistoryPurInquiryProduct(@Param("bizSaleInquirySheetIdList") List<Long> bizSaleInquirySheetIdList);

    /**
     * 询价单历史采购产品SKU信息
     *
     * @param purInquiryProductIdHistoryList 采购产品Id列表
     * @return 询价单历史采购产品SKU信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizPurInquiryProductSku> selectHistoryPurInquiryProductSku(@Param("purInquiryProductIdHistoryList") List<Long> purInquiryProductIdHistoryList);

    /**
     * 询价单历史采购产品阶梯价格信息
     *
     * @param bizSaleInquirySheetIdList 询价单Id列表
     * @return 询价单历史采购产品阶梯价格信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizPurInquirySkuLadderPrice> selectHistoryInquiryQuotationLadder(@Param("bizSaleInquirySheetIdList") List<Long> bizSaleInquirySheetIdList);

    /**
     * 询价单采购产品信息
     *
     * @param spuId 采购产品Id
     * @return 询价单采购产品信息
     */
    @InterceptorIgnore(tenantLine = "true")
    BizPurInquiryProductSpu selectBizPurInquiryProductBySpuId(@Param("spuId") Long spuId);

    /**
     * 询价单信息
     *
     * @param orgId 组织Id
     * @return 询价单信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<InqSaleInquiry> selectInquiryInfo(@Param("orgId") Long orgId);
}
