package com.huake.erp.hr.controller;

import com.huake.erp.hr.service.PerfEvaluationCheckService;
import com.huake.erp.hr.service.PerfEvaluatorObviousCommentService;
import com.huake.erp.hr.vo.req.PerfEvaluatorObviousCommentAddVo;
import com.huake.erp.hr.vo.req.PerfEvaluatorObviousCommentDelVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousCommentRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 绩效评估评估小结 服务类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@RestController
@Api(tags = "绩效评估评估小结控制层")
@RequestMapping(ApiUrlConstant.HR + "/perf/evaluator/obvious/comment")
public class PerfEvaluatorObviousCommentController {

    @Resource
    private PerfEvaluatorObviousCommentService perfEvaluatorObviousCommentService;
    @Resource
    private PerfEvaluationCheckService perfEvaluationCheckService;

    /**
     * 新增
     *
     * @param addVo 新增的参数
     * @return 新增结果
     */
    @PostMapping("/add")
    @ApiOperation("绩效评估小结新增")
    @SysLog(logType = LogEnumType.INSERT, value = "绩效评估小结新增")
    public BaseResult<Object> add(@RequestBody PerfEvaluatorObviousCommentAddVo addVo) {
        return perfEvaluatorObviousCommentService.add(addVo);
    }

    /**
     * 删除
     *
     * @param delVo 删除的id
     * @return 删除结果
     */
    @PostMapping("/delete")
    @ApiOperation("绩效评估小结删除")
    @SysLog(logType = LogEnumType.DEL, value = "绩效评估小结删除")
    public BaseResult<Object> delete(@RequestBody PerfEvaluatorObviousCommentDelVo delVo) {
        return perfEvaluatorObviousCommentService.removeByDelVo(delVo);
    }

    /**
     * 根据评估id查询
     *
     * @param evaluationId 评估id
     * @return 查询结果
     */
    @PostMapping("/evaluation/{evaluationId}")
    @ApiOperation("根据评估id查询")
    public BaseResult<List<PerfEvaluatorObviousCommentRespVo>> getByEvaluatorId(
            @PathVariable("evaluationId") Long evaluationId) {
        return BaseResult.ofSuccess(perfEvaluatorObviousCommentService.selectByEvaluationId(evaluationId));
    }

}
