package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.session.ResultHandler;

import java.util.List;
import java.util.Map;

/**
 * 成本冻结结果分片读取及原始JSON格式恢复，不写业务数据。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationCostFrozenResultMapper {
    /**
     * 在同一SQL读视图内读取有效结转身份和分片原文，JDBC逐行交付。
     *
     * @param task 原任务认证范围
     * @param ids 本页完整结转ID
     * @param handler 分片处理器，不得在回调内访问数据库
     */
    void fragments(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids,
                   ResultHandler<Map<String, Object>> handler);

    /**
     * 对同次读取保留的原始记录执行MySQL类型转换和JSON格式化，不再次读取业务表。
     *
     * @param records 保留原数值和转义的候选JSON数组
     * @param scopes 同一读视图内的有效结转及批次身份
     * @return 与旧查询同字段、同排序的全部命中记录
     */
    List<Map<String, Object>> normalize(@Param("records") String records, @Param("scopes") String scopes);
}
