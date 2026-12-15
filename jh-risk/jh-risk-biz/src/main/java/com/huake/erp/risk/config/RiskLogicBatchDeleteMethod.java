package com.huake.erp.risk.config;

import com.baomidou.mybatisplus.core.injector.AbstractMethod;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.toolkit.sql.SqlScriptUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlSource;

import java.io.Serial;

/**
 * 批量逻辑删除（jh-risk 独立副本）
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Slf4j
public class RiskLogicBatchDeleteMethod extends AbstractMethod {

    @Serial
    private static final long serialVersionUID = -1L;

    protected RiskLogicBatchDeleteMethod() {
        super(RiskJhSqlMethod.LOGIC_BATCH_DELETE.getMethod());
    }

    @Override
    public MappedStatement injectMappedStatement(Class<?> mapperClass, Class<?> modelClass, TableInfo tableInfo) {
        RiskJhSqlMethod sqlMethod = RiskJhSqlMethod.LOGIC_BATCH_DELETE;
        String sqlSet = SqlScriptUtils.convertSet(" delete_flag " + EQUALS + " 1 ");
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