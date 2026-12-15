package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeEvaluationRecord;
import com.huake.erp.hr.service.HrGradeEvaluationService;
import com.huake.erp.hr.vo.req.HrGradeEvaluationReqVo;
import com.huake.erp.hr.vo.req.HrGradeEvaluationSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationRespVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationStatisticsRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 职级评估 控制器
 *
 * @author lwk
 * @since 2026-07-02
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "gradeEvaluation")
@Api(tags = "职级评估接口")
public class HrGradeEvaluationController {

    @Resource
    private HrGradeEvaluationService hrGradeEvaluationService;

    @PostMapping("page")
    @ApiOperation("分页查询评估列表")
    public BaseResult<Page<HrGradeEvaluationRespVo>> getPage(@RequestBody HrGradeEvaluationReqVo reqVo) {
        return hrGradeEvaluationService.getPage(reqVo);
    }

    @PostMapping("funnelDept")
    @ApiOperation("动态漏斗-所属部门")
    public BaseResult<Page<DownListVo>> funnelDept(@RequestBody HrGradeEvaluationReqVo reqVo) {
        return hrGradeEvaluationService.funnelDept(reqVo);
    }

    @PostMapping("funnelPost")
    @ApiOperation("动态漏斗-岗位")
    public BaseResult<Page<DownListVo>> funnelPost(@RequestBody HrGradeEvaluationReqVo reqVo) {
        return hrGradeEvaluationService.funnelPost(reqVo);
    }

    @PostMapping("funnelResponsible")
    @ApiOperation("动态漏斗-评估负责人")
    public BaseResult<Page<DownListVo>> funnelResponsible(@RequestBody HrGradeEvaluationReqVo reqVo) {
        return hrGradeEvaluationService.funnelResponsible(reqVo);
    }

    @PostMapping("statistics")
    @ApiOperation("查询评估统计数据（我的+状态计数）")
    public BaseResult<HrGradeEvaluationStatisticsRespVo> statistics(@RequestBody HrGradeEvaluationReqVo reqVo) {
        return hrGradeEvaluationService.statistics(reqVo);
    }

    @GetMapping("detail/{id}")
    @ApiOperation("查询评估详情")
    public BaseResult<HrGradeEvaluationDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrGradeEvaluationService.detail(id);
    }

    @PostMapping("save")
    @ApiOperation("保存评估数据（修改委员会成员、评分、决策）")
    @SysLog(value = "保存职级评估", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> save(@RequestBody HrGradeEvaluationSaveVo saveVo) {
        return hrGradeEvaluationService.save(saveVo);
    }

    @PostMapping("submit/{id}/{instanceId}")
    @ApiOperation("提交评估")
    @SysLog(value = "提交职级评估", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@PathVariable("id") Long id, @PathVariable("instanceId") Long instanceId) {
        return hrGradeEvaluationService.submit(id, instanceId);
    }

    @PostMapping("withdraw/{id}")
    @ApiOperation("撤回申请")
    @SysLog(value = "撤回职级申请", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> withdraw(@PathVariable Long id) {
        return hrGradeEvaluationService.withdraw(id);
    }

    @PostMapping("close/{id}")
    @ApiOperation("关闭评估")
    @SysLog(value = "关闭职级评估", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> close(@PathVariable Long id) {
        return hrGradeEvaluationService.close(id);
    }

    @GetMapping("record/{id}")
    @ApiOperation("查询评估记录")
    public BaseResult<List<HrGradeEvaluationRecord>> record(@PathVariable("id") Long id) {
        return hrGradeEvaluationService.getRecords(id);
    }
}
