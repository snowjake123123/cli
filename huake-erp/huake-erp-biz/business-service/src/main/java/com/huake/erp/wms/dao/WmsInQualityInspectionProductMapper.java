package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.entity.WmsInQualityInspectionProduct;
import com.huake.erp.wms.vo.resp.quality.WmsInQualityInspectionAndProductVo;
import com.huake.erp.wms.vo.resp.quality.WmsInQualityInspectionProductVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 入库检验单产品表(WmsInQualityInspectionProduct)表数据库访问层
 *
 * @author sunxk
 * @since 2023-04-03
 */
@Mapper
public interface WmsInQualityInspectionProductMapper extends BaseMapper<WmsInQualityInspectionProduct> {


    /**
     * 查询入库检验单关联产品
     *
     * @param inspectionId 入库检验单id
     * @return #{@link WmsInQualityInspectionProductVo}
     */
    List<WmsInQualityInspectionProductVo> getProductByInspectionId(@Param("inspectionId") Long inspectionId);

    /**
     * 按真实检验产品行分页查询。
     *
     * @param page 分页参数
     * @param inspectionId 检验单ID
     * @return 检验产品分页
     */
    Page<WmsInQualityInspectionProductVo> pageProductsByInspectionId(
            Page<WmsInQualityInspectionProductVo> page, @Param("inspectionId") Long inspectionId);

    /**
     * 按产品与SKU分组分页查询聚合锚点。
     *
     * @param page 分页参数
     * @param inspectionId 检验单ID
     * @return SKU分组锚点分页
     */
    Page<WmsInQualityInspectionProductVo> pageSkuGroupsByInspectionId(
            Page<WmsInQualityInspectionProductVo> page, @Param("inspectionId") Long inspectionId);

    /**
     * 查询当前页SKU组内的真实检验行。
     *
     * @param inspectionId 检验单ID
     * @param groups 当前页SKU分组
     * @return SKU组内真实检验行
     */
    List<WmsInQualityInspectionProductVo> getProductsBySkuGroups(
            @Param("inspectionId") Long inspectionId,
            @Param("groups") List<WmsInQualityInspectionProductVo> groups);

    /**
     * 查询入库检验单关联产品
     *
     * @param inspectionId 入库检验单id
     * @return #{@link WmsInQualityInspectionProductVo}
     */
    List<WmsInQualityInspectionProduct> getProduct(@Param("inspectionId") Long inspectionId);

    @InterceptorIgnore(tenantLine = "true")
    List<WmsInQualityInspectionAndProductVo> getAllTenantOrder();

    @InterceptorIgnore(tenantLine = "true")
    void updateProductSnapshot(@Param("products") List<WmsInQualityInspectionProduct> updateProducts);

}

