package com.huake.erp.common.config.mybatis;

import com.baomidou.mybatisplus.core.injector.AbstractMethod;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.toolkit.sql.SqlScriptUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlSource;

import java.io.Serial;

/**
 * 启用禁用全局sql
 *
 * @author kimi
 * @since 2023-03-03
 **/
@Slf4j
public class EnableOrDisableMethod extends AbstractMethod {

    @Serial
    private static final long serialVersionUID = -1407016722110913555L;

    protected EnableOrDisableMethod() {
        super(JhSqlMethod.ENABLE_OR_DISABLE.getMethod());
    }

    @Override
    public MappedStatement injectMappedStatement(Class<?> mapperClass, Class<?> modelClass, TableInfo tableInfo) {
        JhSqlMethod sqlMethod = JhSqlMethod.ENABLE_OR_DISABLE;
        String sqlSet = SqlScriptUtils.convertSet(" ${statusName} " + EQUALS + " #{status} ");
        String convertForeach = SqlScriptUtils.convertForeach(
                SqlScriptUtils.convertChoose(
                        "@org.apache.ibatis.type.SimpleTypeRegistry@isSimpleType(item.getClass())",
                        "#{item}", "#{item." + tableInfo.getKeyProperty() + "}"),
                COLL, null, "item", COMMA);
        String sql = String.format(sqlMethod.getSql(), tableInfo.getTableName(), sqlSet, tableInfo.getKeyColumn(),
                convertForeach, tableInfo.getLogicDeleteSql(true, true));
        SqlSource sqlSource = this.languageDriver.createSqlSource(this.configuration, sql, modelClass);
        return this.addUpdateMappedStatement(mapperClass, modelClass, this.methodName, sqlSource);
    }
}
