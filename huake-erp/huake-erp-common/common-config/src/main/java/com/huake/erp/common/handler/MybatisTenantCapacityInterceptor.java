package com.huake.erp.common.handler;

import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import com.baomidou.mybatisplus.extension.service.IService;
import com.google.common.collect.Lists;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.AccountException;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.user.entity.SysTenantExpansion;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
public class MybatisTenantCapacityInterceptor implements InnerInterceptor {
    // 匹配SQL中tenant_id = ? 或 tenant_id='xxx' 等模式的正则表达式
    private static final Pattern TENANT_ID_PATTERN = Pattern.compile("tenant_id\\s*=\\s*(\\?|'[^']+')", Pattern.CASE_INSENSITIVE);
    private static final String TENANT_ID_FIELD = "tenantId";
    private static final List<String> WHITE_LIST = Lists.newArrayList("message_info", "message_jump", "message_record");

    @Override
    public boolean willDoUpdate(Executor executor, MappedStatement ms, Object parameter) {
        // 获取sql
        BoundSql boundSql = ms.getBoundSql(parameter);
        log.debug("SQL: {}", boundSql.getSql());
        // 判断SQL类型
        SqlCommandType commandType = ms.getSqlCommandType();
        // 只处理insert操作
        if (!SqlCommandType.INSERT.equals(commandType)) {
            return true;
        }
        // 添加白名单列表
        if (WHITE_LIST.stream().anyMatch(tableName -> boundSql.getSql().toLowerCase().contains(tableName))) {
            return true;
        }
        // 获取租户ID
        Long tenantId = extractTenantId(parameter, boundSql);
        if (Objects.nonNull(tenantId) && isOverCapacity(tenantId)) {
            throw new TenantCapacityException(CommonErrorCode.TENANT_SQL_CAPACITY_OVER_LIMIT.getMessage());
        }
        return true;
    }

    /**
     * 租户存储空间是否已满（写库拦截和文件上传共用这一处判断）
     *
     * @param tenantId 租户
     * @return 是否已满
     */
    public static boolean isOverCapacity(Long tenantId) {
        String key = RedisDataKeyEnum.TENANT_CAPACITY_IS_OVER.getKeyTemp() + ":" + tenantId;
        Object isOverCapacityObject = RedisUtil.strGet(key);
        if (Objects.nonNull(isOverCapacityObject)) {
            // 兼容裸字符串/布尔等不同写入格式，避免强转 ClassCastException 拖垮正常写库
            if (isOverCapacityObject instanceof Boolean) {
                return (Boolean) isOverCapacityObject;
            }
            if (isOverCapacityObject instanceof String) {
                return Boolean.parseBoolean((String) isOverCapacityObject);
            }
            return Boolean.parseBoolean(String.valueOf(isOverCapacityObject));
        } else {
            IService sysTenantExpansionService;
            try {
                sysTenantExpansionService = SpringUtil.getBean("sysTenantExpansionService");
            } catch (Exception e) {
                // todo 临时方案 如果找不到Bean 说明是微服务调用的 暂不统计微服务容量
                return false;
            }
            SysTenantExpansion tenantExpansion = ReflectUtil.invoke(sysTenantExpansionService, "selectUsedCapacityByTenantId", tenantId);
            if (Objects.isNull(tenantExpansion)) {
                // 查无租户容量记录（如全局历史迁移批次以 tenantId=0 写库）：无约束数据，直接放行。
                RedisUtil.strSet(key, Boolean.FALSE);
                return false;
            }
            BigDecimal initialCapacityGb = tenantExpansion.getInitialCapacityGb();
            BigDecimal initialCapacityMb = initialCapacityGb.multiply(new BigDecimal("1024"));
            boolean isOverCapacity = tenantExpansion.getUsedCapacityMb().compareTo(initialCapacityMb) >= 0;
            RedisUtil.strSet(key, isOverCapacity);
            return isOverCapacity;
        }
    }

    private Long extractTenantId(Object parameter, BoundSql boundSql) {
        Long tenantId = null;
        // 1.优先从user中获取
        try {
            SysUser user = SecurityUtil.getUser();
            if (Objects.isNull(user)) {
                // 2. 优先从参数对象中通过反射获取
                tenantId = getTenantIdFromParameter(parameter);
                // 3. 如果参数中获取不到，则从SQL中提取
                if (Objects.isNull(tenantId)) {
                    tenantId = getTenantIdFromSql(boundSql);
                }
            } else {
                tenantId = user.getTenantId();
            }
        } catch (Exception ex) {
            if (ex instanceof AccountException) {
                // 2. 优先从参数对象中通过反射获取
                tenantId = getTenantIdFromParameter(parameter);
                // 3. 如果参数中获取不到，则从SQL中提取
                if (Objects.isNull(tenantId)) {
                    tenantId = getTenantIdFromSql(boundSql);
                }
            } else {
                log.error("获取租户信息错误：{}", ex.getMessage());
                throw new ServiceException(CommonErrorCode.TENANT_INFORMATION_ERROR);
            }
        }
        return tenantId;
    }

    private Long getTenantIdFromParameter(Object parameter) {
        if (Objects.isNull(parameter)) {
            return null;
        }
        // 处理Map类型参数
        if (parameter instanceof Map) {
            return extractFromMap((Map<?, ?>) parameter);
        }
        // 处理实体类参数
        return extractFromEntity(parameter, parameter.getClass());
    }

    /**
     * 从Collection（如List）中提取tenantId
     */
    private Long extractFromCollection(Collection<?> collection) {
        for (Object element : collection) {
            if (element != null) {
                // 递归处理集合中的每个元素（可能是实体、Map、甚至嵌套集合）
                Long tenantId = getTenantIdFromParameter(element);
                if (tenantId != null) {
                    return tenantId;
                }
            }
        }
        return null;
    }

    /**
     * 从Map参数中提取tenantId
     */
    private Long extractFromMap(Map<?, ?> paramMap) {
        // 尝试直接获取key为tenantId的值
        if (paramMap.containsKey(TENANT_ID_FIELD)) {
            Object value = paramMap.get(TENANT_ID_FIELD);
            return value != null ? (Long) value : null;
        }

        // 遍历Map中的值，检查是否有包含tenantId字段的对象
        for (Object value : paramMap.values()) {
            if (value != null) {
                Long tenantId = extractFromEntity(value, value.getClass());
                if (tenantId != null) {
                    return tenantId;
                }
            }
        }
        return null;
    }

    /**
     * 从实体类中反射提取tenantId
     */
    private Long extractFromEntity(Object entity, Class<?> clazz) {
        // 递归检查父类
        while (clazz != null && clazz != Object.class) {
            try {
                // 查找名为tenantId的字段
                Field field = clazz.getDeclaredField(TENANT_ID_FIELD);
                field.setAccessible(true);
                Object value = field.get(entity);
                return value != null ? (Long) value : null;
            } catch (NoSuchFieldException e) {
                // 没有该字段则检查父类
                clazz = clazz.getSuperclass();
            } catch (IllegalAccessException e) {
                log.error("反射获取tenantId失败: " + e);
                return null;
            }
        }
        return null;
    }

    /**
     * 从SQL语句中提取tenantId
     */
    private Long getTenantIdFromSql(BoundSql boundSql) {
        String sql = boundSql.getSql();
        Matcher matcher = TENANT_ID_PATTERN.matcher(sql);
        if (matcher.find()) {
            String tenantPart = matcher.group(1).trim();
            // 如果是占位符?，则从参数中获取
            if (!"?".equals(tenantPart)) {
                return Long.parseLong(tenantPart);
            }
        }
        return null;
    }
}
