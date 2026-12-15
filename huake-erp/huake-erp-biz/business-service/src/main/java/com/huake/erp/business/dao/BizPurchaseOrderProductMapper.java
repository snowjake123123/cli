package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.vo.req.BizPurchaseProductHistorySelVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderAndProductVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderProductRespVo;
import com.huake.erp.business.vo.resp.BizPurchaseProductHistoryRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Mapper
public interface BizPurchaseOrderProductMapper extends BaseMapper<BizPurchaseOrderProduct> {

    /**
     * 根据采购订单id删除相关产品信息（物理删除）
     *
     * @param purchaseIds 采购订单id
     * @return 影响行数
     */
    void deleteByPurchaseIds(@Param("purchaseIds") List<Long> purchaseIds);

    /**
     * 根据采购订单id获取相关产品信息列表
     *
     * @param page 分页模型
     * @param id   采购订单id
     * @return 产品信息列表
     */
    Page<BizPurchaseOrderProductRespVo> findProductByOrderId(Page<BizPurchaseOrderProductRespVo> page,
                                                             @Param("id") Long id);

    /**
     * 查询采购订单关联的产品信息
     *
     * @param id 采购订单id
     * @return 产品信息列表
     */
    List<BizPurchaseOrderProductRespVo> findProductByOrderId(@Param("id") Long id);

    /**
     * 历史价查询
     *
     * @param page  分页模型
     * @param selVo 筛选条件
     * @return 产品历史价列表
     */
    Page<BizPurchaseProductHistoryRespVo> findHistoryPrice(Page<BizPurchaseProductHistoryRespVo> page,
                                                           @Param("selVo") BizPurchaseProductHistorySelVo selVo);

    @InterceptorIgnore(tenantLine = "true")
    List<BizPurchaseOrderAndProductVo> findGeneratePurchaseProducts();

    @InterceptorIgnore(tenantLine = "true")
    List<BizPurchaseOrderAndProductVo> getPurchaseOrderAndProductsByIds(@Param("purchaseIds") Set<Long> purchaseIds);

    List<BizPurchaseOrderProduct> getPurchaseOrderProducts(@Param("purchaseIds") List<Long> purchaseIds);

    List<BizPurchaseOrderProduct> listByPurchasePdIds(@Param("purchasePdIds") List<Long> purchasePdIds);

    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateSnapshotId(@Param("updateProducts") List<BizPurchaseOrderProduct> updateProducts);

    List<BizPurchaseOrderProduct> getPurchaseSourceProducts(@Param("purchaseIds") List<Long> purchaseIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizPurchaseOrderProduct> getProductByPurchaseIds(@Param("orderIds") List<Long> orderIds);

    List<BizPurchaseOrderProduct> selectProductByOrderSkuPdId(@Param("orderIds") List<Long> orderIds,
                                                              @Param("pdIds") List<Long> pdIds,
                                                              @Param("skuPdIds") List<Long> skuPdIds);

    /**
     * 按供货计划单统计采购订单已入库数量：补占预算按供货计划单维度扣减，
     * 不能用采购订单行的销售数量全量计算，否则分批转单会重复补占。
     *
     * @param supplyPlanId 供货计划单ID
     * @param skuIds       SKU ID集合
     * @return 各 SKU 已入库数量
     */
    List<BizPurchaseOrderProduct> queryEntryInCountBySupplyPlanId(@Param("supplyPlanId") Long supplyPlanId,
                                                                  @Param("skuIds") Set<Long> skuIds);

}
