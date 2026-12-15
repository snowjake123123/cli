package com.huake.erp.security.model;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ArrayUtil;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.vo.SecurityCurrentUser;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.RoleTypeEnum;
import com.huake.erp.user.vo.resp.CurrUserDeptRespVo;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import com.huake.erp.user.vo.resp.CurrUserOrgRespVo;
import com.huake.erp.user.vo.resp.CurrUserPostRespVo;
import com.huake.erp.user.vo.resp.CurrUserRoleRespVo;
import com.huake.erp.user.vo.resp.SysTenantOrgVo;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;


/**
 * @author zhouyang
 * @since 2022-12-06
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@ToString
public class SecurityUserInfo extends SysUser implements UserDetails {
    @Serial
    private static final long serialVersionUID = 1L;
    private Set<CustomGrantedAuthority> authorities;
    private boolean accountNonExpired = true;
    private boolean accountNonLocked = true;
    private boolean credentialsNonExpired = true;
    private boolean enabled = true;
    private String username;
    private String adminName;
    private String accessToken;

    /**
     * 登录签发时的组织本位币会话版本；切换开始后旧版本必须重新登录。
     */
    private String baseCurrencySessionVersion;

    // ###################################### 登录账号相关字段 start ####################################################

    private Long accountId;
    private String idCardNumber;
    private Integer idCardSex;
    private Date birthdayDate;
    private Integer calendarType;
    private String password;
    private String accountPhone;
    private String accountEmail;
    private Long userAvatar;
    private String userAvatarPath;
    private Boolean isDefaultPwd = true;
    private String orgName;
    private Integer accountSource;
    private String lang;

    // ###################################### 登录账号相关字段 end  ####################################################

    /**
     * 账号所在的所有租户组织
     */
    private List<SysTenantOrgVo> tenantOrgVos;
    private List<CurrUserOrgRespVo> orgList;
    private List<CurrUserDeptRespVo> deptList;
    private List<CurrUserPostRespVo> postList;
    private List<CurrUserRoleRespVo> roleList;
    private List<CurrUserMenuRespVo> menuList;
    private SecurityUserInfo originalUser;
    private int tenantStatus;
    private Boolean isTenantAdmin = false;
    private Date expirationTime;
    private Long pvId;
    private String pvName;
    private String softwareVersion;
    private String tenantAccount;
    private Integer tenantUserCount;
    // 登录类型 web mobile
    private String clientType;


    /**
     * 判断当前登录人是否拥有组织总经理角色
     *
     * @return 返回是否是组织管理
     */
    public boolean isOrgGeneralManager() {
        if (ArrayUtil.isEmpty(this.roleList)) {
            return false;
        } else {
            List<Integer> roleTypes =
                    this.roleList.stream().filter(r -> Objects.nonNull(r.getRoleType())
                            && Objects.equals(r.getOrgId(), this.getOrgId())).map(CurrUserRoleRespVo::getRoleType).toList();
            return roleTypes.stream().anyMatch(t ->
                    Objects.equals(RoleTypeEnum.GENERAL_MANAGER.getRoleType(), t));
        }
    }

    /**
     * 是否基础版本
     */
    public boolean isBaseVersion() {
        return Objects.equals(PvEnum.SAAS_BASE.getValue(), this.pvId);
    }

    /**
     * 获取当前登录用户信息
     *
     * @return 当前登录用户信息
     */
    public SecurityCurrentUser getCurrentUser() {
        SecurityCurrentUser currentUser = new SecurityCurrentUser();
        currentUser.setUserId(this.getUserId());
        currentUser.setRealName(this.getRealName());
        List<com.huake.erp.model.base.vo.CurrUserRoleRespVo> currUserRoleRespVoList =
                BeanUtil.copyToList(this.roleList, com.huake.erp.model.base.vo.CurrUserRoleRespVo.class);
        currentUser.setRoleList(currUserRoleRespVoList);
        if (originalUser != null) {
            currentUser.setOriginalUserId(originalUser.getUserId());
            currentUser.setOriginalRealName(originalUser.getRealName());
        }
        currentUser.setOrgId(this.getOrgId());
        currentUser.setTenantId(this.getTenantId());
        return currentUser;
    }

    public static SecurityUserInfo build(Long tenantId, Long orgId, Long userId) {
        SecurityUserInfo userInfo = new SecurityUserInfo();
        userInfo.setUserId(userId);
        userInfo.setTenantId(tenantId);
        userInfo.setOrgId(orgId);
        return userInfo;
    }

    public static SecurityUserInfo build(Long tenantId, Long orgId) {
        return build(tenantId, orgId, null);
    }


}
