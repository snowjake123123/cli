package com.huake.erp.co.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.co.dao.CoPublicDocCategoryRelatedMapper;
import com.huake.erp.co.entity.CoPublicDocCategoryRelated;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 公共文档分类关联业务
 *
 * @author kimi
 * @since 2023-12-21
 **/
@Service
public class CoPublicDocCategoryRelatedService
        extends ServiceImpl<CoPublicDocCategoryRelatedMapper, CoPublicDocCategoryRelated> {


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
     * @return 分类ID集合
     */
    public Set<Long> getCategoryIdByDocId(List<Long> documentIds) {
        LambdaQueryWrapper<CoPublicDocCategoryRelated> lambdaQueryWrapper =
                new LambdaQueryWrapper<CoPublicDocCategoryRelated>()
                        .select(CoPublicDocCategoryRelated::getCategoryId)
                        .in(CoPublicDocCategoryRelated::getDocumentId, documentIds);
        return list(lambdaQueryWrapper).stream().map(CoPublicDocCategoryRelated::getCategoryId).collect(Collectors.toSet());
    }

    /**
     * 获取关联文档的分类
     *
     * @return key为文档ID value为分类ID集合
     */
    public Map<Long, List<CoPublicDocCategoryRelated>> getCategoryByDocId(List<Long> documentIds) {
        LambdaQueryWrapper<CoPublicDocCategoryRelated> lambdaQueryWrapper =
                new LambdaQueryWrapper<CoPublicDocCategoryRelated>()
                        .in(CoPublicDocCategoryRelated::getDocumentId, documentIds);
        return list(lambdaQueryWrapper).stream().collect(Collectors.groupingBy(CoPublicDocCategoryRelated::getDocumentId));
    }

    @Transactional(rollbackFor = Exception.class)
    public void upsertBatch(List<Long> docIds, List<Long> categoryIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 删除文档原有关系
        LambdaQueryWrapper<CoPublicDocCategoryRelated> queryWrapper =
                new LambdaQueryWrapper<CoPublicDocCategoryRelated>()
                        .in(CoPublicDocCategoryRelated::getDocumentId, docIds);
        remove(queryWrapper);
        // 获取新的关联关系
        List<CoPublicDocCategoryRelated> insertBatch = Lists.newArrayList();
        for (Long docId : docIds) {
            for (Long categoryId : categoryIds) {
                CoPublicDocCategoryRelated related = new CoPublicDocCategoryRelated();
                related.setId(IdWorker.getId());
                related.setDocumentId(docId);
                related.setCategoryId(categoryId);
                related.setTenantId(user.getTenantId());
                insertBatch.add(related);
            }
        }
        saveBatch(insertBatch);
    }

    /**
     * 文档-分类关联关系
     *
     * @param documentId  文档id
     * @param categoryIds 分类id
     */
    public void upsert(Long documentId, List<Long> categoryIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 删除文档原有关系
        LambdaQueryWrapper<CoPublicDocCategoryRelated> queryWrapper =
                new LambdaQueryWrapper<CoPublicDocCategoryRelated>()
                        .eq(CoPublicDocCategoryRelated::getDocumentId, documentId);
        remove(queryWrapper);

        // 获取新的关联关系
        List<CoPublicDocCategoryRelated> insertBatch = Lists.newArrayList();
        for (Long categoryId : categoryIds) {
            CoPublicDocCategoryRelated related = new CoPublicDocCategoryRelated();
            related.setId(IdWorker.getId());
            related.setDocumentId(documentId);
            related.setCategoryId(categoryId);
            related.setTenantId(user.getTenantId());
            insertBatch.add(related);
        }
        saveBatch(insertBatch);
    }

    /**
     * 根据文档id集合删除关联关系
     *
     * @param documentIds 文档id集合
     */
    public void deleteByDocumentIds(List<Long> documentIds) {
        LambdaQueryWrapper<CoPublicDocCategoryRelated> queryWrapper =
                new LambdaQueryWrapper<CoPublicDocCategoryRelated>()
                        .in(CoPublicDocCategoryRelated::getDocumentId, documentIds);
        remove(queryWrapper);
    }
}
