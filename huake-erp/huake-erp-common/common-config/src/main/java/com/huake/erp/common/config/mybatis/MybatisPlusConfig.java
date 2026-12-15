package com.huake.erp.common.config.mybatis;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DynamicTableNameInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.huake.erp.common.handler.MybatisEditRecordTableNameHandler;
import com.huake.erp.common.handler.MybatisTenantCapacityInterceptor;
import com.huake.erp.common.handler.MybatisTenantHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * mybatis-plus 插件配置
 *
 * @author xiaokang
 * @since 2022-11-25
 */
@Configuration
@Slf4j
public class MybatisPlusConfig {


    /**
     * 插件注册
     *
     * @param paginationInnerInterceptor 分页插件
     * @return MybatisPlus拦截器
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor(
            PaginationInnerInterceptor paginationInnerInterceptor,
            MybatisTenantHandler mybatisTenantHandler,
            MybatisEditRecordTableNameHandler mybatisEditRecordTableNameHandler,
            MybatisTenantCapacityInterceptor mybatisTenantCapacityInterceptor) {
        MybatisPlusInterceptor mp = new MybatisPlusInterceptor();
        // 动态表名插件
        DynamicTableNameInnerInterceptor dynamicTableNameInnerInterceptor = new DynamicTableNameInnerInterceptor(mybatisEditRecordTableNameHandler);
        // 修改记录动态表名处理器
        mp.addInnerInterceptor(dynamicTableNameInnerInterceptor);
        // 如果用了分页插件注意先 add TenantLineInnerInterceptor 再 add PaginationInnerInterceptor
        mp.addInnerInterceptor(new TenantLineInnerInterceptor(mybatisTenantHandler));
        // 租户存储超限拦截器
        mp.addInnerInterceptor(mybatisTenantCapacityInterceptor);
        //分页插件
        mp.addInnerInterceptor(paginationInnerInterceptor);
        //针对 update 和 delete 语句 作用: 阻止恶意的全表更新删除
        mp.addInnerInterceptor(new BlockAttackInnerInterceptor());
        // 乐观锁拦截器
        mp.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        return mp;
    }


    /**
     * 分页插件
     *
     * @return 分页拦截器
     */
    @Bean
    public PaginationInnerInterceptor paginationInnerInterceptor() {
        PaginationInnerInterceptor interceptor = new PaginationInnerInterceptor();
//        interceptor.setMaxLimit(NumberConstants.LONG_THOUSAND);
        interceptor.setDbType(DbType.MYSQL);
        //当超过最大页数时不会报错
        interceptor.setOverflow(false);
        // 开启 count 的 join 优化,只针对部分 left join
        interceptor.isOptimizeJoin();
        return interceptor;
    }


    /**
     * 注册转json字段信息
     *
     * @return ConfigurationCustomizer
     */
//    @Bean
//    public ConfigurationCustomizer configurationCustomizer() {
//        return configuration -> {
//            // 注册 JacksonTypeHandler 处理 List
//            configuration.getTypeHandlerRegistry().register(JacksonTypeHandler.class);
//        };
//    }
}
