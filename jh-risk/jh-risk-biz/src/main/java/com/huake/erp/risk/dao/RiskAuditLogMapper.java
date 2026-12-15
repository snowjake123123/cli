package com.huake.erp.risk.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskAuditLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;

/**
 * 风控-审计日志表(RiskAuditLog)数据库访问层
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Mapper
public interface RiskAuditLogMapper extends JhBaseMapper<RiskAuditLog> {

    /**
     * 物理删除过期审计日志（默认保留 180 天，由定时任务调度）
     *
     * @param before 截止时间（不含）
     * @param limit  单批删除条数
     * @return 影响行数
     */
    int deleteExpired(@Param("before") Date before, @Param("limit") Integer limit);

}
