package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeScopeVo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 加班规则适用范围冲突检测内核：保存前预览与保存时拦截共用同一套声明比对规则。
 *
 * <p>与考勤组 {@code HrAttScopeConflictDetector} 的差异：加班侧只判定「是否存在完全相同的声明范围」
 * （{@code object_type + object_id} 同时相等），不做部门部分重叠的不可解判定，也不做人员明细迁移。
 * 默认规则不落范围行（{@code is_default=1} 时 scopes 置空），因此天然不参与冲突判定。</p>
 *
 * @author lwk
 * @since 2026-10-09
 */
public final class HrAttOvertimeScopeConflictDetector {

    private HrAttOvertimeScopeConflictDetector() {
    }

    /**
     * 构建声明唯一键：对象类型 + 对象ID。
     *
     * @param scope 范围声明行
     * @return 唯一键；对象类型或对象ID为空时返回 null
     */
    public static String buildKey(HrAttOvertimeScopeVo scope) {
        if (scope == null || scope.getObjectType() == null || scope.getObjectId() == null) {
            return null;
        }
        return scope.getObjectType() + "#" + scope.getObjectId();
    }

    /**
     * 构建本次待保存范围的键集合。
     *
     * @param selfScopes 本次待保存范围
     * @return 键集合
     */
    public static Set<String> buildKeys(Collection<HrAttOvertimeScopeVo> selfScopes) {
        Set<String> keys = new HashSet<>();
        if (CollUtil.isEmpty(selfScopes)) {
            return keys;
        }
        for (HrAttOvertimeScopeVo scope : selfScopes) {
            String key = buildKey(scope);
            if (key != null) {
                keys.add(key);
            }
        }
        return keys;
    }

    /**
     * 按加班规则ID对候选范围声明行分组（key → 声明行），只保留与本次待保存范围完全相同的行。
     *
     * @param otherScopes 本组织其他加班规则的范围声明行
     * @param selfKeys    本次待保存范围的键集合
     * @return ruleId → 完全相同的声明行列表
     */
    public static Map<Long, List<HrAttOvertimeScopeVo>> groupSameScopes(Collection<HrAttOvertimeScopeVo> otherScopes,
                                                                        Set<String> selfKeys) {
        Map<Long, List<HrAttOvertimeScopeVo>> result = new HashMap<>();
        if (CollUtil.isEmpty(otherScopes) || CollUtil.isEmpty(selfKeys)) {
            return result;
        }
        for (HrAttOvertimeScopeVo scope : otherScopes) {
            if (scope.getRuleId() == null || !selfKeys.contains(buildKey(scope))) {
                continue;
            }
            result.computeIfAbsent(scope.getRuleId(), key -> new ArrayList<>()).add(scope);
        }
        return result;
    }
}
