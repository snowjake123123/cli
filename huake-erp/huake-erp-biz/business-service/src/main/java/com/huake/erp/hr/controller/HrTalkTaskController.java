package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.vo.resp.CoConferencePageVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManagePageRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskManagePageRespVo;
import com.huake.erp.hr.service.HrTalkCommentService;
import com.huake.erp.hr.service.HrTalkOperateRecordService;
import com.huake.erp.hr.service.HrTalkRelationQueryService;
import com.huake.erp.hr.service.HrTalkTaskProcessService;
import com.huake.erp.hr.service.HrTalkTaskService;
import com.huake.erp.hr.vo.req.HrTalkActionReqVo;
import com.huake.erp.hr.vo.req.HrTalkCancelReqVo;
import com.huake.erp.hr.vo.req.HrTalkCommentDeleteReqVo;
import com.huake.erp.hr.vo.req.HrTalkCommentPageReqVo;
import com.huake.erp.hr.vo.req.HrTalkCommentUpsertVo;
import com.huake.erp.hr.vo.req.HrTalkDuplicateCheckReqVo;
import com.huake.erp.hr.vo.req.HrTalkFunnelReqVo;
import com.huake.erp.hr.vo.req.HrTalkOperateRecordPageReqVo;
import com.huake.erp.hr.vo.req.HrTalkRelationActionReqVo;
import com.huake.erp.hr.vo.req.HrTalkRelationPageReqVo;
import com.huake.erp.hr.vo.req.HrTalkSignReqVo;
import com.huake.erp.hr.vo.req.HrTalkTaskPageReqVo;
import com.huake.erp.hr.vo.req.HrTalkTaskUpsertVo;
import com.huake.erp.hr.vo.resp.HrTalkCommentPageRespVo;
import com.huake.erp.hr.vo.resp.HrTalkMySealRespVo;
import com.huake.erp.hr.vo.resp.HrTalkOperateRecordPageRespVo;
import com.huake.erp.hr.vo.resp.HrTalkRelationCountRespVo;
import com.huake.erp.hr.vo.resp.HrTalkRelationRespVo;
import com.huake.erp.hr.vo.resp.HrTalkSignRecordListRespVo;
import com.huake.erp.hr.vo.resp.HrTalkTaskDetailRespVo;
import com.huake.erp.hr.vo.resp.HrTalkTaskPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 面谈任务 控制器（GGXM-2771 重构：+防重检查/签章查询/操作记录/动态评论）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "talk/task")
@Api(tags = "面谈任务接口")
public class HrTalkTaskController {

    @Resource
    private HrTalkTaskService hrTalkTaskService;

    @Resource
    private HrTalkTaskProcessService hrTalkTaskProcessService;

    @Resource
    private HrTalkOperateRecordService hrTalkOperateRecordService;

    @Resource
    private HrTalkCommentService hrTalkCommentService;

    @Resource
    private HrTalkRelationQueryService hrTalkRelationQueryService;

    /**
     * 分页查询面谈任务列表
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("page")
    @ApiOperation("分页查询面谈任务列表")
    public BaseResult<Page<HrTalkTaskPageRespVo>> page(@RequestBody HrTalkTaskPageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskService.page(reqVo));
    }

    /**
     * 左侧状态计数（可见性口径：0 全部 + 各状态数量）
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("leftCount")
    @ApiOperation("左侧状态计数")
    public BaseResult<List<DownListVo>> leftCount(@RequestBody HrTalkFunnelReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskService.leftCount(reqVo));
    }

    /**
     * 漏斗-面谈状态
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("funnel/status")
    @ApiOperation("漏斗-面谈状态")
    public BaseResult<List<DownListVo>> funnelStatus(@RequestBody HrTalkFunnelReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskService.funnelStatus(reqVo));
    }

    /**
     * 漏斗-面谈场景
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("funnel/scene")
    @ApiOperation("漏斗-面谈场景")
    public BaseResult<List<DownListVo>> funnelScene(@RequestBody HrTalkFunnelReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskService.funnelScene(reqVo));
    }

    /**
     * 漏斗-所属部门
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("funnel/dept")
    @ApiOperation("漏斗-所属部门")
    public BaseResult<Page<DownListVo>> funnelDept(@RequestBody HrTalkTaskPageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskService.funnelDept(reqVo));
    }

    /**
     * 漏斗-主谈人
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("funnel/interviewer")
    @ApiOperation("漏斗-主谈人")
    public BaseResult<Page<DownListVo>> funnelInterviewer(@RequestBody HrTalkTaskPageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskService.funnelInterviewer(reqVo));
    }

    /**
     * 漏斗-被面谈人
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("funnel/interviewee")
    @ApiOperation("漏斗-被面谈人")
    public BaseResult<Page<DownListVo>> funnelInterviewee(@RequestBody HrTalkTaskPageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskService.funnelInterviewee(reqVo));
    }

    /**
     * 漏斗-创建人
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("funnel/creator")
    @ApiOperation("漏斗-创建人")
    public BaseResult<Page<DownListVo>> funnelCreator(@RequestBody HrTalkTaskPageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskService.funnelCreator(reqVo));
    }

    /**
     * 查询面谈任务详情
     *
     * @param id 业务id
     * @return 统一返回包装
     */
    @PostMapping("detail/{id}")
    @ApiOperation("查询面谈任务详情")
    public BaseResult<HrTalkTaskDetailRespVo> detail(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.viewDetail(id));
    }

    /**
     * 查询可编辑的面谈任务详情，并由后端校验修改权限与状态。
     *
     * @param id 业务id
     * @return 统一返回包装
     */
    @PostMapping("editDetail/{id}")
    @ApiOperation("查询可编辑的面谈任务详情")
    public BaseResult<HrTalkTaskDetailRespVo> editDetail(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.editDetail(id));
    }

    /**
     * 新增面谈任务
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("insert")
    @SysLog(value = "新增面谈任务", logType = LogEnumType.INSERT)
    @ApiOperation("新增面谈任务")
    public BaseResult<HrTalkTaskDetailRespVo> insert(@Valid @RequestBody HrTalkTaskUpsertVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.insert(reqVo));
    }

    /**
     * 修改面谈任务
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("update")
    @SysLog(value = "修改面谈任务", logType = LogEnumType.UPDATE)
    @ApiOperation("修改面谈任务")
    public BaseResult<Integer> update(@Valid @RequestBody HrTalkTaskUpsertVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.update(reqVo));
    }

    /**
     * 批量删除面谈任务（物理删除级联，操作记录留痕）
     *
     * @param ids 任务id集合
     * @return 统一返回包装
     */
    @PostMapping("delete")
    @SysLog(value = "删除面谈任务", logType = LogEnumType.DEL)
    @ApiOperation("批量删除面谈任务")
    public BaseResult<Integer> delete(@RequestBody List<Long> ids) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.delete(ids));
    }

    /**
     * 批量删除面谈任务前置校验（前端删除确认框弹出前预检；权限与状态不通过直接返回对应错误码，
     * 无删除权限提示"您没有删除面谈任务的权限"，实现提示前置显示）
     *
     * @param ids 任务id集合
     * @return 统一返回包装
     */
    @PostMapping("checkDelete")
    @ApiOperation("批量删除面谈任务前置校验")
    public BaseResult<Boolean> checkDelete(@RequestBody List<Long> ids) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.checkDelete(ids));
    }

    /**
     * 开始面谈（写实际开始时间）
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("start")
    @SysLog(value = "开始面谈", logType = LogEnumType.UPDATE)
    @ApiOperation("开始面谈")
    public BaseResult<Integer> start(@Valid @RequestBody HrTalkActionReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.start(reqVo));
    }

    /**
     * 取消面谈（被面谈人已签字拦截）
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("cancel")
    @SysLog(value = "取消面谈", logType = LogEnumType.UPDATE)
    @ApiOperation("取消面谈")
    public BaseResult<Integer> cancel(@Valid @RequestBody HrTalkCancelReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.cancel(reqVo));
    }

    /**
     * 完成面谈（写实际结束时间）
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("finish")
    @SysLog(value = "完成面谈", logType = LogEnumType.UPDATE)
    @ApiOperation("完成面谈")
    public BaseResult<Integer> finish(@Valid @RequestBody HrTalkActionReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.finish(reqVo));
    }

    /**
     * 提交签字确认
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("submitConfirm")
    @SysLog(value = "提交签字确认", logType = LogEnumType.UPDATE)
    @ApiOperation("提交签字确认")
    public BaseResult<Integer> submitConfirm(@Valid @RequestBody HrTalkActionReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.submitConfirm(reqVo));
    }

    /**
     * 签字/驳回（签字落签章快照）
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("sign")
    @SysLog(value = "面谈签字/驳回", logType = LogEnumType.UPDATE)
    @ApiOperation("签字/驳回")
    public BaseResult<Integer> sign(@Valid @RequestBody HrTalkSignReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.sign(reqVo));
    }

    /**
     * 查询确认记录（双方节点姓名/头像 + 动作记录含签章快照）
     *
     * @param id 业务id
     * @return 统一返回包装
     */
    @PostMapping("signRecord/{id}")
    @ApiOperation("查询确认记录")
    public BaseResult<HrTalkSignRecordListRespVo> signRecord(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(hrTalkTaskService.signRecordList(id));
    }

    /**
     * 防重检查（R-03：同员工同场景未完成任务编号列表）
     *
     * @param reqVo 防重条件
     * @return 统一返回包装
     */
    @PostMapping("duplicateCheck")
    @ApiOperation("防重检查(未完成任务编号列表)")
    public BaseResult<List<String>> duplicateCheck(@Valid @RequestBody HrTalkDuplicateCheckReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskService.duplicateCheck(reqVo));
    }

    /**
     * 当前用户电子签章查询（实时取章，签字时后端落快照）
     *
     * @return 统一返回包装
     */
    @PostMapping("mySeal")
    @ApiOperation("当前用户电子签章查询")
    public BaseResult<HrTalkMySealRespVo> mySeal() {
        return BaseResult.ofSuccess(hrTalkTaskService.mySeal());
    }

    /**
     * 分页查询操作记录（R-08：编号/操作人搜索 + 操作类型筛选）
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("operateRecord/page")
    @ApiOperation("分页查询操作记录")
    public BaseResult<Page<HrTalkOperateRecordPageRespVo>> operateRecordPage(
            @RequestBody HrTalkOperateRecordPageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkOperateRecordService.page(reqVo));
    }

    /**
     * 分页查询任务动态评论
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("comment/page")
    @ApiOperation("分页查询任务动态评论")
    public BaseResult<Page<HrTalkCommentPageRespVo>> commentPage(@Valid @RequestBody HrTalkCommentPageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkCommentService.page(reqVo));
    }

    /**
     * 发表动态评论（不受任务状态影响）
     *
     * @param reqVo 评论内容
     * @return 统一返回包装
     */
    @PostMapping("comment/insert")
    @SysLog(value = "发表面谈评论", logType = LogEnumType.INSERT)
    @ApiOperation("发表动态评论")
    public BaseResult<Integer> commentInsert(@Valid @RequestBody HrTalkCommentUpsertVo reqVo) {
        return BaseResult.ofSuccess(hrTalkCommentService.insert(reqVo));
    }

    /**
     * 删除本人动态评论
     *
     * @param reqVo 删除条件
     * @return 统一返回包装
     */
    @PostMapping("comment/delete")
    @SysLog(value = "删除面谈评论", logType = LogEnumType.DEL)
    @ApiOperation("删除本人动态评论")
    public BaseResult<Integer> commentDelete(@Valid @RequestBody HrTalkCommentDeleteReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkCommentService.delete(reqVo));
    }

    /**
     * 查询未关联的工作任务候选（服务端排除已关联，同会议 related 接口族）
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("relation/unrelated/task")
    @ApiOperation("查询未关联的工作任务候选")
    public BaseResult<Page<CoTaskManagePageRespVo>> relationUnrelatedTask(
            @Valid @RequestBody HrTalkRelationPageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkRelationQueryService.unrelatedTask(reqVo));
    }

    /**
     * 查询未关联的工作计划候选（服务端排除已关联）
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("relation/unrelated/plan")
    @ApiOperation("查询未关联的工作计划候选")
    public BaseResult<Page<CoPlanManagePageRespVo>> relationUnrelatedPlan(
            @Valid @RequestBody HrTalkRelationPageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkRelationQueryService.unrelatedPlan(reqVo));
    }

    /**
     * 查询未关联的会议记录候选（服务端排除已关联）
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("relation/unrelated/conference")
    @ApiOperation("查询未关联的会议记录候选")
    public BaseResult<Page<CoConferencePageVo>> relationUnrelatedConference(
            @Valid @RequestBody HrTalkRelationPageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkRelationQueryService.unrelatedConference(reqVo));
    }

    /**
     * 查询已关联对象列表（按关联类型过滤，实时换算展示字段）
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("relation/related")
    @ApiOperation("查询已关联对象列表")
    public BaseResult<List<HrTalkRelationRespVo>> relationRelated(
            @Valid @RequestBody HrTalkRelationPageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkRelationQueryService.relatedList(reqVo));
    }

    /**
     * 绑定关联对象（即时生效）
     *
     * @param reqVo 绑定条件
     * @return 统一返回包装
     */
    @PostMapping("relation/insert")
    @SysLog(value = "面谈绑定关联对象", logType = LogEnumType.INSERT)
    @ApiOperation("绑定关联对象")
    public BaseResult<Integer> relationInsert(@Valid @RequestBody HrTalkRelationActionReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.insertRelation(reqVo));
    }

    /**
     * 解绑关联对象（即时生效）
     *
     * @param reqVo 解绑条件
     * @return 统一返回包装
     */
    @PostMapping("relation/delete")
    @SysLog(value = "面谈解绑关联对象", logType = LogEnumType.DEL)
    @ApiOperation("解绑关联对象")
    public BaseResult<Integer> relationDelete(@Valid @RequestBody HrTalkRelationActionReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTaskProcessService.deleteRelation(reqVo));
    }

    /**
     * 查询关联项数量统计（页签徽标）
     *
     * @param talkId 面谈任务id
     * @return 统一返回包装
     */
    @PostMapping("relation/count/{talkId}")
    @ApiOperation("查询关联项数量统计")
    public BaseResult<HrTalkRelationCountRespVo> relationCount(@PathVariable("talkId") Long talkId) {
        return BaseResult.ofSuccess(hrTalkRelationQueryService.count(talkId));
    }
}
