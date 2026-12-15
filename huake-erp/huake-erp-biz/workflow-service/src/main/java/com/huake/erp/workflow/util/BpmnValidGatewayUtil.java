package com.huake.erp.workflow.util;

import cn.hutool.core.text.StrPool;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnTask;

import java.util.List;

/**
 * 网关校验
 *
 * @author wangkai
 * @since 2023-03-13
 */
public final class BpmnValidGatewayUtil {

    private BpmnValidGatewayUtil() {
    }

    /**
     * 排他网关
     */
    public static final String EXCLUSIVE_GATEWAY = "exclusiveGateway";
    /**
     * 并行网关
     */
    public static final String PARALLEL_GATEWAY = "parallelGateway";

    /**
     * 校验网关
     *
     * @param taskList 节点集合
     * @return 校验结果 true-校验通过，false-校验不通过
     */
    public static ErrorCodeModel valid(List<BpmnTask> taskList) {
        // 校验排他网关
        if (!validExclusive(taskList)) {
            return PcsErrorCode.E1031;
        }
        // 校验并行网关
        return validParallel(taskList);
    }

    /**
     * 校验排他网关
     *
     * @param taskList 节点集合
     * @return 校验结果 true-校验通过，false-校验不通过
     */
    private static boolean validExclusive(List<BpmnTask> taskList) {
        //输出流大于1
        return taskList.stream().noneMatch(t -> t.getTag().equals(EXCLUSIVE_GATEWAY)
                && t.getOutgoing().split(StrPool.COMMA).length == 1);
    }


    /**
     * 校验并行网关
     *
     * @param taskList 节点集合
     * @return 校验结果 true-校验通过，false-校验不通过
     */
    private static ErrorCodeModel validParallel(List<BpmnTask> taskList) {
        //不存在并行网关，直接校验通过
        if (taskList.stream().noneMatch(t -> t.getTag().equals(PARALLEL_GATEWAY))) {
            return null;
        }
        //最少2个
        if (!validParallel1(taskList)) {
            return PcsErrorCode.E1032;
        }
        //第一个输出流大于1
        if (!validParallel2(taskList)) {
            return PcsErrorCode.E1033;
        }
        //3、最后一个输入流大于1，且输出流等于1
        if (!validParallel3(taskList)) {
            return PcsErrorCode.E1034;
        }
        return null;
    }


    /**
     * 校验并行网关 - 1.并行网关数量可为不存在，如果存在则最少需2个
     *
     * @param taskList 节点集合
     * @return 校验结果 true-校验通过，false-校验不通过
     */
    private static boolean validParallel1(List<BpmnTask> taskList) {
        return taskList.stream().filter(t -> t.getTag().equals(PARALLEL_GATEWAY)).count() > 1;
    }

    /**
     * 校验并行网关 - 2.第一个并行网关一定是fork，输出流必须大于1
     *
     * @param taskList 节点集合
     * @return 校验结果 true-校验通过，false-校验不通过
     */
    private static boolean validParallel2(List<BpmnTask> taskList) {
        BpmnTask firstTask = taskList.stream().filter(t -> t.getTag().equals(PARALLEL_GATEWAY))
                .findFirst().orElse(null);
        return firstTask != null && firstTask.getOutgoing().split(StrPool.COMMA).length > 1;
    }

    /**
     * 校验并行网关 - 3.最后一个并行网关一定是join，输入流必须大于1，且输出流等于1
     *
     * @param taskList 节点集合
     * @return 校验结果 true-校验通过，false-校验不通过
     */
    private static boolean validParallel3(List<BpmnTask> taskList) {
        List<BpmnTask> tasks = taskList.stream().filter(t -> t.getTag().equals(PARALLEL_GATEWAY))
                .toList();
        BpmnTask lastTask = tasks.get(tasks.size() - 1);
        return lastTask.getIncoming().split(StrPool.COMMA).length > 1
                && lastTask.getOutgoing().split(StrPool.COMMA).length == 1;
    }
}
