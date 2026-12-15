package com.huake.erp.common.tools.util;

import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

@Component
public class DatabaseInfoUtil {
    @Resource
    private DataSource dataSource;

    /**
     * 通过数据源获取库名称
     *
     * @return {@link String }
     * @throws SQLException
     */
    public String getDatabaseName() throws SQLException {
        // 1. 从数据源获取数据库连接（Spring 管理的连接会自动归还，无需手动关闭）
        try (Connection connection = dataSource.getConnection()) {
            // 2. 获取数据库元数据（包含连接的详细信息）
            DatabaseMetaData metaData = connection.getMetaData();
            // 3. 从元数据中获取 "当前数据库名称"（MySQL 适配）
            // getCatalog() 方法返回的就是 MySQL 的库名称
            return connection.getCatalog();
        }
    }
}
