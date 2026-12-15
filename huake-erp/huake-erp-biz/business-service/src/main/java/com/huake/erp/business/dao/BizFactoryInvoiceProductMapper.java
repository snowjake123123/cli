package com.huake.erp.business.dao;


import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import com.huake.erp.business.vo.req.BizNoticeFactoryDirectDeliveryProductVo;
import com.huake.erp.business.vo.resp.BizFactoryInvoiceVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工厂发货单产品信息
 *
 * @author kimi
 * @since 2024-07-02
 **/

@Mapper
public interface BizFactoryInvoiceProductMapper extends JhBaseMapper<BizFactoryInvoiceProduct> {

    /**
     * 根据工厂单产品信息查询工厂发货单产品信息
     *
     * @param bizNoticeFactoryDirectDeliveryProductVos 工厂单产品信息
     * @return 工厂发货单产品信息
     */
    List<BizFactoryInvoiceVo> selectFactoryData(@Param("products") List<BizNoticeFactoryDirectDeliveryProductVo> bizNoticeFactoryDirectDeliveryProductVos);

    List<BizFactoryInvoiceProduct> selectFactoryInvoiceProduct(@Param("noticeIds") List<Long> noticeIds, @Param("orderStatus") Integer orderStatus);


    /**
     * 批量更新产品快照(迁移数据专用)
     *
     * @param updateProducts 要更新的产品快照列表
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateProductSnapshot(@Param("products") List<BizFactoryInvoiceProduct> updateProducts);
}
