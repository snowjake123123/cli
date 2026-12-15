package com.huake.erp.product.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.product.dao.PdBomCategoryRelationMapper;
import com.huake.erp.product.entity.PdBomCategoryRelation;
import com.huake.erp.product.vo.resp.PdBomCategoryRelationRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * bom 分类关联表 服务实现类
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Service
public class PdBomCategoryRelationService extends ServiceImpl<PdBomCategoryRelationMapper, PdBomCategoryRelation> {

    public Long countByCategoryIds(List<Long> categoryIds) {
        if (CollUtil.isEmpty(categoryIds)) {
            return NumberConstants.LONG_ZERO;
        }
        // 关联 pd_bom 过滤已逻辑删除的 BOM，避免删除 BOM 后残留关系拦截分类删除
        return baseMapper.countByCategoryIdsExcludeDeletedBom(categoryIds);
    }

    /**
     * 查询分类名称
     *
     * @param bomIdList
     * @return
     */
    public List<PdBomCategoryRelationRespVo> selectCategoryName(List<Long> bomIdList) {
        if (CollUtil.isEmpty(bomIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectCategoryName(bomIdList);
    }

    /**
     * 批量插入
     *
     * @param bomId          bomId
     * @param categoryIdList 分类Id
     * @param user
     */
    public void insertBatch(Long bomId, List<Long> categoryIdList, SecurityUserInfo user) {
        if (CollUtil.isEmpty(categoryIdList)) {
            return;
        }
        List<PdBomCategoryRelation> relationList = Lists.newArrayList();
        for (Long categoryId : categoryIdList) {
            PdBomCategoryRelation relation = new PdBomCategoryRelation();
            relation.setBomId(bomId);
            relation.setCategoryId(categoryId);
            relation.setCreateBy(user.getCreateBy());
            relation.setCreateTime(new Date());
            relationList.add(relation);
        }
        baseMapper.insertBatchSomeColumn(relationList);
    }

    /**
     * 批量修改
     *
     * @param bomId          bomId
     * @param categoryIdList 分类Id
     * @param user           当前操作用户
     */
    public void editBatch(Long bomId, List<Long> categoryIdList, SecurityUserInfo user) {
        // 删除旧数据
        deleteBatchByBomId(Collections.singletonList(bomId));

        // 批量插入
        insertBatch(bomId, categoryIdList, user);
    }

    /**
     * 批量修改所有
     *
     * @param bomIdList      bomId集合
     * @param categoryIdList 分类Id
     * @param user   修改人
     */
    public void editBatchAll(List<Long> bomIdList, List<Long> categoryIdList, SecurityUserInfo user) {
        if (CollUtil.isEmpty(bomIdList) || CollUtil.isEmpty(categoryIdList)) {
            return;
        }
        // 删除旧数据
        deleteBatchByBomId(bomIdList);

        // 批量插入
        List<PdBomCategoryRelation> relationList = Lists.newArrayList();
        for (Long bomId : bomIdList) {
            for (Long categoryId : categoryIdList) {
                PdBomCategoryRelation relation = new PdBomCategoryRelation();
                relation.setBomId(bomId);
                relation.setCategoryId(categoryId);
                relation.setCreateBy(user.getCreateBy());
                relation.setCreateTime(new Date());
                relationList.add(relation);
            }
        }
        baseMapper.insertBatchSomeColumn(relationList);
    }

    /**
     * 批量删除
     *
     * @param bomIdList bomId
     */
    public void deleteBatchByBomId(List<Long> bomIdList) {
        if (CollUtil.isEmpty(bomIdList)) {
            return;
        }
        LambdaQueryWrapper<PdBomCategoryRelation> queryWrapper = new LambdaQueryWrapper<PdBomCategoryRelation>()
                .in(PdBomCategoryRelation::getBomId, bomIdList);
        remove(queryWrapper);
    }
}
