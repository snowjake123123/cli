package com.huake.erp.risk.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskEvent;
import com.huake.erp.risk.model.vo.req.RiskEventReqVo;
import com.huake.erp.risk.model.vo.resp.RiskEventRespVo;
import com.huake.erp.risk.model.vo.resp.RiskOverviewVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 风控-风控事件表(RiskEvent)数据库访问层
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Mapper
public interface RiskEventMapper extends JhBaseMapper<RiskEvent> {

    /**
     * 风控事件分页查询
     *
     * @param page 分页对象
     * @param vo   查询条件
     * @return 分页结果
     */
    Page<RiskEventRespVo> selectEventPage(Page<RiskEventRespVo> page, @Param("vo") RiskEventReqVo vo);

    /**
     * 查询事件字段去重值列表（姓名/所属部门/受控模块动态漏斗选项，分页）
     *
     * @param field   userName-姓名 deptName-所属部门 moduleName-受控模块
     * @param keyword 关键字模糊过滤
     * @param offset  偏移量
     * @param size    每页条数
     * @return 去重值列表
     */
    List<String> selectFilterOptions(@Param("field") String field,
                                     @Param("keyword") String keyword,
                                     @Param("offset") int offset,
                                     @Param("size") int size,
                                     @Param("orgId") Long orgId);

    /**
     * 统计事件字段去重值总数（动态漏斗分页用）
     *
     * @param field   userName-姓名 deptName-所属部门 moduleName-受控模块
     * @param keyword 关键字模糊过滤
     * @return 去重值总数
     */
    int countFilterOptions(@Param("field") String field,
                           @Param("keyword") String keyword,
                           @Param("orgId") Long orgId);

    /**
     * 概览统计数据（事件数/拦截数/拦截中人数/拦截中事件数）
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @param now       当前时间（判断锁定是否到期）
     * @return key: eventCount, blockCount, blockingUserCount, blockingEventCount
     */
    Map<String, Object> selectOverviewCount(@Param("startTime") Date startTime,
                                            @Param("endTime") Date endTime,
                                            @Param("now") Date now,
                                            @Param("orgId") Long orgId);

    /**
     * 事件趋势（按日聚合）
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 趋势点列表
     */
    List<RiskOverviewVo.RiskTrendPointVo> selectTrend(@Param("startTime") Date startTime,
                                                      @Param("endTime") Date endTime,
                                                      @Param("orgId") Long orgId);

    /**
     * 触发排行
     *
     * @param dimension MODULE-模块 USER-用户 DEPT-部门
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @param topN      取前 N 条
     * @return 排行列表
     */
    List<RiskOverviewVo.RiskRankVo> selectRank(@Param("dimension") String dimension,
                                               @Param("startTime") Date startTime,
                                               @Param("endTime") Date endTime,
                                               @Param("topN") Integer topN,
                                               @Param("orgId") Long orgId);

    /**
     * 查询锁定已到期但状态仍为拦截中的事件（自动解锁任务用）
     *
     * @param now   当前时间
     * @param limit 单批处理条数
     * @return 事件列表
     */
    List<RiskEvent> selectExpiredBlockedEvents(@Param("now") Date now, @Param("limit") Integer limit);

    /**
     * 查询用户在指定模块当前仍拦截中的事件
     *
     * @param userId   用户ID
     * @param moduleId 模块ID
     * @param now      当前时间
     * @return 事件
     */
    RiskEvent selectBlockingEvent(@Param("userId") Long userId,
                                  @Param("moduleId") Long moduleId,
                                  @Param("now") Date now);

    /**
     * 查询用户当前仍拦截中事件的最晚锁定到期时间
     * <p>用于解锁/自动解锁时重建用户级全局拦截状态：若解锁后用户仍有其他模块拦截中，
     * 用户级全局拦截应保留到剩余拦截中最晚的到期时间，而非直接解除</p>
     *
     * @param userId 用户ID
     * @param now    当前时间
     * @return 最晚锁定到期时间，无拦截中事件返回 null
     */
    Date selectLatestUserLockUntil(@Param("userId") Long userId,
                                   @Param("now") Date now);

    /**
     * 批量将事件更新为已自动解锁
     *
     * @param eventIds 事件ID集合
     * @param updateBy 操作人
     * @return 影响行数
     */
    int batchAutoUnlock(@Param("eventIds") List<Long> eventIds, @Param("updateBy") Long updateBy);

    /**
     * 查询当日已产生过同梯次事件的用户模块（通知聚合/去重降级校验用）
     *
     * @param userId     用户ID
     * @param moduleId   模块ID
     * @param tierItemId 梯次明细ID
     * @param startTime  当日开始时间
     * @return 事件数
     */
    int countTodayTierEvent(@Param("userId") Long userId,
                            @Param("moduleId") Long moduleId,
                            @Param("tierItemId") Long tierItemId,
                            @Param("startTime") Date startTime);

    /**
     * 查询最近的风控事件（默认取拦截中，供风控概览展示）
     *
     * @param limit 取数条数
     * @return 最近事件列表
     */
    List<RiskOverviewVo.RiskRecentEventVo> selectRecentEvents(@Param("limit") Integer limit,
                                                              @Param("orgId") Long orgId);

    /**
     * 查询用户+模块当日已命中的梯次明细ID（模拟解锁清理命中标记用）
     *
     * @param userId   用户ID
     * @param moduleId 模块ID
     * @return 梯次明细ID集合
     */
    List<Long> selectTierItemIdsByUserModule(@Param("userId") Long userId,
                                             @Param("moduleId") Long moduleId);

}
