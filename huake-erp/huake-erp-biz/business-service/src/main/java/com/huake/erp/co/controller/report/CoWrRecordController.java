package com.huake.erp.co.controller.report;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.service.report.CoWrRecordActivityService;
import com.huake.erp.co.service.report.CoWrRecordService;
import com.huake.erp.co.service.report.CoWrRecordStateService;
import com.huake.erp.co.service.report.CoWrRecordSubmitService;
import com.huake.erp.co.vo.req.report.CoWrRecordCheckPeriodReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordCommentReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordIdReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordMatchRuleReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordPageReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordPrevNextReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordReturnReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordReviewReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordSaveReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordUnarchiveReqVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordCheckPeriodRespVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrPeriodRangeVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordCountRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordDetailRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordMatchRuleRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordPageRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordPrevNextRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 工作报告中心-报告 Controller
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "wr")
@Api(tags = "工作报告中心-报告")
public class CoWrRecordController {

    @Resource
    private CoWrRecordService coWrRecordService;

    @Resource
    private CoWrRecordSubmitService coWrRecordSubmitService;

    @Resource
    private CoWrRecordStateService coWrRecordStateService;

    @Resource
    private CoWrRecordActivityService coWrRecordActivityService;

    /**
     * 报告分页
     *
     * @param reqVo 查询参数
     * @return 报告分页结果
     */
    @ApiOperation("工作报告中心-报告分页")
    @PostMapping("record/page")
    public BaseResult<Page<CoWrRecordPageRespVo>> page(@RequestBody CoWrRecordPageReqVo reqVo) {
        return coWrRecordService.page(reqVo);
    }

    /**
     * 报告列表动态漏斗
     *
     * @param reqVo 查询参数
     * @return 漏斗选项分页结果
     */
    @ApiOperation("工作报告中心-报告动态漏斗")
    @PostMapping("record/funnel")
    public BaseResult<Page<CoWrFunnelItemVo>> funnel(@RequestBody CoWrRecordPageReqVo reqVo) {
        return coWrRecordService.funnel(reqVo);
    }

    /**
     * 我的报告各状态数量
     *
     * @param reqVo 报告类型范围
     * @return 状态数量
     */
    @ApiOperation("工作报告中心-我的报告状态数量")
    @PostMapping("record/counts")
    public BaseResult<CoWrRecordCountRespVo> counts(@RequestBody(required = false) CoWrRecordPageReqVo reqVo) {
        return coWrRecordService.counts(reqVo);
    }

    /**
     * 保存报告草稿
     *
     * @param reqVo 保存参数
     * @return 报告ID
     */
    @ApiOperation("工作报告中心-保存报告草稿")
    @PostMapping("record/save")
    @SysLog(value = "工作报告中心-保存报告草稿", logType = LogEnumType.UPSERT)
    public BaseResult<Long> save(@RequestBody CoWrRecordSaveReqVo reqVo) {
        return coWrRecordService.save(reqVo);
    }

    /**
     * 提交报告
     *
     * @param reqVo 报告ID
     * @return 报告ID
     */
    @ApiOperation("工作报告中心-提交报告")
    @PostMapping("record/submit")
    @SysLog(value = "工作报告中心-提交报告", logType = LogEnumType.UPDATE)
    public BaseResult<Long> submit(@RequestBody CoWrRecordIdReqVo reqVo) {
        return coWrRecordSubmitService.submit(reqVo.getRecordId());
    }

    /**
     * 删除报告
     *
     * @param reqVo 删除参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-删除报告")
    @PostMapping("record/delete")
    @SysLog(value = "工作报告中心-删除报告", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody CoWrRecordIdReqVo reqVo) {
        return coWrRecordService.delete(reqVo);
    }

    /**
     * 复制报告
     *
     * @param reqVo 参数
     * @return 新报告ID
     */
    @ApiOperation("工作报告中心-复制报告")
    @PostMapping("record/copy")
    @SysLog(value = "工作报告中心-复制报告", logType = LogEnumType.INSERT)
    public BaseResult<Long> copy(@RequestBody CoWrRecordIdReqVo reqVo) {
        return coWrRecordService.copy(reqVo);
    }

    /**
     * 复制报告的目标周期（仅预览，不落库）
     *
     * @param recordId 源报告ID
     * @return 顺延后的可用周期
     */
    @ApiOperation("工作报告中心-复制目标周期")
    @GetMapping("record/copyPeriod")
    public BaseResult<CoWrPeriodRangeVo> copyPeriod(@RequestParam("recordId") Long recordId) {
        return coWrRecordService.copyPeriod(recordId);
    }

    /**
     * 撤回报告
     *
     * @param reqVo 报告ID
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-撤回报告")
    @PostMapping("record/withdraw")
    @SysLog(value = "工作报告中心-撤回报告", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> withdraw(@RequestBody CoWrRecordIdReqVo reqVo) {
        return coWrRecordStateService.withdraw(reqVo.getRecordId());
    }

    /**
     * 退回报告
     *
     * @param reqVo 退回参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-退回报告")
    @PostMapping("record/return")
    @SysLog(value = "工作报告中心-退回报告", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> returnBack(@RequestBody CoWrRecordReturnReqVo reqVo) {
        return coWrRecordStateService.returnBack(reqVo);
    }

    /**
     * 审阅报告
     *
     * @param reqVo 审阅参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-审阅报告")
    @PostMapping("record/review")
    @SysLog(value = "工作报告中心-审阅报告", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> review(@RequestBody CoWrRecordReviewReqVo reqVo) {
        return coWrRecordStateService.review(reqVo);
    }

    /**
     * 评论报告
     *
     * @param reqVo 评论参数
     * @return 动态ID
     */
    @ApiOperation("工作报告中心-评论报告")
    @PostMapping("record/comment")
    @SysLog(value = "工作报告中心-评论报告", logType = LogEnumType.INSERT)
    public BaseResult<Long> comment(@RequestBody CoWrRecordCommentReqVo reqVo) {
        return coWrRecordActivityService.comment(reqVo);
    }

    /**
     * 归档报告
     *
     * @param reqVo 报告ID
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-归档报告")
    @PostMapping("record/archive")
    @SysLog(value = "工作报告中心-归档报告", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> archive(@RequestBody CoWrRecordIdReqVo reqVo) {
        return coWrRecordStateService.archive(reqVo.getRecordId());
    }

    /**
     * 解除归档
     *
     * @param reqVo 解除归档参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-解除归档")
    @PostMapping("record/unarchive")
    @SysLog(value = "工作报告中心-解除归档", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> unarchive(@RequestBody CoWrRecordUnarchiveReqVo reqVo) {
        return coWrRecordStateService.unarchive(reqVo);
    }

    /**
     * 命中规则查询
     *
     * @param reqVo 查询参数
     * @return 命中规则结果
     */
    @ApiOperation("工作报告中心-命中规则查询")
    @PostMapping("record/matchRule")
    public BaseResult<CoWrRecordMatchRuleRespVo> matchRule(@RequestBody CoWrRecordMatchRuleReqVo reqVo) {
        return coWrRecordService.matchRule(reqVo);
    }

    /**
     * 周期重复校验
     *
     * @param reqVo 校验参数
     * @return 校验结果
     */
    @ApiOperation("工作报告中心-周期重复校验")
    @PostMapping("record/checkPeriod")
    public BaseResult<CoWrRecordCheckPeriodRespVo> checkPeriod(@RequestBody CoWrRecordCheckPeriodReqVo reqVo) {
        return coWrRecordService.checkPeriod(reqVo);
    }

    /**
     * 报告详情
     *
     * @param recordId 报告ID
     * @return 报告详情
     */
    @ApiOperation("工作报告中心-报告详情")
    @GetMapping("record/detail")
    public BaseResult<CoWrRecordDetailRespVo> detail(@RequestParam("recordId") Long recordId) {
        return coWrRecordService.detail(recordId);
    }

    /**
     * 报告上一条/下一条
     *
     * @param reqVo 查询参数
     * @return 上一条/下一条结果
     */
    @ApiOperation("工作报告中心-报告上一条/下一条")
    @GetMapping("record/prevNext")
    public BaseResult<CoWrRecordPrevNextRespVo> prevNext(CoWrRecordPrevNextReqVo reqVo) {
        return coWrRecordService.prevNext(reqVo);
    }
}
