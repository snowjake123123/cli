package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.hr.dao.attendance.HrAttTravelExpenseMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttTravelExpense;
import com.huake.erp.hr.service.attendance.port.HrAttTravelExpenseUnbindPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 财务侧出差取消解绑适配器，关联清理与可靠事件状态在同一事务提交。
 *
 * @author sunxk
 * @since 2026-11-26
 */
@Slf4j
@Service
public class FmsTravelExpenseUnbindPortAdapter implements HrAttTravelExpenseUnbindPort {

    @Resource
    private HrAttTravelExpenseMapper travelExpenseMapper;

    /**
     * 幂等删除指定出差的关联；取消只解除关联，已结算报销也不阻断取消，不改付款事实。
     *
     * @param apply 已通过取消审批的出差申请
     * @param expenses 本次加载的关联快照
     * @param eventKey 可靠事件幂等键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbind(HrAttApply apply, List<HrAttTravelExpense> expenses, String eventKey) {
        if (expenses.isEmpty()) {
            return;
        }
        int removed = travelExpenseMapper.delete(Wrappers.<HrAttTravelExpense>lambdaQuery()
                .eq(HrAttTravelExpense::getOrgId, apply.getOrgId())
                .eq(HrAttTravelExpense::getApplyId, apply.getId())
                .in(HrAttTravelExpense::getId, expenses.stream().map(HrAttTravelExpense::getId).toList()));
        log.info("出差取消解绑完成，eventKey={}，applyId={}，expenseIds={}，removed={}",
                eventKey, apply.getId(), expenses.stream().map(HrAttTravelExpense::getExpenseId).toList(), removed);
    }
}
