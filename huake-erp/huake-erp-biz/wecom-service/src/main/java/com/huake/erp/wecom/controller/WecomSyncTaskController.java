package com.huake.erp.wecom.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wecom.service.WecomSyncTaskService;
import com.huake.erp.wecom.vo.req.StartSyncReqVo;
import com.huake.erp.wecom.vo.req.SyncTaskDetailReqVo;
import com.huake.erp.wecom.vo.req.SyncTaskLatestReqVo;
import com.huake.erp.wecom.vo.req.SyncTaskPageReqVo;
import com.huake.erp.wecom.vo.resp.SyncTaskRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * 企业微信同步
 *
 * @author sunxk
 * @since 2026-08-04
 */
@RestController
@Validated
@RequestMapping(ApiUrlConstant.WE_COM + "sync-tasks")
@Api(tags = "企业微信同步")
public class WecomSyncTaskController {

    @Resource
    private WecomSyncTaskService wecomSyncTaskService;

    /**
     * 同步任务仅入队；HTTP 响应不等待企微接口和落库完成。
     */
    @PostMapping("create")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @ApiOperation("发起企微同步任务")
    @SysLog(value = "发起企微同步任务", logType = LogEnumType.INSERT)
    public BaseResult<SyncTaskRespVo> startSyncTask(@Valid @RequestBody StartSyncReqVo req) {
        return BaseResult.ofSuccess(wecomSyncTaskService.startSyncTask(req.getOrgBindId(), req.getTaskType()));
    }

    @PostMapping("page")
    @ApiOperation("分页查询企微同步任务")
    public BaseResult<Page<SyncTaskRespVo>> pageSyncTasks(@Valid @RequestBody SyncTaskPageReqVo req) {
        return BaseResult.ofSuccess(wecomSyncTaskService.pageSyncTasks(
                req.getOrgBindId(), req.getPageNum(), req.getPageSize()));
    }

    @PostMapping("detail")
    @ApiOperation("查询企微同步任务详情")
    public BaseResult<SyncTaskRespVo> getSyncTask(@Valid @RequestBody SyncTaskDetailReqVo req) {
        return BaseResult.ofSuccess(wecomSyncTaskService.getSyncTask(req.getSyncTaskId()));
    }

    /**
     * 前端在任务状态为待执行或执行中时轮询本接口，达到终态后停止轮询。
     */
    @PostMapping("latest")
    @ApiOperation("查询最近一次企微同步状态")
    public BaseResult<SyncTaskRespVo> getLatestSyncTask(@Valid @RequestBody SyncTaskLatestReqVo req) {
        return BaseResult.ofSuccess(wecomSyncTaskService.getLatestSyncTask(req.getOrgBindId()));
    }
}
