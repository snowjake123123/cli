package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotificationProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 开票通知单产品信息表(FmsInvoiceNotificationProduct)表数据库访问层
 *
 * @author kimi
 * @since 2023-06-12
 */
@Mapper
public interface FmsInvoiceNotificationProductMapper extends BaseMapper<FmsInvoiceNotificationProduct> {
    /**
     * 批量新增
     *
     * @param products 产品
     * @return 是否成功
     */
    int insertBatch(@Param("products") List<FmsInvoiceNotificationProduct> products);

    /**
     * 根据单据id删除
     *
     * @param orderIds 单id集合
     */
    void deleteByOrderIds(@Param("orderIds") List<Long> orderIds);

    List<FmsInvoiceNotificationProduct> getListByInvoiceId(@Param("invoiceId") Long invoiceId);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoiceNotificationProduct> getAllTenantList();

    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateSnapshotId(@Param("notificationProducts") List<FmsInvoiceNotificationProduct> notificationProducts);
}

