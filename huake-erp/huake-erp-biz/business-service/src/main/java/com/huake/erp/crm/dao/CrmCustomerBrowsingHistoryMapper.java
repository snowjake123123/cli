package com.huake.erp.crm.dao;

import cn.hutool.core.date.DateTime;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmCustomerBrowsingHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 客户-用户浏览记录信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-08-23
 */
@Mapper
public interface CrmCustomerBrowsingHistoryMapper extends BaseMapper<CrmCustomerBrowsingHistory> {

    /**
     * 删除客户浏览历史数据
     */
    @InterceptorIgnore(tenantLine = "true")
    void removeCustomerBrowsingHistory(@Param("startDate") DateTime startDate);

}
