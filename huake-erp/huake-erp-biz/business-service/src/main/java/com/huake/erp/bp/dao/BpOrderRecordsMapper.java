package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.vo.req.BpSupplierRecordVo;
import com.huake.erp.bp.vo.resp.PdSupplierDealOrderRecords;
import com.huake.erp.bp.vo.resp.PdSupplierDealProductRecords;
import com.huake.erp.business.vo.resp.BizPurchaseOrderProductRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-04-17
 */
@Mapper
public interface BpOrderRecordsMapper {

    /**
     * 供货商销售记录(按订单)
     *
     * @param recordVo 供货商相关记录查询入参
     * @param page     分页参数
     * @return 供货商销售记录
     */
    Page<PdSupplierDealOrderRecords> getDealRecordListWithOrder(@Param("recordVo") BpSupplierRecordVo recordVo,
                                                                Page<PdSupplierDealOrderRecords> page);

    /**
     * 供货商销售记录总金额(按订单)
     *
     * @param recordVo 供货商相关记录查询入参
     * @return 供货商销售记录总金额
     */
    BigDecimal getDealRecordListWithOrderTotalAmount(@Param("recordVo") BpSupplierRecordVo recordVo);

    /**
     * 供货商销售记录（按产品）
     *
     * @param recordVo 供货商相关记录查询入参
     * @param orderIds 采购订单ids
     * @param page     分页参数
     * @return 供货商销售记录（按产品）
     */
    Page<BizPurchaseOrderProductRespVo> getDealRecordListWithProduct(@Param("recordVo") BpSupplierRecordVo recordVo,
                                                                     @Param("orderIds") List<Long> orderIds,
                                                                     Page<PdSupplierDealProductRecords> page);
}
