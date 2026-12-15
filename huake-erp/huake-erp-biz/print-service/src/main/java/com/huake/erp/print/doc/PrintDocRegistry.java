package com.huake.erp.print.doc;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 已接入新版打印的单据：每个 {@link PrintLoader} Bean 一张，按单据编码查找
 *
 * @author kian
 * @since 2026-11-02
 */
@Component
public class PrintDocRegistry {

    private final Map<String, PrintLoader<?>> loaders = new LinkedHashMap<>();

    /**
     * @param list 所有取数器
     */
    public PrintDocRegistry(List<PrintLoader<?>> list) {
        for (PrintLoader<?> loader : list) {
            DocKey doc = loader.docKey();
            if (loaders.putIfAbsent(doc.code(), loader) != null) {
                throw new IllegalStateException("单据编码 " + doc.code() + " 有两个取数器");
            }
        }
    }

    /**
     * 按单据编码取取数器
     *
     * @param code 单据编码
     * @return 取数器，没有接入时为 null
     */
    public PrintLoader<?> get(String code) {
        return code == null ? null : loaders.get(code);
    }

    /**
     * 所有取数器（按注册顺序）
     *
     * @return 取数器
     */
    public Collection<PrintLoader<?>> all() {
        return Collections.unmodifiableCollection(loaders.values());
    }

    /**
     * 单据身份
     *
     * @param loader 取数器
     * @return 单据编码与数据根键
     */
    public static DocKey doc(PrintLoader<?> loader) {
        return loader.docKey();
    }
}
