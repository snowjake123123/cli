package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.vo.resp.WmsEntryProductRespVo;
import com.huake.erp.wms.vo.resp.entry.BizEntryBaseAndProductVo;
import com.huake.erp.wms.vo.resp.trace.WmsEntryProductSourceOrderVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 出入库单和产品的关联表(WmsEntryProduct)表数据库访问层
 *
 * @author kimi
 * @since 2023-08-05
 */
@Mapper
public interface WmsEntryProductMapper extends BaseMapper<WmsEntryProduct> {
    /**
     * 批量新增
     *
     * @param products 实体集合
     * @return 是否成功
     */
    Integer insertBatch(@Param("pds") List<WmsEntryProduct> products);

    /**
     * 根据单据id查询产品信息
     *
     * @param orderId 单据id
     * @param page    分页对象
     * @return 产品信息分页列表
     */
    Page<WmsEntryProductRespVo> pageByOrderId(Page<WmsEntryProductRespVo> page,
                                              @Param("orderId") Long orderId);

    /**
     * 根据单据id查询产品信息
     *
     * @param orderId 单据id
     * @return 产品信息列表
     */
    List<WmsEntryProductRespVo> getProductListByOrderId(@Param("orderId") Long orderId);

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
    List<WmsEntryProduct> selectFactoryDirectDelivery(@Param("saleOrderId") Long saleOrderId, @Param("pdSkuIdList") List<Long> pdSkuIdList);

    List<WmsEntryProduct> selectFactoryDirectDeliveryByPdIds(@Param("saleOrderId") Long saleOrderId, @Param("pdIds") List<Long> pdIds);

    List<WmsEntryProductSourceOrderVo> getProductListByOrderIds(@Param("entryIds") List<Long> entryIds);

    WmsEntryProduct getById(@Param("id") Long id);

    /**
     * 按入库单 id + SKU 产品 id 定位采购入库单产品行（批次绑定单据 SKU 的定位键）。
     *
     * @param orderId 入库单 id
     * @param skuPdId SKU 产品 id
     * @return 产品行（含快照冗余的 pdId/pdCode/skuPdId），不存在返回 null
     */
    WmsEntryProduct selectByOrderIdAndSkuPdId(@Param("orderId") Long orderId, @Param("skuPdId") Long skuPdId);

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
    int updateProductSnapshot(@Param("products") List<WmsEntryProduct> products);

    /**
     * 入库确认后批量回写系统批次号。
     *
     * <p>显式只更新 system_batch_no 一列:实体 packageSnapshotId 配置了 ALWAYS 更新策略,
     * 走 updateBatchById 会把未装载的包装快照 ID 强制刷成 NULL,导致详情包装数据丢失。</p>
     *
     * @param products 仅装载行 ID 与系统批次号的产品行
     * @return 更新行数
     */
    int updateSystemBatchNoBatch(@Param("products") List<WmsEntryProduct> products);


    List<WmsEntryProduct> getProductListByEntryIds(@Param("entryIds") List<Long> entryIds);

    /**
     * 工厂发货单写入前，取得销售订单锁并读取入库单当前可直发数量，也能读取本事务刚填写的数量。
     *
     * @param entryIds 真实入库主键
     * @return 带原SKU快照ID的当前产品行
     */
    List<WmsEntryProduct> getCurrentProductListByEntryIds(@Param("entryIds") List<Long> entryIds);

    List<WmsEntryProduct> getNewProductGiftInStorage(@Param("newProducts") List<BizPurchaseOrderProduct> newProducts);

    /**
     * 根据来源单据id查询已入库的产品列表
     *
     * @param sourceBillId 来源单据id（如采购订单id）
     * @return 已入库产品列表
     */
    List<WmsEntryProduct> listAlreadyEntryProductsBySourceBillId(@Param("sourceBillId") Long sourceBillId);
}

