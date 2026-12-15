package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSku;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderProductSkuRespVo;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 售后服务产品信息表(BizSupplyReturnProduct)表数据库访问层
 *
 * @author jiangzc
 * @since 2024-12-04
 */
@Mapper
public interface BizAfterSalesOrderProductSkuMapper extends BaseMapper<BizAfterSalesOrderProductSku> {


    List<BizAfterSalesOrderProductSkuRespVo> getSkuDetailsByBillId(Long id);
}

