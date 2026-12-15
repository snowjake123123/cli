package com.huake.erp.model.workflow.vo.dto.bpmn;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * BPMN的流程节点对象
 *
 * @author wangkai
 * @since 2023-02-24
 */
@Setter
@Getter
@ToString
public class BpmnTask {
    /**
     * 节点ID
     */
    private String id;
    /**
     * dom标签
     */
    private String tag;
    /**
     * 节点名称
     */
    private String name;
    /**
     * 入口
     */
    private String incoming;
    /**
     * 出口
     */
    private String outgoing;
    /**
     * 流转起点
     */
    private String sourceRef;
    /**
     * 流转目标
     */
    private String targetRef;
    /**
     * 提示信息
     */
    private String prompt;
    /**
     * 流转条件
     */
    private List<BpmnCondition> conditions;
    /**
     * 自定义参数
     */
    private BpmnTaskParam param;
    /**
     * 状态, 0-未执行，1-已执行
     */
    private Integer done;
    /**
     * 审核结果, 0-待处理，1-审核通过，2-审核驳回
     */
    private Integer result;
}
