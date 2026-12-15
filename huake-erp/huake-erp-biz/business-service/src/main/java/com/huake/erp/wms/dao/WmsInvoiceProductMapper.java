package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.vo.resp.trace.BizProductEntryTraceVo;
import com.huake.erp.business.vo.resp.trace.BizProductOutboundTraceVo;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.internal.model.WmsInvoiceShipmentSummary;
import com.huake.erp.wms.internal.model.WmsInvoiceSpuAssignedTotal;
import com.huake.erp.wms.vo.search.WmsInvoiceProductSelVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出运计划单-产品关联表(WmsInvoiceProduct) 数据库访问层
 *
 * @author wangkai
 * @since 2023-04-26
 */
@Mapper
public interface WmsInvoiceProductMapper extends JhBaseMapper<WmsInvoiceProduct> {

    /**
     * 新发货单的产品信息提取
     * 主要提取已发数量和实发数量
     * 已发数量：销售订单的所有生效出运计划单的已发数量之和
     * 实发数量：销售订单的所有生效出运计划单的实发数量之和
     * 应发数量：默认=订单数量 - 实发数量
     *
     * @param saleId 销售订单ID
     * @return 产品信息
     */
    List<WmsInvoiceProduct> queryNewPdList(@Param("saleId") Long saleId,
                                           @Param("invoiceId") Long invoiceId,
                                           @Param("sourceOrderType") Integer sourceOrderType,
                                           @Param("sourceOrderId") Long sourceOrderId);

    /**
     * 根据出运计划单ID查询产品信息
     *
     * @param page               分页对象
     * @param invoiceId          出运计划单ID
     * @param filterSendEmptyNum
     * @return 产品信息
     */
    Page<WmsInvoiceProduct> pageByOrderId(@Param("page") Page<WmsInvoiceProduct> page,
                                          @Param("invoiceId") Long invoiceId,
                                          @Param("filterSendEmptyNum") boolean filterSendEmptyNum);

    /**
     * 根据出运计划单ID查询产品信息
     *
     * @param invoiceId          出运计划单ID
     * @param filterSendEmptyNum
     * @return 产品信息
     */
    List<WmsInvoiceProduct> pageByOrderId(@Param("invoiceId") Long invoiceId,
                                          @Param("filterSendEmptyNum") boolean filterSendEmptyNum);


    /**
     * 出口订单出货记录
     *
     * @param orderId 出口订单id
     * @return {@link BizProductEntryTraceVo }
     */
    List<BizProductOutboundTraceVo> getInvoiceOutboundRecord(@Param("orderId") Long orderId);

    @InterceptorIgnore(tenantLine = "true")
    List<WmsInvoiceProduct> getAllProductByOrderIds(@Param("invoiceIds") List<Long> invoiceIds);

    /**
     * 根据出运计划单id和产品id集合查询产品信息
     *
     * @param invoiceProductSelVo 查询条件
     * @return {@link List<WmsInvoiceProduct> }
     */
    List<WmsInvoiceProduct> queryByInvoiceProductSelVo(@Param("selVo") WmsInvoiceProductSelVo invoiceProductSelVo);

    /**
     * 查询同一来源下其他有效出运计划的计划发货汇总。
     *
     * @param sourceOrderType 来源单据类型
     * @param sourceOrderId   来源单据 ID
     * @param invoiceId       当前出运计划 ID
     * @return 按产品、SKU和精确备货方式汇总的计划发货数量
     */
    List<WmsInvoiceShipmentSummary> queryOtherEffectiveSourceShipmentSummary(
            @Param("sourceOrderType") Integer sourceOrderType,
            @Param("sourceOrderId") Long sourceOrderId,
            @Param("invoiceId") Long invoiceId);

    /**
     * 查询同一来源下全部有效出运计划的计划发货汇总。
     *
     * @param sourceOrderType 来源单据类型
     * @param sourceOrderId   来源单据 ID
     * @return 按产品、SKU和精确备货方式汇总的计划发货数量
     */
    List<WmsInvoiceShipmentSummary> queryAllEffectiveSourceShipmentSummary(
            @Param("sourceOrderType") Integer sourceOrderType,
            @Param("sourceOrderId") Long sourceOrderId);

    /**
     * 查询同一来源下有效出运计划单已分派到SKU行的订单量合计。
     * SKU行按 SKU 和精确备货方式分桶去重（同桶取订单量），拆单复制产生的重复行不会重复累计。
     * 有效单口径与 queryAllEffectiveSourceShipmentSummary 一致（执行中/已完成或尚未提交），
     * 否则同一次拆单判定里两张 Map 对同一批出运计划单的取舍不同，会漏拆未提交的SKU行。
     *
     * @param sourceOrderType 来源单据类型
     * @param sourceOrderId   来源单据 ID
     * @return 按产品 SPU 汇总的已分派 SKU 订单量
     */
    List<WmsInvoiceSpuAssignedTotal> queryAllSourceAssignedSkuTotal(
            @Param("sourceOrderType") Integer sourceOrderType,
            @Param("sourceOrderId") Long sourceOrderId);
}

