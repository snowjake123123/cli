package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoTaskComment;
import com.huake.erp.co.service.CoTaskManageService;
import com.huake.erp.co.vo.req.CoRelationReqVo;
import com.huake.erp.co.vo.req.task.CoTaskCommentVo;
import com.huake.erp.co.vo.req.task.CoTaskDeleteVo;
import com.huake.erp.co.vo.req.task.CoTaskManageEditVo;
import com.huake.erp.co.vo.req.task.CoTaskManageListReqVo;
import com.huake.erp.co.vo.req.task.CoTaskManagePageReqVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManageVo;
import com.huake.erp.co.vo.resp.task.CoTaskCountRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskManageFunnelRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskManagePageRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskManageVo;
import com.huake.erp.co.vo.resp.task.CoTaskRelatedCountRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 任务管理表 服务类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "task/manage")
@Api(tags = "任务管理")
public class CoTaskManageController {

    @Resource
    private CoTaskManageService coTaskManageService;

    /**
     * 查询未关联任务信息（提供给计划，会议）
     */
    @ApiOperation("查询未关联任务信息（提供给计划，会议）")
    @PostMapping("/unrelated/task")
    public BaseResult<Page<CoTaskManagePageRespVo>> unrelatedTask(@RequestBody CoRelationReqVo reqVo) {
        return coTaskManageService.unrelatedTask(reqVo);
    }

    /**
     * 查询已关联任务信息（提供给计划，会议）
     * id 协同办公外部模块id
     * 关联任务信息
     */
    @ApiOperation("查询已关联任务信息（提供给计划，会议）")
    @PostMapping("/related/task")
    public BaseResult<List<CoTaskManagePageRespVo>> relatedTask(@RequestBody CoRelationReqVo reqVo) {
        return coTaskManageService.relatedTask(reqVo);
    }

    /**
     * 查询已关联任务信息-负责人漏斗
     *
     * @param reqVo 查询条件
     * @return {@link BaseResult }<{@link List }<{@link CoPlanManageVo }>>
     */
    @ApiOperation("查询已关联任务信息-负责人漏斗")
    @PostMapping("/related/task/funnel")
    public BaseResult<List<DownListVo>> relatedTaskMainFunnel(@RequestBody CoRelationReqVo reqVo) {
        return coTaskManageService.relatedTaskMainFunnel(reqVo);
    }

    /**
     * 任务管理-获取任务分类数量信息
     *
     * @return 获取任务分类数量信息
     */
    @ApiOperation("任务管理-获取任务分类数量信息")
    @GetMapping("count")
    public BaseResult<CoTaskCountRespVo> taskCount() {
        return coTaskManageService.taskCount();
    }

    /**
     * 任务管理-获取任务分类数量信息
     *
     * @return 获取任务分类数量信息
     */
    @ApiOperation("任务管理-获取任务关联项数量")
    @GetMapping("related/count/{taskId}")
    public BaseResult<CoTaskRelatedCountRespVo> taskRelatedCount(@PathVariable("taskId") Long taskId) {
        return coTaskManageService.taskRelatedCount(taskId);
    }

    /**
     * 任务管理-获取任务列表信息
     *
     * @param pageReqVo 请求参数
     * @return 获取任务列表信息
     */
    @ApiOperation("任务管理-获取任务列表信息")
    @PostMapping("page")
    public BaseResult<Page<CoTaskManagePageRespVo>> page(@RequestBody CoTaskManagePageReqVo pageReqVo) {
        return coTaskManageService.page(pageReqVo);
    }

    /**
     * 任务管理-新增任务
     *
     * @param coTaskManageEditVo 任务新增VO
     * @return 是否有错
     */
    @ApiOperation("任务管理-新增任务")
    @PostMapping("/insert")
    @SysLog(value = "任务管理-新增任务", logType = LogEnumType.INSERT)
    public BaseResult<CoTaskManageEditVo> insert(@Validated({InsertGroup.class}) @RequestBody CoTaskManageEditVo coTaskManageEditVo) {
        return coTaskManageService.insert(coTaskManageEditVo);
    }

    /**
     * 任务管理-获取任务详情信息
     *
     * @param taskId 任务id
     * @return 任务管理信息
     */
    @ApiOperation("任务管理-获取任务详情信息")
    @GetMapping("/detail/{taskId}")
    public BaseResult<CoTaskManageVo> detail(@PathVariable("taskId") Long taskId) {
        return coTaskManageService.detail(taskId);
    }

    /**
     * 任务管理-编辑任务信息
     *
     * @param coTaskManageEditVo 任务详情信息
     * @return 是否编辑成功
     */
    @ApiOperation("任务管理-编辑任务信息")
    @PostMapping("/edit")
    @SysLog(value = "任务管理-编辑任务信息", logType = LogEnumType.UPDATE)
    public BaseResult<CoTaskManageEditVo> update(@RequestBody @Validated({UpdateGroup.class}) CoTaskManageEditVo coTaskManageEditVo) {
        return coTaskManageService.update(coTaskManageEditVo);
    }

    /**
     * 任务管理-批量删除
     *
     * @param deleteVo 任务删除vo
     * @return 是否正确
     */
    @ApiOperation("任务管理-批量删除任务信息")
    @PostMapping("/delete")
    @SysLog(value = "任务管理-批量删除任务信息", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody CoTaskDeleteVo deleteVo) {
        return coTaskManageService.delete(deleteVo);
    }

    /**
     * 任务管理-下发参与人
     *
     * @param taskId 任务id
     * @return 任务管理信息
     */
    @ApiOperation("任务管理-下发参与人")
    @GetMapping("/issue/{taskId}")
    public BaseResult<Object> issue(@PathVariable("taskId") Long taskId) {
        return coTaskManageService.issue(taskId);
    }

    /**
     * 任务管理-查询可关联的父任务
     *
     * @param req 可关联列表查询
     * @return 可关联的父任务列表
     */
    @ApiOperation("任务管理-查询可关联的父任务")
    @PostMapping("/parent/task")
    public BaseResult<Page<CoTaskManagePageRespVo>> parentTask(@RequestBody CoTaskManagePageReqVo req) {
        return coTaskManageService.parentTaskPage(req);
    }


    /**
     * 任务管理-查询可关联的子任务
     *
     * @param req 可关联列表查询
     * @return 可关联的子任务列表
     */
    @ApiOperation("任务管理-查询可关联的子任务")
    @PostMapping("/sub/task")
    public BaseResult<Page<CoTaskManagePageRespVo>> subTask(@RequestBody CoTaskManagePageReqVo req) {
        return coTaskManageService.subTaskPage(req);
    }

    /**
     * 任务管理-查询任务动态评论信息
     * taskId 任务id
     * 任务动态评论信息
     */
    @ApiOperation("任务管理-查询任务动态评论信息")
    @GetMapping("/comment/{taskId}")
    public BaseResult<List<CoTaskComment>> getCommentByTaskId(@PathVariable("taskId") Long taskId) {
        return coTaskManageService.getCommentByTaskId(taskId);
    }

    /**
     * 任务管理-任务动态评论信息新增
     * commentVo 评论新增对象
     * 动态评论信息新增
     */
    @ApiOperation("任务管理-任务动态评论信息新增")
    @PostMapping("/comment/add")
    public BaseResult<Long> cooperatePlan(@RequestBody CoTaskCommentVo commentVo) {
        return coTaskManageService.commentInsert(commentVo);
    }


    /**
     * 任务管理-动态评论删除接口
     *
     * @param id 动态评论id
     * @return 任务管理-动态评论删除接口
     */
    @ApiOperation("任务管理-动态评论删除接口")
    @GetMapping("/comment/delete/{id}")
    @SysLog(value = "任务管理-动态评论删除接口", logType = LogEnumType.DEL)
    public BaseResult<Object> commentDelete(@PathVariable("id") Long id) {
        return coTaskManageService.commentDelete(id);
    }

    /**
     * 任务管理-绑定父任务信息
     * taskId 任务id
     */
    @ApiOperation("任务管理-关联父任务信息")
    @GetMapping("/parent_task/bind/{taskId}/{parentId}")
    public BaseResult<Object> parentTaskBind(@PathVariable("taskId") Long taskId, @PathVariable("parentId") Long parentId) {
        return coTaskManageService.parentTaskBind(taskId, parentId);
    }

    /**
     * 任务管理-解除绑定子任务信息
     * taskId 任务id subtaskId 解除绑定子任务id
     */
    @ApiOperation("任务管理-移除父任务信息")
    @GetMapping("/parent_task/unbind/{taskId}/{parentId}")
    public BaseResult<Object> parentTaskUnBind(@PathVariable("taskId") Long taskId, @PathVariable("parentId") Long parentId) {
        return coTaskManageService.parentTaskUnBind(taskId, parentId);
    }

    /**
     * 任务管理-查询任务子任务信息
     *
     * @param reqVo 查询条件
     * @return {@link BaseResult }<{@link List }<{@link CoTaskManagePageRespVo }>>
     */
    @ApiOperation("任务管理-查询任务一级子任务信息")
    @PostMapping("/sub_task")
    public BaseResult<List<CoTaskManagePageRespVo>> getSubTaskByTaskId(@RequestBody CoTaskManageListReqVo reqVo) {
        return coTaskManageService.getSubTaskByTaskId(reqVo);
    }

    /**
     * 任务管理-查询任务所有子任务数量
     *
     * @param taskId 任务id
     * @return {@link BaseResult }<{@link Long }>
     */
    @ApiOperation("任务管理-查询任务所有子任务数量")
    @PostMapping("/sub_task/count/{taskId}")
    public BaseResult<Long> selectAllSubTaskCount(@PathVariable("taskId") Long taskId) {
        return coTaskManageService.selectAllSubTaskCount(taskId);
    }

    /**
     * 任务管理-绑定子任务信息
     *
     * @param taskId    任务id
     * @param subTaskId 子任务id
     * @return {@link BaseResult }<{@link Object }>
     */
    @ApiOperation("任务管理-绑定子任务信息")
    @GetMapping("/sub_task/bind/{taskId}/{subTaskId}")
    public BaseResult<Object> subTaskBind(@PathVariable("taskId") Long taskId, @PathVariable("subTaskId") Long subTaskId) {
        return coTaskManageService.subTaskBind(taskId, subTaskId);
    }

    /**
     * 任务管理-解除绑定子任务信息
     *
     * @param taskId    任务id
     * @param subTaskId 子任务id
     * @return {@link BaseResult }<{@link Object }>
     */
    @ApiOperation("任务管理-解除绑定子任务信息")
    @GetMapping("/sub_task/unbind/{taskId}/{subTaskId}")
    public BaseResult<Object> subTaskUnBind(@PathVariable("taskId") Long taskId, @PathVariable("subTaskId") Long subTaskId) {
        return coTaskManageService.subTaskUnBind(taskId, subTaskId);
    }

    /**
     * 任务管理-任务状态变更
     *
     * @param taskId 任务id
     * @param state  状态
     * @return {@link BaseResult }<{@link Object }>
     */
    @ApiOperation("任务管理-任务状态变更")
    @PostMapping("/state/{taskId}/{state}")
    public BaseResult<Object> state(@PathVariable("taskId") Long taskId, @PathVariable("state") Integer state) {
        return coTaskManageService.state(taskId, state);
    }

    /**
     * 获取参与人漏斗数据
     *
     * @param pageReqVo 请求参数
     * @return 漏斗数据
     */
    @ApiOperation("获取参与人漏斗数据")
    @PostMapping("/all/funnel")
    public BaseResult<CoTaskManageFunnelRespVo> funnel(@RequestBody CoTaskManagePageReqVo pageReqVo) {
        return coTaskManageService.funnel(pageReqVo);
    }

    /**
     * 获取标签漏斗数据
     *
     * @param pageReqVo 请求参数
     * @return 漏斗数据
     */
    @ApiOperation("获取标签漏斗数据")
    @PostMapping("/funnel/tag")
    public BaseResult<CoTaskManageFunnelRespVo> tagFunnel(@RequestBody CoTaskManagePageReqVo pageReqVo) {
        return coTaskManageService.tagFunnel(pageReqVo);
    }

    /**
     * job测试接口
     *
     * @return 是否成功
     */
    @ApiOperation("job测试接口")
    @PostMapping("/job/test")
    public BaseResult<Object> jobTest() {
//        coTaskManageService.coTaskCycleCreate();
        return BaseResult.ofSuccess();
    }

    @PostMapping("/jisuan")
    public BaseResult<Object> jisuanTest(@RequestParam
                                         @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date start,
                                         @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date end) {
        double workHours = coTaskManageService.jisuan(start, end);
        return BaseResult.ofSuccess(workHours);
    }
}
