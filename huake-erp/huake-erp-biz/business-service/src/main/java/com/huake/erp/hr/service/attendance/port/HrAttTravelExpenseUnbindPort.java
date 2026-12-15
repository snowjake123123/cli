package com.huake.erp.hr.service.attendance.port;

import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttTravelExpense;

import java.util.List;

/**
 * 申请组调用财务组解除出差报销关联的幂等端口。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
public interface HrAttTravelExpenseUnbindPort {

    /**
     * 幂等解除报销与出差申请的关联，已结算不阻断出差取消，不修改财务付款事实。
     *
     * @param apply    已通过取消审批、等待逆向处理完成的出差申请
     * @param expenses 待解绑报销快照
     * @param eventKey 可靠事件幂等键
     */
    void unbind(HrAttApply apply, List<HrAttTravelExpense> expenses, String eventKey);
}
