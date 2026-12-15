package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationSourceFragment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 历史迁移来源分片数据访问接口。
 *
 * <p>来源分片归属全局迁移批次（{@code tenant_id=0/org_id=0}），读取和更新不能按当前登录租户过滤，
 * 因此整个接口显式豁免租户拦截器。</p>
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface WmsMigrationSourceFragmentMapper extends BaseMapper<WmsMigrationSourceFragment> {

    /**
     * 回收发送实例异常退出后遗留的过期租约。
     *
     * @param batchId 批次 ID
     * @param now     当前时间
     * @return 回收的分片数
     */
    int recoverExpiredSending(@Param("batchId") Long batchId, @Param("now") LocalDateTime now);

    /**
     * 原子领取一个待发送分片，避免进程重启或重复触发时两个发送实例同时处理。
     *
     * @param fragmentId 分片 ID
     * @param owner      发送实例标识
     * @param leaseUntil 租约截止时间
     * @param now        当前时间
     * @return 成功领取时为 1
     */
    int claimForSending(@Param("fragmentId") Long fragmentId, @Param("owner") String owner,
                        @Param("leaseUntil") LocalDateTime leaseUntil, @Param("now") LocalDateTime now);

    /**
     * 仅允许当前租约持有者确认 WMS 已接收，防止过期发送实例覆盖新状态。
     *
     * @param fragmentId    分片 ID
     * @param owner         发送实例标识
     * @param wmsFragmentId WMS 分片 ID
     * @param acceptedAt    WMS 接收时间
     * @param now           当前时间
     * @return 成功回写时为 1
     */
    int markAccepted(@Param("fragmentId") Long fragmentId, @Param("owner") String owner,
                     @Param("wmsFragmentId") Long wmsFragmentId,
                     @Param("acceptedAt") LocalDateTime acceptedAt, @Param("now") LocalDateTime now);

    /**
     * 释放当前租约并安排重试，保留稳定 operationId 供 WMS 幂等接收。
     *
     * @param fragmentId   分片 ID
     * @param owner        发送实例标识
     * @param nextRetryAt  下一次重试时间
     * @param errorMessage 错误信息
     * @param now          当前时间
     * @return 成功回写时为 1
     */
    int markFailed(@Param("fragmentId") Long fragmentId, @Param("owner") String owner,
                   @Param("nextRetryAt") LocalDateTime nextRetryAt,
                   @Param("errorMessage") String errorMessage, @Param("now") LocalDateTime now);
}


