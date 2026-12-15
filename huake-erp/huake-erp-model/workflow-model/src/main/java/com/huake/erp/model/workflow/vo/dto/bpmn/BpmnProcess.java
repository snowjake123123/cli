package com.huake.erp.model.workflow.vo.dto.bpmn;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * BPMN的流程对象
 *
 * @author wangkai
 * @since 2023-02-24
 */
@Setter
@Getter
@ToString
public class BpmnProcess {
    /**
     * 流程ID
     */
    private String id;
    /**
     * dom标签
     */
    private String tag;
    /**
     * 节点/流
     */
    private List<BpmnTask> tasks;
    /**
     * 图
     */
    private BpmnPlane plane;
}
