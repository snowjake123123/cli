package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.co.dao.CoDocumentCategoryMapper;
import com.huake.erp.co.entity.CoDocumentCategory;
import com.huake.erp.co.vo.req.CoDocumentCategoryPageReqVo;
import com.huake.erp.co.vo.resp.CoDocumentCategoryPageVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.constant.InitConstant;
import com.huake.erp.user.service.CoCommonService;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.util.CommonSortUtil;
import com.huake.erp.user.vo.req.CommonDataVo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 文档分类表 服务实现类
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Service
public class CoDocumentCategoryService extends ServiceImpl<CoDocumentCategoryMapper, CoDocumentCategory> {

    @Resource
    private CoDocumentCategoryAssociationService coDocumentCategoryAssociationService;

    @Resource
    private SysOrganizationService sysOrganizationService;

    @Resource
    private CoCommonService coCommonService;

    /**
     * 获取tree数据
     *
     * @param settingUp 不传值 显示所有(新增档案))
     *                  1、"未分组"分类下有 档案 显示"未分组"分类 无档案不显示"未分组"分类
     *                  0、不显示未分组信息 (档案分类)
     * @return 集合数据
     */
    public BaseResult<List<CoDocumentCategory>> tree(Integer settingUp) {
        List<CoDocumentCategory> result = getFilterCategory();

        // 分类不显示未分组
        if (Objects.nonNull(settingUp) && Objects.equals(settingUp, NumberConstants.ZERO)) {
            result = result.stream().filter(category -> Objects.equals(category.getInit(), Boolean.FALSE)).toList();
        } else if (Objects.nonNull(settingUp) && Objects.equals(settingUp, NumberConstants.ONE)) {
            // 档案列表左侧 是否显示未分组分类
            Long categoryId = result.stream().filter(category -> Objects.equals(category.getInit(), Boolean.TRUE))
                    .map(CoDocumentCategory::getCategoryId)
                    .findFirst().orElse(null);
            if (Objects.nonNull(categoryId)) {
                long num = coDocumentCategoryAssociationService
                        .getNumByCategoryId(Collections.singletonList(categoryId));
                if (NumberUtil.equals(NumberConstants.LONG_ZERO, Long.valueOf(num))) {
                    result = result.stream()
                            .filter(category -> Objects.equals(category.getInit(), Boolean.FALSE)).toList();
                }
            }
        }
        // 排序设置
        initCategorySort(result);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取分类分页信息
     *
     * @param pageReqVo 请求参数
     * @return 分页的分类数据
     */
    public BaseResult<Page<CoDocumentCategoryPageVo>> page(@RequestBody CoDocumentCategoryPageReqVo pageReqVo) {
        pageReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        pageReqVo.setInit(Boolean.FALSE);
        pageReqVo.setCreateBy(SecurityUtil.getUser().getUserId());
        Page<CoDocumentCategoryPageVo> page = new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize());
        Page<CoDocumentCategoryPageVo> result = baseMapper.page(page, pageReqVo);

        // 设置父类类目
        setParentName(result.getRecords());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 新增分类信息
     *
     * @param category 分类信息
     * @return 是否有错
     */
    public BaseResult<Object> insert(CoDocumentCategory category) {
        BaseResult<Object> result = checkDocumentCategory(category);
        if (Objects.nonNull(result)) {
            return result;
        }
        category.setOrgId(SecurityUtil.getUser().getOrgId());

        // 获取父分类中最大的子分类信息
        Integer maxSort =
                baseMapper.getMaxSortByParentId(category.getParentId(), SecurityUtil.getUser().getOrgId());
        maxSort = ObjectUtil.defaultIfNull(maxSort, NumberConstants.ZERO) + NumberConstants.ONE;
        category.setSort(maxSort);

        save(category);
        return BaseResult.ofSuccess();
    }

    /**
     * 文档分类-获取分类信息
     *
     * @param categoryId 分类id
     * @return 分类信息
     */
    public BaseResult<CoDocumentCategoryPageVo> detail(Long categoryId) {
        CoDocumentCategoryPageVo result = baseMapper.selectByPrimaryKey(categoryId);
        // 分类属于其它组织时按无数据处理，避免用其它组织的编号查看分类
        if (Objects.isNull(result)
                || !Objects.equals(result.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_NOT_EXISTS);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 文档分类-编辑文档分类信息
     *
     * @param category 文档分类信息
     * @return 是否编辑成功
     */
    public BaseResult<Object> edit(CoDocumentCategory category) {
        BaseResult<Object> result = checkEditData(category);
        if (Objects.nonNull(result)) {
            return result;
        }
        updateById(category);
        return BaseResult.ofSuccess();
    }

    /**
     * 文档分类-批量删除
     *
     * @param categoryIds 类目id集合
     * @return 是否正确
     */
    public BaseResult<Object> delete(List<Long> categoryIds) {
        BaseResult<Object> result = checkDeleteData(categoryIds);
        if (Objects.nonNull(result)) {
            return result;
        }
        removeByIds(categoryIds);
        return BaseResult.ofSuccess();
    }

    /**
     * 查询下级分类
     *
     * @param categoryIds 分类id集合
     * @return 分类信息
     */
    public List<CoDocumentCategory> selectChildCategory(List<Long> categoryIds) {
        return baseMapper.selectChildCategory(categoryIds);
    }

    /**
     * 新增分类数据校验
     *
     * @param category 分类信息
     * @return 是否有误
     */
    private BaseResult<Object> checkDocumentCategory(CoDocumentCategory category) {
        if (!NumberUtil.equals(NumberConstants.LONG_ZERO, category.getParentId())) {
            // 判断父级分类是否存在
            CoDocumentCategory parent = getById(category.getParentId());
            if (Objects.isNull(parent)
                    || !NumberUtil.equals(parent.getOrgId(), SecurityUtil.getUser().getOrgId())) {
                return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_PARENT_NOT_EXISTS);
            }

            // 判断父级分类级数 3级及以上不能添加
            Integer superior = baseMapper.selectMaxHierarchy(category.getParentId());
            if (NumberUtil.isGreaterOrEqual(BigDecimal.valueOf(superior), new BigDecimal(NumberConstants.THREE))) {
                return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_SUPERIOR_THREE);
            }
        }

        // 判断同一父文档分类下的名称是否有存在
        LambdaQueryWrapper<CoDocumentCategory> lambdaQueryWrapper = new LambdaQueryWrapper<CoDocumentCategory>()
                .eq(CoDocumentCategory::getParentId, category.getParentId())
                .eq(CoDocumentCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(CoDocumentCategory::getCreateBy, SecurityUtil.getUser().getUserId())
                .eq(CoDocumentCategory::getCategoryCnName, category.getCategoryCnName());
        List<CoDocumentCategory> list = list(lambdaQueryWrapper);
        if (CollUtil.isNotEmpty(list)) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_NAME_REPEAT);
        }
        return null;
    }

    /**
     * 设置父类类目信息
     *
     * @param records 信息
     */
    private void setParentName(List<CoDocumentCategoryPageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> categoryIds = records.stream()
                .map(CoDocumentCategoryPageVo::getParentId).toList();
        List<CoDocumentCategory> coDocumentCategories = listByIds(categoryIds);
        Map<Long, String> catetoryMap = coDocumentCategories.stream().collect(Collectors.toMap(
                CoDocumentCategory::getCategoryId,
                CoDocumentCategory::getCategoryCnName
        ));
        for (CoDocumentCategoryPageVo r : records) {
            r.setParentName(catetoryMap.getOrDefault(r.getParentId(), "文档分类"));
        }
    }

    /**
     * 校验修改数据
     *
     * @param category 修改的数据
     * @return 是否修成功
     */
    private BaseResult<Object> checkEditData(CoDocumentCategory category) {
        // 判断当前类目是否存在
        CoDocumentCategory categoryTmp = getById(category.getCategoryId());
        if (Objects.isNull(categoryTmp)
                || !NumberUtil.equals(categoryTmp.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_NOT_EXISTS);
        }

        // 判断分类是否是自己的下级分类
        List<CoDocumentCategory> categories = selectChildCategory(Collections.singletonList(category.getCategoryId()));
        if (categories.stream().anyMatch(category1 ->
                NumberUtil.equals(category1.getCategoryId(), category.getParentId()))) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_PARENT_NOT_SELF);
        }

        // 判断父节点下的名称是否有重复的
        LambdaQueryWrapper<CoDocumentCategory> lambdaQueryWrapper =
                new LambdaQueryWrapper<CoDocumentCategory>()
                        .eq(CoDocumentCategory::getParentId, category.getParentId())
                        .eq(CoDocumentCategory::getCategoryCnName, category.getCategoryCnName())
                        .ne(Objects.nonNull(category.getCategoryId()),
                                CoDocumentCategory::getCategoryId, category.getCategoryId());
        Long count = count(lambdaQueryWrapper);
        if (!NumberUtil.equals(NumberConstants.LONG_ZERO, count)) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_NAME_REPEAT);
        }

        // 父节点不为根节点(0)需要做的判断
        if (!NumberUtil.equals(category.getParentId(), NumberConstants.LONG_ZERO)) {
            return checkEditNotRootCategory(category);
        }
        return null;
    }

    /**
     * 校验非跟目录的类目信息
     *
     * @param category 文档类目信息
     * @return 是否有错
     */
    private BaseResult<Object> checkEditNotRootCategory(CoDocumentCategory category) {
        CoDocumentCategory categoryTmp = getById(category.getCategoryId());

        // 判断父节点信息
        if (!NumberUtil.equals(category.getParentId(), categoryTmp.getParentId())) {
            // 1、判断上级存在的深度 + 下级存在的深度 是否大于3级
            Integer superior = baseMapper.selectMaxHierarchy(category.getParentId());
            // 获取下级深度
            Integer subordinate = baseMapper.selectMaxSubordinate(category.getCategoryId());
            int level = superior + subordinate;
            if (NumberUtil.isGreater(BigDecimal.valueOf(level),
                    new BigDecimal(NumberConstants.THREE))) {
                return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_SUPERIOR_THREE);
            }
        }
        return null;
    }

    /**
     * 删除文档分类校验
     *
     * @param categoryIds 类目id集合
     * @return 是否有错
     */
    private BaseResult<Object> checkDeleteData(List<Long> categoryIds) {
        //1.判断是否被删除
        List<CoDocumentCategory> documentCategories = listByIds(categoryIds);
        if (!NumberUtil.equals(documentCategories.size(), categoryIds.size())) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_EXISTS_UNKNOWN_CATEGORY_NOT_DELETE);
        }
        //2.判断分类是否存在文档
        long documentNum = coDocumentCategoryAssociationService.getNumByCategoryId(categoryIds);
        if (!NumberUtil.equals(Long.valueOf(documentNum), NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_EXISTS_DOCUMENT_NOT_DELETE);
        }
        //3.判断是否存在下级分类
        List<CoDocumentCategory> categories = selectChildCategory(categoryIds);
        categories = categories.stream().filter(category -> !categoryIds.contains(category.getCategoryId()))
                .toList();
        if (CollUtil.isNotEmpty(categories)) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_EXISTS_CHILD_CATEGORY_NOT_DELETE);
        }
        return null;
    }

    /**
     * 获取所有子级分类
     *
     * @param categoryId 分类id
     * @return 子级分类id
     */
    public List<Long> duplicateSubLevelClassification(Long categoryId) {
        if (Objects.isNull(categoryId)) {
            return Lists.newArrayList();
        }
        List<CoDocumentCategory> categories = selectChildCategory(Collections.singletonList(categoryId));
        return categories.stream().map(CoDocumentCategory::getCategoryId).toList();
    }

    /**
     * 文档分类排序
     *
     * @param idList 文档分类排序所需数据
     * @return 是否排序成功
     */
    public BaseResult<Object> sort(List<CommonDataVo> idList) {
        List<Long> categoryIds = Lists.newArrayList();
        int depth = CommonSortUtil.getCategoryIds(idList, categoryIds, NumberConstants.ZERO);
        if (CollUtil.isEmpty(categoryIds)) {
            return BaseResult.ofSuccess();
        }
        if (depth > NumberConstants.THREE) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_SUPERIOR_THREE);
        }

        List<CoDocumentCategory> documentCategoryList = getFilterCategory();
        // 获取所有数据
        Map<Long, Long> categoryMap = documentCategoryList.stream()
                .collect(Collectors.toMap(CoDocumentCategory::getCategoryId, CoDocumentCategory::getParentId));

        long count = categoryIds.stream().filter(categoryId -> !categoryMap.containsKey(categoryId)).count();
        if (!Objects.equals(count, NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_DELETE_NOT_SORT);
        }

        // 排序
        Map<Long, Integer> categorySort = Maps.newHashMap();
        List<CoDocumentCategory> updatecategoryList = getSortCategory(idList, categoryMap, categorySort);

        // 剩余文档分类排序
        for (Map.Entry<Long, Long> entry : categoryMap.entrySet()) {
            Integer sort = categorySort.getOrDefault(entry.getValue(), NumberConstants.ZERO);
            CoDocumentCategory category = new CoDocumentCategory();
            category.setCategoryId(entry.getKey());
            category.setSort(sort + 1);
            category.setParentId(entry.getValue());
            updatecategoryList.add(category);

            // 重新设置文档分类排序信息
            categorySort.put(entry.getValue(), category.getSort());
        }

        // 判断文档分类是否存在重名的
        BaseResult<Object> result = checkDuplicateName(updatecategoryList, documentCategoryList);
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
     * @param updatecategoryList   需要更新的数据
     * @param documentCategoryList 文档分类数据
     * @return 同一父节点下的子节点名称是否存在重复
     */
    private BaseResult<Object> checkDuplicateName(List<CoDocumentCategory> updatecategoryList,
                                                  List<CoDocumentCategory> documentCategoryList) {
        // 名称分组
        Map<Long, String> nameMap = documentCategoryList.stream()
                .collect(Collectors.toMap(CoDocumentCategory::getCategoryId, CoDocumentCategory::getCategoryCnName));

        // 按照父节点分组
        Map<Long, List<CoDocumentCategory>> parentMap =
                updatecategoryList.stream().collect(Collectors.groupingBy(CoDocumentCategory::getParentId));
        for (Map.Entry<Long, List<CoDocumentCategory>> entry : parentMap.entrySet()) {
            Set<String> names = entry.getValue().stream()
                    .map(category -> nameMap.get(category.getCategoryId())).collect(Collectors.toSet());
            if (names.size() != entry.getValue().size()) {
                String msg = String.format(CoErrorCode.CO_CATEGORY_DUPLICATE_NAME_NOT_SORT.getMessage(),
                        nameMap.getOrDefault(entry.getKey(), "根目录"));
                return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_DUPLICATE_NAME_NOT_SORT.getCode(), msg);
            }
        }
        return null;
    }

    /**
     * 获取需要更新的文档分类信息
     *
     * @param syscategorySortList 排序的文档分类信息
     * @param categoryMap         所有文档分类信息
     * @param categorySort        父文档分类的排序
     * @return 需要更新的文档分类门信息
     */
    private List<CoDocumentCategory> getSortCategory(List<CommonDataVo> syscategorySortList,
                                                     Map<Long, Long> categoryMap, Map<Long, Integer> categorySort) {
        List<CoDocumentCategory> updateBatch = Lists.newArrayList();
        if (CollUtil.isEmpty(syscategorySortList)) {
            return updateBatch;
        }

        for (int i = 0; i < syscategorySortList.size(); i++) {
            CoDocumentCategory category = new CoDocumentCategory();
            category.setCategoryId(syscategorySortList.get(i).getId());
            category.setParentId(NumberConstants.LONG_ZERO);
            category.setSort(i + 1);
            updateBatch.add(category);

            // 删除数据
            categoryMap.remove(category.getCategoryId());

            // 设置排序
            categorySort.put(category.getParentId(), category.getSort());
        }

        // 设置子文档分类数据
        for (CommonDataVo commonDataVo : syscategorySortList) {
            updateBatch.addAll(getSortChildCategory(commonDataVo, categoryMap, categorySort));
        }
        return updateBatch;
    }

    /**
     * 设置子文档分类信息
     *
     * @param commonDataVo 文档分类信息
     * @param categoryMap  所有文档分类信息
     * @param categorySort 父文档分类的排序
     * @return 需要更新的数据
     */
    private Collection<CoDocumentCategory> getSortChildCategory(CommonDataVo commonDataVo, Map<Long, Long> categoryMap,
                                                                Map<Long, Integer> categorySort) {
        List<CoDocumentCategory> updateBatch = Lists.newArrayList();
        List<CommonDataVo> childList = commonDataVo.getChildList();
        if (CollUtil.isEmpty(childList)) {
            return updateBatch;
        }

        for (int i = 0; i < childList.size(); i++) {
            CoDocumentCategory category = new CoDocumentCategory();
            category.setCategoryId(childList.get(i).getId());
            category.setParentId(commonDataVo.getId());
            category.setSort(i + 1);
            updateBatch.add(category);

            // 删除数据
            categoryMap.remove(category.getCategoryId());

            // 设置排序
            categorySort.put(category.getParentId(), category.getSort());
        }

        // 设置子文档分类数据
        for (CommonDataVo sysDeptSort : childList) {
            updateBatch.addAll(getSortChildCategory(sysDeptSort, categoryMap, categorySort));
        }
        return updateBatch;
    }

    /**
     * 获取当前组织分类数据
     *
     * @return 我的文档分类
     */
    private List<CoDocumentCategory> getDocumentCategory() {
        return baseMapper.selectList(new LambdaQueryWrapper<CoDocumentCategory>()
                .select(CoDocumentCategory::getCategoryId, CoDocumentCategory::getCategoryCnName,
                        CoDocumentCategory::getParentId, CoDocumentCategory::getSort, CoDocumentCategory::getInit,
                        CoDocumentCategory::getCreateBy)
                .eq(CoDocumentCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .orderByAsc(CoDocumentCategory::getParentId).orderByAsc(CoDocumentCategory::getSort));
    }

    /**
     * 历史数据处理及初始化
     */
    public BaseResult<Object> init() {
        Map<Long, Long> allOrganizationMap = sysOrganizationService.getAllOrganizationMap();
        if (CollUtil.isEmpty(allOrganizationMap)) {
            return BaseResult.ofSuccess();
        }

        // 获取组织中的所有分类
        List<CoDocumentCategory> categories = baseMapper.selectByOrgIdList(allOrganizationMap.keySet());
        Map<Long, List<CoDocumentCategory>> cagegoryMap =
                categories.stream().collect(Collectors.groupingBy(CoDocumentCategory::getOrgId));

        List<CoDocumentCategory> insertBatch = Lists.newArrayList();
        List<CoDocumentCategory> updateBatch = Lists.newArrayList();
        // 遍历数据对数据进行新增/修改操作
        for (Map.Entry<Long, Long> orgEntry : allOrganizationMap.entrySet()) {
            List<CoDocumentCategory> categorieList = cagegoryMap.get(orgEntry.getKey());
            // 无分类 初始化
            if (CollUtil.isEmpty(categorieList)) {
                insertBatch.add(coCommonService.initData(orgEntry.getValue(), orgEntry.getKey()));
                continue;
            }

            // 不存在初始化的分类信息
            CoDocumentCategory initCategory =
                    categorieList.stream().filter(CoDocumentCategory::getInit).findFirst().orElse(null);
            CoDocumentCategory nameCategory =
                    categorieList.stream().filter(category ->
                                    StringUtils.equals(category.getCategoryCnName(), InitConstant.CATEGORY_NAME))
                            .findFirst().orElse(null);
            if (ObjectUtil.isAllEmpty(initCategory, nameCategory)) {
                insertBatch.add(coCommonService.initData(orgEntry.getValue(), orgEntry.getKey()));
                continue;
            }

            if (ObjectUtil.isAllNotEmpty(initCategory, nameCategory)) {
                continue;
            }

            CoDocumentCategory update = new CoDocumentCategory();
            // 设置初始化类目名称
            if (Objects.nonNull(initCategory)) {
                update.setCategoryId(initCategory.getCategoryId());
                update.setCategoryCnName(InitConstant.CATEGORY_NAME);
                updateBatch.add(update);
                continue;
            }

            // 设置初始化类型
            if (Objects.nonNull(nameCategory)) {
                update.setCategoryId(nameCategory.getCategoryId());
                update.setInit(Boolean.TRUE);
                updateBatch.add(update);
            }
        }
        if (CollUtil.isNotEmpty(insertBatch)) {
            saveBatch(insertBatch);
        }
        if (CollUtil.isNotEmpty(updateBatch)) {
            updateBatchById(updateBatch);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 初始化的类目排序调整
     *
     * @param result 分类信息
     */
    private void initCategorySort(List<CoDocumentCategory> result) {
        if (CollUtil.isEmpty(result)) {
            return;
        }
        List<CoDocumentCategory> categories = result.stream().filter(category ->
                Objects.equals(category.getParentId(), NumberConstants.LONG_ZERO)).toList();
        // 获取最大排序值
        CoDocumentCategory maxCategory =
                categories.stream().max(Comparator.comparing(CoDocumentCategory::getSort)).orElse(null);
        if (Objects.isNull(maxCategory) || Boolean.TRUE.equals(maxCategory.getInit())) {
            return;
        }

        CoDocumentCategory initCategory =
                categories.stream().filter(CoDocumentCategory::getInit).findFirst().orElse(null);
        // 设置最大排序值
        if (Objects.nonNull(initCategory)) {
            initCategory.setSort(maxCategory.getSort() + NumberConstants.ONE);
            result.sort((Comparator.comparingInt(CoDocumentCategory::getSort)));
        }
    }

    /**
     * 获取自己创建的分类以初始化的分类
     *
     * @return 过滤掉非自己能看到的分类
     */
    private List<CoDocumentCategory> getFilterCategory() {
        List<CoDocumentCategory> result = getDocumentCategory();

        // 只留自己创建的分类以及未分组
        return result.stream()
                .filter(category -> Objects.equals(category.getCreateBy(), SecurityUtil.getUser().getUserId())
                        || category.getInit())
                .collect(Collectors.toList());
    }
}
