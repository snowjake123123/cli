package com.huake.erp.report.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.product.entity.PdBaseCategory;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.service.PdBaseCategoryService;
import com.huake.erp.product.service.ProductCategoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 产品相关服务
 *
 * @author heyangyang
 * @since 2024-11-02
 */
@Service
@Slf4j
public class ProductCategoryStatisticService {

    @Resource
    private ProductCategoryService productCategoryService;
    @Resource
    private PdBaseCategoryService pdBaseCategoryService;

    /**
     * 根据产品获取产品以及分类信息
     *
     * @param pdIdList 产品id列表
     */
    public Map<Long, Set<String>> getProductCategory(List<Long> pdIdList) {
        Map<Long, Set<String>> result = new HashMap<>();
        if (CollUtil.isEmpty(pdIdList)) {
            return result;
        }

        // 获取产品对应的产品分类信息
        LambdaQueryWrapper<PdBaseCategory> queryWrapper = new LambdaQueryWrapper<PdBaseCategory>()
                .select(PdBaseCategory::getPdId, PdBaseCategory::getCategoryId)
                .in(PdBaseCategory::getPdId, pdIdList);
        List<PdBaseCategory> list = pdBaseCategoryService.list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            return result;
        }

        // 获取产品分类的顶级分类名称
        Map<Long, String> productCategoryMap = getProductCategoryMap();
        for (PdBaseCategory pdBaseCategory : list) {
            Set<String> categoryNames = result.get(pdBaseCategory.getPdId());
            if (Objects.isNull(categoryNames)) {
                categoryNames = new HashSet<>();
            }
            categoryNames.add(productCategoryMap.get(pdBaseCategory.getCategoryId()));
            result.put(pdBaseCategory.getPdId(), categoryNames);
        }
        return result;
    }

    /**
     * 获取产品分类
     *
     * @return 分类id对应的顶级分类
     */
    private Map<Long, String> getProductCategoryMap() {
        Map<Long, String> result = new HashMap<>();
        LambdaQueryWrapper<ProductCategory> queryWrapper = new LambdaQueryWrapper<ProductCategory>()
                .select(ProductCategory::getCategoryId, ProductCategory::getCategoryCnName, ProductCategory::getParentId)
                .eq(ProductCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(ProductCategory::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<ProductCategory> list = productCategoryService.list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            return result;
        }

        for (ProductCategory category : list) {
            result.put(category.getCategoryId(), getTopCategory(category, list));
        }
        return result;
    }

    /**
     * 根据分类获取顶级分类
     *
     * @param category 当前分类
     * @param list     所有分类
     * @return 顶级分类名称
     */
    private String getTopCategory(ProductCategory category, List<ProductCategory> list) {
        if (Objects.equals(category.getParentId(), NumberConstants.LONG_ZERO)) {
            return category.getCategoryCnName();
        }

        ProductCategory parentCategory = list.stream().filter(item -> item.getCategoryId().equals(category.getParentId()))
                .findFirst().orElse(null);
        if (parentCategory == null) {
            return null;
        }
        return getTopCategory(parentCategory, list);
    }
}
