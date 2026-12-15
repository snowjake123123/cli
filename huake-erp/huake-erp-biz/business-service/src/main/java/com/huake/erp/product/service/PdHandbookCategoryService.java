package com.huake.erp.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.product.dao.PdHandbookCategoryMapper;
import com.huake.erp.product.entity.PdHandbookCategory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.LinkedList;
import java.util.List;

/**
 * 产品手册分类关联关系业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-23
 */
@Service
public class PdHandbookCategoryService extends ServiceImpl<PdHandbookCategoryMapper, PdHandbookCategory> {

    @Resource
    private PdHandbookCategoryService handbookCategoryService;

    /**
     * 批量插入
     *
     * @param handbookId  产品手册id
     * @param categoryIds 分类id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void insert(Long handbookId, List<Long> categoryIds) {
        List<PdHandbookCategory> list = new LinkedList<>();
        Long orgId = SecurityUtil.getUser().getOrgId();
        categoryIds.forEach(i -> {
            PdHandbookCategory pdHandbookCategory = new PdHandbookCategory();
            pdHandbookCategory.setHandbookId(handbookId);
            pdHandbookCategory.setCategoryId(i);
            pdHandbookCategory.setOrgId(orgId);
            list.add(pdHandbookCategory);
        });
        handbookCategoryService.saveBatch(list);
    }

    /**
     * 批量插入
     *
     * @param ids        产品手册id集合
     * @param categoryId 分类id
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchInsert(List<Long> ids, Long categoryId) {
        List<PdHandbookCategory> list = new LinkedList<>();
        Long orgId = SecurityUtil.getUser().getOrgId();
        ids.forEach(i -> {
            PdHandbookCategory pdHandbookCategory = new PdHandbookCategory();
            pdHandbookCategory.setHandbookId(i);
            pdHandbookCategory.setCategoryId(categoryId);
            pdHandbookCategory.setOrgId(orgId);
            list.add(pdHandbookCategory);
        });
        handbookCategoryService.saveBatch(list);
    }

    /**
     * 批量更新
     *
     * @param handbookId  产品手册id
     * @param categoryIds 分类id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(Long handbookId, List<Long> categoryIds) {
        // 删除旧关系
        remove(new LambdaQueryWrapper<PdHandbookCategory>().eq(PdHandbookCategory::getHandbookId, handbookId));
        // 新增关系信息
        handbookCategoryService.insert(handbookId, categoryIds);
    }

    /**
     * 根据分类id集合获取分类下所有产品手册id集合
     *
     * @param categoryIds 分类id集合
     * @return 产品手册id集合
     */
    public List<Long> listHandbookIdsByCategoryIds(List<Long> categoryIds, List<Long> deptOrUserIds, Long orgId) {
        return baseMapper.listHandbookIdsByCategoryIds(categoryIds, deptOrUserIds, orgId);
    }

    /**
     * 根据产品手册id集合获取产品手册对应分类信息
     *
     * @param handBookIds 产品手册id集合
     * @param orgId       当前组织id
     * @return
     */
    public List<PdHandbookCategory> listByHandBookIds(List<Long> handBookIds, Long orgId) {
        if (handBookIds == null || handBookIds.isEmpty()) {
            return new LinkedList<>();
        }
        List<PdHandbookCategory> categories = baseMapper.listByHandBookIds(handBookIds, orgId);
        return categories;
    }
}
