package com.huake.erp.security.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.exception.AccountException;
import com.huake.erp.common.tools.exception.MultipartTenantAccountException;
import com.huake.erp.common.tools.util.ClientTypeUtil;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.model.SysTenant;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.security.contants.TenantAdminCons;
import com.huake.erp.security.dao.SecurityUserInfoMapper;
import com.huake.erp.security.model.CustomGrantedAuthority;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.dao.SysTenantMapper;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.entity.SysTenantExpansion;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysTenantExpansionService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.util.OnlineUserUtil;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import com.huake.erp.user.vo.resp.CurrUserOrgRespVo;
import com.huake.erp.user.vo.resp.CurrUserRoleRespVo;
import com.huake.erp.user.vo.resp.SysTenantOrgVo;
import com.huake.erp.user.vo.resp.SysUserAvatarVo;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author Liuzy
 */

@Slf4j
@Service
public class SecurityUserInfoService implements UserDetailsService {

    @Resource
    private TenantRemovalLoginGuard tenantRemovalLoginGuard;

    @Resource
    private SecurityUserInfoMapper securityUserInfoMapper;

    @Resource
    private SysAccountService sysAccountService;

    @Resource
    private SysUserQueryService sysUserQueryService;

    @Resource
    private SysTenantExpansionService tenantExpansionService;

    @Resource
    private SysTenantMapper sysTenantMapper;

    /**
     * 组织本位币切换冻结检查（实现在 business-service，经接口回调避免模块循环依赖；GGXM-2285）
     */
    @Autowired(required = false)
    private OrgFrozenChecker orgFrozenChecker;


    /**
     * 第三方登录在签发缓存令牌前同样验证目标租户。
     */
    public void checkTenantLogin(Long tenantId) {
        tenantRemovalLoginGuard.check(tenantId);
    }

    private void setSecurityUserInfo(SecurityUserInfo securityUserInfo) {
        tenantRemovalLoginGuard.check(securityUserInfo.getTenantId());
        Set<CustomGrantedAuthority> grantedAuthorities = securityUserInfo.getMenuList()
                .stream().filter(n -> CharSequenceUtil.isNotBlank(n.getPermission())).map(n -> {
                    var cus = new CustomGrantedAuthority();
                    cus.setAuthority(n.getPermission());
                    return cus;
                }).collect(Collectors.toSet());
        if (Boolean.FALSE.equals(securityUserInfo.getIsTenantAdmin())) {
            Set<CustomGrantedAuthority> roleAuth = securityUserInfo.getRoleList().stream()
                    .filter(n -> CharSequenceUtil.isNotBlank(n.getRoleCode())).map(n -> {
                        var cus = new CustomGrantedAuthority();
                        cus.setAuthority(n.getRoleCode());
                        return cus;
                    }).collect(Collectors.toSet());
            grantedAuthorities.addAll(roleAuth);
        }
        securityUserInfo.setAuthorities(grantedAuthorities);
    }


    /**
     * 获取用户包含用户角色
     *
     * @param username the username identifying the user whose data is required.
     * @return SecurityUserInfo
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SecurityUserInfo loadUserByUsername(String username) throws UsernameNotFoundException {
        HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
        // 是否租户管理员登录
        String tenantLogin = request.getParameter("tenantLogin");
        // 修改用户 resetAuth会用到getAttribute("userId")
        Object userId = request.getAttribute("userId");
        String userIdStr;
        // 优先从request attribute中获取userId
        if (Objects.isNull(userId)) {
            userIdStr = request.getParameter("userId");
        } else {
            userIdStr = String.valueOf(userId);
        }
        // 判断普通账号还是租户管理员登录
        if (tenantLogin != null) {
            return tenantAdminLogin(username);
        } else {
            return normalAccountLogin(username, userIdStr, request);
        }
    }


    /**
     * 租户管理员登录逻辑
     *
     * @param username 租户管理员账号
     * @return SecurityUserInfo 租户管理员账号信息
     */
    @NotNull
    private SecurityUserInfo tenantAdminLogin(String username) {
        SecurityUserInfo securityUserInfo = new SecurityUserInfo();
        // 校验租户邮箱
        SysTenant tenant = sysTenantMapper.findTenantByAccount(username);
        if (ObjectUtil.isNull(tenant)) {
            throw new UsernameNotFoundException(AuthErrorCode.TENANT_ACCOUNT_NOT_EXIST.getMessage());
        }
        // 扩展记录清除前先拒绝管理员登录，避免删除过程中读取不存在的套餐数据。
        tenantRemovalLoginGuard.check(tenant.getTenantId());
        SysTenantExpansion expansion = tenantExpansionService.getBaseMapper().selectById(tenant.getTenantId());
        securityUserInfo.setUserId(tenant.getTenantId());
        securityUserInfo.setUsername(tenant.getTenantAccount());
        securityUserInfo.setRealName(tenant.getAdminName());
        securityUserInfo.setAdminName(tenant.getAdminName());
        securityUserInfo.setPvId(expansion.getPvId());
        securityUserInfo.setPvName(PvEnum.get(expansion.getPvId()));
        securityUserInfo.setIsTenantAdmin(Boolean.TRUE);
        securityUserInfo.setDeleteFlag(tenant.getDeleteFlag());
        securityUserInfo.setSoftwareVersion(expansion.getSoftwareVersion());
        securityUserInfo.setUserStatus(tenant.getIsEnabled());
        securityUserInfo.setTenantStatus(tenant.getIsEnabled());
        securityUserInfo.setTenantAccount(tenant.getTenantAccount());
        securityUserInfo.setIsDefaultPwd(tenant.getIsDefaultPwd());
        securityUserInfo.setPassword(tenant.getPassword());
        securityUserInfo.setAccountPhone(tenant.getPhone());
        securityUserInfo.setAccountEmail(tenant.getTenantMail());
        securityUserInfo.setTenantId(tenant.getTenantId());
        securityUserInfo.setTenantName(tenant.getTenantName());
        securityUserInfo.setExpirationTime(expansion.getExpirationTime());
        // 取租户管理员菜单
        List<CurrUserMenuRespVo> tenantMenus = securityUserInfoMapper.getAppointMenuPermissionList(TenantAdminCons.TENANT_ADMIN_PERMISSION,
                TenantAdminCons.TENANT_ADMIN_IGNORE_PERMISSION);
        securityUserInfo.setOrgList(CollUtil.newArrayList());
        securityUserInfo.setOrgId(null);
        securityUserInfo.setAccountId(tenant.getTenantId());
        securityUserInfo.setMenuList(tenantMenus);
        setSecurityUserInfo(securityUserInfo);
        return securityUserInfo;
    }


    /**
     * 普通账号登录逻辑
     *
     * @param username  登录账号（手机号或者邮箱）
     * @param userIdStr 指定组织的用户ID
     * @return SecurityUserInfo 用户信息
     */
    @NotNull
    private SecurityUserInfo normalAccountLogin(String username, String userIdStr, HttpServletRequest request) {
        Long currentUserId;
        SecurityUserInfo securityUserInfo;
        if (CharSequenceUtil.isNotBlank(userIdStr)) {
            // 切换账号
            currentUserId = Long.parseLong(userIdStr);
            String clientType = ClientTypeUtil.getClientType(request);
            securityUserInfo = findUserByUserId(currentUserId, clientType);
        } else {
            SysAccount sysAccount = getAndCheckAccount(username);
            // 查询账号对应的租户 如果是多租户 需要用户指定本次登录的租户 如果是单一租户 直接登录
            List<SysTenantOrgVo> tenantOrgVos = sysUserQueryService.getTenantOrgByAccountId(sysAccount.getAccountId());
            if (CollUtil.isEmpty(tenantOrgVos)) {
                throw new AccountException(AuthErrorCode.ACCOUNT_WITH_NO_TENANT.getMessage(), AuthErrorCode.ACCOUNT_WITH_NO_TENANT.getCode());
            }
            long count = tenantOrgVos.stream().map(SysTenantOrgVo::getOrgId).distinct().count();
            if (count > 1) {
                // 如果用户有多个租户 返回给前端 选择租户后再登录 ps:此处以异常形式抛给前端
                SecurityUserInfo userInfo = BeanUtil.copyProperties(sysAccount, SecurityUserInfo.class);
                userInfo.setPassword(sysAccount.getAccountPassword());
                userInfo.setTenantOrgVos(tenantOrgVos);
                throw new MultipartTenantAccountException(userInfo, null);
            }
            // 过滤默认组织
            List<SysTenantOrgVo> defaultOrg = tenantOrgVos.stream().filter(SysTenantOrgVo::getIsDefaultOrg).toList();
            if (CollUtil.isNotEmpty(defaultOrg)) {
                currentUserId = defaultOrg.get(0).getUserId();
            } else {
                // 如果用户没有默认组织 则默认登录第一个组织
                currentUserId = tenantOrgVos.get(0).getUserId();
            }
            String clientType = ClientTypeUtil.getClientType(request);
            securityUserInfo = findUserByUserId(currentUserId, clientType);
        }
        // 登录数量检测
        // 如果当前用户未登录，并且此次是登陆操作，需校验登录数量
        Boolean isLogin = OnlineUserUtil.exists(securityUserInfo.getTenantId(), securityUserInfo.getAccountId());
        if (Boolean.FALSE.equals(isLogin) && SecurityCons.DEFAULT_ANT_PATH_REQUEST_MATCHER.matches(request)) {
            tenantExpansionService.checkLoginCount(securityUserInfo, true);
        }
        return securityUserInfo;
    }

    public SecurityUserInfo findUserByUserId(Long userId, String clientType) {
        SecurityUserInfo securityUserInfo = securityUserInfoMapper.findUserByUserId(userId);
        validateUser(securityUserInfo);
        tenantRemovalLoginGuard.check(securityUserInfo.getTenantId());

        String defaultOrgName = securityUserInfo.getOrgName();
        // 登录用户所在的组织
        // 当前组织角色
        List<CurrUserRoleRespVo> currentOrgRoles = securityUserInfo.getRoleList().stream().filter(r ->
                Objects.equals(r.getOrgId(), securityUserInfo.getOrgId())).toList();
        if (CollUtil.isEmpty(currentOrgRoles)) {
            throw new AccountException(AuthErrorCode.E10022, defaultOrgName);
        }
        List<CurrUserMenuRespVo> sysMenus = securityUserInfoMapper.queryUserMenuByUserId(securityUserInfo.getOrgId(), userId);
        if (CollUtil.isEmpty(sysMenus)) {
            throw new AccountException(AuthErrorCode.E10023, defaultOrgName);
        }
        // 设置头像
        SysUserAvatarVo userAvatarVo = sysAccountService.getAvatarByUserId(userId);
        if (Objects.nonNull(userAvatarVo)) {
            securityUserInfo.setUserAvatarPath(userAvatarVo.getAccountAvatarPath());
        }
        securityUserInfo.setRoleList(currentOrgRoles);
        securityUserInfo.setPostList(securityUserInfoMapper.findUserPost(securityUserInfo.getOrgId(), securityUserInfo.getUserId()));
        securityUserInfo.setDeptList(securityUserInfoMapper.findUserDept(securityUserInfo.getOrgId(), securityUserInfo.getUserId()));
        securityUserInfo.setMenuList(sysMenus);
        setSecurityUserInfo(securityUserInfo);
        // 登录终端标识
        securityUserInfo.setClientType(clientType);
        securityUserInfo.setPvName(PvEnum.get(securityUserInfo.getPvId()));
        return securityUserInfo;
    }

    private SysAccount getAndCheckAccount(String username) {
        SysAccount sysAccount = sysAccountService.getByKeyword(username);
        if (null == sysAccount) {
            throw new UsernameNotFoundException("登录账号不存在");
        }
        if (NormalDeleteEnum.DELETED.getKey().equals(sysAccount.getDeleteFlag())) {
            throw new UsernameNotFoundException("登录账号已删除");
        }
        if (NormalDeleteEnum.DELETED.getKey().equals(sysAccount.getAccountStatus())) {
            throw new UsernameNotFoundException("登录账号被禁用");
        }
        return sysAccount;
    }

    private void validateUser(SecurityUserInfo securityUserInfo) {
        if (securityUserInfo == null || Objects.equals(NormalDeleteEnum.DELETED.getKey(), securityUserInfo.getDeleteFlag())) {
            throw new UsernameNotFoundException(AuthErrorCode.USER_NOT_EXIST.getMessage());
        }
        Date currentDate = new Date();
        DateTime currentDateOnly = DateUtil.beginOfDay(currentDate);
        DateTime expirationDateOnly = DateUtil.beginOfDay(securityUserInfo.getExpirationTime());
        if (DateUtil.compare(currentDateOnly, expirationDateOnly) > 0) {
            throw new AccountException(AuthErrorCode.E10018);
        }
        if (securityUserInfo.getTenantStatus() != 0) {
            throw new AccountException(AuthErrorCode.E10019);
        }
        // 判断用户是否被禁用
        if (EnableDisableEnum.DISABLE.getValue() == securityUserInfo.getUserStatus()) {
            throw new AccountException(AuthErrorCode.ACCOUNT_DISABLED.getMessage(), AuthErrorCode.ACCOUNT_DISABLED.getCode());
        }

        // 校验当前用户组织是否被删除或被禁用
        List<CurrUserOrgRespVo> organizations = securityUserInfoMapper.findOrgByUserId(securityUserInfo.getUserId());
        if (CollUtil.isEmpty(organizations)) {
            throw new AccountException(AuthErrorCode.E10020);
        }
        Long orgId = securityUserInfo.getOrgId();
        List<CurrUserOrgRespVo> currentOrg = organizations.stream().filter(o -> Objects.equals(o.getOrgId(), orgId)).toList();
        if (CollUtil.isEmpty(currentOrg)) {
            throw new AccountException(AuthErrorCode.E10021);
        }
        securityUserInfo.setOrgList(organizations);
        // 设置本次登录的组织为默认组织
        securityUserInfo.setOrgId(orgId);
        securityUserInfo.setOrgName(currentOrg.get(0).getOrgName());
        if (RedisUtil.strExistKey(SecCacheKey.ORG_BASE_CURRENCY_PRECHECK_FROZEN + orgId)) {
            throw new AccountException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_PRECHECKING.getMessage(),
                    AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_PRECHECKING.getCode());
        }
        // GGXM-2285：组织本位币切换执行窗口封窗，冻结期禁止该组织登录
        if (Objects.nonNull(orgFrozenChecker) && orgFrozenChecker.isFrozen(orgId)) {
            throw new AccountException("组织本位币切换执行中，暂时无法登录，请稍后再试",
                    AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_FROZEN.getCode());
        }
    }


    public List<SecurityUserInfo> getSecurityUserByUserIds(Set<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return new ArrayList<>();
        }
        return securityUserInfoMapper.getSecurityUserByUserIds(userIds);
    }

    /**
     * 根据Token获取用户信息
     * 用于微服务间的用户认证
     *
     * @param token 访问令牌
     * @return 用户信息
     */
    public SecurityUserInfo getSecurityUserByToken(String token) {
        try {
            // 处理token格式
            if (CharSequenceUtil.isNotBlank(token) && CharSequenceUtil.startWith(token, "Bearer ")) {
                token = token.replace("Bearer ", "");
            }

            // 从Redis缓存中获取用户信息（复用现有的缓存逻辑）
            SecurityUserInfo userInfo = RedisUtil.strGet(SecCacheKey.ACCESS_USER + token);

            if (userInfo == null) {
                throw new AccountException("Token无效或已过期", AuthErrorCode.CERTIFICATE_EXPIRE.getCode());
            }

            tenantRemovalLoginGuard.check(userInfo.getTenantId());
            return userInfo;
        } catch (Exception e) {
            log.error("通过Token获取用户信息失败", e);
            throw new AccountException("Token验证失败或已过期", AuthErrorCode.CERTIFICATE_EXPIRE.getCode());
        }
    }

    /**
     * 根据Token获取用户信息
     *
     * @param token 访问令牌
     * @return 简单用户信息
     */
    public SimpleUserInfo getSimpleUserInfoByToken(String token) {
        try {
            // 处理token格式
            if (CharSequenceUtil.isNotBlank(token) && CharSequenceUtil.startWith(token, "Bearer ")) {
                token = token.replace("Bearer ", "");
            }

            // 从Redis缓存中获取用户信息（复用现有的缓存逻辑）
            SimpleUserInfo userInfo = RedisUtil.strGet(SecCacheKey.SIMPLE_USER + token);

            if (userInfo == null) {
                throw new AccountException("Token无效或已过期", AuthErrorCode.CERTIFICATE_EXPIRE.getCode());
            }

            tenantRemovalLoginGuard.check(userInfo.getTenantId());
            return userInfo;
        } catch (Exception e) {
            log.error("通过Token获取用户信息失败", e);
            throw new AccountException("Token验证失败或已过期", AuthErrorCode.CERTIFICATE_EXPIRE.getCode());
        }
    }

}
