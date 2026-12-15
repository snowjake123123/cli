package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.CategoryVisibleStateEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.PopErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.DocCategoryAuthTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.DocCategoryAuthUpsertVo;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.DocCategoryAuthRespVo;
import com.huake.erp.product.dao.ProductCategoryMapper;
import com.huake.erp.product.entity.PdHandbook;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.vo.req.ProductCategoryAddVo;
import com.huake.erp.product.vo.resp.ProductCategoryRespVo;
import com.huake.erp.product.vo.resp.ProductCategoryVo;
import com.huake.erp.product.vo.resp.ProductPageRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.DocCategoryAuthorizeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.util.CommonSortUtil;
import com.huake.erp.user.vo.req.CommonDataVo;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 产品分类表 服务实现类
 *
 * @author jiangzc
 * @since 2023-02-02
 */
@Slf4j
@Service
public class ProductCategoryService extends ServiceImpl<ProductCategoryMapper, ProductCategory> {

    private static final Integer MAXIMUM_LEVEL = 3;
    @Resource
    private PdBaseCategoryService baseCategoryService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private PdImgAlbumService pdImgAlbumService;
    /**
     * 分类权限服务
     */
    @Resource
    private DocCategoryAuthorizeService categoryAuthorizeService;
    /**
     * 产品手册服务
     */
    @Resource
    private PdHandbookService handbookService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 查询产品分类树状列表
     *
     * @return 查询产品分类树状列表
     */
    public BaseResult<List<ProductCategory>> getProductCategoryTree(Integer settingUp) {
        List<Long> authIds = categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        if (!SecurityUtil.getUser().isOrgGeneralManager() && CollUtil.isEmpty(authIds)) {
            return BaseResult.ofSuccess();
        }
        List<ProductCategory> productCategories = list(new LambdaQueryWrapper<ProductCategory>()
                .eq(ProductCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(!SecurityUtil.getUser().isOrgGeneralManager(), ProductCategory::getCategoryId, authIds)
                .orderByAsc(ProductCategory::getParentId).orderByAsc(ProductCategory::getSort));
        // 获取未分组分类id
        List<Long> initCategoryId = productCategories.stream()
                .filter(i -> Boolean.TRUE.equals(i.getInitData())).map(ProductCategory::getCategoryId).toList();
        if (CollUtil.isEmpty(initCategoryId) && initCategoryId.size() != 1) {
            throw new ServiceException(ProductErrorCode.CATEGORY_INIT_DATA_FAIL);
        }
        Long count = NumberConstants.LONG_ZERO;
        // 未分组分类下有产品档案数据则响应，否则不响应（产品档案）
        if (CategoryVisibleStateEnum.PARTIALLY_INVISIBLE.getCode().equals(settingUp)) {
            count = baseCategoryService.pdInfoCount(initCategoryId.get(0));
        }
        // 未分组分类下有数据则响应，否则不响应（产品主图）
        if (CategoryVisibleStateEnum.PD_IMG_ALBUM.getCode().equals(settingUp)) {
            count = pdImgAlbumService.selectAlbumCountByCategoryId(initCategoryId.get(0));
        }
        // 未分组分类下有产品档案数据则响应，否则不响应（产品手册）
        if (CategoryVisibleStateEnum.PD_HANDBOOK.getCode().equals(settingUp)) {
            count = handbookService.selectCountByCategoryId(initCategoryId.get(0));
        }
        if (CategoryVisibleStateEnum.OTHER_CONDITIONS.getCode().equals(settingUp)) {
            count = (long) settingUp;
        }
        if (NumberConstants.LONG_ZERO.equals(count)) {
            productCategories = productCategories.stream().filter(i -> Boolean.FALSE.equals(i.getInitData())).toList();
        }
        return BaseResult.ofSuccess(productCategories);
    }


    /**
     * 查询产品分类子类信息列表
     *
     * @param categoryId 当前分类的Id
     * @return 查询产品分类子类信息列表
     */
    public BaseResult<ProductCategoryRespVo> getSubclassProductCategory(Long categoryId,
                                                                        Integer pageNum,
                                                                        Integer pageSize,
                                                                        List<Long> userIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取该用户被授权的分类
        List<Long> authCategoryIds = categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        Page<ProductCategory> page = new Page<>(pageNum, pageSize);
        Page<ProductCategoryVo> iPage = baseMapper.getSubclassProductCategory(categoryId, user.getOrgId(), page, authCategoryIds, userIds);
        List<ProductCategoryVo> records = iPage.getRecords();
        Map<Long, DocCategoryAuthRespVo> authRespMap = categoryAuthorizeService.selectCategoryAuth(authCategoryIds, DocCategoryAuthTypeEnum.PRODUCT_CATEGORY.getType());
        Map<String, String> createByMap = new HashMap<>();
        Locale locale = UserLocaleContextHolder.getLocale();
        String all = i18nConverter.convertConstant(CommonConstants.ALL, locale);
        records.forEach(i -> {
            if (ObjectUtil.isNotNull(i.getCreateBy()) && ObjectUtil.isNotNull(i.getCreateName())) {
                createByMap.put(i.getCreateBy(), i.getCreateName());
            }
            DocCategoryAuthRespVo categoryAuthRespVo = authRespMap.get(i.getCategoryId());
            if (ObjectUtil.isNull(categoryAuthRespVo)) {
                i.setAuthDeptName(all);
                i.setAuthUserName(all);
            }
            if (ObjectUtil.isNotNull(categoryAuthRespVo) && CollUtil.isNotEmpty(categoryAuthRespVo.getDepts())) {
                String authDeptName = String.join(",",
                        categoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptName).toList());
                i.setAuthDeptName(authDeptName);
                i.setAuthDeptIds(categoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList());
            }
            if (ObjectUtil.isNotNull(categoryAuthRespVo) && CollUtil.isNotEmpty(categoryAuthRespVo.getUsers())) {
                String authUserName = String.join(",",
                        categoryAuthRespVo.getUsers().stream().map(SysUserListVo::getRealName).toList());
                i.setAuthUserName(authUserName);
                i.setAuthUserIds(categoryAuthRespVo.getUsers().stream().map(SysUserListVo::getUserId).toList());
            }
        });
        ProductCategoryRespVo respVo = new ProductCategoryRespVo(records, iPage.getTotal(), iPage.getSize(), iPage.getCurrent(), createByMap);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 查询产品分类子类信息列表（不分页）
     *
     * @param categoryId 当前分类的Id
     * @param userIds    创建人id集合
     * @return 查询产品分类子类信息列表
     */
    public BaseResult<List<ProductCategoryVo>> getSubclassProductCategoryList(Long categoryId,
                                                                              List<Long> userIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取该用户被授权的分类
        List<Long> authCategoryIds =
                categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        List<ProductCategoryVo> records = baseMapper
                .getSubclassProductCategoryList(categoryId, user.getOrgId(), authCategoryIds, userIds);
        Map<Long, DocCategoryAuthRespVo> authRespMap = categoryAuthorizeService
                .selectCategoryAuth(authCategoryIds, DocCategoryAuthTypeEnum.PRODUCT_CATEGORY.getType());
        records.forEach(i -> {
            DocCategoryAuthRespVo categoryAuthRespVo = authRespMap.get(i.getCategoryId());
            if (ObjectUtil.isNull(categoryAuthRespVo)) {
                i.setAuthDeptName("全部");
                i.setAuthUserName("全部");
            }
            if (ObjectUtil.isNotNull(categoryAuthRespVo) && CollUtil.isNotEmpty(categoryAuthRespVo.getDepts())) {
                String authDeptName = String.join(",",
                        categoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptName).toList());
                i.setAuthDeptName(authDeptName);
                i.setAuthDeptIds(categoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList());
            }
            if (ObjectUtil.isNotNull(categoryAuthRespVo) && CollUtil.isNotEmpty(categoryAuthRespVo.getUsers())) {
                String authUserName = String.join(",",
                        categoryAuthRespVo.getUsers().stream().map(SysUserListVo::getRealName).toList());
                i.setAuthUserName(authUserName);
                i.setAuthUserIds(categoryAuthRespVo.getUsers().stream().map(SysUserListVo::getUserId).toList());
            }
        });
        return BaseResult.ofSuccess(records);
    }

    /**
     * 新增产品分类
     *
     * @param pdCategoryAddVo 产品分类信息
     * @return 新增产品分类的个数
     */
    public BaseResult<Integer> addProductCategory(ProductCategoryAddVo pdCategoryAddVo) {
        BaseResult<Integer> result = checkParam(pdCategoryAddVo);
        if (Objects.nonNull(result)) {
            return result;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取父分类中最大的子分类信息
        Integer maxSort = baseMapper.getMaxSortByParentId(pdCategoryAddVo.getParentId(), user.getOrgId());
        maxSort = ObjectUtil.defaultIfNull(maxSort, NumberConstants.ZERO) + NumberConstants.ONE;

        pdCategoryAddVo.setCategoryId(null);
        ProductCategory productCategory = new ProductCategory();
        BeanUtil.copyProperties(pdCategoryAddVo, productCategory);
        //生成编码
        productCategory.setCategoryId(IdWorker.getId());
        productCategory.setOrgId(user.getOrgId());
        productCategory.setTenantId(user.getTenantId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.PRODUCT_CATEGORY,
                BizSourceBillTypeEnum.PRODUCT_CATEGORY,
                productCategory.getCategoryId(),
                productCategory.getCategoryCode(),
                productCategory.getOrgId(),
                productCategory.getTenantId()
        );
        productCategory.setCategoryCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        productCategory.setSort(maxSort);
        baseMapper.insert(productCategory);
        // 添加分类权限关联关系
        if (CollUtil.isNotEmpty(pdCategoryAddVo.getDeptIds()) || CollUtil.isNotEmpty(pdCategoryAddVo.getUserIds())) {
            insertAuthInfo(pdCategoryAddVo, productCategory);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 添加分类权限关联关系
     *
     * @param productCategoryAddVo 产品分类信息
     * @param productCategory      产品分类
     */
    private void insertAuthInfo(ProductCategoryAddVo productCategoryAddVo, ProductCategory productCategory) {
        DocCategoryAuthUpsertVo upsertVo = new DocCategoryAuthUpsertVo();
        upsertVo.setObjIds(Collections.singletonList(productCategory.getCategoryId()));
        upsertVo.setUserIds(productCategoryAddVo.getUserIds());
        upsertVo.setDeptIds(productCategoryAddVo.getDeptIds());
        upsertVo.setObjType(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY.getType());
        categoryAuthorizeService.categoryAuth(upsertVo);
    }

    private BaseResult<Integer> checkParam(ProductCategoryAddVo productCategoryAddVo) {
        LambdaQueryWrapper<ProductCategory> wrapper = new LambdaQueryWrapper<ProductCategory>()
                .eq(ProductCategory::getCategoryCnName, productCategoryAddVo.getCategoryCnName())
                .eq(ProductCategory::getParentId, productCategoryAddVo.getParentId())
                .eq(ProductCategory::getOrgId, SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNotEmpty(productCategoryAddVo.getCategoryId())) {
            wrapper.ne(ProductCategory::getCategoryId, productCategoryAddVo.getCategoryId());
        }

        // 未分组分类下不允许新增分类
        if (ObjectUtil.isNotNull(productCategoryAddVo.getParentId())
                && !Objects.equals(productCategoryAddVo.getParentId(), NumberConstants.LONG_ZERO)) {
            ProductCategory productCategory = baseMapper.selectById(productCategoryAddVo.getParentId());
            if (Objects.isNull(productCategory)) {
                return BaseResult.ofFail(ProductErrorCode.CATEGORY_PARENT_NOT_EXISTS);
            }
            if (ObjectUtil.isNotNull(productCategory) && Boolean.TRUE.equals(productCategory.getInitData())) {
                return BaseResult.ofFail(ProductErrorCode.CATEGORY_CANNOT_ADD);
            }
        }

        //同一组织下同一分类下不能重名，重名则返回异常
        Long productCategoryNum = baseMapper.selectCount(wrapper);
        if (productCategoryNum > 0) {
            return BaseResult.ofFail(ProductErrorCode.CATEGORY_NAME_EXIST);
        }

        //层级判断，不能大于三级
        Integer integer = baseMapper.judgmentLevel(productCategoryAddVo.getParentId());
        if (integer >= MAXIMUM_LEVEL) {
            return BaseResult.ofFail(ProductErrorCode.LEVEL_OVER_LIMIT);
        }
        return null;
    }

    /**
     * 更新产品分类
     *
     * @param pdCategoryAddVo 需要更新产品分类
     * @return 更新的数量
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> updateProductCategory(ProductCategoryAddVo pdCategoryAddVo) {
        ProductCategory pdCategory = baseMapper.selectById(pdCategoryAddVo.getCategoryId());
        if (ObjectUtil.isNull(pdCategory)) {
            return BaseResult.ofFail(ProductErrorCode.NOT_EXIST);
        }
        BaseResult<Integer> result = checkParam(pdCategoryAddVo);
        if (Objects.nonNull(result)) {
            return result;
        }
        // 系统内置分类不允许修改
        if (Boolean.TRUE.equals(pdCategory.getInitData())) {
            return BaseResult.ofFail(ProductErrorCode.CATEGORY_CANNOT_EDIT);
        }
        //选择的分类不能是自己和自己的子集
        List<Long> selectSubsetIds = baseMapper.selectSubset(pdCategoryAddVo.getCategoryId(),
                SecurityUtil.getUser().getTenantId());
        if (selectSubsetIds.contains(pdCategoryAddVo.getParentId())) {
            return BaseResult.ofFail(ProductErrorCode.NOT_CHOOSE_MYSELF);
        }
        //挑选上级的层级和自己的下级层级之和不能大于3
        Integer integer = baseMapper.judgmentLevel(pdCategoryAddVo.getParentId());
        Integer subsetLevel = baseMapper.judgmentSubsetLevel(pdCategoryAddVo.getCategoryId());
        if (integer + subsetLevel > MAXIMUM_LEVEL) {
            return BaseResult.ofFail(ProductErrorCode.LEVEL_OVER_LIMIT);
        }

        ProductCategory productCategory = new ProductCategory();
        BeanUtil.copyProperties(pdCategoryAddVo, productCategory);
        baseMapper.updateById(productCategory);
        // 修改分类权限关联关系
        insertAuthInfo(pdCategoryAddVo, productCategory);
        return BaseResult.ofSuccess();
    }

    public DocCategoryAuthRespVo getDocCategoryAuthRespVo(Long id) {
        DocCategoryAuthRespVo categoryAuthRespVo = categoryAuthorizeService
                .selectCategoryAuth(id, DocCategoryAuthTypeEnum.PRODUCT_CATEGORY.getType());
        if (ObjectUtil.isNull(categoryAuthRespVo)) {
            ProductCategory pdCategory = getById(id);
            if (ObjectUtil.isNotNull(pdCategory)
                    && !NumberConstants.LONG_ZERO.equals(pdCategory.getParentId())) {
                return getDocCategoryAuthRespVo(pdCategory.getParentId());
            }
        }
        return categoryAuthRespVo;
    }

    /**
     * 删除产品分类
     *
     * @param idList 删除的分类id集合
     * @return 删除的数量
     */
    public BaseResult<Integer> deleteProductCategory(List<Long> idList) {
        Boolean isAuth = categoryAuthorizeService.checkCateGoryAuth(idList, DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        if (Boolean.FALSE.equals(isAuth)) {
            return BaseResult.ofFail(ProductErrorCode.PD_HANDBOOK_SELECT_CATEGORY_NOT_AUTH);
        }
        // 未分组分类下不允许删除分类
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<ProductCategory>()
                .in(ProductCategory::getCategoryId, idList).eq(ProductCategory::getInitData, true));
        if (count > 0) {
            return BaseResult.ofFail(ProductErrorCode.CATEGORY_CANNOT_DELETE);
        }
        //选择的分类下没有子类
        Long selectCount = baseMapper.selectCount(new LambdaQueryWrapper<ProductCategory>()
                .in(ProductCategory::getParentId, idList));
        if (selectCount > 0) {
            return BaseResult.ofFail(ProductErrorCode.INCLUSION_SUBCLASS);
        }

        //所有的分类下没有产品档案信息相关联
        List<ProductCategory> productCategories = baseMapper.selectList(new LambdaQueryWrapper<ProductCategory>()
                .in(ProductCategory::getCategoryId, idList));
        List<Long> categoryIds = productCategories.stream()
                .map(ProductCategory::getCategoryId).toList();

        Integer unUsedCategoryNums = baseMapper.getUnUsedCategoryNums(categoryIds);
        if (unUsedCategoryNums > 0) {
            return BaseResult.ofFail(ProductErrorCode.FORBID_DELETION);
        }

        //删除
        return BaseResult.ofSuccess(baseMapper.deleteByIds(idList));
    }

    /**
     * 根据产品分类id集合获取产品分类
     *
     * @param categoryIds 产品分类id集合
     * @return 产品分类
     */
    public List<ProductCategory> getProductCategoryByIds(List<Long> categoryIds) {
        if (CollUtil.isEmpty(categoryIds)) {
            return Lists.newArrayList();
        }

        LambdaQueryWrapper<ProductCategory> queryWrapper = new LambdaQueryWrapper<ProductCategory>()
                .in(ProductCategory::getCategoryId, categoryIds);
        return list(queryWrapper);
    }

    /**
     * 根据产品分类id查询子分类的个数
     *
     * @param categoryIds 产品分类id集合
     * @return 产品分类子分类的个数
     */
    public Long countChildByIds(List<Long> categoryIds) {
        if (CollUtil.isEmpty(categoryIds)) {
            return 0L;
        }
        LambdaQueryWrapper<ProductCategory> queryWrapper = new LambdaQueryWrapper<ProductCategory>()
                .in(ProductCategory::getParentId, categoryIds);
        return count(queryWrapper);
    }

    /**
     * 根据分类id获取本节点以及子节点的分类id
     *
     * @param categoryId 产品分类id
     * @return 分类id集合
     */
    public List<Long> getParentAndSonIdByCategoryId(Long categoryId) {
        return getParentAndSonByCategoryId(categoryId).stream()
                .map(ProductCategory::getCategoryId)
                .toList();
    }

    /**
     * 根据分类id获取本节点以及子节点的分类
     *
     * @param categoryId 产品分类
     * @return 类目本身以及子类
     */
    public List<ProductCategory> getParentAndSonByCategoryId(Long categoryId) {
        Long tenantId = SecurityUtil.getUser().getTenantId();
        return baseMapper.getParentAndSonByCategoryId(categoryId, tenantId);
    }

    /**
     * 根据产品id获取产品对应的分类信息
     *
     * @param pdIds 产品id集合
     * @return 产品及分类信息
     */
    public List<ProductPageRespVo> getCategoryByPdIds(List<Long> pdIds) {
        if (CollUtil.isEmpty(pdIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getCategoryByPdIds(pdIds);
    }

    /**
     * 根据id获取产品分类
     *
     * @return 产品分类
     */
    public BaseResult<ProductCategoryVo> getCategoryDetailById(Long id) {
        // 组织参与查询条件，其它组织的分类查不到即按无数据处理
        ProductCategoryVo productCategoryVo = baseMapper.getCategoryDetailById(id, SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNull(productCategoryVo)) {
            return BaseResult.ofFail(ProductErrorCode.NOT_EXIST);
        }
        DocCategoryAuthRespVo categoryAuthRespVo =
                categoryAuthorizeService.selectCategoryAuth(id, DocCategoryAuthTypeEnum.PRODUCT_CATEGORY.getType());
        if (ObjectUtil.isNotNull(categoryAuthRespVo)) {
            productCategoryVo.setDepts(categoryAuthRespVo.getDepts());
            productCategoryVo.setUsers(categoryAuthRespVo.getUsers());
        }
        return BaseResult.ofSuccess(productCategoryVo);
    }

    /**
     * 产品分类-排序
     *
     * @param idList 产品分类排序
     * @return 是否正确
     */
    public BaseResult<Object> sort(List<CommonDataVo> idList) {
        List<Long> categoryIds = Lists.newArrayList();
        int depth = CommonSortUtil.getCategoryIds(idList, categoryIds, NumberConstants.ZERO);
        if (CollUtil.isEmpty(categoryIds)) {
            return BaseResult.ofSuccess();
        }
        if (depth > NumberConstants.THREE) {
            return BaseResult.ofFail(ProductErrorCode.LEVEL_OVER_LIMIT);
        }

        List<ProductCategory> productCategoryList = getProductCategory();

        // 获取所有数据
        Map<Long, Long> categoryMap = productCategoryList.stream()
                .collect(Collectors.toMap(ProductCategory::getCategoryId, ProductCategory::getParentId));

        long count = categoryIds.stream().filter(categoryId -> !categoryMap.containsKey(categoryId)).count();
        if (!Objects.equals(count, NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(ProductErrorCode.CATEGORY_DELETE_NOT_SORT);
        }

        // 排序
        Map<Long, Integer> categorySort = Maps.newHashMap();
        List<ProductCategory> updatecategoryList = getSortCategory(idList, categoryMap, categorySort);

        // 剩余产品分类排序
        for (Map.Entry<Long, Long> entry : categoryMap.entrySet()) {
            Integer sort = categorySort.getOrDefault(entry.getValue(), NumberConstants.ZERO);
            ProductCategory category = new ProductCategory();
            category.setCategoryId(entry.getKey());
            category.setSort(sort + 1);
            category.setParentId(entry.getValue());
            updatecategoryList.add(category);

            // 重新设置产品分类排序信息
            categorySort.put(entry.getValue(), category.getSort());
        }

        // 判断产品分类是否存在重名的
        BaseResult<Object> result = checkDuplicateName(updatecategoryList, productCategoryList);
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
    private BaseResult<Object> checkDuplicateName(List<ProductCategory> updatecategoryList,
                                                  List<ProductCategory> productCategoryList) {
        // 名称分组
        Map<Long, String> nameMap = productCategoryList.stream()
                .collect(Collectors.toMap(ProductCategory::getCategoryId, ProductCategory::getCategoryCnName));

        // 按照父节点分组
        Map<Long, List<ProductCategory>> parentMap =
                updatecategoryList.stream().collect(Collectors.groupingBy(ProductCategory::getParentId));
        for (Map.Entry<Long, List<ProductCategory>> entry : parentMap.entrySet()) {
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
     * @param syscategorySortList 排序的产品分类信息
     * @param categoryMap         所有产品分类信息
     * @param categorySort        父产品分类的排序
     * @return 需要更新的产品分类门信息
     */
    private List<ProductCategory> getSortCategory(List<CommonDataVo> syscategorySortList,
                                                  Map<Long, Long> categoryMap, Map<Long, Integer> categorySort) {
        List<ProductCategory> updateBatch = Lists.newArrayList();
        if (CollUtil.isEmpty(syscategorySortList)) {
            return updateBatch;
        }

        for (int i = 0; i < syscategorySortList.size(); i++) {
            ProductCategory category = new ProductCategory();
            category.setCategoryId(syscategorySortList.get(i).getId());
            category.setParentId(NumberConstants.LONG_ZERO);
            category.setSort(i + 1);
            updateBatch.add(category);

            // 删除数据
            categoryMap.remove(category.getCategoryId());

            // 设置排序
            categorySort.put(category.getParentId(), category.getSort());
        }

        // 设置子产品分类数据
        for (CommonDataVo commonDataVo : syscategorySortList) {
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
    private Collection<ProductCategory> getSortChildCategory(CommonDataVo commonDataVo, Map<Long, Long> categoryMap,
                                                             Map<Long, Integer> categorySort) {
        List<ProductCategory> updateBatch = Lists.newArrayList();
        List<CommonDataVo> childList = commonDataVo.getChildList();
        if (CollUtil.isEmpty(childList)) {
            return updateBatch;
        }

        for (int i = 0; i < childList.size(); i++) {
            ProductCategory category = new ProductCategory();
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

    /**
     * 获取产品分类信息
     *
     * @return 产品分类
     */
    private List<ProductCategory> getProductCategory() {
        return baseMapper.selectList(new LambdaQueryWrapper<ProductCategory>()
                .select(ProductCategory::getCategoryId, ProductCategory::getCategoryCnName,
                        ProductCategory::getParentId)
                .eq(ProductCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .orderByAsc(ProductCategory::getParentId).orderByAsc(ProductCategory::getSort));
    }

    public BaseResult<Object> verifyAuth(ProductCategoryAddVo addVo) {
        // 如果是管理员直接放行
        if (!SecurityUtil.getUser().isOrgGeneralManager()) {
            // 校验自己是否有权限操作当前所选分类
            Boolean isAuth = categoryAuthorizeService
                    .checkCateGoryAuth(CollUtil.newArrayList(addVo.getCategoryId()),
                            DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
            if (Boolean.FALSE.equals(isAuth)) {
                return BaseResult.ofFail(ProductErrorCode.PD_HANDBOOK_SELECT_CATEGORY_NOT_AUTH);
            }
        }
        // 获取移动后的分类权限
        StringBuilder sb = new StringBuilder();
        DocCategoryAuthRespVo categoryAuthRespVo = getDocCategoryAuthRespVo(addVo.getParentId());
        if (ObjectUtil.isNotNull(categoryAuthRespVo)) {
            List<Long> authDeptIds = categoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList();
            List<Long> authUserIds = categoryAuthRespVo.getUsers().stream().map(SysUserListVo::getUserId).toList();
            if (!CollUtil.containsAll(authDeptIds, addVo.getDeptIds())) {
                return BaseResult.ofFail(ProductErrorCode.CATEGORY_VERIFY_DEPT_FAIL);
            }
            if (!CollUtil.containsAll(authUserIds, addVo.getUserIds())) {
                return BaseResult.ofFail(ProductErrorCode.CATEGORY_VERIFY_USER_FAIL);
            }
        }
        // 获取该分类下所有子分类id
        List<Long> parentAndSonIds = new ArrayList<>(getParentAndSonIdByCategoryId(addVo.getCategoryId()));
        // 根据分类id集合获取分类下所有变更过权限的产品手册id集合
        List<PdHandbook> alteredHandbook = handbookService
                .listAlteredHandbookByCategoryIds(parentAndSonIds, SecurityUtil.getUser().getOrgId());
        if (!parentAndSonIds.remove(addVo.getCategoryId())) {
            return BaseResult.ofFail(ProductErrorCode.CATEGORY_CHANGE_EXCEPTION);
        }
        // 分类不可见
        if (CollUtil.isNotEmpty(parentAndSonIds)) {
            Map<Long, DocCategoryAuthRespVo> categoryAuthMap = categoryAuthorizeService
                    .selectCategoryAuth(parentAndSonIds, DocCategoryAuthTypeEnum.PRODUCT_CATEGORY.getType());
            List<ProductCategory> pdCategories = listByIds(parentAndSonIds);
            Map<Long, ProductCategory> pdCategoryMap = pdCategories.stream()
                    .collect(Collectors.toMap(ProductCategory::getCategoryId, Function.identity()));
            categoryAuthMap.forEach((k, v) -> {
                List<Long> deptIds = v.getDepts().stream().map(SysDeptListVo::getDeptId).toList();
                List<Long> userIds = v.getUsers().stream().map(SysUserListVo::getUserId).toList();
                if (!CollUtil.containsAny(addVo.getDeptIds(), deptIds)
                        && !CollUtil.containsAny(addVo.getUserIds(), userIds)) {
                    sb.append("[").append(pdCategoryMap.get(k).getCategoryCnName()).append("] ");
                }
            });
        }
        // 手册不可见
        if (CollUtil.isNotEmpty(alteredHandbook)) {
            List<Long> alteredHandbookIds = alteredHandbook.stream().map(PdHandbook::getId).toList();
            Map<Long, PdHandbook> handbookMap =
                    alteredHandbook.stream().collect(Collectors.toMap(PdHandbook::getId, Function.identity()));
            Map<Long, DocCategoryAuthRespVo> handbookAuthMap = categoryAuthorizeService
                    .selectCategoryAuth(alteredHandbookIds, DocCategoryAuthTypeEnum.PRODUCT_HANDBOOK.getType());
            handbookAuthMap.forEach((k, v) -> {
                List<Long> deptIds = v.getDepts().stream().map(SysDeptListVo::getDeptId).toList();
                List<Long> userIds = v.getUsers().stream().map(SysUserListVo::getUserId).toList();
                if (!CollUtil.containsAny(addVo.getDeptIds(), deptIds)
                        && !CollUtil.containsAny(addVo.getUserIds(), userIds)) {
                    sb.append("[").append(handbookMap.get(k).getFileName()).append("] ");
                }
            });
        }
        if (!sb.isEmpty()) {
            return BaseResult.ofFail(PopErrorCode.DOCUMENT_WILL_NOT_AUTH_USER.getCode(), sb +
                    PopErrorCode.DOCUMENT_WILL_NOT_AUTH_USER.getMessage());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 下拉列表响应数据
     *
     * @param ids 分类id集合
     * @return 权限集合对象
     */
    public BaseResult<DocCategoryAuthRespVo> dropDownList(List<Long> ids) {
        SysUserReqVo reqVo = new SysUserReqVo();
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        reqVo.setUserStatus(EnableDisableEnum.ENABLE.getValue());
        DocCategoryAuthRespVo allAuth =
                new DocCategoryAuthRespVo(sysUserQueryService.selectUserList(reqVo), deptService.getOrgDeptListVo());
        if (CollUtil.isEmpty(ids) || ids.stream().anyMatch(c -> Objects.equals(c, NumberConstants.LONG_ZERO))) {
            return BaseResult.ofSuccess(allAuth);
        }
        List<SysUserListVo> userList = new LinkedList<>();
        List<SysDeptListVo> deptList = new LinkedList<>();
        boolean label = Boolean.FALSE;
        for (Long i : ids) {
            DocCategoryAuthRespVo docCategoryAuthRespVo = getDocCategoryAuthRespVo(i);
            if (ObjectUtil.isNull(docCategoryAuthRespVo)) {
                label = Boolean.TRUE;
                break;
            }
            userList.addAll(docCategoryAuthRespVo.getUsers());
            deptList.addAll(docCategoryAuthRespVo.getDepts());
        }
        if (Boolean.TRUE.equals(label)) {
            return BaseResult.ofSuccess(allAuth);
        }
        List<SysUserListVo> distinctUserList = userList.stream().distinct().toList();
        List<SysDeptListVo> distinctDeptList = deptList.stream().distinct().toList();

        return BaseResult.ofSuccess(new DocCategoryAuthRespVo(distinctUserList, distinctDeptList));
    }

    /**
     * 获取用户拥有的叶子结点分类id
     *
     * @return 用户拥有的叶子结点分类id
     */
    public List<Long> leafCategoryHandleByCategoryIds() {
        List<Long> userCategoryIds = categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        if (CollUtil.isNotEmpty(userCategoryIds)) {
            return baseMapper.leafCategoryHandleByCategoryIds(userCategoryIds);
        }
        return CollUtil.newArrayList();
    }

    public List<DownListVo> getSubCategories(Long categoryId) {
        return baseMapper.getSubCategories(categoryId, SecurityUtil.getUser().getOrgId());
    }
}
