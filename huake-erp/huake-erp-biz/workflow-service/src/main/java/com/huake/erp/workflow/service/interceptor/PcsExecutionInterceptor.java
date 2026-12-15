package com.huake.erp.workflow.service.interceptor;

import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.workflow.util.PcsInterceptorUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 节点拦截器
 *
 * @author wangkai
 * @since 2023-02-27
 */
@Service
public class PcsExecutionInterceptor {

    @Resource
    private PcsInterceptorUtil interceptorUtil;

    /**
     * 拦截器
     *
     * @param execution 执行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void intercepted(PcsHiExecution execution) {
        interceptorUtil.executeInterceptor(execution);
    }
}
