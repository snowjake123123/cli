package com.huake.erp.common.tools.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ReflectUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import org.apache.commons.lang3.time.DateUtils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 入参工具类
 *
 * @author wangkai
 * @since 2023-05-11
 */
public final class ReqParamUtil {

    private ReqParamUtil() {
    }

    /**
     * 开始日期
     */
    private static final String START_TIME = "startTime";
    /**
     * 结束日期
     */
    private static final String END_TIME = "endTime";
    /**
     * 关键字属性名
     */
    private static final String KEYWORD_NAME = "keyword";
    /**
     * 关键字匹配字段属性名
     */
    private static final String KEYWORD_PROPERTY_NAME = "keywordProperties";

    /**
     * 排序字段属性名
     */
    private static final String SORT_NAME = "sort";

    /**
     * 排序方式属性名
     */
    private static final String ORDER_NAME = "order";

    /**
     * 排序方式 ASC-升序 DESC-降序
     */
    private static final List<String> ORDER_LIST = Arrays.asList("ASC", "DESC");

    /**
     * 排序方式 0-升序 1-降序
     */
    private static final List<Integer> ORDER_INT_LIST = Arrays.asList(0, 1);

    /**
     * 全部格式化
     *
     * @param param       入参
     * @param returnClazz 返回参数
     * @param <T>         泛型
     */
    public static <T> void format(T param, Class<?> returnClazz) {
        formatDateRange(param);
        formatKeyword(param, returnClazz);
        formatSort(param, returnClazz);
    }

    /**
     * 格式化结束日期
     *
     * @param param 入参
     * @param <T>   泛型
     */
    public static <T> void formatDateRange(T param) {
        if (!ReflectUtil.hasField(param.getClass(), START_TIME)
                || !ReflectUtil.hasField(param.getClass(), END_TIME)) {
            return;
        }
        Object startTimeObj = ReflectUtil.getFieldValue(param, START_TIME);
        if (Objects.isNull(startTimeObj)) {
            return;
        }
        Date startTime = (Date) startTimeObj;
        Object endTimeObj = ReflectUtil.getFieldValue(param, END_TIME);
        Date endTime;
        if (Objects.isNull(endTimeObj)) {
            endTime = startTime;
        } else {
            endTime = (Date) endTimeObj;
        }
        endTime = DateUtils.addDays(endTime, NumberConstants.INTEGER_ONE);
        Field endTimeField = ReflectUtil.getField(param.getClass(), END_TIME);
        // 使用 ReflectUtil 设置字段为可访问
        ReflectUtil.setAccessible(endTimeField);
        // 使用 ReflectUtil 设置字段值为 null
        ReflectUtil.setFieldValue(param, endTimeField, endTime);
    }

    /**
     * 格式化关键字模糊匹配字段名
     *
     * @param param       入参
     * @param returnClazz 返回参数
     * @param <T>         泛型
     */
    public static <T> void formatKeyword(T param, Class<?> returnClazz) {
        if (!ReflectUtil.hasField(param.getClass(), KEYWORD_PROPERTY_NAME)
                || !ReflectUtil.hasField(param.getClass(), KEYWORD_NAME)) {
            // 入参不含模糊匹配字段，不进行格式化
            return;
        }
        // 关键字匹配字段List数据
        List<String> keywordPropertyValues = getKeywordPropertyFieldValue(param);
        if (CollUtil.isEmpty(keywordPropertyValues)) {
            // 关键字匹配字段List数据为空，不进行格式化
            return;
        }
        List<String> hasNotFields = new ArrayList<>();
        for (int i = 0; i < keywordPropertyValues.size(); i++) {
            String property = keywordPropertyValues.get(i);
            if (!ReflectUtil.hasField(returnClazz, property)) {
                hasNotFields.add(property);
                continue;
            }
            keywordPropertyValues.set(i, CharSequenceUtil.toUnderlineCase(property));
        }
        if (CollUtil.isNotEmpty(hasNotFields)) {
            throw new ServiceException(CommonErrorCode.KEYWORD_MATCHING_FIELD_ERROR,
                    CollUtil.join(hasNotFields, StrPool.COMMA));
        }
        Field keywordPropertyField = ReflectUtil.getField(param.getClass(), KEYWORD_PROPERTY_NAME);
        // 使用 ReflectUtil 设置字段为可访问
        ReflectUtil.setAccessible(keywordPropertyField);
        // 使用 ReflectUtil 设置字段值为 null
        ReflectUtil.setFieldValue(param, keywordPropertyField, keywordPropertyValues);
    }

    /**
     * 获取 关键字模糊匹配字段List数据
     *
     * @param param 入参
     * @param <T>   泛型
     * @return 匹配字段List数据
     */
    private static <T> List<String> getKeywordPropertyFieldValue(T param) {
        Object keywordPropertyFieldValueObj = ReflectUtil.getFieldValue(param, KEYWORD_PROPERTY_NAME);
        if (keywordPropertyFieldValueObj instanceof List) {
            List<?> keywordList = (List<?>) keywordPropertyFieldValueObj;
            List<String> keywordPropertyValues = new ArrayList<>();
            for (Object obj : keywordList) {
                if (obj instanceof String) {
                    keywordPropertyValues.add((String) obj);
                }
            }
            return keywordPropertyValues;
        }
        return new ArrayList<>();
    }

    /**
     * 格式化排序参数
     * 防SQL注入
     *
     * @param param       入参
     * @param returnClazz 返回参数
     */
    public static <T> void formatSort(T param, Class<?> returnClazz) {
        if (noFormatSort(param, returnClazz)) {
            // 无需格式化
            return;
        }
        // 排序字段名 - 驼峰转下划线
        setSortUnderlineCase(param);

        // 排序方式
        Field orderField = ReflectUtil.getField(param.getClass(), ORDER_NAME);
        if (String.class.isAssignableFrom(orderField.getType())) {
            String orderType = (String) ReflectUtil.getFieldValue(param, ORDER_NAME);
            if (CharSequenceUtil.isNotBlank(orderType) && !ORDER_LIST.contains(orderType.toUpperCase())) {
                throw new ServiceException(CommonErrorCode.SORTING_ERROR_NON_EXISTENT_SORTING_METHOD, orderType);
            }
        } else if (Integer.class.isAssignableFrom(orderField.getType())
                || int.class.isAssignableFrom(orderField.getType())) {
            Integer orderType = (Integer) ReflectUtil.getFieldValue(param, ORDER_NAME);
            if (orderType != null && !ORDER_INT_LIST.contains(orderType)) {
                throw new ServiceException(CommonErrorCode.SORTING_ERROR_NON_EXISTENT_SORTING_METHOD, orderType);
            }
        }
    }

    /**
     * 校验是否需格式化
     *
     * @param param       入参
     * @param returnClazz 返回参数
     * @return true-否 false-是
     */
    private static <T> boolean noFormatSort(T param, Class<?> returnClazz) {
        if (!ReflectUtil.hasField(param.getClass(), SORT_NAME)
                || !ReflectUtil.hasField(param.getClass(), ORDER_NAME)) {
            // 入参不含排序字段，不进行格式化
            return true;
        }
        // 排序字段名
        String sortFieldName = (String) ReflectUtil.getFieldValue(param, SORT_NAME);
        if (CharSequenceUtil.isEmpty(sortFieldName)) {
            // 排序字段为空，不进行格式化
            return true;
        }
        if (!ReflectUtil.hasField(returnClazz, sortFieldName)) {
            // 排序字段不在返回字段中
            throw new ServiceException(CommonErrorCode.SORTING_ERROR_NON_EXISTENT_SORTING_METHOD, sortFieldName);
        }
        return false;
    }

    /**
     * 将驼峰转下划线
     *
     * @param param 入参
     * @param <T>   泛型
     */
    private static <T> void setSortUnderlineCase(T param) {
        String sortFieldName = (String) ReflectUtil.getFieldValue(param, SORT_NAME);
        Field sortField = ReflectUtil.getField(param.getClass(), SORT_NAME);
        // 使用 ReflectUtil 设置字段为可访问
        ReflectUtil.setAccessible(sortField);
        // 使用 ReflectUtil 设置字段值为 null
        ReflectUtil.setFieldValue(param, sortField, CharSequenceUtil.toUnderlineCase(sortFieldName));
    }
}
