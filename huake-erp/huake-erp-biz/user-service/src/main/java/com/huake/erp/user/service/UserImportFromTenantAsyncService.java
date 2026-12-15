package com.huake.erp.user.service;

import cn.hutool.core.util.IdUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.req.ImportOperatorContext;
import com.huake.erp.user.vo.req.UserImportFromTenantReqVo;
import com.huake.erp.user.vo.resp.UserImportTaskVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 从租户导入用户-异步任务提交入口
 * <p>
 * 仅负责参数校验、加载源用户、初始化任务并触发异步执行；
 * 真正的异步执行逻辑见 {@link UserImportFromTenantTaskExecutor}（独立 Bean，确保 @Async 经代理生效）。
 *
 * @author kimi
 * @since 2024-10-24
 */
@Slf4j
@Service
public class UserImportFromTenantAsyncService {

    @Resource
    private SysUserService sysUserService;

    @Resource
    private UserImportFromTenantTaskExecutor importTaskExecutor;

    /**
     * 提交导入任务
     *
     * @param req    导入请求
     * @param ctx    操作人上下文
     * @return 任务ID
     */
    public BaseResult<String> submitTask(UserImportFromTenantReqVo req, ImportOperatorContext ctx) {
        // 校验并加载源用户
        BaseResult<List<SysUser>> prepareResult = sysUserService.prepareImportFromTenant(req);
        if (!prepareResult.isSuccess()) {
            return BaseResult.ofFail(prepareResult.getCode(), prepareResult.getMsg());
        }
        List<SysUser> sourceUsers = prepareResult.getData();

        // 生成任务ID
        String taskId = IdUtil.fastSimpleUUID();

        // 初始化任务进度
        UserImportTaskVo task = new UserImportTaskVo();
        task.setTaskId(taskId);
        task.setStatus("PENDING");
        task.setTotal(sourceUsers.size());
        task.setProcessed(0);
        task.setSuccessCount(0);
        task.setFailCount(0);
        task.setProgress(0);
        task.setStartTime(new Date());
        importTaskExecutor.saveTask(task);

        // 计算目标组织
        Long targetOrgId = Objects.isNull(req.getTargetOrgId()) ? ctx.getOrgId() : req.getTargetOrgId();

        // 捕获当前登录用户上下文（HTTP 线程内可用），交给异步 worker 线程注入，
        // 否则租户拦截器等依赖 SecurityUtil.getUser() 的逻辑会在 VIR_POOL 线程抛 "user credentials have expired"
        SecurityUserInfo opUser = SecurityUtil.getUser();

        // 跨 Bean 调用触发异步执行（经 Spring 代理，@Async 真正生效）
        importTaskExecutor.execute(taskId, sourceUsers, req.getSourceOrgId(), targetOrgId, ctx, opUser);
        return BaseResult.ofSuccess(taskId);
    }

    /**
     * 查询任务进度
     *
     * @param taskId 任务ID
     * @return 任务进度，不存在返回 null
     */
    public UserImportTaskVo getTask(String taskId) {
        return importTaskExecutor.getTask(taskId);
    }
}
