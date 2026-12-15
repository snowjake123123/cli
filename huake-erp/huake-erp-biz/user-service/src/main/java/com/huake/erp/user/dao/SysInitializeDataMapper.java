package com.huake.erp.user.dao;

import com.huake.erp.asset.entity.AssetCategory;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.co.entity.CoConferenceProfile;
import com.huake.erp.model.system.entity.SysContractCategory;
import com.huake.erp.product.entity.PdBomCategory;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.entity.ProductIndustryCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 组织内置数据初始化持久层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-26
 */
@Mapper
public interface SysInitializeDataMapper {

    /**
     * 初始化供货商分类（未分组）
     *
     * @param category 分类对象
     * @return 成功数量
     */
    int initSupplierCategory(@Param("category") BpCategory category);


    /**
     * 初始化主营行业分类（未分组）
     *
     * @param category 分类对象
     * @return 成功数量
     */
    int initIndustryCategory(@Param("category") ProductIndustryCategory category);

    /**
     * 初始化产品分类（未分组）
     *
     * @param category 分类对象
     * @return 成功数量
     */
    int initProductCategory(@Param("category") ProductCategory category);

    /**
     * 初始化BOM分类（未分组）
     *
     * @param productCategory 分类对象
     */
    int initBomCategory(@Param("category") PdBomCategory productCategory);

    /**
     * 初始化会议管理 信息管理数据
     *
     * @param list 初始化数据
     */
    void initMeetingInfoManager(@Param("list") List<CoConferenceProfile> list);

    /**
     * 初始化合同分类（未分组）
     *
     * @param categoryList 分类对象
     * @return 成功数量
     */
    int initContractCategory(@Param("categoryList") List<SysContractCategory> categoryList);

    /**
     * 初始化资产分类的未分组信息
     *
     * @param assetCategory 未分组分类对象
     * @return 成功数量
     */
    int initAssetCategory(@Param("category") AssetCategory assetCategory);
}
