package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.product.dao.ProductIndustryCategoryMapper;
import com.huake.erp.product.entity.ProductIndustryCategory;
import com.huake.erp.product.entity.ProductIndustryCategoryRelation;
import com.huake.erp.product.vo.req.MainIndustryEditCategoryDataVo;
import com.huake.erp.product.vo.req.ProductCategoryAddVo;
import com.huake.erp.product.vo.resp.ProductCategoryVo;
import com.huake.erp.user.util.CommonSortUtil;
import com.huake.erp.user.vo.req.CommonDataVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 行业分类表 服务实现类
 *
 * @author jiangzc
 * @since 2023-02-13
 */
@Slf4j
@Service
public class ProductIndustryCategoryService
        extends ServiceImpl<ProductIndustryCategoryMapper, ProductIndustryCategory> {

    @Resource
    private ProductIndustryCategoryRelationService categoryRelationService;

    private static final Integer MAXIMUM_LEVEL = 3;

    /**
     * 查询行业分类树状列表
     *
     * @param settingUp 0-完全不显示未分组（分类设置）
     *                  1-有数据时显示，没数据时不显示（档案列表右侧树结构）
     * @return 行业分类树状列表
     */
    public BaseResult<List<ProductIndustryCategory>> getProductIndustryCategoryTree(Integer settingUp) {
        List<ProductIndustryCategory> productIndustryCategories =
                baseMapper.selectList(new LambdaQueryWrapper<ProductIndustryCategory>()
                        .select(ProductIndustryCategory::getCategoryId, ProductIndustryCategory::getCategoryCnName,
                                ProductIndustryCategory::getSort,
                                ProductIndustryCategory::getParentId, ProductIndustryCategory::getInitData)
                        .eq(ProductIndustryCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                        .orderByDesc(ProductIndustryCategory::getCreateTime));
        // 不响应未分组分类
        if (NumberConstants.INTEGER_ZERO.equals(settingUp)) {
            productIndustryCategories = productIndustryCategories.stream()
                    .filter(i -> Boolean.FALSE.equals(i.getInitData())).toList();
        }
        // 未分组分类下有数据则响应，否则不响应
        if (NumberConstants.INTEGER_ONE.equals(settingUp)) {
            List<Long> categoryIds = productIndustryCategories.stream()
                    .filter(i -> Boolean.TRUE.equals(i.getInitData()))
                    .map(ProductIndustryCategory::getCategoryId).toList();
            if (categoryIds.size() != 1) {
                return BaseResult.ofFail(ProductErrorCode.CATEGORY_INIT_DATA_FAIL);
            }
            long count = categoryRelationService.count(new LambdaQueryWrapper<ProductIndustryCategoryRelation>()
                    .eq(ProductIndustryCategoryRelation::getCategoryId, categoryIds.get(0)));
            if (NumberConstants.LONG_ZERO.equals(count)) {
                productIndustryCategories = productIndustryCategories.stream()
                        .filter(i -> Boolean.FALSE.equals(i.getInitData())).toList();
            }
        }
        List<ProductIndustryCategory> sortResult = productIndustryCategories.stream()
                .sorted(Comparator.comparing(ProductIndustryCategory::getSort)).toList();
        return BaseResult.ofSuccess(sortResult);
    }

    /**
     * 查询行业分类子类信息列表
     *
     * @param categoryId 当前分类的Id
     * @return 查询行业分类子类信息列表
     */
    public BaseResult<Page<ProductIndustryCategory>> getSubclassProductIndustryCategory(Long categoryId, PageVO pageVO) {
        Page<ProductIndustryCategory> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getSubclassProductIndustryCategory(categoryId,
                SecurityUtil.getUser().getOrgId(), page));
    }

    /**
     * 新增行业分类
     *
     * @param productCategoryAddVo 行业分类信息
     * @return 新增新增行业分类的个数
     */
    public BaseResult<Integer> addProductIndustryCategory(ProductCategoryAddVo productCategoryAddVo) {
        ErrorCodeModel errorCodeModel = checkParam(productCategoryAddVo);
        if (ObjectUtil.isNotEmpty(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        productCategoryAddVo.setCategoryId(null);
        ProductIndustryCategory industryCategory = new ProductIndustryCategory();
        BeanUtil.copyProperties(productCategoryAddVo, industryCategory);
        industryCategory.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(baseMapper.insert(industryCategory));
    }

    /**
     * 更新产品分类
     *
     * @param productCategoryAddVo 需要更新产品分类
     * @return 更新的数量
     */
    public BaseResult<Integer> updateProductIndustryCategory(ProductCategoryAddVo productCategoryAddVo) {
        ErrorCodeModel errorCodeModel = checkParam(productCategoryAddVo);
        if (ObjectUtil.isNotEmpty(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        // 未分组分类不允许编辑
        ProductIndustryCategory productIndustryCategory = baseMapper.selectById(productCategoryAddVo.getCategoryId());
        if (ObjectUtil.isNotNull(productIndustryCategory)
                && Boolean.TRUE.equals(productIndustryCategory.getInitData())) {
            return BaseResult.ofFail(ProductErrorCode.CATEGORY_CANNOT_EDIT);
        }
        if (productCategoryAddVo.getParentId().equals(productCategoryAddVo.getCategoryId())) {
            return BaseResult.ofFail(ProductErrorCode.NOT_CHOOSE_MYSELF);
        }

        //挑选上级的层级和自己的下级层级之和不能大于3
        Integer integer = baseMapper.judgmentLevel(productCategoryAddVo.getParentId());
        Integer subsetLevel = baseMapper.judgmentSubsetLevel(productCategoryAddVo.getCategoryId());
        if (integer + subsetLevel > MAXIMUM_LEVEL) {
            return BaseResult.ofFail(ProductErrorCode.LEVEL_OVER_LIMIT);
        }

        ProductIndustryCategory industryCategory = new ProductIndustryCategory();
        BeanUtil.copyProperties(productCategoryAddVo, industryCategory);
        return BaseResult.ofSuccess(baseMapper.updateById(industryCategory));
    }

    private ErrorCodeModel checkParam(ProductCategoryAddVo productCategoryAddVo) {
        LambdaQueryWrapper<ProductIndustryCategory> wrapper = new LambdaQueryWrapper<ProductIndustryCategory>()
                .eq(ProductIndustryCategory::getCategoryCnName, productCategoryAddVo.getCategoryCnName())
                .eq(ProductIndustryCategory::getParentId, productCategoryAddVo.getParentId())
                .eq(ProductIndustryCategory::getOrgId, SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNotEmpty(productCategoryAddVo.getCategoryId())) {
            wrapper.ne(ProductIndustryCategory::getCategoryId, productCategoryAddVo.getCategoryId());
        }

        // 未分组分类下不允许新增分类
        if (ObjectUtil.isNotNull(productCategoryAddVo.getParentId())) {
            ProductIndustryCategory productIndustryCategory = baseMapper.selectById(productCategoryAddVo.getParentId());
            if (ObjectUtil.isNotNull(productIndustryCategory)
                    && Boolean.TRUE.equals(productIndustryCategory.getInitData())) {
                return ProductErrorCode.CATEGORY_CANNOT_ADD;
            }
        }

        //同一组织下同一分类下不能重名，重名则返回异常
        Long productCategoryNum = baseMapper.selectCount(wrapper);
        if (productCategoryNum > 0) {
            return ProductErrorCode.INDUSTRY_CATEGORY_NAME_EXIST;
        }
        //层级判断，不能大于三级
        Integer integer = baseMapper.judgmentLevel(productCategoryAddVo.getParentId());
        if (integer >= MAXIMUM_LEVEL) {
            return ProductErrorCode.INDUSTRY_CATEGORY_LEVEL_OVER_LIMIT;
        }
        return null;
    }

    /**
     * 删除行业分类
     *
     * @param idList 删除的分类id集合
     * @return 删除的数量
     */
    public BaseResult<Integer> deleteProductIndustryCategory(List<Long> idList) {
        // 未分组分类下不允许删除分类
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<ProductIndustryCategory>()
                .in(ProductIndustryCategory::getCategoryId, idList).eq(ProductIndustryCategory::getInitData, true));
        if (count > 0) {
            return BaseResult.ofFail(ProductErrorCode.CATEGORY_CANNOT_DELETE);
        }

        //选择的分类下没有子类
        Long selectCount = baseMapper.selectCount(new LambdaQueryWrapper<ProductIndustryCategory>()
                .in(ProductIndustryCategory::getParentId, idList));
        if (selectCount > 0) {
            return BaseResult.ofFail(ProductErrorCode.INCLUSION_SUBCLASS);
        }

        //todo 所有的分类下没有主营行业相关联

        //删除
        return BaseResult.ofSuccess(baseMapper.deleteByIds(idList));
    }

    /**
     * 根据id获取行业分类
     *
     * @param id 行业分类id
     * @return 行业分类详情
     */
    public BaseResult<ProductCategoryVo> getCategoryDetailById(Long id) {
        // 组织参与查询条件，其它组织的分类查不到即按无数据处理
        return BaseResult.ofSuccess(baseMapper.getCategoryDetailById(id, SecurityUtil.getUser().getOrgId()));
    }

    /**
     * 主营行业分类-排序
     *
     * @param idList 主营行业分类-排序
     * @return 是否正确
     */
    public BaseResult<Object> sort(List<CommonDataVo> idList) {
        List<Long> categoryIds = Lists.newArrayList();
        int depth = CommonSortUtil.getCategoryIds(idList, categoryIds, NumberConstants.ZERO);
        if (CollUtil.isEmpty(categoryIds)) {
            return BaseResult.ofSuccess();
        }
        if (depth > NumberConstants.THREE) {
            return BaseResult.ofFail(ProductErrorCode.MAIN_INDUSTRY_LEVEL_OVER_LIMIT);
        }

        List<ProductIndustryCategory> industryCategories =
                baseMapper.selectList(new LambdaQueryWrapper<ProductIndustryCategory>()
                        .select(ProductIndustryCategory::getCategoryId,
                                ProductIndustryCategory::getCategoryCnName,
                                ProductIndustryCategory::getParentId)
                        .eq(ProductIndustryCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                        .orderByAsc(ProductIndustryCategory::getParentId)
                        .orderByAsc(ProductIndustryCategory::getSort));

        // 获取所有数据
        Map<Long, Long> categoryMap = industryCategories.stream()
                .collect(Collectors.toMap(ProductIndustryCategory::getCategoryId, ProductIndustryCategory::getParentId));

        long count = categoryIds.stream().filter(categoryId -> !categoryMap.containsKey(categoryId)).count();
        if (!Objects.equals(count, NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(ProductErrorCode.MAIN_INDUSTRY_CATEGORY_DELETE_NOT_SORT);
        }

        // 排序
        Map<Long, Integer> categorySort = Maps.newHashMap();
        List<ProductIndustryCategory> updatecategoryList = getSortCategory(idList, categoryMap, categorySort);

        // 剩余产品分类排序
        for (Map.Entry<Long, Long> entry : categoryMap.entrySet()) {
            Integer sort = categorySort.getOrDefault(entry.getValue(), NumberConstants.ZERO);
            ProductIndustryCategory category = new ProductIndustryCategory();
            category.setCategoryId(entry.getKey());
            category.setSort(sort + 1);
            category.setParentId(entry.getValue());
            updatecategoryList.add(category);

            // 重新设置产品分类排序信息
            categorySort.put(entry.getValue(), category.getSort());
        }

        // 判断产品分类是否存在重名的
        BaseResult<Object> result = checkDuplicateName(updatecategoryList, industryCategories);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 更新数据
        updateBatchById(updatecategoryList);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验同一父节点下的子节点名称是否存在重复
     *
     * @param updatecategoryList  需要更新的数据
     * @param productCategoryList 产品分类数据
     * @return 同一父节点下的子节点名称是否存在重复
     */
    private BaseResult<Object> checkDuplicateName(List<ProductIndustryCategory> updatecategoryList,
                                                  List<ProductIndustryCategory> productCategoryList) {
        // 名称分组
        Map<Long, String> nameMap = productCategoryList.stream().collect(Collectors
                .toMap(ProductIndustryCategory::getCategoryId, ProductIndustryCategory::getCategoryCnName));

        // 按照父节点分组
        Map<Long, List<ProductIndustryCategory>> parentMap =
                updatecategoryList.stream().collect(Collectors.groupingBy(ProductIndustryCategory::getParentId));
        for (Map.Entry<Long, List<ProductIndustryCategory>> entry : parentMap.entrySet()) {
            Set<String> names = entry.getValue().stream()
                    .map(category -> nameMap.get(category.getCategoryId())).collect(Collectors.toSet());
            if (names.size() != entry.getValue().size()) {
                String msg = String.format(ProductErrorCode.CATEGORY_DUPLICATE_NAME_NOT_SORT.getMessage(),
                        nameMap.getOrDefault(entry.getKey(), "根目录"));
                return BaseResult.ofFail(ProductErrorCode.CATEGORY_DUPLICATE_NAME_NOT_SORT.getCode(), msg);
            }
        }
        return null;
    }

    /**
     * 获取需要更新的产品分类信息
     *
     * @param sysCategorySortList 排序的产品分类信息
     * @param categoryMap         所有产品分类信息
     * @param categorySort        父产品分类的排序
     * @return 需要更新的产品分类门信息
     */
    private List<ProductIndustryCategory> getSortCategory(List<CommonDataVo> sysCategorySortList,
                                                          Map<Long, Long> categoryMap,
                                                          Map<Long, Integer> categorySort) {
        List<ProductIndustryCategory> updateBatch = Lists.newArrayList();
        if (CollUtil.isEmpty(sysCategorySortList)) {
            return updateBatch;
        }

        for (int i = 0; i < sysCategorySortList.size(); i++) {
            ProductIndustryCategory category = new ProductIndustryCategory();
            category.setCategoryId(sysCategorySortList.get(i).getId());
            category.setParentId(NumberConstants.LONG_ZERO);
            category.setSort(i + 1);
            updateBatch.add(category);

            // 删除数据
            categoryMap.remove(category.getCategoryId());

            // 设置排序
            categorySort.put(category.getParentId(), category.getSort());
        }

        // 设置子主营行业分类数据
        for (CommonDataVo commonDataVo : sysCategorySortList) {
            updateBatch.addAll(getSortChildCategory(commonDataVo, categoryMap, categorySort));
        }
        return updateBatch;
    }

    /**
     * 设置子产品分类信息
     *
     * @param commonDataVo 产品分类信息
     * @param categoryMap  所有产品分类信息
     * @param categorySort 父产品分类的排序
     * @return 需要更新的数据
     */
    private Collection<ProductIndustryCategory> getSortChildCategory(CommonDataVo commonDataVo,
                                                                     Map<Long, Long> categoryMap,
                                                                     Map<Long, Integer> categorySort) {
        List<ProductIndustryCategory> updateBatch = Lists.newArrayList();
        List<CommonDataVo> childList = commonDataVo.getChildList();
        if (CollUtil.isEmpty(childList)) {
            return updateBatch;
        }

        for (int i = 0; i < childList.size(); i++) {
            ProductIndustryCategory category = new ProductIndustryCategory();
            category.setCategoryId(childList.get(i).getId());
            category.setParentId(commonDataVo.getId());
            category.setSort(i + 1);
            updateBatch.add(category);

            // 删除数据
            categoryMap.remove(category.getCategoryId());

            // 设置排序
            categorySort.put(category.getParentId(), category.getSort());
        }

        // 设置子产品分类数据
        for (CommonDataVo sysDeptSort : childList) {
            updateBatch.addAll(getSortChildCategory(sysDeptSort, categoryMap, categorySort));
        }
        return updateBatch;
    }

    public List<MainIndustryEditCategoryDataVo> getCategoryByIndustryIds(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return Lists.newArrayList();
        }
        return baseMapper.getCategoryByIndustryIds(idList);
    }

    public List<DownListVo> getSubCategories(Long categoryId) {
        return baseMapper.getSubCategories(categoryId, SecurityUtil.getUser().getOrgId());
    }
}
