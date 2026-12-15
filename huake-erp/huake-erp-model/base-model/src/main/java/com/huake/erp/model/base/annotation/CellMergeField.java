package com.huake.erp.model.base.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CellMergeField {
    /**
     * @return 合并参考key，支持联合key，传入列索引
     */
    int[] mergeKey() default {};

    /**
     * @return 需要合并的列索引
     */
    int index();
}
