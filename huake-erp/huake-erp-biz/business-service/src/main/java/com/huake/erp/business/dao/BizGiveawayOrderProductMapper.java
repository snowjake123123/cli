package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizGiveawayOrderProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 赠品订单产品信息数据库访问层
 *
 * @author jiangzc
 * @since 2023-09-18
 */
@Mapper
public interface BizGiveawayOrderProductMapper extends BaseMapper<BizGiveawayOrderProduct> {

    /**
     * 根据赠品订单查看产品信息
     *
     * @param orderId 赠品订单id
     * @param page    分页
     * @return 产品信息列表
     */
    Page<BizGiveawayOrderProduct> findProducts(@Param("orderId") Long orderId,
                                               Page<BizDomesticOrderProduct> page);
}
