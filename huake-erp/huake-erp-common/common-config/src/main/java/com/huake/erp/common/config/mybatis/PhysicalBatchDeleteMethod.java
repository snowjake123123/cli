package com.huake.erp.common.config.mybatis;

import com.baomidou.mybatisplus.core.injector.AbstractMethod;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.toolkit.sql.SqlScriptUtils;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlSource;

/**
 * 批量物理删除方法
 *
 * @author xiaokang
 * @since 2026-05-22
 */
public class PhysicalBatchDeleteMethod extends AbstractMethod {

    /**
     * @since 3.5.0
     */
    protected PhysicalBatchDeleteMethod() {
        super(JhSqlMethod.PHYSICAL_BATCH_DELETE.getMethod());
    }

    @Override
    public MappedStatement injectMappedStatement(Class<?> mapperClass, Class<?> modelClass, TableInfo tableInfo) {
        JhSqlMethod sqlMethod = JhSqlMethod.PHYSICAL_BATCH_DELETE;
        String convertForeach = SqlScriptUtils.convertForeach(
                SqlScriptUtils.convertChoose(
                        "@org.apache.ibatis.type.SimpleTypeRegistry@isSimpleType(item.getClass())",
                        "#{item}", "#{item." + tableInfo.getKeyProperty() + "}"),
                COLL, null, "item", COMMA);
        String sql = String.format(sqlMethod.getSql(), tableInfo.getTableName(), tableInfo.getKeyColumn(), convertForeach);
        SqlSource sqlSource = this.languageDriver.createSqlSource(this.configuration, sql, modelClass);
        return this.addDeleteMappedStatement(mapperClass, sqlSource);
    }
}
