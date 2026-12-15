package com.huake.erp.model.workflow.vo.dto.bpmn;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 流转条件对象
 *
 * @author wangkai
 * @since 2023-02-28
 */
@Setter
@Getter
@ToString
public class BpmnCondition {
    /**
     * 变量名
     */
    private String variable;
    /**
     * 运算符
     */
    private String symbol;
    /**
     * 值
     */
    private String value;
    /**
     * 优先级
     */
    private Integer priority;
}
