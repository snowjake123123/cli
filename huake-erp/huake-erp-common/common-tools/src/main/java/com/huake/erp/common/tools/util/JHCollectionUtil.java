package com.huake.erp.common.tools.util;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * 久火专用工具类
 * 集合相关工具类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-06-04
 */
public class JHCollectionUtil {

    /**
     * 创建一个根据指定键去重的谓词
     * 这个方法用于在集合中过滤出唯一元素，基于提供的键提取函数
     * 它通过维护一个已见键的集合来跟踪唯一性
     * 当应用于一个流时，这个谓词将确保对于每个唯一键，只有第一个遇到的元素被保留
     *
     * @param <T> 元素的类型
     * @param keyExtractor 函数用于从元素中提取唯一的键
     * @return 用于在集合中过滤出基于键的唯一元素
     */
    public static <T> Predicate<T> distinctByKey(Function<? super T, ?> keyExtractor) {
        Set<Object> seen = ConcurrentHashMap.newKeySet();
        return t -> seen.add(keyExtractor.apply(t));
    }

}
