package com.huake.erp.user.config;

import cn.hutool.crypto.digest.DigestUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * @author wangkai
 * Key生成策略：用户ID
 */
@Slf4j
@Component
public class UserIdSimpleKeyGenerator implements KeyGenerator {

    @NotNull
    @Override
    public Object generate(Object target, Method method, Object... params) {
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        StringBuilder builder = new StringBuilder();
        builder.append(currentUser.getUserId());
        return KeyGeneratorUtil.getOrg() + ":" + DigestUtil.md5Hex(builder.toString());
    }
}
