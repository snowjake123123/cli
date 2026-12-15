package com.huake.erp.common.aspect;


import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 查询参数处理 注入当前登录人组织id
 *
 * @author xiaokang
 * @since 2023-08-11
 */
@Slf4j
@Aspect
@Component
public class SearchParamAspect {

    /**
     * aop
     */
    @Pointcut("execution(public * com.huake.erp.*.controller..*.*(..))")
    public void requestServer() {
    }


    /**
     * 切入前
     *
     * @param point 切点
     */
    @Before("requestServer()")
    public void doBefore(JoinPoint point) {
        List<Object> objects = Arrays.stream(point.getArgs())
                .filter(v -> Objects.nonNull(v) && v instanceof KeywordVo).toList();
        if (CollUtil.isEmpty(objects)) {
            return;
        }
        // 获取当前的用户
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        if (Objects.isNull(currentUser)) {
            return;
        }
        for (Object o : objects) {
            KeywordVo keywordVo = (KeywordVo) o;
            if (Objects.nonNull(keywordVo.getOrgId()) && !CommonConstants.ZERO_LONG.equals(keywordVo.getOrgId())) {
                // 如果前端设置过orgId 则忽略
                continue;
            }
            keywordVo.setOrgId(currentUser.getOrgId());
        }
    }


}

