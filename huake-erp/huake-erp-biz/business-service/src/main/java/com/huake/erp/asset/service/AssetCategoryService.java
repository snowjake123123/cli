package com.huake.erp.asset.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.dao.AssetCategoryMapper;
import com.huake.erp.asset.entity.AssetCategory;
import com.huake.erp.asset.enums.AssetCategoryHostTypeEnum;
import com.huake.erp.asset.vo.req.AssetCategoryPageVo;
import com.huake.erp.asset.vo.req.AssetCategoryQueryVo;
import com.huake.erp.asset.vo.req.AssetCategoryReqVo;
import com.huake.erp.asset.vo.resp.AssetCategoryResp;
import com.huake.erp.asset.vo.resp.AssetCategoryTreeResp;
import com.huake.erp.asset.vo.resp.AssetCategoryVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.CategoryVisibleStateEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.AssetErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.SortVO;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 资产分类 服务实现类
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Slf4j
@Service
public class AssetCategoryService extends ServiceImpl<AssetCategoryMapper, AssetCategory> implements IService<AssetCategory> {

    /**
     * 分类最大层级（ProductCategoryService.MAXIMUM_LEVEL 为 private，资产侧自建）
     */
    private static final int MAXIMUM_LEVEL = 3;
    private static final Long ROOT_PARENT_ID = NumberConstants.LONG_ZERO;
    private static final String STATUS_COLUMN = "status";
    private static final String DESC = "desc";
    private static final String CATEGORY_PATH_SEPARATOR = "/";
    /**
     * 一级分类的上级展示名（对齐产品分类 parent_id=0 时给「产品目录」的口径）
     */
    private static final String ROOT_PARENT_NAME = "资产目录";

    private static final Comparator<AssetCategory> SIBLING_COMPARATOR = Comparator
            .comparing(AssetCategory::getSort, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(AssetCategory::getCreateTime, Comparator.nullsLast(Comparator.naturalOrder()));

    @Resource
    private DocCategoryAuthorizeService categoryAuthorizeService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private AssetCategoryRelService categoryRelService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 分类树（按分类授权可见集过滤，全状态返回、由 status 区分启用停用，assetCount 含子树；
     * settingUp 只决定「未分组」的去留，见 listManageCategories）
     *
     * @param settingUp 未分组可见性，见 CategoryVisibleStateEnum：0=不显示，1=有数据才显示，2/不传=恒显示
     * @return 树根集合
     */
    public BaseResult<List<AssetCategoryTreeResp>> getCategoryTree(Integer settingUp) {
        List<AssetCategory> categories = listManageCategories(settingUp);
        if (CollUtil.isEmpty(categories)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        Map<Long, AssetCategory> categoryMap = toMap(categories);
        Map<Long, List<AssetCategory>> childMap = childMap(categories);
        Map<Long, Integer> refCountMap = categoryRelService.countGroupByCategory(categoryMap.keySet(),
                AssetCategoryHostTypeEnum.ASSET_INFO.getValue());
        List<AssetCategoryTreeResp> roots = categories.stream()
                .filter(category -> isRoot(category.getParentId()) || !categoryMap.containsKey(category.getParentId()))
                .map(category -> buildTreeNode(category, childMap, refCountMap, NumberConstants.ONE))
                .toList();
        return BaseResult.ofSuccess(roots);
    }

    /**
     * 分类分页（设置弹窗右侧列表，与 1.1 树同一取数口径：同一个 settingUp 语义、同样全状态返回，
     * 启停筛选走 statusList；不传时两处都是「未分组」恒出现，天然一致）
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    public BaseResult<Page<AssetCategoryResp>> getCategoryPage(AssetCategoryPageVo pageVo) {
        Page<AssetCategoryResp> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        List<AssetCategory> categories = listManageCategories(pageVo.getSettingUp());
        if (CollUtil.isEmpty(categories)) {
            return BaseResult.ofSuccess(page);
        }
        Map<Long, AssetCategory> categoryMap = toMap(categories);
        List<AssetCategoryResp> respList = categories.stream()
                .map(category -> toResp(category, categoryMap))
                .filter(resp -> matchFilter(resp, pageVo))
                .sorted(buildComparator(pageVo.getSorts()))
                .toList();
        Page<AssetCategoryResp> resultPage = PageUtil.getPage(respList, pageVo.getPageNum(), pageVo.getPageSize());
        fillUserNameAndAuth(resultPage.getRecords(), categoryMap);
        return BaseResult.ofSuccess(resultPage);
    }

    /**
     * 子级下拉
     *
     * @param queryVo 入参
     * @return 直接子级
     */
    public BaseResult<List<AssetCategoryVo>> getSubCategoryList(AssetCategoryQueryVo queryVo) {
        Long parentId = normalizeParentId(queryVo.getParentId());
        List<AssetCategory> categories = listVisibleCategories(queryVo.getEnableOnly());
        if (CollUtil.isEmpty(categories)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        Map<Long, AssetCategory> categoryMap = toMap(categories);
        int level = ObjectUtil.defaultIfNull(queryVo.getLevel(), NumberConstants.ZERO) > NumberConstants.ZERO
                ? queryVo.getLevel() : parentLevel(parentId, categoryMap) + NumberConstants.ONE;
        List<AssetCategoryVo> voList = categories.stream()
                .filter(category -> Objects.equals(normalizeParentId(category.getParentId()), parentId))
                .sorted(SIBLING_COMPARATOR)
                .map(category -> toVo(category, level))
                .toList();
        return BaseResult.ofSuccess(voList);
    }

    /**
     * 分类详情（含授权回显）
     *
     * @param categoryId 分类id
     * @return 详情
     */
    public BaseResult<AssetCategoryResp> getCategoryDetail(Long categoryId) {
        if (ObjectUtil.isEmpty(categoryId)) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_ID_NOT_NULL);
        }
        List<AssetCategory> categories = listVisibleCategories(null);
        Map<Long, AssetCategory> categoryMap = toMap(categories);
        AssetCategory category = categoryMap.get(categoryId);
        if (Objects.isNull(category)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        AssetCategoryResp resp = toResp(category, categoryMap);
        fillUserNameAndAuth(CollUtil.toList(resp), categoryMap);
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 新增分类（分类编号可手填、不填由编码规则取号）。校验顺序：上级可选性（越权）→ 94017 停用上级链 → 层级 → 同级重名；
     * 新增节点恒为启用，所以上级链里只要含停用节点就按 ASSET_CATEGORY_PARENT_DISABLED 阻断
     *
     * @param reqVo 入参
     * @return 新增条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insertCategory(AssetCategoryReqVo reqVo) {
        String categoryCnName = requireName(reqVo.getCategoryCnName());
        SecurityUserInfo user = SecurityUtil.getUser();
        Long parentId = normalizeParentId(reqVo.getParentId());
        Map<Long, AssetCategory> visibleMap = toMap(listVisibleCategories(null));
        List<AssetCategory> orgCategories = listOrgCategories();
        Map<Long, AssetCategory> orgMap = toMap(orgCategories);
        checkParentSelectable(parentId, visibleMap);
        checkNoDisabledAncestor(parentId, orgMap, null, Set.of());
        checkParentLevel(parentId, orgMap, NumberConstants.ONE);
        checkNameRepeat(parentId, categoryCnName, null);

        AssetCategory category = new AssetCategory();
        category.setCategoryId(IdWorker.getId());
        category.setCategoryCnName(categoryCnName);
        category.setCategoryEnName(blankToEmpty(reqVo.getCategoryEnName()));
        category.setRemark(blankToEmpty(reqVo.getRemark()));
        category.setParentId(parentId);
        category.setOrgId(user.getOrgId());
        category.setTenantId(user.getTenantId());
        category.setStatus(EnableDisableEnum.ENABLE.getValue());
        category.setIsInit(Boolean.FALSE);
        category.setSort(nextSort(parentId));
        category.setBillCode(generateBillCode(reqVo.getBillCode(), category.getCategoryId(), user));
        int rows = baseMapper.insert(category);
        saveCategoryAuth(category.getCategoryId(), reqVo);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 修改分类（编码不变，授权覆盖式保存）。校验顺序：被改节点可选性 → 上级可选性（越权）→ 防环 →
     * 94017 停用上级链 → 层级 → 同级重名；防环排在 94017 前，否则「上级选自己且祖先停用」会先报 94017，
     * 用户照提示去启用上级也修不好真正的原因。纯改名不改上级时不判 94017，历史遗留的「启用挂在停用下」不会被连带拦死
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> updateCategory(AssetCategoryReqVo reqVo) {
        if (ObjectUtil.isEmpty(reqVo.getCategoryId())) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_ID_NOT_NULL);
        }
        String categoryCnName = requireName(reqVo.getCategoryCnName());
        Map<Long, AssetCategory> visibleMap = toMap(listVisibleCategories(null));
        AssetCategory exists = visibleMap.get(reqVo.getCategoryId());
        if (Objects.isNull(exists)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        if (Boolean.TRUE.equals(exists.getIsInit())) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_INIT_FORBIDDEN);
        }
        Long parentId = normalizeParentId(reqVo.getParentId());
        checkParentSelectable(parentId, visibleMap);
        // 结构判定（停用上级链、防环、子树深度、层级）一律按组织全量：授权可以只配到中间层，用可见集既会少算层级，
        // 也会把授权外的子孙漏出防环集合，从而允许把父链接成环
        List<AssetCategory> orgCategories = listOrgCategories();
        Map<Long, AssetCategory> orgMap = toMap(orgCategories);
        Map<Long, List<AssetCategory>> childMap = childMap(orgCategories);
        checkParentNotDescendant(reqVo.getCategoryId(), parentId, childMap);
        if (Objects.equals(EnableDisableEnum.ENABLE.getValue(), exists.getStatus())
                && !Objects.equals(normalizeParentId(exists.getParentId()), parentId)) {
            checkNoDisabledAncestor(parentId, orgMap, null, Set.of());
        }
        checkParentLevel(parentId, orgMap, subtreeDepth(reqVo.getCategoryId(), childMap));
        checkNameRepeat(parentId, categoryCnName, reqVo.getCategoryId());

        AssetCategory category = new AssetCategory();
        category.setCategoryId(reqVo.getCategoryId());
        category.setCategoryCnName(categoryCnName);
        category.setCategoryEnName(blankToEmpty(reqVo.getCategoryEnName()));
        category.setRemark(blankToEmpty(reqVo.getRemark()));
        category.setParentId(parentId);
        int rows = baseMapper.updateById(category);
        saveCategoryAuth(category.getCategoryId(), reqVo);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 删除前置校验（前端点删除前先调，可删返回 ofSuccess，不可删返回阻断错误码）
     * <p>
     * 判定与 deleteCategory 完全同一套，不会出现「校验放行、删除报错」的口径漂移；
     * 阻断文案只回 code + args，中英由 I18nResponseAdvice 按请求语言环境出，后端不拼字符串。
     *
     * @param categoryIdList 分类id集合
     * @return 校验结果
     */
    public BaseResult<Object> checkDelete(List<Long> categoryIdList) {
        try {
            checkDeletable(requireDistinctIds(categoryIdList), toMap(listVisibleCategories(null)));
            return BaseResult.ofSuccess();
        } catch (ServiceException e) {
            return BaseResult.ofFailWithArgs(e.getResultCode(), e.getArgs());
        }
    }

    /**
     * 删除分类（物理删除，有下级或被引用则阻止）
     * <p>
     * 前置校验接口拦不住并发（校验后到删除之间别人可以引用该分类），这里保留同一套判定兜底。
     *
     * @param categoryIdList 分类id集合
     * @return 删除条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteCategory(List<Long> categoryIdList) {
        List<Long> ids = requireDistinctIds(categoryIdList);
        checkDeletable(ids, toMap(listVisibleCategories(null)));
        int rows = baseMapper.physicalBatchDelete(ids);
        // 授权行随分类一起清理，避免遗留脏数据
        DocCategoryAuthUpsertVo upsertVo = new DocCategoryAuthUpsertVo();
        upsertVo.setObjIds(ids);
        upsertVo.setObjType(DocCategoryAuthTypeEnum.ASSET_CATEGORY.getType());
        categoryAuthorizeService.categoryAuth(upsertVo);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 删除阻断判定，命中即抛：初始化分类 → 有下级 → 被引用（引用数按勾选分类及其全部子孙合计）。
     * 越权判定看可见集，结构与引用判定看本组织全量，否则授权外的子级会既查不出来也统计不到，
     * 删掉父级后那些子级就变成挂在已删 id 上的孤儿
     *
     * @param ids            已去重的分类id集合
     * @param visibleCategoryMap 当前可见分类id -> 分类
     */
    private void checkDeletable(List<Long> ids, Map<Long, AssetCategory> visibleCategoryMap) {
        checkOperableIds(ids, visibleCategoryMap);
        ids.forEach(id -> {
            if (Boolean.TRUE.equals(visibleCategoryMap.get(id).getIsInit())) {
                throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_INIT_FORBIDDEN);
            }
        });
        List<AssetCategory> orgCategories = listOrgCategories();
        Set<Long> idSet = new HashSet<>(ids);
        if (orgCategories.stream().anyMatch(category -> idSet.contains(normalizeParentId(category.getParentId())))) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_CHILD_EXISTS);
        }
        int refCount = categoryRelService.countReference(
                collectSelfAndDescendants(ids, childMap(orgCategories)));
        if (refCount > NumberConstants.ZERO) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_REFERENCED, refCount);
        }
    }

    /**
     * 启用/停用（停用直接级联全部下级，是否弹确认由前端自行处理，后端不做二次确认拦截）。
     * 初始化分类「未分组」不允许停用（ASSET_CATEGORY_INIT_FORBIDDEN），只允许把它从停用改回启用；
     * 停用方向还拦「本级或其下级被子树内的单据引用」（ASSET_CATEGORY_DISABLE_REFERENCED），启用方向不判引用；
     * 启用方向反过来拦：把下级单独启用而它的上级还是停用，同样造出「树上看不见、数据还在用」的半停用状态，
     * 按 ASSET_CATEGORY_PARENT_DISABLED 阻断；同一批里一起勾选启用的祖先放行
     *
     * @param reqVo 入参
     * @return 影响条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(reqVo.getStatus()))) {
            throw new ServiceException(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        List<Long> ids = requireDistinctIds(reqVo.getIdList());
        Map<Long, AssetCategory> categoryMap = toMap(listVisibleCategories(null));
        checkOperableIds(ids, categoryMap);
        boolean disable = Objects.equals(EnableDisableEnum.DISABLE.getValue(), reqVo.getStatus());
        if (disable && ids.stream().anyMatch(id -> Boolean.TRUE.equals(categoryMap.get(id).getIsInit()))) {
            // 停用方向单独拦初始化分类：1.3 业务下拉只取启用节点，未分组一停用就选不到它，标准物只能撞 94022；
            // 档案不选分类时它还是系统兜底归属（unassignedCategoryId），停用的兜底节点会让数据挂到选不中的分类上
            // 启用方向反过来放行，便于把历史脏数据里的停用未分组改回来
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_INIT_FORBIDDEN);
        }
        List<AssetCategory> orgCategories = listOrgCategories();
        List<Long> targetIds = ids;
        if (disable) {
            // 级联下级按组织全量算：只按可见集级联会漏掉授权外的子级，出现「父停用、子仍启用」的半停用状态
            targetIds = new ArrayList<>(collectSelfAndDescendants(ids, childMap(orgCategories)));
            // 停用范围会连带整棵子树，引用判定同样按子树合计（口径与删除闸门 94015 一致，只换文案方向）
            int refCount = categoryRelService.countBillReference(targetIds);
            if (refCount > NumberConstants.ZERO) {
                throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_DISABLE_REFERENCED, refCount);
            }
        } else {
            Map<Long, AssetCategory> orgMap = toMap(orgCategories);
            Set<Long> batchIds = new HashSet<>(ids);
            ids.forEach(id -> checkNoDisabledAncestor(orgMap.get(id).getParentId(), orgMap, null, batchIds));
        }
        return BaseResult.ofSuccess(baseMapper.enableOrDisable(targetIds, reqVo.getStatus(), STATUS_COLUMN));
    }

    /**
     * 拖拽排序（前端约定一次提交整棵树）：提交树的第一层按顶级分类处理，上级归 0、同级按提交顺序重排 sort，
     * 因此支持把二级拖成一级、或把某分类拖进另一分类的子级；合并后的层级超过三级按 ASSET_CATEGORY_LEVEL_OVER_LIMIT 阻断。
     * 层级/环/同父重名按组织全量校验（授权外的祖先与兄弟也计入），可见集只用于判越权；
     * 初始化分类（未分组）不能被拖成别人的子级，否则按 ASSET_CATEGORY_INIT_FORBIDDEN 阻断；
     * 启用中的分类不能挂到已停用的上级（含隔代）下，按 ASSET_CATEGORY_PARENT_DISABLED 阻断（被拖节点自身也停用时放行）。
     * 校验顺序：越权 → 停用上级链（94017）→ 层级/环 → 同父重名 → 未分组，94017 的修复指引最具体（先启用上级），放最前
     *
     * @param sortList 排序树
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> sort(List<CommonDataVo> sortList) {
        List<Long> submitIds = new ArrayList<>();
        CommonSortUtil.getCategoryIds(sortList, submitIds, NumberConstants.ZERO);
        List<Long> ids = submitIds.stream().filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofSuccess();
        }
        List<AssetCategory> categories = listVisibleCategories(null);
        Map<Long, AssetCategory> categoryMap = toMap(categories);
        if (!categoryMap.keySet().containsAll(ids)) {
            throw new ServiceException(AssetErrorCode.ASSET_DATA_AUTH_FAILED);
        }
        // 结构校验改用组织全量：授权外的祖先/兄弟不在可见集里时，合并层级会少算（该报 94013 的漏报）、
        // 同父重名会漏判，可见集只用来判越权
        List<AssetCategory> orgCategories = listOrgCategories();
        Map<Long, AssetCategory> orgMap = toMap(orgCategories);

        Map<Long, Long> newParentMap = new HashMap<>();
        Map<Long, Integer> newSortMap = new HashMap<>();
        flattenSort(sortList, orgMap, newParentMap, newSortMap);
        checkEnabledNotMovedToDisabledParent(ids, orgMap, newParentMap);
        checkMergedLevelAndCycle(ids, orgMap, newParentMap);
        checkMergedNameRepeat(orgCategories, newParentMap);
        checkInitNotReparented(ids, orgMap, newParentMap);

        List<AssetCategory> updateList = ids.stream().map(id -> {
            AssetCategory update = new AssetCategory();
            update.setCategoryId(id);
            update.setParentId(newParentMap.get(id));
            update.setSort(newSortMap.get(id));
            return update;
        }).toList();
        updateBatchById(updateList);
        return BaseResult.ofSuccess();
    }

    /**
     * 分类授权前置校验（对齐产品分类 /category/verify_auth，前端保存授权前先调它）：
     * ① 当前登录人能否操作所选分类；② 本次提交的部门/人员是否超出目标父级的授权范围；
     * ③ 子孙分类是否会因本次授权而对提交人员不可见。
     * 资产侧没有「产品手册」对等物，标准物与档案的可见性不在这里校验（本期口径）。
     * 总经理由 checkCateGoryAuth 内部放行，无需在此重复判断。
     *
     * @param reqVo 入参（categoryId 必填，parentId/deptIds/userIds 为本次要保存的授权）
     * @return 校验结果，失败时只回 code + args，文案由 I18nResponseAdvice 按请求语言环境渲染
     */
    public BaseResult<Object> verifyAuth(AssetCategoryReqVo reqVo) {
        if (ObjectUtil.isEmpty(reqVo.getCategoryId())) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_ID_NOT_NULL);
        }
        Long categoryId = reqVo.getCategoryId();
        if (Boolean.FALSE.equals(categoryAuthorizeService
                .checkCateGoryAuth(CollUtil.toList(categoryId), DocCategoryAuthTypeEnum.ASSET_CATEGORY))) {
            return BaseResult.ofFail(AssetErrorCode.ASSET_CATEGORY_VERIFY_SELF_NOT_AUTH);
        }
        DocCategoryAuthRespVo parentAuth = getAuthWithParentFallback(normalizeParentId(reqVo.getParentId()));
        if (Objects.nonNull(parentAuth)) {
            if (!withinAuth(authDeptIds(parentAuth), reqVo.getDeptIds())) {
                return BaseResult.ofFail(AssetErrorCode.ASSET_CATEGORY_VERIFY_DEPT_FAIL);
            }
            if (!withinAuth(authUserIds(parentAuth), reqVo.getUserIds())) {
                return BaseResult.ofFail(AssetErrorCode.ASSET_CATEGORY_VERIFY_USER_FAIL);
            }
        }
        List<Long> descendantIds = new ArrayList<>(listSelfAndDescendantIds(categoryId));
        descendantIds.remove(categoryId);
        String invisibleNames = collectInvisibleDescendants(descendantIds, reqVo);
        if (CharSequenceUtil.isNotEmpty(invisibleNames)) {
            return BaseResult.ofFailWithArgs(AssetErrorCode.ASSET_CATEGORY_DESCENDANT_INVISIBLE, invisibleNames);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 授权弹窗下拉（对齐产品分类 /category/drop_down）：
     * 未选分类或选到一级分类根节点时给本组织全部在职员工与部门；
     * 传具体分类则给「各所选分类自身或最近父级授权」的并集，任一分类连父级都没授权就回退全量
     *
     * @param ids 分类id集合
     * @return 员工与部门
     */
    public BaseResult<DocCategoryAuthRespVo> dropDownList(List<Long> ids) {
        SysUserReqVo reqVo = new SysUserReqVo();
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        reqVo.setUserStatus(EnableDisableEnum.ENABLE.getValue());
        DocCategoryAuthRespVo allAuth =
                new DocCategoryAuthRespVo(sysUserQueryService.selectUserList(reqVo), deptService.getOrgDeptListVo());
        if (CollUtil.isEmpty(ids) || ids.stream().anyMatch(id -> Objects.equals(id, NumberConstants.LONG_ZERO))) {
            return BaseResult.ofSuccess(allAuth);
        }
        List<SysUserListVo> userList = new LinkedList<>();
        List<SysDeptListVo> deptList = new LinkedList<>();
        for (Long id : ids) {
            DocCategoryAuthRespVo auth = getAuthWithParentFallback(id);
            if (ObjectUtil.isNull(auth)) {
                return BaseResult.ofSuccess(allAuth);
            }
            userList.addAll(auth.getUsers());
            deptList.addAll(auth.getDepts());
        }
        return BaseResult.ofSuccess(new DocCategoryAuthRespVo(userList.stream().distinct().toList(),
                deptList.stream().distinct().toList()));
    }

    /**
     * 当前登录人可见的分类集合（组织 + 分类授权 + 可选只取启用）。
     * enableOnly 是启用过滤开关，只有 1.3 业务下拉传 1；它和 1.1 树对外的 settingUp（未分组可见性）不是一回事，
     * 1.1/1.2 一律传 null 走全状态，由响应里的 status 区分启用停用
     *
     * @param enableOnly 1=只取启用，其他=全部
     * @return 分类集合
     */
    public List<AssetCategory> listVisibleCategories(Integer enableOnly) {
        SecurityUserInfo user = SecurityUtil.getUser();
        boolean onlyEnabled = Objects.equals(NumberConstants.ONE, enableOnly);
        boolean filterAuth = !user.isOrgGeneralManager();
        List<Long> visibleIds = filterAuth
                ? categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.ASSET_CATEGORY)
                : new ArrayList<>();
        LambdaQueryWrapper<AssetCategory> wrapper = new LambdaQueryWrapper<AssetCategory>()
                .eq(AssetCategory::getOrgId, user.getOrgId())
                .eq(onlyEnabled, AssetCategory::getStatus, EnableDisableEnum.ENABLE.getValue())
                .in(filterAuth, AssetCategory::getCategoryId, visibleIds)
                .orderByAsc(AssetCategory::getParentId)
                .orderByAsc(AssetCategory::getSort);
        return list(wrapper);
    }

    /**
     * 分类管理口径的取数。settingUp 沿用 {@link CategoryVisibleStateEnum}，与产品分类
     * （ProductCategoryService.getProductCategoryTree:119-137）、行业分类、文档分类同口径，
     * 只决定初始化分类「未分组」的去留，不再兼作启用/停用过滤：
     * 0=完全不显示（连同子树剔除）；1=未分组下有业务数据才显示；2 或不传=恒显示。
     * 计数不限宿主类型（标准物/档案/采购明细/入库明细任一挂上都算有数据），同行业分类按关联表全量计数。
     * 业务下拉（1.3 subclass/list）走 listVisibleCategories，未分组恒可选
     *
     * @param settingUp 未分组可见性，见 {@link CategoryVisibleStateEnum}
     * @return 分类集合
     */
    private List<AssetCategory> listManageCategories(Integer settingUp) {
        List<AssetCategory> categories = listVisibleCategories(null);
        boolean completelyInvisible = CategoryVisibleStateEnum.COMPLETELY_INVISIBLE.getCode().equals(settingUp);
        boolean partiallyInvisible = CategoryVisibleStateEnum.PARTIALLY_INVISIBLE.getCode().equals(settingUp);
        if (!completelyInvisible && !partiallyInvisible) {
            return categories;
        }
        List<Long> initIds = categories.stream().filter(category -> Boolean.TRUE.equals(category.getIsInit()))
                .map(AssetCategory::getCategoryId).toList();
        if (CollUtil.isEmpty(initIds)) {
            return categories;
        }
        List<Long> emptyInitIds = initIds;
        if (partiallyInvisible) {
            Map<Long, Integer> refCountMap = categoryRelService.countGroupByCategory(initIds, null);
            emptyInitIds = initIds.stream()
                    .filter(id -> refCountMap.getOrDefault(id, NumberConstants.ZERO) <= NumberConstants.ZERO).toList();
            if (CollUtil.isEmpty(emptyInitIds)) {
                return categories;
            }
        }
        Set<Long> excluded = collectSelfAndDescendants(emptyInitIds, childMap(categories));
        return categories.stream().filter(category -> !excluded.contains(category.getCategoryId())).toList();
    }

    /**
     * 本组织初始化分类「未分组」的id，供档案在没选分类时兜底归属（档案分类非必填）。
     * 只按组织取、不叠加分类授权：兜底是系统行为而非用户选择，且未分组恒在一级；
     * 本组织没有未分组（初始化数据缺失）返回 null，由调用方决定阻断口径
     *
     * @return 未分组分类id，无则 null
     */
    public Long unassignedCategoryId() {
        return unassignedCategoryId(SecurityUtil.getUser().getOrgId());
    }

    /**
     * 指定组织的初始化分类「未分组」id，语义同 {@link #unassignedCategoryId()}；
     * 供建档回调等登录人不代表档案归属的场景锚定单据组织取兜底
     *
     * @param orgId 组织id
     * @return 未分组分类id，无则 null
     */
    public Long unassignedCategoryId(Long orgId) {
        return list(new LambdaQueryWrapper<AssetCategory>()
                .eq(AssetCategory::getOrgId, orgId)).stream()
                .filter(category -> Boolean.TRUE.equals(category.getIsInit()))
                .filter(category -> isRoot(category.getParentId()))
                .map(AssetCategory::getCategoryId)
                .findFirst()
                .orElse(null);
    }

    /**
     * 本组织全部分类：只按组织过滤，不叠加分类授权。
     * 结构性判定（有无下级、子树引用数、拖拽后的层级与同父重名、停用级联）必须用它——
     * 用可见集会漏掉「自身单独配了别人授权」的子级，导致删父留孤儿子级、拖拽层级少算漏判 94013
     *
     * @return 本组织全部分类
     */
    private List<AssetCategory> listOrgCategories() {
        return list(new LambdaQueryWrapper<AssetCategory>()
                .eq(AssetCategory::getOrgId, SecurityUtil.getUser().getOrgId()));
    }

    /**
     * 分类授权可见 id 集合（与产品分页同口径：直接取 doc_category_authorize，未授权时兜底 -999 哨兵）
     *
     * @return null 表示组织总经理、不需要按授权过滤
     */
    public List<Long> authorizedCategoryIds() {
        if (SecurityUtil.getUser().isOrgGeneralManager()) {
            return null;
        }
        return categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.ASSET_CATEGORY);
    }

    /**
     * 按 id 取可见分类（供后续模块校验分类合法性）
     *
     * @param categoryIds 分类id集合
     * @return 分类id -> 分类
     */
    public Map<Long, AssetCategory> mapVisibleCategories(List<Long> categoryIds) {
        if (CollUtil.isEmpty(categoryIds)) {
            return MapUtil.newHashMap();
        }
        return listVisibleCategories(null).stream()
                .filter(category -> categoryIds.contains(category.getCategoryId()))
                .collect(Collectors.toMap(AssetCategory::getCategoryId, Function.identity(), (c1, c2) -> c1));
    }

    /**
     * 校验提交的分类全部在当前登录人的可见集内（组织 + 分类授权，总经理只校验组织）。
     * 档案、采购明细、入库明细的分类合法性都走这里，口径与列表左树一致。
     *
     * @param categoryIds 分类id集合，空集合视为「本次没有分类要校验」直接放行
     */
    public void checkCategoryAuthorized(Collection<Long> categoryIds) {
        if (CollUtil.isEmpty(categoryIds)) {
            return;
        }
        List<Long> ids = categoryIds.stream().filter(ObjectUtil::isNotEmpty).distinct().toList();
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        if (!mapVisibleCategories(ids).keySet().containsAll(ids)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
    }

    /**
     * 分类全路径名称（一级/二级/三级），供档案详情回显与档案导出；单据明细行与开单预填用
     * {@link #mapCategorySelfNames}（只显示末级自身名）
     *
     * @param categoryIds 分类id集合
     * @return 分类id -> 全路径名称
     */
    public Map<Long, String> mapCategoryPathNames(Collection<Long> categoryIds) {
        if (CollUtil.isEmpty(categoryIds)) {
            return MapUtil.newHashMap();
        }
        Map<Long, AssetCategory> categoryMap = toMap(listVisibleCategories(null));
        Map<Long, String> result = MapUtil.newHashMap();
        for (Long categoryId : categoryIds) {
            if (categoryMap.containsKey(categoryId)) {
                result.put(categoryId, buildPathName(categoryId, categoryMap));
            }
        }
        return result;
    }

    /**
     * 分类自身名称（只取 category_cn_name，不拼父级路径），供列表回显末级分类与单据明细行的分类列
     *
     * @param categoryIds 分类id集合
     * @return 分类id -> 自身名称，不可见/已删除/名称为空的分类不进 map
     */
    public Map<Long, String> mapCategorySelfNames(Collection<Long> categoryIds) {
        Map<Long, String> result = MapUtil.newHashMap();
        if (CollUtil.isEmpty(categoryIds)) {
            return result;
        }
        Map<Long, AssetCategory> categoryMap = toMap(listVisibleCategories(null));
        categoryIds.stream().filter(ObjectUtil::isNotEmpty).distinct()
                .forEach(categoryId -> {
                    AssetCategory category = categoryMap.get(categoryId);
                    if (Objects.nonNull(category) && CharSequenceUtil.isNotEmpty(category.getCategoryCnName())) {
                        result.put(categoryId, category.getCategoryCnName());
                    }
                });
        return result;
    }

    /**
     * 一批记录的分类末级名称：同组内若某分类是其它分类的上级（隔代也算）则不展示，只留最下层，
     * 口径对齐产品 SPU 列表的「父子同挂只显示子分类」（PdInfoSpuService#setCategoryName）；整批只查一次可见分类
     *
     * @param hostCategoryMap 记录id -> 该记录挂载的分类id集合
     * @return 记录id -> 末级分类名称列表（不可见/已删除的分类不渲染，顺序与入参一致）
     */
    public Map<Long, List<String>> mapLeafNamesByHost(Map<Long, List<Long>> hostCategoryMap) {
        Map<Long, List<String>> result = MapUtil.newHashMap();
        if (CollUtil.isEmpty(hostCategoryMap)) {
            return result;
        }
        Map<Long, AssetCategory> categoryMap = toMap(listVisibleCategories(null));
        hostCategoryMap.forEach((hostId, categoryIds) -> result.put(hostId, filterLeafIds(categoryIds, categoryMap).stream()
                .map(categoryMap::get).map(AssetCategory::getCategoryCnName)
                .filter(CharSequenceUtil::isNotEmpty).distinct().toList()));
        return result;
    }

    /**
     * 同组分类里的末级 id：沿父链上溯，把作为其它挂载分类上级的节点剔除（父链成环靠 visited 终止），可见集外的 id 直接丢弃
     *
     * @param categoryIds 同组分类id
     * @param categoryMap 可见分类id -> 分类
     * @return 末级分类id（保持入参顺序、去重）
     */
    private List<Long> filterLeafIds(List<Long> categoryIds, Map<Long, AssetCategory> categoryMap) {
        List<Long> ids = CollUtil.emptyIfNull(categoryIds).stream().filter(ObjectUtil::isNotEmpty)
                .filter(categoryMap::containsKey).distinct().toList();
        Set<Long> attachedIds = new HashSet<>(ids);
        Set<Long> ancestorIds = new HashSet<>();
        for (Long id : ids) {
            Set<Long> visited = new HashSet<>();
            Long cursor = categoryMap.get(id).getParentId();
            while (!isRoot(cursor) && visited.add(cursor)) {
                AssetCategory parent = categoryMap.get(cursor);
                if (Objects.isNull(parent)) {
                    break;
                }
                if (attachedIds.contains(cursor)) {
                    ancestorIds.add(cursor);
                }
                cursor = parent.getParentId();
            }
        }
        return ids.stream().filter(id -> !ancestorIds.contains(id)).toList();
    }

    /**
     * 一批宿主的「首个末级分类」：每组先按末级口径（{@link #filterLeafIds}）剔掉作为他人上级的节点，
     * 再取剩下的第一个，顺序即挂载顺序。
     * <p>
     * 单据明细行的分类列改为前端单选后，档案带出的初始值只能由这里给——放大镜回显、发起预填、
     * 保存时未传分类的回退，三处共用这一个口径。
     *
     * @param hostCategoryMap 记录id -> 该记录挂载的分类id集合
     * @return 记录id -> 首个末级分类id，无可见末级分类的记录不进 map
     */
    public Map<Long, Long> mapFirstLeafCategory(Map<Long, List<Long>> hostCategoryMap) {
        Map<Long, Long> result = MapUtil.newHashMap();
        if (CollUtil.isEmpty(hostCategoryMap)) {
            return result;
        }
        Map<Long, AssetCategory> categoryMap = toMap(listVisibleCategories(null));
        hostCategoryMap.forEach((hostId, categoryIds) -> {
            List<Long> leafIds = filterLeafIds(categoryIds, categoryMap);
            if (CollUtil.isNotEmpty(leafIds)) {
                result.put(hostId, leafIds.get(0));
            }
        });
        return result;
    }

    /**
     * 宿主挂载的分类集合里是否含指定分类的<b>本级</b>（不含子树）：单据明细行改分类时的归属判定。
     * 校验接口与保存链路共用，避免出现「校验放行、提交被拦」两套口径
     *
     * @param attachedCategoryIds 宿主当前挂载的分类id集合
     * @param categoryId          待判定的分类id
     * @return 命中返回 true，分类id 为空一律 false
     */
    public boolean isCategoryAttached(Collection<Long> attachedCategoryIds, Long categoryId) {
        return ObjectUtil.isNotEmpty(categoryId) && CollUtil.contains(attachedCategoryIds, categoryId);
    }

    /**
     * 分类自身 + 全部子孙 id（左树选中节点过滤用；不在可见集内返回空集合，调用方按空结果处理）
     *
     * @param categoryId 选中分类id
     * @return 自身与子孙id集合
     */
    public List<Long> listSelfAndDescendantIds(Long categoryId) {
        if (ObjectUtil.isEmpty(categoryId)) {
            return new ArrayList<>();
        }
        List<AssetCategory> categories = listVisibleCategories(null);
        boolean visible = categories.stream().anyMatch(category -> Objects.equals(category.getCategoryId(), categoryId));
        if (!visible) {
            return new ArrayList<>();
        }
        Map<Long, List<AssetCategory>> childMap = childMap(categories);
        return new ArrayList<>(collectSelfAndDescendants(CollUtil.toList(categoryId), childMap));
    }

    /**
     * 拼分类全路径名（自身向上到根，用 / 连接）；visited 兜住父链成环，父级不在可见集则只拼到能找到的最高层
     *
     * @param categoryId  分类id
     * @param categoryMap 可见分类id -> 分类
     * @return 全路径名称
     */
    private String buildPathName(Long categoryId, Map<Long, AssetCategory> categoryMap) {
        LinkedList<String> names = new LinkedList<>();
        Set<Long> visited = new HashSet<>();
        Long cursor = categoryId;
        while (Objects.nonNull(cursor) && visited.add(cursor)) {
            AssetCategory node = categoryMap.get(cursor);
            if (Objects.isNull(node)) {
                break;
            }
            names.addFirst(node.getCategoryCnName());
            cursor = isRoot(node.getParentId()) ? null : node.getParentId();
        }
        return String.join(CATEGORY_PATH_SEPARATOR, names);
    }

    /**
     * 递归构建树节点，assetCount = 本分类被引用数 + 全部子孙的 assetCount（子树合计口径）
     *
     * @param category    当前分类
     * @param childMap    父id -> 直接子级集合
     * @param refCountMap 分类id -> 资产引用条数（仅自身，不含子树）
     * @param level       当前层级，根下第一层为 1
     * @return 树节点
     */
    private AssetCategoryTreeResp buildTreeNode(AssetCategory category, Map<Long, List<AssetCategory>> childMap,
                                                Map<Long, Integer> refCountMap, int level) {
        AssetCategoryTreeResp node = new AssetCategoryTreeResp();
        BeanUtil.copyProperties(category, node);
        node.setParentId(normalizeParentId(category.getParentId()));
        node.setLevel(level);
        int assetCount = refCountMap.getOrDefault(category.getCategoryId(), NumberConstants.ZERO);
        for (AssetCategory child : sortChildren(childMap.get(category.getCategoryId()))) {
            AssetCategoryTreeResp childNode = buildTreeNode(child, childMap, refCountMap, level + NumberConstants.ONE);
            node.getChildren().add(childNode);
            assetCount += childNode.getAssetCount();
        }
        node.setAssetCount(assetCount);
        return node;
    }

    /**
     * 同级排序（sort 升序、createTime 升序，null 排最后），children 为空或 null 时返回空集合
     *
     * @param children 直接子级集合
     * @return 排序后的子级
     */
    private List<AssetCategory> sortChildren(List<AssetCategory> children) {
        if (CollUtil.isEmpty(children)) {
            return new ArrayList<>();
        }
        return children.stream().sorted(SIBLING_COMPARATOR).toList();
    }

    /**
     * 实体转列表/详情响应：parentId 归一为 0，一级分类的上级名给「资产目录」，
     * 父级不在可见集内时 parentName 留空，level 由自身向上计算
     *
     * @param category    当前分类
     * @param categoryMap 可见分类id -> 分类
     * @return 响应对象
     */
    private AssetCategoryResp toResp(AssetCategory category, Map<Long, AssetCategory> categoryMap) {
        AssetCategoryResp resp = new AssetCategoryResp();
        BeanUtil.copyProperties(category, resp);
        Long parentId = normalizeParentId(category.getParentId());
        resp.setParentId(parentId);
        if (isRoot(parentId)) {
            resp.setParentName(ROOT_PARENT_NAME);
        } else {
            AssetCategory parent = categoryMap.get(parentId);
            if (Objects.nonNull(parent)) {
                resp.setParentName(parent.getCategoryCnName());
            }
        }
        resp.setLevel(levelOf(category.getCategoryId(), categoryMap));
        return resp;
    }

    /**
     * 实体转子级下拉 VO，parentId 归一为 0，level 用调用方传入值（本方法不自行计算）
     *
     * @param category 当前分类
     * @param level    展示层级
     * @return 下拉 VO
     */
    private AssetCategoryVo toVo(AssetCategory category, int level) {
        AssetCategoryVo vo = new AssetCategoryVo();
        BeanUtil.copyProperties(category, vo);
        vo.setParentId(normalizeParentId(category.getParentId()));
        vo.setLevel(level);
        return vo;
    }

    /**
     * 批量回填创建人/更新人姓名与本分类授权（部门、人员）；分类不在可见集内则姓名不填，无授权行则授权列表保持 null；
     * 授权名称/ids 按产品分类口径装配（无授权行=「全部」，只配一维另一维保持 null）
     *
     * @param records     待回填的响应集合
     * @param categoryMap 可见分类id -> 分类
     */
    private void fillUserNameAndAuth(List<AssetCategoryResp> records, Map<Long, AssetCategory> categoryMap) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        Set<Long> userIds = records.stream()
                .map(record -> categoryMap.get(record.getCategoryId()))
                .filter(Objects::nonNull)
                .flatMap(category -> CollUtil.toList(category.getCreateBy(), category.getUpdateBy()).stream())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> userNameMap = CollUtil.isEmpty(userIds)
                ? MapUtil.newHashMap() : sysUserQueryService.getUserIdNameMapByUserIds(userIds);

        List<Long> categoryIds = records.stream().map(AssetCategoryResp::getCategoryId).toList();
        Map<Long, DocCategoryAuthRespVo> authMap = categoryAuthorizeService
                .selectCategoryAuth(categoryIds, DocCategoryAuthTypeEnum.ASSET_CATEGORY.getType());
        for (AssetCategoryResp record : records) {
            AssetCategory category = categoryMap.get(record.getCategoryId());
            if (Objects.nonNull(category)) {
                record.setCreateName(userNameMap.get(category.getCreateBy()));
                record.setUpdateName(userNameMap.get(category.getUpdateBy()));
            }
            DocCategoryAuthRespVo authRespVo = authMap.get(record.getCategoryId());
            if (Objects.nonNull(authRespVo)) {
                List<SysDeptListVo> depts = authRespVo.getDepts();
                List<SysUserListVo> users = authRespVo.getUsers();
                record.setDeptAuthList(CollUtil.isEmpty(depts) ? new ArrayList<>() : depts);
                record.setUserAuthList(CollUtil.isEmpty(users) ? new ArrayList<>() : users);
            }
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        String allText = i18nConverter.convertConstant(CommonConstants.ALL, locale);
        fillAuthNames(records, authMap, allText);
    }

    void fillAuthNames(List<AssetCategoryResp> records, Map<Long, DocCategoryAuthRespVo> authMap, String allText) {
        for (AssetCategoryResp record : records) {
            DocCategoryAuthRespVo authRespVo = authMap.get(record.getCategoryId());
            if (Objects.isNull(authRespVo)) {
                record.setAuthDeptName(allText);
                record.setAuthUserName(allText);
            }
            if (Objects.nonNull(authRespVo) && CollUtil.isNotEmpty(authRespVo.getDepts())) {
                record.setAuthDeptName(String.join(",",
                        authRespVo.getDepts().stream().map(SysDeptListVo::getDeptName).toList()));
                record.setAuthDeptIds(authRespVo.getDepts().stream().map(SysDeptListVo::getDeptId).toList());
            }
            if (Objects.nonNull(authRespVo) && CollUtil.isNotEmpty(authRespVo.getUsers())) {
                record.setAuthUserName(String.join(",",
                        authRespVo.getUsers().stream().map(SysUserListVo::getRealName).toList()));
                record.setAuthUserIds(authRespVo.getUsers().stream().map(SysUserListVo::getUserId).toList());
            }
        }
    }

    /**
     * 分页内存过滤：上级精确匹配（不传或传 0 = 不按上级过滤，一级到三级全部返回，含子级分类）、
     * 状态列表为空不过滤、关键字对编号/中文名/英文名忽略大小写模糊匹配
     *
     * @param resp   待过滤响应
     * @param pageVo 查询条件
     * @return 是否命中
     */
    private boolean matchFilter(AssetCategoryResp resp, AssetCategoryPageVo pageVo) {
        if (!isRoot(pageVo.getParentId())
                && !Objects.equals(normalizeParentId(resp.getParentId()), pageVo.getParentId())) {
            return false;
        }
        if (CollUtil.isNotEmpty(pageVo.getStatusList()) && !pageVo.getStatusList().contains(resp.getStatus())) {
            return false;
        }
        String keyword = pageVo.getKeyword();
        if (CharSequenceUtil.isEmpty(keyword)) {
            return true;
        }
        return CharSequenceUtil.containsIgnoreCase(resp.getBillCode(), keyword)
                || CharSequenceUtil.containsIgnoreCase(resp.getCategoryCnName(), keyword)
                || CharSequenceUtil.containsIgnoreCase(resp.getCategoryEnName(), keyword);
    }

    /**
     * 按前端 sorts 逐级组装比较器，口径与四个列表 XML 的 assetOrderBy 片段严格一致：
     * {@code sortValue} 只有等于 desc（大小写不敏感）才倒序，未填或其它取值一律升序；
     * 不在白名单内的排序字段整项忽略，sorts 为空或全部无效时回退默认口径（sort 升序 + createTime 倒序）。
     * 空值在升序和倒序下都排最后，与 XML 里「xxx is null, xxx asc|desc」的写法同口径
     *
     * @param sorts 排序字段集合
     * @return 比较器
     */
    private Comparator<AssetCategoryResp> buildComparator(List<SortVO> sorts) {
        Comparator<AssetCategoryResp> comparator = null;
        if (CollUtil.isNotEmpty(sorts)) {
            for (SortVO sort : sorts) {
                if (Objects.isNull(sort)) {
                    continue;
                }
                Comparator<AssetCategoryResp> current = fieldComparator(sort.getSortKey(), DESC.equalsIgnoreCase(sort.getSortValue()));
                if (Objects.isNull(current)) {
                    continue;
                }
                comparator = Objects.isNull(comparator) ? current : comparator.thenComparing(current);
            }
        }
        if (Objects.isNull(comparator)) {
            comparator = Comparator.comparing(AssetCategoryResp::getSort, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(AssetCategoryResp::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder()));
        }
        return comparator;
    }

    /**
     * 排序字段白名单：只接受响应字段名，避免任意字段参与排序；白名单外返回 null 表示该排序项不生效
     *
     * @param sortKey 排序字段
     * @param desc    是否倒序（倒序只反转非空值，null 仍恒排最后）
     * @return 比较器，排序字段无效时为 null
     */
    private Comparator<AssetCategoryResp> fieldComparator(String sortKey, boolean desc) {
        return switch (CharSequenceUtil.blankToDefault(sortKey, "")) {
            case "billCode" -> nullsLast(AssetCategoryResp::getBillCode, desc);
            case "categoryCnName" -> nullsLast(AssetCategoryResp::getCategoryCnName, desc);
            case "level" -> nullsLast(AssetCategoryResp::getLevel, desc);
            case "sort" -> nullsLast(AssetCategoryResp::getSort, desc);
            case "status" -> nullsLast(AssetCategoryResp::getStatus, desc);
            case "createTime" -> nullsLast(AssetCategoryResp::getCreateTime, desc);
            case "updateTime" -> nullsLast(AssetCategoryResp::getUpdateTime, desc);
            default -> null;
        };
    }

    /**
     * 构造指定字段的比较器：null 值恒排最后，desc 只决定非空值的升降序
     *
     * @param keyExtractor 字段取值函数
     * @param desc         是否倒序
     * @param <U>          可比较的字段类型
     * @return 比较器
     */
    private <U extends Comparable<? super U>> Comparator<AssetCategoryResp> nullsLast(Function<AssetCategoryResp, U> keyExtractor, boolean desc) {
        Comparator<U> direction = desc ? Comparator.<U>reverseOrder() : Comparator.<U>naturalOrder();
        return Comparator.comparing(keyExtractor, Comparator.nullsLast(direction));
    }

    /**
     * 中文名称必填校验：去空格后为空抛 ASSET_CATEGORY_NAME_NOT_NULL
     *
     * @param categoryCnName 入参中文名
     * @return 去空格后的名称
     */
    private String requireName(String categoryCnName) {
        String name = CharSequenceUtil.trim(categoryCnName);
        if (CharSequenceUtil.isEmpty(name)) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_NAME_NOT_NULL);
        }
        return name;
    }

    /**
     * 可空文本落库统一成空串：MP 默认更新策略跳过 null，直接置 null 会让前端清空无效
     *
     * @param value 原值
     * @return 去空格后的非 null 值
     */
    private String blankToEmpty(String value) {
        return CharSequenceUtil.emptyIfNull(CharSequenceUtil.trim(value));
    }

    /**
     * 批量操作入参校验：集合为空、或过滤 null 去重后为空，都抛 ASSET_SELECT_RECORD（未选中记录）
     *
     * @param categoryIdList 入参id集合
     * @return 过滤 null 并去重后的id集合
     */
    private List<Long> requireDistinctIds(List<Long> categoryIdList) {
        if (CollUtil.isEmpty(categoryIdList)) {
            throw new ServiceException(AssetErrorCode.ASSET_SELECT_RECORD);
        }
        List<Long> ids = categoryIdList.stream().filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException(AssetErrorCode.ASSET_SELECT_RECORD);
        }
        return ids;
    }

    /**
     * 归属校验：physicalBatchDelete / enableOrDisable / updateById 均忽略租户条件，必须由应用层兜住
     *
     * @param ids         待操作id
     * @param categoryMap 当前登录人可见分类
     */
    private void checkOperableIds(List<Long> ids, Map<Long, AssetCategory> categoryMap) {
        if (!categoryMap.keySet().containsAll(ids)) {
            throw new ServiceException(AssetErrorCode.ASSET_DATA_AUTH_FAILED);
        }
    }

    /**
     * 同组织 + 同父级下中文名重复校验：直接按条件查库（不走登录人可见集），编辑时排除自身，重复抛 ASSET_CATEGORY_NAME_REPEAT
     *
     * @param parentId          上级分类id（已归一）
     * @param categoryCnName    中文名（已去空格）
     * @param excludeCategoryId 需排除的分类id，新增时传 null
     */
    private void checkNameRepeat(Long parentId, String categoryCnName, Long excludeCategoryId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<AssetCategory>()
                .eq(AssetCategory::getOrgId, user.getOrgId())
                .eq(AssetCategory::getParentId, parentId)
                .eq(AssetCategory::getCategoryCnName, categoryCnName)
                .ne(Objects.nonNull(excludeCategoryId), AssetCategory::getCategoryId, excludeCategoryId));
        if (ObjectUtil.isNotEmpty(count) && count > NumberConstants.ZERO) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_NAME_REPEAT);
        }
    }

    /**
     * 上级可选性校验（越权门禁，按登录人可见集）：挂根上级直接放行；父级不在可见集抛 ASSET_RECORD_NOT_EXIST，
     * 不能把分类建到自己看不见的父级下；初始化分类（未分组）固定为一级，禁止当上级——1.3 业务下拉按 parentId 取子级，
     * 只有挂在一级时它才恒可选，一旦有子级，「没分类」的兜底归属就落到二级节点上、下拉也取不到，抛 ASSET_CATEGORY_INIT_FORBIDDEN
     *
     * @param parentId   上级分类id（已归一）
     * @param visibleMap 当前登录人可见分类id -> 分类
     */
    private void checkParentSelectable(Long parentId, Map<Long, AssetCategory> visibleMap) {
        if (isRoot(parentId)) {
            return;
        }
        if (!visibleMap.containsKey(parentId)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        if (Boolean.TRUE.equals(visibleMap.get(parentId).getIsInit())) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_INIT_FORBIDDEN);
        }
    }

    /**
     * 层级校验：parentLevel(父级层级) + childDepth 大于 MAXIMUM_LEVEL(3) 抛 ASSET_CATEGORY_LEVEL_OVER_LIMIT。
     * 上溯必须用组织全量：授权可以只配到中间层（父级可见、祖父级不可见），按可见集走会在第四级下建出分类而漏报本码
     *
     * @param parentId   上级分类id（已归一）
     * @param orgMap     本组织全部分类id -> 分类
     * @param childDepth 待挂节点及其下占用的层数，新增传 1，编辑传该节点子树深度 subtreeDepth（叶子为 0）
     */
    private void checkParentLevel(Long parentId, Map<Long, AssetCategory> orgMap, int childDepth) {
        if (isRoot(parentId)) {
            return;
        }
        if (parentLevel(parentId, orgMap) + childDepth > MAXIMUM_LEVEL) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_LEVEL_OVER_LIMIT);
        }
    }

    /**
     * 防环校验：新上级不能是自身，也不能落在自身的子孙集合内，两种情况都抛 ASSET_PARENT_NOT_CHOOSE_SELF
     *
     * @param categoryId 被修改的分类id
     * @param parentId   新上级id（已归一）
     * @param childMap   父id -> 直接子级集合
     */
    private void checkParentNotDescendant(Long categoryId, Long parentId, Map<Long, List<AssetCategory>> childMap) {
        if (Objects.equals(categoryId, parentId)) {
            throw new ServiceException(AssetErrorCode.ASSET_PARENT_NOT_CHOOSE_SELF);
        }
        if (collectSelfAndDescendants(CollUtil.toList(categoryId), childMap).contains(parentId)) {
            throw new ServiceException(AssetErrorCode.ASSET_PARENT_NOT_CHOOSE_SELF);
        }
    }

    /**
     * 拖拽提交后的层级与成环校验：从每个提交节点按「新上级」向上走链，
     * 同一 id 二次访问即成环抛 ASSET_PARENT_NOT_CHOOSE_SELF，链长超过 MAXIMUM_LEVEL(3) 抛 ASSET_CATEGORY_LEVEL_OVER_LIMIT，
     * 父级不在可见集时该节点的上溯提前结束（不再判层）
     *
     * @param ids          本次提交的分类id
     * @param categoryMap  可见分类id -> 分类
     * @param newParentMap 分类id -> 新上级id，未提交的节点取实体原上级
     */
    private void checkMergedLevelAndCycle(List<Long> ids, Map<Long, AssetCategory> categoryMap, Map<Long, Long> newParentMap) {
        for (Long id : ids) {
            Set<Long> visited = new HashSet<>();
            Long cursor = id;
            int level = NumberConstants.ZERO;
            while (!isRoot(cursor)) {
                if (!visited.add(cursor)) {
                    throw new ServiceException(AssetErrorCode.ASSET_PARENT_NOT_CHOOSE_SELF);
                }
                AssetCategory node = categoryMap.get(cursor);
                if (Objects.isNull(node)) {
                    break;
                }
                cursor = newParentMap.getOrDefault(cursor, normalizeParentId(node.getParentId()));
                level++;
                if (level > MAXIMUM_LEVEL) {
                    throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_LEVEL_OVER_LIMIT);
                }
            }
        }
    }

    /**
     * 拖拽提交后的同父重名校验：按合并后的上级分组，组内中文名重复抛 ASSET_CATEGORY_SORT_NAME_REPEAT。
     * 参与分组的是本组织全部分类（未提交的兄弟节点、授权外的兄弟节点也一起算），中文名相同即判重
     *
     * @param categories   本组织全部分类
     * @param newParentMap 分类id -> 新上级id
     */
    private void checkMergedNameRepeat(List<AssetCategory> categories, Map<Long, Long> newParentMap) {
        Map<Long, Set<String>> nameGroupMap = new HashMap<>();
        for (AssetCategory category : categories) {
            Long parentId = newParentMap.getOrDefault(category.getCategoryId(), normalizeParentId(category.getParentId()));
            Set<String> names = nameGroupMap.computeIfAbsent(parentId, key -> new HashSet<>());
            if (!names.add(category.getCategoryCnName())) {
                throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_SORT_NAME_REPEAT);
            }
        }
    }

    /**
     * 初始化分类（未分组）不参与跨级拖动：它是标准物与档案的兜底归属，且只在一级才恒可选（1.3 按 parentId 取子级），
     * 一旦被拖成别人的子级，「没分类」的语义就落到二级节点上，业务下拉取一级时再也取不到它。
     * 只允许它在一级内调整先后顺序，父级变化一律抛 ASSET_CATEGORY_INIT_FORBIDDEN
     *
     * @param ids          本次提交的分类id
     * @param orgMap       本组织分类id -> 分类
     * @param newParentMap 分类id -> 新上级id
     */
    private void checkInitNotReparented(List<Long> ids, Map<Long, AssetCategory> orgMap, Map<Long, Long> newParentMap) {
        boolean reparented = ids.stream()
                .filter(id -> Boolean.TRUE.equals(orgMap.get(id).getIsInit()))
                .anyMatch(id -> !isRoot(newParentMap.get(id)));
        if (reparented) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_INIT_FORBIDDEN);
        }
    }

    /**
     * 停用的上级下不接收启用中的分类：分类左树/下拉取数只认启用节点，启用分类挂进停用分支后它就再也选不中了，
     * 而其下资产仍按启用分类统计，出现「树上看不见、数据还在用」的半停用状态。
     * 判定沿上级链上溯（父级启用、祖父级停用同样拦），且按排序提交后的新关系走——同一批里父级和子级可能都在换上级，
     * 只看直接父级会漏判。被拖节点自身也是停用时放行（停用分支内部调顺序是正常操作）；只判本次换了上级的节点，
     * 历史遗留的「启用分类挂在停用上级下」不会被整棵树提交连带拦死，拖回一级（上级归 0）不参与判定
     *
     * @param ids          本次提交的分类id
     * @param orgMap       本组织分类id -> 分类
     * @param newParentMap 分类id -> 新上级id
     */
    private void checkEnabledNotMovedToDisabledParent(List<Long> ids, Map<Long, AssetCategory> orgMap, Map<Long, Long> newParentMap) {
        ids.stream()
                .filter(id -> !Objects.equals(normalizeParentId(orgMap.get(id).getParentId()), newParentMap.get(id)))
                .filter(id -> Objects.equals(EnableDisableEnum.ENABLE.getValue(), orgMap.get(id).getStatus()))
                .forEach(id -> checkNoDisabledAncestor(newParentMap.get(id), orgMap, newParentMap, Set.of()));
    }

    /**
     * 新增/修改/启用/拖拽共用的「启用中分类不能挂在停用分支下」判定，命中即抛 ASSET_CATEGORY_PARENT_DISABLED，
     * args 带停用祖先的名称与分类编码（同名分类可以出现在不同层级，只给名称前端定位不到是哪一个）
     *
     * @param parentId      待上溯的上级id
     * @param orgMap        本组织分类id -> 分类
     * @param newParentMap  分类id -> 新上级id，非拖拽入口传 null（按库内关系上溯）
     * @param assumeEnabled 本次调用内会一并变为启用的分类id（同批启用祖先要放行）
     */
    private void checkNoDisabledAncestor(Long parentId, Map<Long, AssetCategory> orgMap, Map<Long, Long> newParentMap, Set<Long> assumeEnabled) {
        AssetCategory disabled = findDisabledAncestor(parentId, orgMap, newParentMap, assumeEnabled);
        if (Objects.nonNull(disabled)) {
            throw new ServiceException(AssetErrorCode.ASSET_CATEGORY_PARENT_DISABLED,
                    disabled.getCategoryCnName(), disabled.getBillCode());
        }
    }

    /**
     * 沿上级链上溯，返回第一个已停用的祖先；根节点、链上查不到的节点、本次会一起启用的祖先均视为放行。
     * 层级已由各自的层级校验限死三级，跳数上限只是防脏数据把链走成环
     *
     * @param parentId      起始上级id
     * @param orgMap        本组织分类id -> 分类
     * @param newParentMap  分类id -> 新上级id，为 null 时按库内 parentId 上溯
     * @param assumeEnabled 本次调用内会一并变为启用的分类id
     * @return 已停用的祖先，无则 null
     */
    private AssetCategory findDisabledAncestor(Long parentId, Map<Long, AssetCategory> orgMap,
                                               Map<Long, Long> newParentMap, Set<Long> assumeEnabled) {
        Long cursor = parentId;
        for (int hop = 0; hop < MAXIMUM_LEVEL && !isRoot(cursor); hop++) {
            AssetCategory node = orgMap.get(cursor);
            if (Objects.isNull(node)) {
                return null;
            }
            if (Objects.equals(EnableDisableEnum.DISABLE.getValue(), node.getStatus()) && !assumeEnabled.contains(cursor)) {
                return node;
            }
            cursor = Objects.isNull(newParentMap) ? node.getParentId() : newParentMap.getOrDefault(cursor, node.getParentId());
        }
        return null;
    }

    /**
     * 展开顶层排序树：前端提交的排序树第一层就是「资产目录」下的顶级分类，上级一律归 0（口径与产品分类
     * {@code ProductCategoryService#getSortCategory} 一致，否则把二级分类往上拖到一级时父级不变、看着像拖不动），
     * sort 按提交顺序从 1 连续编号，其下子级交给 flattenChildSort；id 为空或本组织查不到的节点跳过
     *
     * @param sortList     前端提交的排序树
     * @param categoryMap  可见分类id -> 分类
     * @param newParentMap 出参，分类id -> 新上级id
     * @param newSortMap   出参，分类id -> 新排序号
     */
    private void flattenSort(List<CommonDataVo> sortList, Map<Long, AssetCategory> categoryMap,
                             Map<Long, Long> newParentMap, Map<Long, Integer> newSortMap) {
        if (CollUtil.isEmpty(sortList)) {
            return;
        }
        int topLevelSort = NumberConstants.ONE;
        for (CommonDataVo dataVo : sortList) {
            AssetCategory node = categoryMap.get(dataVo.getId());
            if (Objects.isNull(node)) {
                continue;
            }
            newParentMap.put(node.getCategoryId(), ROOT_PARENT_ID);
            newSortMap.put(node.getCategoryId(), topLevelSort++);
            flattenChildSort(node.getCategoryId(), dataVo.getChildList(), newParentMap, newSortMap);
        }
    }

    /**
     * 展开子级排序：子节点的新上级即父节点id，sort 按提交顺序下标从 1 递增，null 节点/null id 跳过，逐层递归
     *
     * @param parentId     父分类id
     * @param childList    前端提交的子级排序树
     * @param newParentMap 出参，分类id -> 新上级id
     * @param newSortMap   出参，分类id -> 新排序号
     */
    private void flattenChildSort(Long parentId, List<CommonDataVo> childList,
                                  Map<Long, Long> newParentMap, Map<Long, Integer> newSortMap) {
        if (CollUtil.isEmpty(childList)) {
            return;
        }
        for (int i = NumberConstants.ZERO; i < childList.size(); i++) {
            CommonDataVo child = childList.get(i);
            if (Objects.isNull(child) || Objects.isNull(child.getId())) {
                continue;
            }
            newParentMap.put(child.getId(), parentId);
            newSortMap.put(child.getId(), i + NumberConstants.ONE);
            flattenChildSort(child.getId(), child.getChildList(), newParentMap, newSortMap);
        }
    }

    /**
     * 取同组织同父级下的最大 sort 加 1 作为新增排序号；无兄弟节点或兄弟 sort 全为 null 时返回 1
     *
     * @param parentId 上级分类id（已归一）
     * @return 新排序号
     */
    private Integer nextSort(Long parentId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<AssetCategory> siblings = list(new LambdaQueryWrapper<AssetCategory>()
                .select(AssetCategory::getSort)
                .eq(AssetCategory::getOrgId, user.getOrgId())
                .eq(AssetCategory::getParentId, parentId));
        return siblings.stream().map(AssetCategory::getSort).filter(Objects::nonNull)
                .max(Comparator.naturalOrder()).orElse(NumberConstants.ZERO) + NumberConstants.ONE;
    }

    /**
     * 生成分类编号：手填值去空格后为空则按 null 传入（表示不手填），取号与编号重复校验统一由编码规则服务完成
     *
     * @param billCode   前端手填编号，可为空
     * @param categoryId 分类id（作为取号入参）
     * @param user       当前登录人，提供 orgId/tenantId
     * @return 分类编号
     */
    private String generateBillCode(String billCode, Long categoryId, SecurityUserInfo user) {
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.ASSET_CATEGORY,
                BizSourceBillTypeEnum.ASSET_CATEGORY,
                categoryId,
                CharSequenceUtil.emptyToNull(CharSequenceUtil.trim(billCode)),
                user.getOrgId(),
                user.getTenantId());
        return codeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    /**
     * 覆盖式保存单分类授权（部门 + 人员），新增和修改都按本次提交重建授权行，未提交的部门/人员即失效
     *
     * @param categoryId 分类id
     * @param reqVo      入参，取其 deptIds / userIds
     */
    private void saveCategoryAuth(Long categoryId, AssetCategoryReqVo reqVo) {
        DocCategoryAuthUpsertVo upsertVo = new DocCategoryAuthUpsertVo();
        upsertVo.setObjIds(CollUtil.toList(categoryId));
        upsertVo.setUserIds(reqVo.getUserIds());
        upsertVo.setDeptIds(reqVo.getDeptIds());
        upsertVo.setObjType(DocCategoryAuthTypeEnum.ASSET_CATEGORY.getType());
        categoryAuthorizeService.categoryAuth(upsertVo);
    }

    /**
     * 分类自身授权，未单独授权时逐级问父级（子分类不写授权行就等于继承父级可见范围）。
     * 父链逐级取数锚定登录人组织，跨组织 id 视为不存在，链路止于 null
     *
     * @param categoryId 分类id，根节点返回 null
     * @return 授权，整条链都没授权时返回 null
     */
    private DocCategoryAuthRespVo getAuthWithParentFallback(Long categoryId) {
        if (isRoot(categoryId)) {
            return null;
        }
        DocCategoryAuthRespVo auth = categoryAuthorizeService
                .selectCategoryAuth(categoryId, DocCategoryAuthTypeEnum.ASSET_CATEGORY.getType());
        if (Objects.nonNull(auth)) {
            return auth;
        }
        AssetCategory category = getOne(new LambdaQueryWrapper<AssetCategory>()
                .eq(AssetCategory::getCategoryId, categoryId)
                .eq(AssetCategory::getOrgId, SecurityUtil.getUser().getOrgId()), false);
        return Objects.isNull(category) ? null : getAuthWithParentFallback(normalizeParentId(category.getParentId()));
    }

    /**
     * 子孙分类里，本次授权人员看不到哪些（结果作为错误提示的 args，由 I18nResponseAdvice 填进文案；没写过授权的子分类继承本次授权，不算不可见）
     *
     * @param descendantIds 子孙分类id（不含自身）
     * @param reqVo         本次提交的授权
     * @return 不可见分类名串，全部可见时返回空串
     */
    private String collectInvisibleDescendants(List<Long> descendantIds, AssetCategoryReqVo reqVo) {
        if (CollUtil.isEmpty(descendantIds)) {
            return "";
        }
        Map<Long, DocCategoryAuthRespVo> authMap = categoryAuthorizeService
                .selectCategoryAuth(descendantIds, DocCategoryAuthTypeEnum.ASSET_CATEGORY.getType());
        if (MapUtil.isEmpty(authMap)) {
            return "";
        }
        Map<Long, String> nameMap = listByIds(descendantIds).stream()
                .collect(Collectors.toMap(AssetCategory::getCategoryId, AssetCategory::getCategoryCnName, (n1, n2) -> n1));
        StringBuilder sb = new StringBuilder();
        authMap.forEach((descendantId, auth) -> {
            boolean visible = CollUtil.containsAny(reqVo.getDeptIds(), authDeptIds(auth))
                    || CollUtil.containsAny(reqVo.getUserIds(), authUserIds(auth));
            if (!visible) {
                sb.append("[").append(nameMap.getOrDefault(descendantId, String.valueOf(descendantId))).append("] ");
            }
        });
        return CharSequenceUtil.trim(sb.toString());
    }

    /**
     * 本次提交的人员/部门是否落在父级授权内：不提交即不新增可见范围，直接放行
     *
     * @param authIds   父级授权的部门或人员id
     * @param submitIds 本次提交的部门或人员id
     * @return 是否未超出父级
     */
    private boolean withinAuth(List<Long> authIds, List<Long> submitIds) {
        return CollUtil.isEmpty(submitIds) || CollUtil.containsAll(authIds, submitIds);
    }

    /**
     * 取授权信息里的部门 id 列表
     *
     * @param auth 授权信息
     * @return 部门id列表
     */
    private List<Long> authDeptIds(DocCategoryAuthRespVo auth) {
        return auth.getDepts().stream().map(SysDeptListVo::getDeptId).toList();
    }

    /**
     * 取授权信息里的人员 id 列表
     *
     * @param auth 授权信息
     * @return 人员id列表
     */
    private List<Long> authUserIds(DocCategoryAuthRespVo auth) {
        return auth.getUsers().stream().map(SysUserListVo::getUserId).toList();
    }

    /**
     * 取指定分类的层级（根下的一级为 1，parentId 自身就是根上级时返回 0）：沿父链向上计数，
     * 父级不在传入 map 则提前结束（结构校验传组织全量，不会出现中间断链），上溯层数受 MAXIMUM_LEVEL 限制；
     * 取 parentId 实体时不做存在性判断，调用方需先保证其在该 map 内
     *
     * @param parentId    分类id（已归一）
     * @param categoryMap 分类id -> 分类
     * @return 层级
     */
    private int parentLevel(Long parentId, Map<Long, AssetCategory> categoryMap) {
        if (isRoot(parentId)) {
            return NumberConstants.ZERO;
        }
        int level = NumberConstants.ONE;
        Long cursor = categoryMap.get(parentId).getParentId();
        while (!isRoot(cursor) && level <= MAXIMUM_LEVEL) {
            AssetCategory node = categoryMap.get(cursor);
            if (Objects.isNull(node)) {
                break;
            }
            cursor = node.getParentId();
            level++;
        }
        return level;
    }

    /**
     * 计算分类自身层级（根下的一级为 1）：沿父链向上计数，visited 防父链成环死循环，自身不在可见集内时按一级返回
     *
     * @param categoryId  分类id
     * @param categoryMap 可见分类id -> 分类
     * @return 层级
     */
    private int levelOf(Long categoryId, Map<Long, AssetCategory> categoryMap) {
        int level = NumberConstants.ONE;
        Set<Long> visited = new HashSet<>();
        Long cursor = categoryId;
        while (visited.add(cursor)) {
            AssetCategory node = categoryMap.get(cursor);
            if (Objects.isNull(node) || isRoot(node.getParentId())) {
                break;
            }
            cursor = node.getParentId();
            level++;
        }
        return level;
    }

    /**
     * 子树深度：叶子返回 0，否则返回自身以下的实际层数（不含节点自身，供 checkParentLevel 判层级上限用）。
     * 分层下探用 visited 去重，库里已有脏环时也能终止，与 {@code collectSelfAndDescendants(List, childMap)} 同一口径
     *
     * @param categoryId 分类id
     * @param childMap   父id -> 直接子级集合
     * @return 自身以下的层数
     */
    private int subtreeDepth(Long categoryId, Map<Long, List<AssetCategory>> childMap) {
        Set<Long> visited = new HashSet<>();
        visited.add(categoryId);
        List<Long> cursors = CollUtil.toList(categoryId);
        int depth = NumberConstants.ZERO;
        while (CollUtil.isNotEmpty(cursors)) {
            List<Long> next = new ArrayList<>();
            for (Long parentId : cursors) {
                for (AssetCategory child : childMap.getOrDefault(parentId, new ArrayList<>())) {
                    if (visited.add(child.getCategoryId())) {
                        next.add(child.getCategoryId());
                    }
                }
            }
            if (CollUtil.isNotEmpty(next)) {
                depth++;
            }
            cursors = next;
        }
        return depth;
    }

    /**
     * 批量收集自身及全部子孙 id：广度优先逐层下探，LinkedHashSet 保持顺序并去重（已收录的节点不再下探，父链成环时自然终止）
     *
     * @param ids      起始分类id集合
     * @param childMap 父id -> 直接子级集合
     * @return 含自身与子孙的id集合
     */
    private Set<Long> collectSelfAndDescendants(List<Long> ids, Map<Long, List<AssetCategory>> childMap) {
        Set<Long> result = new LinkedHashSet<>(ids);
        List<Long> cursors = new ArrayList<>(ids);
        while (CollUtil.isNotEmpty(cursors)) {
            List<Long> next = new ArrayList<>();
            for (Long parentId : cursors) {
                List<AssetCategory> children = childMap.get(parentId);
                if (CollUtil.isEmpty(children)) {
                    continue;
                }
                for (AssetCategory child : children) {
                    if (result.add(child.getCategoryId())) {
                        next.add(child.getCategoryId());
                    }
                }
            }
            cursors = next;
        }
        return result;
    }

    /**
     * 按上级分组出「父id -> 直接子级集合」，挂在根下的一级分类不入 map（根节点需从分类集合自身筛出）
     *
     * @param categories 分类集合
     * @return 父id -> 直接子级集合
     */
    private Map<Long, List<AssetCategory>> childMap(Collection<AssetCategory> categories) {
        return categories.stream()
                .filter(category -> !isRoot(category.getParentId()))
                .collect(Collectors.groupingBy(AssetCategory::getParentId));
    }

    /**
     * 分类集合转 id -> 分类映射，id 重复时保留第一个（不抛异常）
     *
     * @param categories 分类集合
     * @return 分类id -> 分类
     */
    private Map<Long, AssetCategory> toMap(List<AssetCategory> categories) {
        return categories.stream().collect(Collectors.toMap(AssetCategory::getCategoryId,
                Function.identity(), (c1, c2) -> c1));
    }

    /**
     * 是否挂在根下：上级为 null 或 0 都算一级分类
     *
     * @param parentId 上级id
     * @return 是否根上级
     */
    private boolean isRoot(Long parentId) {
        return Objects.isNull(parentId) || ROOT_PARENT_ID.equals(parentId);
    }

    /**
     * 上级 id 归一：根上级的 null 统一成 0，便于等值比较与落库
     *
     * @param parentId 上级id
     * @return 归一后的上级id
     */
    private Long normalizeParentId(Long parentId) {
        return isRoot(parentId) ? ROOT_PARENT_ID : parentId;
    }
}
