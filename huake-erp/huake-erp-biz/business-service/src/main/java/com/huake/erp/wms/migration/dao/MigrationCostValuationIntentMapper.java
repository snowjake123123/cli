package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.api.dto.migration.AlgorithmCostRepairReqDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/**
 * 算法成本补修跨库稳定意图；原请求先持久化，最终确认随ERP业务和页审计提交。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationCostValuationIntentMapper {
    /**
     * 持久化不可覆盖的原始请求，同号不更新内容。
     *
     * @param q 稳定请求
     * @param payload 规范化原文
     * @return 争用结果
     */
    int reserve(@Param("q") AlgorithmCostRepairReqDto q, @Param("payload") String payload);

    /**
     * 核对原意图。
     *
     * @param q 原请求身份
     * @return 原摘要及确认状态
     */
    Map<String, Object> intent(@Param("q") AlgorithmCostRepairReqDto q);

    /**
     * 与ERP业务、审计及游标同事务确认。
     *
     * @param q 原请求
     * @return 确认行数
     */
    int confirm(@Param("q") AlgorithmCostRepairReqDto q);

    /**
     * 全轮仍有跨库未归集意图时禁止人工关闭；调用前必须先认证根任务。
     *
     * @param rootId 已认证根任务ID
     * @return 尚未归集的意图数
     */
    long pendingForRoot(@Param("rootId") Long rootId);

    /**
     * 根据原页读取固化请求；只能由任务认证及执行锁内的恢复流程调用。
     *
     * @param q 原认证页身份
     * @return 原请求JSON，不存在返回null
     */
    String payload(@Param("q") AlgorithmCostRepairReqDto q);

    /**
     * WMS永久取消证明确认后归集取消状态，不删除原意图。
     *
     * @param q 原请求
     * @return 更新行数
     */
    int cancel(@Param("q") AlgorithmCostRepairReqDto q);
}
