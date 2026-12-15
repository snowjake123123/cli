package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-13
 */
@Mapper
public interface BizSaleInquiryProductMapper extends BaseMapper<BizSaleInquiryProduct> {

    /**
     * 根据询价单id删除相关产品信息
     *
     * @param id 询价单id
     */
    void deleteBySheetId(@Param("id") Long id);

    Page<BizSaleInquiryProduct> viewInquiryProductInfo(@Param("id") Long id, @Param("orgId") Long orgId, Page<BizSaleInquiryProduct> page);

    List<BizSaleInquiryProduct> queryByIds(@Param("ids") List<Long> ids);

    void updateTempFileObjId(@Param("updateTempFile") List<BizSaleInquiryProduct> updateTempFile);

    void updateIsGenerateStatus(@Param("saleInquiryProductIds") List<Long> saleInquiryProductIds);
}
