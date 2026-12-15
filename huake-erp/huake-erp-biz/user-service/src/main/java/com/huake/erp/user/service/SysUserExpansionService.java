package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.RoleTypeEnum;
import com.huake.erp.user.event.SaleQuotaUserChangeEvent;
import com.huake.erp.user.event.UserAttendanceRefreshEvent;
import com.huake.erp.user.event.UserEmployeeResignRequestedEvent;
import com.huake.erp.user.vo.req.SaleQuotaUserChangeDTO;
import com.huake.erp.user.vo.req.SaleQuotaUserChangeItem;
import com.huake.erp.user.vo.req.SysUserEnableOrDisableReqVo;
import com.huake.erp.user.vo.req.UserSetDefaultOrgVo;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 针对表【sys_user(用户的信息表)】的数据库操作Service实现
 *
 * @author admin
 * @since 2022-10-31
 */
@Slf4j
@Service
public class SysUserExpansionService extends ServiceImpl<SysUserMapper, SysUser> {
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysUserRoleService userRoleService;
    @Resource
    private SysUserDeptService sysUserDeptService;
    @Resource
    private SysUserPostService sysUserPostService;
    @Resource
    private SysAccountService sysAccountService;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    /**
     * 校验用户启停的角色限制及启用所需的账号额度、部门和岗位状态。
     *
     * @param reqVo 启停目标及状态
     * @return 校验结果
     */
    public BaseResult<Integer> checkDisable(EnableOrDisableReqVo reqVo) {
        Set<Long> userIds = new HashSet<>(reqVo.getIdList());
        if (CollUtil.isEmpty(userIds)) {
            throw new ServiceException(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        Set<SysRole> sysRoles = userRoleService.getRoleByUserIds(userIds);
        if (EnableDisableEnum.DISABLE.getValue() == reqVo.getStatus() && (CollUtil.isNotEmpty(userIds))) {
            if (sysRoles.stream().anyMatch(v -> Objects.equals(v.getRoleType(), RoleTypeEnum.GENERAL_MANAGER.getRoleType()))) {
                throw new ServiceException(UserErrorCode.GENERAL_MANAGER_CAN_NOT_DISABLE);
            }
        } else if (EnableDisableEnum.ENABLE.getValue() == reqVo.getStatus()) {
            // 启用用户前校验阈值
            Long tenantId = SecurityUtil.getUser().getTenantId();
            if (sysUserService.validThresholdsWithAdditional(tenantId, userIds.size())) {
                throw new ServiceException(UserErrorCode.USER_NUMBER_REACH_CEILING);
            }
            // 用户，启用时，需要校验：所属部门、岗位、角色是否为启用状态，若其中有值为禁用状态，则提示：请完善用户信息！
            // 角色
            if (CollUtil.isEmpty(sysRoles) || sysRoles.stream().anyMatch(role -> Objects.equals(role.getRoleStatus(),
                    EnableDisableEnum.DISABLE.getValue())
                    || Objects.equals(role.getDeleteFlag(), NormalDeleteEnum.DELETED.getValue()))) {
                throw new ServiceException(AdminErrorCode.USER_NOT_COMPLETE);
            }
            // 部门
            Set<SysDept> depts = sysUserDeptService.getDeptByUserIds(userIds);
            if (CollUtil.isEmpty(depts) || depts.stream().anyMatch(dept -> Objects.equals(dept.getDeptStatus(),
                    EnableDisableEnum.DISABLE.getValue())
                    || Objects.equals(dept.getDeleteFlag(), NormalDeleteEnum.DELETED.getValue()))) {
                throw new ServiceException(AdminErrorCode.USER_NOT_COMPLETE);
            }
            // 岗位
            Set<SysPost> posts = sysUserPostService.getBaseMapper().getPostByUserIds(userIds);
            if (CollUtil.isEmpty(posts) || posts.stream().anyMatch(post -> Objects.equals(post.getPostStatus(),
                    EnableDisableEnum.DISABLE.getValue())
                    || Objects.equals(post.getDeleteFlag(), NormalDeleteEnum.DELETED.getValue()))) {
                throw new ServiceException(AdminErrorCode.USER_NOT_COMPLETE);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 接收用户启停请求；只有明确勾选且执行禁用时才由人事模块同步办理员工离职。
     *
     * @param reqVo 用户专用启停请求
     * @return 原启停接口结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"user", "role", "dept"}, allEntries = true)
    public BaseResult<Integer> enableOrDisableWithEmployee(SysUserEnableOrDisableReqVo reqVo) {
        // 1. 用户身份和状态校验在两个分支共用，不能借同步员工操作跨组织修改用户。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("用户启停请求，orgId={}，status={}，syncEmployeeResign={}",
                simpleUser.getOrgId(), reqVo.getStatus(), reqVo.getSyncEmployeeResign());
        if (!Objects.equals(reqVo.getStatus(), EnableDisableEnum.DISABLE.getValue())
                && !Objects.equals(reqVo.getStatus(), EnableDisableEnum.ENABLE.getValue())) {
            throw new ServiceException(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        // 租户管理员账号未装配 orgId，用户启停是按组织维度校验并联动考勤组的，
        // 缺少组织时会在考勤锁处抛误导性的"单据不存在"。此处提前给出明确提示。
        if (Objects.isNull(simpleUser.getOrgId())) {
            throw new ServiceException(UserErrorCode.USER_NO_ORG_CANNOT_ENABLE_DISABLE);
        }
        Set<Long> ids = new HashSet<>(reqVo.getIdList());
        if (ids.contains(null) || ids.isEmpty()) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        boolean enabling = Objects.equals(reqVo.getStatus(), EnableDisableEnum.ENABLE.getValue());
        if (enabling) {
            // 启用和员工离职采用同一锁顺序，先锁考勤组织，再更新用户。
            applicationEventPublisher.publishEvent(
                    UserAttendanceRefreshEvent.beforeWrite(simpleUser.getTenantId(), simpleUser.getOrgId()));
        }
        long users = count(new LambdaQueryWrapper<SysUser>().eq(SysUser::getOrgId, simpleUser.getOrgId())
                .eq(SysUser::getTenantId, simpleUser.getTenantId()).in(SysUser::getUserId, ids));
        if (users != ids.size()) {
            throw new ServiceException(UserErrorCode.USER_NOT_EXIST);
        }
        // 2. 组合操作先取得人事归属锁并校验离职申请，再执行原用户禁用及员工落账。
        if (Objects.equals(reqVo.getStatus(), EnableDisableEnum.DISABLE.getValue())
                && Boolean.TRUE.equals(reqVo.getSyncEmployeeResign())) {
            UserEmployeeResignRequestedEvent event = new UserEmployeeResignRequestedEvent(
                    this, simpleUser.getTenantId(), simpleUser.getOrgId(), ids);
            applicationEventPublisher.publishEvent(event);
            if (!event.isCompleted()) {
                throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
            }
            return BaseResult.ofSuccess();
        }
        return enabling ? enableAndRefresh(reqVo, simpleUser, ids) : enableOrDisable(reqVo);
    }

    /**
     * 在已获取考勤组织锁的事务中启用用户，只刷新本次由禁用变为启用的人员。
     *
     * @param request 已校验的用户启用请求
     * @param operator 当前租户组织的操作人
     * @param ids 已校验属于当前组织的用户ID
     * @return 原启用结果
     */
    private BaseResult<Integer> enableAndRefresh(EnableOrDisableReqVo request, SimpleUserInfo operator, Set<Long> ids) {
        List<Long> disabledIds = list(new LambdaQueryWrapper<SysUser>()
                .select(SysUser::getUserId)
                .eq(SysUser::getTenantId, operator.getTenantId())
                .eq(SysUser::getOrgId, operator.getOrgId())
                .in(SysUser::getUserId, ids)
                .eq(SysUser::getUserStatus, EnableDisableEnum.DISABLE.getValue())
                .orderByAsc(SysUser::getUserId)
                .last("FOR UPDATE")).stream().map(SysUser::getUserId).toList();
        BaseResult<Integer> result = enableOrDisable(request);
        if (result.isSuccess() && !disabledIds.isEmpty()) {
            applicationEventPublisher.publishEvent(
                    UserAttendanceRefreshEvent.afterWrite(operator.getTenantId(), operator.getOrgId(), disabledIds));
        }
        return result;
    }

    /**
     * 用户启用|停用
     *
     * @param reqVo 启用禁用条件
     * @return int
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"user", "role", "dept"}, allEntries = true)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        Set<Long> userIds = new HashSet<>(reqVo.getIdList());
        BaseResult<Integer> result = checkDisable(reqVo);
        if (!result.isSuccess()) {
            return result;
        }
        // 1. 更新用户组织关系状态并维护默认组织。
        Date operationTime = new Date();
        Set<Long> changedUserIds = sysUserService.updateUserStatus(userIds, reqVo.getStatus(), operationTime);
        List<SysUser> users = listByIds(userIds);
        List<Long> accountIds = users.stream().map(SysUser::getAccountId).toList();
        // 查询账号下启用的用户
        List<SysUser> enableUsers = list(new LambdaQueryWrapper<SysUser>()
                .in(SysUser::getAccountId, accountIds)
                .eq(SysUser::getUserStatus, EnableDisableEnum.ENABLE.getValue())
                .eq(SysUser::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(SysUser::getTenantId, SecurityUtil.getUser().getTenantId()));
        updateDefaultOrganizations(users, enableUsers, reqVo.getStatus());
        // 2. 复用认证、签名及销售目标的启停联动。
        if (Objects.equals(reqVo.getStatus(), EnableDisableEnum.DISABLE.getValue())) {
            // 处理签名信息 签名移除掉
            sysAccountService.removeSignInfoByUserIds(Lists.newArrayList(userIds));
            // 移除用户的认证信息
            userIds.forEach(SecurityUtil::removeUserAuth);
            // 发布销售目标用户变更事件（禁用）
            SecurityUserInfo currentUser = SecurityUtil.getUser();
            LocalDateTime actionTime = LocalDateTime.ofInstant(operationTime.toInstant(), ZoneId.systemDefault());
            SaleQuotaUserChangeDTO dto = new SaleQuotaUserChangeDTO();
            dto.setActionType(1);
            dto.setActionTime(actionTime);
            dto.setTenantId(currentUser.getTenantId());
            dto.setOperatorId(currentUser.getUserId());
            List<SaleQuotaUserChangeItem> items = new ArrayList<>();
            for (SysUser u : users) {
                // 销售目标只处理本次实际禁用的用户，重复禁用不再改变历史目标。
                if (!changedUserIds.contains(u.getUserId())) {
                    continue;
                }
                SaleQuotaUserChangeItem item = new SaleQuotaUserChangeItem();
                item.setUserId(u.getUserId());
                item.setOrgId(u.getOrgId());
                item.setDimissionDate(actionTime);
                items.add(item);
            }
            for (List<SaleQuotaUserChangeItem> itemBatch : CollUtil.split(items, 500)) {
                dto.setItems(itemBatch);
                applicationEventPublisher.publishEvent(new SaleQuotaUserChangeEvent(this, dto));
            }
        } else if (Objects.equals(reqVo.getStatus(), EnableDisableEnum.ENABLE.getValue())) {
            SecurityUserInfo currentUser = SecurityUtil.getUser();
            SaleQuotaUserChangeDTO dto = new SaleQuotaUserChangeDTO();
            dto.setActionType(3);
            dto.setActionTime(LocalDateTime.now());
            dto.setTenantId(currentUser.getTenantId());
            dto.setOperatorId(currentUser.getUserId());
            List<SaleQuotaUserChangeItem> items = users.stream().map(u -> {
                SaleQuotaUserChangeItem item = new SaleQuotaUserChangeItem();
                item.setUserId(u.getUserId());
                item.setOrgId(u.getOrgId());
                return item;
            }).collect(Collectors.toList());
            for (List<SaleQuotaUserChangeItem> itemBatch : CollUtil.split(items, 500)) {
                dto.setItems(itemBatch);
                applicationEventPublisher.publishEvent(new SaleQuotaUserChangeEvent(this, dto));
            }
        }
        return BaseResult.ofSuccess();

    }

    /**
     * 启停后按账号维护默认组织，禁用用户不能继续作为默认组织，也不能访问不存在的启用用户集合。
     */
    private void updateDefaultOrganizations(List<SysUser> users, List<SysUser> enabledUsers, Integer status) {
        Map<Long, List<SysUser>> enabledByAccount = enabledUsers.stream().collect(Collectors.groupingBy(SysUser::getAccountId));
        List<SysUser> updates = new ArrayList<>();
        if (Objects.equals(status, EnableDisableEnum.DISABLE.getValue())) {
            users.stream().filter(user -> Boolean.TRUE.equals(user.getIsDefaultOrg())).forEach(user -> {
                user.setIsDefaultOrg(false);
                updates.add(user);
            });
        }
        // 每个账号独立处理；某个账号没有剩余启用用户时，另一个账号仍可正常选择默认组织。
        enabledByAccount.values().forEach(enabled -> {
            if (enabled.stream().noneMatch(user -> Boolean.TRUE.equals(user.getIsDefaultOrg()))) {
                SysUser selected = enabled.stream().max(Comparator.comparing(SysUser::getCreateTime,
                        Comparator.nullsFirst(Comparator.naturalOrder()))).orElseThrow();
                selected.setIsDefaultOrg(true);
                updates.add(selected);
            }
        });
        if (!updates.isEmpty()) {
            baseMapper.updateDefaultOrgFlags(updates);
        }
    }

    /**
     * 批量设为默认组织
     *
     * @param reqVo 入参
     * @return int
     */
    @CacheEvict(cacheNames = {"user"}, allEntries = true)
    public Integer setDefaultOrg(UserSetDefaultOrgVo reqVo) {
        List<Long> userIds = reqVo.getUserIds();
        if (CollUtil.isEmpty(userIds) || Objects.isNull(reqVo.getOrgId())) {
            return 0;
        }
        List<SysUser> sysUsers = sysUserService.getUserByIds(userIds);
        if (CollUtil.isNotEmpty(sysUsers)) {
            List<Long> accountIds = sysUsers.stream().map(SysUser::getAccountId).toList();
            return sysUserService.getBaseMapper().setDefaultOrg(reqVo.getOrgId(), accountIds);
        }
        return 0;
    }

    /**
     * 企微异步同步发现成员离职后，完整禁用其当前ERP组织用户。
     *
     * <p>异步任务没有HTTP登录态，因此本方法先用显式租户、组织构造系统操作上下文，
     * 再复用用户域现有启停流程，保证默认组织重选、签名清理和登录认证失效均执行。
     * 只禁用指定组织下的{@code sys_user}，不直接禁用整个{@code sys_account}。</p>
     *
     * @param userId 组织用户ID
     * @param tenantId 可信租户ID
     * @param orgId 可信组织ID
     * @param dimissionDate 外部离职日期，未传使用当前时间
     * @return true表示本次执行了状态变更，false表示用户不存在或此前已完成离职禁用
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"user", "role", "dept", "menu"}, allEntries = true)
    public boolean disableDepartedUserFromWecom(Long userId, Long tenantId, Long orgId,
                                                Date dimissionDate) {
        SysUser target = baseMapper.selectForWecomDisable(userId, tenantId, orgId);
        if (target == null) {
            log.warn("企微离职禁用未找到ERP用户，userId = {}, tenantId = {}, orgId = {}",
                    userId, tenantId, orgId);
            return false;
        }
        if (EnableDisableEnum.DISABLE.getValue() == target.getUserStatus()
//                && Boolean.FALSE.equals(target.getJobStatus())
        ) {
            SecurityUtil.removeUserAuth(userId);
            return false;
        }

        SecurityUserInfo previousUser = HuakeSecurityContextHolder.getContext();
        SecurityUserInfo systemUser = SecurityUserInfo.build(
                tenantId, orgId, CommonConstants.SYSTEM_BY);
        systemUser.setRealName("系统");
        try {
            SecurityUtil.setUser(systemUser);
            if (EnableDisableEnum.DISABLE.getValue() != target.getUserStatus()) {
                EnableOrDisableReqVo req = new EnableOrDisableReqVo();
                req.setIdList(List.of(userId));
                req.setStatus(EnableDisableEnum.DISABLE.getValue());
                BaseResult<Integer> result = enableOrDisable(req);
                if (!result.isSuccess()) {
                    throw new ServiceException(result.errorCode());
                }
            }
            Date effectiveDate = dimissionDate == null ? new Date() : dimissionDate;
            if (baseMapper.markDepartedFromWecom(
                    userId, tenantId, orgId, effectiveDate, CommonConstants.SYSTEM_BY) == 0) {
                throw new ServiceException(UserErrorCode.USER_NOT_EXIST);
            }
            SecurityUtil.removeUserAuth(userId);
            log.info("企微离职自动禁用ERP用户完成，userId = {}, tenantId = {}, orgId = {}",
                    userId, tenantId, orgId);
            return true;
        } finally {
            SecurityUtil.clearUser();
            if (previousUser != null) {
                SecurityUtil.setUser(previousUser);
            }
        }
    }

}
