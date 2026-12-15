package com.huake.erp.workflow.util;

import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.workflow.entity.PcsHiEvent;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.workflow.service.PcsHiEventService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;

/**
 * 触发器工具
 *
 * @author wangkai
 * @since 2023-03-10
 */
@Slf4j
@Component
public class PcsTriggerUtil {

    @Resource
    private PcsHiEventService hiEventService;

    /**
     * 执行流程通过触发器
     *
     * @param execution 流程运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeAgree(PcsHiExecution execution) {
        List<PcsHiEvent> triggers = hiEventService.listTriggerForExecution(execution.getId(), PcsHiTriggerEnum.AGREE);
        log.info("executeAgree 查询到触发器数量: {}, executionId={}, formId={}", triggers.size(), execution.getId(), execution.getFormId());
        for (PcsHiEvent trigger : triggers) {
            log.info("executeAgree 开始执行触发器: beanName={}, methodName={}, formId={}",
                    trigger.getBeanName(), trigger.getMethodName(), execution.getFormId());
            executeTrigger(trigger, execution.getFormId());
            log.info("executeAgree 触发器执行成功: beanName={}, methodName={}, formId={}",
                    trigger.getBeanName(), trigger.getMethodName(), execution.getFormId());
        }
    }

    /**
     * 执行流程驳回触发器
     *
     * @param execution 流程运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeReject(PcsHiExecution execution) {
        List<PcsHiEvent> triggers = hiEventService.listTriggerForExecution(execution.getId(), PcsHiTriggerEnum.REJECT);
        for (PcsHiEvent trigger : triggers) {
            executeTrigger(trigger, execution.getFormId());
        }
    }

    /**
     * 执行流程拒绝触发器
     * 若未绑定RETURN触发器，则自动fallback执行REJECT触发器，
     * 保证拒绝时业务单据状态也能被正确更新
     *
     * @param execution 流程运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeReturn(PcsHiExecution execution) {
        List<PcsHiEvent> triggers = hiEventService.listTriggerForExecution(execution.getId(), PcsHiTriggerEnum.RETURN);
        if (triggers.isEmpty()) {
            // 未绑定RETURN触发器时，fallback执行REJECT触发器
            log.info("executeReturn 未找到RETURN触发器，fallback执行REJECT触发器. executionId={}, formId={}", execution.getId(), execution.getFormId());
            triggers = hiEventService.listTriggerForExecution(execution.getId(), PcsHiTriggerEnum.REJECT);
        }
        for (PcsHiEvent trigger : triggers) {
            executeTrigger(trigger, execution.getFormId());
        }
    }

    /**
     * 执行触发器
     *
     * @param trigger 触发方法
     * @param formId  单据ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeTrigger(PcsHiEvent trigger, Long formId) {
        if (Objects.isNull(trigger)) {
            return;
        }
        Object beanClass = SpringUtil.getBean(trigger.getBeanName());
        Method method = getMethod(beanClass, trigger.getMethodName());
        execute(beanClass, method, formId);
    }

    /**
     * 获取方法
     *
     * @param beanClass  bean对象
     * @param methodName 方法名
     * @return 方法对象
     */
    private Method getMethod(Object beanClass, String methodName) {
        Method method = ReflectUtil.getMethod(beanClass.getClass(), methodName, Long.class);
        if (Objects.isNull(method)) {
            throw new ServiceException(PcsErrorCode.E2123);
        }
        return method;
    }

    /**
     * 执行方法
     *
     * @param beanClass bean对象
     * @param method    方法名
     * @param formId    单据ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void execute(Object beanClass, Method method, Long formId) {
        if (Objects.isNull(beanClass) || Objects.isNull(method)) {
            throw new ServiceException(PcsErrorCode.E4213);
        }
        if (Objects.isNull(formId)) {
            throw new ServiceException(PcsErrorCode.E4214);
        }
        PcsBizEventResult rs;
        try {
            rs = ReflectUtil.invokeRaw(beanClass, method, formId);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            Throwable root = ObjectUtil.defaultIfNull(ExceptionUtil.getRootCause(e), e);
            log.error("执行触发器方法[{}]失败，formId={} beanClass={}，根因异常：{}",
                    method.getName(), formId, beanClass.getClass().getName(),
                    ExceptionUtil.getMessage(root), e);
            if (root instanceof ServiceException) {
                throw (ServiceException) root;
            }
            if (root instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (root instanceof Error error) {
                throw error;
            }
            throw new ServiceException(e);
        }
        if (Objects.isNull(rs)) {
            throw new ServiceException(PcsErrorCode.E4215,
                    beanClass.getClass().getName(), method.getName());
        }
        if (!rs.isResult()) {
            throw new ServiceException(rs.errorCode(), rs.getArgs());
        }
    }
}
