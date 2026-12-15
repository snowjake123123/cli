package com.huake.erp.workflow.util;

import com.aliyun.oss.common.utils.StringUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.entity.PcsDeTransition;
import com.huake.erp.model.workflow.entity.PcsDeVariable;
import com.huake.erp.model.workflow.enums.PcsTaskEventEnum;
import com.huake.erp.model.workflow.vo.dto.PcsDeProcInstVo;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnCondition;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnTask;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * BPMN对象转换 工具类
 *
 * @author wangkai
 * @since 2023-03-01
 */
@Slf4j
public final class BpmnConvertUtil {

    private static final String SEQUENCE_FLOW = "sequenceFlow";

    private BpmnConvertUtil() {
    }

    /**
     * bpmn节点对象转数据层对象
     *
     * @param bpmnTaskList bpmn节点对象集合
     * @return 转换结果
     */
    public static List<PcsDeTask> convertTasks(List<BpmnTask> bpmnTaskList, PcsDeProcInstVo inst) {
        List<PcsDeTask> pcsDeTaskList = new ArrayList<>();

        List<BpmnTask> taskList = bpmnTaskList.stream().filter(task -> !SEQUENCE_FLOW.equals(task.getTag()))
                .toList();

        PcsDeTask preTask = null;
        for (BpmnTask task : taskList) {
            PcsDeTask pcsDeTask = new PcsDeTask();
            pcsDeTask.setBpmnId(task.getId());
            pcsDeTask.setPrompt(task.getPrompt());
            pcsDeTask.setInstId(inst.getId());
            pcsDeTask.setEvent(convertTag2Event(task.getTag()));
            pcsDeTask.setIsSubmit(Objects.nonNull(preTask)
                    && Objects.equals(PcsTaskEventEnum.START.getCode(), preTask.getEvent()));
            if (pcsDeTask.getEvent().equals(PcsTaskEventEnum.GATEWAY.getCode())
                    && task.getTag().equals(BpmnValidGatewayUtil.PARALLEL_GATEWAY)) {
                //并行网关
                pcsDeTask.setGatewayType(2);
            } else if (pcsDeTask.getEvent().equals(PcsTaskEventEnum.GATEWAY.getCode())
                    && task.getTag().equals(BpmnValidGatewayUtil.EXCLUSIVE_GATEWAY)) {
                //排他网关
                pcsDeTask.setGatewayType(1);
            } else {
                pcsDeTask.setGatewayType(0);
            }

            pcsDeTask.setDisplayName(task.getName());
            pcsDeTask.setAssignee(task.getParam().getAssignee());
            setAbnormalHandling(task.getParam().getAssigneeAbnormal(), pcsDeTask);
            pcsDeTask.setCcUser(task.getParam().getCcUser());
            pcsDeTask.setAssigneeType(task.getParam().getAssigneeType());
            pcsDeTask.setProportion(task.getParam().getProportion());
            convertTasksExtract(task, pcsDeTask);
            pcsDeTaskList.add(pcsDeTask);
            preTask = pcsDeTask;
        }

        return pcsDeTaskList;
    }

    /**
     * 根据assigneeAbnormal的值设置异常处理类型和处理人
     *
     * @param assigneeAbnormal 审批人异常处理字符串
     */
    private static void setAbnormalHandling(String assigneeAbnormal, PcsDeTask pcsDeTask) {
//        if (assigneeAbnormal == null || assigneeAbnormal.isEmpty()) {
//            // 根据业务逻辑决定默认值
//            throw new IllegalArgumentException("assigneeAbnormal cannot be null or empty");
//        }

        Integer abnormalType;
        String abnormalAssignee;
        switch (assigneeAbnormal) {
            case "AGREE":
                abnormalType = 1;
                abnormalAssignee = null; // 自动通过不需要处理人
                break;
            case "REJECT":
                abnormalType = 2;
                abnormalAssignee = null; // 自动拒绝不需要处理人
                break;
            case "FORWARD_ADMIN":
                abnormalType = 3;
                abnormalAssignee = "admin";
                break;
            case "FORWARD_GM":
                abnormalType = 3;
                abnormalAssignee = "gm";
                break;
            default:
                if (assigneeAbnormal.startsWith("_USER#")) {
                    abnormalType = 3; // 指定人员审批也归类为转交审批
                    abnormalAssignee = assigneeAbnormal.substring("_USER#".length());
                } else {
                    abnormalType = 1;
                    abnormalAssignee = null;
                }
                break;
        }
        pcsDeTask.setAbnormalType(abnormalType);
        pcsDeTask.setAbnormalAssignee(abnormalAssignee);
    }

    private static void convertTasksExtract(BpmnTask task, PcsDeTask pcsDeTask) {
        try {
            if (!StringUtils.isNullOrEmpty(task.getParam().getInterceptor())) {
                pcsDeTask.setInterceptor(Long.parseLong(task.getParam().getInterceptor()));
            }
            if (!StringUtils.isNullOrEmpty(task.getParam().getFrontTrigger())) {
                pcsDeTask.setFrontTrigger(task.getParam().getFrontTrigger());
            }
            if (!StringUtils.isNullOrEmpty(task.getParam().getRearTrigger())) {
                pcsDeTask.setRearTrigger(task.getParam().getRearTrigger());
            }
        } catch (NumberFormatException e) {
            log.error(e.getMessage());
        }
    }


    /**
     * bpmn流节点对象转数据层对象
     *
     * @param bpmnTaskList bpmn节点对象集合
     * @return 转换结果
     */
    public static List<PcsDeTransition> convertTransitions(List<BpmnTask> bpmnTaskList, List<PcsDeTask> taskList) {
        List<PcsDeTransition> transitions = new ArrayList<>();

        List<BpmnTask> flowList = bpmnTaskList.stream().filter(task -> SEQUENCE_FLOW.equals(task.getTag()))
                .toList();
        flowList.forEach(flow -> {
            PcsDeTask sourceTask = taskList.stream().filter(t -> t.getBpmnId().equals(flow.getSourceRef()))
                    .findAny().orElse(null);
            PcsDeTask targetTask = taskList.stream().filter(t -> t.getBpmnId().equals(flow.getTargetRef()))
                    .findAny().orElse(null);

            if (sourceTask == null || targetTask == null) {
                throw new ServiceException(PcsErrorCode.E1021);
            }
            PcsDeTransition transition = new PcsDeTransition();
            transition.setBpmnId(flow.getId());
            transition.setInstId(sourceTask.getInstId());
            transition.setSourceTaskId(sourceTask.getId());
            transition.setTargetTaskId(targetTask.getId());
            transition.setDisplayName(flow.getName());
            transitions.add(transition);
        });

        return transitions;
    }


    /**
     * bpmn流节点对象转数据层对象
     *
     * @param bpmnTaskList bpmn节点对象集合
     * @return 转换结果
     */
    public static List<PcsDeVariable> convertTransitionVariables(List<BpmnTask> bpmnTaskList,
                                                                 List<PcsDeTransition> transitionList) {
        List<PcsDeVariable> variableList = new ArrayList<>();

        List<BpmnTask> flowList = bpmnTaskList.stream()
                .filter(task -> SEQUENCE_FLOW.equals(task.getTag()))
                .toList();

        flowList.forEach(flow -> {
            PcsDeTransition transition = transitionList.stream()
                    .filter(t -> t.getBpmnId().equals(flow.getId()))
                    .findAny().orElse(null);

            if (transition == null) {
                throw new ServiceException(PcsErrorCode.E1022);
            }

            // 按优先级排序条件
            List<BpmnCondition> sortedConditions = flow.getConditions().stream()
                    .sorted((c1, c2) -> {
                        // 优先级高的排在前面，默认优先级为0
                        int p1 = c1.getPriority() != null ? c1.getPriority() : 0;
                        int p2 = c2.getPriority() != null ? c2.getPriority() : 0;
                        return Integer.compare(p2, p1);
                    })
                    .collect(Collectors.toList());

            sortedConditions.forEach(c -> {
                PcsDeVariable variable = new PcsDeVariable();
                variable.setInstId(transition.getInstId());
                variable.setTransitionId(transition.getId());
                variable.setVariable(c.getVariable());
                variable.setSymbol(Integer.valueOf(c.getSymbol()));
                variable.setValue(c.getValue());
                variable.setDisplayName(flow.getName());
                // 设置优先级
                variable.setPriority(c.getPriority() != null ? c.getPriority() : 0);
                variableList.add(variable);
            });
        });

        return variableList;
    }

    /**
     * BPMN标签名转换为节点类型
     *
     * @param tag 标签名
     * @return 节点类型
     */
    public static Integer convertTag2Event(String tag) {
        if ("task".equalsIgnoreCase(tag)
                || "userTask".equalsIgnoreCase(tag)) {
            return PcsTaskEventEnum.USER.getCode();
        } else if ("startEvent".equalsIgnoreCase(tag)) {
            return PcsTaskEventEnum.START.getCode();
        } else if ("endEvent".equalsIgnoreCase(tag)) {
            return PcsTaskEventEnum.END.getCode();
        } else if (BpmnValidGatewayUtil.PARALLEL_GATEWAY.equalsIgnoreCase(tag)
                || BpmnValidGatewayUtil.EXCLUSIVE_GATEWAY.equalsIgnoreCase(tag)) {
            return PcsTaskEventEnum.GATEWAY.getCode();
        }
        throw new ServiceException(PcsErrorCode.E1023);
    }
}
