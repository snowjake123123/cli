package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizSaleReturnProductSku;
import com.huake.erp.business.vo.resp.BizSaleReturnProductSkuRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 销售退货单-SKU明细行 Mapper
 *
 * @author lwk
 * @since 2026-06-10
 */
@Mapper
public interface BizSaleReturnProductSkuMapper extends BaseMapper<BizSaleReturnProductSku> {

    /**
     * 根据销售退货单ID获取SKU明细列表
     */
    List<BizSaleReturnProductSkuRespVo> getSkuDetailsByBillId(@Param("billId") Long billId);

    /**
     * 根据SPU产品行ID获取SKU明细列表
     */
    List<BizSaleReturnProductSkuRespVo> getSkuDetailsBySpuId(@Param("spuId") Long spuId);

    /**
     * 根据销售退货单ID集合删除SKU明细行
     */
    void deleteByBillIds(@Param("billIds") List<Long> billIds);

    /**
     * 跨租户按退货单 ID 集合查询 SKU 行（TX-100 后续：销售退货批次明细重建专用）。
     *
     * @param billIds 退货单 ID 集合
     * @return SKU 行列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleReturnProductSku> selectByBillIdsIgnoreTenant(@Param("billIds") List<Long> billIds);
}
