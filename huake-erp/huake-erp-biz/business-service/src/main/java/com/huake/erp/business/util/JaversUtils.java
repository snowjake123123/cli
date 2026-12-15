package com.huake.erp.business.util;

import org.javers.core.Javers;
import org.javers.core.JaversBuilder;
import org.javers.core.diff.Diff;

/**
 * Javers 对象比较工具类
 * @author 杨海生
 * @since 2026年2月27日
 */
public final class JaversUtils {

    // 静态常量，类加载时即初始化，全局唯一且线程安全
    private static final Javers JAVERS_INSTANCE = JaversBuilder.javers().build();

    // 私有化构造器，防止被外部实例化
    private JaversUtils() {
    }

    /**
     * 获取 Javers 全局单例
     * @return Javers 实例
     */
    public static Javers getInstance() {
        return JAVERS_INSTANCE;
    }

    /**
     * 比较两个对象的差异
     *
     * @param oldVersion 旧版本对象
     * @param currentVersion 新版本对象
     * @return 差异结果 Diff 对象
     */
    public static Diff compare(Object oldVersion, Object currentVersion) {
        return JAVERS_INSTANCE.compare(oldVersion, currentVersion);
    }
}
