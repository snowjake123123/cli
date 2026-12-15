package com.huake.erp.common.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.common.vo.BizCommonOrderInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 业务-订单溯源表(WmsOrderTrace) 数据库访问层
 *
 * @author wangkai
 * @since 2023-05-05
 */
@Mapper
public interface BizCommonOrderQueryMapper {
    /**
     * 查询关联订单-表格数据
     *
     * @return 表格数据
     */
    @InterceptorIgnore(tenantLine = "true")
    BizCommonOrderInfo queryOrderInfo(@Param("orderId") Long orderId,
                                      @Param("orderType") Integer orderType);
}

