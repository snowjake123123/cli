package com.huake.erp.common.tools.util;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * 分页辅助工具类
 *
 * @author xiaokang
 * @since 2023-01-08
 */
public final class PageUtil {

    private PageUtil() {
    }

    /**
     * 分页组装
     *
     * @param pageNum  页码pageNum(current)
     * @param pageSize 页面大小
     * @param list     待分页集合
     * @param <T>      返回值泛型类型
     * @return 装配好的分页对象
     */
    public static <T> Page<T> getPage(List<T> list, Integer pageNum, Integer pageSize) {
        Page<T> page = new Page<>(pageNum, pageSize);
        if (CollUtil.isEmpty(list)) {
            return page;
        }
        page.setTotal(list.size());
        page.setRecords(list.stream().skip((page.getCurrent() - 1) * page.getSize()).limit(page.getSize())
                .toList());
        return page;
    }

    /**
     * @param list 待切割集合
     * @param len  集合按照多大size来切割
     * @param <T>
     * @return
     */
    public static <T> List<List<T>> splitList(List<T> list, int len) {
        if (list == null || list.size() == 0 || len < 1) {
            return null;
        }
        List<List<T>> result = new ArrayList<List<T>>();
        int size = list.size();
        int count = (size + len - 1) / len;

        for (int i = 0; i < count; i++) {
            List<T> subList = list.subList(i * len, ((i + 1) * len > size ? size : len * (i + 1)));
            result.add(subList);
        }
        return result;
    }

}
