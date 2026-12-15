package com.huake.erp.product.service.imports;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 导入的批量写库。MyBatis-Plus 的 saveBatch 只写非空列，每行有值的列不同、生成的 SQL 就不同；
 * JDBC 批处理遇到 SQL 变化会先提交前面的再开新批，行与行交替时退化成一行一次往返（实测 4000 条包装要 3 分钟）。
 * 这里先按「哪些列有值」分组，每组内 SQL 相同，一组一次批处理。
 *
 * @author kian
 * @since 2026-11-30
 */
final class PdImportBatches {

    private PdImportBatches() {
    }

    /**
     * 分组批量新增
     *
     * @param service 实体对应的服务
     * @param rows    要新增的记录
     * @param <T>     实体类型
     */
    static <T> void save(IService<T> service, Collection<T> rows) {
        Map<Set<String>, List<T>> byColumns = new LinkedHashMap<>();
        for (T row : rows) {
            byColumns.computeIfAbsent(BeanUtil.beanToMap(row, false, true).keySet(), k -> new ArrayList<>()).add(row);
        }
        byColumns.values().forEach(service::saveBatch);
    }
}
