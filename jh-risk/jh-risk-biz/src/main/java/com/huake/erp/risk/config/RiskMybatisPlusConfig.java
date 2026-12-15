package com.huake.erp.risk.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * jh-risk 专用 MyBatis-Plus 插件配置
 * <p>主服务依赖 common-config 中的 {@code MybatisPlusConfig} 注册分页拦截器；但本服务启动类
 * {@code ErpRiskApplication} 仅扫描 {@code com.huake.erp.risk}，该 Bean 不会被注册，
 * 导致使用量矩阵 {@code selectUsageUserPage} 等 {@code Page} 分页参数被忽略、全量返回，
 * 数据量放大造成页面卡顿与分页失效。</p>
 * <p>本类在风险服务自身包内注册 MySQL 分页拦截器，保持启动类扫描范围不变。</p>
 *
 * @author workbuddy
 * @since 2026-08-17
 */
@Slf4j
@Configuration
public class RiskMybatisPlusConfig {

    /**
     * 分页插件（配合各 Mapper 方法首参 {@code Page} 使用，自动拼接 LIMIT 与生成 count 查询）
     *
     * @return MyBatis-Plus 拦截器
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor mp = new MybatisPlusInterceptor();
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        // 超过最大页数不报错，避免 SQL 注入式 pageNum 导致异常
        pagination.setOverflow(false);
        mp.addInnerInterceptor(pagination);
        return mp;
    }

}