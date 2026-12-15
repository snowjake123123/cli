package com.huake.erp.user.aspect;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.annotation.DataEsScope;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.lucene.search.join.ScoreMode;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 处理类
 *
 * @author heyangyang
 * @since 2024-05-30
 */
@Slf4j
@Aspect
@Component
public class DataEsScopeAspect {


    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;

    /**
     * 切入前
     *
     * @param point 切点
     */
    @Before("@annotation(dataEsScope)")
    public void doBefore(JoinPoint point, DataEsScope dataEsScope) {
        String nestTable = getAnnotationValue(point, dataEsScope.nestTable());
        String tableColumn = getAnnotationValue(point, dataEsScope.tableColumn());
        BoolQueryBuilder builder = getQueryBuilders(point, dataEsScope.builderName());
        if (Objects.isNull(builder) || StringUtils.isAllBlank(nestTable, tableColumn)) {
            return;
        }

        // 获取当前的用户
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(user) || user.isOrgGeneralManager()) {
            return;
        }

        // 获取范围用户id集合
        HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
        String menuKey = request.getHeader(CommonConstants.MENU_KEY);
        Set<Long> userIds = new HashSet<>(roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey));

        // 没有id 获取 存在0 表示全部信息
        if (CollUtil.isEmpty(userIds) || userIds.contains(NumberConstants.LONG_ZERO)) {
            return;
        }

        // 需要切套查询
        if (StringUtils.isNotBlank(nestTable)) {
            builder.filter(QueryBuilders.nestedQuery(nestTable,
                    QueryBuilders.termsQuery(tableColumn, userIds),
                    ScoreMode.None)
            );
        } else {
            // 无需嵌套查询
            builder.filter(QueryBuilders.termsQuery(tableColumn, userIds));
        }
    }

    /**
     * 获取注解中传递的动态参数的参数值
     *
     * @param joinPoint
     * @param name
     * @return
     */
    public String getAnnotationValue(JoinPoint joinPoint, String name) {
        // 获取方法中所有的参数
        Map<String, Object> params = getParams(joinPoint);
        // 参数是否是动态的:#{paramName}
        // 是否是复杂的参数类型:对象.参数名
        if (name.contains(".")) {
            String[] split = name.split("\\.");
            // 获取方法中对象的内容
            Object object = getValue(params, split[0]);
            // 转换为JsonObject
            JSONObject jsonObject = JSONObject.parseObject(object.toString());

            // 获取值
            Object o = jsonObject.get(split[1]);
            return String.valueOf(o);
        }
        // 简单的动态参数直接返回
        return String.valueOf(getValue(params, name));
    }

    /**
     * 根据参数名返回对应的值
     *
     * @param map
     * @param paramName
     * @return
     */
    public Object getValue(Map<String, Object> map, String paramName) {
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (entry.getKey().equals(paramName)) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * 获取QueryBuilders
     *
     * @param point       切面
     * @param builderName builder名称
     * @return
     */
    private BoolQueryBuilder getQueryBuilders(JoinPoint point, String builderName) {
        Map<String, Object> params = getParams(point);
        if (params.containsKey(builderName)) {
            return (BoolQueryBuilder) params.get(builderName);
        }
        return null;
    }

    /**
     * 获取方法的参数名和值
     *
     * @param joinPoint
     * @return
     */
    public Map<String, Object> getParams(JoinPoint joinPoint) {
        Map<String, Object> params = new HashMap<>(8);
        Object[] args = joinPoint.getArgs();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String[] names = signature.getParameterNames();
        for (int i = 0; i < args.length; i++) {
            params.put(names[i], args[i]);
        }
        return params;
    }

}
