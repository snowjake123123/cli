package com.huake.erp.user.config;

import cn.hutool.crypto.digest.DigestUtil;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * @author wangkai
 * Key生成策略：方法入参
 */
@Slf4j
@Component
public class NormalKeyGenerator implements KeyGenerator {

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
        return KeyGeneratorUtil.getOrg() + ":" + DigestUtil.md5Hex(builder.toString());
    }
}
