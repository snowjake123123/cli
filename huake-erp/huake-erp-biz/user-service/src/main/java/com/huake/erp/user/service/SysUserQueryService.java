package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.system.api.dto.WmsUserCandidateDto;
import com.huake.erp.system.api.dto.WmsUserCandidatePageReqDto;
import com.huake.erp.system.api.dto.WmsUserCandidatePageRespDto;
import com.huake.erp.system.api.dto.WmsUserCandidateResolveReqDto;
import com.huake.erp.user.dao.SysUserDeptMapper;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.dao.SysUserOrgMapper;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserDept;
import com.huake.erp.user.enums.RoleTypeEnum;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.req.SysUsersOwnerPermissionDataVo;
import com.huake.erp.user.vo.resp.SysAccountOrgStatusVo;
import com.huake.erp.user.vo.resp.SysTenantOrgVo;
import com.huake.erp.user.vo.resp.SysUserDeptReportVo;
import com.huake.erp.user.vo.resp.SysUserLeaderRespVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 用户搜索服务实现类
 *
 * @author xiaokang
 * @since 2024-08-20
 */
@Slf4j
@Service
public class SysUserQueryService extends ServiceImpl<SysUserMapper, SysUser> {

    private static final int WMS_USER_PAGE_MAX_SIZE = 100;
    private static final int WMS_USER_RESOLVE_MAX_SIZE = 10000;
    private static final int WMS_USER_PIN_MAX_SIZE = 200;

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysUserMapper sysUserMapper;

    @Resource
    private SysUserDeptMapper userDeptMapper;

    @Resource
    private SysUserOrgMapper sysUserOrgMapper;

    /**
     * 查询 WMS 当前组织启用用户候选。
     *
     * @param request WMS 候选分页请求
     * @return 轻量用户候选分页
     */
    public WmsUserCandidatePageRespDto pageWmsUserCandidates(
            WmsUserCandidatePageReqDto request) {
        WmsUserCandidatePageReqDto normalized = request == null
                ? new WmsUserCandidatePageReqDto() : request;
        normalized.setOrgId(SecurityUtil.getUser().getOrgId());
        normalized.setPageNum(normalized.getPageNum() == null || normalized.getPageNum() < 1
                ? 1 : normalized.getPageNum());
        normalized.setPageSize(normalized.getPageSize() == null || normalized.getPageSize() < 1
                ? WMS_USER_PAGE_MAX_SIZE : Math.min(normalized.getPageSize(), WMS_USER_PAGE_MAX_SIZE));
        normalized.setKeyword(escapeLike(normalizeWmsUserKeyword(normalized.getKeyword())));
        // WMS 漏斗已勾选用户仅参与排序置顶，做防御性归一化，不改变候选范围。
        normalized.setPinnedUserIds(normalizeWmsUserPinnedIds(normalized.getPinnedUserIds()));
        // WMS 先按流水普通条件形成候选 ID；没有候选 ID 时必须返回空页，不能意外放大全组织用户目录。
        if (normalized.getUserIds() == null || normalized.getUserIds().isEmpty()) {
            return emptyWmsUserCandidatePage(normalized);
        }
        Page<WmsUserCandidateDto> page = new Page<>(normalized.getPageNum(), normalized.getPageSize());
        Page<WmsUserCandidateDto> result = sysUserMapper.pageWmsUserCandidates(page, normalized,
                normalized.getOrgId());
        WmsUserCandidatePageRespDto response = new WmsUserCandidatePageRespDto();
        response.setRecords(result == null || result.getRecords() == null ? List.of() : result.getRecords());
        response.setTotal(result == null ? 0 : result.getTotal());
        response.setPageNum(normalized.getPageNum());
        response.setPageSize(normalized.getPageSize());
        return response;
    }

    /** 创建空的 WMS 用户候选分页结果。 */
    private WmsUserCandidatePageRespDto emptyWmsUserCandidatePage(
            WmsUserCandidatePageReqDto request) {
        WmsUserCandidatePageRespDto response = new WmsUserCandidatePageRespDto();
        response.setRecords(List.of());
        response.setTotal(0);
        response.setPageNum(request.getPageNum());
        response.setPageSize(request.getPageSize());
        return response;
    }

    /**
     * 归一化 WMS 漏斗已勾选置顶用户 ID：过滤空值和非正数，去重并限制数量。
     *
     * @param pinnedUserIds WMS 漏斗已勾选用户 ID
     * @return 归一化后的置顶用户 ID
     */
    private List<Long> normalizeWmsUserPinnedIds(List<Long> pinnedUserIds) {
        if (pinnedUserIds == null || pinnedUserIds.isEmpty()) {
            return List.of();
        }
        return pinnedUserIds.stream()
                .filter(Objects::nonNull)
                .filter(id -> id > 0)
                .distinct()
                .limit(WMS_USER_PIN_MAX_SIZE)
                .toList();
    }

    /**
     * 批量解析 WMS 制单人候选，名称只来自当前组织的启用用户目录。
     *
     * @param request 批量解析请求
     * @return 用户候选
     */
    public List<WmsUserCandidateDto> resolveWmsUserCandidates(
            WmsUserCandidateResolveReqDto request) {
        if (request == null) {
            return List.of();
        }
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        request.setKeyword(escapeLike(normalizeWmsUserKeyword(request.getKeyword())));
        if (request.getUserIds() != null) {
            request.setUserIds(request.getUserIds().stream()
                    .filter(Objects::nonNull)
                    .filter(id -> id > 0)
                    .distinct()
                    .limit(WMS_USER_RESOLVE_MAX_SIZE)
                    .toList());
        }
        int limit = request.getLimit() == null || request.getLimit() < 1
                ? WMS_USER_RESOLVE_MAX_SIZE
                : Math.min(request.getLimit(), WMS_USER_RESOLVE_MAX_SIZE);
        request.setLimit(limit);
        if ((request.getUserIds() == null || request.getUserIds().isEmpty())
                && !org.springframework.util.StringUtils.hasText(request.getKeyword())) {
            return List.of();
        }
        return sysUserMapper.resolveWmsUserCandidates(request, request.getOrgId());
    }

    private String normalizeWmsUserKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        String value = keyword.strip();
        return value.length() > 100 ? value.substring(0, 100) : value;
    }

    /** 转义用户目录 LIKE 条件中的通配符，保持包含匹配语义。 */
    private String escapeLike(String value) {
        if (value == null) {
            return null;
        }
        return value.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    /**
     * 查询我作为上属的所有下属用户ID、递归 不包含我自己
     *
     * @param userId 用户id
     * @param orgId  组织ID
     * @return int
     */
    public Set<Long> selectUserAsLeader(Long userId, Long orgId) {
        return sysUserMapper.selectUserAsLeader(userId, orgId, SecurityUtil.getUser().getTenantId());
    }

    /**
     * 查询我作为上属的所有下属用户ID、递归 不包含我自己
     *
     * @param userId 用户id
     * @param orgId  组织ID
     * @return int
     */
    public Set<Long> selectUserAsImmediateLeader(Long userId, Long orgId) {
        return sysUserMapper.selectUserAsImmediateLeader(userId, orgId);
    }

    /**
     * 查询我以及我的上属的所有用户ID、递归
     *
     * @param userId 用户id
     * @param orgId  组织ID
     * @return int
     */
    public Set<Long> selectUserLeader(Long userId, Long orgId) {
        return sysUserMapper.selectUserLeader(userId, orgId, SecurityUtil.getUser().getTenantId());
    }

    /**
     * 查询用户的上级领导 递归上级的上级
     *
     * @param userIds 用户ids
     * @param orgId   组织ID
     */
    public Set<Long> selectUsersLeader(List<Long> userIds, Long orgId) {
        return sysUserMapper.selectUsersLeader(userIds, orgId, SecurityUtil.getUser().getTenantId());
    }

    /**
     * 查询我及用户的直属领导 递归上级直属领导的上级直属领导, 以及总经理
     *
     * @param userIds 用户ids
     * @param orgId   组织ID
     */
    public Set<Long> selectUsersImmediateLeadersManager(List<Long> userIds, Long orgId) {
        Set<Long> set = new HashSet<>();
        Set<Long> immediateLeaderIds = sysUserMapper.selectUsersImmediateLeaders(userIds, orgId, SecurityUtil.getUser().getTenantId());
        if (CollUtil.isNotEmpty(immediateLeaderIds)) {
            set.addAll(immediateLeaderIds);
        }
        SysUser sysUser = selectOrgGeneralManager(orgId);
        if (ObjectUtil.isNotNull(sysUser)) {
            set.add(sysUser.getUserId());
        }
        return set;
    }

    /**
     * 查询我及用户的直属领导与分属主管（均逐级向上递归），以及总经理
     *
     * @param userIds 用户ids
     * @param orgId   组织ID
     * @return 集合包含传入用户本人、直属领导链、分属主管链与总经理
     */
    public Set<Long> selectUsersAllLeadersManager(List<Long> userIds, Long orgId) {
        Set<Long> userAndLeaderIds = new HashSet<>();
        // 1. 直属领导链（含传入用户本人，逐级向上）
        List<SysUserLeaderRespVo> immediateLeaders = getUserImmediateLeaderResp(userIds, orgId);
        if (CollUtil.isNotEmpty(immediateLeaders)) {
            immediateLeaders.forEach(leader -> userAndLeaderIds.add(leader.getUserId()));
        }
        // 2. 分属主管链（逐级向上）
        List<SysUserLeaderRespVo> branchLeaders = selectUserBranchLeaderResp(userIds, orgId);
        if (CollUtil.isNotEmpty(branchLeaders)) {
            branchLeaders.forEach(leader -> userAndLeaderIds.add(leader.getUserId()));
        }
        // 3. 总经理
        SysUser sysUser = selectOrgGeneralManager(orgId);
        if (ObjectUtil.isNotNull(sysUser)) {
            userAndLeaderIds.add(sysUser.getUserId());
        }
        return userAndLeaderIds;
    }

    /**
     * 查询我及用户的直属领导 递归上级直属领导的上级直属领导, 不包含总经理
     *
     * @param userIds 用户ids
     * @param orgId   组织ID
     */
    public Set<Long> selectUsersImmediateLeaders(List<Long> userIds, Long orgId) {
        Set<Long> set = new HashSet<>();
        Set<Long> immediateLeaderIds = sysUserMapper.selectUsersImmediateLeaders(userIds, orgId, SecurityUtil.getUser().getTenantId());
        if (CollUtil.isNotEmpty(immediateLeaderIds)) {
            set.addAll(immediateLeaderIds);
        }
        return set;
    }


    /**
     * 通过部门ids查询用户
     *
     * @param deptIds 部门ids
     * @return 用户
     */
    public List<SysUser> selectUserByDeptIds(List<Long> deptIds) {
        if (CollectionUtils.isEmpty(deptIds)) {
            return new ArrayList<>();
        }
        return sysUserMapper.selectUserByDeptIds(deptIds);
    }

    public List<SysUserDeptReportVo> selectUserDept(List<Long> deptIds) {
        return sysUserMapper.selectUserDept(deptIds);
    }

    public List<SysUser> selectDataScopeUserByDeptIds(List<Long> deptIds) {
        if (CollectionUtils.isEmpty(deptIds)) {
            return new ArrayList<>();
        }
        return sysUserMapper.selectDataScopeUserByDeptIds(deptIds, new PermissionParamVo());
    }

    /**
     * 根据部门获取部门下的所属人员id
     *
     * @return 部门下所属员工信息
     */
    public Map<Long, List<Long>> getUserIdMapGroupByDeptIds() {
        List<SysUserDept> userDepts = userDeptMapper.getUsersByOrgId(SecurityUtil.getUser().getOrgId());
        return userDepts.stream().collect(Collectors.groupingBy(SysUserDept::getDeptId,
                Collectors.mapping(SysUserDept::getUserId, Collectors.toList())));
    }


    /**
     * 根据用户id集合获取用户信息
     *
     * @param ids 用户集合
     * @return 返回用户
     */
    public List<SysUserListVo> selectUserListByIds(List<Long> ids, Long orgId) {
        return sysUserMapper.selectUserListByIds(ids, orgId);
    }

    /**
     * 获取本人所在权限范围内用户
     *
     * @param permissionDataVo 查询条件
     * @return 当前操作人权限范围内的用户
     */
    public List<SysUserListVo> selectPermissionUserData(SysUsersOwnerPermissionDataVo permissionDataVo) {
        return sysUserMapper.selectPermissionUserData(permissionDataVo);
    }


    /**
     * 根据用户id集合批量查询用户信息
     *
     * @param userIds 用户id集合
     * @return 用户信息
     */
    public List<SysUser> getUserByIds(Collection<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<SysUser>().in(SysUser::getUserId, userIds);
        return sysUserService.list(queryWrapper);
    }

    /**
     * 根据用户id集合批量查询用户信息
     *
     * @param userIds 用户id集合
     * @return 用户信息
     */
    @Cacheable(cacheNames = "user:getUserListByIds", unless = "#result?.size() == 0")
    public List<SysUserListVo> getUserListByIds(Collection<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Lists.newArrayList();
        }
        return sysUserMapper.getUserListByIds(userIds, SecurityUtil.getUser().getOrgId());
    }

    public Set<SysUserListVo> getUserListVoByIds(Set<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Sets.newHashSet();
        }
        return sysUserMapper.getUserListByIds(userIds, SecurityUtil.getUser().getOrgId());
    }

    /**
     * 查询用户列表
     *
     * @param reqVo 查询条件
     * @return 用户列表
     */
    @Cacheable(cacheNames = "user:selectUserList", unless = "#result?.size() == 0")
    public List<SysUserListVo> selectUserList(SysUserReqVo reqVo) {
        return sysUserMapper.selectUserList(reqVo);
    }

    /**
     * 根据用户id集合批量查询用户信息
     *
     * @param userIds      用户id集合
     * @param ignoreTenant 是否忽略mybatis-plus自动拼接租户条件
     * @return 用户信息
     */
    @Cacheable(cacheNames = "user:getUserByIds", unless = "#result?.size() == 0")
    public List<SysUser> getUserByIds(List<Long> userIds, Boolean ignoreTenant) {
        if (CollUtil.isEmpty(userIds)) {
            return Lists.newArrayList();
        }
        if (Boolean.FALSE.equals(ignoreTenant)) {
            return getUserByIds(userIds);
        }
        return sysUserMapper.getUserByIds(userIds);
    }

    /**
     * 根据用户ID获取用户信息
     *
     * @param userId 用户ID，用于唯一标识一个用户
     * @return SysUser对象，包含用户详细信息如果用户不存在，则返回null
     */
    public SysUser getUserById(Long userId) {
        return sysUserMapper.selectById(userId);
    }


    /**
     * 获取用户map
     *
     * @param userIds 用户id集合
     * @return 用户信息map
     */
    public Map<Long, SysUser> getUserMapByUserIds(List<Long> userIds) {
        List<SysUser> users = this.getUserByIds(userIds);
        return users.stream().collect(Collectors.toMap(SysUser::getUserId, Function.identity()));
    }


    /**
     * 获取用户map
     *
     * @param userIds 用户id集合
     * @return 用户信息map
     */
    public Map<Long, String> getUserIdNameMapByUserIds(Collection<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Maps.newHashMap();
        }
        List<SysUser> users = sysUserService.list(new LambdaQueryWrapper<SysUser>()
                .select(SysUser::getUserId, SysUser::getRealName)
                .in(SysUser::getUserId, userIds));
        return users.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName, (v1, v2) -> v1));
    }

    /**
     * 获取用户map
     *
     * @return 用户信息map
     */
    public Map<Long, String> getUserIdNameMap(Long orgId) {
        List<SysUser> users = this.getSysUserByOrgId(orgId);
        return users.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
    }

    /**
     * 根据账号id获取对应的租户和组织信息
     *
     * @param accountId 账号id
     * @return 租户和组织信息
     */
    public List<SysTenantOrgVo> getTenantOrgByAccountId(Long accountId) {
        return sysUserMapper.getTenantOrgByAccountId(accountId);
    }

    /**
     * 账号在所有租户下的组织用户及启用状态（含已禁用用户）
     *
     * @param accountId 账号id
     * @return 组织用户及启用状态
     */
    public List<SysAccountOrgStatusVo> listAccountOrgStatus(Long accountId) {
        return sysUserMapper.listAccountOrgStatus(accountId);
    }

    /**
     * 按用户ID查询账号ID（跨租户）
     *
     * @param userIds 用户ID
     * @return 账号ID
     */
    public Set<Long> listAccountIdsByUserIds(Collection<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Collections.emptySet();
        }
        return new HashSet<>(sysUserMapper.listAccountIdsByUserIds(userIds));
    }


    /**
     * 根据账号id获取对应的租户和组织信息
     *
     * @param accountId 账号id
     * @return 租户和组织信息
     */
    public List<SysTenantOrgVo> getAccountTenantOrg(Long accountId, Long tenantId) {
        return sysUserMapper.getAccountTenantOrg(accountId, tenantId);
    }

    /**
     * 根据组织id获取当前组织的全部用户信息
     *
     * @param orgId 组织id
     * @return 当前组织的全部用户集合
     */
    public List<SysUser> getSysUserByOrgId(Long orgId) {
        return sysUserMapper.listSysUserByOrgId(orgId);
    }


    /**
     * 获取指定组织下所有用户ID
     *
     * @param orgId 组织ID
     * @return 用户ID集合
     */
    public List<Long> getOrgUserIds(Long orgId) {
        return getSysUserByOrgId(orgId).stream().map(SysUser::getUserId).collect(Collectors.toList());
    }


    /**
     * 获取指定用户在指定组织的直属上级
     *
     * @param userId 用户ID
     * @param orgId  组织Id
     * @return #{@link SysUser}
     */
    public SysUser getUserImmediateLeader(Long userId, Long orgId) {
        return sysUserOrgMapper.getUserImmediateLeader(userId, orgId);
    }

    /**
     * 获取指定用户在指定组织的直属上级
     *
     * @param userIds 用户ID
     * @param orgId   组织Id
     * @return #{@link SysUser}
     */
    public List<SysUser> getUserImmediateLeader(List<Long> userIds, Long orgId) {
        return sysUserOrgMapper.getUserImmediateLeaders(userIds, orgId);
    }


    /**
     * 查询用户的直属上级 如没有直属上级 直接到总经理
     *
     * @return #{@link SysUser}
     */
    public SysUser selectUserImmediateLimitGeneralManager(Long userId, Long orgId) {
        SysUser sysUser = getUserImmediateLeader(userId, orgId);
        if (sysUser == null) {
            sysUser = selectOrgGeneralManager(orgId);
        }
        return sysUser;
    }


    /**
     * 查询用户的直属上级 如没有直属上级、找分管上级， 没有分管上级 直接到总经理
     *
     * @return #{@link SysUser}
     */
    public SysUser selectUserSuperiorLimitGeneralManager(Long userId, Long orgId) {
        SysUser sysUser = getUserImmediateLeader(userId, orgId);
        // 如果没有直属上级 查询分管上级
        if (sysUser == null) {
            sysUser = selectUserBranchLeader(userId, orgId);
        }
        // 如果没有分管上级 查询总经理
        if (sysUser == null) {
            sysUser = selectOrgGeneralManager(orgId);
        }
        return sysUser;
    }


    /**
     * 查询用户的直属上级+分管上级+总经理
     *
     * @return #{@link SysUser}
     */
    public List<SysUser> selectUserAllSuperior(Long userId, Long orgId) {
        List<SysUser> sysUsers = Lists.newArrayList();
        SysUser sysUser = getUserImmediateLeader(userId, orgId);
        // 如果没有直属上级 查询分管上级
        if (sysUser != null) {
            sysUsers.add(sysUser);
        }
        sysUser = selectUserBranchLeader(userId, orgId);
        // 如果没有分管上级 查询总经理
        if (sysUser != null) {
            sysUsers.add(sysUser);
        }
        sysUser = selectOrgGeneralManager(orgId);
        if (sysUser != null) {
            sysUsers.add(sysUser);
        }
        return sysUsers;
    }

    /**
     * 查询用户的直属上级+分管上级+总经理
     *
     * @return #{@link SysUser}
     */
    public List<SysUser> selectUserAllSuperior(List<Long> userIds, Long orgId) {
        List<SysUser> sysUsers = Lists.newArrayList();
        List<SysUser> immediateLeaders = getUserImmediateLeader(userIds, orgId);
        if (CollUtil.isNotEmpty(immediateLeaders)) {
            sysUsers.addAll(immediateLeaders);
        }

        List<SysUser> branchLeaders = selectUserBranchLeader(userIds, orgId);
        // 查询分管上级
        if (CollUtil.isNotEmpty(branchLeaders)) {
            sysUsers.addAll(branchLeaders);
        }

        // 查询总经理
        SysUser sysUser = selectOrgGeneralManager(orgId);
        if (Objects.nonNull(sysUser)) {
            sysUsers.add(sysUser);
        }

        return sysUsers;
    }

    /**
     * 查询用户的所有直属上级+分管上级+总经理映射关系 递归
     *
     * @return #{@link SysUser}
     */
    public List<SysUserLeaderRespVo> selectUserAllSuperiorMap(List<Long> userIds, Long orgId) {
        List<SysUserLeaderRespVo> sysUsers = Lists.newArrayList();
        List<SysUserLeaderRespVo> immediateLeaders = getUserImmediateLeaderResp(userIds, orgId);
        if (CollUtil.isNotEmpty(immediateLeaders)) {
            sysUsers.addAll(immediateLeaders);
        }

        List<SysUserLeaderRespVo> branchLeaders = selectUserBranchLeaderResp(userIds, orgId);
        // 查询分管上级
        if (CollUtil.isNotEmpty(branchLeaders)) {
            sysUsers.addAll(branchLeaders);
        }

        // 查询总经理
        SysUser sysUser = selectOrgGeneralManager(orgId);
        if (Objects.nonNull(sysUser)) {
            sysUsers.addAll(userIds.stream()
                    .map(u -> new SysUserLeaderRespVo(u, sysUser.getUserId())).collect(Collectors.toList()));
        }
        return sysUsers;
    }

    /**
     * 查询用户的直属上级+分管上级+总经理 userIds
     *
     * @return #{@link SysUser}
     */
    public List<Long> selectUserAllSuperiorIds(Long userId, Long orgId) {
        List<SysUser> sysUsers = selectUserAllSuperior(userId, orgId);
        return sysUsers.stream().map(SysUser::getUserId).collect(Collectors.toList());
    }

    /**
     * 查询用户的直属上级+分管上级+总经理 userIds
     *
     * @return #{@link SysUser}
     */
    public List<Long> selectUserAllSuperiorIds(List<Long> userIds, Long orgId) {
        List<SysUser> sysUsers = selectUserAllSuperior(userIds, orgId);
        return sysUsers.stream().map(SysUser::getUserId).collect(Collectors.toList());
    }


    /**
     * 查询组织总经理角色的用户
     *
     * @param orgId 组织ID
     * @return set
     */
    public SysUser selectOrgGeneralManager(Long orgId) {
        return sysUserMapper.selectOrgGeneralManager(orgId, RoleTypeEnum.GENERAL_MANAGER.getRoleCode());
    }

    /**
     * 根据用户ID查询用户
     *
     * @param userId 用户id
     * @return SysUser
     */
    public SysUser selectUserByUserId(Long userId) {
        return sysUserMapper.selectById(userId);
    }

    /**
     * 获取用户的分属主管信息
     *
     * @param userId 用户id
     * @return SysUser
     */
    public SysUser selectUserBranchLeader(Long userId, Long orgId) {
        return sysUserOrgMapper.getUserBranchLeader(userId, orgId);
    }

    /**
     * 获取用户的分属主管信息
     *
     * @param userIds 用户id
     * @return SysUser
     */
    public List<SysUser> selectUserBranchLeader(List<Long> userIds, Long orgId) {
        return sysUserOrgMapper.getUserBranchLeaders(userIds, orgId);
    }

    /**
     * 获取用户的分属主管信息
     *
     * @param userIds 用户id
     * @return SysUser
     */
    public List<SysUserLeaderRespVo> selectUserBranchLeaderResp(List<Long> userIds, Long orgId) {
        return sysUserOrgMapper.selectUserBranchLeaderResp(userIds, orgId);
    }

    /**
     * 获取用户的分属主管信息
     *
     * @param userIds 用户id
     * @return SysUser
     */
    public List<SysUserLeaderRespVo> getUserImmediateLeaderResp(List<Long> userIds, Long orgId) {
        return sysUserOrgMapper.getUserImmediateLeaderResp(userIds, orgId);
    }


    /**
     * 查询用户直属主管的直属主管
     *
     * @param userId 用户id
     * @param orgId  组织id
     * @return SysUser
     */
    public SysUser selectUserSecondSuperiorByUserId(Long userId, Long orgId) {
        SysUser user = getUserImmediateLeader(userId, orgId);
        if (Objects.nonNull(user)) {
            return getUserImmediateLeader(user.getUserId(), orgId);
        }
        return null;
    }

    /**
     * 通过部门ids查询用户 无租户
     *
     * @param deptIds 部门ids
     * @return 用户
     */
    public List<Long> getUserIdsByDeptIdsNoTenantId(List<Long> deptIds) {
        if (CollectionUtils.isEmpty(deptIds)) {
            return new ArrayList<>();
        }
        return sysUserMapper.selectUserByDeptIdsNoTenantId(deptIds);
    }

    /**
     * 获取同一个账户在不同组织的信息
     *
     * @param orgId  组织id
     * @param userId 用户id
     */
    public SysUser selectOrgUserByOrgId(Long orgId, Long userId) {
        if (Objects.isNull(orgId) || Objects.isNull(userId)) {
            return null;
        }
        return sysUserMapper.selectOrgUserByOrgId(orgId, userId);
    }

    /**
     * 获取同一个账户在不同组织的精简信息
     *
     * @param orgId  组织id
     * @param userId 用户id
     */
    public SysUser selectOrgUserSimpleByOrgId(Long orgId, Long userId) {
        if (Objects.isNull(orgId) || Objects.isNull(userId)) {
            return null;
        }
        return sysUserMapper.selectOrgUserSimpleByOrgId(orgId, userId);
    }

    /**
     * 递归获取用户所有上级以及总经理的映射
     *
     * @param userIds 用户ids
     * @param orgId   组织id
     * @return 用户所有上级以及总经理的映射
     */
    public Map<Long, Set<Long>> selectUserAllSuperiorIdMap(List<Long> userIds, Long orgId) {
        Map<Long, Set<Long>> map = Maps.newHashMap();
        userIds.forEach(userId -> {
            Set<Long> superiorIds = selectUserAllLeaderAndGeneralManager(userId, orgId);
            map.put(userId, superiorIds);
        });
        return map;
    }

    /**
     * 递归获取用户所有上级以及总经理的ids 分属主管+直属主管+总经理+自己
     *
     * @param userId 用户id
     * @param orgId  组织id
     * @return 用户所有上级以及总经理的ids
     */
    public Set<Long> selectUserAllLeaderAndGeneralManager(Long userId, Long orgId) {
        Set<Long> set = sysUserMapper.selectUserLeader(userId, orgId, SecurityUtil.getUser().getTenantId());
        SysUser sysUser = selectOrgGeneralManager(orgId);
        if (ObjectUtil.isNotNull(sysUser)) {
            set.add(sysUser.getUserId());
        }
        return set;
    }

    public List<DeptIdName> deptFunnel(SysUserReqVo userReqVo) {
        return sysUserMapper.deptFunnel(userReqVo);
    }

    public List<String> getUserEmailByUserIds(List<Long> notifyUserIds) {
        if (CollUtil.isEmpty(notifyUserIds)) {
            return new ArrayList<>();
        }
        List<SysUser> sysUsers = sysUserMapper.selectByIds(notifyUserIds);
        return sysUsers.stream().map(SysUser::getUserEmail).filter(StrUtil::isNotBlank).collect(Collectors.toList());
    }

    public List<Long> queryNoDeptUserIds() {
        return sysUserMapper.queryNoDeptUserIds(SecurityUtil.getSimpleUser().getOrgId());
    }

    public String getUserName(Long userId) {
        return sysUserMapper.getUserName(userId);
    }
}

