package com.huake.erp.edm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.EdmCustomerGroupMapper;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmCustomerGroup;
import com.huake.erp.model.edm.entity.EdmInnerCustomer;
import com.huake.erp.model.edm.entity.EdmOuterCustomer;
import com.huake.erp.model.edm.vo.EdmCustomerGroupMergeVo;
import com.huake.erp.model.edm.vo.EdmCustomerGroupPageVo;
import com.huake.erp.model.edm.vo.EdmCustomerVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class EdmCustomerGroupService extends ServiceImpl<EdmCustomerGroupMapper, EdmCustomerGroup> {

    @Resource
    private EdmCustomerGroupMapper edmCustomerGroupMapper;
    @Resource
    private EdmInnerCustomerService edmInnerCustomerService;
    @Resource
    private EdmOuterCustomerService edmOuterCustomerService;

    public Page<EdmCustomerGroup> getPage(EdmCustomerGroupPageVo edmCustomerGroupPageVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        edmCustomerGroupPageVo.setOrgId(user.getOrgId());
        Date endTime = edmCustomerGroupPageVo.getEndTime();
        if (Objects.nonNull(endTime)) {
            edmCustomerGroupPageVo.setEndTime(DateUtil.endOfDay(endTime));
        }
        Page<EdmCustomerGroup> page = new Page<>(edmCustomerGroupPageVo.getPageNum(), edmCustomerGroupPageVo.getPageSize());
        return edmCustomerGroupMapper.getPage(page, edmCustomerGroupPageVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmCustomerGroup> insert(EdmCustomerGroup edmCustomerGroup) {
        if (checkGroupName(edmCustomerGroup)) {
            throw new ServiceException(EdmErrorCode.E69818);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        edmCustomerGroup.setOrgId(orgId);
        edmCustomerGroupMapper.insert(edmCustomerGroup);
        return BaseResult.ofSuccess(edmCustomerGroup);
    }

    public BaseResult<EdmCustomerGroup> getEdmCustomerGroupById(Long id) {
        EdmCustomerGroup edmCustomerGroup = selectOneGroupById(id);
        // 客群属于其它组织时按无数据处理
        if (!Objects.equals(edmCustomerGroup.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(edmCustomerGroup);
    }

    /**
     * 查询单个客群
     *
     * @param id 客群id
     * @return {@link EdmCustomerGroup }
     */
    public EdmCustomerGroup selectOneGroupById(Long id) {
        if (Objects.isNull(id)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        EdmCustomerGroup edmCustomerGroup = baseMapper.selectById(id);
        if (Objects.isNull(edmCustomerGroup)) {
            throw new ServiceException(AdminErrorCode.NOT_EXIST);
        }
        return edmCustomerGroup;
    }

    /**
     * 通过客群id获取客群
     *
     * @param ids 客群id
     * @return {@link List }<{@link EdmCustomerGroup }>
     */
    public List<EdmCustomerGroup> listByGroupIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return baseMapper.selectGroupByIds(ids);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmCustomerGroup> updateEdmCustomerGroupById(EdmCustomerGroup edmCustomerGroup) {
        if (checkGroupName(edmCustomerGroup)) {
            throw new ServiceException(EdmErrorCode.E69818);
        }
        EdmCustomerGroup existEdmCustomerGroup = getById(edmCustomerGroup.getId());
        if (Objects.isNull(existEdmCustomerGroup)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        edmCustomerGroup.setType(existEdmCustomerGroup.getType());
        baseMapper.updateEdmCustomerGroupById(edmCustomerGroup);
        return BaseResult.ofSuccess(edmCustomerGroup);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<EdmCustomerGroup> edmCustomerGroups = listByGroupIds(ids);
        if (CollUtil.isEmpty(edmCustomerGroups)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        // 删除客户信息
        Map<Integer, List<Long>> edmCustomerGroupMap = edmCustomerGroups.stream()
                .collect(Collectors.groupingBy(EdmCustomerGroup::getType, Collectors.mapping(EdmCustomerGroup::getId, Collectors.toList())));
        if (edmCustomerGroupMap.containsKey(0)) {
            if (edmCustomerGroups.stream().anyMatch(edmCustomerGroup -> !userId.equals(edmCustomerGroup.getCreateBy()))) {
                throw new ServiceException(EdmErrorCode.E69819);
            }
            edmInnerCustomerService.deleteByGroupIds(edmCustomerGroupMap.get(0));
        } else if (edmCustomerGroupMap.containsKey(1)) {
            edmOuterCustomerService.deleteByGroupIds(edmCustomerGroupMap.get(1));
        }
        // 删除客群
        LambdaUpdateWrapper<EdmCustomerGroup> lqw = new LambdaUpdateWrapper<>();
        lqw.set(EdmCustomerGroup::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(CollUtil.isNotEmpty(ids), EdmCustomerGroup::getId, ids);
        int delete = baseMapper.update(lqw);
        return BaseResult.ofSuccess(delete);
    }

    /**
     * 通过客群id获取客户信息（内部/外部）
     *
     * @param groupId 客群id
     * @param orgId   组织id
     * @return {@link List }<{@link EdmCustomerVo }>
     */
    public List<EdmCustomerVo> getEdmCustomersByGroupId(Long groupId, Long orgId) {
        EdmCustomerGroup edmCustomerGroup = selectOneGroupById(groupId);
        List<EdmCustomerVo> customers = new ArrayList<>();
        // 群组类型，0: 内部客群，1: 外部客群
        if (edmCustomerGroup.getType() == 0) {
            List<EdmInnerCustomer> edmInnerCustomers = edmInnerCustomerService.getAvailableCustomersByGroupIds(Lists.newArrayList(groupId), orgId);
            if (CollUtil.isNotEmpty(edmInnerCustomers)) {
                edmInnerCustomers.forEach(
                        edmInnerCustomer -> {
                            EdmCustomerVo edmCustomerVo = new EdmCustomerVo();
                            BeanUtil.copyProperties(edmInnerCustomer, edmCustomerVo);
                            edmCustomerVo.setName(edmInnerCustomer.getCustomerName());
                            customers.add(edmCustomerVo);
                        }
                );
            }
        } else if (edmCustomerGroup.getType() == 1) {
            List<EdmOuterCustomer> edmOuterCustomers = edmOuterCustomerService.getEdmOuterCustomersByGroupIds(Lists.newArrayList(groupId));
            if (CollUtil.isNotEmpty(edmOuterCustomers)) {
                edmOuterCustomers.forEach(
                        edmOuterCustomer -> {
                            EdmCustomerVo edmCustomerVo = new EdmCustomerVo();
                            BeanUtil.copyProperties(edmOuterCustomer, edmCustomerVo);
                            customers.add(edmCustomerVo);
                        }
                );
            }
        }
        if (CollUtil.isNotEmpty(customers)) {
            Map<String, EdmCustomerVo> customerVoMap = customers.stream()
                    .collect(Collectors.toMap(EdmCustomerVo::getEmail, Function.identity(), (e1, e2) -> e1.getUpdateTime().after(e2.getUpdateTime()) ? e1 : e2));
            return new ArrayList<>(customerVoMap.values());
        }
        return customers;
    }

    /**
     * 通过客群id获取客户信息（内部/外部）
     *
     * @param groupIds 客群集合
     * @return {@link List }<{@link EdmCustomerVo }>
     */
    public List<EdmCustomerVo> getEdmCustomersByGroupIds(List<Long> groupIds, Long orgId) {
        List<EdmCustomerGroup> edmCustomerGroups = listByGroupIds(groupIds);
        if (CollUtil.isEmpty(edmCustomerGroups)) {
            throw new ServiceException(EdmErrorCode.E69820);
        }
        Map<Integer, List<Long>> edmCustomerGroupMap = edmCustomerGroups.stream()
                .collect(Collectors.groupingBy(EdmCustomerGroup::getType, Collectors.mapping(EdmCustomerGroup::getId, Collectors.toList())));
        List<EdmCustomerVo> customers = new ArrayList<>();
        // 群组类型，0: 内部客群，1: 外部客群
        if (edmCustomerGroupMap.containsKey(0)) {
            List<EdmInnerCustomer> edmInnerCustomers = edmInnerCustomerService.getAvailableCustomersByGroupIds(edmCustomerGroupMap.get(0), orgId);
            if (CollUtil.isNotEmpty(edmInnerCustomers)) {
                edmInnerCustomers.forEach(
                        edmInnerCustomer -> {
                            EdmCustomerVo edmCustomerVo = new EdmCustomerVo();
                            BeanUtil.copyProperties(edmInnerCustomer, edmCustomerVo);
                            edmCustomerVo.setName(edmInnerCustomer.getCustomerName());
                            customers.add(edmCustomerVo);
                        }
                );
            }
        }
        if (edmCustomerGroupMap.containsKey(1)) {
            List<EdmOuterCustomer> edmOuterCustomers = edmOuterCustomerService.getEdmOuterCustomersByGroupIds(edmCustomerGroupMap.get(1));
            if (CollUtil.isNotEmpty(edmOuterCustomers)) {
                edmOuterCustomers.forEach(
                        edmOuterCustomer -> {
                            EdmCustomerVo edmCustomerVo = new EdmCustomerVo();
                            BeanUtil.copyProperties(edmOuterCustomer, edmCustomerVo);
                            customers.add(edmCustomerVo);
                        }
                );
            }
        }
        if (CollUtil.isNotEmpty(customers)) {
            Map<String, EdmCustomerVo> customerVoMap = customers.stream()
                    .collect(Collectors.toMap(EdmCustomerVo::getEmail, Function.identity(), (e1, e2) -> e1.getUpdateTime().after(e2.getUpdateTime()) ? e1 : e2));
            return new ArrayList<>(customerVoMap.values());
        }
        return customers;
    }

    /**
     * 校验客户群名称是否重复
     *
     * @param edmCustomerGroup 群组对象
     * @return boolean
     */
    public boolean checkGroupName(EdmCustomerGroup edmCustomerGroup) {
        LambdaQueryWrapper<EdmCustomerGroup> lambdaUpdateWrapper = new LambdaQueryWrapper<EdmCustomerGroup>()
                .eq(EdmCustomerGroup::getName, edmCustomerGroup.getName())
                .eq(EdmCustomerGroup::getType, edmCustomerGroup.getType())
                .ne(Objects.nonNull(edmCustomerGroup.getId()), EdmCustomerGroup::getId, edmCustomerGroup.getId());
        return baseMapper.selectCount(lambdaUpdateWrapper) > 0;
    }

    /**
     * 通过客群id集合获取客户邮箱
     *
     * @param groupIds 客群id集合
     * @return {@link Set }<{@link String }>
     */
    public Set<String> getCustomerMailByGroupIds(List<Long> groupIds) {
        if (CollUtil.isEmpty(groupIds)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        List<EdmCustomerVo> edmCustomersByGroupIds = getEdmCustomersByGroupIds(groupIds, orgId);
        Set<String> emails = new HashSet<>();
        if (CollUtil.isNotEmpty(edmCustomersByGroupIds)) {
            Set<String> edmCustomersMails = edmCustomersByGroupIds.stream()
                    .map(EdmCustomerVo::getEmail)
                    .filter(StrUtil::isNotEmpty).collect(Collectors.toSet());
            if (CollUtil.isNotEmpty(edmCustomersMails)) {
                emails.addAll(edmCustomersMails);
            }
        }
        return emails;
    }

    /**
     * 客群合并
     *
     * @param groupMergeVo 客群合并对象
     * @return {@link EdmCustomerGroup }
     */
    @Transactional(rollbackFor = Exception.class)
    public EdmCustomerGroup merge(EdmCustomerGroupMergeVo groupMergeVo) {
        RecordTimeUtil.task("合并内部客群");
        RecordTimeUtil.start("校验并查询客群");
        List<Long> groupIds = groupMergeVo.getGroupIds();
        // 校验合并客群
        if (CollUtil.isEmpty(groupIds)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        List<EdmCustomerGroup> edmCustomerGroups = listByGroupIds(groupIds);
        checkMerge(groupIds, edmCustomerGroups);
        List<Integer> types = edmCustomerGroups.stream().map(EdmCustomerGroup::getType).distinct().toList();
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        RecordTimeUtil.stop();
        // 新建客群
        EdmCustomerGroup edmCustomerGroup = new EdmCustomerGroup();
        edmCustomerGroup.setId(IdWorker.getId());
        edmCustomerGroup.setName(groupMergeVo.getName());
        edmCustomerGroup.setType(types.get(0));
        // 群组类型，0: 内部客群，1: 外部客群
        int emailCount = 0;
        List<EdmInnerCustomer> edmInnerCustomers = new ArrayList<>();
        List<EdmOuterCustomer> edmOuterCustomers = new ArrayList<>();
        if (types.get(0) == 0) {
            RecordTimeUtil.start("查询内部客户数据");
            if (edmCustomerGroups.stream().anyMatch(group -> !userId.equals(group.getCreateBy()))) {
                throw new ServiceException(EdmErrorCode.E69821);
            }
            List<EdmInnerCustomer> availableCustomers = edmInnerCustomerService.getAvailableCustomersByGroupIds(groupIds, user.getOrgId());
            if (CollUtil.isNotEmpty(availableCustomers)) {
                edmInnerCustomers.addAll(availableCustomers);
                long count = edmInnerCustomers.stream()
                        .map(EdmInnerCustomer::getEmail)
                        .filter(StrUtil::isNotEmpty).distinct().count();
                emailCount = Long.valueOf(count).intValue();
            }
            RecordTimeUtil.stop();
        } else if (types.get(0) == 1) {
            RecordTimeUtil.start("查询外部客户数据");
            List<EdmOuterCustomer> edmOuterCustomersGroup = edmOuterCustomerService.getEdmOuterCustomersByGroupIds(groupIds);
            if (CollUtil.isNotEmpty(edmOuterCustomersGroup)) {
                Map<String, EdmOuterCustomer> deduplicatedMap = edmOuterCustomersGroup.stream().collect(Collectors.toMap(
                        EdmOuterCustomer::getEmail,
                        Function.identity(),
                        (existing, replacement) -> existing.getUpdateTime().before(replacement.getUpdateTime()) ? replacement : existing
                ));
                emailCount = deduplicatedMap.size();
                edmOuterCustomers.addAll(deduplicatedMap.values());
            }
            RecordTimeUtil.stop();
        }
        edmCustomerGroup.setEmailNum(emailCount);
        insert(edmCustomerGroup);
        // 合并客户
        if (types.get(0) == 0) {
            if (CollUtil.isNotEmpty(edmInnerCustomers)) {
                RecordTimeUtil.start("合并保存内部客户数据");
                edmInnerCustomers.forEach(
                        edmInnerCustomer -> {
                            edmInnerCustomer.setId(IdWorker.getId());
                            edmInnerCustomer.setGroupId(edmCustomerGroup.getId());
                            edmInnerCustomer.setOrgId(user.getOrgId());
                            edmInnerCustomer.setTenantId(user.getTenantId());
                            edmInnerCustomer.setCreateBy(user.getUserId());
                            edmInnerCustomer.setCreateTime(new Date());
                            edmInnerCustomer.setUpdateBy(user.getUserId());
                            edmInnerCustomer.setUpdateTime(new Date());
                            edmInnerCustomer.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                        }
                );
                edmInnerCustomerService.batchInsert(edmInnerCustomers);
            }
            RecordTimeUtil.stop();
        } else if (types.get(0) == 1) {
            if (CollUtil.isNotEmpty(edmOuterCustomers)) {
                RecordTimeUtil.start("合并保存外部客户数据");
                edmOuterCustomers.forEach(
                        edmOuterCustomer -> {
                            edmOuterCustomer.setId(IdWorker.getId());
                            edmOuterCustomer.setGroupId(edmCustomerGroup.getId());
                            edmOuterCustomer.setOrgId(user.getOrgId());
                            edmOuterCustomer.setTenantId(user.getTenantId());
                            edmOuterCustomer.setCreateBy(user.getUserId());
                            edmOuterCustomer.setCreateTime(new Date());
                            edmOuterCustomer.setUpdateBy(user.getUserId());
                            edmOuterCustomer.setUpdateTime(new Date());
                        }
                );
                edmOuterCustomerService.batchInsert(edmOuterCustomers);
                RecordTimeUtil.stop();
            }
        }
        return edmCustomerGroup;
    }

    /**
     * 校验合并客群
     *
     * @param groupIds 客群id集合
     */
    public void checkMerge(List<Long> groupIds, List<EdmCustomerGroup> edmCustomerGroups) {
        if (CollUtil.isEmpty(edmCustomerGroups)) {
            throw new ServiceException(EdmErrorCode.E69822);
        }
        if (edmCustomerGroups.size() < 2) {
            throw new ServiceException(EdmErrorCode.E69823);
        }
        List<Integer> types = edmCustomerGroups.stream().map(EdmCustomerGroup::getType).distinct().toList();
        if (types.size() > 1) {
            throw new ServiceException(EdmErrorCode.E69824);
        }
        // 内部客户
        long count = 0L;
        if (types.get(0) == 0) {
            LambdaQueryWrapper<EdmInnerCustomer> lambdaQueryWrapper = new LambdaQueryWrapper<>();
            lambdaQueryWrapper.in(EdmInnerCustomer::getGroupId, groupIds);
            count = edmInnerCustomerService.count(lambdaQueryWrapper);
        } else if (types.get(0) == 1) {
            LambdaQueryWrapper<EdmOuterCustomer> lambdaQueryWrapper = new LambdaQueryWrapper<>();
            lambdaQueryWrapper.in(EdmOuterCustomer::getGroupId, groupIds);
            count = edmOuterCustomerService.count(lambdaQueryWrapper);
        }
        if (count > 5000L) {
            throw new ServiceException(EdmErrorCode.E69825);
        }
    }

    /**
     * 更新群组下的邮箱数量（减掉删除的）
     *
     * @param edmCustomerGroup
     * @return int
     */
    public int updateEdmGroupEmailNum(EdmCustomerGroup edmCustomerGroup) {
        return edmCustomerGroupMapper.updateEdmGroupEmailNum(edmCustomerGroup);
    }
}
