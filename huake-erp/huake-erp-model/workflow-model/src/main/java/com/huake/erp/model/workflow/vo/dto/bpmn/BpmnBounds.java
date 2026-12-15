package com.huake.erp.model.workflow.vo.dto.bpmn;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 节点坐标
 *
 * @author wangkai
 * @since 2023-02-24
 */
@Setter
@Getter
@ToString
public class BpmnBounds {
    /**
     * 横坐标
     */
    private Integer x;
    /**
     * 纵坐标
     */
    private Integer y;
    /**
     * 宽
     */
    private Integer width;
    /**
     * 高
     */
    private Integer height;
}
