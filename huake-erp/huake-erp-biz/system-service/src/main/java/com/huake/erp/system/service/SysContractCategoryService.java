package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.vo.req.ContractCategoryReqVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.ContractTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysContractCategory;
import com.huake.erp.model.system.enums.ContractBusinessCategoryEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.ContractCategoryTreeSortVo;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.ContractCategoryRespVo;
import com.huake.erp.model.system.vo.resp.ContractCategoryTreeDepthVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.SysContractCategoryMapper;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.util.CommonSortUtil;
import com.huake.erp.user.vo.req.CommonDataVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 合同分类服务实现类
 */
@Slf4j
@Service
public class SysContractCategoryService extends ServiceImpl<SysContractCategoryMapper, SysContractCategory> {

    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private I18nConverter i18nConverter;

    public BaseResult<List<ContractCategoryRespVo>> getCategoryTree(Integer contractType, Integer settingUp) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        LambdaQueryWrapper<SysContractCategory> queryWrapper = new LambdaQueryWrapper<SysContractCategory>()
                .eq(SysContractCategory::getOrgId, orgId)
                .eq(SysContractCategory::getContractType, contractType)
                .orderByDesc(SysContractCategory::getCreateTime);
        if (NumberConstants.INTEGER_ZERO.equals(settingUp)) {
            queryWrapper.eq(SysContractCategory::getEnabled, true);
            if (ContractTypeEnum.BUSINESS.getValue().equals(contractType)) {
                queryWrapper.and(scope -> scope.in(SysContractCategory::getCategoryCode, List.of(ContractBusinessCategoryEnum.SALE.getCode(),
                                ContractBusinessCategoryEnum.PURCHASE.getCode(), ContractBusinessCategoryEnum.OUTSOURCING.getCode()))
                        .or().apply("category_code REGEXP {0}", ContractBusinessCategoryEnum.CODE_PATTERN));
            }
        }

        List<SysContractCategory> list = list(queryWrapper);

        if (CollUtil.isEmpty(list)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }

        List<ContractCategoryRespVo> respVoList = list.stream()
                .map(category -> BeanUtil.copyProperties(category, ContractCategoryRespVo.class))
                .toList();

        // 构建树形结构
        Map<Long, List<ContractCategoryRespVo>> parentMap = respVoList.stream()
                .filter(c -> ObjectUtil.isNotNull(c.getParentId()))
                .collect(Collectors.groupingBy(ContractCategoryRespVo::getParentId));

        respVoList.forEach(c -> {
            List<ContractCategoryRespVo> children = parentMap.get(c.getCategoryId());
            if (CollUtil.isNotEmpty(children)) {
                c.setChildren(children);
            }
        });

        // 获取顶层节点 (通常 parentId 为 0 或 null, 这里根据前端传入可能是0)
        List<ContractCategoryRespVo> rootList = respVoList.stream()
                .filter(c -> ObjectUtil.isNull(c.getParentId()) || Objects.equals(c.getParentId(), NumberConstants.LONG_ZERO))
                .toList();

        return BaseResult.ofSuccess(rootList);
    }

    public BaseResult<Integer> addCategory(ContractCategoryReqVo reqVo) {
        requireWritable(reqVo.getContractType());
        if (CharSequenceUtil.isBlank(reqVo.getCategoryCnName())) {
            throw new ServiceException(FmsErrorCode.CONTRACT_CATEGORY_DISABLED);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();

        // 校验同级下名称是否重复
        LambdaQueryWrapper<SysContractCategory> wrapper = new LambdaQueryWrapper<SysContractCategory>()
                .eq(SysContractCategory::getCategoryCnName, reqVo.getCategoryCnName())
                .eq(SysContractCategory::getParentId, reqVo.getParentId())
                .eq(SysContractCategory::getContractType, reqVo.getContractType())
                .eq(SysContractCategory::getOrgId, orgId);
        Long count = baseMapper.selectCount(wrapper);
        if (count > 0) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_NAME_EXIST);
        }

        Long parentId = reqVo.getParentId();
        if (ObjectUtil.isNotNull(parentId) && !Objects.equals(parentId, NumberConstants.LONG_ZERO)) {
            SysContractCategory parentNode = baseMapper.selectById(parentId);
            if (ObjectUtil.isNull(parentNode)
                    || !Objects.equals(parentNode.getOrgId(), orgId)
                    || !Objects.equals(parentNode.getContractType(), reqVo.getContractType())) {
                return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_PARENT_NOT_EXIST);
            }
            if (Boolean.TRUE.equals(parentNode.getInitData())) {
                return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_INIT_CANNOT_ADD_CHILD);
            }
            int nodeDepth = baseMapper.getNodeDepth(reqVo.getContractType(), orgId, parentId);
            if (nodeDepth > NumberConstants.TWO) {
                return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_LEVEL_OUT_OF_RANGE);
            }
        }

        SysContractCategory category = new SysContractCategory();
        BeanUtil.copyProperties(reqVo, category);
        category.setCreateName(user.getRealName());
        category.setCategoryId(IdWorker.getId());
        category.setOrgId(orgId);
        category.setTenantId(tenantId);
        category.setInitData(Boolean.FALSE);
        category.setEnabled(reqVo.getEnabled() == null || reqVo.getEnabled());

        // 生成编码
        SysRuleBillCodeEnum ruleCodeEnum;
        BizSourceBillTypeEnum sourceBillTypeEnum;
        if (ContractTypeEnum.ADMINISTRATIVE.getValue().equals(category.getContractType())) {
            ruleCodeEnum = SysRuleBillCodeEnum.CONTRACT_CATEGORY_ADMINISTRATIVE;
            sourceBillTypeEnum = BizSourceBillTypeEnum.CONTRACT_CATEGORY_ADMINISTRATIVE;
        } else if (ContractTypeEnum.BUSINESS.getValue().equals(category.getContractType())) {
            ruleCodeEnum = SysRuleBillCodeEnum.CONTRACT_CATEGORY_BUSINESS;
            sourceBillTypeEnum = BizSourceBillTypeEnum.CONTRACT_CATEGORY_BUSINESS;
        } else {
            ruleCodeEnum = SysRuleBillCodeEnum.CONTRACT_CATEGORY_COMMERCIAL;
            sourceBillTypeEnum = BizSourceBillTypeEnum.CONTRACT_CATEGORY_COMMERCIAL;
        }

        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                ruleCodeEnum,
                sourceBillTypeEnum,
                category.getCategoryId(),
                category.getCategoryCode(),
                category.getOrgId(),
                category.getTenantId()
        );
        category.setCategoryCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));

        baseMapper.insert(category);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Integer> updateCategory(ContractCategoryReqVo reqVo) {
        if (ObjectUtil.isNull(reqVo.getCategoryId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        SysContractCategory dbCategory = baseMapper.selectById(reqVo.getCategoryId());
        if (ObjectUtil.isNull(dbCategory)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        checkCategory(dbCategory);
        if (!Objects.equals(dbCategory.getContractType(), reqVo.getContractType())) {
            throw new ServiceException(FmsErrorCode.CONTRACT_READ_ONLY_FIELD);
        }
        if (Boolean.TRUE.equals(dbCategory.getInitData())) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_INIT_CANNOT_EDIT_OR_DELETE);
        }

        Long orgId = SecurityUtil.getUser().getOrgId();
        ContractCategoryTreeDepthVo treeInfo =
                baseMapper.getTreeDepth(dbCategory.getContractType(), orgId, reqVo.getCategoryId());
        List<String> childIds = Splitter.on(',').trimResults().omitEmptyStrings()
                .splitToList(ObjectUtil.defaultIfNull(treeInfo.getChildIds(), ""));
        if (childIds.contains(String.valueOf(reqVo.getParentId()))) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_NOT_CHOOSE_ONESELF);
        }
        Long parentId = reqVo.getParentId();
        if (ObjectUtil.isNotNull(parentId) && !Objects.equals(parentId, NumberConstants.LONG_ZERO)) {
            SysContractCategory parentNode = baseMapper.selectById(parentId);
            if (ObjectUtil.isNull(parentNode)
                    || !Objects.equals(parentNode.getOrgId(), orgId)
                    || !Objects.equals(parentNode.getContractType(), reqVo.getContractType())) {
                return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_PARENT_NOT_EXIST);
            }
            if (Boolean.TRUE.equals(parentNode.getInitData())) {
                return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_INIT_CANNOT_ADD_CHILD);
            }
            int nodeDepth = baseMapper.getNodeDepth(reqVo.getContractType(), orgId, parentId);
            if ((nodeDepth + ObjectUtil.defaultIfNull(treeInfo.getTreeDepth(), NumberConstants.ONE))
                    > NumberConstants.THREE) {
                return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_LEVEL_OUT_OF_RANGE);
            }
        }

        // 校验同级下名称是否重复 (排除自己)
        LambdaQueryWrapper<SysContractCategory> wrapper = new LambdaQueryWrapper<SysContractCategory>()
                .eq(SysContractCategory::getCategoryCnName, reqVo.getCategoryCnName())
                .eq(SysContractCategory::getParentId, reqVo.getParentId())
                .eq(SysContractCategory::getContractType, reqVo.getContractType())
                .eq(SysContractCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .ne(SysContractCategory::getCategoryId, reqVo.getCategoryId());
        Long count = baseMapper.selectCount(wrapper);
        if (count > 0) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_NAME_EXIST);
        }

        SysContractCategory category = new SysContractCategory();
        BeanUtil.copyProperties(reqVo, category);
        category.setInitData(dbCategory.getInitData());
        baseMapper.updateById(category);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Integer> deleteCategory(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofSuccess();
        }
        checkCategories(idList);

        Long initCount = baseMapper.selectCount(new LambdaQueryWrapper<SysContractCategory>()
                .eq(SysContractCategory::getInitData, true)
                .in(SysContractCategory::getCategoryId, idList));
        if (initCount > 0) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_INIT_CANNOT_EDIT_OR_DELETE);
        }

        // 1. 校验是否包含子分类
        Long childCount = baseMapper.countChildByIds(idList);
        if (childCount > 0) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_HAS_CHILD_CANT_DELETE);
        }

        // 2. 校验是否关联合同信息
        Long contractCount = baseMapper.countContractByCategoryIds(idList);
        if (contractCount > 0) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_HAS_CONTRACT_CANT_DELETE);
        }

        int i = baseMapper.deleteByIds(idList);
        return BaseResult.ofSuccess(i);
    }

    /**
     * 获取合同分类详情
     */
    public BaseResult<ContractCategoryRespVo> getCategoryDetail(Long id) {
        SysContractCategory category = baseMapper.selectById(id);
        // 分类属于其它组织时按无数据处理，避免用其它组织的id查看分类
        if (ObjectUtil.isNull(category) || !Objects.equals(category.getOrgId(), SecurityUtil.getSimpleUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        if (ObjectUtil.equals(CommonConstants.SYSTEM_BY, category.getCreateBy())) {
            Locale locale = UserLocaleContextHolder.getLocale();
            category.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
        }
        ContractCategoryRespVo respVo = new ContractCategoryRespVo();
        BeanUtil.copyProperties(category, respVo);
        return BaseResult.ofSuccess(respVo);
    }


    /**
     * 合同分类分页（SQL 联查上级分类中文名称）
     *
     * @param reqVo 查询入参
     */
    public BaseResult<Page<ContractCategoryRespVo>> getCategoryPage(ContractCategoryReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        Page<ContractCategoryRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<ContractCategoryRespVo> categoryPage = baseMapper.selectCategoryPage(page, reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        categoryPage.getRecords().forEach(v -> {
            if (ObjectUtil.equals(CommonConstants.SYSTEM_BY, v.getCreateBy())) {
                v.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(categoryPage);
    }

    /**
     * 合同分类排序
     *
     * @param treeSort 排序数据
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> sort(ContractCategoryTreeSortVo treeSort) {
        requireWritable(treeSort.getContractType());
        List<Long> categoryIds = Lists.newArrayList();
        int depth = CommonSortUtil.getCategoryIds(treeSort.getIdList(), categoryIds, NumberConstants.ZERO);
        if (CollUtil.isEmpty(categoryIds)) {
            return BaseResult.ofSuccess();
        }
        if (depth > NumberConstants.THREE) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_LEVEL_OUT_OF_RANGE);
        }

        List<SysContractCategory> categoryList = listContractCategory(treeSort.getContractType());
        Map<Long, Long> categoryMap = categoryList.stream()
                .collect(Collectors.toMap(SysContractCategory::getCategoryId, SysContractCategory::getParentId));

        long count = categoryIds.stream().filter(categoryId -> !categoryMap.containsKey(categoryId)).count();
        if (!Objects.equals(count, NumberConstants.LONG_ZERO)) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_DELETE_NOT_SORT);
        }

        Map<Long, Integer> categorySort = Maps.newHashMap();
        List<SysContractCategory> updateCategoryList =
                getSortCategory(treeSort.getIdList(), categoryMap, categorySort);

        for (Map.Entry<Long, Long> entry : categoryMap.entrySet()) {
            Integer sort = categorySort.getOrDefault(entry.getValue(), NumberConstants.ZERO);
            SysContractCategory category = new SysContractCategory();
            category.setCategoryId(entry.getKey());
            category.setSort(sort + 1);
            category.setParentId(entry.getValue());
            updateCategoryList.add(category);
            categorySort.put(entry.getValue(), category.getSort());
        }

        BaseResult<Object> result = checkDuplicateName(updateCategoryList, categoryList);
        if (Objects.nonNull(result)) {
            return result;
        }

        updateBatchById(updateCategoryList);
        return BaseResult.ofSuccess();
    }

    private List<SysContractCategory> listContractCategory(Integer contractType) {
        return list(new LambdaQueryWrapper<SysContractCategory>()
                .eq(SysContractCategory::getContractType, contractType)
                .eq(SysContractCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .orderByAsc(SysContractCategory::getParentId)
                .orderByAsc(SysContractCategory::getSort));
    }

    private BaseResult<Object> checkDuplicateName(List<SysContractCategory> updateCategoryList,
                                                  List<SysContractCategory> categoryList) {
        Map<Long, String> nameMap = categoryList.stream()
                .collect(Collectors.toMap(SysContractCategory::getCategoryId, SysContractCategory::getCategoryCnName));

        Map<Long, List<SysContractCategory>> parentMap =
                updateCategoryList.stream().collect(Collectors.groupingBy(SysContractCategory::getParentId));
        for (Map.Entry<Long, List<SysContractCategory>> entry : parentMap.entrySet()) {
            Set<String> names = entry.getValue().stream()
                    .map(category -> nameMap.get(category.getCategoryId()))
                    .collect(Collectors.toSet());
            if (names.size() != entry.getValue().size()) {
                return BaseResult.ofFailWithArgs(FmsErrorCode.CONTRACT_CATEGORY_DUPLICATE_NAME_NOT_SORT,
                        nameMap.getOrDefault(entry.getKey(), "根目录"));
            }
        }
        return null;
    }

    private List<SysContractCategory> getSortCategory(List<CommonDataVo> categorySortList,
                                                      Map<Long, Long> categoryMap,
                                                      Map<Long, Integer> categorySort) {
        List<SysContractCategory> updateBatch = Lists.newArrayList();
        if (CollUtil.isEmpty(categorySortList)) {
            return updateBatch;
        }

        for (int i = 0; i < categorySortList.size(); i++) {
            SysContractCategory category = new SysContractCategory();
            category.setCategoryId(categorySortList.get(i).getId());
            category.setParentId(NumberConstants.LONG_ZERO);
            category.setSort(i + 1);
            updateBatch.add(category);
            categoryMap.remove(category.getCategoryId());
            categorySort.put(category.getParentId(), category.getSort());
        }

        for (CommonDataVo commonDataVo : categorySortList) {
            updateBatch.addAll(getSortChildCategory(commonDataVo, categoryMap, categorySort));
        }
        return updateBatch;
    }

    private Collection<SysContractCategory> getSortChildCategory(CommonDataVo commonDataVo,
                                                                 Map<Long, Long> categoryMap,
                                                                 Map<Long, Integer> categorySort) {
        List<SysContractCategory> updateBatch = Lists.newArrayList();
        List<CommonDataVo> childList = commonDataVo.getChildList();
        if (CollUtil.isEmpty(childList)) {
            return updateBatch;
        }

        for (int i = 0; i < childList.size(); i++) {
            SysContractCategory category = new SysContractCategory();
            category.setCategoryId(childList.get(i).getId());
            category.setParentId(commonDataVo.getId());
            category.setSort(i + 1);
            updateBatch.add(category);
            categoryMap.remove(category.getCategoryId());
            categorySort.put(category.getParentId(), category.getSort());
        }

        for (CommonDataVo childSort : childList) {
            updateBatch.addAll(getSortChildCategory(childSort, categoryMap, categorySort));
        }
        return updateBatch;
    }

    public SysContractCategory getOrgNonGroupedCategory(Integer contractType, Long currentOrgId) {
        return baseMapper.getOrgNonGroupedCategory(contractType, currentOrgId);
    }

    /**
     * 校验合同分类是否可以删除
     */
    public BaseResult<Integer> deleteCategoryCheck(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNSELECTED_DATA);
        }
        checkCategories(idList);

        Long initCount = baseMapper.selectCount(new LambdaQueryWrapper<SysContractCategory>()
                .eq(SysContractCategory::getInitData, true)
                .in(SysContractCategory::getCategoryId, idList));
        if (initCount > 0) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_INIT_CANNOT_EDIT_OR_DELETE);
        }

        // 1. 校验是否包含子分类
        Long childCount = baseMapper.countChildByIds(idList);
        if (childCount > 0) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_HAS_CHILD_CANT_DELETE);
        }

        // 2. 校验是否关联合同信息
        Long contractCount = baseMapper.countContractByCategoryIds(idList);
        if (contractCount > 0) {
            return BaseResult.ofFail(FmsErrorCode.CONTRACT_CATEGORY_HAS_CONTRACT_CANT_DELETE);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 分类启停，整批校验后更新；固定业务分类不开放维护。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> setEnabled(List<Long> ids, boolean enabled) {
        checkCategories(ids);
        if (listByIds(ids).stream().anyMatch(category -> Boolean.TRUE.equals(category.getInitData()))) {
            throw new ServiceException(FmsErrorCode.CONTRACT_CATEGORY_INIT_CANNOT_EDIT_OR_DELETE);
        }
        update(new LambdaUpdateWrapper<SysContractCategory>().in(SysContractCategory::getCategoryId, ids)
                .eq(SysContractCategory::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .set(SysContractCategory::getEnabled, enabled));
        return BaseResult.ofSuccess();
    }

    private void checkCategories(List<Long> ids) {
        if (CollUtil.isEmpty(ids) || ids.stream().anyMatch(Objects::isNull)) {
            throw new ServiceException(FmsErrorCode.CONTRACT_CATEGORY_DISABLED);
        }
        List<SysContractCategory> categories = listByIds(ids);
        if (categories.size() != new HashSet<>(ids).size()) {
            throw new ServiceException(FmsErrorCode.CONTRACT_CATEGORY_DISABLED);
        }
        categories.forEach(this::checkCategory);
    }

    private void checkCategory(SysContractCategory category) {
        if (!Objects.equals(category.getOrgId(), SecurityUtil.getSimpleUser().getOrgId())) {
            throw new ServiceException(FmsErrorCode.CONTRACT_CATEGORY_DISABLED);
        }
        requireWritable(category.getContractType());
    }

    private void requireWritable(Integer type) {
        if (ContractTypeEnum.BUSINESS.getValue().equals(type)) {
            throw new ServiceException(FmsErrorCode.CONTRACT_FIXED_CATEGORY);
        }
        if (!ContractTypeEnum.ADMINISTRATIVE.getValue().equals(type) && !ContractTypeEnum.COMMERCIAL.getValue().equals(type)) {
            throw new ServiceException(FmsErrorCode.CONTRACT_CATEGORY_DISABLED);
        }
        String permission = "fms:contract:" + (ContractTypeEnum.ADMINISTRATIVE.getValue().equals(type) ? "administrative" : "commercial") + ":catagory:set";
        if (SecurityUtil.getUser().getMenuList() == null || SecurityUtil.getUser().getMenuList().stream()
                .noneMatch(menu -> Objects.equals(menu.getPermission(), permission))) {
            throw new ServiceException(FmsErrorCode.CONTRACT_PERMISSION_DENIED);
        }
    }
}
