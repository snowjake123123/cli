package com.huake.erp.product.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.map.MapUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.product.dao.PdBaseCategoryMapper;
import com.huake.erp.product.entity.PdBaseCategory;
import com.huake.erp.user.entity.SysUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 产品及分类关联表 服务实现类
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Service
public class PdBaseCategoryService extends ServiceImpl<PdBaseCategoryMapper, PdBaseCategory> {

    @Resource
    private ProductCategoryService productCategoryService;

    /**
     * 多产品批量新增分类关联信息
     *
     * @param categoryMap 产品及分类关联映射map
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertBatch(Map<Long, List<Long>> categoryMap) {
        if (MapUtil.isEmpty(categoryMap)) {
            return;
        }
        SysUser user = SecurityUtil.getUser();
        DateTime dt = new DateTime();
        List<PdBaseCategory> insertBatch = new ArrayList<>();
        categoryMap.entrySet().forEach(es ->
                es.getValue().forEach(cid -> {
                    PdBaseCategory insert = new PdBaseCategory();
                    insert.setId(IdWorker.getId());
                    insert.setCategoryId(cid);
                    insert.setPdId(es.getKey());
                    insert.setCreateBy(user.getUserId());
                    insert.setCreateTime(dt);
                    insert.setTenantId(user.getTenantId());
                    insertBatch.add(insert);
                })
        );
        if (CollUtil.isNotEmpty(insertBatch)) {
            baseMapper.saveAll(insertBatch);
        }
    }

    /**
     * 新增产品信息时需要新增的产品分类信息
     *
     * @param pdId        产品id
     * @param categoryIds 产品分类id
     */
    @Transactional(rollbackFor = Exception.class)
    public void insert(Long pdId, List<Long> categoryIds) {
        if (null == pdId || CollUtil.isEmpty(categoryIds)) {
            return;
        }

        List<PdBaseCategory> insertBatch = new ArrayList<>();
        for (Long categoryId : categoryIds) {
            PdBaseCategory insert = new PdBaseCategory();
            insert.setCategoryId(categoryId);
            insert.setPdId(pdId);
            insert.setCreateBy(SecurityUtil.getUser().getUserId());
            insert.setCreateTime(new DateTime());
            insert.setTenantId(SecurityUtil.getUser().getTenantId());
            insertBatch.add(insert);
        }
        saveBatch(insertBatch);
    }

    /**
     * 根据产品信息获取产品分类数据
     *
     * @param pdId 产品id
     * @return 产品所属分类
     */
    public List<Long> getCategoryByProductId(Long pdId) {
        List<PdBaseCategory> list = getBaseCategoryByPdId(pdId);
        return list.stream().map(PdBaseCategory::getCategoryId).toList();
    }

    /**
     * 修改产品分类信息
     *
     * @param pdId        产品id
     * @param categoryIds 产品分类id集合
     */
    public void edit(Long pdId, List<Long> categoryIds) {
        List<PdBaseCategory> baseCategorys = getBaseCategoryByPdId(pdId);
        // 新增
        List<Long> dbCategoryIds = baseCategorys.stream()
                .map(PdBaseCategory::getCategoryId)
                .toList();
        List<Long> insertCategoryIds = categoryIds.stream()
                .filter(categoryId -> !dbCategoryIds.contains(categoryId))
                .toList();
        insert(pdId, insertCategoryIds);

        // 删除
        List<Long> removeIds = baseCategorys.stream()
                .filter(r -> !categoryIds.contains(r.getCategoryId()))
                .map(PdBaseCategory::getId)
                .toList();
        if (CollUtil.isNotEmpty(removeIds)) {
            removeBatchByIds(removeIds);
        }
    }

    /**
     * 根据产品id 获取产品分类等信息
     *
     * @param pdId 产品id
     * @return 产品分类信息表
     */
    public List<PdBaseCategory> getBaseCategoryByPdId(Long pdId) {
        LambdaQueryWrapper<PdBaseCategory> queryWrapper = new LambdaQueryWrapper<PdBaseCategory>()
                .eq(PdBaseCategory::getPdId, pdId);
        return list(queryWrapper);
    }

    /**
     * 根据产品分类id获取产品数量
     *
     * @param categoryId 产品分类id
     * @return 产品数量
     */
    public long pdInfoCount(Long categoryId) {
        return baseMapper.pdInfoCount(categoryId);
    }

    public List<DownListVo> getSubCategories(Long categoryId) {
        return productCategoryService.getSubCategories(categoryId);
    }
}
