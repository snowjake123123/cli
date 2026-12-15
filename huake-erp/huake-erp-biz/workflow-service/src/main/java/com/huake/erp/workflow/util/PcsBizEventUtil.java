package com.huake.erp.workflow.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ClassUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.aliyun.oss.common.utils.StringUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.workflow.entity.PcsDeProcInst;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.entity.PcsHiFormData;
import com.huake.erp.model.workflow.entity.PcsReBizEvent;
import com.huake.erp.model.workflow.entity.PcsRuTask;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.workflow.service.PcsDeProcInstService;
import com.huake.erp.workflow.service.PcsHiFormDataService;
import com.huake.erp.workflow.service.PcsReBizEventService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author wangkai
 * @since 2023-03-10
 */
@Component
public class PcsBizEventUtil {
    @Resource
    private PcsHiFormDataService hiFormDataService;

    @Resource
    private PcsDeProcInstService deProcInstService;

    @Resource
    private PcsReBizEventService bizEventService;

    /**
     * 执行拦截器
     *
     * @param deTask 节点实例
     * @param task   待办节点
     */
    @Transactional(rollbackFor = Exception.class)
    public void execute(PcsDeTask deTask, PcsRuTask task) {
        PcsReBizEvent bizEvent = getInterceptor(deTask);
        if (Objects.isNull(bizEvent)) {
            return;
        }
        try {
            List<PcsHiFormData> params = getFormDatas(bizEvent, task);
            Object beanClass = getBean(bizEvent.getBeanName(), bizEvent.getClassName());
            Method method = getMethod(params, beanClass, bizEvent);
            execute(beanClass, method, params, bizEvent, task.getFormId());
        } catch (ClassNotFoundException e) {
            throw new ServiceException(PcsErrorCode.E2121);
        }
    }

    /**
     * 执行前置触发器
     *
     * @param deTask 节点实例
     * @param formId 单据ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeFront(PcsDeTask deTask, Long formId) {
        List<PcsReBizEvent> bizEventList = getFrontTrigger(deTask);
        for (PcsReBizEvent event : bizEventList) {
            executeTrigger(event, formId, PcsErrorCode.E2101);
        }
    }

    /**
     * 执行后置触发器
     *
     * @param deTask 节点实例
     * @param formId 单据ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeRear(PcsDeTask deTask, Long formId) {
        List<PcsReBizEvent> bizEventList = getRearTrigger(deTask);
        for (PcsReBizEvent event : bizEventList) {
            executeTrigger(event, formId, PcsErrorCode.E2111);
        }
    }

    /**
     * 执行流程通过触发器
     *
     * @param execution 流程运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeAgree(PcsHiExecution execution) {
        PcsDeProcInst inst = deProcInstService.getById(execution.getInstId());
        if (Objects.isNull(inst)) {
            throw new ServiceException(PcsErrorCode.E2112);
        }
        if (CharSequenceUtil.isEmpty(inst.getAgreeTrigger())) {
            return;
        }
        List<PcsReBizEvent> bizEventList = bizEventService.listByIds(
                Arrays.asList(inst.getAgreeTrigger().split(StrPool.COMMA)));
        for (PcsReBizEvent event : bizEventList) {
            executeTrigger(event, execution.getFormId(), PcsErrorCode.E2112);
        }
    }

    /**
     * 执行流程驳回触发器
     *
     * @param execution 流程运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeReject(PcsHiExecution execution) {
        PcsDeProcInst inst = deProcInstService.getById(execution.getInstId());
        if (Objects.isNull(inst)) {
            throw new ServiceException(PcsErrorCode.E2113);
        }
        if (CharSequenceUtil.isEmpty(inst.getRejectTrigger())) {
            return;
        }
        List<PcsReBizEvent> bizEventList = bizEventService.listByIds(
                Arrays.asList(inst.getRejectTrigger().split(StrPool.COMMA)));
        for (PcsReBizEvent event : bizEventList) {
            executeTrigger(event, execution.getFormId(), PcsErrorCode.E2113);
        }
    }

    /**
     * 执行流程拒绝触发器
     * 若未配置returnTrigger，则自动fallback执行rejectTrigger，
     * 保证拒绝时业务单据状态也能被正确更新
     *
     * @param execution 流程运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeReturn(PcsHiExecution execution) {
        PcsDeProcInst inst = deProcInstService.getById(execution.getInstId());
        if (Objects.isNull(inst)) {
            throw new ServiceException(PcsErrorCode.E2113);
        }
        // 优先执行returnTrigger，若未配置则fallback执行rejectTrigger
        String triggerIds = inst.getReturnTrigger();
        if (CharSequenceUtil.isEmpty(triggerIds)) {
            triggerIds = inst.getRejectTrigger();
        }
        if (CharSequenceUtil.isEmpty(triggerIds)) {
            return;
        }
        List<PcsReBizEvent> bizEventList = bizEventService.listByIds(
                Arrays.asList(triggerIds.split(StrPool.COMMA)));
        for (PcsReBizEvent event : bizEventList) {
            executeTrigger(event, execution.getFormId(), PcsErrorCode.E2113);
        }
    }

    /**
     * 执行取消流程触发器
     *
     * @param execution 流程运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeCancel(PcsHiExecution execution) {
        PcsDeProcInst inst = deProcInstService.getById(execution.getInstId());
        if (Objects.isNull(inst)) {
            throw new ServiceException(PcsErrorCode.E2114);
        }
        if (CharSequenceUtil.isEmpty(inst.getCancelTrigger())) {
            return;
        }
        List<PcsReBizEvent> bizEventList = bizEventService.listByIds(
                Arrays.asList(inst.getCancelTrigger().split(StrPool.COMMA)));
        for (PcsReBizEvent event : bizEventList) {
            executeTrigger(event, execution.getFormId(), PcsErrorCode.E2114);
        }
    }

    /**
     * 执行触发器
     *
     * @param bizEvent 事件
     * @param formId   单据ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeTrigger(PcsReBizEvent bizEvent, Long formId, ErrorCodeModel errMsg) {
        if (Objects.isNull(bizEvent)) {
            return;
        }
        Object beanClass;
        Method method;
        try {
            beanClass = getBean(bizEvent.getBeanName(), bizEvent.getClassName());
            method = getMethod(beanClass, bizEvent.getMethodName());
        } catch (ClassNotFoundException e) {
            throw new ServiceException(errMsg);
        }
        execute(beanClass, method, formId);
    }

    /**
     * 查询拦截器
     *
     * @param deTask 节点实例
     * @return 事件配置
     */
    public PcsReBizEvent getInterceptor(PcsDeTask deTask) {
        if (Objects.isNull(deTask)
                || Objects.isNull(deTask.getInterceptor())) {
            return null;
        }
        return bizEventService.getById(deTask.getInterceptor());
    }

    /**
     * 查询前置触发器
     *
     * @param deTask 节点实例
     * @return 事件配置
     */
    public List<PcsReBizEvent> getFrontTrigger(PcsDeTask deTask) {
        if (Objects.isNull(deTask)
                || CharSequenceUtil.isEmpty(deTask.getFrontTrigger())) {
            return new ArrayList<>();
        }
        return bizEventService.listByIds(Arrays.asList(deTask.getFrontTrigger().split(StrPool.COMMA)));
    }

    /**
     * 查询后置触发器
     *
     * @param deTask 节点实例
     * @return 事件配置
     */
    public List<PcsReBizEvent> getRearTrigger(PcsDeTask deTask) {
        if (Objects.isNull(deTask)
                || CharSequenceUtil.isEmpty(deTask.getRearTrigger())) {
            return new ArrayList<>();
        }
        return bizEventService.listByIds(Arrays.asList(deTask.getRearTrigger().split(StrPool.COMMA)));
    }

    /**
     * 查询参数
     *
     * @param bizEvent 配置
     * @param task     待办节点
     * @return 参数
     */
    public List<PcsHiFormData> getFormDatas(PcsReBizEvent bizEvent, PcsRuTask task) {
        if (StringUtils.isNullOrEmpty(bizEvent.getVariables())) {
            return new ArrayList<>();
        }
        List<PcsHiFormData> formDataList = hiFormDataService.getByExecutionId(task.getExecutionId());
        return formDataList.stream()
                .filter(fd -> Arrays.asList(bizEvent.getVariables().split(StrPool.COMMA)).contains(fd.getFCol()))
                .toList();
    }

    /**
     * 获取拦截器Class
     *
     * @param beanName     Spring Bean名
     * @param beanFullName 包.类名
     * @return Class对象
     * @throws ClassNotFoundException 拦截器异常
     */
    public Object getBean(String beanName, String beanFullName) throws ClassNotFoundException {
        Object beanClass;
        if (!StringUtils.isNullOrEmpty(beanName) && !StringUtils.isNullOrEmpty(beanFullName)) {
            beanClass = SpringUtil.getBean(beanName, Class.forName(beanFullName));
        } else if (!StringUtils.isNullOrEmpty(beanName)) {
            beanClass = SpringUtil.getBean(beanName);
        } else if (!StringUtils.isNullOrEmpty(beanFullName)) {
            beanClass = SpringUtil.getBean(Class.forName(beanFullName));
        } else {
            throw new ServiceException(PcsErrorCode.E2121);
        }
        if (beanClass == null) {
            throw new ServiceException(PcsErrorCode.E2121);
        }
        return beanClass;
    }

    /**
     * 获取方法
     *
     * @param params    方法参数
     * @param beanClass bean对象
     * @param bizEvent  方法名
     * @return 方法对象
     */
    public Method getMethod(List<PcsHiFormData> params, Object beanClass, PcsReBizEvent bizEvent) {
        Method method;
        if (CharSequenceUtil.isNotBlank(bizEvent.getVariables()) && CollUtil.isNotEmpty(params)) {
            List<String> pms = Arrays.asList(bizEvent.getVariables().split(StrPool.COMMA));
            Class<?>[] paramTypes = new Class[pms.size()];
            AtomicInteger ptIndex = new AtomicInteger(0);
            pms.forEach(p -> {
                if (p.equals("formId")) {
                    paramTypes[ptIndex.getAndIncrement()] = Long.class;
                } else {
                    PcsHiFormData fd = params.stream().filter(pm -> pm.getFCol().equals(p)).findFirst().orElse(null);
                    if (fd == null) {
                        throw new ServiceException(PcsErrorCode.E2122);
                    }
                    paramTypes[ptIndex.getAndIncrement()] = ClassUtil.loadClass(fd.getFType());
                }
            });
            method = ReflectUtil.getMethod(beanClass.getClass(), bizEvent.getMethodName(), paramTypes);
        } else {
            method = ReflectUtil.getMethod(beanClass.getClass(), bizEvent.getMethodName());
        }
        if (Objects.isNull(method)) {
            throw new ServiceException(PcsErrorCode.E2121);
        }
        return method;
    }

    /**
     * 获取方法
     *
     * @param beanClass  bean对象
     * @param methodName 方法名
     * @return 方法对象
     */
    public Method getMethod(Object beanClass, String methodName) {
        Method method = ReflectUtil.getMethod(beanClass.getClass(), methodName, Long.class);
        if (Objects.isNull(method)) {
            throw new ServiceException(PcsErrorCode.E2123);
        }
        return method;
    }

    /**
     * 执行方法
     *
     * @param beanClass    bean对象
     * @param method       方法名
     * @param formDataList 业务数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void execute(Object beanClass,
                        Method method,
                        List<PcsHiFormData> formDataList,
                        PcsReBizEvent bizEvent,
                        Long formId) {
        if (CharSequenceUtil.isNotBlank(bizEvent.getVariables()) && CollUtil.isNotEmpty(formDataList)) {
            List<String> pms = Arrays.asList(bizEvent.getVariables().split(StrPool.COMMA));
            Object[] params = getParams(pms, formId, formDataList);
            PcsBizEventResult rs = ReflectUtil.invoke(beanClass, method, params);
            if (!rs.isResult()) {
                throw new ServiceException(rs.errorCode(), rs.getArgs());
            }
            return;
        }
        PcsBizEventResult rs = ReflectUtil.invoke(beanClass, method);
        if (!rs.isResult()) {
            throw new ServiceException(rs.errorCode(), rs.getArgs());
        }
    }

    /**
     * 组装方法参数
     *
     * @param pms          变量名
     * @param formId       表单ID
     * @param formDataList 表单数据
     * @return 参数
     */
    public Object[] getParams(List<String> pms, Long formId, List<PcsHiFormData> formDataList) {
        Object[] params = new Object[pms.size()];
        AtomicInteger ptIndex = new AtomicInteger(0);
        pms.forEach(p -> {
            if (p.equals("formId")) {
                params[ptIndex.getAndIncrement()] = formId;
            } else {
                PcsHiFormData fd = formDataList.stream().filter(pm -> pm.getFCol().equals(p))
                        .findFirst().orElse(null);
                if (fd == null) {
                    throw new ServiceException(PcsErrorCode.E2122);
                }
                if (Objects.nonNull(fd.getFType())) {
                    params[ptIndex.getAndIncrement()] = Convert.convert(
                            ClassUtil.loadClass(fd.getFType()), fd.getFVal());
                } else {
                    params[ptIndex.getAndIncrement()] = fd.getFVal();
                }
            }
        });
        return params;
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
        } catch (Exception e) {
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
