package com.huake.erp.user.service;

import cn.hutool.core.exceptions.ExceptionUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.req.ImportOperatorContext;
import com.huake.erp.user.vo.resp.UserImportFromTenantRespVo;
import com.huake.erp.user.vo.resp.UserImportTaskVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 从租户导入用户-异步任务执行器（独立 Bean，确保 @Async 经 Spring 代理生效）
 * <p>
 * 说明：原 {@link UserImportFromTenantAsyncService#submitTask} 直接调用同类的 execute 方法，
 * 属于自调用（self-invocation），会绕过 AOP 代理导致 {@link Async} 不生效、导入在 HTTP 线程内同步执行。
 * 将异步执行逻辑抽到独立 Bean，由 submitTask 跨 Bean 调用即可真正异步。
 *
 * @author kimi
 * @since 2024-10-24
 */
@Slf4j
@Component
public class UserImportFromTenantTaskExecutor {

    /**
     * Redis 任务进度 key 前缀
     */
    private static final String TASK_KEY_PREFIX = "user:import:task:";

    /**
     * 任务进度缓存时长（秒），30 分钟
     */
    private static final long TASK_TTL_SECONDS = 30 * 60L;

    @Resource
    private SysUserService sysUserService;

    /**
     * 异步执行导入任务
     *
     * @param taskId       任务ID
     * @param sourceUsers  源用户列表
     * @param sourceOrgId  源组织id
     * @param targetOrgId  目标组织id
     * @param ctx          操作人上下文
     * @param opUser       提交任务时的登录用户（HTTP 线程捕获），用于在异步线程注入 SecurityUtil 上下文
     */
    @Async("virThreadPoolExecutor")
    public void execute(String taskId, List<SysUser> sourceUsers, Long sourceOrgId,
                        Long targetOrgId, ImportOperatorContext ctx, SecurityUserInfo opUser) {
        // 注入操作人上下文：virThreadPoolExecutor 线程名前缀为 VIR_POOL_，而 SecurityUtil.getUser()
        // 仅对 COMMON_POOL_/MAIL_POOL_ 线程走 ThreadTokenStoreStrategy，其余线程取不到登录态会抛
        // "user credentials have expired!!!"。此处注入可让租户拦截器等依赖 SecurityUtil.getUser() 的逻辑正常运行。
        SecurityUtil.setUser(opUser);
        try {
            UserImportTaskVo task = getTask(taskId);
            if (task == null) {
                log.warn("导入任务不存在, taskId={}", taskId);
                return;
            }
            task.setStatus("RUNNING");
            saveTask(task);

            for (SysUser sourceUser : sourceUsers) {
                try {
                    if (!Objects.equals(sourceUser.getOrgId(), sourceOrgId)) {
                        throw new ServiceException(UserErrorCode.IMPORT_USER_NOT_IN_SOURCE_ORG);
                    }
                    sysUserService.importSingleUser(sourceUser, targetOrgId, ctx.getTenantId(),
                            ctx.getCurrentUserId(), ctx.getCurrentUserName());
                    task.incSuccess();
                } catch (ServiceException e) {
                    task.incFail();
                    task.getFailList().add(new UserImportFromTenantRespVo.UserImportFailVo(
                            sourceUser.getUserId(), sourceUser.getRealName(), e.getMessage()));
                } catch (Exception e) {
                    log.error("从租户导入用户失败, taskId={}, userId={}", taskId, sourceUser.getUserId(), e);
                    task.incFail();
                    task.getFailList().add(new UserImportFromTenantRespVo.UserImportFailVo(
                            sourceUser.getUserId(), sourceUser.getRealName(),
                            ExceptionUtil.getMessage(e)));
                }
                // 每处理一条更新一次进度
                saveTask(task);
            }
            task.finish();
            saveTask(task);
            log.info("导入任务完成, taskId={}, total={}, success={}, fail={}",
                    taskId, task.getTotal(), task.getSuccessCount(), task.getFailCount());
        } finally {
            // 清理异步线程的用户上下文，避免线程复用时串号
            SecurityUtil.clearUser();
        }
    }

    /**
     * 查询任务进度
     *
     * @param taskId 任务ID
     * @return 任务进度，不存在返回 null
     */
    public UserImportTaskVo getTask(String taskId) {
        if (taskId == null || taskId.isEmpty()) {
            return null;
        }
        return RedisUtil.strGet(TASK_KEY_PREFIX + taskId);
    }

    /**
     * 保存任务进度到 Redis
     */
    public void saveTask(UserImportTaskVo task) {
        RedisUtil.strSet(TASK_KEY_PREFIX + task.getTaskId(), task, TASK_TTL_SECONDS);
    }
}
