package com.huake.erp.business.dao;


import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizInventoryReminderProduct;
import com.huake.erp.wms.vo.resp.entry.BizInventoryReminderAndProductVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 入库提醒单产品信息
 *
 * @author kimi
 * @since 2024-07-02
 **/

@Mapper
public interface BizInventoryReminderProductMapper extends BaseMapper<BizInventoryReminderProduct> {

    /**
     * 批量插入
     */
    int insertBatch(@Param("list") List<BizInventoryReminderProduct> list);

    /**
     * 根据入库提醒单id查询产品信息
     *
     * @param noticeIds 入库提醒单id
     * @return 产品信息
     */
    List<BizInventoryReminderProduct> getProductsByNoticeIds(@Param("noticeIds") List<Long> noticeIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizInventoryReminderAndProductVo> getAllTenantOrder();

    /**
     * 批量更新产品快照(迁移数据专用)
     *
     * @param updateProducts 要更新的产品快照列表
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateProductSnapshot(@Param("products") List<BizInventoryReminderProduct> updateProducts);
}
