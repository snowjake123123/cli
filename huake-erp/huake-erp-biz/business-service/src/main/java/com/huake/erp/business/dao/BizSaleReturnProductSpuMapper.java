package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleReturnProductSpu;
import com.huake.erp.business.vo.resp.BizSaleReturnProductSpuRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 销售退货单-SPU产品行 Mapper
 *
 * @author lwk
 * @since 2026-06-10
 */
@Mapper
public interface BizSaleReturnProductSpuMapper extends BaseMapper<BizSaleReturnProductSpu> {

    /**
     * 根据销售退货单ID获取SPU产品列表（含快照信息）
     */
    List<BizSaleReturnProductSpuRespVo> getSpuDetailsByBillId(@Param("billId") Long billId);

    /**
     * 根据销售退货单ID分页查询SPU产品列表（含快照信息）
     */
    Page<BizSaleReturnProductSpuRespVo> pageSpuDetailsByBillId(@Param("page") Page<BizSaleReturnProductSpuRespVo> page, @Param("billId") Long billId);

    /**
     * 根据销售退货单ID集合删除SPU产品行
     */
    void deleteByBillIds(@Param("billIds") List<Long> billIds);

    /**
     * 查询全部租户的SPU数据（忽略租户过滤，用于迁移幂等检查）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleReturnProductSpu> getAllTenantSpuList();
}
