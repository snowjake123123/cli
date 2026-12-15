package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.bp.dao.BpCategoryCorrelationMapper;
import com.huake.erp.bp.dao.BpCategoryMapper;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.entity.BpCategoryCorrelation;
import com.huake.erp.bp.vo.req.BpCategoryVo;
import com.huake.erp.bp.vo.req.BpVerifyArchivesCountReqVo;
import com.huake.erp.bp.vo.resp.BpCategoryRespVo;
import com.huake.erp.bp.vo.resp.BpCategoryTreeDepthVo;
import com.huake.erp.bp.vo.resp.app.BpAppCategoryRespVo;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.util.CommonSortUtil;
import com.huake.erp.user.vo.req.CommonDataVo;
import com.huake.erp.user.vo.req.CommonPartnerTreeSortVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 供货商/承运商/服务商 分类信息服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-12
 */
@Slf4j
@Service
public class BpCategoryService extends ServiceImpl<BpCategoryMapper, BpCategory> {

    @Resource
    private BpCategoryService categoryService;
    @Resource
    private BpCategoryMapper categoryMapper;
    @Resource
    private BpCategoryCorrelationMapper categoryCorrelationMapper;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    /**
     * 新增 供货商/承运商/服务商 分类信息
     *
     * @param categoryVo 分类实体
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> save(BpCategoryVo categoryVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验同名分类 根据父节点id和分类名称判重，允许不同父节点下子节点重名
        List<BpCategory> namesakeObj = categoryMapper.selectList(new LambdaQueryWrapper<BpCategory>()
                .eq(BpCategory::getObjType, categoryVo.getObjType())
                .eq(BpCategory::getParentId, categoryVo.getParentId())
                .eq(BpCategory::getCategoryName, categoryVo.getCategoryName())
                .eq(BpCategory::getOrgId, user.getOrgId()));
        if (CollUtil.isNotEmpty(namesakeObj)) {
            return BaseResult.ofFail(BpErrorCode.BP_CATEGORY_NAME_EXIST);
        }

        // 系统初始化未分组分类下不允许创建下级节点
        BpCategory parentNode = baseMapper.getById(categoryVo.getParentId(), user.getOrgId());
        if (ObjectUtil.isNotNull(parentNode) && Boolean.TRUE.equals(parentNode.getInitData())) {
            return BaseResult.ofFail(BpErrorCode.BP_INIT_DATA_CANNOT_ADD_CHILD_NODE);
        }

        // 判断层级，超过 3 层限制新增
        int nodeDepth = categoryMapper.getNodeDepth(categoryVo.getObjType(), categoryVo.getParentId());
        if (nodeDepth > NumberConstants.TWO) {
            return BaseResult.ofFail(BpErrorCode.BP_LEVEL_OUT_OF_RANGE);
        }

        // 持久化data
        BpCategory category = new BpCategory();
        BeanUtils.copyProperties(categoryVo, category);
        category.setOrgId(user.getOrgId());
        category.setCategoryId(IdWorker.getId());
        if (Objects.equals(category.getObjType(), BusinessPartnerEnum.SUPPLIER.getValue())) {
            // 生成编码并校验
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.SUPPLIERS_CATE, BizSourceBillTypeEnum.SUPPLIER_CATE,
                    category.getCategoryId(), category.getCategoryCode(), user.getOrgId(), user.getTenantId());
            category.setCategoryCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        } else if (Objects.equals(category.getObjType(), BusinessPartnerEnum.CARRIER.getValue())) {
            // 生成编码并校验
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.CARRIERS_CATE, BizSourceBillTypeEnum.CARRIER_CATE,
                    category.getCategoryId(), category.getCategoryCode(), user.getOrgId(), user.getTenantId());
            category.setCategoryCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        } else if (Objects.equals(category.getObjType(), BusinessPartnerEnum.DEALINGS.getValue())) {
            // 生成编码并校验
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.CORRESPONDENCE_UNITS_CATE, BizSourceBillTypeEnum.CORRESPONDENT_CATE,
                    category.getCategoryId(), category.getCategoryCode(), user.getOrgId(), user.getTenantId());
            category.setCategoryCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        }

        categoryMapper.insert(category);
        return BaseResult.ofSuccess(category.getCategoryId().toString());
    }


    /**
     * 批量删除 供货商/承运商/服务商 分类信息（逻辑删除）
     *
     * @param ids id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> remove(List<Long> ids) {
        // 校验参数
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }

        // 系统初始化未分组分类不允许删除
        Long categoryCount = categoryMapper.selectCount(new LambdaQueryWrapper<BpCategory>()
                .eq(BpCategory::getInitData, true)
                .in(BpCategory::getCategoryId, ids));
        if (categoryCount > 0) {
            return BaseResult.ofFail(BpErrorCode.BP_INIT_DATA_CANNOT_EDIT_OR_DELETE);
        }

        // 判断该分类下是否还有子类目，如果有则删除失败
        List<BpCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<BpCategory>()
                .in(BpCategory::getParentId, ids));
        if (CollUtil.isNotEmpty(categories)) {
            return BaseResult.ofFail(BpErrorCode.BP_NOT_MINIMUM_NODE);
        }
        // 判断该分类下是否还有档案信息，如果有则删除失败
        int count = categoryCorrelationMapper.queryCountByCategoryId(ids);
        if (count > 0) {
            return BaseResult.ofFail(BpErrorCode.BP_EXIST_CHILD_NODE);
        }
        categoryMapper.deleteByIds(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改 供货商/承运商/服务商 分类信息
     *
     * @param id         分类id
     * @param categoryVo 修改参数对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> edit(Long id, BpCategoryVo categoryVo) {
        // 校验参数
        BpCategory category = categoryMapper.selectById(id);
        if (ObjectUtil.isNull(category)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }

        // 系统初始化未分组分类不允许编辑
        if (Boolean.TRUE.equals(category.getInitData())) {
            return BaseResult.ofFail(BpErrorCode.BP_INIT_DATA_CANNOT_EDIT_OR_DELETE);
        }

        // 当前节点树的深度
        BpCategoryTreeDepthVo treeInfo = categoryMapper.getTreeDepth(categoryVo.getObjType(), id);
        List<String> childIds = Splitter.on(",").trimResults().splitToList(treeInfo.getChildIds());
        // 判断不能自己以及子节点作为自己的父节点
        if (childIds.contains(String.valueOf(categoryVo.getParentId()))) {
            return BaseResult.ofFail(BpErrorCode.BP_NOT_CHOOSE_ONESELF);
        }
        // 限制树的深度
        int nodeDepth = categoryMapper.getNodeDepth(categoryVo.getObjType(), categoryVo.getParentId());
        if ((nodeDepth + treeInfo.getTreeDepth()) > NumberConstants.THREE) {
            return BaseResult.ofFail(BpErrorCode.BP_LEVEL_OUT_OF_RANGE);
        }

        // 如果修改分类名称，判断是否有重名分类
        BpCategory namesakeObj = categoryMapper.selectOne(new LambdaQueryWrapper<BpCategory>()
                .eq(BpCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(BpCategory::getObjType, categoryVo.getObjType())
                .eq(BpCategory::getParentId, category.getParentId())
                .eq(BpCategory::getCategoryName, categoryVo.getCategoryName())
                .ne(BpCategory::getCategoryId, category.getCategoryId()));
        if (ObjectUtil.isNotNull(namesakeObj)) {
            return BaseResult.ofFail(BpErrorCode.BP_CATEGORY_NAME_EXIST);
        }

        // 持久化修改后的数据
        BeanUtils.copyProperties(categoryVo, category);
        categoryMapper.updateById(category);
        return BaseResult.ofSuccess();
    }

    /**
     * @param categoryList 分类集合
     * @return 分类字符串
     */
    public String getCategoryName(List<? extends BpCategoryCorrelation> categoryList) {
        if (CollUtil.isEmpty(categoryList)) {
            return null;
        }
        List<BpCategory> categories = listByIds(categoryList
                .stream().map(BpCategoryCorrelation::getCategoryId).toList());
        if (CollUtil.isNotEmpty(categories)) {
            return categories.stream()
                    .map(BpCategory::getCategoryName).collect(Collectors.joining(StrPool.COMMA));
        }
        return null;
    }

    /**
     * 查询 供货商/承运商/服务商 分类信息
     *
     * @param bpCategoryVo 查询参数实体类
     * @return 供货商/承运商/服务商 分类
     */
    public BaseResult<List<BpCategory>> findAll(BpCategoryVo bpCategoryVo) {
        // 获取全部节点
        List<BpCategory> allNode = getBpCategory(bpCategoryVo.getObjType());
        if (NumberConstants.INTEGER_ZERO.equals(bpCategoryVo.getSettingUp())) {
            // 分类设置筛除未分组
            allNode = allNode.stream().filter(i -> Boolean.FALSE.equals(i.getInitData())).toList();
        }
        if (NumberConstants.INTEGER_ONE.equals(bpCategoryVo.getSettingUp())) {
            // 有数据时不筛除，没数据时筛除
            Optional<Long> optional = allNode.stream()
                    .filter(i -> Boolean.TRUE.equals(i.getInitData())).map(BpCategory::getCategoryId).findFirst();
            if (optional.isEmpty()) {
                return BaseResult.ofFail(BpErrorCode.BP_ARCHIVES_CATEGORY_INFO_UNUSUAL);
            }
            // 校验分类下是否有档案
            if (NumberConstants.ZERO == verifyArchivesCount(bpCategoryVo.getObjType(), optional.get())) {
                allNode = allNode.stream().filter(i -> Boolean.FALSE.equals(i.getInitData())).toList();
            }
        }
        List<BpCategory> nodeTree = new ArrayList<>();
        for (BpCategory e : allNode) {
            if (NumberUtil.equals(e.getParentId(), NumberConstants.LONG_ZERO)) {
                e.setChildren(getChild(e, allNode));
                nodeTree.add(e);
            }
        }
        // 没有非顶级类目，直接返回顶级类目集合
        return BaseResult.ofSuccess(nodeTree);
    }

    private int verifyArchivesCount(Integer type, Long categoryId) {
        BpVerifyArchivesCountReqVo reqVo = new BpVerifyArchivesCountReqVo();
        reqVo.setId(categoryId);
        int count = 0;
        if (BusinessPartnerEnum.SUPPLIER.getValue().equals(type)) {
            count = categoryCorrelationMapper.querySupplierCountByUngrouped(reqVo);
        }
        if (BusinessPartnerEnum.CARRIER.getValue().equals(type)) {
            count = categoryCorrelationMapper.queryCarrierCountByUngrouped(reqVo);
        }
        if (BusinessPartnerEnum.DEALINGS.getValue().equals(type)) {
            count = categoryCorrelationMapper.queryDealingsCountByUngrouped(reqVo);
        }
        return count;
    }

    /**
     * 获取子目录
     *
     * @param node    当前节点对象
     * @param allNode 全部节点
     */
    private List<BpCategory> getChild(BpCategory node, List<BpCategory> allNode) {
        List<BpCategory> list = new ArrayList<>();
        for (BpCategory e : allNode) {
            if (ObjectUtil.equals(e.getParentId(), node.getCategoryId())) {
                e.setChildren(getChild(e, allNode));
                list.add(e);
            }
        }
        return list;
    }

    /**
     * 查询单个父类目下的所有子类目
     *
     * @param objType 关联类型
     * @param id      供货商分类id
     * @return 子类目集合
     */
    public BaseResult<List<BpCategory>> findList(Long id, Integer objType) {
        List<BpCategory> categoryList = categoryMapper.findList(id, objType, SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(categoryList);
    }

    /**
     * 根据id查询分类信息
     *
     * @param id 分类信息id
     * @return 分类信息
     */
    public BaseResult<BpCategoryRespVo> getById(Long id) {
        // 组织参与查询条件，其它组织的分类查不到即按无数据处理
        BpCategory category = categoryMapper.getById(id, SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNull(category)) {
            return BaseResult.ofFail(BpErrorCode.BP_SELECTED_DATA_NOT_EXIST);
        }
        BpCategoryRespVo categoryRespVo = new BpCategoryRespVo();
        BeanUtils.copyProperties(category, categoryRespVo);
        return BaseResult.ofSuccess(categoryRespVo);
    }

    /**
     * 根据当前节点id获取所有子节点id
     *
     * @param objType    关联类型
     * @param categoryId 当前节点id
     * @return 所有子节点id
     */
    public List<Long> getChildrenId(Long categoryId, Integer objType) {
        return getChildrenIds(Collections.singletonList(categoryId), objType);
    }

    /**
     * 一次加载当前组织的分类树，返回所选分类及全部下级分类 ID，重叠范围去重。
     *
     * @param categoryIds 所选分类 ID 集合
     * @param objType 业务伙伴类型
     * @return 去重后的当前及下级分类 ID，空入参返回空集合
     */
    public List<Long> getChildrenIds(List<Long> categoryIds, Integer objType) {
        if (CollUtil.isEmpty(categoryIds)) {
            return new ArrayList<>();
        }
        log.debug("查询业务伙伴分类范围，objType={}, selectedCount={}", objType, categoryIds.size());
        // 1. 批量加载分类，多个选中节点共用同一份树，避免循环查询数据库。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<BpCategory> allNode = categoryMapper.selectList(new LambdaQueryWrapper<BpCategory>()
                .eq(BpCategory::getObjType, objType)
                .eq(BpCategory::getOrgId, simpleUser.getOrgId()));
        // 2. 复用原递归逻辑，合并所选节点和全部下级并去重。
        List<BpCategory> childCategory = new ArrayList<>();
        for (Long categoryId : categoryIds) {
            getChildren(allNode, categoryId, childCategory);
        }
        List<Long> childIds = childCategory.stream().map(BpCategory::getCategoryId).collect(Collectors.toList());
        childIds.addAll(categoryIds);
        List<Long> result = childIds.stream().distinct().collect(Collectors.toList());
        log.debug("查询业务伙伴分类范围完成，objType={}, selectedCount={}, categoryCount={}", objType, categoryIds.size(), result.size());
        return result;
    }

    /**
     * 获取某个父节点下所有子节点
     *
     * @param allNode    所有节点集合
     * @param categoryId 当前节点id
     * @return 父节点下所有子节点
     */
    private List<BpCategory> getChildren(List<BpCategory> allNode, Long categoryId, List<BpCategory> childCategory) {
        for (BpCategory category : allNode) {
            if (Objects.equals(category.getParentId(), categoryId)) {
                getChildren(allNode, category.getCategoryId(), childCategory);
                childCategory.add(category);
            }
        }
        return childCategory;
    }

    /**
     * 业务伙伴排序
     *
     * @param partnerTreeSort 排序的数据
     * @return 排序是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> sort(CommonPartnerTreeSortVo partnerTreeSort) {
        List<Long> categoryIds = Lists.newArrayList();
        int depth = CommonSortUtil.getCategoryIds(partnerTreeSort.getIdList(), categoryIds, NumberConstants.ZERO);
        if (CollUtil.isEmpty(categoryIds)) {
            return BaseResult.ofSuccess();
        }
        if (depth > NumberConstants.THREE) {
            return BaseResult.ofFail(BpErrorCode.BP_LEVEL_OUT_OF_RANGE);
        }

        List<BpCategory> documentCategoryList = getBpCategory(partnerTreeSort.getObjType());
        // 获取所有数据
        Map<Long, Long> categoryMap = documentCategoryList.stream()
                .collect(Collectors.toMap(BpCategory::getCategoryId, BpCategory::getParentId));

        long count = categoryIds.stream().filter(categoryId -> !categoryMap.containsKey(categoryId)).count();
        if (!Objects.equals(count, NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(BpErrorCode.BP_CATEGORY_DELETE_NOT_SORT);
        }

        // 排序
        Map<Long, Integer> categorySort = Maps.newHashMap();
        List<BpCategory> updatecategoryList =
                getSortCategory(partnerTreeSort.getIdList(), categoryMap, categorySort);

        // 剩余文档分类排序
        for (Map.Entry<Long, Long> entry : categoryMap.entrySet()) {
            Integer sort = categorySort.getOrDefault(entry.getValue(), NumberConstants.ZERO);
            BpCategory category = new BpCategory();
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
        categoryService.updateBatchById(updatecategoryList);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验同一父节点下的子节点名称是否存在重复
     *
     * @param updateCategoryList   需要更新的数据
     * @param documentCategoryList 文档分类数据
     * @return 同一父节点下的子节点名称是否存在重复
     */
    private BaseResult<Object> checkDuplicateName(List<BpCategory> updateCategoryList,
                                                  List<BpCategory> documentCategoryList) {
        // 名称分组
        Map<Long, String> nameMap = documentCategoryList.stream()
                .collect(Collectors.toMap(BpCategory::getCategoryId, BpCategory::getCategoryName));

        // 按照父节点分组
        Map<Long, List<BpCategory>> parentMap =
                updateCategoryList.stream().collect(Collectors.groupingBy(BpCategory::getParentId));
        for (Map.Entry<Long, List<BpCategory>> entry : parentMap.entrySet()) {
            Set<String> names = entry.getValue().stream()
                    .map(category -> nameMap.get(category.getCategoryId())).collect(Collectors.toSet());
            if (names.size() != entry.getValue().size()) {
                String msg = String.format(BpErrorCode.BP_DUPLICATE_NAME_NOT_SORT.getMessage(),
                        nameMap.getOrDefault(entry.getKey(), "根目录"));
                return BaseResult.ofFail(BpErrorCode.BP_DUPLICATE_NAME_NOT_SORT.getCode(), msg);
            }
        }
        return null;
    }

    /**
     * 获取需要更新的文档分类信息
     *
     * @param sysCategorySortList 排序的文档分类信息
     * @param categoryMap         所有文档分类信息
     * @param categorySort        父文档分类的排序
     * @return 需要更新的文档分类门信息
     */
    private List<BpCategory> getSortCategory(List<CommonDataVo> sysCategorySortList,
                                             Map<Long, Long> categoryMap, Map<Long, Integer> categorySort) {
        List<BpCategory> updateBatch = Lists.newArrayList();
        if (CollUtil.isEmpty(sysCategorySortList)) {
            return updateBatch;
        }

        for (int i = 0; i < sysCategorySortList.size(); i++) {
            BpCategory category = new BpCategory();
            category.setCategoryId(sysCategorySortList.get(i).getId());
            category.setParentId(NumberConstants.LONG_ZERO);
            category.setSort(i + 1);
            updateBatch.add(category);

            // 删除数据
            categoryMap.remove(category.getCategoryId());

            // 设置排序
            categorySort.put(category.getParentId(), category.getSort());
        }

        // 设置子文档分类数据
        for (CommonDataVo commonDataVo : sysCategorySortList) {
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
    private Collection<BpCategory> getSortChildCategory(CommonDataVo commonDataVo, Map<Long, Long> categoryMap,
                                                        Map<Long, Integer> categorySort) {
        List<BpCategory> updateBatch = Lists.newArrayList();
        List<CommonDataVo> childList = commonDataVo.getChildList();
        if (CollUtil.isEmpty(childList)) {
            return updateBatch;
        }

        for (int i = 0; i < childList.size(); i++) {
            BpCategory category = new BpCategory();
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
     * 获取所有分类信息
     *
     * @param objType 分类数据
     * @return 所有分类数据
     */
    private List<BpCategory> getBpCategory(Integer objType) {
        return categoryMapper.selectList(new LambdaQueryWrapper<BpCategory>()
                .eq(BpCategory::getObjType, objType)
                .eq(BpCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .orderByAsc(BpCategory::getParentId).orderByAsc(BpCategory::getSort));
    }

    /**
     * app获取供货商分类列表
     *
     * @return 供货商分类列表
     */
    public BaseResult<List<BpAppCategoryRespVo>> listAppCategory(Integer type) {
        List<BpAppCategoryRespVo> appCategoryRespVos =
                categoryMapper.listAppCategory(type, SecurityUtil.getUser().getOrgId());
        Optional<Long> optional = appCategoryRespVos.stream().filter(i -> Boolean.TRUE.equals(i.getInitData()))
                .map(BpAppCategoryRespVo::getCategoryId).findFirst();
        if (optional.isEmpty()) {
            throw new ServiceException(BpErrorCode.BP_ARCHIVES_CATEGORY_INFO_UNUSUAL);
        }
        if (NumberConstants.ZERO == verifyArchivesCount(type, optional.get())) {
            appCategoryRespVos = appCategoryRespVos.stream()
                    .filter(i -> Boolean.FALSE.equals(i.getInitData())).toList();
        }
        List<BpAppCategoryRespVo> nodeTree = new ArrayList<>();
        for (BpAppCategoryRespVo e : appCategoryRespVos) {
            if (NumberUtil.equals(e.getParentId(), NumberConstants.LONG_ZERO)) {
                e.setChildren(getChild(e, appCategoryRespVos));
                nodeTree.add(e);
            }
        }
        return BaseResult.ofSuccess(nodeTree);
    }

    /**
     * 获取子目录
     *
     * @param node    当前节点对象
     * @param allNode 全部节点
     */
    private List<BpAppCategoryRespVo> getChild(BpAppCategoryRespVo node, List<BpAppCategoryRespVo> allNode) {
        List<BpAppCategoryRespVo> list = new ArrayList<>();
        for (BpAppCategoryRespVo e : allNode) {
            if (ObjectUtil.equals(e.getParentId(), node.getCategoryId())) {
                e.setChildren(getChild(e, allNode));
                list.add(e);
            }
        }
        return list;
    }

    /**
     * 根据分类名称查询分类信息
     *
     * @param orgId         组织id
     * @param categoryNames 分类名称
     * @return 分类集合
     */
    public List<BpCategory> listCategoryByName(Long orgId, List<String> categoryNames) {
        return baseMapper.listCategoryByName(orgId, categoryNames);
    }

}
