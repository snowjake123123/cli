package com.huake.erp.model.workflow.vo.dto.bpmn;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-02-28
 */
@Setter
@Getter
@ToString
public class BpmnPlane {
    /**
     * 流程ID
     */
    private String id;

    /**
     * 节点图信息
     */
    private List<BpmnShape> shapes;
    /**
     * 流图信息
     */
    private List<BpmnEdge> edges;
}
