package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupScopeItem;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupScopeCountVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Date;
import java.time.LocalDate;

/**
 * 考勤组人员范围明细项 Mapper。
 *
 * @author lwk
 * @since 2026-09-17
 */
@Mapper
public interface HrAttGroupScopeItemMapper extends BaseMapper<HrAttGroupScopeItem> {

    /**
     * 分片发现今日入职及已过离职日但仍有可用成员关系的员工。
     *
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @param today 当前业务日
     * @return 待协调员工及其租户组织
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrAttGroupScopeItem> selectPersonnelChanges(@Param("shardIndex") int shardIndex,
                                                    @Param("shardTotal") int shardTotal,
                                                    @Param("today") LocalDate today);

    /**
     * 按考勤组ID查询明细项。
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     * @return 明细项列表
     */
    List<HrAttGroupScopeItem> selectByGroupId(@Param("groupId") Long groupId, @Param("orgId") Long orgId);

    /**
     * 按考勤组ID集合批量查询明细项。
     *
     * @param groupIds 考勤组ID集合
     * @param orgId    组织ID
     * @return 明细项列表
     */
    List<HrAttGroupScopeItem> selectByGroupIds(@Param("groupIds") List<Long> groupIds, @Param("orgId") Long orgId);

    /**
     * 按考勤组ID集合 + 范围用途分组统计去重员工数（列表页人数聚合，一次SQL）。
     *
     * @param groupIds   考勤组ID集合
     * @param orgId      组织ID
     * @param scopeUsage 范围用途：1需要打卡 2无需打卡
     * @return 各组人数统计
     */
    List<HrAttGroupScopeCountVo> countByGroupIds(@Param("groupIds") List<Long> groupIds,
                                                 @Param("orgId") Long orgId,
                                                 @Param("scopeUsage") Integer scopeUsage);

    /**
     * 查询指定用户当前有效考勤组下去重后的归属明细；到期未切换的考勤组不返回。
     *
     * @param userId 组织用户ID
     * @param orgId  组织ID
     * @return 明细项列表
     */
    List<HrAttGroupScopeItem> selectByUserId(@Param("userId") Long userId, @Param("orgId") Long orgId);

    /**
     * 查询组织内最近的考勤组待生效时间，用于截断人员归属缓存。
     *
     * @param orgId 组织ID
     * @return 最近待生效时间
     */
    Date selectNextEffectiveTime(@Param("orgId") Long orgId);

    /**
     * 按 XXL-Job 分片跨租户发现当前生效范围人员；后续处理按组织恢复租户上下文。
     *
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @return 生效范围人员
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrAttGroupScopeItem> selectEffectiveUsers(@Param("shardIndex") int shardIndex,
                                                   @Param("shardTotal") int shardTotal,
                                                   @Param("businessDate") LocalDate businessDate);

    /**
     * 统计指定组某用途下的明细项行数（迁空判定）。
     *
     * @param groupId    考勤组ID
     * @param orgId      组织ID
     * @param scopeUsage 范围用途
     * @return 行数
     */
    long countByGroupIdAndUsage(@Param("groupId") Long groupId,
                                @Param("orgId") Long orgId,
                                @Param("scopeUsage") Integer scopeUsage);
}
