package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.enums.attendance.HrAttScopeModeEnum;
import com.huake.erp.hr.enums.attendance.HrAttScopeObjectTypeEnum;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupScopeItemReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeData;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.HrErrorCode;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 考勤组人员范围冲突检测内核：预览与保存/修改共用声明比对规则。
 *
 * <p>不可解判定保持既有 {@code isDeptPartiallySame} 口径（只比部门声明）；
 * 重叠人员迁移走不可变版本协调，不依赖本类的声明 equals。</p>
 *
 * @author lwk
 * @since 2026-09-23
 */
public final class HrAttScopeConflictDetector {

    private HrAttScopeConflictDetector() {
    }

    /**
     * 由范围模式与请求明细构建声明集合（全部 → 单条虚拟行；自定义逐条）。
     *
     * @param scopeMode 范围模式：1全部 2自定义 3无
     * @param items     自定义明细（全部/无可为空）
     * @return 声明对象列表
     */
    public static List<HrAttScopeData> buildDeclares(Integer scopeMode, List<HrAttGroupScopeItemReqVo> items) {
        List<HrAttScopeData> declares = new ArrayList<>();
        if (HrAttScopeModeEnum.ALL.getCode().equals(scopeMode)) {
            HrAttScopeData allData = new HrAttScopeData();
            allData.setObjectId(NumberConstants.LONG_ZERO);
            allData.setObjectType(HrAttScopeObjectTypeEnum.ALL.getCode());
            declares.add(allData);
            return declares;
        }
        // 无/未传：不落声明（与「NONE 不落库」一致）
        if (scopeMode == null || HrAttScopeModeEnum.NONE.getCode().equals(scopeMode) || CollUtil.isEmpty(items)) {
            return declares;
        }
        for (HrAttGroupScopeItemReqVo item : items) {
            if (item.getObjectType() == null || item.getObjectId() == null) {
                continue;
            }
            HrAttScopeData data = new HrAttScopeData();
            data.setObjectId(item.getObjectId());
            data.setObjectType(item.getObjectType());
            declares.add(data);
        }
        return declares;
    }

    /**
     * 部门声明是否「部分相同」（交集非空且不完全相等）→ 不可解。
     *
     * @param selfDeclares  本组声明
     * @param otherDeclares 他组声明
     * @return true 表示不可解
     */
    public static boolean isDeptPartiallySame(Collection<HrAttScopeData> selfDeclares,
                                              Collection<HrAttScopeData> otherDeclares) {
        Collection<HrAttScopeData> selfDepts = filterDept(selfDeclares);
        if (CollUtil.isEmpty(selfDepts)) {
            return false;
        }
        Collection<HrAttScopeData> otherDepts = filterDept(otherDeclares);
        // 对称差为空即两个部门集合相等（忽略顺序）
        if (CollUtil.isEmpty(CollUtil.disjunction(selfDepts, otherDepts))) {
            return false;
        }
        return CollUtil.isNotEmpty(CollUtil.intersection(selfDepts, otherDepts));
    }

    /**
     * 查找与本组「声明有交集且部门部分重叠」的不可解冲突组名。
     *
     * @param selfDeclares        本次保存的两种用途合并声明
     * @param candidates          候选冲突组（最新行）
     * @param groupDeclares   候选组两种用途合并声明：groupId → 声明列表
     * @return 不可解组名列表（去重保序）；空表示无不可解冲突
     */
    public static List<String> findUnresolvableGroupNames(List<HrAttScopeData> selfDeclares,
                                                          List<HrAttGroup> candidates,
                                                          Map<Long, List<HrAttScopeData>> groupDeclares) {
        if (CollUtil.isEmpty(selfDeclares) || CollUtil.isEmpty(candidates)) {
            return Collections.emptyList();
        }
        List<String> names = new ArrayList<>();
        for (HrAttGroup candidate : candidates) {
            List<HrAttScopeData> otherDeclares = groupDeclares.getOrDefault(candidate.getId(),
                    Collections.emptyList());
            if (CollUtil.isEmpty(CollUtil.intersection(selfDeclares, otherDeclares))) {
                continue;
            }
            if (isDeptPartiallySame(selfDeclares, otherDeclares)
                    && candidate.getGroupName() != null
                    && !names.contains(candidate.getGroupName())) {
                names.add(candidate.getGroupName());
            }
        }
        return names;
    }

    /**
     * 不可解时抛出国际化冲突错误；组名以「、」连接。
     *
     * @param selfDeclares      本次保存的两种用途合并声明
     * @param candidates        候选冲突组
     * @param groupDeclares 候选组两种用途合并声明
     */
    public static void assertResolvable(List<HrAttScopeData> selfDeclares,
                                        List<HrAttGroup> candidates,
                                        Map<Long, List<HrAttScopeData>> groupDeclares) {
        List<String> unresolvable = findUnresolvableGroupNames(selfDeclares, candidates, groupDeclares);
        if (!unresolvable.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_GROUP_SCOPE_CONFLICT, String.join("、", unresolvable));
        }
    }

    private static Collection<HrAttScopeData> filterDept(Collection<HrAttScopeData> declares) {
        return CollUtil.filterNew(declares,
                declare -> HrAttScopeObjectTypeEnum.DEPT.getCode().equals(declare.getObjectType()));
    }
}
