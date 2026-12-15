package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 历史迁移来源表水位查询 Mapper。
 *
 * @author kimi0614
 * @since 2026-08-31
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationTableWatermarkMapper {

    /**
     * 查询来源表是否存在。
     *
     * @param tableName 白名单来源表名
     * @return 表数量
     */
    Integer countTable(@Param("tableName") String tableName);

    /**
     * 查询来源表首个主键列。
     *
     * @param tableName 白名单来源表名
     * @return 主键列名
     */
    String selectPrimaryKey(@Param("tableName") String tableName);

    /**
     * 查询来源表是否含创建时间列。
     *
     * @param tableName 白名单来源表名
     * @return 列数量
     */
    Integer countColumn(@Param("tableName") String tableName, @Param("columnName") String columnName);

    /**
     * 聚合来源表截至水位时间的数量、最小主键和最大主键。
     *
     * @param tableName     白名单来源表名
     * @param primaryKey    主键列名
     * @param hasCreateTime 是否按创建时间过滤
     * @param cutoffAt      来源截止时间
     * @return 聚合结果
     */
    Map<String, Object> aggregate(@Param("tableName") String tableName,
                                  @Param("primaryKey") String primaryKey,
                                  @Param("hasCreateTime") boolean hasCreateTime,
                                  @Param("cutoffAt") LocalDateTime cutoffAt);
}
