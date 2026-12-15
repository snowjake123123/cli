package com.huake.erp.user.service;

import cn.hutool.core.util.StrUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.model.SysTenant;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.dao.SysOrganizationMapper;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.entity.SysInviteLink;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.req.SysRegisterBindVo;
import com.huake.erp.user.vo.req.SysRegisterVo;
import com.huake.erp.user.vo.resp.SysRegisterExpireRespVo;
import com.huake.erp.user.vo.resp.SysTenantOrgVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 用户邀请注册服务
 *
 * @author lwk
 * @since 2025-08-20
 */
@Slf4j
@Service
public class SysRegisterService {

    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private SysInviteLinkService inviteLinkService;
    @Resource
    private SysTenantService sysTenantService;
    @Resource
    private SysOrganizationMapper organizationMapper;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysPostService sysPostService;
    @Resource
    private SysAccountService sysAccountService;
    @Resource
    private SysRoleService sysRoleService;

    private static final String ORDINARY_EMPLOYEES_ROLE_CODE = "ORDINARY_EMPLOYEES";

    public SysRegisterExpireRespVo checkValid(Long id) {
        SysInviteLink sysInviteLink = inviteLinkService.checkExists(id);
        SysRegisterExpireRespVo registerExpireRespVo = new SysRegisterExpireRespVo();
        if (sysInviteLink.getValid() && sysInviteLink.getExpirationTime().after(new Date())) {
            registerExpireRespVo.setValid(true);
            String orgName = organizationMapper.getOrgNameById(sysInviteLink.getOrgId());
            registerExpireRespVo.setOrgName(orgName);
        } else {
            registerExpireRespVo.setValid(false);
        }
        return registerExpireRespVo;
    }

    public BaseResult<Object> checkDuplicate(SysRegisterVo sysRegisterVo) {
        if (StrUtil.isEmpty(sysRegisterVo.getPhone()) && StrUtil.isEmpty(sysRegisterVo.getEmail()) &&
                StrUtil.isEmpty(sysRegisterVo.getIdCardNumber())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (validateAccount(sysRegisterVo)) {
            return BaseResult.ofSuccess(UserErrorCode.ACCOUNT_EXIST.getCode());
        }
        Long inviteId = sysRegisterVo.getInviteId();
        if (inviteId != null) {
            SysInviteLink sysInviteLink = inviteLinkService.checkExists(inviteId);
            if (sysUserService.hasEmployeeArchiveForCreateUser(sysInviteLink.getOrgId(), sysInviteLink.getTenantId(), null, sysRegisterVo)) {
                return BaseResult.ofSuccess(HrErrorCode.HR_EMPLOYEE_USER_MATCHED.getCode());
            }
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> register(SysRegisterVo sysRegisterVo) {
        Long inviteId = sysRegisterVo.getInviteId();
        log.info("[用户注册] 开始, inviteId={}, phone={}, email={}, deptId={}, postId={}",
                inviteId, sysRegisterVo.getPhone(), sysRegisterVo.getEmail(),
                sysRegisterVo.getDeptId(), sysRegisterVo.getPostId());
        SysInviteLink sysInviteLink = inviteLinkService.checkExists(inviteId);
        // 判断邀请链接是否有效
        if (!sysInviteLink.getValid() || sysInviteLink.getExpirationTime().before(new Date())) {
            return BaseResult.ofFail(UserErrorCode.INVITE_LINK_EXPIRED);
        }
        // 校验账号是否重复
        if (validateAccount(sysRegisterVo)) {
            return BaseResult.ofSuccess(UserErrorCode.ACCOUNT_EXIST.getCode());
        }
        Long tenantId = sysInviteLink.getTenantId();
        Long orgId = sysInviteLink.getOrgId();
        if (sysUserService.hasEmployeeArchiveForCreateUser(orgId, tenantId, null, sysRegisterVo)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_USER_MATCHED);
        }
        Long createBy = sysInviteLink.getCreateBy();
        log.info("[用户注册] 链接信息, inviteId={}, orgId={}, tenantId={}, createBy={}, isTenantAdmin={}, valid={}, expirationTime={}",
                inviteId, orgId, tenantId, createBy, sysInviteLink.getIsTenantAdmin(),
                sysInviteLink.getValid(), sysInviteLink.getExpirationTime());
        Long currentUserId;
        String currentUserName;
        if (sysInviteLink.getIsTenantAdmin()) {
            SysTenant tenant = sysTenantService.getTenantById(createBy);
            if (Objects.isNull(tenant)) {
                log.warn("[用户注册] isTenantAdmin=true但租户不存在, inviteId={}, createBy={}", inviteId, createBy);
                throw new ServiceException(UserErrorCode.INVITE_LINK_CREATOR_NOT_EXIST);
            }
            currentUserId = tenant.getTenantId();
            currentUserName = tenant.getTenantName();
        } else {
            SysUser createUser = userQueryService.getUserById(createBy);
            if (Objects.isNull(createUser)) {
                // 兼容租户管理员创建的邀请链接：租户管理员不在用户表（createBy=租户ID），按租户兜底
                SysTenant tenant = sysTenantService.getTenantById(createBy);
                if (Objects.isNull(tenant)) {
                    log.warn("[用户注册] 创建人既非用户也非租户, inviteId={}, createBy={}", inviteId, createBy);
                    throw new ServiceException(UserErrorCode.INVITE_LINK_CREATOR_NOT_EXIST);
                }
                log.info("[用户注册] 走租户兜底分支, inviteId={}, createBy={}", inviteId, createBy);
                currentUserId = tenant.getTenantId();
                currentUserName = tenant.getTenantName();
            } else {
                currentUserId = createUser.getUserId();
                currentUserName = createUser.getRealName();
            }
        }
        log.info("[用户注册] 创建人解析完成, createBy={}, isTenantAdmin={}, currentUserId={}, currentUserName={}",
                createBy, sysInviteLink.getIsTenantAdmin(), currentUserId, currentUserName);
        // 1.创建账号
        SysAccount sysAccount = sysAccountService.createAccount(sysRegisterVo, currentUserId, currentUserName);
        // 2.创建用户
        BaseResult<SysUser> createUserResult = sysUserService.createUser(sysRegisterVo, sysAccount, orgId, tenantId, currentUserId, currentUserName);
        if (!createUserResult.isSuccess()) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return BaseResult.ofSuccess(createUserResult.getCode());
        }
        SysUser user = createUserResult.getData();
        // 3.设置组织、部门、角色
        // 查询注册用户默认角色
        SysRole role = sysRoleService.getRoleByCode(ORDINARY_EMPLOYEES_ROLE_CODE, orgId, tenantId);
        if (Objects.isNull(role)) {
            log.warn("[用户注册] 未找到默认角色, orgId={}, tenantId={}", orgId, tenantId);
            throw new ServiceException(UserErrorCode.DEFAULT_ROLE_NOT_FOUND);
        }
        sysUserService.saveUserRoleDeptPost(user.getUserId(), tenantId, role.getRoleId(), sysRegisterVo.getDeptId(), sysRegisterVo.getPostId());
        // 4.发送注册成功消息
        sendMessage(user, createBy);
        return BaseResult.ofSuccess();
    }


    public boolean validateAccount(SysRegisterVo sysRegisterVo) {
        Long countByPhoneOrEmailOrCard = sysAccountService.getCountByPhoneOrEmailOrCard(sysRegisterVo.getPhone(),
                sysRegisterVo.getEmail(), sysRegisterVo.getIdCardNumber());
        return countByPhoneOrEmailOrCard > NumberConstants.ZERO;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> bind(SysRegisterBindVo sysRegisterBindVo) {
        Long inviteId = sysRegisterBindVo.getInviteId();
        log.info("[绑定注册] 开始, inviteId={}, username={}, deptId={}, postId={}",
                inviteId, sysRegisterBindVo.getUsername(),
                sysRegisterBindVo.getDeptId(), sysRegisterBindVo.getPostId());
        SysInviteLink sysInviteLink = inviteLinkService.checkExists(inviteId);
        // 判断邀请链接是否有效
        if (!sysInviteLink.getValid() || sysInviteLink.getExpirationTime().before(new Date())) {
            return BaseResult.ofFail(UserErrorCode.INVITE_LINK_EXPIRED);
        }
        // 验证用户名和密码
        BaseResult<Object> baseResult = sysUserService.validUserAndPwd(sysRegisterBindVo.getUsername(), sysRegisterBindVo.getPassword());
        if (!baseResult.isSuccess()) {
            return BaseResult.ofSuccess(baseResult.getCode());
        }
        // 获取账号、组织、租户信息
        SysAccount account = (SysAccount) baseResult.getData();
        Long accountId = account.getAccountId();
        Long orgId = sysInviteLink.getOrgId();
        Long tenantId = sysInviteLink.getTenantId();
        Long createBy = sysInviteLink.getCreateBy();
        log.info("[绑定注册] 链接信息, inviteId={}, orgId={}, tenantId={}, createBy={}, isTenantAdmin={}, valid={}, expirationTime={}",
                inviteId, orgId, tenantId, createBy, sysInviteLink.getIsTenantAdmin(),
                sysInviteLink.getValid(), sysInviteLink.getExpirationTime());
        Long currentUserId;
        String currentUserName;
        if (sysInviteLink.getIsTenantAdmin()) {
            SysTenant tenant = sysTenantService.getTenantById(createBy);
            if (Objects.isNull(tenant)) {
                log.warn("[绑定注册] isTenantAdmin=true但租户不存在, inviteId={}, createBy={}", inviteId, createBy);
                throw new ServiceException(UserErrorCode.INVITE_LINK_CREATOR_NOT_EXIST);
            }
            currentUserId = tenant.getTenantId();
            currentUserName = tenant.getTenantName();
        } else {
            SysUser createUser = userQueryService.getUserById(createBy);
            if (Objects.isNull(createUser)) {
                // 兼容租户管理员创建的邀请链接：租户管理员不在用户表（createBy=租户ID），按租户兜底
                SysTenant tenant = sysTenantService.getTenantById(createBy);
                if (Objects.isNull(tenant)) {
                    log.warn("[绑定注册] 创建人既非用户也非租户, inviteId={}, createBy={}", inviteId, createBy);
                    throw new ServiceException(UserErrorCode.INVITE_LINK_CREATOR_NOT_EXIST);
                }
                log.info("[绑定注册] 走租户兜底分支, inviteId={}, createBy={}", inviteId, createBy);
                currentUserId = tenant.getTenantId();
                currentUserName = tenant.getTenantName();
            } else {
                currentUserId = createUser.getUserId();
                currentUserName = createUser.getRealName();
            }
        }
        log.info("[绑定注册] 创建人解析完成, createBy={}, isTenantAdmin={}, currentUserId={}, currentUserName={}",
                createBy, sysInviteLink.getIsTenantAdmin(), currentUserId, currentUserName);
        // 查询账号在指定租户的所有可用的组织，判断是否已经存在当前邀请组织下
        List<SysTenantOrgVo> accountTenantOrg = userQueryService.getAccountTenantOrg(accountId, tenantId);
        boolean containOrg = accountTenantOrg.stream().anyMatch(o -> o.getOrgId().equals(sysInviteLink.getOrgId()));
        if (containOrg) {
            return BaseResult.ofSuccess(AuthErrorCode.ACCOUNT_BIND_ORG.getCode());
        }
        // 新增用户
        SysRegisterVo sysRegisterVo = new SysRegisterVo();
        sysRegisterVo.setUserNo(sysRegisterBindVo.getUserNo());
        sysRegisterVo.setImmediateLeader(sysRegisterBindVo.getImmediateLeader());
        sysRegisterVo.setDeptId(sysRegisterBindVo.getDeptId());
        sysRegisterVo.setPostId(sysRegisterBindVo.getPostId());
        sysRegisterVo.setName(account.getIdCardName());
        sysRegisterVo.setPhone(account.getAccountPhone());
        sysRegisterVo.setIdCardNumber(account.getIdCardNumber());
        sysRegisterVo.setEmail(account.getAccountEmail());
        if (sysUserService.hasEmployeeArchiveForCreateUser(orgId, tenantId, accountId, null)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_USER_MATCHED);
        }
        BaseResult<SysUser> createUserResult = sysUserService.createUser(sysRegisterVo, account, orgId, tenantId, currentUserId, currentUserName);
        if (!createUserResult.isSuccess()) {
            return BaseResult.ofSuccess(createUserResult.getCode());
        }
        SysUser user = createUserResult.getData();
        // 设置组织、部门、角色
        // 查询注册用户默认角色
        SysRole role = sysRoleService.getRoleByCode(ORDINARY_EMPLOYEES_ROLE_CODE, orgId, tenantId);
        if (Objects.isNull(role)) {
            log.warn("[绑定注册] 未找到默认角色, orgId={}, tenantId={}", orgId, tenantId);
            throw new ServiceException(UserErrorCode.DEFAULT_ROLE_NOT_FOUND);
        }
        sysUserService.saveUserRoleDeptPost(user.getUserId(), tenantId, role.getRoleId(), sysRegisterBindVo.getDeptId(), sysRegisterBindVo.getPostId());
        return BaseResult.ofSuccess();
    }

    public BaseResult<List<DownListVo>> getDeptList(Long id) {
        SysInviteLink sysInviteLink = inviteLinkService.checkExists(id);
        return BaseResult.ofSuccess(sysDeptService.getDeptNoTenantByOrgId(sysInviteLink.getOrgId()));
    }

    public BaseResult<List<DownListVo>> getPostList(Long deptId) {
        return BaseResult.ofSuccess(sysPostService.getPostByDeptNoTenant(deptId));
    }

    public BaseResult<List<DownListVo>> getImmediateLeader(Long id) {
        SysInviteLink sysInviteLink = inviteLinkService.checkExists(id);
        return BaseResult.ofSuccess(sysUserService.selectUserDownByOrgId(sysInviteLink.getOrgId()));
    }

    public void sendMessage(SysUser user, Long createBy) {
        Long userId = user.getUserId();
        String userCode = user.getUserCode();
        List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
        messageJumpParamVos.add(new MessageJumpParamVo(userId, BizSourceBillTypeEnum.ORG_USER.getValue(), userCode, createBy));
        // 消息体占位符
        Object[] contentParams = {userCode};
        MessagePushParam pushParam = new MessagePushParam(Lists.newArrayList(createBy), user.getTenantId(), user.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setMessageJumpParamVos(messageJumpParamVos);
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.USER_REGISTER_SUCCESS, pushParam);
    }
}

