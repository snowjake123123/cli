package com.huake.erp.workflow.util;

import cn.hutool.core.text.StrPool;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.aliyun.oss.common.utils.StringUtils;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.workflow.enums.PcsTaskEventEnum;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * 节点校验
 *
 * @author wangkai
 * @since 2023-03-13
 */
public final class BpmnValidTaskUtil {
    private static final Logger LOG = LoggerFactory.getLogger(BpmnValidTaskUtil.class);

    private BpmnValidTaskUtil() {
    }

    /**
     * 校验节点
     *
     * @param taskList 节点集合
     * @return 校验结果 true-校验通过，false-校验不通过
     */
    public static ErrorCodeModel valid(List<BpmnTask> taskList) {
        List<Integer> taskEvents = taskList.stream().map(task -> BpmnConvertUtil.convertTag2Event(task.getTag()))
                .toList();
        // 校验是否有Null节点
        if (!validNull(taskEvents)) {
            return PcsErrorCode.E1023;
        }
        // 校验是否拥有开始/结束节点，有且只有一个
        if (!validStartEndMore(taskEvents)) {
            return PcsErrorCode.E1024;
        }
        // 校验是否存在独立节点
        if (!validStandalone(taskList)) {
            return PcsErrorCode.E1025;
        }
        // 校验开始之后第一个节点是否是用户节点
        if (!validFirstUserTask(taskList)) {
            return PcsErrorCode.E1027;
        }
        // 校验审核人
        if (!validateJson(taskList)) {
            return PcsErrorCode.E1026;
        }
        return null;
    }

    /**
     * 校验是否有Null节点
     *
     * @param taskEvents 节点类型
     * @return true-校验通过，false-校验不通过
     */
    private static boolean validNull(List<Integer> taskEvents) {
        return taskEvents.stream().noneMatch(Objects::isNull);
    }

    /**
     * 校验是否拥有开始/结束节点
     *
     * @param taskEvents 节点类型
     * @return true-校验通过，false-校验不通过
     */
    private static boolean validStartEndMore(List<Integer> taskEvents) {
        // 是否存在开始、结束节点，有且只有一个
        return taskEvents.stream().filter(tec ->
                PcsTaskEventEnum.getByCode(tec) == PcsTaskEventEnum.START).count() == 1
                && taskEvents.stream().filter(tec ->
                PcsTaskEventEnum.getByCode(tec) == PcsTaskEventEnum.END).count() == 1;
    }

    /**
     * 校验开始之后第一个节点是否是用户节点, 且参与人必须是发起人
     *
     * @param taskList 节点
     * @return true-校验通过，false-校验不通过
     */
    private static boolean validFirstUserTask(List<BpmnTask> taskList) {
        BpmnTask startTask = taskList.stream().filter(t ->
                        PcsTaskEventEnum.getByCode(BpmnConvertUtil.convertTag2Event(t.getTag()))
                                == PcsTaskEventEnum.START)
                .findFirst().orElse(null);
        if (startTask == null) {
            return false;
        }
        BpmnTask firstUserTask = taskList.stream().filter(t ->
                t.getIncoming().equals(startTask.getOutgoing())
                        && PcsTaskEventEnum.getByCode(BpmnConvertUtil.convertTag2Event(t.getTag()))
                        == PcsTaskEventEnum.USER
        ).findFirst().orElse(null);
        if (firstUserTask == null) {
            return false;
        }
        try {
            JSONObject jsonObject = JSONObject.parseObject(firstUserTask.getParam().getAssignee());
            if (!jsonObject.containsKey("type") || !(jsonObject.get("type") instanceof String)) {
                return false;
            }
            String type = jsonObject.getString("type");
            return "author".equals(type);
        } catch (Exception e) {
            // 如果解析JSON时发生异常，返回false
            return false;
        }
    }

    /**
     * 校验是否存在独立节点
     *
     * @param taskList 节点对象
     * @return true-校验通过，false-校验不通过
     */
    private static boolean validStandalone(List<BpmnTask> taskList) {
        for (BpmnTask task : taskList) {
            if (!validStartEnd(task)) {
                return false;
            }
            if (
                    (PcsTaskEventEnum.getByCode(BpmnConvertUtil.convertTag2Event(task.getTag()))
                            == PcsTaskEventEnum.USER
                            ||
                            PcsTaskEventEnum.getByCode(BpmnConvertUtil.convertTag2Event(task.getTag()))
                                    == PcsTaskEventEnum.GATEWAY)
                            &&
                            (StringUtils.isNullOrEmpty(task.getIncoming())
                                    ||
                                    StringUtils.isNullOrEmpty(task.getOutgoing()))) {
                // 其他节点是否同时拥有输入输出流
                return false;
            }
        }
        return true;
    }

    /**
     * 校验开始结束节点
     *
     * @param task 节点
     * @return 是否通过
     */
    private static boolean validStartEnd(BpmnTask task) {
        if (PcsTaskEventEnum.getByCode(BpmnConvertUtil.convertTag2Event(task.getTag())) != PcsTaskEventEnum.START
                && PcsTaskEventEnum.getByCode(
                BpmnConvertUtil.convertTag2Event(task.getTag())) != PcsTaskEventEnum.END) {
            return true;
        }
        if (PcsTaskEventEnum.getByCode(BpmnConvertUtil.convertTag2Event(task.getTag())) == PcsTaskEventEnum.START
                && !StringUtils.isNullOrEmpty(task.getOutgoing())
                && task.getOutgoing().split(StrPool.COMMA).length == 1) {
            return true;
        }
        return PcsTaskEventEnum.getByCode(BpmnConvertUtil.convertTag2Event(task.getTag()))
                == PcsTaskEventEnum.END
                && !StringUtils.isNullOrEmpty(task.getIncoming());
    }


    public static boolean validateJson(List<BpmnTask> taskList) {
        return taskList.stream().noneMatch(t -> {
            if (PcsTaskEventEnum.USER.getCode().equals(BpmnConvertUtil.convertTag2Event(t.getTag()))) {
                if (StringUtils.isNullOrEmpty(t.getParam().getAssignee())) {
                    LOG.info("审核人不能为空");
                    //审核人不能为空
                    return true;
                }
                try {
                    JSONObject jsonObject = JSONObject.parseObject(t.getParam().getAssignee());

                    // 校验type字段是否存在并且是字符串类型
                    if (!jsonObject.containsKey("type") || !(jsonObject.get("type") instanceof String)) {
                        LOG.info("type字段不存在或者不是字符串类型");
                        return true;
                    }

                    String type = jsonObject.getString("type");
                    JSONArray valueArray = jsonObject.getJSONArray("value");

                    // 根据type字段的值进行不同校验
                    switch (type) {
                        case "author":
                            // author类型的value应该是一个空数组
                            if (valueArray != null && valueArray.size() > 0) {
                                LOG.info("author value字段不为空");
                                return true;
                            }
                            break;
                        case "user":
                        case "role":
                            // user和role类型的value数组长度应该大于等于1
                            if (valueArray == null || valueArray.size() < 1) {
                                LOG.info("user/role value字段为空或长度小于1");
                                return true;
                            }
                            // 校验value数组中的元素是否为字符串
                            for (int i = 0; i < valueArray.size(); i++) {
                                if (!(valueArray.get(i) instanceof String)) {
                                    LOG.info("user/role value数组中的元素不是字符串");
                                    return true;
                                }
                            }
                            break;
                        case "direct_leader":
                        case "branch_leader":
                            // direct_leader和branch_leader类型的value数组长度应该大于等于1
                            if (valueArray == null || valueArray.size() < 1) {
                                LOG.info("direct_leader/branch_leader value字段为空或长度小于1");
                                return true;
                            }
                            // 校验value数组中的元素是否为整数
                            for (int i = 0; i < valueArray.size(); i++) {
                                if (!(valueArray.get(i) instanceof Integer)) {
                                    LOG.info("direct_leader/branch_leader value数组中的元素不是整数");
                                    return true;
                                }
                            }
                            break;
                        default:
                            LOG.info("type字段的值不正确");
                            // 如果type不是预定义的类型，则返回true
                            return true;
                    }
                    return false;
                } catch (Exception e) {
                    // 如果解析JSON时发生异常，返回true
                    return true;
                }
            }
            return false;
        });
    }
}
