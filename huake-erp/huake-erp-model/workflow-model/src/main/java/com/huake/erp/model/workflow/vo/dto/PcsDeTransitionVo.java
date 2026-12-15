package com.huake.erp.model.workflow.vo.dto;

import com.huake.erp.model.workflow.entity.PcsDeTransition;
import com.huake.erp.model.workflow.entity.PcsDeVariable;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-03-07
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
public class PcsDeTransitionVo extends PcsDeTransition {
    /**
     * 路由条件
     */
    private List<PcsDeVariable> variables;
}
