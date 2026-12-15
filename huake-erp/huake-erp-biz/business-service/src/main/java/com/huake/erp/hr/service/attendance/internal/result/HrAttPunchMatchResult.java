package com.huake.erp.hr.service.attendance.internal.result;

import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 打卡事实匹配结果。
 *
 * <p>节点由匹配器就地改写，本对象只承载需要落库的增量：
 * 被节点结果反向更新的打卡事件，以及本次发生变化的节点。调用方据此批量更新，
 * 不在匹配过程中逐条调用 Mapper。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
@Getter
@Setter
public class HrAttPunchMatchResult {

    /** 本次发生变化的节点。 */
    private List<HrAttDayNode> changedNodes = new ArrayList<>();


    /**
     * 记录一个发生变化的节点。
     *
     * @param node 节点
     */
    public void addChangedNode(HrAttDayNode node) {
        if (node != null) {
            changedNodes.add(node);
        }
    }
}
