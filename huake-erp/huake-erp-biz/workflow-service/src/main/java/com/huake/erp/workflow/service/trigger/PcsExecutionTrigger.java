package com.huake.erp.workflow.service.trigger;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.workflow.util.PcsTriggerUtil;
import com.huake.erp.workflow.util.ProcessUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 触发器
 *
 * @author wangkai
 * @since 2023-04-17
 */
@Service
public class PcsExecutionTrigger {

    @Resource
    private PcsTriggerUtil triggerUtil;

    /**
     * 执行流程通过触发器
     *
     * @param execution 流程运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeAgree(PcsHiExecution execution) {
        triggerUtil.executeAgree(execution);
        // 最后节点审核通过后 发消息给流程发起人提醒
        Long userId = execution.getUserId();
        ProcessUtil.pushTodo(MessageKeyEnum.APPROVE_AGREED_MSG, execution, CollUtil.newArrayList(userId));
    }

    /**
     * 执行流程驳回触发器
     *
     * @param execution 流程运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeReject(PcsHiExecution execution, String comment) {
        triggerUtil.executeReject(execution);
        // 任意节点审核驳回后 发消息给流程发起人提醒
        Long userId = execution.getUserId();
        if (StringUtils.isNotBlank(comment)) {
            ProcessUtil.pushRejectMsg(MessageKeyEnum.APPROVE_REJECT_REASON_MSG, execution, CollUtil.newArrayList(userId), comment);
        } else {
            ProcessUtil.pushTodo(MessageKeyEnum.APPROVE_REJECT_MSG, execution, CollUtil.newArrayList(userId));
        }
    }

    /**
     * 执行流程拒绝触发器
     *
     * @param execution 流程运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeReturn(PcsHiExecution execution, String comment) {
        triggerUtil.executeReturn(execution);
        // 任意节点审核拒绝后 发消息给流程发起人提醒
        Long userId = execution.getUserId();
        ProcessUtil.pushTodo(MessageKeyEnum.APPROVE_RETURN_MSG, execution, CollUtil.newArrayList(userId));
    }
}
