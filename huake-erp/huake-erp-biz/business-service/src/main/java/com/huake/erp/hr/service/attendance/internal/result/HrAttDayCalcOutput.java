package com.huake.erp.hr.service.attendance.internal.result;

import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 员工业务日重算输出：待落库的增量。
 *
 * <p>本对象描述「这次重算要写什么」，不执行任何数据库操作。落库顺序固定为：
 * 节点差量 → 日结果。每名员工的输出在该员工业务日的独立事务内提交。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
@Getter
@Setter
public class HrAttDayCalcOutput {

    /**
     * 本轮申请覆盖与有效工作区间，定点事实更新复用分钟口径，不重算申请额度。
     */
    private HrAttDayNodeComposeResult composeResult;

    /**
     * 计算后的完整节点，包含稳定nodeKey、段号及原基础端点。
     */
    private List<HrAttDayNode> nodes = new ArrayList<>();

    /**
     * 节点差量写入计划。
     */
    private HrAttDayNodeSyncDiff nodeDiff = new HrAttDayNodeSyncDiff();

    /**
     * 事实匹配后的节点变更，不回写或复制原始打卡事实。
     */
    private HrAttPunchMatchResult matchResult = new HrAttPunchMatchResult();

    /**
     * 免打卡人员日：不生成节点和日结果，节点差量仅失效已有原生节点。
     */
    private boolean noAttendance;

    /**
     * 持续人员日投影，未完成计算时dayStatus为空，不删除日记录。
     */
    private HrAttDayResult dayResult;

}
