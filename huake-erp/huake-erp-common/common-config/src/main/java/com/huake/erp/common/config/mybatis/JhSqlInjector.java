package com.huake.erp.common.config.mybatis;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.core.injector.AbstractMethod;
import com.baomidou.mybatisplus.core.injector.DefaultSqlInjector;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.extension.injector.methods.InsertBatchSomeColumn;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 自定义全局方法注入配置
 *
 * @author kimi
 * @since 2023-03-03
 **/
@Component
public class JhSqlInjector extends DefaultSqlInjector {
    @Override
    public List<AbstractMethod> getMethodList(Class<?> mapperClass, TableInfo tableInfo) {
        List<AbstractMethod> methodList = super.getMethodList(mapperClass, tableInfo);
        methodList.add(new EnableOrDisableMethod());
        methodList.add(new LogicBatchDeleteMethod());
        methodList.add(new PhysicalBatchDeleteMethod());
        methodList.add(new InsertBatchSomeColumn(field -> FieldStrategy.NEVER != field.getInsertStrategy()));
        return methodList;
    }
}
