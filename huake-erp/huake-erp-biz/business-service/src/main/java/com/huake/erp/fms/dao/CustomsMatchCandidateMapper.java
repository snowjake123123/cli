package com.huake.erp.fms.dao;

import com.huake.erp.fms.customs.vo.resp.CustomsMatchCandidateRespVo;
import com.huake.erp.wms.api.dto.SalesOrderEntryBillRespDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 复用销售订单、采购订单和进项发票关系表的匹配查询。
 *
 * <p>库存服务拆分后，采购来源中的库存回溯部分不再直查库存流水表，
 * 改由调用方预先从库存微服务获取 {@code (销售订单, 采购入库单)} 映射
 * （见 {@code CustomsStockEntrySourceResolver}），经 {@code stockEntrySources} 传入。</p>
 */
@Mapper
public interface CustomsMatchCandidateMapper {

    /**
     * 按多个商品名称一次查询候选，避免自动匹配按商品逐行产生 N+1 查询。
     */
    List<CustomsMatchCandidateRespVo> findCandidatesByProducts(@Param("orgId") Long orgId,
                                                                @Param("contractNos") List<String> contractNos,
                                                                @Param("salesOrderIds") List<Long> salesOrderIds,
                                                                @Param("productNames") List<String> productNames,
                                                                @Param("stockEntrySources") List<SalesOrderEntryBillRespDto> stockEntrySources);

    /**
     * 按人工选择的销售订单批量查询商品候选。
     */
    List<CustomsMatchCandidateRespVo> findCandidatesByProductsForSalesOrders(@Param("orgId") Long orgId,
                                                                               @Param("salesOrderIds") List<Long> salesOrderIds,
                                                                               @Param("productNames") List<String> productNames,
                                                                               @Param("stockEntrySources") List<SalesOrderEntryBillRespDto> stockEntrySources);

    /**
     * 查询人工配单可选择的真实业务候选，防止前端伪造关联单据主键。
     */
    List<CustomsMatchCandidateRespVo> findCandidatesByItem(@Param("orgId") Long orgId,
                                                           @Param("contractNos") List<String> contractNos,
                                                           @Param("salesOrderIds") List<Long> salesOrderIds,
                                                           @Param("productName") String productName,
                                                           @Param("stockEntrySources") List<SalesOrderEntryBillRespDto> stockEntrySources);

    /**
     * 按人工选择的销售订单查询单个商品候选，用于配单保存时校验候选归属。
     */
    List<CustomsMatchCandidateRespVo> findCandidatesByItemForSalesOrders(@Param("orgId") Long orgId,
                                                                          @Param("salesOrderIds") List<Long> salesOrderIds,
                                                                          @Param("productName") String productName,
                                                                          @Param("stockEntrySources") List<SalesOrderEntryBillRespDto> stockEntrySources);
}
