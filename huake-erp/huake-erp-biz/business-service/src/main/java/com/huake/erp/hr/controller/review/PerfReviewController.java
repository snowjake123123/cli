package com.huake.erp.hr.controller.review;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.review.PerfReviewBase;
import com.huake.erp.hr.service.review.PerfReviewService;
import com.huake.erp.hr.vo.req.review.PerfReviewBaseReqVo;
import com.huake.erp.hr.vo.req.review.PerfReviewBaseVo;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import com.huake.erp.hr.vo.resp.review.PerfReviewPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.ProcessSubmitGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-21
 */
@Api(tags = "绩效复审")
@RestController
@RequestMapping(ApiUrlConstant.HR + "review")
public class PerfReviewController {

    @Resource
    private PerfReviewService reviewService;

    @ApiOperation("分页列表")
    @PostMapping("/page")
    public BaseResult<Page<PerfReviewPageVo>> findList(@RequestBody PerfReviewBaseReqVo reqVo) {
        return reviewService.findList(reqVo);
    }

    @ApiOperation("保存")
    @PostMapping("/save")
    @SysLog(value = "保存绩效复审", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@Validated @RequestBody PerfReviewBaseVo baseVo) {
        PerfReviewBase add = reviewService.add(baseVo);
        return BaseResult.ofSuccess(add);
    }

    @ApiOperation("申诉校验")
    @PostMapping("/check/review/{id}/{type}")
    public BaseResult<Boolean> checkReview(@PathVariable("id") Long id, @PathVariable("type") Integer type) {
        reviewService.checkReview(id, type);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    @ApiOperation("申诉校验前置校验 返回 true|false")
    @PostMapping("/check/review/bool/{id}/{type}")
    public BaseResult<Boolean> checkBoolReview(@PathVariable("id") Long id, @PathVariable("type") Integer type) {
        return reviewService.checkBoolReview(id, type);
    }

    @ApiOperation("删除")
    @PostMapping("/delete")
    @SysLog(value = "删除绩效复审", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return reviewService.delete(ids);
    }

    @ApiOperation("删除校验")
    @PostMapping("/check/del")
    public BaseResult<Boolean> checkDel(@RequestBody List<Long> ids) {
        return reviewService.checkDel(ids);
    }

    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改绩效复审", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id, @Validated @RequestBody PerfReviewBaseVo baseVo) {
        PerfReviewBase edit = reviewService.edit(id, baseVo, Boolean.FALSE);
        return BaseResult.ofSuccess(edit);
    }

    @ApiOperation("绩效复审详情")
    @PostMapping("/get/{id}")
    public BaseResult<PerfReviewBase> findById(@PathVariable("id") Long id) {
        PerfReviewBase base = reviewService.findById(id);
        return BaseResult.ofSuccess(base);
    }

    @ApiOperation("提交")
    @PostMapping("/submit/{id}")
    @SysLog(value = "提交绩效复审", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@PathVariable("id") Long id,
                                     @Validated({ProcessSubmitGroup.class}) @RequestBody PerfReviewBaseVo baseVo) {
        return reviewService.submit(id, baseVo);
    }

    @ApiOperation("复审")
    @PostMapping("/recheck/{id}")
    public BaseResult<Object> recheck(@PathVariable("id") Long id) {
        return reviewService.recheck(id);
    }

    @ApiOperation("申诉人漏斗")
    @PostMapping("/funnel/petitioner")
    public BaseResult<List<DownListVo>> petitionerFunnel(@RequestBody PerfReviewBaseReqVo reqVo) {
        return reviewService.petitionerFunnel(reqVo);
    }

    @ApiOperation("部门漏斗")
    @PostMapping("/funnel/dept")
    public BaseResult<List<DownListVo>> deptFunnel(@RequestBody PerfReviewBaseReqVo reqVo) {
        return reviewService.deptFunnel(reqVo);
    }

    @ApiOperation("岗位漏斗")
    @PostMapping("/funnel/post")
    public BaseResult<List<String>> postFunnel(@RequestBody PerfReviewBaseReqVo reqVo) {
        return reviewService.postFunnel(reqVo);
    }

    @ApiOperation("复审人漏斗")
    @PostMapping("/funnel/reexamine")
    public BaseResult<List<SysUser>> reexamineFunnel(@RequestBody PerfReviewBaseReqVo reqVo) {
        return reviewService.reexamineFunnel(reqVo);
    }

    @ApiOperation("获取设置快照")
    @PostMapping("/get/assessment/lvl/{id}")
    public BaseResult<PerfExaminationRuleData> getAssessmentLvl(@PathVariable("id") Long id) {
        return reviewService.getAssessmentLvl(id);
    }

}
