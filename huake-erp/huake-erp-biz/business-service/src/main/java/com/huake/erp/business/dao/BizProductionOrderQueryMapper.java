package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.vo.resp.BizProductionQuantityRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 生产任务单-基础信息(BizProductionOrderBase)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-04-04
 */
@Mapper
public interface BizProductionOrderQueryMapper extends BaseMapper<BizProductionOrderBase> {


    /**
     * 获取销售订单中已生产的产品数量
     *
     * @param saleIdList  销售订单id
     * @param skuPdIdList 产品信息
     * @return 订单中已生产产品数量
     */
    List<BizProductionQuantityRespVo> queryProductionQuantity(@Param("saleIdList") List<Long> saleIdList, @Param("skuPdIdList") List<Long> skuPdIdList);
}
