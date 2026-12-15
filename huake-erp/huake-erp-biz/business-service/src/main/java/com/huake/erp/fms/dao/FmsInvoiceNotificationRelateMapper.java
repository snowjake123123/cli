package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 开票通知单关联订单表(FmsInvoiceNotificationRelate)表数据库访问层
 *
 * @author kimi
 * @since 2023-06-12
 */
@Mapper
public interface FmsInvoiceNotificationRelateMapper extends BaseMapper<FmsInvoiceNotificationRelate> {
    /**
     * 批量新增
     *
     * @param relateList 关联订单
     * @return 是否成功
     */
    int insertBatch(@Param("relateList") List<FmsInvoiceNotificationRelate> relateList);

    /**
     * 根据单据id删除
     *
     * @param orderIds 单id集合
     */
    void deleteByOrderIds(@Param("orderIds") List<Long> orderIds);

}

