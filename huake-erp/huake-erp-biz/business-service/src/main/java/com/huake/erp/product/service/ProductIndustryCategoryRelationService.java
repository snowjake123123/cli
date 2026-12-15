package com.huake.erp.product.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.product.dao.ProductIndustryCategoryRelationMapper;
import com.huake.erp.product.entity.ProductIndustryCategoryRelation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 主营行业与分类关联表 服务实现类
 *
 * @author jiangzc
 * @since 2023-02-13
 */
@Slf4j
@Service
public class ProductIndustryCategoryRelationService extends
        ServiceImpl<ProductIndustryCategoryRelationMapper, ProductIndustryCategoryRelation> {

    /**
     * 插入关联关系
     */
    public void insertBatch(List<Long> categoryIds, Long industryId) {
        List<ProductIndustryCategoryRelation> relations = new ArrayList<>();
        for (Long categoryId : categoryIds) {
            ProductIndustryCategoryRelation relation = new ProductIndustryCategoryRelation();
            relation.setIndustryId(industryId);
            relation.setCategoryId(categoryId);
            relations.add(relation);
        }
        saveBatch(relations);
    }


}
