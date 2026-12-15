package com.huake.erp.product.service;

import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.product.dao.PdBomCategoryMapper;
import com.huake.erp.product.entity.PdBomCategory;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserCommonService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * bom分类表 服务实现类
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Service
public class PdBomCategoryService extends ServiceImpl<PdBomCategoryMapper, PdBomCategory> {

    @Resource
    private PdBomCategoryRelationService pdBomCategoryRelationService;

    @Resource
    private SysUserCommonService sysUserCommonService;

    /**
     * 获取分类信息
     *
     * @param notExistsInit 是否不包含初始化
     * @return 分类信息
     */
    public BaseResult<List<PdBomCategory>> getCategory(boolean notExistsInit) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        LambdaQueryWrapper<PdBomCategory> queryWrapper = new LambdaQueryWrapper<PdBomCategory>()
                .eq(PdBomCategory::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(notExistsInit, PdBomCategory::getInit, Boolean.FALSE)
                .eq(PdBomCategory::getOrgId, user.getOrgId());
        List<PdBomCategory> list = list(queryWrapper);

        // 设置名称
        sysUserCommonService.setUserName(list, PdBomCategory::getCreateBy, PdBomCategory::setCreateName);
        return BaseResult.ofSuccess(list);
    }

    /**
     * 添加分类信息
     *
     * @param category 分类信息
     * @return 是否成功
     */
    public BaseResult<Boolean> addCategory(PdBomCategory category) {

        ErrorCodeModel errorCodeModel = checkData(category);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        category.setOrgId(user.getOrgId());
        category.setCreateBy(user.getUserId());
        category.setCreateTime(new Date());
        category.setCreateName(user.getRealName());
        category.setUpdateBy(user.getUserId());
        category.setUpdateTime(new Date());
        category.setCategoryId(IdWorker.getId(category));
        return BaseResult.ofSuccess(save(category));
    }

    /**
     * 更新分类信息
     *
     * @param category 分类信息
     * @return 是否成功
     */
    public BaseResult<Boolean> updateCategory(PdBomCategory category) {
        ErrorCodeModel errorCodeModel = checkUpdateData(category);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        category.setUpdateBy(user.getUserId());
        category.setUpdateTime(new Date());
        return BaseResult.ofSuccess(updateById(category));
    }

    /**
     * 删除分类信息
     *
     * @param idList 分类id列表
     * @return 是否成功
     */
    public BaseResult<Boolean> deleteCategory(List<Long> idList) {
        // 获取子分类信息
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        List<Long> categoryIds = selectSelfAndChildCategoryId(user.getOrgId(), idList);
        ErrorCodeModel errorCodeModel = checkDelData(categoryIds);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        LambdaUpdateWrapper<PdBomCategory> updateWrapper = new LambdaUpdateWrapper<PdBomCategory>()
                .set(PdBomCategory::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .set(PdBomCategory::getUpdateTime, new Date())
                .set(PdBomCategory::getUpdateBy, user.getUserId())
                .in(PdBomCategory::getCategoryId, categoryIds);
        return BaseResult.ofSuccess(update(updateWrapper));
    }


    /**
     * 数据校验
     *
     * @param category 校验数据是否存在重复项
     * @return 错误信息
     */
    private ErrorCodeModel checkData(PdBomCategory category) {
        // 校验重名
        ErrorCodeModel errorCodeModel = checkDuplicateName(category);
        if (Objects.nonNull(errorCodeModel)) {
            return errorCodeModel;
        }

        // 校验父类是否存在
        errorCodeModel = checkParentId(category);
        if (Objects.nonNull(errorCodeModel)) {
            return errorCodeModel;
        }

        // 校验层级是否超过3级
        return checkLeave(category);
    }

    /**
     * 校验更新的数据
     *
     * @param category 分类信息
     * @return ErrorCodeModel
     */
    private ErrorCodeModel checkUpdateData(PdBomCategory category) {
        if (Objects.isNull(category) || Objects.isNull(category.getCategoryId())) {
            return HrErrorCode.HR_PERF_INDICATOR_CATEGORY_NOT_EXISTS;
        }

        // 校验分类是否存在
        PdBomCategory categoryTmp = getById(category.getCategoryId());
        if (Objects.isNull(categoryTmp)) {
            return HrErrorCode.HR_PERF_INDICATOR_CATEGORY_NOT_EXISTS;
        }

        // 校验重名
        ErrorCodeModel errorCodeModel = checkDuplicateName(category);
        if (Objects.nonNull(errorCodeModel)) {
            return errorCodeModel;
        }

        // 校验父类是否存在
        errorCodeModel = checkParentId(category);
        if (Objects.nonNull(errorCodeModel)) {
            return errorCodeModel;
        }

        return null;
    }

    /**
     * 删除数据校验
     * 1、子分类需要删除
     * 2、如果分类以及子分类被引用不能被删除
     *
     * @param idList 分类ID列表
     * @return 错误信息
     */
    private ErrorCodeModel checkDelData(List<Long> idList) {
        Long countNumber = pdBomCategoryRelationService.countByCategoryIds(idList);
        if (!Objects.equals(NumberConstants.LONG_ZERO, countNumber)) {
            return ProductErrorCode.BOM_CATEGORY_QUOTE_NOT_DEL;
        }
        return null;
    }

    /**
     * 校验重名
     *
     * @param category 分类信息
     */
    private ErrorCodeModel checkDuplicateName(PdBomCategory category) {
        LambdaQueryWrapper<PdBomCategory> queryWrapper = new LambdaQueryWrapper<PdBomCategory>()
                .eq(PdBomCategory::getCategoryName, category.getCategoryName())
                .eq(PdBomCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(PdBomCategory::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .ne(Objects.nonNull(category.getCategoryId()), PdBomCategory::getCategoryId, category.getCategoryId());

        if (count(queryWrapper) > 0) {
            return ProductErrorCode.BOM_CATEGORY_DUPLICATE_NAME;
        }
        return null;
    }

    /**
     * 判断父级是否存在
     *
     * @param category 分类信息
     * @return 校验结果
     */
    private ErrorCodeModel checkParentId(PdBomCategory category) {
        if (Objects.isNull(category.getParentId()) || Objects.equals(category.getParentId(), NumberConstants.LONG_ZERO)) {
            return null;
        }
        PdBomCategory parentCategory = getById(category.getParentId());
        if (Objects.isNull(parentCategory)) {
            return ProductErrorCode.BOM_CATEGORY_PARENT_NOT_EXISTS;
        }
        return null;
    }

    /**
     * 校验层级是否超过3级
     *
     * @param category 分类信息
     * @return 校验结果
     */
    private ErrorCodeModel checkLeave(PdBomCategory category) {
        if (Objects.isNull(category.getParentId()) || Objects.equals(category.getParentId(), NumberConstants.LONG_ZERO)) {
            return null;
        }

        // 判断父级分类级数 3级及以上不能添加
        Integer superior = baseMapper.selectMaxHierarchy(category.getParentId());
        if (NumberUtil.isGreaterOrEqual(BigDecimal.valueOf(superior), new BigDecimal(NumberConstants.THREE))) {
            return ProductErrorCode.BOM_CATEGORY_SUPERIOR_THREE;
        }
        return null;
    }

    /**
     * 查询当前分类以及子分类
     *
     * @param orgId          组织ID
     * @param categoryIdList 分类ID
     * @return 分类ID集合
     */
    public List<Long> selectSelfAndChildCategoryId(Long orgId, List<Long> categoryIdList) {
        return baseMapper.selectChildCategoryId(orgId, categoryIdList);
    }

    /**
     * 获取所有子分类ID
     *
     * @param categoryId 分类ID
     * @return 子分类ID集合
     */
    public List<Long> getAllChildCategoryId(Long categoryId) {
        return baseMapper.getAllChildCategoryId(categoryId);
    }
}
