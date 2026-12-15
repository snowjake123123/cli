package com.huake.erp.common.tools.util;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ReflectUtil;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 实体更新工具类型
 *
 * @author heyangyang
 * @since 2026-03-03
 */
@Slf4j
public class EntityPartialUpdateUtil {

    private static final List<String> DATE_FORMATS = Arrays.asList(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
            "yyyy/MM/dd HH:mm:ss",
            "yyyy/MM/dd"
    );

    // 东八区时区
    private static final ZoneId CHINA_ZONE_ID = ZoneId.of("Asia/Shanghai");

    /**
     * 局部更新禁止触碰的服务端维护字段：组织/租户归属与审计字段。
     * 这些字段不允许通过 fieldMap 局部更新，防止把归属列置空或被越权改写
     * （如编辑询价单时把 org_id/tenant_id 置 NULL，导致后续权限校验报错）。
     */
    private static final List<String> SERVER_MANAGED_FIELDS = Arrays.asList(
            "orgId", "tenantId", "createTime", "updateTime");

    /**
     * 构建 UpdateWrapper，自动处理日期类型转换
     */
    public static <T> UpdateWrapper<T> buildUpdateWrapper(
            Class<T> entityClass,
            Long id,
            Map<String, Object> fieldMap) {

        UpdateWrapper<T> updateWrapper = new UpdateWrapper<>();

        for (Map.Entry<String, Object> entry : fieldMap.entrySet()) {
            Object value = entry.getValue();

            // 服务端维护字段（组织/租户/审计）禁止通过局部更新修改
            if (SERVER_MANAGED_FIELDS.contains(entry.getKey())) {
                log.warn("局部更新忽略服务端维护字段：entityClass={}, field={}", entityClass.getSimpleName(), entry.getKey());
                continue;
            }

            // 检查属性名称是否存在，不存在则跳过
            Field field = ReflectUtil.getField(entityClass, entry.getKey());
            if (field == null) {
                continue;
            }

            // 获取数据库字段名（优先使用@TableField(exist = false) 则不更新）
            TableField tableFieldAnnotation = field.getAnnotation(TableField.class);
            if (tableFieldAnnotation != null && !tableFieldAnnotation.exist()) {
                continue;
            }

            // 更新策略为 NEVER 的字段由服务端维护，禁止通过局部更新修改，避免把 NOT NULL 字段置空
            if (tableFieldAnnotation != null && tableFieldAnnotation.updateStrategy() == FieldStrategy.NEVER) {
                continue;
            }

            // 获取数据库字段名（优先使用@TableField 注解的值）
            String columnName = getColumnName(field);

            // 判断字段类型并进行相应处理
            Object processedValue = processFieldValue(entityClass, entry.getKey(), value);
            updateWrapper.set(columnName, processedValue);
        }

        // 添加主键条件
        String idFieldName = ColumnUtil.getSuperPkId(entityClass);
        updateWrapper.eq(idFieldName, id);

        return updateWrapper;
    }

    /**
     * 获取数据库字段名
     * 优先使用@TableField 注解的 value 值，如果没有则使用驼峰转下划线
     *
     * @param field 反射字段
     * @return 数据库字段名
     */
    private static String getColumnName(Field field) {
        TableField tableFieldAnnotation = field.getAnnotation(TableField.class);

        // 如果有@TableField 注解且指定了 value，则使用注解的值
        if (tableFieldAnnotation != null && CharSequenceUtil.isNotBlank(tableFieldAnnotation.value())) {
            return tableFieldAnnotation.value();
        }

        // 否则使用驼峰转下划线
        return CharSequenceUtil.toUnderlineCase(field.getName());
    }

    /**
     * 处理字段值，进行类型转换
     */
    private static <T> Object processFieldValue(Class<T> entityClass, String fieldName, Object value) {
        try {
            // 获取实体类的字段
            Field field = ReflectUtil.getField(entityClass, fieldName);
            if (field == null) {
                return value;
            }

            Class<?> fieldType = field.getType();

            // 如果是日期类型且当前值是字符串，进行转换
            if (isDateType(fieldType) && value instanceof String) {
                return parseDate((String) value);
            }

            return value;
        } catch (Exception e) {
            log.warn("处理字段值失败：fieldName={}, value={}", fieldName, value, e);
            return value;
        }
    }

    /**
     * 判断是否为日期类型
     */
    private static boolean isDateType(Class<?> clazz) {
        return Date.class.isAssignableFrom(clazz) ||
                LocalDateTime.class.isAssignableFrom(clazz) ||
                LocalDate.class.isAssignableFrom(clazz);
    }

    /**
     * 解析日期字符串
     */
    private static Date parseDate(String dateStr) {
        if (CharSequenceUtil.isBlank(dateStr)) {
            return null;
        }

        // 尝试多种日期格式，并指定东八区时区
        for (String pattern : DATE_FORMATS) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern);
                sdf.setTimeZone(java.util.TimeZone.getTimeZone(CHINA_ZONE_ID));
                return sdf.parse(dateStr);
            } catch (ParseException e) {
                // 继续尝试下一个格式
            }
        }

        // 如果都不匹配，使用 Hutool 的智能解析，并指定东八区时区
        try {
            return DateUtil.parse(dateStr).toJdkDate();
        } catch (Exception e) {
            log.warn("日期解析失败：dateStr={}", dateStr, e);
            return null;
        }
    }
}
