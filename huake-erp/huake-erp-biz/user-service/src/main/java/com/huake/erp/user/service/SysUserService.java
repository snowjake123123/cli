package com.huake.erp.user.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.co.vo.resp.CoConferenceUserInfoRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHStrUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.mail.api.message.MailMessage;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.model.SysTenant;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.SysPrintSignatureSetUp;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.app.SysAppDeptReqVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.SysAuthMenuVo;
import com.huake.erp.model.system.vo.resp.SysAuthRoleMenuPermissionVo;
import com.huake.erp.model.system.vo.resp.app.SysAppEmailUserRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.aspect.DataScopeAspect;
import com.huake.erp.user.dao.SysTenantMapper;
import com.huake.erp.user.dao.SysUserDeptMapper;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.dao.SysUserOrgMapper;
import com.huake.erp.user.dao.SysUserPostMapper;
import com.huake.erp.user.dao.SysUserRoleMapper;
import com.huake.erp.user.dao.UserSysParamSettingMapper;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysRoleDataPermission;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserDept;
import com.huake.erp.user.entity.SysUserPost;
import com.huake.erp.user.entity.SysUserRole;
import com.huake.erp.user.enums.AccountSourceEnum;
import com.huake.erp.user.event.SaleQuotaUserChangeEvent;
import com.huake.erp.user.event.AccountPasswordChangedEvent;
import com.huake.erp.user.event.UserAttendanceRefreshEvent;
import com.huake.erp.user.event.UserDisabledEvent;
import com.huake.erp.user.event.UserEmployeeCreateEvent;
import com.huake.erp.user.event.UserEmployeeUpdateEvent;
import com.huake.erp.user.util.UserMessagePushUtil;
import com.huake.erp.user.vo.req.BizFileReqVo;
import com.huake.erp.user.vo.req.ImportOperatorContext;
import com.huake.erp.user.vo.req.SaleQuotaUserChangeDTO;
import com.huake.erp.user.vo.req.SaleQuotaUserChangeItem;
import com.huake.erp.user.vo.req.SysAccountUpsertVo;
import com.huake.erp.user.vo.req.SysMobileUserUpsertVo;
import com.huake.erp.user.vo.req.SysRegisterVo;
import com.huake.erp.user.vo.req.SysTenantResetPwdVo;
import com.huake.erp.user.vo.req.SysUserAccountUpsertVo;
import com.huake.erp.user.vo.req.SysUserAddReqVo;
import com.huake.erp.user.vo.req.SysUserBatchUpdateVo;
import com.huake.erp.user.vo.req.SysUserByRoleReq;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.req.SysUserUpsertVo;
import com.huake.erp.user.vo.req.UserEmployeeSyncDTO;
import com.huake.erp.user.vo.req.UserImportFromTenantPageReqVo;
import com.huake.erp.user.vo.req.UserImportFromTenantReqVo;
import com.huake.erp.user.vo.resp.BizFileRespVo;
import com.huake.erp.user.vo.resp.CurrUserInfoRespVo;
import com.huake.erp.user.vo.resp.OriginalUserInfoRespVo;
import com.huake.erp.user.vo.resp.PostFunnelVo;
import com.huake.erp.user.vo.resp.RoleFunnelVo;
import com.huake.erp.user.vo.resp.SysAccountRespVo;
import com.huake.erp.user.vo.resp.SysAccountUserRespVo;
import com.huake.erp.user.vo.resp.SysDecimalRespVo;
import com.huake.erp.user.vo.resp.SysMobilePersonalDataRespVo;
import com.huake.erp.user.vo.resp.SysTenantOrgVo;
import com.huake.erp.user.vo.resp.SysUserDetailVo;
import com.huake.erp.user.vo.resp.SysUserElectronicSignVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.user.vo.resp.SysUserOrgDetailVo;
import com.huake.erp.user.vo.resp.SysUserRespVo;
import com.huake.erp.user.vo.resp.SysUserSimple;
import com.huake.erp.user.vo.resp.SysUserVo;
import com.huake.erp.user.vo.resp.UserImportFromTenantPageVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 针对表【sys_user(用户的信息表)】的数据库操作Service实现
 *
 * @author admin
 * @since 2022-10-31
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.NONE, dataCode = "commonUser")
@FileObjTypeData(objType = {FileObjTypeEnum.USER_AVATAR, FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE})
public class SysUserService extends ServiceImpl<SysUserMapper, SysUser> implements ICommonPrintService, IFileObjService {

    /**
     * 数据权限范围过滤关键字（与 DataScopeAspect 保持一致）
     */
    private static final String DATA_SCOPE = "dataScope";

    @Resource
    private SysUserMapper sysUserMapper;
    @Resource
    private SysTenantMapper sysTenantMapper;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private SysUserRoleService userRoleService;
    @Resource
    private SysRoleMenuService sysRoleMenuService;
    @Resource
    private SysRoleDataPermissionService sysRoleDataPermissionService;
    @Resource
    private SysUserMenuService sysUserMenuService;
    @Resource
    private SysUserRoleMapper userRoleMapper;
    @Resource
    private SysUserPostMapper userPostMapper;
    @Resource
    private SysUserPostService userPostService;
    @Resource
    private SysUserDeptMapper userDeptMapper;
    @Resource
    private SysUserDeptService userDeptService;
    @Resource
    private SysUserOrgMapper userOrgMapper;
    @Resource
    private HuakePasswordEncoder passwordEncoder;
    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysUserSignatureService userSignatureService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysOrganizationService organizationService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysRoleService sysRoleService;
    @Resource
    private SysPostService sysPostService;
    @Resource
    private SysAccountService sysAccountService;
    @Resource
    private UserSysParamSettingMapper userSysParamSettingMapper;
    @Autowired
    private OutboxService outboxService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;
    private static final String ORDINARY_EMPLOYEES_ROLE_CODE = "ORDINARY_EMPLOYEES";

    /**
     * 新增保存用户信息
     *
     * @return 结果
     */
    @CacheEvict(cacheNames = {"user", "role", "dept"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insertUser(SysUserAccountUpsertVo userAccount) {
        // 取租户管理中设置的用户阈值判断是否超出数量
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        SysUserUpsertVo userUpsertVo = userAccount.getUser();
        if (Boolean.FALSE.equals(currentUser.getIsTenantAdmin())) {
            userUpsertVo.setOrgId(currentUser.getOrgId());
        }
        if (validTenantThresholds(currentUser)) {
            return BaseResult.ofFail(UserErrorCode.USER_NUMBER_REACH_CEILING);
        }
        // 校验用户是否唯一
        verifyUserUnique(userUpsertVo);

        // 编码生成 JH-公司名称首字母+时间-用户代码
        String userCode = generateUserCode();
        userUpsertVo.setUserCode(userCode);

        SysUser sysUser = new SysUser();
        BeanUtils.copyProperties(userUpsertVo, sysUser);
        sysUser.setUserStatus(EnableDisableEnum.ENABLE.getValue());
        sysUser.setUserId(IdWorker.getId());
        if (Boolean.TRUE.equals(currentUser.getIsTenantAdmin())) {
            sysUser.setCreateBy(CommonConstants.TENANT_CREATE_BY);
        }
        // 保存用户组织相关信息
        sysUser.setOrgId(userUpsertVo.getOrgId());
        sysUser.setTenantId(currentUser.getTenantId());
        sysUser.setIsDefaultOrg(false);
        sysUser.setImmediateLeader(userUpsertVo.getImmediateLeader());
        sysUser.setBranchLeader(userUpsertVo.getBranchLeader());
        sysUser.setCreateName(currentUser.getRealName());
        applicationEventPublisher.publishEvent(UserAttendanceRefreshEvent.beforeWrite(currentUser.getTenantId(), sysUser.getOrgId()));
        // 保存用户和账号关联关系
        SysAccountUpsertVo accountUpsertVo = userAccount.getAccount();
        SysAccount sysAccount = sysAccountService.generateAccount(accountUpsertVo, userAccount.getFileReq(), currentUser);
        verifyAccountUnique(sysAccount.getAccountId(), sysUser.getOrgId());
        sysUser.setAccountId(sysAccount.getAccountId());
        sysUser.setIsDefaultOrg(accountUpsertVo.getIsDefaultOrg());
        int insert = sysUserMapper.insert(sysUser);
        if (insert > 0) {
            // 保存用户组织相关信息
            saveUserOrgInfo(sysUser.getUserId(), sysUser.getTenantId(), userUpsertVo);
            // 用户可保留多条关系，自动建档只取请求顺序中的首个部门和岗位。
            publishUserEmployeeCreateEventIfEnterprise(sysUser, sysAccount,
                    firstAssignmentId(userUpsertVo.getDeptIds()), firstAssignmentId(userUpsertVo.getPostIds()));
            applicationEventPublisher.publishEvent(UserAttendanceRefreshEvent.afterWrite(
                    sysUser.getTenantId(), sysUser.getOrgId(), List.of(sysUser.getUserId())));
        }
        // 创建用户虚拟邮箱账号
        outboxService.sendMessage(sysUser, MailMessage.initUserVirtualMailAccount());
//        remoteMailAccountInfoService.initUserVirtualMailAccount(sysUser);
        return BaseResult.ofSuccess(insert);
    }

    public void verifyAccountUnique(Long accountId, Long orgId) {
        // 用户账号重复校验
        List<SysUser> list = list(new LambdaQueryWrapper<SysUser>().eq(SysUser::getAccountId, accountId)
                .eq(SysUser::getOrgId, orgId));
        if (CollUtil.isNotEmpty(list)) {
            throw new ServiceException(UserErrorCode.ACCOUNT_ORG_EXIST,
                    CollUtil.join(list.stream().map(SysUser::getRealName).toList(), ","));
        }
    }


    private boolean validTenantThresholds(SecurityUserInfo currentUser) {
        int userThresholds = sysTenantMapper.getTenantUserThresholds(currentUser.getTenantId());
        Long userCount = baseMapper.selectEnabledUserCount(currentUser.getTenantId());
        return userCount >= userThresholds;
    }


    public void check(Long userId, Long leaderId, Long orgId) {
        if (ObjectUtil.isNull(leaderId)) {
            return;
        }
        if (NumberUtil.equals(userId, leaderId)) {
            throw new ServiceException(UserErrorCode.CANNOT_SET_YOURSELF_AS_YOUR_OWN_DIRECT_SUPERVISOR);
        }
        List<Long> leaderLeaderIds = Lists.newArrayList(userQueryService.selectUserAsLeader(leaderId, orgId));
        if (CollUtil.isNotEmpty(leaderLeaderIds) && CollUtil.contains(leaderLeaderIds, userId)) {
            throw new ServiceException(UserErrorCode.CANNOT_SET_SUBORDINATE_AS_THEIR_DIRECT_SUPERIOR);
        }
    }

    private String generateUserCode() {
        int i = 1;
        SecurityUserInfo user = SecurityUtil.getUser();
        String tenantAccount = user.getTenantAccount();
        String userCode = baseMapper.getMaxUserId(user.getTenantId());
        if (ObjectUtil.isNotNull(userCode)) {
            String[] codes = userCode.split("-");
            int count = Integer.parseInt(codes[2]);
            i = ++count;
        }
        userCode = tenantAccount + StrPool.DASHED + String.format("%0" + NumberConstants.FIVE + "d", i);
        return userCode;
    }

    private String generateUserCode(Long tenantId) {
        int i = 1;
        SysTenant tenant = sysTenantMapper.getTenantById(tenantId);
        String userCode = baseMapper.getMaxUserId(tenantId);
        if (ObjectUtil.isNotNull(userCode)) {
            String[] codes = userCode.split("-");
            int count = Integer.parseInt(codes[2]);
            i = ++count;
        }
        userCode = tenant.getTenantAccount() + StrPool.DASHED + String.format("%0" + NumberConstants.FIVE + "d", i);
        return userCode;
    }

    private void verifyUserUnique(SysUserUpsertVo user) {
        // 用户工号重复校验
        if (CharSequenceUtil.isNotBlank(user.getUserNo()) && checkUserNoUnique(user.getUserNo(), user.getUserId(), user.getOrgId()) > 0) {
            throw new ServiceException(UserErrorCode.USER_NO_EXIST);
        }
    }


    /**
     * 保存用户组织相关 角色|岗位|部门 信息
     *
     * @param userId       用户id
     * @param tenantId     租户ID
     * @param userUpsertVo 用户组织相关
     */
    public void saveUserOrgInfo(Long userId, Long tenantId, SysUserUpsertVo userUpsertVo) {
        List<Long> roleIds = userUpsertVo.getRoleIds();
        List<Long> deptIds = userUpsertVo.getDeptIds();
        List<Long> postIds = userUpsertVo.getPostIds();

        // 保存用户角色关系
        userRoleService.saveUserRole(userId, roleIds, tenantId);
        // 保存用户与部门的对应关系
        saveUserDept(userId, deptIds, tenantId);
        // 保存用户岗位关系
        saveUserPost(userId, postIds, tenantId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveUserRoleDeptPost(Long userId, Long tenantId, Long roleId, Long deptId, Long postId) {
        if (Objects.nonNull(roleId)) {
            // 保存用户角色关系
            userRoleService.batchInsertUserRole(userId, Lists.newArrayList(roleId), tenantId);
        }
        if (Objects.nonNull(deptId)) {
            // 保存用户与部门的对应关系
            userDeptService.batchInsertUserDept(userId, Lists.newArrayList(deptId), tenantId);
        }
        if (Objects.nonNull(postId)) {
            // 保存用户岗位关系
            userPostService.batchInsertUserPost(userId, Lists.newArrayList(postId), tenantId);
        }
    }

    /**
     * 校验用户唯一
     *
     * @param userNo 工号
     * @param userId 用户id
     * @param orgId  组织id
     * @return 重复的行数
     */
    private Long checkUserNoUnique(String userNo, Long userId, Long orgId) {
        return baseMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUserNo, userNo)
                .eq(SysUser::getOrgId, orgId)
                .ne(Objects.nonNull(userId), SysUser::getUserId, userId));
    }

    /**
     * 给角色分配人员
     *
     * @param roleId   角色id
     * @param userIds  人员ids
     * @param tenantId 租户id
     */
    @CacheEvict(cacheNames = {"user", "role", "menu"}, allEntries = true)
    public int batchSaveUserRole(Long roleId, List<Long> userIds, Long tenantId) {
        if (CollUtil.isEmpty(userIds)) {
            return NumberConstants.ZERO;
        }
        Set<SysUserRole> userRoles = new HashSet<>();
        userIds.forEach(userId -> {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(userId);
            userRole.setRoleId(roleId);
            userRole.setTenantId(tenantId);
            userRoles.add(userRole);
        });
        return userRoleMapper.insertUserRole(CollUtil.newArrayList(userRoles));
    }

    private void saveUserDept(Long userId, List<Long> deptIds, Long tenantId) {
        if (CollUtil.isEmpty(deptIds)) {
            return;
        }
        Set<SysUserDept> userDept = new HashSet<>();
        deptIds.forEach(deptId -> {
            SysUserDept sysUserDept = new SysUserDept();
            sysUserDept.setUserId(userId);
            sysUserDept.setDeptId(deptId);
            sysUserDept.setTenantId(tenantId);
            userDept.add(sysUserDept);
        });
        userDeptMapper.insertUserDept(CollUtil.newArrayList(userDept));
    }

    private void saveUserPost(Long userId, List<Long> postIds, Long tenantId) {
        if (CollUtil.isEmpty(postIds)) {
            return;
        }
        Set<SysUserPost> userPosts = new HashSet<>();
        postIds.forEach(postId -> {
            SysUserPost userPost = new SysUserPost();
            userPost.setUserId(userId);
            userPost.setPostId(postId);
            userPost.setTenantId(tenantId);
            userPosts.add(userPost);
        });
        userPostMapper.insertUserPost(CollUtil.newArrayList(userPosts));
    }

    /**
     * 修改用户
     *
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"user", "role", "dept", "menu"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateUser(SysUserUpsertVo userEditVo) {
        SysUser sysUser = super.getById(userEditVo.getUserId());
        if (Objects.isNull(sysUser)) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
        }
        SysUser oldUser = BeanUtil.copyProperties(sysUser, SysUser.class);
//        SysAccount sysAccount = sysAccountService.getAccountByUserId(sysUser.getUserId());
//        if (Objects.isNull(sysAccount)) {
//            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
//        }
        verifyUserUnique(userEditVo);
        BeanUtil.copyProperties(userEditVo, sysUser, "userStatus");
        if (ObjectUtil.isNull(sysUser.getOrgId())) {
            return BaseResult.ofFail(UserErrorCode.USER_NO_CHOICE_DEFAULT_ORG);
        }
        // 校验用户有效性
        SysUserBatchUpdateVo reqVo = BeanUtil.copyProperties(userEditVo, SysUserBatchUpdateVo.class);
        reqVo.setOrgId(sysUser.getOrgId());
        reqVo.setUserIds(Lists.newArrayList(sysUser.getUserId()));
        BaseResult<Object> baseResult = checkBatchParams(reqVo);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }
        boolean editDepartments = CollUtil.isNotEmpty(userEditVo.getDeptIds());
        boolean syncFirstDepartment = editDepartments && loadUserDeptIds(sysUser, false).isEmpty()
                && needEmployeeSync(sysUser.getTenantId());
        if (syncFirstDepartment) {
            // 首次补部门与建档、人员重落采用相同锁顺序，先锁考勤组织再写用户。
            applicationEventPublisher.publishEvent(UserAttendanceRefreshEvent.beforeWrite(sysUser.getTenantId(), sysUser.getOrgId()));
        }
        int result = sysUserMapper.updateById(sysUser);
        if (result > 0) {
            Set<Long> oldDeptIds = editDepartments ? loadUserDeptIds(sysUser, syncFirstDepartment) : Collections.emptySet();
            updateUserOrgInfo(userEditVo, sysUser);
            Long firstDeptId = null;
            Long firstPostId = null;
            if (editDepartments) {
                Set<Long> newDeptIds = loadUserDeptIds(sysUser, false);
                if (syncFirstDepartment && oldDeptIds.isEmpty()) {
                    firstDeptId = firstEnabledSavedDept(sysUser.getOrgId(), userEditVo.getDeptIds(), newDeptIds);
                    if (firstDeptId != null) {
                        firstPostId = firstAssignmentId(userEditVo.getPostIds());
                    }
                }
                Set<Long> removedDeptIds = new HashSet<>(oldDeptIds);
                removedDeptIds.removeAll(newDeptIds);
                Set<Long> addedDeptIds = new HashSet<>(newDeptIds);
                addedDeptIds.removeAll(oldDeptIds);
                if (CollUtil.isNotEmpty(removedDeptIds) || CollUtil.isNotEmpty(addedDeptIds)) {
                    SecurityUserInfo currentUser = SecurityUtil.getUser();
                    LocalDateTime actionTime = LocalDateTime.now();
                    SaleQuotaUserChangeDTO dto = new SaleQuotaUserChangeDTO();
                    dto.setActionType(2);
                    dto.setActionTime(actionTime);
                    dto.setTenantId(currentUser.getTenantId());
                    dto.setOperatorId(currentUser.getUserId());
                    SaleQuotaUserChangeItem item = new SaleQuotaUserChangeItem();
                    item.setUserId(sysUser.getUserId());
                    item.setOrgId(sysUser.getOrgId());
                    item.setRemovedDeptIds(new ArrayList<>(removedDeptIds));
                    item.setAddedDeptIds(new ArrayList<>(addedDeptIds));
                    dto.setItems(Collections.singletonList(item));
                    applicationEventPublisher.publishEvent(new SaleQuotaUserChangeEvent(this, dto));
                }
            }
            // 发布双向同步 UPDATE 事件
            publishUserEmployeeUpdateEventIfEnterprise(sysUser, oldUser, firstDeptId, firstPostId);
        }
        String key = SecCacheKey.REFRESH_AUTH + sysUser.getUserId();
        Object isRefresh = RedisUtil.strGet(key);
        if (Objects.isNull(isRefresh) || !Objects.equals(isRefresh, NumberConstants.ONE)) {
            RedisUtil.strSet(key, NumberConstants.ONE, 1800L);
            // 通知刷新权限
            UserMessagePushUtil.userRefreshPushMessage(CollUtil.newArrayList(sysUser.getUserId()),
                    sysUser.getOrgId(), sysUser.getTenantId());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 批量修改用户
     *
     * @param reqVo 修改信息
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"user", "role", "dept", "menu"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateUserBatch(SysUserBatchUpdateVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        reqVo.setOrgId(orgId);
        BaseResult<Object> result = checkBatchParams(reqVo);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 更新用户部门信息
        if (CollUtil.isNotEmpty(reqVo.getDeptIds())) {
            sysDeptService.updateBatchUserDept(reqVo.getUserIds(), reqVo.getDeptIds(), orgId, user.getTenantId());
        }

        // 更新岗位信息
        if (CollUtil.isNotEmpty(reqVo.getPostIds())) {
            sysPostService.updateBatchUserPost(reqVo.getUserIds(), reqVo.getPostIds(), orgId, user.getTenantId());
        }

        // 更新角色信息
        if (CollUtil.isNotEmpty(reqVo.getRoleIds())) {
            sysRoleService.updateBatchUserRole(reqVo.getUserIds(), reqVo.getRoleIds(), orgId, user.getTenantId());
        }

        // 更新主管信息
        boolean branchLeader = Objects.nonNull(reqVo.getBranchLeader()) && !Objects.equals(reqVo.getBranchLeader(), NumberConstants.LONG_ZERO);
        boolean immediateLeader = Objects.nonNull(reqVo.getImmediateLeader()) && !Objects.equals(reqVo.getImmediateLeader(), NumberConstants.LONG_ZERO);
        if (branchLeader || immediateLeader) {
            updateUserLeader(orgId, reqVo.getUserIds(), reqVo.getBranchLeader(), reqVo.getImmediateLeader());
        }
        // 刷新缓存信息
        if (CollUtil.isNotEmpty(reqVo.getRoleIds())) {
            refreshUserInfo(reqVo.getUserIds());
        }
        return BaseResult.ofSuccess();
    }


    /**
     * @param orgId           组织ID
     * @param userIds         用户ids
     * @param branchLeader    分属主管
     * @param immediateLeader 直属主管
     */
    private void updateUserLeader(Long orgId, List<Long> userIds, Long branchLeader, Long immediateLeader) {
        LambdaUpdateWrapper<SysUser> wrapper = new LambdaUpdateWrapper<>();
        wrapper.in(SysUser::getUserId, userIds).eq(SysUser::getOrgId, orgId)
                .set(SysUser::getBranchLeader, branchLeader)
                .set(SysUser::getImmediateLeader, immediateLeader);
        sysUserMapper.update(wrapper);
    }

    private void updateUserOrgInfo(SysUserUpsertVo user, SysUser sysUser) {
        Long tenantId = sysUser.getTenantId();
        List<Long> roleIds = user.getRoleIds();
        List<Long> deptIds = user.getDeptIds();
        List<Long> postIds = user.getPostIds();

        // 重置用户角色对应关系
        if (CollUtil.isNotEmpty(roleIds)) {
            userRoleMapper.deleteUserRole(sysUser.getUserId(), CollUtil.toList(sysUser.getOrgId()));
            userRoleService.saveUserRole(sysUser.getUserId(), roleIds, tenantId);
        }
        // 重置用户部门对应关系
        if (CollUtil.isNotEmpty(deptIds)) {
            userDeptMapper.deleteUserDept(sysUser.getUserId(), CollUtil.toList(sysUser.getOrgId()));
            saveUserDept(sysUser.getUserId(), deptIds, tenantId);
        }
        // 重置用户岗位对应关系
        if (CollUtil.isNotEmpty(postIds)) {
            userPostMapper.deleteUserPost(sysUser.getUserId(), CollUtil.toList(sysUser.getOrgId()));
            // 保存用户岗位
            saveUserPost(sysUser.getUserId(), postIds, tenantId);
        }
    }


    /**
     * 通过角色ID查询用户
     *
     * @param reqVo 查询条件
     * @return 用户分页列表
     */
    public Page<SysUserSimple> pageByRole(SysUserByRoleReq reqVo) {
        Page<SysUserSimple> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.pageByRole(reqVo, page);
    }

    /**
     * 用户分页列表
     *
     * @param reqVo 查询条件
     * @return 用户分页列表
     */
    public BaseResult<Page<SysUserVo>> pageUserNoDataPermission(SysUserReqVo reqVo) {
        Integer pageNum = reqVo.getPageNum();
        Integer pageSize = reqVo.getPageSize();
        Page<SysUserVo> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(user.getOrgId());
        }
        return getSysUserListNoDataPermission(reqVo, page, false);
    }

    private BaseResult<Page<SysUserVo>> getSysUserListNoDataPermission(SysUserReqVo reqVo,
                                                                       Page<SysUserVo> page,
                                                                       boolean useOriginalUser) {
        dealHasContainsEmpty(reqVo);
        List<Long> deptIds;
        if (CollUtil.isNotEmpty(reqVo.getDeptIds())) {
            // deptIds 为主，忽略 deptId
            deptIds = reqVo.getDeptIds();
        } else {
            // 都没有 → 查询子部门
            deptIds = baseMapper.selectChildNode(reqVo);
        }
        // 2. 统一处理 nonZeroDeptIds 和 deptHasZero（仅当 deptIds 非空时）
        if (CollUtil.isNotEmpty(deptIds)) {
            List<Long> nonZeroDeptIds = deptIds.stream()
                    .filter(id -> !Objects.equals(id, NumberConstants.LONG_ZERO))
                    .collect(Collectors.toList());

            boolean deptHasZero = deptIds.contains(NumberConstants.LONG_ZERO);

            reqVo.setNonZeroDeptIds(nonZeroDeptIds);
            reqVo.setDeptHasZero(deptHasZero);
        }

        reqVo.setDeptIds(deptIds);
        Page<SysUserVo> listPage;
        if (useOriginalUser) {
            listPage = baseMapper.selectUserPageForOriginalUserNoDataPermission(page, reqVo);
        } else {
            listPage = baseMapper.selectUserPageNoDataPermission(page, reqVo);
        }
        if (Objects.isNull(listPage) || CollUtil.isEmpty(listPage.getRecords())) {
            return BaseResult.ofSuccess(listPage);
        }
        List<SysUserVo> records = listPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 当前页所有userIds
            Set<Long> currPageUserIds = Sets.newHashSet();
            records.forEach(v -> {
                currPageUserIds.add(v.getCreateBy());
                currPageUserIds.add(v.getBranchLeader());
                currPageUserIds.add(v.getImmediateLeader());
            });

            Map<Long, String> userIdNameMap = userQueryService.getUserIdNameMapByUserIds(currPageUserIds.stream().filter(Objects::nonNull).toList());

            // 设置当前用户部门信息
            Set<Long> userIds = records.stream().map(SysUserVo::getUserId).collect(Collectors.toSet());
            List<DownListVo> userDeptStrList = userDeptMapper.getUserDeptStrByUserIds(userIds, reqVo.getOrgId());
            Map<Long, String> userDaptStrMap = userDeptStrList.stream().collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue));

            records.forEach(user -> {
                user.setCreateName(userIdNameMap.getOrDefault(user.getCreateBy(), user.getCreateName()));
                user.setBranchLeaderName(userIdNameMap.getOrDefault(user.getBranchLeader(), ""));
                user.setImmediateLeaderName(userIdNameMap.getOrDefault(user.getImmediateLeader(), ""));
                user.setAccountPassword(null);
                user.setDeptName(userDaptStrMap.get(user.getUserId()));
            });


        }
        listPage.setRecords(records);
        return BaseResult.ofSuccess(listPage);
    }

    /**
     * 用户分页列表
     *
     * @param reqVo 查询条件
     * @return 用户分页列表
     */
    public BaseResult<Page<SysUserVo>> pageUser(SysUserReqVo reqVo) {
        Integer pageNum = reqVo.getPageNum();
        Integer pageSize = reqVo.getPageSize();
        Page<SysUserVo> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(user.getOrgId());
        }
        return getSysUserList(reqVo, page, false);
    }

    private BaseResult<Page<SysUserVo>> getSysUserList(SysUserReqVo reqVo,
                                                       Page<SysUserVo> page,
                                                       boolean useOriginalUser) {
        dealHasContainsEmpty(reqVo);
        List<Long> deptIds;
        if (CollUtil.isNotEmpty(reqVo.getDeptIds())) {
            // deptIds 为主，忽略 deptId
            deptIds = reqVo.getDeptIds();
        } else {
            // 都没有 → 查询子部门
            deptIds = baseMapper.selectChildNode(reqVo);
        }
        // 2. 统一处理 nonZeroDeptIds 和 deptHasZero（仅当 deptIds 非空时）
        if (CollUtil.isNotEmpty(deptIds)) {
            List<Long> nonZeroDeptIds = deptIds.stream()
                    .filter(id -> !Objects.equals(id, NumberConstants.LONG_ZERO))
                    .collect(Collectors.toList());

            boolean deptHasZero = deptIds.contains(NumberConstants.LONG_ZERO);

            reqVo.setNonZeroDeptIds(nonZeroDeptIds);
            reqVo.setDeptHasZero(deptHasZero);
        }

        reqVo.setDeptIds(deptIds);
        Page<SysUserVo> listPage;
        if (useOriginalUser) {
            listPage = baseMapper.selectUserPageForOriginalUser(page, reqVo);
        } else {
            listPage = baseMapper.selectUserPage(page, reqVo);
        }
        if (Objects.isNull(listPage) || CollUtil.isEmpty(listPage.getRecords())) {
            return BaseResult.ofSuccess(listPage);
        }
        List<SysUserVo> records = listPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 当前页所有userIds
            Set<Long> currPageUserIds = Sets.newHashSet();
            records.forEach(v -> {
                currPageUserIds.add(v.getCreateBy());
                currPageUserIds.add(v.getBranchLeader());
                currPageUserIds.add(v.getImmediateLeader());
            });

            Map<Long, String> userIdNameMap = userQueryService.getUserIdNameMapByUserIds(currPageUserIds.stream().filter(Objects::nonNull).toList());

            // 设置当前用户部门信息
            Set<Long> userIds = records.stream().map(SysUserVo::getUserId).collect(Collectors.toSet());
            List<DownListVo> userDeptStrList = userDeptMapper.getUserDeptStrByUserIds(userIds, reqVo.getOrgId());
            Map<Long, String> userDaptStrMap = userDeptStrList.stream().collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue));

            records.forEach(user -> {
                user.setCreateName(userIdNameMap.getOrDefault(user.getCreateBy(), user.getCreateName()));
                user.setBranchLeaderName(userIdNameMap.getOrDefault(user.getBranchLeader(), ""));
                user.setImmediateLeaderName(userIdNameMap.getOrDefault(user.getImmediateLeader(), ""));
                user.setAccountPassword(null);
                user.setDeptName(userDaptStrMap.get(user.getUserId()));
            });


        }
        listPage.setRecords(records);
        return BaseResult.ofSuccess(listPage);
    }

    public BaseResult<List<DownListVo>> pageDeptFunnel(Long deptId, Long orgId) {
        List<DownListVo> subDepts = sysDeptService.getAllChildrenDepts(deptId, orgId);
        if (ObjectUtil.isNull(deptId)) {
            // 仅当存在无部门用户时才展示“空”桶，与用户列表同口径数据范围
            SysUserReqVo noDeptVo = new SysUserReqVo();
            noDeptVo.setOrgId(orgId);
            if (baseMapper.countUserWithoutDept(noDeptVo) > 0) {
                String nullStr = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
                subDepts.add(0, new DownListVo(0L, nullStr, ""));
            }
        }
        return BaseResult.ofSuccess(subDepts);
    }

    /**
     * 用户列表
     *
     * @param userReqVo 查询条件
     * @return obj
     */
    @Cacheable(cacheNames = "user:getUserList", unless = "#result.data == null || #result.data?.size() == 0")
    public BaseResult<List<SysUserListVo>> getUserList(SysUserReqVo userReqVo) {
        if (Objects.isNull(userReqVo.getOrgId())) {
            userReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        }
        List<SysUserListVo> sysUserVos = userQueryService.selectUserList(userReqVo);
        return BaseResult.ofSuccess(sysUserVos);
    }

    public BaseResult<List<SysUserListVo>> getUserLimitList(SysUserReqVo userReqVo) {
        if (Objects.isNull(userReqVo.getOrgId())) {
            userReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        }
        List<SysUserListVo> sysUserVos = baseMapper.getUserLimitList(userReqVo);
        return BaseResult.ofSuccess(sysUserVos);
    }


    /**
     * 查询用户基本信息
     *
     * @param userId 用户id
     * @return #{@link SysUser}
     */
    @Cacheable(cacheNames = "user:getUserInfoByUserId", unless = "#result == null")
    public SysUser getUserInfoByUserId(Long userId) {
        return baseMapper.selectById(userId);
    }


    /**
     * 批量查询用户组织信息
     *
     * @param userIds 用户id
     * @return #{@link SysUserOrgDetailVo}
     */
    @Cacheable(cacheNames = "user:getUserOrgDetails", unless = "#result?.size() == 0")
    public List<SysUserOrgDetailVo> getUserOrgDetails(Set<Long> userIds, Long orgId) {
        return userOrgMapper.getUserOrgByUserIds(userIds, orgId);
    }


    /**
     * 查询用户详情
     *
     * @param userId 用户id
     * @return {@link SysUserVo}
     */
    public BaseResult<SysUserDetailVo> getUserDetailByUserId(Long userId) {
        SysUser sysUser = baseMapper.selectById(userId);
        if (Objects.isNull(sysUser)) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
        }
        SysUserDetailVo userDetailVo = new SysUserDetailVo();
        SysUserRespVo userInfo = new SysUserRespVo();
        BeanUtils.copyProperties(sysUser, userInfo);
        userInfo.setDept(userDeptMapper.getDeptByUserIds(Sets.newHashSet(userId)));
        userInfo.setPost(userPostMapper.getPostByUserIds(Sets.newHashSet(userId)));
        userInfo.setRole(userRoleService.getRoleByUserIds(Sets.newHashSet(userId)));
        Set<Long> userIds = Sets.newHashSet();
        userIds.add(userInfo.getBranchLeader());
        userIds.add(userInfo.getImmediateLeader());
        Map<Long, String> userIdNameMap = userQueryService.getUserIdNameMapByUserIds(userIds.stream().filter(Objects::nonNull).toList());
        userInfo.setBranchLeaderName(userIdNameMap.getOrDefault(userInfo.getBranchLeader(), ""));
        userInfo.setImmediateLeaderName(userIdNameMap.getOrDefault(userInfo.getImmediateLeader(), ""));
        SysOrganization organization = organizationService.getById(userInfo.getOrgId());
        if (Objects.nonNull(organization)) {
            userInfo.setOrgName(organization.getOrgName());
        }
        userDetailVo.setUser(userInfo);
        SysAccount account = sysAccountService.getById(sysUser.getAccountId());
        if (Objects.nonNull(account)) {
            Set<Long> relatedIds = new HashSet<>();
            if (Objects.nonNull(account.getAccountAvatarId())) {
                relatedIds.add(account.getAccountAvatarId());
            }
            if (Objects.nonNull(account.getElectronicSignature())) {
                relatedIds.add(account.getElectronicSignature());
            }
            List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByRelatedIds(relatedIds);
            Map<Long, BizFileResp> fileIdValuePathMap = fileRespList.stream().collect(Collectors.toMap(BizFileResp::getRelatedId, Function.identity()));
            if (fileIdValuePathMap.containsKey(account.getAccountAvatarId())) {
                account.setAccountAvatarPath(fileIdValuePathMap.get(account.getAccountAvatarId()).getFilePath());
            }
            if (fileIdValuePathMap.containsKey(account.getElectronicSignature())) {
                account.setElectronicSignaturePath(fileIdValuePathMap.get(account.getElectronicSignature()).getFilePath());
            }
            // 附件信息
            List<BizFileRespVo> fileRespVoList = BeanUtil.copyToList(fileRespList, BizFileRespVo.class);
            userDetailVo.setFileResp(fileRespVoList);
            userDetailVo.setAccount(BeanUtil.toBean(account, SysAccountRespVo.class));
        }

        return BaseResult.ofSuccess(userDetailVo);
    }


    /**
     * 通过组织ID和工号查询用户
     *
     * @param orgId      组织ID
     * @param userNoList 工号集合
     * @return 用户对象信息
     */
    @Cacheable(cacheNames = "user:getUserByOrgAndNoList", unless = "#result?.size() == 0")
    public List<SysUser> getUserByOrgAndNoList(Long orgId, List<String> userNoList) {
        return baseMapper.selectUserByOrgAndNoList(orgId, userNoList);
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
        return list(queryWrapper);
    }

    public List<SysUser> getEnabledUserByIds(Collection<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<SysUser>().in(SysUser::getUserId, userIds).eq(SysUser::getUserStatus, false);
        return list(queryWrapper);
    }

    /**
     * 查找当前用户作为直属主管 + 分管领导 + 部门负责人的下级成员id 包含自己 不查询部门的下级部门
     *
     * @param user 用户
     * @return userIds
     */
    @Cacheable(cacheNames = "user:selectLeaderSelfAndSubUserIds", unless = "#result?.size() == 0")
    public Set<Long> selectLeaderSelfAndSubUserIds(SecurityUserInfo user) {
        HashSet<Long> userIdSet = Sets.newHashSet(CommonConstants.SYSTEM_BY);
        userIdSet.addAll(
                baseMapper.selectLeaderSelfAndSubUserIds(user.getUserId(), user.getOrgId(), user.getTenantId()));
        return userIdSet;
    }


    /**
     * 直属主管漏斗：从用户数据中提取去重的直属主管信息
     */
    public List<UserIdName> listImmediateLeader(SysUserReqVo sysUser) {
        // 1. 设置分页参数为查询全部数据
        sysUser.setPageNum(1);
        sysUser.setPageSize(Integer.MAX_VALUE);
        sysUser.setPostIds(null);
        sysUser.setImmediateLeaderList(null);
        sysUser.setRoleIds(null);
        // 2. 调用pageUser方法获取用户数据
        BaseResult<Page<SysUserVo>> userPageResult = pageUser(sysUser);
        Page<SysUserVo> userPage = userPageResult.getData();
        if (userPage == null || CollUtil.isEmpty(userPage.getRecords())) {
            return Collections.emptyList();
        }

        List<SysUserVo> records = userPage.getRecords();
        Set<Long> immediateLeaderIds = records.stream().map(SysUserVo::getImmediateLeader).filter(Objects::nonNull).collect(Collectors.toSet());
        if (CollUtil.isEmpty(immediateLeaderIds)) {
            return Collections.emptyList();
        }
        List<SysUser> sysUsers = listByIds(immediateLeaderIds);
        List<UserIdName> userIdNames = new ArrayList<>();
        sysUsers.forEach(i -> {
            UserIdName userIdName = new UserIdName();
            userIdName.setUserId(i.getUserId());
            userIdName.setRealName(i.getRealName());
            userIdNames.add(userIdName);
        });
        return userIdNames;
    }

    public BaseResult<Page<SysUserVo>> listSubordinate(SysUserReqVo reqVo) {
        Integer pageNum = reqVo.getPageNum();
        Integer pageSize = reqVo.getPageSize();
        Page<SysUserVo> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        List<Long> excludeUserIdList = CollUtil.toList(currentUser.getUserId());
        if (Objects.nonNull(currentUser.getOriginalUser())) {
            reqVo.setOrgId(currentUser.getOriginalUser().getOrgId());
            excludeUserIdList.add(currentUser.getOriginalUser().getUserId());
        }
        reqVo.setExcludeUserIdList(excludeUserIdList);
        log.info("listSubordinate orgId = {} excludeUserIds = {}", reqVo.getOrgId(), reqVo.getExcludeUserIdList());
        return getSysUserList(reqVo, page, true);
    }

    @Cacheable(cacheNames = "user:getPrintData", unless = "#result == null")
    @Override
    public Object getPrintData(PrintModel model) {
        SysUserDetailVo data = getUserDetailByUserId(model.getPrintUserId()).getData();
        if (data == null) {
            return null;
        }
        SysUserRespVo user = data.getUser();
        Long userId = user.getUserId();
        Map<Long, String> electronicSignatureMap = batchGetElectronicSignatureByUserIds(Lists.newArrayList(userId));
        user.setElectronicSignaturePath(electronicSignatureMap.getOrDefault(userId, StringUtils.EMPTY));
        return user;
    }


    /**
     * 获取当前组织部门对应的关系
     *
     * @param orgId 组织id
     * @return 当前组织部门对应的关系
     */
    @Cacheable(cacheNames = "user:selectUserAndDept", unless = "#result?.size() == 0")
    public List<SysUserDept> selectUserAndDept(Long orgId) {
        return baseMapper.selectUserAndDept(orgId);
    }

    public List<SysUser> listByRoleIds(List<Long> roleIds) {
        if (CollUtil.isEmpty(roleIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.listByRoleIds(roleIds);
    }


    /**
     * 为用户独立授权菜单
     *
     * @param userId  用户ID
     * @param menuIds 菜单ID列表
     * @return 返回设置结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"user"}, allEntries = true)
    public BaseResult<Object> authMenu(Long userId, List<Long> menuIds) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        // 为空代表需要清空所有自定义菜单
        if (CollUtil.isEmpty(menuIds)) {
            sysUserMenuService.deleteByUsersIdAndOrgId(Lists.newArrayList(userId), Lists.newArrayList(orgId));
        }
        // 1、 查询被授权用户当前组织下所有角色拥有的menuIds
        List<Long> allRoleMenuIds = sysRoleMenuService.getUserAllRoleMenuIds(userId, orgId);
        // 2、 查重
        Collection<Long> unionMenuIds = CollUtil.intersection(menuIds, allRoleMenuIds);
        // 3、去重
        Collection<Long> subtractMenuIds = CollUtil.subtract(menuIds, unionMenuIds);
        // 4、保存
        if (CollUtil.size(subtractMenuIds) > 0) {
            sysUserMenuService.saveUserMenu(userId, subtractMenuIds);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 根据用户ID获取该用户所拥有的菜单权限
     *
     * @param userId 用户ID
     * @return 返回获取到的菜单权限列表
     */
    @Cacheable(cacheNames = "user:getAllAuthMenuByUserId", unless = "#result.data == null")
    public BaseResult<SysAuthRoleMenuPermissionVo> getAllAuthMenuByUserId(Long userId) {
        List<SysAuthMenuVo> allMenuMenus = Lists.newArrayList();
        Long orgId = SecurityUtil.getUser().getOrgId();
        // 1、 查询被授权用户当前组织下所有角色拥有的menuIds
        List<Long> allRoleMenuIds = sysRoleMenuService.getUserAllRoleMenuIds(userId, orgId);
        allRoleMenuIds.forEach(menuId -> allMenuMenus.add(new SysAuthMenuVo(menuId, 0)));
        // 2、 查询自定义授权菜单id
        List<Long> userMenuIds = sysUserMenuService.getMenuByUserId(userId);
        userMenuIds.forEach(menuId -> allMenuMenus.add(new SysAuthMenuVo(menuId, 1)));
        // 3、组装数据
        SysAuthRoleMenuPermissionVo roleMenuPermissionVo = new SysAuthRoleMenuPermissionVo();
        roleMenuPermissionVo.setUserId(userId);
        Map<Long, String> nameMap = userQueryService.getUserIdNameMapByUserIds(Lists.newArrayList(userId));
        roleMenuPermissionVo.setRealName(nameMap.getOrDefault(userId, StringUtils.EMPTY));
        roleMenuPermissionVo.setMenus(allMenuMenus);
        List<SysRoleDataPermission> roleDataPermissions = sysRoleDataPermissionService.getRolePermissionByUserId(userId, orgId);
        roleMenuPermissionVo.setRoleDataPermissions(roleDataPermissions);
        return BaseResult.ofSuccess(roleMenuPermissionVo);
    }

    /**
     * 登录后获取用户用户接口，仅限于登录后前端后去当前登录用户信息，其他时候勿用
     *
     * @return SecurityUserInfo 对象信息
     */
    public BaseResult<CurrUserInfoRespVo> getUser() {
        CurrUserInfoRespVo userInfoResp = new CurrUserInfoRespVo();
        SecurityUserInfo securityUserInfo = SecurityUtil.getUser();
        BeanUtils.copyProperties(securityUserInfo, userInfoResp);
        buildUserOtherInfo(securityUserInfo, userInfoResp);
        if (Objects.isNull(securityUserInfo.getOriginalUser())) {
            OriginalUserInfoRespVo originalUserInfo = new OriginalUserInfoRespVo();
            BeanUtils.copyProperties(securityUserInfo, originalUserInfo);
            userInfoResp.setOriginalUser(originalUserInfo);
        } else {
            SecurityUserInfo originalUser = securityUserInfo.getOriginalUser();
            OriginalUserInfoRespVo originalUserInfo = new OriginalUserInfoRespVo();
            BeanUtils.copyProperties(originalUser, originalUserInfo);
            userInfoResp.setOriginalUser(originalUserInfo);
        }
        getByParamKeyInfo(List.of(SysParamKeyEnum.DECIMAL_DIGIT.getParamKey(),
                SysParamKeyEnum.DECIMAL_RULE_TYPE.getParamKey(),
                SysParamKeyEnum.ZERO_SWITCH.getParamKey()), userInfoResp, securityUserInfo);
        buildOrgBaseCurrencyInfo(userInfoResp, securityUserInfo);
        return BaseResult.ofSuccess(userInfoResp);
    }

    /**
     * 组织本位币随当前用户信息下发（GGXM-2285）：前端全局展示标签用，与 decimalConfig 同生命周期。
     * 复用 getByParamKeyList（参数行缺失时取 sys_param_item 默认值 CNY 兜底）；币别 id 与中文名一次联查币别资料。
     * 注意与 getByParamKeyInfo 区分：本位币为字符串值，不可并入其按位序索引 + Integer.valueOf 的组装逻辑。
     */
    private void buildOrgBaseCurrencyInfo(CurrUserInfoRespVo userInfoResp, SecurityUserInfo securityUserInfo) {
        Map<String, SysParamSetting> settingMap = getByParamKeyList(
                List.of(SysParamKeyEnum.ORG_BASE_CURRENCY.getParamKey()), securityUserInfo);
        SysParamSetting baseCurrencySetting = settingMap.get(SysParamKeyEnum.ORG_BASE_CURRENCY.getParamKey());
        if (Objects.isNull(baseCurrencySetting) || CharSequenceUtil.isBlank(baseCurrencySetting.getParamValue())) {
            return;
        }
        userInfoResp.setCurrentCurrency(baseCurrencySetting.getParamValue());
        // 币别资料缺失时 id 与中文名均保持为空，与既有 currencyName 口径一致
        MBaseData currencyData = userSysParamSettingMapper.selectCurrencyData(baseCurrencySetting.getParamValue());
        if (Objects.nonNull(currencyData)) {
            userInfoResp.setCurrentCurrencyId(currencyData.getBaseDataId());
            userInfoResp.setCurrencyName(currencyData.getCnName());
        }
    }

    public SysDecimalRespVo getByParamKeyInfo(List<String> paramKeyList,
                                              CurrUserInfoRespVo userInfoResp,
                                              SecurityUserInfo securityUserInfo) {
        Map<String, SysParamSetting> settingMap = getByParamKeyList(paramKeyList, securityUserInfo);
        SysDecimalRespVo respVo = userInfoResp.getDecimalConfig();
        if (MapUtils.isEmpty(settingMap)) {
            return respVo;
        }
        respVo.setDecimalDigit(Integer.valueOf(settingMap.get(paramKeyList.get(NumberConstants.ZERO)).getParamValue()));
        respVo.setDecimalRuleType(Integer.valueOf(settingMap.get(paramKeyList.get(NumberConstants.ONE)).getParamValue()));
        respVo.setZeroSwitch(Boolean.valueOf(settingMap.get(paramKeyList.get(NumberConstants.TWO)).getParamValue()));
        return respVo;
    }


    /**
     * 通过paramKey查询(配置)数据
     *
     * @param paramKeyList
     * @return 实例对象
     */
    public Map<String, SysParamSetting> getByParamKeyList(List<String> paramKeyList,
                                                          SecurityUserInfo securityUserInfo) {
        Map<String, SysParamSetting> settingMap = new HashMap<>(paramKeyList.size());
        List<SysParamSetting> sysParamSettings = userSysParamSettingMapper.getByParamKeyList(paramKeyList,
                securityUserInfo.getOrgId(), securityUserInfo.getTenantId());
        if (CollUtil.isNotEmpty(sysParamSettings)) {
            settingMap = sysParamSettings.stream().collect(
                    Collectors.toMap(SysParamSetting::getParamKey, Function.identity()));
        }
        return settingMap;
    }

    private static void buildUserOtherInfo(SecurityUserInfo securityUserInfo, CurrUserInfoRespVo userInfoResp) {
        //复制是否租户管理员
        userInfoResp.setTenantAdmin(securityUserInfo.getIsTenantAdmin());
        // 部门信息
        userInfoResp.setDeptList(securityUserInfo.getDeptList());
        // 岗位信息
        userInfoResp.setPostList(securityUserInfo.getPostList());
        // 角色信息
        userInfoResp.setRoleList(securityUserInfo.getRoleList());
        // 菜单信息
        userInfoResp.setMenuList(securityUserInfo.getMenuList());
        // 组织信息
        userInfoResp.setOrgList(securityUserInfo.getOrgList());
    }

    @CacheEvict(cacheNames = {"user"}, allEntries = true)
    public BaseResult<Object> updateMobileTerminal(SysMobileUserUpsertVo userUpsertVo) {
        SysUser sysUser = super.getById(userUpsertVo.getUserId());
        if (Objects.isNull(sysUser)) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
        }
        BeanUtil.copyProperties(userUpsertVo, sysUser);
        sysUserMapper.updateById(sysUser);
        String key = SecCacheKey.REFRESH_AUTH + sysUser.getUserId();
        Object isRefresh = RedisUtil.strGet(key);
        if (Objects.isNull(isRefresh) || !Objects.equals(isRefresh, NumberConstants.ONE)) {
            RedisUtil.strSet(key, NumberConstants.ONE, 1800L);
            // 通知刷新权限
            UserMessagePushUtil.userRefreshPushMessage(CollUtil.newArrayList(sysUser.getUserId()),
                    sysUser.getOrgId(), sysUser.getTenantId());
        }
        return BaseResult.ofSuccess(sysUser);
    }

    /**
     * app获取个人资料
     *
     * @return 个人资料
     */
    public BaseResult<SysMobilePersonalDataRespVo> getMobilePersonalData() {
        SecurityUserInfo securityUserInfo = SecurityUtil.getUser();
        SysMobilePersonalDataRespVo personalDataRespVo = new SysMobilePersonalDataRespVo();
        BeanUtils.copyProperties(securityUserInfo, personalDataRespVo);
        return BaseResult.ofSuccess(personalDataRespVo);
    }


    /**
     * app端根据部门获取员工信息
     *
     * @param reqVo 请求参数
     * @return 员工信息
     */
    public BaseResult<Page<SysAppEmailUserRespVo>> listAppUserByDept(SysAppDeptReqVo reqVo) {
        Page<SysAppEmailUserRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<SysAppEmailUserRespVo> iPage = baseMapper.listAppUserByDept(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 销售询价单接收人下拉列表
     *
     * @param sysUser 查询参数
     * @return 用户列表
     */
    public BaseResult<Page<SysUserListVo>> listInquiryReceiver(SysUserReqVo sysUser) {
        SecurityUserInfo user = SecurityUtil.getUser();
        sysUser.setOrgId(user.getOrgId());
        Page<SysUserListVo> page = new Page<>(sysUser.getPageNum(), sysUser.getPageSize());
        Page<SysUserListVo> iPage = baseMapper.listInquiryReceiver(page, sysUser);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 会议管理模块查看参会人员信息接口
     *
     * @param page    分页模型
     * @param userIds 用户id
     * @return 人员信息列表
     */
    public Page<CoConferenceUserInfoRespVo> listByParticipantsMeetingUserIds(Page<CoConferenceUserInfoRespVo> page,
                                                                             List<Long> userIds) {
        return baseMapper.listByParticipantsMeetingUserIds(page, userIds, SecurityUtil.getUser().getOrgId());
    }

    /**
     * 刷新用户信息
     *
     * @param userIds 用户id
     */
    public void refreshUserInfo(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        List<SysUser> users = sysUserMapper.getUserByIds(userIds);

        if (CollUtil.isNotEmpty(users)) {
            Map<String, Object> refreshMap = new HashMap<>();
            for (SysUser u : users) {
                String key = SecCacheKey.REFRESH_AUTH + userInfo.getUserId();
                Object isRefresh = RedisUtil.strGet(key);
                if (Objects.nonNull(isRefresh) && (Objects.equals(isRefresh, NumberConstants.ONE)
                        || Objects.equals(u.getOrgId(), userInfo.getOrgId()))) {
                    continue;
                }
                refreshMap.put(key, NumberConstants.ONE);
            }
            RedisUtil.batchSetWithExpire(refreshMap, 1800L);
        }
    }

    /**
     * 根据用户id查询用户id及姓名对象集合
     *
     * @param userSet 用户id
     * @return 用户id及姓名对象集合
     */
    public Set<UserIdName> listIdNameByUserIds(Set<Long> userSet) {
        return baseMapper.listIdNameByUserIds(userSet);
    }

    /**
     * 批量修改数据校验
     *
     * @param reqVo 请求参数
     * @return 是否是否有误
     */
    private BaseResult<Object> checkBatchParams(SysUserBatchUpdateVo reqVo) {
        Long orgId = reqVo.getOrgId();
        List<Long> userIds = reqVo.getUserIds();
        // 判断数据是否符合要求
        if (CollUtil.isEmpty(userIds)) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_SELECT);
        }
        // 判断数据是否符合要求
        List<Long> deptIds = reqVo.getDeptIds();
        List<Long> roleIds = reqVo.getRoleIds();
        List<Long> postIds = reqVo.getPostIds();
        if (CollUtil.isEmpty(deptIds) && CollUtil.isEmpty(roleIds)
                && Objects.isNull(reqVo.getBranchLeader()) && Objects.isNull(reqVo.getImmediateLeader())
                && Objects.isNull(postIds)) {
            return BaseResult.ofSuccess();
        }
        // 用户校验
        BaseResult<Object> result = checkUserIds(orgId, reqVo.getUserIds());
        if (Objects.nonNull(result)) {
            return result;
        }

        // 部门信息存在 岗位信息必须存在
        boolean deptEmpty = CollUtil.isEmpty(deptIds) && CollUtil.isNotEmpty(postIds);
        boolean deptNotEmpty = CollUtil.isNotEmpty(deptIds) && CollUtil.isEmpty(postIds);
        if (deptEmpty || deptNotEmpty) {
            return BaseResult.ofFail(UserErrorCode.USER_DEPT_POST_SIZE_ERROR);
        }

        // 部门校验
        result = sysDeptService.checkDeptIds(orgId, deptIds);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 岗位校验
        result = sysPostService.checkPostIds(orgId, postIds);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 角色校验
        result = sysRoleService.checkRoleIds(orgId, roleIds, reqVo.getUserIds());
        if (Objects.nonNull(result)) {
            return result;
        }

        // 直属主管/分属主管校验
        List<Long> leaderIds = Lists.newArrayList(reqVo.getBranchLeader(), reqVo.getImmediateLeader()).stream()
                .filter(Objects::nonNull)
                .filter(id -> !Objects.equals(NumberConstants.LONG_ZERO, id))
                .collect(Collectors.toSet()).stream().toList();
        if (CollUtil.isNotEmpty(leaderIds)) {
            // 用户不能自己是自己的上级
            if (userIds.stream().anyMatch(leaderIds::contains)) {
                return BaseResult.ofFail(UserErrorCode.USER_NOT_YOUR_OWN_SUPERIOR);
            }

            // 用户的下级不能设置为自己的上级
            Set<Long> subordinateIds = baseMapper.selectUsersSubordinate(userIds, orgId);
            if (subordinateIds.stream().anyMatch(leaderIds::contains)) {
                return BaseResult.ofFail(UserErrorCode.USER_NOT_SUBORDINATES_YOUR_SUPERIORS);
            }

            // 判断直属主管/分属主管是否存在
            List<SysUser> sysUsers = listByIds(leaderIds);
            if (sysUsers.size() != leaderIds.size()) {
                if (Objects.nonNull(reqVo.getBranchLeader())
                        && sysUsers.stream().noneMatch(us -> Objects.equals(us.getUserId(), reqVo.getBranchLeader()))) {
                    return BaseResult.ofFail(UserErrorCode.USER_BRANCH_LEADER_NOT_EXIST);
                }
                return BaseResult.ofFail(UserErrorCode.USER_IMMEDIATE_LEADER_NOT_EXIST);
            }
        }
        return null;
    }

    private BaseResult<Object> checkUserIds(Long orgId, List<Long> userIds) {
        if (ObjectUtil.isNull(orgId) || CollUtil.isEmpty(userIds)) {
            return null;
        }

        // 数据校验
        List<SysUser> users = listByIds(userIds).stream()
                .filter(user -> ObjectUtil.equals(user.getOrgId(), orgId)).toList();
        if (CollUtil.isEmpty(users) || users.size() != userIds.size()) {
            return BaseResult.ofFail(UserErrorCode.HAVE_USER_NOT_EXIST);
        }
        return null;
    }


    /**
     * 更新用户电子签章
     *
     * @param userId 用户ID
     * @param fileId 电子签章文件ID
     */
    @CacheEvict(cacheNames = {"user"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> updateElectronicSignature(Long userId, Long fileId) {
        Long accountId = userSignatureService.requireSelfAccount();
        if (!Objects.equals(userId, SecurityUtil.getSimpleUser().getUserId())) {
            throw new ServiceException(FileErrorCode.SIGNATURE_SELF_ONLY);
        }
        if (sysFileService.getFileByFileId(fileId) == null) {
            throw new ServiceException(FileErrorCode.FILE_NOT_EXIST);
        }
        log.info("updateElectronicSignature operator={} accountId={} fileId={}", userId, accountId, fileId);
        SysUser sysUser = super.getById(userId);
        if (Objects.isNull(sysUser)) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
        }
        SysAccount sysAccount = sysAccountService.getAccountByUserId(userId);
        if (Objects.isNull(sysAccount)) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
        }
        userSignatureService.requireOwnAccount(sysAccount.getAccountId());
        // 签章处理
        BizFileReq fileReq = new BizFileReq()
                .withObjType(FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE.getObjType())
                .withObjId(sysAccount.getAccountId());
        if (Objects.nonNull(sysAccount.getElectronicSignature())) {
            fileReq.withDeleteRelatedIdList(CollUtil.toList(sysAccount.getElectronicSignature()));
        }
        if (Objects.nonNull(fileId)) {
            fileReq.withAddFileIdList(CollUtil.toList(fileId));
        }
        userSignatureService.saveAccountFiles(sysAccount, List.of(fileReq));
        return BaseResult.ofSuccess();
    }


    /**
     * 根据用户ID获取用户的电子签名文件路径。
     *
     * @param userId 用户的ID，用于查询用户信息。
     * @return 如果用户存在且设置了电子签名，返回电子签名文件的路径；否则返回null。
     */
    public String getElectronicSignature(Long userId) {
        SysAccount account = sysAccountService.getAccountByUserId(userId);
        if (Objects.nonNull(account) && Objects.nonNull(account.getElectronicSignature())) {
            SysFileRelated related = fileRelatedSearchService.getFileRelatedById(account.getElectronicSignature());
            if (Objects.nonNull(related)) {
                return related.getFilePath();
            }
        }
        return null;
    }


    /**
     * 校验密码是否正确
     *
     * @param userId   用户ID
     * @param password 输入密码
     */
    public BaseResult<Boolean> validPwd(Long userId, String password) {
        SysAccount sysUser = sysAccountService.getAccountByUserId(userId);
        if (sysUser == null) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
        }
        // 校验密码是否正确
        if (!passwordEncoder.matches(sysUser.getAccountPassword(), passwordEncoder.encode(password))) {
            return BaseResult.ofFail(AuthErrorCode.PWD_ERROR);
        }
        return BaseResult.ofSuccess(true);
    }


    /**
     * 校验账号密码是否正确
     *
     * @param username 用户账号
     * @param password 输入密码
     */
    public BaseResult<Object> validUserAndPwd(String username, String password) {
        SysAccount account = sysAccountService.getByUserNameNoTenant(username, AccountSourceEnum.REGISTER.getValue());
        if (Objects.isNull(account)) {
            return BaseResult.ofFail(AuthErrorCode.USER_NOT_EXIST);
        }
        // 校验密码是否正确
        if (!passwordEncoder.matches(account.getAccountPassword(), passwordEncoder.encode(password))) {
            return BaseResult.ofFail(AuthErrorCode.PWD_ERROR);
        }
        return BaseResult.ofSuccess(account);
    }

    /**
     * 修改用户状态；禁用只处理本次从启用变为禁用的用户，保留已禁用用户的离职日期。
     *
     * @param userIds 用户ID
     * @param status  状态
     * @param actionTime 本次操作统一时间
     * @return 实际变更用户ID；启用沿用原有处理范围
     */
    @Transactional(rollbackFor = Exception.class)
    public Set<Long> updateUserStatus(Set<Long> userIds, Integer status, Date actionTime) {
        if (CollUtil.isEmpty(userIds)) {
            return Set.of();
        }
        if (EnableDisableEnum.DISABLE.getValue() == status) {
            SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
            Set<Long> changedUserIds = new HashSet<>(baseMapper.selectEnabledUsersForDisable(simpleUser.getOrgId(), userIds));
            if (changedUserIds.isEmpty()) {
                return changedUserIds;
            }
            // 按旧状态批量更新；并发禁用或删除导致数量不符时整批回滚，不能发布失真的变更事件。
            if (baseMapper.disableEnabledUsers(simpleUser.getOrgId(), changedUserIds, actionTime) != changedUserIds.size()) {
                throw new ServiceException(CommonErrorCode.E90106);
            }
            applicationEventPublisher.publishEvent(new UserDisabledEvent(this, changedUserIds));
            return changedUserIds;
        }
        LambdaUpdateWrapper<SysUser> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.set(SysUser::getUserStatus, status);
        updateWrapper.set(SysUser::getDimissionDate, null);
        updateWrapper.in(SysUser::getUserId, userIds);
        super.update(updateWrapper);
        return userIds;
    }


    /**
     * 批量获取用户的电子签名
     *
     * @return 如果用户存在且设置了电子签名，返回电子签名文件的路径；否则返回null。
     */
    public Map<Integer, String> batchGetElectronicSignature(List<SysPrintSignatureSetUp> signatureSetUps) {
        Map<Integer, String> map = new HashMap<>();
        List<Long> userIds = signatureSetUps.stream().map(SysPrintSignatureSetUp::getSignatureUserId).toList();
        if (CollUtil.isEmpty(userIds)) {
            return map;
        }
        List<SysUserElectronicSignVo> userElectronicSignVos = getElectronicSignVos(userIds);
        if (CollUtil.isNotEmpty(userElectronicSignVos)) {
            for (SysPrintSignatureSetUp signatureSetUp : signatureSetUps) {
                for (SysUserElectronicSignVo electronicSignVo : userElectronicSignVos) {
                    if (Objects.equals(electronicSignVo.getUserId(), signatureSetUp.getSignatureUserId())) {
                        map.put(signatureSetUp.getSignatureType(), electronicSignVo.getElectronicSignaturePath());
                    }
                }
            }
        }
        return map;
    }

    @NotNull
    public List<SysUserElectronicSignVo> getElectronicSignVos(List<Long> userIds) {
        List<SysUserElectronicSignVo> userElectronicSignVos = baseMapper.getElectronicSignByUserIds(userIds);
        Map<Long, SysFileRelated> electronicSignatureMap = fileRelatedSearchService.getFileRelatedIdMap(userElectronicSignVos
                .stream().map(SysUserElectronicSignVo::getElectronicSignature).toList());
        if (CollUtil.isNotEmpty(electronicSignatureMap)) {
            for (SysUserElectronicSignVo userElectronicSignVo : userElectronicSignVos) {
                SysFileRelated sysFileRelated = electronicSignatureMap.get(userElectronicSignVo.getElectronicSignature());
                if (Objects.nonNull(sysFileRelated)) {
                    userElectronicSignVo.setElectronicSignaturePath(sysFileRelated.getFilePath());
                }
            }
        }
        return userElectronicSignVos;
    }


    /**
     * 批量获取用户的电子签名
     *
     * @return 如果用户存在且设置了电子签名，返回电子签名文件的路径；否则返回null。
     */
    public Map<Long, String> batchGetElectronicSignatureByUserIds(List<Long> userIds) {
        List<SysUserElectronicSignVo> userElectronicSignVos = getElectronicSignVos(userIds);
        return userElectronicSignVos.stream()
                .filter(userElectronicSignVo -> StringUtils.isNotEmpty(userElectronicSignVo.getElectronicSignaturePath()))
                .collect(Collectors.toMap(SysUserElectronicSignVo::getUserId,
                        SysUserElectronicSignVo::getElectronicSignaturePath));
    }


    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<SysUser> manages = this.list(new LambdaQueryWrapper<SysUser>()
                .in(SysUser::getUserId, ids));
        for (SysUser info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getUserCode());
            model.setObjId(info.getUserId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 文件附件Vo对象转换为统一文件操作对象
     */
    public List<BizFileReq> convertBizFile(List<BizFileReqVo> files) {
        if (CollUtil.isNotEmpty(files)) {
            return files.stream().map(reqVo -> {
                BizFileReq bizFileReq = new BizFileReq();
                // true 表示进行深度复制
                BeanUtil.copyProperties(reqVo, bizFileReq, true);
                return bizFileReq;
            }).toList();
        }
        return new ArrayList<>();
    }

    /**
     * 获取启用的用户
     *
     * @param userIds 用户id集合
     * @return 用户集合
     */
    public List<SysUser> getEnableUserByUserIds(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return new ArrayList<>();
        }
        return baseMapper.getEnableUserByUserIds(userIds);
    }

    public SysUserVo getByKeyword(String keyword, Long orgId) {
        SysUserVo byKeyword = baseMapper.getByKeyword(keyword, orgId);
        if (Objects.isNull(byKeyword)) {
            return null;
        }
        return byKeyword;
    }

    /**
     * 获取当前时间范围内启用的用户
     *
     * @param userIds   用户id
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 启用的用户集合
     */
    public List<SysUser> getEnableWithinTheCurrentTime(List<Long> userIds, Date startTime, Date endTime) {
        if (CollUtil.isEmpty(userIds)) {
            return new ArrayList<>();
        }
        return baseMapper.getEnableWithinTheCurrentTime(userIds, startTime, endTime);
    }

    /**
     * 修改租户用户密码（管理员重置）：同时销毁这些账号的全部 AI Agent 令牌
     *
     * @param restorePwdVo 修改密码vo
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> resetUserPwd(SysTenantResetPwdVo restorePwdVo) {
        String password = passwordEncoder.encode(restorePwdVo.getPassword());
        int restored = baseMapper.resetUserPwd(restorePwdVo.getUserIds(), password);
        if (CollUtil.isNotEmpty(restorePwdVo.getUserIds())) {
            List<Long> accountIds = baseMapper.listAccountIdsByUserIds(restorePwdVo.getUserIds());
            applicationEventPublisher.publishEvent(new AccountPasswordChangedEvent(this, accountIds));
        }
        return BaseResult.ofSuccess(restored);
    }

    public List<PostFunnelVo> selectPostFunnel(SysUserReqVo sysUser) {
        // 1. 设置分页参数为查询全部数据
        sysUser.setPageNum(1);
        sysUser.setPageSize(Integer.MAX_VALUE);
        sysUser.setPostIds(null);
        sysUser.setBranchLeaderList(null);
        sysUser.setRoleIds(null);
        // 2. 调用pageUser方法获取用户数据
        BaseResult<Page<SysUserVo>> userPageResult = pageUser(sysUser);
        Page<SysUserVo> userPage = userPageResult.getData();
        if (userPage == null || CollUtil.isEmpty(userPage.getRecords())) {
            return Collections.emptyList();
        }

        // 3. 提取并拆分岗位信息（处理逗号分隔的多个岗位）
        List<Long> postIds = new ArrayList<>();
        for (SysUserVo userVo : userPage.getRecords()) {
            if (StringUtils.isBlank(userVo.getPostId())) {
                continue;
            }

            // 拆分ID和名称为数组（确保拆分后长度一致）
            String[] postIdArray = userVo.getPostId().split(",");
            // 遍历拆分后的单个岗位，添加到集合（自动去重）
            for (String s : postIdArray) {
                String postId = s.trim();
                if (StringUtils.isNotBlank(postId)) {
                    postIds.add(Long.valueOf(postId));
                }
            }
        }
        if (CollUtil.isNotEmpty(postIds)) {
            List<SysPost> posts = sysPostService.getAllPostByIds(postIds);
            List<PostFunnelVo> postFunnelVos = new ArrayList<>();
            posts.forEach(i -> {
                PostFunnelVo postFunnelVo = new PostFunnelVo();
                BeanUtils.copyProperties(i, postFunnelVo);
                postFunnelVos.add(postFunnelVo);
            });
            return postFunnelVos;
        }
        return new ArrayList<>();
    }

    /**
     * 角色漏斗：从用户数据中提取去重的单个角色信息
     */
    public List<RoleFunnelVo> selectRoleFunnel(SysUserReqVo sysUser) {
        // 1. 设置分页参数为查询全部数据
        sysUser.setPageNum(1);
        sysUser.setPageSize(Integer.MAX_VALUE);
        sysUser.setPostIds(null);
        sysUser.setBranchLeaderList(null);
        sysUser.setRoleIds(null);
        // 2. 调用pageUser方法获取用户数据
        BaseResult<Page<SysUserVo>> userPageResult = pageUser(sysUser);
        Page<SysUserVo> userPage = userPageResult.getData();
        if (userPage == null || CollUtil.isEmpty(userPage.getRecords())) {
            return Collections.emptyList();
        }

        // 3. 提取并拆分角色信息（处理逗号分隔的多个角色）
        List<Long> roleIds = new ArrayList<>();
        for (SysUserVo userVo : userPage.getRecords()) {
            if (StringUtils.isBlank(userVo.getRoleId())) {
                continue;
            }

            String[] roleIdArray = userVo.getRoleId().split(",");

            for (String s : roleIdArray) {
                String roleId = s.trim();
                if (StringUtils.isNotBlank(roleId)) {
                    roleIds.add(Long.valueOf(roleId));
                }
            }
        }

        if (CollUtil.isNotEmpty(roleIds)) {
            List<SysRole> roles = sysRoleService.getAllRoleByIds(roleIds);

            List<RoleFunnelVo> roleFunnelVos = new ArrayList<>();
            roles.forEach(i -> {
                RoleFunnelVo roleFunnelVo = new RoleFunnelVo();
                BeanUtils.copyProperties(i, roleFunnelVo);
                roleFunnelVos.add(roleFunnelVo);
            });
            return roleFunnelVos;
        }
        return new ArrayList<>();
    }

    public List<UserIdName> listBranchLeader(SysUserReqVo sysUser) {
        // 1. 设置分页参数为查询全部数据
        sysUser.setPageNum(1);
        sysUser.setPageSize(Integer.MAX_VALUE);
        sysUser.setPostIds(null);
        sysUser.setBranchLeaderList(null);
        sysUser.setRoleIds(null);
        // 2. 调用pageUser方法获取用户数据
        BaseResult<Page<SysUserVo>> userPageResult = pageUser(sysUser);
        Page<SysUserVo> userPage = userPageResult.getData();
        if (userPage == null || CollUtil.isEmpty(userPage.getRecords())) {
            return Collections.emptyList();
        }

        List<SysUserVo> records = userPage.getRecords();
        Set<Long> branchLeaderIds = records.stream().map(SysUserVo::getBranchLeader).filter(Objects::nonNull).collect(Collectors.toSet());
        if (CollUtil.isEmpty(branchLeaderIds)) {
            return Collections.emptyList();
        }
        List<SysUser> sysUsers = listByIds(branchLeaderIds);
        List<UserIdName> userIdNames = new ArrayList<>();
        sysUsers.forEach(i -> {
            UserIdName userIdName = new UserIdName();
            userIdName.setUserId(i.getUserId());
            userIdName.setRealName(i.getRealName());
            userIdNames.add(userIdName);
        });
        return userIdNames;
    }

    public void dealHasContainsEmpty(SysUserReqVo reqVo) {
        List<Long> roleIds = reqVo.getRoleIds();
        if (CollUtil.isNotEmpty(roleIds)) {
            if (roleIds.contains(NumberConstants.LONG_ZERO)) {
                roleIds.remove(NumberConstants.LONG_ZERO);
                reqVo.setRoleIdsContainsEmpty(true);
            }
        }

        List<Long> immediateLeaderList = reqVo.getImmediateLeaderList();
        if (CollUtil.isNotEmpty(immediateLeaderList)) {
            if (immediateLeaderList.contains(NumberConstants.LONG_ZERO)) {
                immediateLeaderList.remove(NumberConstants.LONG_ZERO);
                reqVo.setImmediateLeaderContainsEmpty(true);
            }
        }

        List<Long> branchLeaderList = reqVo.getBranchLeaderList();
        if (CollUtil.isNotEmpty(branchLeaderList)) {
            if (branchLeaderList.contains(NumberConstants.LONG_ZERO)) {
                branchLeaderList.remove(NumberConstants.LONG_ZERO);
                reqVo.setBranchLeaderContainsEmpty(true);
            }
        }

        List<Long> postIds = reqVo.getPostIds();
        if (CollUtil.isNotEmpty(postIds)) {
            if (postIds.contains(NumberConstants.LONG_ZERO)) {
                postIds.remove(NumberConstants.LONG_ZERO);
                reqVo.setPostIdsContainsEmpty(true);
            }
        }
    }

    public List<DownListVo> selectUserDownByOrgId(Long orgId) {
        return baseMapper.selectUserDownByOrgId(orgId);
    }

    /**
     * 生成用户
     *
     * @param sysRegisterVo   注册信息
     * @param account         账号
     * @param orgId           组织id
     * @param tenantId        租户id
     * @param currentUserId   当前用户
     * @param currentRealName 当前用户
     * @return {@link SysUser }
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<SysUser> createUser(SysRegisterVo sysRegisterVo, SysAccount account, Long orgId, Long tenantId, Long currentUserId, String currentRealName) {
        if (validTenantThresholdsByTenantId(tenantId)) {
            return BaseResult.ofFail(UserErrorCode.USER_NUMBER_REACH_CEILING);
        }
        verifyUserUniqueByOrgId(sysRegisterVo.getUserNo(), orgId);
        if (Objects.isNull(account)) {
            return BaseResult.ofFail(UserErrorCode.ACCOUNT_NOT_EXIST);
        }
        Long accountId = account.getAccountId();
        // 用户相关信息
        SysUser sysUser = new SysUser();
        // 编码生成 JH-公司名称首字母+时间-用户代码
        String userCode = generateUserCode(tenantId);
        sysUser.setUserId(IdWorker.getId());
        sysUser.setPhoneNumber(sysRegisterVo.getPhone());
        sysUser.setUserEmail(sysRegisterVo.getEmail());
        sysUser.setUserCode(userCode);
        sysUser.setUserNo(sysRegisterVo.getUserNo());
        sysUser.setRealName(sysRegisterVo.getName());
        sysUser.setUserEnName(sysRegisterVo.getUserEnName());
        sysUser.setHireDate(sysRegisterVo.getHireDate());
        sysUser.setCreateBy(currentUserId);
        sysUser.setCreateName(currentRealName);
        sysUser.setCreateTime(new Date());
        sysUser.setUpdateTime(new Date());
        sysUser.setUpdateBy(currentUserId);
        sysUser.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        sysUser.setUserStatus(EnableDisableEnum.ENABLE.getValue());
        sysUser.setOrgId(orgId);
        sysUser.setTenantId(tenantId);
        sysUser.setIsDefaultOrg(true);
        sysUser.setImmediateLeader(sysRegisterVo.getImmediateLeader());
        sysUser.setAccountId(accountId);
        applicationEventPublisher.publishEvent(UserAttendanceRefreshEvent.beforeWrite(tenantId, orgId));
        baseMapper.batchInsert(Lists.newArrayList(sysUser));
        // 创建用户虚拟邮箱账号
        outboxService.sendMessage(sysUser, MailMessage.initUserVirtualMailAccount());
        // 发布用户创建事件，但内部生成账号阻断时忽略
        if (Boolean.TRUE.equals(sysRegisterVo.getNeedSync())) {
            publishUserEmployeeCreateEventIfEnterprise(sysUser, account, sysRegisterVo.getDeptId(), sysRegisterVo.getPostId());
        }
        applicationEventPublisher.publishEvent(UserAttendanceRefreshEvent.afterWrite(
                sysUser.getTenantId(), sysUser.getOrgId(), List.of(sysUser.getUserId())));
        return BaseResult.ofSuccess(sysUser);
    }

    private boolean validTenantThresholdsByTenantId(Long tenantId) {
        int userThresholds = sysTenantMapper.getTenantUserThresholds(tenantId);
        Long userCount = baseMapper.selectEnabledUserCount(tenantId);
        return userCount >= userThresholds;
    }

    public long getRemainingUserCount(Long tenantId) {
        if (tenantId == null) {
            return 0L;
        }
        int userThresholds = sysTenantMapper.getTenantUserThresholds(tenantId);
        Long userCount = baseMapper.selectEnabledUserCount(tenantId);
        return Math.max(0L, userThresholds - (userCount == null ? 0L : userCount));
    }

    /**
     * 校验启用指定数量的用户后是否超出租户阈值
     *
     * @param tenantId        租户ID
     * @param additionalCount 待启用的用户数量
     * @return true-超限
     */
    public boolean validThresholdsWithAdditional(Long tenantId, int additionalCount) {
        int userThresholds = sysTenantMapper.getTenantUserThresholds(tenantId);
        Long userCount = baseMapper.selectEnabledUserCount(tenantId);
        return (userCount + additionalCount) > userThresholds;
    }

    public boolean hasEmployeeArchiveForCreateUser(Long orgId, Long tenantId, Long accountId, SysRegisterVo sysRegisterVo) {
        String phone = sysRegisterVo == null ? null : sysRegisterVo.getPhone();
        if (accountId != null) {
            SysAccount account = sysAccountService.getById(accountId);
            if (account == null) {
                throw new ServiceException(UserErrorCode.ACCOUNT_NOT_EXIST);
            }
            phone = account.getAccountPhone();
        }
        return hasEmployeeArchiveByIdentity(orgId, tenantId, phone);
    }

    public boolean hasEmployeeArchiveByIdentity(Long orgId, Long tenantId, String phone) {
        if (CharSequenceUtil.isBlank(phone)) {
            return false;
        }
        Long archiveCount = sysUserMapper.countEmployeeArchiveByIdentity(orgId, tenantId, phone);
        return archiveCount != null && archiveCount > NumberConstants.ZERO;
    }

    private void verifyUserUniqueByOrgId(String userNo, Long orgId) {
        // 用户工号重复校验
        if (CharSequenceUtil.isNotBlank(userNo) && checkUserNoUniqueByOrgId(userNo, orgId) > 0) {
            throw new ServiceException(UserErrorCode.USER_NO_EXIST);
        }
    }

    private Long checkUserNoUniqueByOrgId(String userNo, Long orgId) {
        return baseMapper.selectCountByCondition(userNo, orgId, null);
    }

    /**
     * 根据账号id获取对应的租户和组织信息
     *
     * @param accountId 账号id
     * @return 租户和组织信息
     */
    public List<SysTenantOrgVo> getTenantByAccountId(Long accountId) {
        return baseMapper.getTenantByAccountId(accountId);
    }

    /**
     * 批量禁用组织用户，同步事件与用户状态在同一事务内完成。
     *
     * @param userIds 服务端确定的组织用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void disableUser(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        baseMapper.disableUser(userIds);
        if (CollUtil.isNotEmpty(userIds)) {
            applicationEventPublisher.publishEvent(new UserDisabledEvent(this, userIds));
        }
    }

    public BaseResult<List<DeptIdName>> deptFunnel(SysUserReqVo userReqVo) {
        if (Objects.isNull(userReqVo.getOrgId())) {
            userReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        }
        List<DeptIdName> deptFunnel = userQueryService.deptFunnel(userReqVo);
        return BaseResult.ofSuccess(deptFunnel);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> addUser(SysUserAddReqVo addReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Long orgId = addReqVo.getOrgId();
        Long tenantId = user.getTenantId();
        Long currentUserId;
        String currentUserName;
        SysAccount account = null;
        if (Boolean.TRUE.equals(user.getIsTenantAdmin())) {
            currentUserId = user.getTenantId();
            currentUserName = user.getTenantName();
        } else {
            currentUserId = user.getUserId();
            currentUserName = user.getRealName();
        }
        SysRegisterVo sysRegisterVo = new SysRegisterVo();
        sysRegisterVo.setDeptId(addReqVo.getDeptId());
        sysRegisterVo.setPostId(addReqVo.getPostId());
        if (addReqVo.getAddType() == NumberConstants.ZERO) {
            if (CharSequenceUtil.isBlank(addReqVo.getKeyword())) {
                return BaseResult.ofFail(UserErrorCode.RELATION_ACCOUNT_EMPTY);
            }
            SysAccountUserRespVo accountUserByKeyword = sysAccountService.getAccountUserByKeyword(addReqVo.getKeyword(), addReqVo.getOrgId(), false);
            if (Objects.isNull(accountUserByKeyword)) {
                return BaseResult.ofFail(UserErrorCode.RELATION_ACCOUNT_NOT_EXIST);
            }
            if (Boolean.TRUE.equals(accountUserByKeyword.getHasOrgUser())) {
                if (Objects.equals(accountUserByKeyword.getUserDisabled(), EnableDisableEnum.DISABLE.getValue())) {
                    return BaseResult.ofFail(UserErrorCode.RELATION_ACCOUNT_ORG_USER_DISABLED);
                }
                return BaseResult.ofFail(UserErrorCode.RELATION_ACCOUNT_ORG_USER_EXIST);
            }
            sysRegisterVo.setName(accountUserByKeyword.getIdCardName());
            sysRegisterVo.setPhone(accountUserByKeyword.getAccountPhone());
            sysRegisterVo.setEmail(accountUserByKeyword.getAccountEmail());
            sysRegisterVo.setSex(accountUserByKeyword.getIdCardSex());
            account = buildAccountSnapshot(accountUserByKeyword);
            if (hasEmployeeArchiveForCreateUser(orgId, tenantId, account.getAccountId(), null)) {
                return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_USER_MATCHED);
            }
        }
        if (addReqVo.getAddType() == NumberConstants.ONE) {
            if (Boolean.FALSE.equals(JHStrUtil.isPhoneValid(addReqVo.getPhone()))) {
                return BaseResult.ofFail(UserErrorCode.PHONE_OR_EMAIL_INVALID);
            }
            if (Boolean.TRUE.equals(sysAccountService.checkKeyword(addReqVo.getPhone(), NumberConstants.ZERO))) {
                return BaseResult.ofFail(UserErrorCode.PHONE_OR_EMAIL_EXIST);
            }
            if (Boolean.TRUE.equals(sysAccountService.checkKeyword(addReqVo.getEmail(), NumberConstants.ONE))) {
                return BaseResult.ofFail(UserErrorCode.PHONE_OR_EMAIL_EXIST);
            }
            // 新建账号
            sysRegisterVo.setName(addReqVo.getName());
            sysRegisterVo.setPhone(addReqVo.getPhone());
            sysRegisterVo.setEmail(addReqVo.getEmail());
            sysRegisterVo.setSex(addReqVo.getSex());
            if (hasEmployeeArchiveForCreateUser(orgId, tenantId, null, sysRegisterVo)) {
                return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_USER_MATCHED);
            }
            // 1.创建账号
            account = sysAccountService.createAccount(sysRegisterVo, currentUserId, currentUserName);
        }
        if (account == null || account.getAccountId() == null) {
            throw new ServiceException(UserErrorCode.USER_ADD_FAIL);
        }
        // 2.创建用户
        BaseResult<SysUser> createUserResult = createUser(sysRegisterVo, account, orgId, tenantId, currentUserId, currentUserName);
        if (!createUserResult.isSuccess()) {
            throw new ServiceException(new ErrorCodeModel(createUserResult.getCode(), createUserResult.getMsg()));
        }
        SysUser newUser = createUserResult.getData();
        // 3.设置组织、部门、角色
        // 查询注册用户默认角色
        SysRole role = sysRoleService.getRoleByCode(ORDINARY_EMPLOYEES_ROLE_CODE, orgId, tenantId);
        saveUserRoleDeptPost(newUser.getUserId(), tenantId, role.getRoleId(), sysRegisterVo.getDeptId(), sysRegisterVo.getPostId());
        return BaseResult.ofSuccess(newUser);
    }

    /**
     * 从租户导入用户-源组织用户分页列表
     * 数据权限与切换到源组织后查询 api/user/page 保持一致：按 sourceOrgId 下当前用户所属角色的数据权限过滤
     *
     * @param req 查询条件
     * @return 源组织用户分页列表
     */
    public BaseResult<Page<UserImportFromTenantPageVo>> pageUserForImportFromTenant(UserImportFromTenantPageReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        if (Objects.isNull(req.getSourceOrgId())) {
            return BaseResult.ofFail(UserErrorCode.IMPORT_SOURCE_ORG_EMPTY);
        }
        if (Objects.isNull(req.getTargetOrgId())) {
            req.setTargetOrgId(user.getOrgId());
        }
        // 校验源组织是否在当前用户可访问的租户组织范围内
        if (!isOrgAccessible(user, req.getSourceOrgId())) {
            return BaseResult.ofFail(UserErrorCode.IMPORT_SOURCE_ORG_NOT_ACCESSIBLE);
        }
        // 按源组织下当前用户所属角色的数据权限过滤，确保与切换到该组织后用户列表数据范围一致
        String menuKey = getCurrentMenuKey();
        Set<Long> scopeUserIds = sysRoleDataPermissionService.getUserAuthScopeForOrg(user, req.getSourceOrgId(), menuKey);
        // 复用 DataScopeAspect 的 SQL 拼装逻辑，确保与 api/user/page（selectUserPage）数据范围过滤完全一致
        req.getParams().put(DATA_SCOPE, DataScopeAspect.buildDataScopeSql(scopeUserIds, "u", "user_id"));
        Page<UserImportFromTenantPageVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<UserImportFromTenantPageVo> result = baseMapper.selectUserPageForImportFromTenant(page, req);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 从当前请求头获取菜单key（与 DataScopeAspect 同口径）
     *
     * @return menuKey，无请求上下文时返回 null
     */
    private String getCurrentMenuKey() {
        try {
            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
            return request.getHeader(CommonConstants.MENU_KEY);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 导入单个用户（每条独立事务，避免单条失败回滚全部）
     *
     * @param sourceUser      源用户
     * @param targetOrgId     目标组织
     * @param tenantId        租户id
     * @param currentUserId   操作人id
     * @param currentUserName 操作人姓名
     * @return 成功返回 true
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean importSingleUser(SysUser sourceUser, Long targetOrgId, Long tenantId,
                                    Long currentUserId, String currentUserName) {
        SysAccount account = sysAccountService.getById(sourceUser.getAccountId());
        if (Objects.isNull(account) || Objects.equals(account.getDeleteFlag(), NormalDeleteEnum.DELETED.getKey())) {
            throw new ServiceException(UserErrorCode.ACCOUNT_NOT_EXIST);
        }
        if (Objects.equals(account.getAccountStatus(), EnableDisableEnum.DISABLE.getValue())) {
            throw new ServiceException(UserErrorCode.USER_ACCOUNT_HAS_BEEN_DISABLED);
        }
        // 目标组织是否已存在该账号
        List<SysUser> existUsers = list(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getAccountId, account.getAccountId())
                .eq(SysUser::getOrgId, targetOrgId)
                .eq(SysUser::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isNotEmpty(existUsers)) {
            throw new ServiceException(UserErrorCode.RELATION_ACCOUNT_ORG_USER_EXIST);
        }

        SysRegisterVo registerVo = new SysRegisterVo();
        registerVo.setName(sourceUser.getRealName());
        registerVo.setPhone(sourceUser.getPhoneNumber());
        registerVo.setEmail(sourceUser.getUserEmail());
        // 从租户导入：保留英文名(user_en_name)；按需求不再导入员工工号(user_no)、直属主管(immediate_leader)、入职时间(hire_date)
        registerVo.setUserEnName(sourceUser.getUserEnName());
        registerVo.setNeedSync(Boolean.TRUE);

        BaseResult<SysUser> createUserResult = createUser(registerVo, account, targetOrgId, tenantId, currentUserId, currentUserName);
        if (!createUserResult.isSuccess()) {
            throw new ServiceException(new ErrorCodeModel(createUserResult.getCode(), createUserResult.getMsg()));
        }
        SysUser newUser = createUserResult.getData();
        // 分配默认角色
        SysRole role = sysRoleService.getRoleByCode(ORDINARY_EMPLOYEES_ROLE_CODE, targetOrgId, tenantId);
        if (Objects.nonNull(role)) {
            saveUserRoleDeptPost(newUser.getUserId(), tenantId, role.getRoleId(), null, null);
        }
        return true;
    }

    /**
     * 异步导入：校验参数并返回源用户列表，供异步service使用
     *
     * @param req 导入请求
     * @return 校验通过返回源用户列表，否则返回失败结果
     */
    public BaseResult<List<SysUser>> prepareImportFromTenant(UserImportFromTenantReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Long sourceOrgId = req.getSourceOrgId();
        if (!isOrgAccessible(user, sourceOrgId)) {
            return BaseResult.ofFail(UserErrorCode.IMPORT_SOURCE_ORG_NOT_ACCESSIBLE);
        }
        Long targetOrgId = Objects.isNull(req.getTargetOrgId()) ? user.getOrgId() : req.getTargetOrgId();
        if (Objects.equals(sourceOrgId, targetOrgId)) {
            return BaseResult.ofFail(UserErrorCode.IMPORT_SOURCE_TARGET_ORG_SAME);
        }
        if (CollUtil.isEmpty(req.getUserIds())) {
            return BaseResult.ofFail(UserErrorCode.IMPORT_USER_EMPTY);
        }
        List<SysUser> sourceUsers = baseMapper.selectBatchIds(req.getUserIds());
        if (CollUtil.isEmpty(sourceUsers)) {
            return BaseResult.ofFail(UserErrorCode.IMPORT_USER_EMPTY);
        }
        return BaseResult.ofSuccess(sourceUsers);
    }

    /**
     * 获取异步导入所需上下文（操作人信息）
     *
     * @return 操作人上下文
     */
    public ImportOperatorContext getImportOperatorContext() {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        ImportOperatorContext ctx = new ImportOperatorContext();
        ctx.setTenantId(user.getTenantId());
        ctx.setOrgId(user.getOrgId());
        if (Boolean.TRUE.equals(user.getIsTenantAdmin())) {
            ctx.setCurrentUserId(user.getTenantId());
            ctx.setCurrentUserName(user.getTenantName());
        } else {
            ctx.setCurrentUserId(user.getUserId());
            ctx.setCurrentUserName(user.getRealName());
        }
        return ctx;
    }

    private boolean isOrgAccessible(SecurityUserInfo user, Long orgId) {
        if (Objects.isNull(orgId)) {
            return false;
        }
        return true;
    }

    private Long firstAssignmentId(List<Long> ids) {
        return ids == null ? null : ids.stream().filter(Objects::nonNull).filter(id -> id > 0).findFirst().orElse(null);
    }

    /**
     * 校验员工主部门及岗位与用户所属组织一致，再登记提交后建档事件。
     */
    private void publishUserEmployeeCreateEventIfEnterprise(SysUser sysUser, SysAccount account,
                                                            Long deptId, Long postId) {
        if (sysUser == null || sysUser.getUserId() == null || !needEmployeeSync(sysUser.getTenantId())) {
            return;
        }
        if (account == null) {
            log.warn("skip publish user employee create event because account missing, userId={}", sysUser.getUserId());
            return;
        }
        if (deptId != null || postId != null) {
            // 邀请注册可能没有登录上下文，按已确认的目标租户校验。
            SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
            SecurityUserInfo operator = new SecurityUserInfo();
            operator.setTenantId(sysUser.getTenantId());
            operator.setOrgId(sysUser.getOrgId());
            try {
                HuakeSecurityContextHolder.setContext(operator);
                validateEmployeeAssignment(sysUser.getOrgId(), deptId, postId);
            } finally {
                if (previous == null) {
                    HuakeSecurityContextHolder.clearContext();
                } else {
                    HuakeSecurityContextHolder.setContext(previous);
                }
            }
        }
        UserEmployeeSyncDTO dto = buildEmployeeCreateSyncDTO(sysUser, account);
        dto.setDeptId(deptId);
        dto.setPostId(postId);
        applicationEventPublisher.publishEvent(new UserEmployeeCreateEvent(this, dto));
    }

    /**
     * 只同步目标组织中启用的部门和岗位。
     */
    private void validateEmployeeAssignment(Long orgId, Long deptId, Long postId) {
        if (deptId != null && sysDeptService.count(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getDeptId, deptId).eq(SysDept::getOrgId, orgId)
                .eq(SysDept::getDeptStatus, EnableDisableEnum.ENABLE.getValue())) == 0) {
            throw new ServiceException(AdminErrorCode.DEPT_NOT_EXIST);
        }
        if (postId != null && sysPostService.count(new LambdaQueryWrapper<SysPost>()
                .eq(SysPost::getPostId, postId).eq(SysPost::getOrgId, orgId)
                .eq(SysPost::getPostStatus, EnableDisableEnum.ENABLE.getValue())) == 0) {
            throw new ServiceException(AdminErrorCode.POST_NOT_COMPLETE);
        }
    }

    private SysAccount buildAccountSnapshot(SysAccountUserRespVo accountUser) {
        if (accountUser == null || accountUser.getAccountId() == null) {
            return null;
        }
        SysAccount account = new SysAccount();
        account.setAccountId(accountUser.getAccountId());
        account.setAccountPhone(accountUser.getAccountPhone());
        account.setAccountEmail(accountUser.getAccountEmail());
        account.setIdCardNumber(accountUser.getIdCardNumber());
        account.setIdCardName(accountUser.getIdCardName());
        account.setIdCardSex(accountUser.getIdCardSex());
        return account;
    }

    /**
     * 读取原始用户部门关联，停用或已删除的部门仍计为已有关系。
     */
    private Set<Long> loadUserDeptIds(SysUser user, boolean currentRead) {
        return userDeptMapper.selectList(Wrappers.lambdaQuery(SysUserDept.class)
                        .select(SysUserDept::getDeptId)
                        .eq(SysUserDept::getUserId, user.getUserId())
                        .eq(SysUserDept::getTenantId, user.getTenantId())
                        .last(currentRead, "FOR SHARE"))
                .stream().map(SysUserDept::getDeptId).collect(Collectors.toSet());
    }

    /**
     * 从同组织实际落库的启用部门中，按请求顺序取第一项。
     */
    private Long firstEnabledSavedDept(Long orgId, List<Long> requestedDeptIds, Set<Long> savedDeptIds) {
        if (savedDeptIds.isEmpty()) {
            return null;
        }
        Set<Long> enabledDeptIds = sysDeptService.list(Wrappers.lambdaQuery(SysDept.class)
                        .select(SysDept::getDeptId)
                        .eq(SysDept::getOrgId, orgId)
                        .eq(SysDept::getDeptStatus, EnableDisableEnum.ENABLE.getValue())
                        .eq(SysDept::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                        .in(SysDept::getDeptId, savedDeptIds)
                        .last("FOR SHARE"))
                .stream().map(SysDept::getDeptId).collect(Collectors.toSet());
        return requestedDeptIds.stream().filter(enabledDeptIds::contains).findFirst().orElse(null);
    }

    private void publishUserEmployeeUpdateEventIfEnterprise(SysUser newUser, SysUser oldUser,
                                                             Long firstDeptId, Long firstPostId) {
        if (newUser == null || newUser.getUserId() == null) {
            return;
        }
        try {
            if (firstDeptId == null && !needEmployeeSync(newUser.getTenantId())) {
                return;
            }
            UserEmployeeSyncDTO dto = buildEmployeeUpdateSyncDTO(newUser, oldUser, firstDeptId, firstPostId);
            if (dto == null || CollUtil.isEmpty(dto.getChangedFields())) {
                return;
            }
            applicationEventPublisher.publishEvent(new UserEmployeeUpdateEvent(this, dto));
        } catch (Exception e) {
            log.error("publish user employee update event failed, userId={}: {}", newUser.getUserId(), e.getMessage(), e);
            if (firstDeptId != null) {
                // 员工同步失败必须回滚用户部门关系，重试时才能再次触发首次同步。
                throw e;
            }
        }
    }

    private boolean needEmployeeSync(Long tenantId) {
        if (tenantId == null) {
            return false;
        }
        Long pvId = sysTenantMapper.getPvId(tenantId);
        return Objects.equals(pvId, PvEnum.SAAS_ENTERPRISE.getValue())
                || Objects.equals(pvId, PvEnum.SAAS_ULTIMATE.getValue());
    }

    private UserEmployeeSyncDTO buildEmployeeCreateSyncDTO(SysUser user, SysAccount account) {
        UserEmployeeSyncDTO dto = new UserEmployeeSyncDTO();
        dto.setUserId(user.getUserId());
        dto.setAccountId(account.getAccountId());
        dto.setOrgId(user.getOrgId());
        dto.setTenantId(user.getTenantId());
        dto.setRealName(user.getRealName());
        dto.setEnglishName(user.getUserEnName());
        dto.setUserNo(user.getUserNo());
        dto.setHireDate(user.getHireDate());
        dto.setWorkPhone(user.getPhoneNumber());
        dto.setWorkEmail(user.getUserEmail());
        dto.setAccountPhone(account.getAccountPhone());
        dto.setAccountEmail(account.getAccountEmail());
        dto.setIdNo(account.getIdCardNumber());
        if (account.getIdCardSex() != null) {
            dto.setGender(String.valueOf(account.getIdCardSex()));
        }
        dto.setSyncSource("USER_TO_HR_CREATE");
        return dto;
    }

    private UserEmployeeSyncDTO buildEmployeeUpdateSyncDTO(SysUser newUser, SysUser oldUser,
                                                            Long firstDeptId, Long firstPostId) {
        Set<String> changedFields = new HashSet<>();
        if (firstDeptId != null) {
            changedFields.add("deptId");
        }
        if (firstPostId != null) {
            changedFields.add("postId");
        }
        if (!CharSequenceUtil.equals(oldUser.getRealName(), newUser.getRealName())) {
            changedFields.add("employeeName");
        }
        if (!CharSequenceUtil.equals(oldUser.getUserEnName(), newUser.getUserEnName())) {
            changedFields.add("englishName");
        }
        if (!CharSequenceUtil.equals(oldUser.getUserNo(), newUser.getUserNo())) {
            changedFields.add("employeeJobNumber");
        }
        if (!Objects.equals(oldUser.getHireDate(), newUser.getHireDate())) {
            changedFields.add("entryDate");
        }
        if (!CharSequenceUtil.equals(oldUser.getPhoneNumber(), newUser.getPhoneNumber())) {
            changedFields.add("workPhone");
        }
        if (!CharSequenceUtil.equals(oldUser.getUserEmail(), newUser.getUserEmail())) {
            changedFields.add("workEmail");
        }
        if (CollUtil.isEmpty(changedFields)) {
            return null;
        }
        UserEmployeeSyncDTO dto = new UserEmployeeSyncDTO();
        dto.setUserId(newUser.getUserId());
        dto.setAccountId(newUser.getAccountId());
        dto.setOrgId(newUser.getOrgId());
        dto.setTenantId(newUser.getTenantId());
        dto.setDeptId(firstDeptId);
        dto.setPostId(firstPostId);
        dto.setRealName(newUser.getRealName());
        dto.setEnglishName(newUser.getUserEnName());
        dto.setUserNo(newUser.getUserNo());
        dto.setHireDate(newUser.getHireDate());
        dto.setWorkPhone(newUser.getPhoneNumber());
        dto.setWorkEmail(newUser.getUserEmail());
        dto.setChangedFields(changedFields);
        dto.setSyncSource("USER_TO_HR_UPDATE");
        return dto;
    }

    public BaseResult<List<SysPost>> deptPost(Long deptId) {
        return BaseResult.ofSuccess(baseMapper.deptPost(deptId, SecurityUtil.getUser().getUserId()));
    }

    /**
     * 【内部底层调用的静默更新 API】由上游业务方传递变更数据，直接写入 sys_user
     * /**
     * 【内部底层调用的静默更新 API】由上游业务方传递变更数据，直接写入 sys_user 和 sys_account
     * 不调用任何 Cache 刷新或抛出 Event，专门服务于防死循环的数据相互同步！
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncUserAndAccountFromEmployee(UserEmployeeSyncDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            return;
        }
        if (CollUtil.isEmpty(dto.getChangedFields())) {
            log.warn("skip syncUserAndAccountFromEmployee because changedFields missing, syncSource={}, userId={}",
                    dto.getSyncSource(), dto.getUserId());
            return;
        }
        // 2. 更新系统全局账号 SysAccount
        SysUser sysUser = sysUserMapper.selectById(dto.getUserId());
        if (Objects.isNull(sysUser)) {
            return;
        }
        // 1. 更新系统用户 SysUser
        boolean updateRealName = hasChangedField(dto, "employeeName");
        boolean updateEnglishName = hasChangedField(dto, "englishName");
        boolean updateUserNo = hasChangedField(dto, "employeeJobNumber");
        boolean updateWorkPhone = hasChangedField(dto, "workPhone");
        boolean updateWorkEmail = hasChangedField(dto, "workEmail");
        boolean updateHireDate = hasChangedField(dto, "entryDate");
        if (updateRealName || updateEnglishName || updateUserNo || updateWorkPhone || updateWorkEmail || updateHireDate) {
            LambdaUpdateWrapper<SysUser> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(SysUser::getUserId, dto.getUserId())
                    .set(updateRealName, SysUser::getRealName, dto.getRealName())
                    .set(updateEnglishName, SysUser::getUserEnName, dto.getEnglishName())
                    .set(updateUserNo, SysUser::getUserNo, dto.getUserNo())
                    .set(updateWorkPhone, SysUser::getPhoneNumber, dto.getWorkPhone())
                    .set(updateWorkEmail, SysUser::getUserEmail, dto.getWorkEmail())
                    .set(updateHireDate, SysUser::getHireDate, dto.getHireDate())
                    .set(SysUser::getUpdateTime, new Date());
            sysUserMapper.update(null, updateWrapper);
        }

        if (Objects.nonNull(sysUser.getAccountId()) && (updateRealName || updateEnglishName
                || hasChangedField(dto, "gender")
                || hasChangedField(dto, "idNo"))) {
            sysAccountService.updateAccountSilent(sysUser.getAccountId(), dto);
        }
    }

    private boolean hasChangedField(UserEmployeeSyncDTO dto, String... fieldNames) {
        if (dto == null || CollUtil.isEmpty(dto.getChangedFields())) {
            return false;
        }
        for (String fieldName : fieldNames) {
            if (dto.getChangedFields().contains(fieldName)) {
                return true;
            }
        }
        return false;
    }

    public List<Long> filterEnabledUserIds(List<Long> userIds) {
        return sysUserMapper.filterEnabledUserIds(userIds);
    }
}
