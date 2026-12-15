package com.huake.erp.hr.controller;

import com.huake.erp.hr.entity.PerfEvaluatorTransferRecord;
import com.huake.erp.hr.service.PerfEvaluationServiceDetailService;
import com.huake.erp.hr.service.PerfEvaluationTransferService;
import com.huake.erp.hr.service.PerfEvaluatorTransferRecordService;
import com.huake.erp.hr.vo.req.PerfTransferBatchReqVo;
import com.huake.erp.hr.vo.req.PerfTransferReqVo;
import com.huake.erp.hr.vo.resp.PerfTransferInfoRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.simpleframework.xml.core.Validate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 绩效评估控制层
 *
 * @author heyangyang
 * @since 2025-03-10
 */
@Api(tags = "评估转交控制层")
@RestController
@RequestMapping(ApiUrlConstant.HR + "perf/evaluation/transfer")
public class PerfEvaluationTransferController {

    @Resource
    private PerfEvaluationTransferService perfEvaluationTransferService;
    @Resource
    private PerfEvaluatorTransferRecordService perfEvaluatorTransferRecordService;
    @Resource
    private PerfEvaluationServiceDetailService perfEvaluationServiceDetailService;

    @ApiOperation(("评估转交列表"))
    @GetMapping("/list/{evaluationId}")
    public BaseResult<List<PerfEvaluatorTransferRecord>> page(@PathVariable(name = "evaluationId") Long evaluationId) {
        return perfEvaluatorTransferRecordService.list(evaluationId);
    }

    @ApiOperation(("评估转交"))
    @PostMapping("")
    @SysLog(value = "评估转交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> transfer(@Validate @RequestBody PerfTransferReqVo transferReqVo) {
        return perfEvaluationTransferService.transfer(transferReqVo);
    }

    @ApiOperation(("评估转交"))
    @PostMapping("batch")
    @SysLog(value = "评估批量转交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> batchTransfer(@Validate @RequestBody PerfTransferBatchReqVo batchReqVo) {
        return perfEvaluationTransferService.batchTransfer(batchReqVo);
    }

    @ApiOperation("获取转交信息")
    @GetMapping("/info/{evaluationId}")
    public BaseResult<PerfTransferInfoRespVo> transferInformation(@PathVariable(name = "evaluationId") Long evaluationId) {
        return perfEvaluationServiceDetailService.transferInformation(evaluationId);
    }

    @ApiOperation("批量转交信息获取")
    @PostMapping("/batch/info")
    public BaseResult<Object> batchTransferInformation(@RequestBody List<Long> evaluationIds) {
        return perfEvaluationServiceDetailService.batchTransferInformation(evaluationIds);
    }
}
