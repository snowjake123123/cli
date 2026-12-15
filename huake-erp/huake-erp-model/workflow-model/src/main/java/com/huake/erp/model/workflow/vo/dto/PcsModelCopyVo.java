package com.huake.erp.model.workflow.vo.dto;

import com.huake.erp.model.workflow.entity.PcsDeProcInst;
import com.huake.erp.model.workflow.entity.PcsDeProcInstBpmn;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.entity.PcsReModel;
import com.huake.erp.model.workflow.entity.PcsReModelBpmn;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-08-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PcsModelCopyVo extends PcsReModel {
    @Serial
    private static final long serialVersionUID = -3936193627465471728L;

    /**
     * 流程模型Bpmn
     */
    private PcsReModelBpmn modelBpmn;

    /**
     * 流程实例
     */
    private PcsDeProcInst inst;

    /**
     * 流程实例Bpmn
     */
    private PcsDeProcInstBpmn instBpmn;

    /**
     * 节点实例
     */
    private List<PcsDeTask> taskList;
}
