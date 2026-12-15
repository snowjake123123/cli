package com.huake.erp.common.tools.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class HuakeCollUtil extends cn.hutool.core.collection.CollUtil {

    /**
     * 在列表开头添加元素
     *
     * @param <T> 元素类型
     * @param list 原列表
     * @param element 要添加的元素
     * @return 新的列表，包含添加的元素在开头
     */
    public static <T> List<T> addFirst(Collection<T> list, T element) {
        List<T> result = new ArrayList<>();
        result.add(element);
        if (isNotEmpty(list)) {
            result.addAll(list);
        }
        return result;
    }
}
