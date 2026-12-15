package com.huake.erp.hr.service.attendance.internal.result;

import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 员工业务日节点的差量写入计划。
 *
 * <p>由 {@code HrAttDayNodeSyncService#diff} 纯内存产出，描述「已有节点 → 目标节点」
 * 需要执行的四类写入。批量重算时可把多名员工的计划合并后一次性落库。</p>
 *
 * <p>序号仅在内存派生，落库只处理旧空键重建、失效、新增与字段更新，不再腾挪序号。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
@Getter
@Setter
public class HrAttDayNodeSyncDiff {

    /**
     * 是否需要一次性兼容重建。
     *
     * <p>为 {@code true} 时其余三组写入列表均为空，直接「删旧全插新」。</p>
     */
    private boolean rebuild;

    /** 节点全量重建时的旧节点 ID。 */
    private List<Long> rebuildDeleteIds = new ArrayList<>();

    /** 失效节点 ID。 */
    private List<Long> deletes = new ArrayList<>();

    /** 新增节点。 */
    private List<HrAttDayNode> inserts = new ArrayList<>();

    /** 字段发生变化、需要更新的保留节点。 */
    private List<HrAttDayNode> updates = new ArrayList<>();

    /**
     * 判断本次差量是否没有任何写入。
     *
     * @return 是否为空计划
     */
    public boolean isEmpty() {
        return !rebuild && rebuildDeleteIds.isEmpty()
                && deletes.isEmpty() && inserts.isEmpty() && updates.isEmpty();
    }
}
