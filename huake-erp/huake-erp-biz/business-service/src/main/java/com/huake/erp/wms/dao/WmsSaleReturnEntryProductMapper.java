package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.vo.resp.entry.BizEntryBaseAndProductVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 出入库单和产品的关联表(WmsSaleReturnEntryProduct)表数据库访问层
 *
 * @author kimi
 * @since 2023-08-05
 */
@Mapper
public interface WmsSaleReturnEntryProductMapper extends BaseMapper<WmsSaleReturnEntryProduct> {
    /**
     * 根据单据id查询产品信息
     *
     * @param orderId      单据id
     * @param page         分页对象
     * @param batchEnabled 是否启用批次管理，关闭时按 SKU 在数据库聚合
     * @return 产品信息分页列表
     */
    Page<WmsSaleReturnEntryProduct> pageByOrderId(Page<WmsSaleReturnEntryProduct> page,
                                                  @Param("orderId") Long orderId,
                                                  @Param("batchEnabled") boolean batchEnabled);

    /**
     * 删除
     *
     * @param ids 主键
     * @return 结构
     */
    int deleteByIds(@Param("ids") List<Long> ids);

    /**
     * 根据单据id删除
     *
     * @param orderId 单据id
     * @return 是否成功
     */
    int deleteByOrderId(@Param("orderId") Long orderId);

    /**
     * 查询工厂直发数据
     *
     * @param saleOrderId 销售单id
     * @param pdSkuIdList 产品skuId列表
     */
    List<WmsSaleReturnEntryProduct> selectFactoryDirectDelivery(@Param("saleOrderId") Long saleOrderId, @Param("pdSkuIdList") List<Long> pdSkuIdList);

    List<WmsSaleReturnEntryProduct> selectFactoryDirectDeliveryByPdIds(@Param("saleOrderId") Long saleOrderId, @Param("pdIds") List<Long> pdIds);

    WmsSaleReturnEntryProduct getById(@Param("id") Long id);

    /**
     * 查询所有租户的上游生成的入库单及产品信息
     *
     * @return 订单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizEntryBaseAndProductVo> getAllTenantGenerateOrder();

    @InterceptorIgnore(tenantLine = "true")
    List<BizEntryBaseAndProductVo> getEntryOrderAndProductsByIds(@Param("entryIds") Set<Long> entryIds);

    /**
     * 批量更新产品快照(迁移数据专用)
     *
     * @param products 要更新的产品快照列表
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateProductSnapshot(@Param("products") List<WmsSaleReturnEntryProduct> products);

    List<WmsSaleReturnEntryProduct> getProductListByOrderIds(@Param("entryIds") List<Long> entryIds);

    List<WmsSaleReturnEntryProduct> getProductByOrderId(@Param("orderId") Long id);

    /**
     * 跨租户按入库单 ID 集合查询产品行（TX-100 后续：销售退货批次明细重建专用）。
     *
     * @param entryIds 退货入库单 ID 集合
     * @return 产品行列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsSaleReturnEntryProduct> selectByEntryIdsIgnoreTenant(
            @Param("entryIds") List<Long> entryIds);

    /**
     * 跨租户批量回填退货入库产品行的批次溯源字段（TX-100 后续专用）。
     *
     * @param products 回填行（id/source_sale_return_product_batch_id/source_system_batch_no/
     *                 source_system_batch_type/source_external_batch_no/update_by）
     * @return 更新行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateSourceBatchFieldsIgnoreTenant(@Param("products") List<WmsSaleReturnEntryProduct> products,
                                            @Param("operatorId") Long operatorId);

    /**
     * 清空退货入库产品行的批次溯源字段（迁移废弃专用，见 TX-047）。
     *
     * <p>溯源字段为迁移重建接口基于迁移生成的 WMS 批次身份写入的衍生物，迁移废弃后
     * 批次身份必然失效；仅限上线前迁移演练场景执行，置空后供重跑全链路后重新回填。</p>
     *
     * @return 更新行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int clearSourceBatchFieldsIgnoreTenant();
}

