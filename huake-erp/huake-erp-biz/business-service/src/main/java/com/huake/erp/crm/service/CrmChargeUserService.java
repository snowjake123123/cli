package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.crm.dao.CrmChargeUserMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.vo.req.CrmChargeUserSelVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmOperationStatisticVo;
import com.huake.erp.mail.api.dto.EmailsAndUserIdsDto;
import com.huake.erp.mail.api.feign.RemoteMailReceiveDispenseService;
import com.huake.erp.mail.api.message.MailMessage;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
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
@Slf4j
@Service
public class CrmChargeUserService extends ServiceImpl<CrmChargeUserMapper, CrmChargeUser> {
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private RemoteMailReceiveDispenseService remoteMailReceiveDispenseService;
    @Resource
    private SysContactService sysContactService;
    @Autowired
    private OutboxService outboxService;

    /**
     * 根据用户ID获取客户ID集
     *
     * @param userId 分管人id
     */
    public List<Long> listPrivateCustomerIdsByUserIds(Long userId) {
        return baseMapper.listPrivateCustomerIdsByUserIds(userId);
    }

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
        saveAll(crmChargeUserList);
        SecurityUserInfo user = SecurityUtil.getUser();
        // 计算分管人释放时间
        crmFollowedUpCommonService.handlerCalculatedTime(
                Collections.singletonList(customerId),
                crmChargeUsers.stream().map(CrmChargeUser::getUserId).toList(),
                user.getOrgId(),
                user.getTenantId());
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
        Map<Long, String> userNameMap = sysUserQueryService.getUserIdNameMapByUserIds(chargeUserIds);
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
        Long userId = SecurityUtil.getUser().getUserId();
        chargeUsers = chargeUsers.stream()
                .filter(u -> !Objects.equals(u.getUserId(), userId))
                .toList();
        return BaseResult.ofSuccess(chargeUsers);
    }

    /**
     * 根据客户id获取分管人列表信息
     *
     * @param customerIds 客户id
     * @return 分管人列表信息
     */
    public List<CrmChargeUserVo> getCrmChargeUserByCustomIds(Collection<Long> customerIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        CrmChargeUserSelVo crmChargeUserSelVo = new CrmChargeUserSelVo();
        crmChargeUserSelVo.setCustomerIds(customerIds);
        crmChargeUserSelVo.setOrgId(user.getOrgId());
        crmChargeUserSelVo.setTenantId(user.getTenantId());
        crmChargeUserSelVo.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        return baseMapper.selectByCrmChargeUserDTO(crmChargeUserSelVo);
    }

    /**
     * 根据客户id获取分管人列表信息
     *
     * @param customerIds 客户id
     * @return 分管人列表信息
     */
    public List<CrmChargeUserVo> getCrmChargeUserIgnoreDeleteByCustomIds(List<Long> customerIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        CrmChargeUserSelVo crmChargeUserSelVo = new CrmChargeUserSelVo();
        crmChargeUserSelVo.setCustomerIds(customerIds);
        crmChargeUserSelVo.setOrgId(user.getOrgId());
        crmChargeUserSelVo.setTenantId(user.getTenantId());
        return baseMapper.selectByCrmChargeUserDTO(crmChargeUserSelVo);
    }

    /**
     * 根据客户id获取分管人列表信息,需要传入租户和组织id
     *
     * @param customerIds 客户id
     * @return 分管人列表信息
     */
    public List<CrmChargeUserVo> getCrmChargeUserIgnoreDeleteByCustomIds(List<Long> customerIds, Long tenantId, Long orgId) {
        CrmChargeUserSelVo crmChargeUserSelVo = new CrmChargeUserSelVo();
        crmChargeUserSelVo.setCustomerIds(customerIds);
        crmChargeUserSelVo.setOrgId(orgId);
        crmChargeUserSelVo.setTenantId(tenantId);
        return baseMapper.selectByCrmChargeUserDTO(crmChargeUserSelVo);
    }

    public List<CrmChargeUserVo> getCrmChargeUserByCustomIds(List<Long> customerIds, Long tenantId, Long orgId, List<Long> userIds) {
        CrmChargeUserSelVo crmChargeUserSelVo = new CrmChargeUserSelVo();
        crmChargeUserSelVo.setCustomerIds(customerIds);
        crmChargeUserSelVo.setOrgId(orgId);
        crmChargeUserSelVo.setTenantId(tenantId);
        crmChargeUserSelVo.setUserIds(userIds);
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
     * 根据客户id查询已经释放的分管人
     *
     * @param customerIds 客户id
     * @return 返回分管人列表
     */
    public List<CrmChargeUser> selectReleasedByCustomerIds(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return Collections.emptyList();
        }
        return baseMapper.selectReleasedByCustomerIds(customerIds);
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
        List<CrmChargeUserVo> crmChargeUsers = getCrmChargeUserIgnoreDeleteByCustomIds(customerIds);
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
        if (CollUtil.isNotEmpty(removeCustomerUserIdMap)) {
            removeChargeUserAfter(removeCustomerUserIdMap);
        }

        // 计算分管人释放时间
        crmFollowedUpCommonService.updateCalculatedTime(customerIds, newUserIds);
    }


    /**
     * 客户被删除的分管人被剔除后 删除该客户分管人的线索邮件
     *
     * @param removeCustomerUserIdMap 客户移除分管人map映射
     */
    public void removeChargeUserAfter(Map<Long, Set<Long>> removeCustomerUserIdMap) {
        if (CollUtil.isEmpty(removeCustomerUserIdMap)) {
            return;
        }
        Set<Long> customerIds = removeCustomerUserIdMap.keySet();
        Map<Long, Set<String>> crmContactMailMap = sysContactService.getContactMailMapByModuleIds(customerIds);
        removeCustomerUserIdMap.forEach((customerId, removeUserIds) -> {
            if (CollUtil.isEmpty(removeUserIds)) {
                return;
            }
            // 删除客户被删除的分管人的线索邮件
            Set<String> contactMails = crmContactMailMap.getOrDefault(customerId, Sets.newHashSet());
            final EmailsAndUserIdsDto emailsAndUserIdsDto = EmailsAndUserIdsDto.builder().emails(contactMails).userIds(removeUserIds).build();
//            remoteMailReceiveDispenseService.deleteClueMailsByEmailsAndUserIds(contactMails, removeUserIds);
            outboxService.sendMessage(emailsAndUserIdsDto, MailMessage.deleteClueMailsByEmailsAndUserIds());
        });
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
            if (CollUtil.isNotEmpty(removeIdsTmp)) {
                removeCustomerUserIdMap.put(entry.getKey(), removeUserIdsTmp);
            }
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
            insertBatch.forEach(crmChargeUser -> {
                // 新分管关系的实际联系时间由成功跟进写入，未跟进从本次分管生效时起算。
                crmChargeUser.setContactTime(null);
                crmChargeUser.setCalculatedContactTime(
                        Objects.requireNonNullElseGet(crmChargeUser.getAssignedAt(), Date::new));
                crmChargeUser.setDealTime(new Date());
                crmChargeUser.setCalculatedDealTime(new Date());
            });
            baseMapper.saveChargeUserBatch(insertBatch);
        }
    }

    private void updateChargeUser(List<Long> updateIds) {
        // 批量修改
        if (CollUtil.isNotEmpty(updateIds)) {
            baseMapper.reactivateAssignments(updateIds, SecurityUtil.getUser().getUserId());
        }
    }

    /**
     * 根据主键集合删除分管人信息(物理删除)
     *
     * @param removeIds 分管人id集合
     */
    public void deleteChargeUser(List<Long> removeIds) {
        // 批量删除
        if (CollUtil.isEmpty(removeIds)) {
            return;
        }
        baseMapper.deleteByIds(removeIds);
    }

    /**
     * 根据主键集合删除分管人信息(物理删除)
     *
     * @param customerIds 客户id集合
     * @param orgId       组织ID
     */
    public void deleteChargeUserByCustomerIds(List<Long> customerIds, Long orgId) {
        // 批量删除
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        baseMapper.deleteChargeUserByCustomerIds(customerIds, orgId);
    }

    /**
     * 根据主键集合删除分管人信息(逻辑删除删除)
     *
     * @param removeIds 分管人id集合
     */
    public void deleteLogicalChargeUser(List<Long> removeIds) {
        // 批量删除
        if (CollUtil.isEmpty(removeIds)) {
            return;
        }
        CrmChargeUser crmChargeUser = new CrmChargeUser();
        crmChargeUser.setDeleteFlag(NormalDeleteEnum.DELETED.getKey());
        crmChargeUser.setUpdateTime(new Date());
        baseMapper.deleteLogicalChargeUser(crmChargeUser, removeIds);
    }

    /**
     * 查询分管人成交客户数量排行
     *
     * @param orgId         组织ID
     * @param chargeUserIds 分管人id集合
     * @return #{@link CrmOperationStatisticVo}
     */
    public List<CrmOperationStatisticVo> getChargeUserDealCustomerRank(Long orgId, List<Long> chargeUserIds) {
        if (CollUtil.isEmpty(chargeUserIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getChargeUserDealCustomerRank(orgId, chargeUserIds);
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
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        Long orgId = userInfo.getOrgId();
        Long userId = userInfo.getUserId();
        Long tenantId = userInfo.getTenantId();
        List<Long> userIds = chargeUsers.stream().filter(c -> CharSequenceUtil.isEmpty(c.getUserName()))
                .map(CrmChargeUser::getUserId).toList();
        Map<Long, String> nameMapByUserIds = new HashMap<>();
        if (CollUtil.isNotEmpty(userIds)) {
            nameMapByUserIds.putAll(sysUserQueryService.getUserIdNameMapByUserIds(userIds));
        }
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
            user.setCreateTime(now);
            user.setCreateBy(userId);
            user.setUpdateTime(now);
            user.setUpdateBy(userId);
            user.setTenantId(tenantId);
            user.setUserName(CharSequenceUtil.isBlank(user.getUserName()) ? nameMapByUserIds.get(user.getUserId()) : user.getUserName());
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
     * 释放客户 移除分管人 (此处会移除所有分管人)
     *
     * @param customerIds          客户id集合
     * @param reason               释放原因
     * @param followedUpReasonI18n 多语言释放原因
     */
    public void releaseCustomer(List<Long> customerIds, String reason, I18nParam followedUpReasonI18n, Long tenantId, Long orgId) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        // 删除该客户分管人的线索邮件
        List<CrmChargeUserVo> crmChargeUsers = getCrmChargeUserIgnoreDeleteByCustomIds(customerIds, tenantId, orgId);
        // 客户分管人被剔除后 删除该客户分管人的线索邮件
        Map<Long, Set<Long>> removeCustomerUserIdMap = crmChargeUsers.stream().collect(Collectors.groupingBy(CrmChargeUser::getCustomerId,
                Collectors.mapping(CrmChargeUser::getUserId, Collectors.toSet())));
        removeChargeUserAfter(removeCustomerUserIdMap);
        // 移除客户分管人
        baseMapper.releaseCustomer(customerIds, reason, followedUpReasonI18n);
    }

    /**
     * 异步根据客户获取分管人信息
     *
     * @param customerIds 客户集合
     * @return 客户分管人
     */
    public List<CrmChargeUser> asyncCrmChargeUserByCustomIds(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.asyncCrmChargeUserByCustomIds(customerIds);
    }

    /**
     * 根据分管人查询被分管的客户 ids
     *
     * @param userIds 分管人id集合
     * @param orgId   组织ID
     * @return 客户 ids
     */
    public List<Long> getCustomerIdsByUserIds(List<Long> userIds, Long orgId) {
        if (CollUtil.isEmpty(userIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getCustomerIdsByUserIds(orgId, userIds);
    }

    /**
     * 更新当前操作人的下单时间
     *
     * @param customerId 客户id
     */
    public void updateUserDealTime(Long customerId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Date date = new Date();
        LambdaUpdateWrapper<CrmChargeUser> updateWrapper = new LambdaUpdateWrapper<CrmChargeUser>()
                .set(CrmChargeUser::getDealTime, date)
                .set(CrmChargeUser::getCalculatedDealTime, date)
                .eq(CrmChargeUser::getUserId, user.getUserId())
                .eq(CrmChargeUser::getCustomerId, customerId)
                .eq(CrmChargeUser::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        update(updateWrapper);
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

    public List<CrmChargeUser> getAllUseFulChargeUserByUserIds(List<Long> userIds) {
        return baseMapper.getAllUseFulChargeUserByUserIds(userIds);
    }

    /**
     * 将被合并的客户分管人 联系时间以及下单时间进行合并
     * 按照分管人相同，取得最晚联系时间，最晚下单时间
     *
     * @param mergedCustomerId 被合并客户的id
     * @param retainCustomerId 保留客户的id
     */
    public void mergeUser(Long mergedCustomerId, Long retainCustomerId) {
        LambdaQueryWrapper<CrmChargeUser> queryWrapper = new LambdaQueryWrapper<CrmChargeUser>()
                .in(CrmChargeUser::getCustomerId, Lists.newArrayList(mergedCustomerId, retainCustomerId))
                .eq(CrmChargeUser::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<CrmChargeUser> crmChargeUserList = list(queryWrapper);

        Map<Long, List<CrmChargeUser>> customerChargeUserMap =
                crmChargeUserList.stream().collect(Collectors.groupingBy(CrmChargeUser::getCustomerId));

        // 不满足两个客户都存在现有分管人信息，则不进行合并
        if (customerChargeUserMap.size() != NumberConstants.TWO) {
            return;
        }

        Map<Long, CrmChargeUser> customerUserMap =
                customerChargeUserMap.get(mergedCustomerId).stream().collect(Collectors.toMap(CrmChargeUser::getUserId, v -> v));

        // 或许需要更新的客户分管人信息
        List<CrmChargeUser> updateBatch = Lists.newArrayList();
        for (CrmChargeUser userVo : customerChargeUserMap.get(retainCustomerId)) {
            CrmChargeUser crmChargeUserVos = customerUserMap.get(userVo.getUserId());
            if (Objects.isNull(crmChargeUserVos)) {
                continue;
            }

            Date maxContactTime = Collections.max(Lists.newArrayList(userVo.getCalculatedContactTime(), crmChargeUserVos.getCalculatedContactTime()));
            Date maxDealTime = Collections.max(Lists.newArrayList(userVo.getCalculatedDealTime(), crmChargeUserVos.getCalculatedDealTime()));

            if (userVo.getCalculatedContactTime().compareTo(maxContactTime) != NumberConstants.ZERO
                    || userVo.getCalculatedDealTime().compareTo(maxDealTime) != NumberConstants.ZERO) {
                userVo.setCalculatedContactTime(maxContactTime);
                userVo.setCalculatedDealTime(maxDealTime);
                updateBatch.add(userVo);
            }
        }

        // 批量更新信息
        if (CollUtil.isNotEmpty(updateBatch)) {
            this.updateBatchById(updateBatch);
        }
    }
}
