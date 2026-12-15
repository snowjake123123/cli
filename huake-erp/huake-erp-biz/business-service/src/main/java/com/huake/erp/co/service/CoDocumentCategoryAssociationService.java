package com.huake.erp.co.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoDocumentCategoryAssociationMapper;
import com.huake.erp.co.entity.CoDocumentCategoryAssociation;
import com.huake.erp.common.tools.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedList;
import java.util.List;

/**
 * 文档分类关联表 服务实现类
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Service
public class CoDocumentCategoryAssociationService
        extends ServiceImpl<CoDocumentCategoryAssociationMapper, CoDocumentCategoryAssociation> {


    /**
     * 根据类目id获取文档数量
     *
     * @param categoryIds 类目id集合
     * @return 文档数量
     */
    public long getNumByCategoryId(List<Long> categoryIds) {
        Long userId = SecurityUtil.getUser().getUserId();
        return baseMapper.countNormalDocument(categoryIds, userId);
    }

    /**
     * 获取关联文档的分类id
     *
     * @param categoryIds 分类id集合
     * @return 分类ID集合
     */
    public List<Long> getCategoryIdByCategoryId(List<Long> categoryIds) {
        LambdaQueryWrapper<CoDocumentCategoryAssociation> lambdaQueryWrapper =
                new LambdaQueryWrapper<CoDocumentCategoryAssociation>()
                        .select(CoDocumentCategoryAssociation::getCategoryId)
                        .in(CoDocumentCategoryAssociation::getCategoryId, categoryIds);
        return list(lambdaQueryWrapper).stream().map(CoDocumentCategoryAssociation::getCategoryId).toList();
    }

    /**
     * 文档-分类关联关系
     *
     * @param documentId  文档id
     * @param categoryIds 分类id
     */
    @Transactional(rollbackFor = Exception.class)
    public void upsert(Long documentId, List<Long> categoryIds) {
        // 删除文档原有关系
        remove(new LambdaQueryWrapper<CoDocumentCategoryAssociation>()
                .eq(CoDocumentCategoryAssociation::getDocumentId, documentId));

        List<CoDocumentCategoryAssociation> categories = new LinkedList<>();
        categoryIds.forEach(i -> {
            CoDocumentCategoryAssociation category = new CoDocumentCategoryAssociation();
            category.setDocumentId(documentId);
            category.setCategoryId(i);
            categories.add(category);
        });
        saveBatch(categories);
    }

    /**
     * 根据文档id集合删除关联关系
     *
     * @param documentIds 文档id集合
     */
    public void deleteByDocumentIds(List<Long> documentIds) {
        LambdaQueryWrapper<CoDocumentCategoryAssociation> queryWrapper =
                new LambdaQueryWrapper<CoDocumentCategoryAssociation>()
                        .in(CoDocumentCategoryAssociation::getDocumentId, documentIds);
        remove(queryWrapper);
    }
}
