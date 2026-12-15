package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.system.entity.SysContractCategory;
import com.huake.erp.model.system.entity.SysContractCategoryRelation;
import com.huake.erp.system.dao.SysContractCategoryRelationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 合同和分类关联表 服务实现类
 *
 * @author antigravity
 * @since 2026-05-15
 */
@Service
public class SysContractCategoryRelationService extends ServiceImpl<SysContractCategoryRelationMapper, SysContractCategoryRelation> {

    @Resource
    private SysContractCategoryService contractCategoryService;

    /**
     * 更新或插入合同分类关联
     *
     * @param contractId  合同ID
     * @param categoryIds 分类ID列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void upsert(Long contractId, List<Long> categoryIds, Integer contractType) {
        categoryIds = new ArrayList<>(categoryIds == null ? List.of() : new HashSet<>(categoryIds));
        // 未选择分类时自动归类到未分类
        if (CollUtil.isEmpty(categoryIds)) {
            SysContractCategory orgNonGroupedCategory = contractCategoryService.getOrgNonGroupedCategory(contractType, SecurityUtil.getCurrentOrgId());
            if (Objects.isNull(orgNonGroupedCategory)) {
                throw new ServiceException(FmsErrorCode.CONTRACT_CATEGORY_NOT_EXISTS);
            }
            categoryIds.add(orgNonGroupedCategory.getCategoryId());
        }

        Set<Long> currentIds = list(new LambdaQueryWrapper<SysContractCategoryRelation>()
                .eq(SysContractCategoryRelation::getContractId, contractId)).stream()
                .map(SysContractCategoryRelation::getCategoryId).collect(Collectors.toSet());
        List<SysContractCategory> categories = contractCategoryService.listByIds(categoryIds);
        if (categories.size() != categoryIds.size() || categories.stream().anyMatch(category ->
                !Objects.equals(category.getOrgId(), SecurityUtil.getCurrentOrgId())
                        || !Objects.equals(category.getContractType(), contractType)
                        || Boolean.FALSE.equals(category.getEnabled()) && !currentIds.contains(category.getCategoryId()))) {
            throw new ServiceException(FmsErrorCode.CONTRACT_CATEGORY_DISABLED);
        }
        // 全部分类校验成功后再替换，避免失败时丢失原分类。
        baseMapper.delete(new LambdaQueryWrapper<SysContractCategoryRelation>()
                .eq(SysContractCategoryRelation::getContractId, contractId));

        if (!categoryIds.isEmpty()) {
            List<SysContractCategoryRelation> list = categoryIds.stream().map(categoryId -> {
                SysContractCategoryRelation relation = new SysContractCategoryRelation();
                relation.setId(IdWorker.getId());
                relation.setContractId(contractId);
                relation.setCategoryId(categoryId);
                return relation;
            }).collect(Collectors.toList());
            this.saveBatch(list);
        }
    }

    /**
     * 删除合同关联
     *
     * @param contractIds 合同ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByContractIds(List<Long> contractIds) {
        if (contractIds != null && !contractIds.isEmpty()) {
            baseMapper.deleteByContractIds(contractIds);
        }
    }
}
