package com.huake.erp.risk.config;

import com.baomidou.mybatisplus.core.injector.AbstractMethod;
import com.baomidou.mybatisplus.core.injector.DefaultSqlInjector;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.extension.injector.methods.InsertBatchSomeColumn;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 自定义全局方法注入配置（jh-risk 独立副本）
 * <p>ErpRiskApplication 仅扫描 com.huake.erp.risk，common-config 的 JhSqlInjector 不会注册，
 * 导致 logicBatchDelete / enableOrDisable / physicalBatchDelete / insertBatchSomeColumn 绑定失败。
 * 此副本解决该问题，勿改启动类扫描范围（会把 common 包 MQ 监听器带进来）。</p>
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Component
public class RiskSqlInjector extends DefaultSqlInjector {

    @Override
    public List<AbstractMethod> getMethodList(Class<?> mapperClass, TableInfo tableInfo) {
        List<AbstractMethod> methodList = super.getMethodList(mapperClass, tableInfo);
        methodList.add(new RiskEnableOrDisableMethod());
        methodList.add(new RiskLogicBatchDeleteMethod());
        methodList.add(new RiskPhysicalBatchDeleteMethod());
        methodList.add(new InsertBatchSomeColumn());
        return methodList;
    }
}