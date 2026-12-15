package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.co.dao.CoPublicDocCategoryMapper;
import com.huake.erp.co.entity.CoPublicDocCategory;
import com.huake.erp.co.entity.CoPublicDocCategoryRelated;
import com.huake.erp.co.entity.CoPublicDocument;
import com.huake.erp.co.vo.req.CoPublicDocCategorySelVo;
import com.huake.erp.co.vo.resp.CoPublicDocCategoryDetailVo;
import com.huake.erp.co.vo.resp.CoPublicDocCategoryPageVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.msg.PopErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.DocCategoryAuthorize;
import com.huake.erp.model.system.enums.DocCategoryAuthTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.DocCategoryAuthUpsertVo;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.DocCategoryAuthRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.DocCategoryAuthorizeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 公共文档分类表(CoPublicDocCategory)表服务实现类
 *
 * @author kimi
 * @since 2023-11-21
 */
@Service
@Slf4j
public class CoPublicDocCategoryService extends ServiceImpl<CoPublicDocCategoryMapper, CoPublicDocCategory> {
    @Resource
    private DocCategoryAuthorizeService authorizeService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private CoPublicDocCategoryRelatedService relatedService;
    @Resource
    private CoPublicDocumentService documentService;
    @Resource
    private SysCodeRuleBillService codeRuleService;
    @Resource
    private I18nConverter i18nConverter;

    public BaseResult<List<SysUserListVo>> creates() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(baseMapper.creates(user.getOrgId(),
                SecurityUtil.getUser().isOrgGeneralManager() ? null
                        : authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY)));
    }

    /**
     * 通过ID查询单条数据
     *
     * @param categoryId 主键
     * @return 实例对象'
     * ]
     */
    public BaseResult<CoPublicDocCategoryDetailVo> categoryDetail(Long categoryId) {
        log.info("get public doc category detail by id:{}", categoryId);
        CoPublicDocCategory coPublicDocCategory = baseMapper.getCategoryById(categoryId);
        // 分类属于其它组织时按无数据处理，避免用其它组织的id查看分类
        if (Objects.isNull(coPublicDocCategory) || !Objects.equals(coPublicDocCategory.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        CoPublicDocCategoryDetailVo coPublicDocCategoryDetailVo = new CoPublicDocCategoryDetailVo();
        DocCategoryAuthRespVo docCategoryAuthRespVo = authorizeService.selectCategoryAuth(categoryId, DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY.getType());
        if (Objects.nonNull(docCategoryAuthRespVo)) {
            coPublicDocCategory.setUserIds(docCategoryAuthRespVo.getUsers().stream().map(SysUserListVo::getUserId).toList());
            coPublicDocCategory.setDeptIds(docCategoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList());
            coPublicDocCategoryDetailVo.setAuthResp(docCategoryAuthRespVo);
        }
        coPublicDocCategoryDetailVo.setCategory(coPublicDocCategory);
        return BaseResult.ofSuccess(coPublicDocCategoryDetailVo);
    }

    /**
     * 分页查询
     *
     * @return 查询结果
     */
    public Page<CoPublicDocCategoryPageVo> page(CoPublicDocCategorySelVo selVo) {
        log.info("get public doc category page by selVo:{}", selVo);
        Page<CoPublicDocCategoryPageVo> page = new Page<>(selVo.getPageNum(), selVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> userAuthCategoryIds = user.isOrgGeneralManager() ? null
                : authorizeService.selectCategoryObjIds(CollUtil.toList(selVo.getParentId()),
                DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY);
        log.info("userAuthCategoryIds:{}", userAuthCategoryIds);
        selVo.setCategoryIds(userAuthCategoryIds);
        if (CollUtil.isEmpty(userAuthCategoryIds) && !user.isOrgGeneralManager()) {
            return page;
        }
        page = baseMapper.page(selVo, page);
        List<CoPublicDocCategoryPageVo> records = page.getRecords();
        if (CollUtil.isEmpty(records)) {
            return page;
        }
        Map<Long, DocCategoryAuthRespVo> authRespVoMap = authorizeService.selectCategoryAuth(records.stream()
                .map(CoPublicDocCategoryPageVo::getCategoryId).toList(), DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY.getType());
        String all = i18nConverter.convertConstant(CommonConstants.ALL, UserLocaleContextHolder.getLocale());
        records.forEach(r -> {
            DocCategoryAuthRespVo docCategoryAuthRespVo = authRespVoMap.get(r.getCategoryId());
            if (Objects.isNull(docCategoryAuthRespVo)) {
                r.setAuthDeptName(all);
                r.setAuthUserName(all);
                return;
            }
            r.setAuthUserName(docCategoryAuthRespVo.getAuthUserName());
            r.setAuthDeptName(docCategoryAuthRespVo.getAuthDeptName());
            if (CollUtil.isNotEmpty(docCategoryAuthRespVo.getUsers())) {
                r.setUserIds(docCategoryAuthRespVo.getUsers().stream().map(SysUserListVo::getUserId).toList());
            }
            if (CollUtil.isNotEmpty(docCategoryAuthRespVo.getDepts())) {
                r.setDeptIds(docCategoryAuthRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList());
            }
        });
        // 设置父类类目
        setParentName(records, user);
        return page;
    }

    /**
     * 设置父类类目信息
     *
     * @param records 信息
     * @param user
     */
    private void setParentName(List<CoPublicDocCategoryPageVo> records, SecurityUserInfo user) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> categoryIds = records.stream()
                .map(CoPublicDocCategoryPageVo::getParentId).toList();
        List<CoPublicDocCategory> coDocumentCategories = listByIds(categoryIds);
        Map<Long, String> catetoryMap = coDocumentCategories.stream().collect(Collectors.toMap(
                CoPublicDocCategory::getCategoryId,
                CoPublicDocCategory::getCategoryCnName
        ));
        String publicDocName = i18nConverter.convertConstant(CommonConstants.PUBLIC_DOCUMENTS, UserLocaleContextHolder.getLocale());
        for (CoPublicDocCategoryPageVo r : records) {
            r.setParentName(catetoryMap.getOrDefault(r.getParentId(), publicDocName));
        }
    }


    /**
     * @return 查询公共文档分类树形
     */
    public BaseResult<List<CoPublicDocCategory>> tree() {
        log.info("get public doc category tree");
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> authCategoryIds = authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY);
        if (!SecurityUtil.getUser().isOrgGeneralManager() && CollUtil.isEmpty(authCategoryIds)) {
            return BaseResult.ofSuccess();
        }
        List<CoPublicDocCategory> categorys = list(new LambdaQueryWrapper<CoPublicDocCategory>()
                .select(CoPublicDocCategory::getCategoryId, CoPublicDocCategory::getCategoryCnName,
                        CoPublicDocCategory::getParentId, CoPublicDocCategory::getSort)
                .eq(CoPublicDocCategory::getOrgId, user.getOrgId())
                .in(!SecurityUtil.getUser().isOrgGeneralManager(), CoPublicDocCategory::getCategoryId, authCategoryIds)
                .orderByAsc(CoPublicDocCategory::getParentId).orderByAsc(CoPublicDocCategory::getSort)
        );
        return BaseResult.ofSuccess(categorys);

    }

    /**
     * 新增数据
     *
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(CoPublicDocCategory category) {
        log.info("insert public doc category by category:{}", category);
        BaseResult<Object> result = checkCategory(category);
        if (Boolean.FALSE.equals(result.isSuccess())) {
            return result;
        }
        category.setOrgId(SecurityUtil.getUser().getOrgId());
        category.setCategoryId(IdWorker.getId());

        SecurityUserInfo user = SecurityUtil.getUser();
            category.setCategoryCode(codeRuleService.getCodeAndValidRepeat(
                    new GeneratorCodeParamVo(SysRuleBillCodeEnum.PUBLIC_DOC_CATEGORY,
                            BizSourceBillTypeEnum.PUBLIC_DOCUMENT_CATEGORY, category.getCategoryId(),
                            category.getCategoryCode(), user.getOrgId(), user.getTenantId())));

        // 获取父分类中最大的子分类信息
        Integer maxSort = baseMapper.getMaxSortByParentId(category.getParentId(), SecurityUtil.getUser().getOrgId());
        category.setSort(ObjectUtil.defaultIfNull(maxSort, NumberConstants.ZERO) + NumberConstants.ONE);
        save(category);
        buildCategoryAuth(category);
        return BaseResult.ofSuccess();
    }

    /**
     * 新增分类数据校验
     *
     * @param category 分类信息
     * @return 是否有误
     */
    private BaseResult<Object> checkCategory(CoPublicDocCategory category) {
        log.info("check public doc category by category:{}", category);
        if (!NumberUtil.equals(NumberConstants.LONG_ZERO, category.getParentId())) {
            // 判断父级分类是否存在
            CoPublicDocCategory parent = baseMapper.selectById(category.getParentId());
            if (Objects.isNull(parent)
                    || !NumberUtil.equals(parent.getOrgId(), SecurityUtil.getUser().getOrgId())) {
                return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_PARENT_NOT_EXISTS);
            }
            //判断是否拥有父分类权限
            if (!Objects.equals(category.getParentId(), NumberConstants.LONG_ZERO)
                    && Boolean.FALSE.equals(authorizeService.checkCateGoryAuth(CollUtil.toList(category.getParentId()),
                    DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY))) {
                return BaseResult.ofFail(CoErrorCode.NO_AUTH_PARENT_CATEGORY);
            }
            checkSelAuth(CollUtil.toList(category.getParentId()), category.getUserIds(), category.getDeptIds());
            // 判断父级分类级数 3级及以上不能添加
            int parentNodeSeries = baseMapper.selectParentNodeSeries(category.getParentId());
            if ((Objects.isNull(parentNodeSeries) ? 0 : parentNodeSeries) >= NumberConstants.THREE) {
                return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_SUPERIOR_THREE);
            }
        }
        // 判断同一父文档分类下的名称是否有存在
        LambdaQueryWrapper<CoPublicDocCategory> lambdaQueryWrapper = new LambdaQueryWrapper<CoPublicDocCategory>()
                .eq(CoPublicDocCategory::getParentId, category.getParentId())
                .eq(CoPublicDocCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(CoPublicDocCategory::getCategoryCnName, category.getCategoryCnName());
        long count = count(lambdaQueryWrapper);
        if (count > 0) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_NAME_REPEAT);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 修改数据
     *
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> update(CoPublicDocCategory category) {
        log.info("update public doc category by category:{}", category);
        BaseResult<Object> result = checkEditCategory(category);
        if (Boolean.FALSE.equals(result.isSuccess())) {
            return result;
        }
        updateById(category);
        buildCategoryAuth(category);
        return BaseResult.ofSuccess();
    }

    private void buildCategoryAuth(CoPublicDocCategory category) {
        DocCategoryAuthUpsertVo authUpsertVo = new DocCategoryAuthUpsertVo();
        authUpsertVo.setObjType(DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY.getType());
        authUpsertVo.setObjIds(CollUtil.newArrayList(category.getCategoryId()));
        authUpsertVo.setUserIds(category.getUserIds());
        authUpsertVo.setDeptIds(category.getDeptIds());
        authorizeService.categoryAuth(authUpsertVo);
    }

    /**
     * 校验修改数据
     *
     * @param category 修改的数据
     * @return 是否修成功
     */
    private BaseResult<Object> checkEditCategory(CoPublicDocCategory category) {
        log.info("check edit public doc category:{}", category);
        //判断是否拥有当前分类权限
        if (Boolean.FALSE.equals(authorizeService.checkCateGoryAuth(CollUtil.toList(category.getCategoryId()),
                DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY))) {
            return BaseResult.ofFail(CoErrorCode.CATEGORY_NOT_AUTH);
        }
        if (!Objects.equals(category.getParentId(), NumberConstants.LONG_ZERO) &&
                Boolean.FALSE.equals(authorizeService.checkCateGoryAuth(CollUtil.toList(category.getParentId()),
                        DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY))) {
            return BaseResult.ofFail(CoErrorCode.NO_AUTH_PARENT_CATEGORY);
        }
        checkSelAuth(CollUtil.toList(category.getParentId()), category.getUserIds(), category.getDeptIds());
        // 判断当前类目是否存在
        CoPublicDocCategory currentCategory = getById(category.getCategoryId());
        if (Objects.isNull(currentCategory)
                || !NumberUtil.equals(currentCategory.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_NOT_EXISTS);
        }
        // 判断分类是否是自己的下级分类
        List<CoPublicDocCategory> categories = selectSubordinateCategory(Collections.singletonList(category.getCategoryId()));
        if (categories.stream().anyMatch(c ->
                NumberUtil.equals(c.getCategoryId(), category.getParentId()))) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_PARENT_NOT_SELF);
        }

        // 判断父节点下的名称是否有重复的
        LambdaQueryWrapper<CoPublicDocCategory> lambdaQueryWrapper =
                new LambdaQueryWrapper<CoPublicDocCategory>()
                        .eq(CoPublicDocCategory::getParentId, category.getParentId())
                        .eq(CoPublicDocCategory::getCategoryCnName, category.getCategoryCnName().trim())
                        .ne(Objects.nonNull(category.getCategoryId()),
                                CoPublicDocCategory::getCategoryId, category.getCategoryId());
        long count = count(lambdaQueryWrapper);
        if (count > 0) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_NAME_REPEAT);
        }

        // 父节点不为根节点(0)需要做的判断
        if (!NumberUtil.equals(category.getParentId(), NumberConstants.LONG_ZERO)
                && !NumberUtil.equals(category.getParentId(), currentCategory.getParentId())) {
            return checkEditNotRootCategory(category);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验非跟目录的类目信息
     *
     * @param category 文档类目信息
     * @return 是否有错
     */
    private BaseResult<Object> checkEditNotRootCategory(CoPublicDocCategory category) {
        log.info("check no root public doc category by category:{}", category);
        // 判断父节点信息
        // 1、判断上级存在的深度 + 下级存在的深度 是否大于3级
        Integer parentNodeSeries = baseMapper.selectParentNodeSeries(category.getParentId());
        // 获取下级深度
        Integer subordinateSeries = baseMapper.selectSubordinateSeries(category.getCategoryId());
        if ((Objects.nonNull(parentNodeSeries) ? parentNodeSeries : 0)
                + (Objects.nonNull(subordinateSeries) ? subordinateSeries : 0) >= NumberConstants.THREE) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_SUPERIOR_THREE);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 查询下级分类
     *
     * @param categoryIds 分类id集合
     * @return 分类信息
     */
    public List<CoPublicDocCategory> selectSubordinateCategory(List<Long> categoryIds) {
        return baseMapper.selectSubordinateCategory(categoryIds);
    }

    /**
     * 查询上级分类
     *
     * @return 分类信息
     */
    public List<CoPublicDocCategory> selectParentCategory(Collection<Long> categoryIds) {
        return baseMapper.selectParentCategory(categoryIds);
    }

    /**
     * 通过主键删除数据
     *
     * @param idList 主键
     * @return 是否成功
     */

    public BaseResult<Object> delete(List<Long> idList) {
        log.info("delete public doc category by idList:{}", idList);
        BaseResult<Object> result = checkDeleteData(idList);
        if (Boolean.FALSE.equals(result.isSuccess())) {
            return result;
        }
        this.removeByIds(idList);
        authorizeService.remove(new LambdaQueryWrapper<DocCategoryAuthorize>()
                .in(DocCategoryAuthorize::getObjId, idList)
                .eq(DocCategoryAuthorize::getObjType, DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY.getType())
                .eq(DocCategoryAuthorize::getOrgId, SecurityUtil.getUser().getOrgId()));
        return BaseResult.ofSuccess();
    }

    /**
     * 删除文档分类校验
     *
     * @param categoryIds 类目id集合
     * @return 是否有错
     */
    private BaseResult<Object> checkDeleteData(List<Long> categoryIds) {
        log.info("check delete public doc category by categoryIds:{}", categoryIds);
        //判断是否拥有当前分类权限
        if (Boolean.FALSE.equals(authorizeService.checkCateGoryAuth(categoryIds, DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY))) {
            return BaseResult.ofFail(CoErrorCode.NO_AUTH_PARENT_CATEGORY);
        }
        //1.判断是否被删除
        List<CoPublicDocCategory> documentCategories = listByIds(categoryIds);
        if (!NumberUtil.equals(documentCategories.size(), categoryIds.size())) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_EXISTS_UNKNOWN_CATEGORY_NOT_DELETE);
        }
        //2.判断分类是否存在文档
        long documentCount = relatedService.count(new LambdaQueryWrapper<CoPublicDocCategoryRelated>()
                .in(CoPublicDocCategoryRelated::getCategoryId, categoryIds));
        if (documentCount > 0) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_EXISTS_DOCUMENT_NOT_DELETE);
        }
        //3.判断是否存在下级分类
        List<CoPublicDocCategory> categories = selectSubordinateCategory(categoryIds);
        categories = categories.stream().filter(category -> !categoryIds.contains(category.getCategoryId()))
                .toList();
        if (CollUtil.isNotEmpty(categories)) {
            return BaseResult.ofFail(CoErrorCode.CO_CATEGORY_EXISTS_CHILD_CATEGORY_NOT_DELETE);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取所有子级分类
     *
     * @param categoryId 分类id
     * @return 子级分类id
     */
    public List<Long> selectSubordinateCategoryIds(Long categoryId) {
        if (Objects.isNull(categoryId)) {
            return Lists.newArrayList();
        }
        List<CoPublicDocCategory> categories = selectSubordinateCategory(Collections.singletonList(categoryId));
        return categories.stream().map(CoPublicDocCategory::getCategoryId).toList();
    }

    public BaseResult<DocCategoryAuthRespVo> selectSpecificCategoryAuth(List<Long> categoryIds) {
        log.info("select specific category auth by categoryIds:{}", categoryIds);
        SysUserReqVo reqVo = new SysUserReqVo();
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        reqVo.setUserStatus(EnableDisableEnum.ENABLE.getValue());
        DocCategoryAuthRespVo allAuth = new DocCategoryAuthRespVo(sysUserQueryService.selectUserList(reqVo), deptService.getOrgDeptListVo());
        if (CollUtil.isEmpty(categoryIds) || categoryIds.stream().anyMatch(c -> Objects.equals(c, NumberConstants.LONG_ZERO))) {
            return BaseResult.ofSuccess(allAuth);
        }
        //查询所有父节点信息
        List<CoPublicDocCategory> parentCategorys = selectParentCategory(categoryIds);
        Map<Long, CoPublicDocCategory> parentCategorysMap = parentCategorys.stream()
                .collect(Collectors.toMap(CoPublicDocCategory::getCategoryId, Function.identity(), (p1, p2) -> p1));
        //查出所有父节点的授权信息
        Map<Long, DocCategoryAuthRespVo> parentCategorysAuthMap = authorizeService.selectCategoryAuth(parentCategorys
                .stream().map(CoPublicDocCategory::getCategoryId).toList(), DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY.getType());
        if (CollUtil.isEmpty(parentCategorysAuthMap)) {
            return BaseResult.ofSuccess(allAuth);
        }
        List<SysUserListVo> users = Lists.newArrayList();
        List<SysDeptListVo> depts = Lists.newArrayList();
        boolean isRoot = Boolean.FALSE;
        //找出每个分类的第一个授权信息不为空的父节点数据
        for (Long c : categoryIds) {
            DocCategoryAuthRespVo authRespVo = getAuthRespVo(parentCategorysMap, parentCategorysAuthMap, c);
            if (CollUtil.isEmpty(authRespVo.getUsers()) && CollUtil.isEmpty(authRespVo.getDepts())) {
                isRoot = Boolean.TRUE;
                break;
            }
            users.addAll(authRespVo.getUsers());
            depts.addAll(authRespVo.getDepts());

        }
        if (Boolean.TRUE.equals(isRoot)) {
            return BaseResult.ofSuccess(allAuth);
        }
        return BaseResult.ofSuccess(new DocCategoryAuthRespVo(users.stream().distinct().toList(), depts.stream().distinct().toList()));
    }

    public DocCategoryAuthRespVo getAuthRespVo(Map<Long, CoPublicDocCategory> parentCategorysMap,
                                               Map<Long, DocCategoryAuthRespVo> parentCategorysAuthMap,
                                               Long c) {
        if (Objects.equals(c, NumberConstants.LONG_ZERO)) {
            return new DocCategoryAuthRespVo(Lists.newArrayList(), Lists.newArrayList());
        }
        CoPublicDocCategory category = parentCategorysMap.get(c);
        if (Objects.isNull(category)) {
            throw new ServiceException(CoErrorCode.CATEGORY_NOT_EXISTS);
        }

        return ObjectUtil.defaultIfNull(parentCategorysAuthMap.get(c), getAuthRespVo(parentCategorysMap,
                parentCategorysAuthMap, category.getParentId()));
    }

    /**
     * 校验所选权限是否在父节点权限范围内
     *
     * @param categoryIds 父节点
     * @param userIds     授权用户id
     * @param deptIds     授权部门id
     */
    public void checkSelAuth(List<Long> categoryIds, List<Long> userIds, List<Long> deptIds) {
        log.info("check sel auth by categoryIds:{}, userIds:{}, deptIds:{}", categoryIds, userIds, deptIds);
        if (CollUtil.isEmpty(userIds) && CollUtil.isEmpty(deptIds)) {
            return;
        }
        DocCategoryAuthRespVo categoryAuth = selectSpecificCategoryAuth(categoryIds).getData();
        if (Objects.isNull(categoryAuth) || (CollUtil.isEmpty(categoryAuth.getUsers()) && CollUtil.isEmpty(categoryAuth.getDepts()))) {
            return;
        }
        if (CollUtil.isNotEmpty(userIds) && CollUtil.isNotEmpty(categoryAuth.getUsers())
                && !CollUtil.containsAll(categoryAuth.getUsers().stream().map(SysUserListVo::getUserId).toList(), userIds)) {
            throw new ServiceException(CoErrorCode.CATEGORY_AUTH_CHANGED);
        }
        if (CollUtil.isNotEmpty(deptIds) && CollUtil.isNotEmpty(categoryAuth.getDepts())
                && !CollUtil.containsAll(categoryAuth.getDepts().stream().map(SysDeptListVo::getDeptId).toList(), deptIds)) {
            throw new ServiceException(CoErrorCode.CATEGORY_AUTH_CHANGED);
        }
    }

    private static void subordinateCategoryCheck(List<Long> userIds,
                                                 Map<Long, List<Long>> userIdMapByDeptIds,
                                                 StringBuilder categoryMsg,
                                                 Map<Long, CoPublicDocCategory> subordinateCategoryMap,
                                                 Map<Long, DocCategoryAuthRespVo> subordinateAuthMap) {
        for (Long c : subordinateAuthMap.keySet()) {
            DocCategoryAuthRespVo subordinateAuth = subordinateAuthMap.get(c);
            if (Objects.isNull(subordinateAuth)) {
                continue;
            }
            List<SysUserListVo> users = subordinateAuth.getUsers();
            List<SysDeptListVo> depts = subordinateAuth.getDepts();
            //如果子节点的授权范围为空，则不校验
            if (CollUtil.isEmpty(users) && CollUtil.isEmpty(depts)) {
                continue;
            }
            //获取子节点的授权用户id
            Set<Long> subordinateUserIds = CollUtil.newHashSet();
            if (CollUtil.isNotEmpty(users)) {
                subordinateUserIds.addAll(new ArrayList<>(users.stream().map(SysUserListVo::getUserId).toList()));
            }
            //如果子节点授权部门不为空，则将其所属部门的员工id也加入到授权用户id中
            if (CollUtil.isNotEmpty(depts)) {
                subordinateUserIds.addAll(MapUtil.valuesOfKeys(userIdMapByDeptIds, depts.stream().map(SysDeptListVo::getDeptId)
                        .iterator()).stream().filter(CollUtil::isNotEmpty).flatMap(Collection::stream).collect(Collectors.toSet()));
            }
            //如果子节点的最终可见用户id不为空，则校验是否与分类可见用户id是否有交集
            if (CollUtil.isNotEmpty(subordinateUserIds) && !CollUtil.containsAny(userIds, subordinateUserIds)) {
                categoryMsg.append(subordinateCategoryMap.get(c).getCategoryCnName()).append(",");
            }
        }
    }

    public BaseResult<Object> checkChildNode(CoPublicDocCategory category) {
        log.info("check child node by category:{}", category);
        List<Long> deptIds = category.getDeptIds();
        List<Long> userIds = category.getUserIds();
        if (CollUtil.isEmpty(userIds) && CollUtil.isEmpty(deptIds)) {
            DocCategoryAuthRespVo respVo = selectSpecificCategoryAuth(Collections.singletonList(category.getParentId())).getData();
            if (Objects.isNull(respVo)) {
                return BaseResult.ofSuccess();
            }
            userIds = CollUtil.newArrayList(respVo.getUsers().stream().map(SysUserListVo::getUserId).toList());
            deptIds = CollUtil.newArrayList(respVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList());
        }
        //查询组织所有员工，以部门分组
        Map<Long, List<Long>> userIdMapByDeptIds = sysUserQueryService.getUserIdMapGroupByDeptIds();
        if (CollUtil.isNotEmpty(deptIds)) {
            userIds.addAll((MapUtil.valuesOfKeys(userIdMapByDeptIds, deptIds.stream()
                            .iterator()).stream().filter(Objects::nonNull)
                    .flatMap(Collection::stream).collect(Collectors.toSet())));
        }
        if (CollUtil.isEmpty(userIds)) {
            return BaseResult.ofSuccess();
        }
        StringBuilder categoryMsg = new StringBuilder();
        StringBuilder docMsg = new StringBuilder();
        //获取所有子节点
        List<CoPublicDocCategory> publicDocCategories = selectSubordinateCategory(Collections.singletonList(category.getCategoryId()));
        //子节点转Map
        Map<Long, CoPublicDocCategory> subordinateCategoryMap = publicDocCategories.stream()
                .collect(Collectors.toMap(CoPublicDocCategory::getCategoryId, Function.identity()));
        List<Long> subordinateIds = new ArrayList<>(publicDocCategories.stream()
                .map(CoPublicDocCategory::getCategoryId).filter(c -> !Objects.equals(c, category.getCategoryId())).toList());
        Map<Long, DocCategoryAuthRespVo> subordinateAuthMap =
                authorizeService.selectCategoryAuth(subordinateIds, DocCategoryAuthTypeEnum.PUBLIC_DOC_CATEGORY.getType());
        if (MapUtil.isNotEmpty(subordinateAuthMap)) {
            subordinateCategoryCheck(userIds, userIdMapByDeptIds, categoryMsg, subordinateCategoryMap, subordinateAuthMap);
        }
        //获取所有下挂文档
        //获取需要改的分类下所有文档
        List<Long> allCategoryIds = CollUtil.toList(category.getCategoryId());
        if (CollUtil.isNotEmpty(subordinateIds)) {
            allCategoryIds.addAll(subordinateIds);
        }
        List<CoPublicDocCategoryRelated> docCategoryRelateds = relatedService.list(new LambdaQueryWrapper<CoPublicDocCategoryRelated>()
                .in(CoPublicDocCategoryRelated::getCategoryId, allCategoryIds));
        if (CollUtil.isEmpty(docCategoryRelateds)) {
            return BaseResult.ofSuccess();
        }
        //转成map
        List<Long> docIds = docCategoryRelateds.stream().map(CoPublicDocCategoryRelated::getDocumentId).toList();
        // 查询即将被移动的文档
        List<CoPublicDocument> coPublicDocuments = documentService.listByIds(docIds);
        if (CollUtil.isNotEmpty(coPublicDocuments)) {
            docCheck(userIds, userIdMapByDeptIds, docMsg, docIds, coPublicDocuments);
        }
        StringBuilder popMsg = new StringBuilder();
        if (!categoryMsg.isEmpty()) {
            popMsg.append("子分类【").append(categoryMsg.deleteCharAt(categoryMsg.length() - 1)).append("】");
        }
        if (!popMsg.isEmpty() && !docMsg.isEmpty()) {
            popMsg.append("\r\n").append("文档【").append(docMsg.deleteCharAt(docMsg.length() - 1)).append("】");
        } else if (!docMsg.isEmpty()) {
            popMsg.append("文档【").append(docMsg.deleteCharAt(docMsg.length() - 1)).append("】");
        }
        if (!popMsg.isEmpty()) {
            return BaseResult.ofFail(PopErrorCode.DOCUMENT_WILL_NOT_AUTH_USER.getCode(),
                    popMsg + PopErrorCode.DOCUMENT_WILL_NOT_AUTH_USER.getMessage());
        }
        return BaseResult.ofSuccess();
    }

    private void docCheck(List<Long> userIds, Map<Long, List<Long>> userIdMapByDeptIds, StringBuilder docMsg,
                          List<Long> docIds, List<CoPublicDocument> publicDocuments) {
        //转成map
        Map<Long, CoPublicDocument> documentMap = publicDocuments.stream().collect(Collectors.toMap(CoPublicDocument::getDocumentId, p -> p));
        //查询文档原来的权限范围（不包含继承父极权限的文档）
        Map<Long, DocCategoryAuthRespVo> docAuthRespVoMap = authorizeService.selectCategoryAuth(docIds,
                DocCategoryAuthTypeEnum.PUBLIC_DOC.getType());
        if (MapUtil.isNotEmpty(docAuthRespVoMap)) {
            //便利校验每个单独授权的文档
            for (Long docId : docAuthRespVoMap.keySet()) {
                //获取文档的授权范围
                DocCategoryAuthRespVo docAuth = docAuthRespVoMap.get(docId);
                if (Objects.isNull(docAuth)) {
                    continue;
                }
                List<SysUserListVo> users = docAuth.getUsers();
                List<SysDeptListVo> depts = docAuth.getDepts();
                //如果文档的授权范围为空，则不校验
                if (CollUtil.isEmpty(users) && CollUtil.isEmpty(depts)) {
                    continue;
                }
                //获取文档的授权用户id
                Set<Long> docUserIds = CollUtil.newHashSet();
                if (CollUtil.isNotEmpty(users)) {
                    docUserIds.addAll(new ArrayList<>(users.stream().map(SysUserListVo::getUserId).toList()));
                }
                //如果文档授权部门不为空，则将其所属部门的员工id也加入到授权用户id中
                if (CollUtil.isNotEmpty(depts)) {
                    docUserIds.addAll(MapUtil.valuesOfKeys(userIdMapByDeptIds, depts.stream().map(SysDeptListVo::getDeptId)
                            .iterator()).stream().filter(CollUtil::isNotEmpty).flatMap(Collection::stream).collect(Collectors.toSet()));
                }
                //如果文档的最终可见用户id不为空，则校验是否与分类可见用户id是否有交集
                if (CollUtil.isNotEmpty(docUserIds) && !CollUtil.containsAny(userIds, docUserIds)) {
                    docMsg.append(documentMap.get(docId).getName()).append(",");
                }
            }
        }
    }
}
