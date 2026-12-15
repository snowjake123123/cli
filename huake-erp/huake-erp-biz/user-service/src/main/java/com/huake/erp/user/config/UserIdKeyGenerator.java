package com.huake.erp.user.config;

import cn.hutool.crypto.digest.DigestUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * @author wangkai
 * Key生成策略：方法入参 + 用户ID
 */
@Slf4j
@Component
public class UserIdKeyGenerator implements KeyGenerator {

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
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        builder.append(".").append(currentUser.getUserId());
        String key = KeyGeneratorUtil.getOrg() + ":" + DigestUtil.md5Hex(builder.toString());
        return key;
    }
}
