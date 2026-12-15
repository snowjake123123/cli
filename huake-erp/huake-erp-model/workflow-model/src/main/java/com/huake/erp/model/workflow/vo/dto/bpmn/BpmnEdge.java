package com.huake.erp.model.workflow.vo.dto.bpmn;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * BPMN的流坐标对象
 *
 * @author wangkai
 * @since 2023-02-24
 */
@Setter
@Getter
@ToString
public class BpmnEdge {
    /**
     * 坐标ID
     */
    private String id;
    /**
     * 节点ID
     */
    private String targetId;
    /**
     * 坐标
     */
    private List<BpmnWayPoint> wayPointer;
    /**
     * 文本坐标
     */
    private BpmnLabel label;
}
