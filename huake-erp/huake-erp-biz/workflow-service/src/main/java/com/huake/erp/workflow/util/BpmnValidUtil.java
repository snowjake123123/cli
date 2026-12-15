package com.huake.erp.workflow.util;

import com.aliyun.oss.common.utils.StringUtils;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnProcess;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnTask;

import java.util.List;
import java.util.Objects;

/**
 * BPMN解析结果校验 工具类
 *
 * @author wangkai
 * @since 2023-03-01
 */
public final class BpmnValidUtil {

    private BpmnValidUtil() {
    }


    /**
     * 校验
     *
     * @param process 流程对象
     * @return 校验结果 true-校验通过，false-校验不通过
     */
    public static ErrorCodeModel valid(BpmnProcess process) {
        //节点校验
        List<BpmnTask> taskList = process.getTasks().stream().filter(task -> !"sequenceFlow".equals(task.getTag()))
                .toList();
        //节点校验
        ErrorCodeModel e1 = BpmnValidTaskUtil.valid(taskList);
        if (e1 != null) {
            return e1;
        }
        //网关校验
        ErrorCodeModel e2 = BpmnValidGatewayUtil.valid(taskList);
        if (e2 != null) {
            return e2;
        }
        //流节点校验
        List<BpmnTask> flowList = process.getTasks().stream().filter(task -> "sequenceFlow".equals(task.getTag()))
                .toList();
        if (!validFlows(flowList)) {
            return PcsErrorCode.E1021;
        }
        return null;
    }


    /**
     * 流校验
     *
     * @param taskList 流节点集合
     * @return 校验结果 true-校验通过，false-校验不通过
     */
    private static boolean validFlows(List<BpmnTask> taskList) {
        // 是否有null流
        if (taskList.stream().anyMatch(Objects::isNull)) {
            return false;
        }
        // 是否存在独立流
        long hasStandalone = taskList.stream().filter(task ->
                !StringUtils.hasValue(task.getSourceRef()) && !StringUtils.hasValue(task.getTargetRef())
        ).count();

        return hasStandalone == 0;
    }
}
