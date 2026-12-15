package com.huake.erp.business.util;

import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * 设置归属客户id
 *
 * @author heyangyang
 * @since 2026-07-09
 */

public class OriginalCustomerIdUtil {

    /**
     * 设置归属客户id
     *
     * @param t                             对象信息
     * @param originalCustomerIdFun         原始客户id
     * @param customerIdFun                 客户id
     * @param consumerOriginalCustomerIdFun 设置原始客户id
     * @param <T>                           填充的数据
     */
    public static <T> void setOriginalCustomerId(T t, Function<T, Long> originalCustomerIdFun, Function<T, Long> customerIdFun,
                                                 BiConsumer<T, Long> consumerOriginalCustomerIdFun) {
        Long originalCustomerId = originalCustomerIdFun.apply(t);
        if (Objects.nonNull(originalCustomerId)) {
            return;
        }
        consumerOriginalCustomerIdFun.accept(t, customerIdFun.apply(t));
    }

}
