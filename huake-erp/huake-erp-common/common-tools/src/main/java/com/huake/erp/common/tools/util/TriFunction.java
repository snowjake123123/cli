package com.huake.erp.common.tools.util;

import java.util.Objects;
import java.util.function.Function;

/**
 * 三参数函数式接口
 * <p>
 * 表示接受三个参数并产生一个结果的函数。这是 {@link java.util.function.BiFunction} 的三参数版本。
 * </p>
 *
 * @param <T> 第一个参数的类型
 * @param <U> 第二个参数的类型
 * @param <V> 第三个参数的类型
 * @param <R> 函数结果的类型
 * @author 杨海生
 * @since 2025-11-14
 */
@FunctionalInterface
public interface TriFunction<T, U, V, R> {

    /**
     * 将此函数应用于给定的参数
     *
     * @param t 第一个函数参数
     * @param u 第二个函数参数
     * @param v 第三个函数参数
     * @return 函数结果
     */
    R apply(T t, U u, V v);

    /**
     * 返回一个组合函数,首先将此函数应用于其输入,然后将 {@code after} 函数应用于结果。
     * 如果对任一函数的求值引发异常,则将其传递给组合函数的调用者。
     *
     * @param <W>   {@code after} 函数和组合函数的输出类型
     * @param after 应用此函数后要应用的函数
     * @return 一个组合函数, 首先应用此函数, 然后应用 {@code after} 函数
     * @throws NullPointerException 如果 after 为 null
     */
    default <W> TriFunction<T, U, V, W> andThen(Function<? super R, ? extends W> after) {
        Objects.requireNonNull(after);
        return (T t, U u, V v) -> after.apply(apply(t, u, v));
    }
}

