package com.huake.erp.hr.controller;

import com.huake.erp.hr.service.PerfEvaluatorPrivilegedScoreService;
import com.huake.erp.hr.vo.req.PerfEvaluationPrivilegeScoreVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 特权人增减分信息 服务类
 *
 * @author heyangyang
 * @since 2025-03-12
 */
@RestController
@Api(tags = "特权用户评分增减分项信息")
@RequestMapping(ApiUrlConstant.HR + "perf/evaluation/privilege")
public class PerfEvaluatorPrivilegedScoreController {

    @Resource
    private PerfEvaluatorPrivilegedScoreService perfEvaluatorPrivilegedScoreService;

    @PostMapping("/privilege/increase/decrease/points")
    @ApiOperation("特权用户增减分项")
    @SysLog(value = "特权用户增减分项", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> increaseDecreasePoints(@Validated @RequestBody PerfEvaluationPrivilegeScoreVo evaluationPrivilegeScore) {
        return perfEvaluatorPrivilegedScoreService.increaseDecreasePoints(evaluationPrivilegeScore);
    }

}
