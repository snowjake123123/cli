package com.huake.erp.business.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.vo.ImportResult;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.validator.HibernateValidator;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 数据校验工具类
 *
 * @author heyangyang
 * @since 2023-10-09
 */
@Slf4j
public final class ValidatorUtil {

    private ValidatorUtil() {

    }

    /**
     * 获取第一个验证失败的错误消息
     */
    private static final Validator VALIDATOR_FAST = Validation.byProvider(HibernateValidator.class)
            .configure().failFast(true).buildValidatorFactory().getValidator();
    /**
     * 获取第一个验证失败的错误消息
     */
    private static final Validator VALIDATOR_ALL = Validation.byProvider(HibernateValidator.class)
            .configure().buildValidatorFactory().getValidator();

    /**
     * 校验遇到第一个不合法的字段直接返回不合法字段，后续字段不再校验
     *
     * @param list 参数
     * @return 错误信息
     */
    public static <T> String validateListFast(List<T> list) {
        for (T t : list) {
            Set<String> errorSet = validateFast(t);
            if (CollUtil.isNotEmpty(errorSet)) {
                Optional<String> present = errorSet.stream().findFirst();
                if (present.isPresent()) {
                    String result = present.get();
                    Field[] fields = ReflectUtil.getFields(t.getClass(), field -> field.isAnnotationPresent(FieldName.class));
                    if (CollUtil.isNotEmpty(Arrays.asList(fields))) {
                        StringBuilder sb = new StringBuilder();
                        Field field = fields[0];
                        FieldName fieldName = field.getAnnotation(FieldName.class);
                        String codeName = fieldName.value();
                        Object codeVal = BeanUtil.getFieldValue(t, field.getName());
                        if (Objects.nonNull(codeVal) && CharSequenceUtil.isNotBlank(codeVal.toString())) {
                            sb.append(codeName).append("为").append(codeVal).append("的数据中").append(result);
                            return sb.toString();
                        }
                    }
                    return result;
                }
            }
        }
        return null;
    }

    /**
     * 校验遇到第一个不合法的字段直接返回不合法字段，后续字段不再校验
     *
     * @param t 校验的对象
     * @return 异常信息
     */
    public static <T> Set<String> validateFast(T t) {
        Set<ConstraintViolation<T>> validateResult = VALIDATOR_FAST.validate(t);
        if (CollUtil.isNotEmpty(validateResult)) {
            return validateResult.stream().map(ConstraintViolation::getMessage).collect(Collectors.toSet());
        }
        return Collections.emptySet();
    }

    /**
     * 校验
     *
     * @param t 校验的对象
     * @return 异常信息
     */
    public static <T> List<ImportResult> validate(T t) {
        Set<ConstraintViolation<T>> validateResult = VALIDATOR_ALL.validate(t);
        if (CollUtil.isNotEmpty(validateResult)) {
            I18nConverter i18nConverter = SpringUtil.getBean(I18nConverter.class);
            Locale locale = UserLocaleContextHolder.getLocale();
            return CollUtil.trans(validateResult, v -> {
                String message = v.getMessage().replace("{", "").replace("}", "");
                String i18nMsgTemplate = i18nConverter.convertConstant(message, locale);
                // 3. 提取校验注解的参数（核心：获取min/max/value等动态参数）
                // 第一步：获取注解的只读参数Map
                Map<String, Object> readOnlyParams = v.getConstraintDescriptor().getAttributes();
                // 第二步：创建新的可修改Map，并复制原有参数
                Map<String, Object> params = new HashMap<>(readOnlyParams);
                // 第三步：安全添加自定义参数（不再触发UnsupportedOperationException）
                params.put("invalidValue", v.getInvalidValue());

                // 关键：手动映射注解属性名到模板占位符名
                // 适配 @Min/@Max：将 "value" 映射为 "min"/"max"
                String annotationType = v.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName();
                if (annotationType.equals("Min")) {
                    params.put("min", params.get("value"));
                } else if (annotationType.equals("Max")) {
                    params.put("max", params.get("value"));
                } else if (annotationType.equals("Size")) {
                    // Size 本身就有 min/max，无需额外处理
                    log.info("Size 本身就有 min/max，无需额外处理");
                }

                // 4. 替换模板中的占位符
                // 4. 替换模板中的占位符（手动正则替换，兼容所有版本）
                String finalMsg = i18nMsgTemplate;
                for (Map.Entry<String, Object> entry : params.entrySet()) {
                    String placeholder = "{" + entry.getKey() + "}";
                    String value = entry.getValue() == null ? "null" : entry.getValue().toString();
                    finalMsg = finalMsg.replace(placeholder, value);
                }

                return ImportResult.error(finalMsg);
            }).stream().toList();
        }
        return Collections.emptyList();
    }

}
