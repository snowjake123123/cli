package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttGroupScopeItemMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupScopeItem;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupScopeCountVo;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;
import java.util.Date;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 考勤组人员范围明细项服务。
 *
 * @author lwk
 * @since 2026-09-17
 */
@Service
@Slf4j
public class HrAttGroupScopeItemService extends ServiceImpl<HrAttGroupScopeItemMapper, HrAttGroupScopeItem> {

    /**
     * 分片发现今日入职及离职次日起仍有当前或未来成员关系的员工。
     *
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @return 员工及可信组织信息
     */
    public List<HrAttGroupScopeItem> listPersonnelChanges(int shardIndex, int shardTotal) {
        return baseMapper.selectPersonnelChanges(shardIndex, shardTotal, HrAttBusinessDate.of(new Date()));
    }

    /**
     * 按考勤组ID查询明细项。
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     * @return 明细项列表
     */
    public List<HrAttGroupScopeItem> listByGroupId(Long groupId, Long orgId) {
        return baseMapper.selectByGroupId(groupId, orgId);
    }

    /**
     * 按考勤组ID集合批量查询明细项。
     *
     * @param groupIds 考勤组ID集合
     * @param orgId    组织ID
     * @return 明细项列表
     */
    public List<HrAttGroupScopeItem> listByGroupIds(List<Long> groupIds, Long orgId) {
        return baseMapper.selectByGroupIds(groupIds, orgId);
    }

    /**
     * 按考勤组ID集合 + 范围用途统计去重员工数（列表页人数回填，两个用途各一次SQL）。
     *
     * @param groupIds   考勤组ID集合
     * @param orgId      组织ID
     * @param scopeUsage 范围用途：1需要打卡 2无需打卡
     * @return groupId → 员工数
     */
    public Map<Long, Long> countByGroupIds(List<Long> groupIds, Long orgId, Integer scopeUsage) {
        if (groupIds == null || groupIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return baseMapper.countByGroupIds(groupIds, orgId, scopeUsage).stream()
                .collect(Collectors.toMap(HrAttGroupScopeCountVo::getGroupId,
                        HrAttGroupScopeCountVo::getEmployeeCount, (a, b) -> a));
    }

    /**
     * 查询指定用户当前有效考勤组下去重后的归属明细。
     *
     * @param userId 组织用户ID
     * @param orgId  组织ID
     * @return 明细项列表
     */
    public List<HrAttGroupScopeItem> listByUserId(Long userId, Long orgId) {
        return baseMapper.selectByUserId(userId, orgId);
    }

    /**
     * 按任务分片查询当前生效范围人员。
     *
     * @param shardIndex 分片序号
     * @param shardTotal 分片总数
     * @return 生效范围人员
     */
    public List<HrAttGroupScopeItem> listEffectiveUsers(int shardIndex, int shardTotal) {
        return listEffectiveUsers(shardIndex, shardTotal, new java.util.Date());
    }

    /**
     * 按指定业务日的权威目标分片枚举人员，包含已离组员工的历史日。
     *
     * @param shardIndex 分片序号
     * @param shardTotal 分片数
     * @param date       业务日期
     * @return 实际人员日绑定
     */
    public List<HrAttGroupScopeItem> listEffectiveUsers(int shardIndex, int shardTotal, java.util.Date date) {
        return baseMapper.selectEffectiveUsers(shardIndex, shardTotal, HrAttBusinessDate.of(date));
    }

    /**
     * 统计指定组某用途明细行数（迁空判定）。
     *
     * @param groupId    考勤组ID
     * @param orgId      组织ID
     * @param scopeUsage 范围用途
     * @return 行数
     */
    public long countByGroupIdAndUsage(Long groupId, Long orgId, Integer scopeUsage) {
        if (groupId == null || orgId == null || scopeUsage == null) {
            return 0L;
        }
        return baseMapper.countByGroupIdAndUsage(groupId, orgId, scopeUsage);
    }

    /**
     * 按考勤组ID物理删除明细行。
     *
     * <p>明细表无逻辑删除列，考勤组删除或影子行扶正后必须显式清理，
     * 否则会成为孤儿并被不关联组表的统计 SQL 误用。</p>
     *
     * @param groupId 考勤组ID
     * @param orgId   组织ID
     * @return 删除行数
     */
    public int removeByGroupId(Long groupId, Long orgId) {
        if (groupId == null || orgId == null) {
            return 0;
        }
        return baseMapper.delete(new LambdaQueryWrapper<HrAttGroupScopeItem>()
                .eq(HrAttGroupScopeItem::getGroupVersionId, groupId)
                .eq(HrAttGroupScopeItem::getOrgId, orgId));
    }

    /**
     * 写入回落后的人员明细。
     *
     * <p>明细是「组声明 × 员工」的派生数据，回落只补派生行，不改组声明。</p>
     *
     * @param items 回落明细列表
     * @return 写入行数
     */
    public int insertFallbackItems(List<HrAttGroupScopeItem> items) {
        if (CollUtil.isEmpty(items)) {
            return 0;
        }
        return super.saveBatch(items) ? items.size() : 0;
    }
}
