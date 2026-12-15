package com.huake.erp.user.config;

import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author wangkai
 * Key生成策略：参数+数据权限
 */
@Slf4j
@Component
public class DataScopeKeyGenerator implements KeyGenerator {

    @NotNull
    @Override
    public Object generate(Object target, Method method, Object... params) {
        StringBuilder builder = new StringBuilder();
        if (params.length > 0) {
            //参数信息
            String paramInfo = Arrays.toString(params);
            if (!"[]".equals(paramInfo.replace(" ", ""))) {
                //参数信息不为空字符串
                builder.append(Arrays.toString(params));
            }
        }
        builder.append("[").append(getUserDataScopeKey()).append("]");
        log.debug("DataScopeKeyGenerator -> {}", builder);
        return KeyGeneratorUtil.getOrg() + ":" + DigestUtil.md5Hex(builder.toString());
    }

    public String getUserDataScopeKey() {
        // 获取当前的用户
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        if (Objects.isNull(currentUser) || Objects.isNull(currentUser.getUserId())) {
            return "";
        }
        if (currentUser.getIsTenantAdmin() || currentUser.isOrgGeneralManager()) {
            return "";
        }
        SysRoleDataPermissionService sysRoleDataPermissionService = SpringUtil.getBean("sysRoleDataPermissionService");
        HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
        String menuKey = request.getHeader(CommonConstants.MENU_KEY);
        Set<Long> userIds = sysRoleDataPermissionService.getCurrentUserAuthScopeUser(currentUser, menuKey);
        return userIds.stream().map(String::valueOf).collect(Collectors.joining(","));
    }
}
