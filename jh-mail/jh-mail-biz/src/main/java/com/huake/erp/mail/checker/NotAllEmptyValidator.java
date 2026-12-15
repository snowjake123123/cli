package com.huake.erp.mail.checker;

import org.springframework.util.CollectionUtils;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;
import java.lang.reflect.Field;
import java.util.Collection;

/**
 * NotAllEmpty注解的校验器实现
 *
 * @author 杨海生
 * @since 2025年8月8日
 */
public class NotAllEmptyValidator implements ConstraintValidator<NotAllEmpty, Object> {

    private String[] fields;

    @Override
    public void initialize(NotAllEmpty constraintAnnotation) {
        this.fields = constraintAnnotation.fields();
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (value == null) {
            return false;
        }

        try {
            // 检查是否至少有一个字段不为空
            for (String fieldName : fields) {
                Field field = value.getClass().getDeclaredField(fieldName);
                field.setAccessible(true);
                Object fieldValue = field.get(value);

                // 如果字段不为null且不为空集合，则校验通过
                if (fieldValue != null) {
                    if (fieldValue instanceof Collection) {
                        if (!CollectionUtils.isEmpty((Collection<?>) fieldValue)) {
                            return true;
                        }
                    } else {
                        return true;
                    }
                }
            }

            // 所有字段都为空，校验失败
            return false;

        } catch (Exception e) {
            // 反射异常，校验失败
            return false;
        }
    }
}
