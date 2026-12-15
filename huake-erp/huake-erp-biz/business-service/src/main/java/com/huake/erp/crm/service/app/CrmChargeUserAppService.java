package com.huake.erp.crm.service.app;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.app.CrmChargeUserAppMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.vo.req.CrmChargeUserSelVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 分管人信息
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@Service
public class CrmChargeUserAppService extends ServiceImpl<CrmChargeUserAppMapper, CrmChargeUser> {
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private CrmChargeUserService crmChargeUserService;

    /**
     * 批量新增客户分管人信息
     *
     * @param customerId     客户id
     * @param crmChargeUsers 分管人id
     */
    @Transactional(rollbackFor = Exception.class)
    public void insert(Long customerId, List<CrmChargeUser> crmChargeUsers, Date date) {
        List<CrmChargeUser> crmChargeUserList = new ArrayList<>(
                getBatchCrmChargeUser(customerId, crmChargeUsers, date));
        saveBatch(crmChargeUserList);
        // 计算分管人释放时间
        crmFollowedUpCommonService.updateCalculatedTime(Collections.singletonList(customerId),
                crmChargeUsers.stream().map(CrmChargeUser::getUserId).toList());
    }


    /**
     * 领取/分配客户 特殊处理
     *
     * @param customerIds   客户id集合
     * @param chargeUserIds 用户id
     */
    @Transactional(rollbackFor = Exception.class)
    public void openPoolSetUpChargeUser(List<Long> customerIds, List<Long> chargeUserIds) {
        CrmChargeUserSelVo crmChargeUserSelVo = new CrmChargeUserSelVo();
        crmChargeUserSelVo.setCustomerIds(customerIds);
        crmChargeUserSelVo.setTenantId(SecurityUtil.getUser().getTenantId());
        List<CrmChargeUserVo> chargeUserList = baseMapper.selectByCrmChargeUserDTO(crmChargeUserSelVo);
        // 删除分管人信息
        if (CollUtil.isNotEmpty(chargeUserList)) {
            List<Long> removeIds = chargeUserList.stream().map(CrmChargeUserVo::getId).toList();
            deleteChargeUser(removeIds);
        }

        // 设置分管人名称
        List<SysUser> sysUsers = sysUserService.listByIds(chargeUserIds);
        Map<Long, String> userNameMap = sysUsers.stream()
                .collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));

        List<CrmChargeUser> chargeUsers = chargeUserIds.stream().map(userId -> {
            CrmChargeUser user = new CrmChargeUser();
            user.setUserId(userId);
            user.setUserName(userNameMap.getOrDefault(userId, StringUtils.EMPTY));
            user.setLastPersonCharge(Boolean.FALSE);
            return user;
        }).toList();
        // 更新客户分管人信息
        upsertBatch(customerIds, chargeUsers);
    }

    /**
     * 根据客户id获取分管人信息
     *
     * @param customerId          客户id
     * @param removeCurrentPerson 分管人中是否剔除當前操作人
     * @return 客户对应的分管人信息
     */
    public BaseResult<List<CrmChargeUserVo>> getCrmChargeUserByCustomIds(Long customerId, boolean removeCurrentPerson) {
        if (Objects.isNull(customerId)) {
            return BaseResult.ofSuccess();
        }
        List<CrmChargeUserVo> chargeUsers = getCrmChargeUserByCustomIds(Collections.singletonList(customerId));
        if (!removeCurrentPerson) {
            return BaseResult.ofSuccess(chargeUsers);
        }

        chargeUsers = chargeUsers.stream()
                .filter(u -> !Objects.equals(u.getUserId(), SecurityUtil.getUser().getUserId()))
                .toList();
        return BaseResult.ofSuccess(chargeUsers);
    }

    /**
     * 根据客户id获取分管人列表信息
     *
     * @param customerIds 客户id
     * @return 分管人列表信息
     */
    public List<CrmChargeUserVo> getCrmChargeUserByCustomIds(List<Long> customerIds) {
        CrmChargeUserSelVo crmChargeUserSelVo = new CrmChargeUserSelVo();
        crmChargeUserSelVo.setCustomerIds(customerIds);
        crmChargeUserSelVo.setTenantId(SecurityUtil.getUser().getTenantId());
        crmChargeUserSelVo.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        return baseMapper.selectByCrmChargeUserDTO(crmChargeUserSelVo);
    }

    /**
     * 根据客户id删除分管人信息
     *
     * @param customerIds 客户id的集合
     */
    public void deleteByCustomerIds(List<Long> customerIds) {
        CrmChargeUser crmChargeUser = new CrmChargeUser();
        crmChargeUser.setDeleteFlag(NormalDeleteEnum.DELETED.getKey());
        crmChargeUser.setUpdateTime(new Date());
        baseMapper.updateByCustomerIdSelective(crmChargeUser, customerIds);
    }

    /**
     * 批量设置客户的分管人数据
     *
     * @param customerIds 客户id集合
     * @param chargeUsers 分管人集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void upsertBatch(List<Long> customerIds, List<CrmChargeUser> chargeUsers) {
        // 根据客户查询现有分管人信息
        List<CrmChargeUserVo> crmChargeUsers = crmChargeUserService.getCrmChargeUserIgnoreDeleteByCustomIds(customerIds);
        // 根据客户分管人分组
        Map<Long, List<CrmChargeUserVo>> crmChargeCustomerMap = crmChargeUsers.stream().collect(Collectors.groupingBy(CrmChargeUserVo::getCustomerId));
        List<Long> newUserIds = chargeUsers.stream().map(CrmChargeUser::getUserId).toList();
        // 分完组的客户进行 (增删数据列表添加)
        List<Long> removeIds = Lists.newArrayList();
        Map<Long, Set<Long>> removeCustomerUserIdMap = MapUtil.newHashMap();
        List<Long> updateIds = Lists.newArrayList();
        List<CrmChargeUser> insertBatch = Lists.newArrayList();

        // 非公海客户调整数据
        if (CollUtil.isNotEmpty(crmChargeCustomerMap)) {
            extracted(chargeUsers, newUserIds, crmChargeCustomerMap, removeIds, removeCustomerUserIdMap, updateIds, insertBatch);
        } else {
            // 公海客户调整数据
            for (Long customerId : customerIds) {
                insertBatch.addAll(getBatchCrmChargeUser(customerId, chargeUsers, new Date()));
            }
        }

        // 批量删除
        deleteChargeUser(removeIds);
        // 批量修改
        updateChargeUser(updateIds);
        // 批量新增
        saveAll(insertBatch);
        // 客户分管人被剔除后 删除该客户分管人的线索邮件
        crmChargeUserService.removeChargeUserAfter(removeCustomerUserIdMap);

        // 计算分管人释放时间
        crmFollowedUpCommonService.updateCalculatedTime(customerIds, newUserIds);
    }

    /**
     * 批量设置客户的分管人数据
     *
     * @param chargeUsers             分管人
     * @param newUserIds              新增用户
     * @param crmChargeCustomerMap    客户分组数据
     * @param removeIds               删除的客户id
     * @param removeCustomerUserIdMap 删除的客户和分管人映射map
     * @param updateIds               更新的客户id
     * @param insertBatch             新增的客户id
     */
    private void extracted(List<CrmChargeUser> chargeUsers, List<Long> newUserIds, Map<Long,
            List<CrmChargeUserVo>> crmChargeCustomerMap, List<Long> removeIds, Map<Long, Set<Long>> removeCustomerUserIdMap, List<Long> updateIds, List<CrmChargeUser> insertBatch) {
        for (Map.Entry<Long, List<CrmChargeUserVo>> entry : crmChargeCustomerMap.entrySet()) {
            // 判断要删除的分管人信息
            List<Long> removeIdsTmp = entry.getValue().stream()
                    .filter(crmChargeUserVo -> !newUserIds.contains(crmChargeUserVo.getUserId()))
                    .filter(crmChargeUserVo -> Objects.equals(crmChargeUserVo.getDeleteFlag(), NormalDeleteEnum.NORMAL.getKey()))
                    .map(CrmChargeUserVo::getId)
                    .toList();
            Set<Long> removeUserIdsTmp = entry.getValue().stream()
                    .filter(crmChargeUserVo -> !newUserIds.contains(crmChargeUserVo.getUserId()))
                    .filter(crmChargeUserVo -> Objects.equals(crmChargeUserVo.getDeleteFlag(), NormalDeleteEnum.NORMAL.getKey()))
                    .map(CrmChargeUserVo::getUserId)
                    .collect(Collectors.toSet());
            removeCustomerUserIdMap.put(entry.getKey(), removeUserIdsTmp);
            if (CollUtil.isNotEmpty(removeIdsTmp)) {
                removeIds.addAll(removeIdsTmp);
            }

            // 判断更新的数据
            List<Long> updateIdsTmp = entry.getValue().stream()
                    .filter(crmChargeUserVo -> newUserIds.contains(crmChargeUserVo.getUserId()))
                    .filter(crmChargeUserVo -> Objects.equals(crmChargeUserVo.getDeleteFlag(),
                            NormalDeleteEnum.DELETED.getKey()))
                    .map(CrmChargeUserVo::getId)
                    .toList();
            if (CollUtil.isNotEmpty(updateIdsTmp)) {
                updateIds.addAll(updateIdsTmp);
            }

            List<Long> dbIds = entry.getValue().stream().map(CrmChargeUserVo::getUserId).toList();
            // 获取要新增的数据
            List<Long> insertIdsTmp = newUserIds.stream().filter(
                    userId -> !dbIds.contains(userId)).toList();
            if (CollUtil.isNotEmpty(insertIdsTmp)) {
                Date date = new Date();
                Collection<? extends CrmChargeUser> chargeUser = getBatchCrmChargeUser(entry.getKey(),
                        chargeUsers.stream().filter(u -> insertIdsTmp.contains(u.getUserId())).toList(),
                        date);
                insertBatch.addAll(chargeUser);
            }
        }
    }

    /**
     * 批量新增分管人信息
     *
     * @param insertBatch 新增的数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveAll(List<CrmChargeUser> insertBatch) {
        if (CollUtil.isNotEmpty(insertBatch)) {
            saveBatch(insertBatch);
        }
    }

    private void updateChargeUser(List<Long> updateIds) {
        // 批量修改
        if (CollUtil.isNotEmpty(updateIds)) {
            baseMapper.reactivateAssignments(updateIds, SecurityUtil.getUser().getUserId());
        }
    }

    /**
     * 根据主键集合删除分管人信息
     *
     * @param removeIds 分管人id集合
     */
    public void deleteChargeUser(List<Long> removeIds) {
        // 批量删除
        if (CollUtil.isNotEmpty(removeIds)) {
            baseMapper.deleteByIds(removeIds);
        }
    }

    /**
     * 获取新增的分管人信息
     *
     * @param customerId  客户id
     * @param chargeUsers 分管人集合
     * @return 要增加的分管人数据
     */
    private Collection<? extends CrmChargeUser> getBatchCrmChargeUser(Long customerId, List<CrmChargeUser> chargeUsers,
                                                                      Date date) {
        Date now = new Date();
        Long orgId = SecurityUtil.getUser().getOrgId();
        return CollUtil.trans(chargeUsers, u -> {
            CrmChargeUser user = new CrmChargeUser();
            BeanUtils.copyProperties(u, user);
            user.setCustomerId(customerId);
            user.setId(IdWorker.getId());
            user.setCalculatedDealTime(date);
            user.setCalculatedContactTime(date);
            user.setAssignedAt(Objects.requireNonNullElse(date, now));
            user.setAssignmentVersion(1L);
            user.setFollowupVersion(0L);
            user.setOrgId(orgId);
            if (Objects.isNull(date)) {
                user.setCalculatedContactTime(now);
                user.setCalculatedDealTime(now);
            }
            return user;
        });
    }

    /**
     * 跟进客户id获取客户分管人信  包含历史分管人信
     *
     * @param customerId 客户id
     * @return 客户分管人包含历史分管人
     */
    public List<CrmChargeUserVo> getAllChargeUserByCustomerId(Long customerId) {
        CrmChargeUserSelVo crmChargeUserSelVo = new CrmChargeUserSelVo();
        crmChargeUserSelVo.setCustomerId(customerId);
        return baseMapper.selectByCrmChargeUserDTO(crmChargeUserSelVo);
    }


    /**
     * 根据组织获取释放公海可领取的天数
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 不可拾取天数
     */
    public int getPickDay(Long orgId, Long tenantId) {
        SysParamSetting paramSetting =
                sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.CRM_NOT_CLAIMABLE_DAYS.getParamKey(),
                        orgId, tenantId);
        return Objects.nonNull(paramSetting) ? Integer.parseInt(paramSetting.getParamValue()) : NumberConstants.ZERO;
    }

    /**
     * 根据客户id查询已经释放的分管人
     *
     * @param customerId 客户id
     * @return 返回分管人列表
     */
    public List<CrmChargeUser> selectReleasedByCustomerId(Long customerId) {
        return baseMapper.selectReleasedByCustomerId(customerId);
    }

}
