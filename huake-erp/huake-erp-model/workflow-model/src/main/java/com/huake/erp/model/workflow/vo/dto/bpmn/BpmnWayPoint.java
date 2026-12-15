package com.huake.erp.model.workflow.vo.dto.bpmn;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 流坐标
 *
 * @author wangkai
 * @since 2023-02-24
 */
@Setter
@Getter
@ToString
public class BpmnWayPoint {
    /**
     * 横坐标
     */
    private Integer x;
    /**
     * 纵坐标
     */
    private Integer y;
}
