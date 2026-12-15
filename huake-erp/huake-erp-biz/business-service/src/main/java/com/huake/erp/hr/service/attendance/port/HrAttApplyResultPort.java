package com.huake.erp.hr.service.attendance.port;

import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttPatch;

import java.util.Date;
import java.util.List;

/**
 * 申请组调用结果组的幂等重算端口。
 *
 * <p>实现方只能重算申请实际影响的用户、日期和节点，并必须以 eventKey 保证可重入。
 * 端口未装配时，申请组可靠事件会保留待重试状态，不能以空实现吞掉业务影响。</p>
 *
 * @author xiaokang
 * @since 2026-09-20
 */
public interface HrAttApplyResultPort {

    /**
     * 重算非补卡申请通过或整单取消的受影响范围。
     *
     * @param apply    申请快照
     * @param cancel   是否为取消生效
     * @param eventKey 可靠事件幂等键
     */
    void recalculate(HrAttApply apply, boolean cancel, String eventKey);

    /**
     * 重算非补卡申请通过或整单取消的受影响范围，并并入事件负载固化的额外日期。
     *
     * @param apply      申请快照
     * @param cancel     是否为取消生效
     * @param eventKey   可靠事件幂等键
     * @param extraDates 事件创建时固化的额外业务日，可空；非空时与申请当前覆盖范围取并集
     */
    void recalculate(HrAttApply apply, boolean cancel, String eventKey, List<Date> extraDates);

    /**
     * 落账补卡事实并重算目标节点。
     *
     * @param apply    补卡申请
     * @param patch    补卡快照
     * @param eventKey 可靠事件幂等键
     */
    void postPatch(HrAttApply apply, HrAttPatch patch, String eventKey);

    /**
     * 撤销补卡事实并重算目标节点。
     *
     * @param apply    补卡申请
     * @param patch    补卡快照
     * @param eventKey 可靠事件幂等键
     */
    void revokePatch(HrAttApply apply, HrAttPatch patch, String eventKey);
}
