package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 字段变更日志表(SysFieldChangeLog)数据库访问层
 * 用于记录所有业务对象的字段级别变更历史，支持国际化和枚举值翻译
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Mapper
public interface SysFieldChangeLogMapper extends JhBaseMapper<SysFieldChangeLog> {

    /**
     * 根据业务对象查询字段变更日志列表（分页）
     *
     * @param page       分页对象
     * @param entityName 业务对象名称
     * @param entityId   业务主键ID
     * @return 查询结果
     */
    Page<SysFieldChangeLog> selectByEntity(Page<SysFieldChangeLog> page,
                                           @Param("entityName") String entityName,
                                           @Param("entityId") Long entityId);

    /**
     * 根据业务对象查询字段变更日志列表（全部）
     *
     * @param entityName 业务对象名称
     * @param entityId   业务主键ID
     * @return 查询结果
     */
    List<SysFieldChangeLog> selectByEntity(@Param("entityName") String entityName,
                                           @Param("entityId") Long entityId);

    /**
     * 根据业务对象和字段名查询变更历史
     *
     * @param entityName 业务对象名称
     * @param entityId   业务主键ID
     * @param fieldKey   字段名
     * @return 查询结果
     */
    List<SysFieldChangeLog> selectByEntityAndField(@Param("entityName") String entityName,
                                                   @Param("entityId") Long entityId,
                                                   @Param("fieldKey") String fieldKey);

    /**
     * 批量插入字段变更日志
     *
     * @param logs 日志列表
     * @return 影响行数
     */
    int batchInsert(@Param("logs") List<SysFieldChangeLog> logs);
}
