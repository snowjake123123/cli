package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.vo.req.PdSupplierReqVo;
import com.huake.erp.product.vo.resp.PdBomProductInfoRespVo;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.product.vo.resp.PdSkuPdCodeVo;
import com.huake.erp.product.vo.resp.PdSkuRespVo;
import com.huake.erp.product.vo.resp.PdSupplierDetailVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 产品供货商关联表(PdInfoSku)表数据库访问层
 *
 * @author kimi
 * @since 2023-02-06
 */
@Mapper
public interface PdInfoSkuMapper extends BaseMapper<PdInfoSku> {
    /**
     * 在档案事务内批量递增SKU同步版本，串行化同SKU的快照冻结。
     *
     * @param orgId    业务组织
     * @param skuPdIds SKU主键集合
     * @return 更新行数
     */
    int advanceWmsSyncVersions(@Param("orgId") Long orgId, @Param("skuPdIds") Collection<Long> skuPdIds);


    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    PdSupplierDetailVo getPdSkuById(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 查询指定行数据
     *
     * @param pdSupplier 查询条件
     * @return 对象列表
     */
    List<PdSkuPageVo> getPdSkuList(@Param("pdInfoSku") PdSupplierReqVo pdSupplier);

    Page<PdSkuPageVo> getPdSkuList(@Param("pdInfoSku") PdSupplierReqVo pdSupplier, Page<PdSkuPageVo> page);

    List<PdSkuPageVo> getEcommerceSkuList(@Param("pdIds") List<Long> pdIds);


    /**
     * 批量新增
     *
     * @param pdInfoSkus 实体
     * @return 是否成功
     */
    int insertBatch(@Param("pdInfoSkus") Collection<PdInfoSku> pdInfoSkus);

    /**
     * 通过产品ID查询主供货商
     *
     * @param pdId 产品信息
     */
    @InterceptorIgnore(tenantLine = "true")
    long selectSupplyCountByPdId(@Param("pdId") Long pdId);

    List<PdSkuRespVo> getSkuInfoByPdIds(@Param("pdIds") List<Long> pdIds);

    List<PdSkuPageVo> getSkuInfoBySkuIds(@Param("ids") List<Long> skuPdIds);

    String getSkuMaxCode(@Param("pdId") Long pdId);

    List<Long> skuRelatedPurchases(@Param("skuPdIds") List<Long> skuPdIds);

    List<Long> skuRelatedSupplyPlans(@Param("skuPdIds") List<Long> skuPdIds);

    List<Long> skuRelatedOutsources(@Param("skuPdIds") List<Long> skuPdIds);

    List<Long> skuRelatedProduceOrders(@Param("skuPdIds") List<Long> skuPdIds);

    List<Long> skuRelatedInboundOrders(@Param("skuPdIds") List<Long> skuPdIds);

    List<Long> skuRelatedOtherInbounds(@Param("skuPdIds") List<Long> skuPdIds);


    /**
     * 获取默认的sku信息
     *
     * @param pdIds 产品id集合
     * @return sku信息
     */
    List<PdInfoSku> getDefaultSkuInfoByPdIds(@Param("pdIds") List<Long> pdIds);

    @InterceptorIgnore(tenantLine = "true")
    List<PdInfoSku> queryAllByPdIds(@Param("pdIds") List<Long> pdIds);

    @InterceptorIgnore(tenantLine = "true")
    void updateSkuCodes(@Param("updateSkus") List<PdInfoSku> updateSkus);

    @InterceptorIgnore(tenantLine = "true")
    int deleteIgnoreTenantId(@Param("delIds") List<Long> delIds);

    /**
     * 根据产品编码集合查询sku信息
     *
     * @param pdSkuCodeList 产品编码集合
     * @param orgId         组织id
     * @return sku信息
     */
    List<PdInfoSku> selectByPdCodeList(@Param("pdSkuCodeList") List<String> pdSkuCodeList, @Param("orgId") Long orgId);

    /**
     * 根据skuId集合查询商品对应的所有sku信息
     *
     * @param skuPdIds skuId集合
     * @return sku信息
     */
    List<PdInfoSku> selectAllSkuBySkuPdIds(@Param("skuPdIds") List<Long> skuPdIds);

    /**
     * 根据skuId集合查询产品编码，用于删除校验的提示文案
     *
     * @param skuPdIds skuId集合
     * @return skuId与产品编码
     */
    List<PdSkuPdCodeVo> selectPdCodeBySkuPdIds(@Param("skuPdIds") List<Long> skuPdIds);

    /**
     * 根据skuid获取BOM清单所需的产品信息
     *
     * @param skuPdIdList
     * @return
     */
    List<PdBomProductInfoRespVo> selectBomSkuIdByPdId(@Param("skuPdIdList") Collection<Long> skuPdIdList);

    @InterceptorIgnore(tenantLine = "true")
    List<PdInfoSku> listBySkuPdIds(@Param("skuPdIds") Set<Long> skuPdIds);

    @AccessControl
    Page<PdSkuPageVo> querySkuInfoByPdId(@Param("pdId") Long pdId,
                                         @Param("orgId") Long orgId,
                                         @Param("keyword") String keyword,
                                         Page<PdSkuPageVo> objectPage,
                                         @Param("permissionParamVo") PermissionParamVo permissionParamVo);
}

