package com.huake.erp.common.config.auth;

import com.huake.erp.model.base.annotation.IgnoreAuth;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.env.Environment;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/**
 * IgnoreAuth注解扫描器
 * 扫描所有带有@IgnoreAuth注解的类和方法，提取对应的URL路径
 *
 * @author xiaokang
 * @since 2025-01-15
 */
@Slf4j
@Component
public class IgnoreAuthScanner {

    /**
     * 使用应用已加载的 Profile/Nacos 配置判断条件，不能重新创建只有系统属性的环境。
     */
    private final Environment environment;

    /**
     * 注解扫描和 Controller 注册必须使用同一配置环境。
     */
    public IgnoreAuthScanner(Environment environment) {
        this.environment = environment;
    }

    /**
     * 扫描指定包路径下所有带有@IgnoreAuth注解的类和方法
     *
     * @param basePackages 要扫描的基础包路径
     * @return 忽略认证的URL路径集合
     */
    public Set<String> scanIgnoreAuthPaths(String... basePackages) {
        Set<String> ignorePaths = new HashSet<>();

        for (String basePackage : basePackages) {
            ignorePaths.addAll(scanPackage(basePackage));
        }

        log.info("扫描到 {} 个需要忽略认证的路径: {}", ignorePaths.size(), ignorePaths);
        return ignorePaths;
    }

    /**
     * 扫描单个包路径
     *
     * @param basePackage 包路径
     * @return URL路径集合
     */
    private Set<String> scanPackage(String basePackage) {
        Set<String> paths = new HashSet<>();

        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false, environment);

        // 添加注解过滤器，扫描带有@IgnoreAuth注解的类
        scanner.addIncludeFilter(new AnnotationTypeFilter(IgnoreAuth.class));

        // 同时扫描Controller类，因为方法上可能有@IgnoreAuth注解
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        scanner.addIncludeFilter(new AnnotationTypeFilter(Controller.class));

        Set<BeanDefinition> candidateComponents = scanner.findCandidateComponents(basePackage);

        for (BeanDefinition beanDefinition : candidateComponents) {
            try {
                Class<?> clazz = Class.forName(beanDefinition.getBeanClassName());
                paths.addAll(extractPathsFromClass(clazz));
            } catch (ClassNotFoundException e) {
                log.warn("无法加载类: {}", beanDefinition.getBeanClassName(), e);
            }
        }

        return paths;
    }

    /**
     * 从类中提取需要忽略认证的路径
     *
     * @param clazz 要分析的类
     * @return URL路径集合
     */
    private Set<String> extractPathsFromClass(Class<?> clazz) {
        Set<String> paths = new HashSet<>();

        // 检查类级别的@IgnoreAuth注解
        boolean classIgnoreAuth = clazz.isAnnotationPresent(IgnoreAuth.class);

        // 获取类级别的RequestMapping路径
        String classPath = getClassLevelPath(clazz);

        // 如果类级别有@IgnoreAuth注解，则该类下所有方法都忽略认证
        if (classIgnoreAuth) {
            paths.addAll(extractAllMethodPaths(clazz, classPath));
        } else {
            // 否则只检查方法级别的@IgnoreAuth注解
            paths.addAll(extractMethodLevelPaths(clazz, classPath));
        }

        return paths;
    }

    /**
     * 获取类级别的路径前缀
     *
     * @param clazz 类
     * @return 路径前缀
     */
    private String getClassLevelPath(Class<?> clazz) {
        String classPath = "";

        if (clazz.isAnnotationPresent(RequestMapping.class)) {
            RequestMapping requestMapping = clazz.getAnnotation(RequestMapping.class);
            String[] values = requestMapping.value().length > 0 ?
                    requestMapping.value() : requestMapping.path();
            if (values.length > 0) {
                classPath = values[0];
            }
        }

        return normalizePath(classPath);
    }

    /**
     * 提取类中所有方法的路径（当类级别有@IgnoreAuth时）
     *
     * @param clazz     类
     * @param classPath 类级别路径前缀
     * @return URL路径集合
     */
    private Set<String> extractAllMethodPaths(Class<?> clazz, String classPath) {
        Set<String> paths = new HashSet<>();

        Method[] methods = clazz.getDeclaredMethods();
        for (Method method : methods) {
            Set<String> methodPaths = getMethodPaths(method);
            for (String methodPath : methodPaths) {
                paths.add(combinePaths(classPath, methodPath));
            }
        }

        return paths;
    }

    /**
     * 提取方法级别的@IgnoreAuth路径
     *
     * @param clazz     类
     * @param classPath 类级别路径前缀
     * @return URL路径集合
     */
    private Set<String> extractMethodLevelPaths(Class<?> clazz, String classPath) {
        Set<String> paths = new HashSet<>();

        Method[] methods = clazz.getDeclaredMethods();
        for (Method method : methods) {
            if (method.isAnnotationPresent(IgnoreAuth.class)) {
                Set<String> methodPaths = getMethodPaths(method);
                for (String methodPath : methodPaths) {
                    paths.add(combinePaths(classPath, methodPath));
                }
            }
        }

        return paths;
    }

    /**
     * 获取方法的映射路径
     *
     * @param method 方法
     * @return 路径集合
     */
    private Set<String> getMethodPaths(Method method) {
        Set<String> paths = new HashSet<>();

        // 检查各种映射注解
        if (method.isAnnotationPresent(RequestMapping.class)) {
            RequestMapping mapping = method.getAnnotation(RequestMapping.class);
            addPathsFromMapping(paths, mapping.value(), mapping.path());
        }

        if (method.isAnnotationPresent(GetMapping.class)) {
            GetMapping mapping = method.getAnnotation(GetMapping.class);
            addPathsFromMapping(paths, mapping.value(), mapping.path());
        }

        if (method.isAnnotationPresent(PostMapping.class)) {
            PostMapping mapping = method.getAnnotation(PostMapping.class);
            addPathsFromMapping(paths, mapping.value(), mapping.path());
        }

        if (method.isAnnotationPresent(PutMapping.class)) {
            PutMapping mapping = method.getAnnotation(PutMapping.class);
            addPathsFromMapping(paths, mapping.value(), mapping.path());
        }

        if (method.isAnnotationPresent(DeleteMapping.class)) {
            DeleteMapping mapping = method.getAnnotation(DeleteMapping.class);
            addPathsFromMapping(paths, mapping.value(), mapping.path());
        }

        if (method.isAnnotationPresent(PatchMapping.class)) {
            PatchMapping mapping = method.getAnnotation(PatchMapping.class);
            addPathsFromMapping(paths, mapping.value(), mapping.path());
        }

        // 如果没有找到任何映射路径，返回空集合
        return paths;
    }

    /**
     * 从映射注解中添加路径
     *
     * @param paths      路径集合
     * @param values     value属性值
     * @param pathValues path属性值
     */
    private void addPathsFromMapping(Set<String> paths, String[] values, String[] pathValues) {
        // 优先使用value，如果为空则使用path
        String[] targetPaths = values.length > 0 ? values : pathValues;

        for (String path : targetPaths) {
            if (path != null && !path.trim().isEmpty()) {
                paths.add(normalizePath(path));
            }
        }

        // 如果都没有路径，添加空字符串（表示根路径）
        if (paths.isEmpty()) {
            paths.add("");
        }
    }

    /**
     * 组合类路径和方法路径
     *
     * @param classPath  类路径
     * @param methodPath 方法路径
     * @return 完整路径
     */
    private String combinePaths(String classPath, String methodPath) {
        if (classPath.isEmpty()) {
            return normalizePath(methodPath);
        }

        if (methodPath.isEmpty()) {
            return classPath + "/**";
        }

        return normalizePath(classPath + "/" + methodPath.replaceFirst("^/", ""));
    }

    /**
     * 标准化路径格式
     *
     * @param path 原始路径
     * @return 标准化后的路径
     */
    private String normalizePath(String path) {
        if (path == null || path.trim().isEmpty()) {
            return "";
        }

        path = path.trim();

        // 确保路径以/开头
        if (!path.startsWith("/")) {
            path = "/" + path;
        }

        // 移除重复的斜杠
        path = path.replaceAll("/+", "/");

        // 如果路径不包含通配符，添加/**以匹配子路径
//        if (!path.contains("*") && !path.equals("/")) {
//            path = path + "/**";
//        }

        return path;
    }
}
