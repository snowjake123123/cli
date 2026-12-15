package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.vo.resp.BizProductionOrderAndProductVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 生产任务单-产品信息表(BizProductionOrderProduct)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-04-04
 */
@Mapper
public interface BizProductionOrderProductMapper extends JhBaseMapper<BizProductionOrderProduct> {

    List<BizProductionOrderProduct> getProductByOrderId(@Param("orderId") Long orderId);

    Page<BizProductionOrderProduct> getProductByOrderId(@Param("orderId") Long orderId, Page<BizProductionOrderProduct> page);

    @InterceptorIgnore(tenantLine = "true")
    List<BizProductionOrderAndProductVo> getProductionOrderAndProductsByIds(@Param("productionIds") Set<Long> productionIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizProductionOrderAndProductVo> getAllTenantOrder();

    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateSnapshotId(@Param("updateProducts") List<BizProductionOrderProduct> updateProducts);
}
