package com.huake.erp.common.config.auth;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import javax.annotation.PostConstruct;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * IgnoreAuth路径收集器
 * 负责收集所有需要忽略认证的路径，包括静态配置和注解扫描的路径
 *
 * @author xiaokang
 * @since 2025-01-15
 */
@Slf4j
@Component
public class IgnoreAuthPath {

    @Autowired
    private IgnoreAuthScanner ignoreAuthScanner;

    /**
     * 要扫描的基础包路径，可通过配置文件配置
     */
    @Value("${huake.security.scan-packages:com.huake.erp}")
    private String scanPackages;

    /**
     * 存储所有忽略认证的路径
     */
    private final Set<String> allIgnorePaths = ConcurrentHashMap.newKeySet();

    /**
     * 存储注解扫描得到的路径
     */
    private final Set<String> annotationPaths = ConcurrentHashMap.newKeySet();

    /**
     * 支持通配符和 Spring 路径变量，例如 /files/{id}
     */
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    /**
     * 初始化方法，在Bean创建后自动执行
     */
    @PostConstruct
    public void init() {
        collectAllIgnorePaths();
    }

    /**
     * 收集所有需要忽略认证的路径
     */
    public void collectAllIgnorePaths() {
        log.info("开始收集忽略认证路径...");

        // 清空之前的路径
        allIgnorePaths.clear();
        annotationPaths.clear();

        // 1. 添加静态配置的忽略路径
        allIgnorePaths.addAll(RequestUrlIgnoreConfig.IGNORE_LIST);
        log.info("添加静态配置路径 {} 个: {}", RequestUrlIgnoreConfig.IGNORE_LIST.size(), RequestUrlIgnoreConfig.IGNORE_LIST);

        // 2. 扫描注解并添加动态路径
        String[] packages = scanPackages.split(",");
        for (int i = 0; i < packages.length; i++) {
            packages[i] = packages[i].trim();
        }

        Set<String> scannedPaths = ignoreAuthScanner.scanIgnoreAuthPaths(packages);
        annotationPaths.addAll(scannedPaths);
        allIgnorePaths.addAll(scannedPaths);

        log.info("扫描注解路径 {} 个: {}", scannedPaths.size(), scannedPaths);
        log.info("总共收集到忽略认证路径 {} 个", allIgnorePaths.size());
    }

    /**
     * 获取所有忽略认证的路径
     *
     * @return 路径集合
     */
    public Set<String> getAllIgnorePaths() {
        return new HashSet<>(allIgnorePaths);
    }

    /**
     * 获取通过注解扫描得到的路径
     *
     * @return 注解路径集合
     */
    public Set<String> getAnnotationPaths() {
        return new HashSet<>(annotationPaths);
    }

    /**
     * 获取静态配置的路径
     *
     * @return 静态路径集合
     */
    public Set<String> getStaticPaths() {
        return new HashSet<>(RequestUrlIgnoreConfig.IGNORE_LIST);
    }

    /**
     * 添加新的忽略路径
     *
     * @param path 路径
     */
    public void addIgnorePath(String path) {
        if (path != null && !path.trim().isEmpty()) {
            allIgnorePaths.add(path.trim());
            log.debug("添加忽略路径: {}", path);
        }
    }

    /**
     * 批量添加忽略路径
     *
     * @param paths 路径集合
     */
    public void addIgnorePaths(Set<String> paths) {
        if (paths != null && !paths.isEmpty()) {
            allIgnorePaths.addAll(paths);
            log.debug("批量添加忽略路径 {} 个", paths.size());
        }
    }

    /**
     * 移除忽略路径
     *
     * @param path 路径
     */
    public void removeIgnorePath(String path) {
        if (path != null) {
            boolean removed = allIgnorePaths.remove(path.trim());
            if (removed) {
                log.debug("移除忽略路径: {}", path);
            }
        }
    }

    /**
     * 检查路径是否在忽略列表中
     *
     * @param path 要检查的路径
     * @return 是否忽略
     */
    public boolean isIgnorePath(String path) {
        if (path == null || path.trim().isEmpty()) {
            return false;
        }

        String normalizedPath = path.trim();

        // 直接匹配
        if (allIgnorePaths.contains(normalizedPath)) {
            return true;
        }

        // 通配符匹配
        for (String ignorePath : allIgnorePaths) {
            if (matchesPattern(normalizedPath, ignorePath)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 路径模式匹配
     *
     * @param path    实际路径
     * @param pattern 模式（支持*和**通配符）
     * @return 是否匹配
     */
    private boolean matchesPattern(String path, String pattern) {
        return pathMatcher.match(pattern, path);
    }

    /**
     * 重新扫描并更新路径
     */
    public void refresh() {
        log.info("重新扫描忽略认证路径...");
        collectAllIgnorePaths();
    }

    /**
     * 获取路径统计信息
     *
     * @return 统计信息字符串
     */
    public String getStatistics() {
        return String.format("总路径数: %d, 静态路径数: %d, 注解路径数: %d",
                allIgnorePaths.size(),
                RequestUrlIgnoreConfig.IGNORE_LIST.size(),
                annotationPaths.size());
    }
}
