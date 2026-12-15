package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.PerfEvaluationCheckService;
import com.huake.erp.hr.service.PerfEvaluationService;
import com.huake.erp.hr.service.PerfEvaluationServiceAddService;
import com.huake.erp.hr.service.PerfEvaluationServiceDetailService;
import com.huake.erp.hr.vo.req.PerfEvaluationAddVo;
import com.huake.erp.hr.vo.req.PerfEvaluationBatchVo;
import com.huake.erp.hr.vo.req.PerfEvaluationPageSelVo;
import com.huake.erp.hr.vo.req.review.PerfReviewBaseVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationPageRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationStatusCountRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousRespVo;
import com.huake.erp.hr.vo.resp.PerfWorkTodoRespVo;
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
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 绩效被考核人信息表 服务类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Api(tags = "绩效评估控制层")
@RestController
@RequestMapping(ApiUrlConstant.HR + "perf/evaluation")
public class PerfEvaluationController {
    @Resource
    private PerfEvaluationService perfEvaluationService;
    @Resource
    private PerfEvaluationServiceAddService perfEvaluationServiceAddService;
    @Resource
    private PerfEvaluationServiceDetailService perfEvaluationServiceDetailService;
    @Resource
    private PerfEvaluationCheckService perfEvaluationCheckService;

    /**
     * 分页获取被考核人信息
     *
     * @param perfEvaluationPageSelVo 查询条件
     * @return 被考核人信息
     */
    @PostMapping("/page")
    @ApiOperation("分页获取被考核人信息")
    public BaseResult<Page<PerfEvaluationPageRespVo>> page(@RequestBody PerfEvaluationPageSelVo perfEvaluationPageSelVo) {
        return perfEvaluationService.page(perfEvaluationPageSelVo);
    }

    @PostMapping("/coefficientList")
    @ApiOperation("考核系数漏斗")
    public BaseResult<Page<String>> coefficientList(@RequestBody PerfEvaluationPageSelVo perfEvaluationPageSelVo) {
        return perfEvaluationService.coefficientList(perfEvaluationPageSelVo);
    }

    /**
     * 根据状态获取绩效评估的数量
     *
     * @param perfEvaluationPageSelVo 查询条件
     * @return 被考核人信息
     */
    @PostMapping("status/count")
    @ApiOperation("根据状态获取绩效评估的数量")
    public BaseResult<List<PerfEvaluationStatusCountRespVo>> countByStatus(@RequestBody PerfEvaluationPageSelVo perfEvaluationPageSelVo) {
        return perfEvaluationService.countByStatus(perfEvaluationPageSelVo);
    }

    /**
     * 评估导出
     *
     * @param reqVo 查询条件
     */
    @ApiOperation("评估导出")
    @PostMapping("export")
    public void excelExport(@RequestBody PerfEvaluationPageSelVo reqVo, HttpServletResponse response) {
        perfEvaluationService.excelExport(reqVo, response);
    }

    /**
     * 获取绩效评估详情信息
     *
     * @param evaluationId 绩效评估id
     */
    @GetMapping("detail/{evaluationId}")
    @ApiOperation("绩效评估详情数据获取")
    public BaseResult<PerfEvaluationRespVo> detail(@PathVariable("evaluationId") Long evaluationId) {
        return perfEvaluationServiceDetailService.detail(evaluationId);
    }

    /**
     * 添加绩效评估
     *
     * @param addVo 绩效评估添加数据
     * @return 添加结果
     */
    @PostMapping("/upsert")
    @ApiOperation("绩效评估添加")
    @SysLog(value = "绩效评估添加", logType = LogEnumType.INSERT)
    public BaseResult<PerfEvaluationRespVo> add(@Validate @RequestBody PerfEvaluationAddVo addVo) {
        return perfEvaluationServiceAddService.upsert(addVo);
    }

    /**
     * 绩效评估提交
     *
     * @param addVo 绩效评估提交数据
     * @return 提交结果
     */
    @PostMapping("/submit")
    @ApiOperation("绩效评估提交")
    @SysLog(value = "绩效评估提交", logType = LogEnumType.UPDATE)
    public BaseResult<PerfEvaluationRespVo> submit(@Validate @RequestBody PerfEvaluationAddVo addVo) {
        return perfEvaluationServiceAddService.submit(addVo);
    }

    /**
     * 绩效评分记录获取
     *
     * @param evaluationId 绩效评估id
     * @return 评分记录
     */
    @GetMapping("/record/{evaluationId}")
    @ApiOperation("绩效评分记录获取")
    public BaseResult<List<PerfEvaluatorObviousRespVo>> getEvaluationRecord(@PathVariable("evaluationId") Long evaluationId) {
        return perfEvaluationService.getEvaluationRecord(evaluationId);
    }

    /**
     * 是否可以点击进入评分
     *
     * @param evaluationId 绩效评估id
     * @return 是否可以点击进入评分
     */
    @GetMapping("/entry/{evaluationId}")
    @ApiOperation("是否可以点击进入评分")
    public BaseResult<Object> canEntryEvaluation(@PathVariable("evaluationId") Long evaluationId) {
        return perfEvaluationCheckService.canEntryEvaluation(evaluationId);
    }

    /**
     * 是否可以点击进入评分
     *
     * @param evaluationId 绩效评估id
     * @return 是否可以点击进入评分
     */
    @GetMapping("/entry/bool/{evaluationId}")
    @ApiOperation("是否可以点击进入评分（返回对象中true表示可以评分 false 不能评分）")
    public BaseResult<Object> canEntryBoolEvaluation(@PathVariable("evaluationId") Long evaluationId) {
        return perfEvaluationCheckService.canEntryBoolEvaluation(evaluationId);
    }

    /**
     * 进入评估详情页提示接口
     *
     * @param evaluationId 绩效评估id
     * @return Object
     */
    @GetMapping("/entry/detail/{evaluationId}")
    @ApiOperation("详情页提示接口")
    public BaseResult<Object> entryDetailTip(@PathVariable("evaluationId") Long evaluationId) {
        return perfEvaluationService.entryDetailTip(evaluationId);
    }

    @ApiOperation("申诉")
    @SysLog(value = "申诉", logType = LogEnumType.UPDATE)
    @PostMapping("/appeal/{id}")
    public BaseResult<PerfReviewBaseVo> appeal(@PathVariable("id") Long id) {
        return perfEvaluationServiceDetailService.appeal(id);
    }

    @ApiOperation("评估确认校验")
    @PostMapping("/confirm/check")
    public BaseResult<Boolean> confirmCheck(@Validate @RequestBody PerfEvaluationBatchVo evaluationBatchVo) {
        return perfEvaluationCheckService.confirmCheck(evaluationBatchVo);
    }

    @ApiOperation("评估确认")
    @SysLog(value = "评估确认", logType = LogEnumType.UPDATE)
    @PostMapping("/confirm")
    public BaseResult<Boolean> confirm(@Validate @RequestBody PerfEvaluationBatchVo evaluationBatchVo) {
        return perfEvaluationService.confirm(evaluationBatchVo);
    }

    @ApiOperation("评估归档校验")
    @PostMapping("/archive/check")
    public BaseResult<Boolean> archiveCheck(@Validate @RequestBody PerfEvaluationBatchVo evaluationBatchVo) {
        return perfEvaluationCheckService.archiveCheck(evaluationBatchVo);
    }

    @ApiOperation("评估归档")
    @SysLog(value = "评估归档", logType = LogEnumType.UPDATE)
    @PostMapping("/archive")
    public BaseResult<Boolean> archive(@Validate @RequestBody PerfEvaluationBatchVo evaluationBatchVo) {
        return perfEvaluationService.archive(evaluationBatchVo);
    }

    @ApiOperation("评估删除校验")
    @PostMapping("/del/check")
    public BaseResult<Boolean> delCheck(@Validate @RequestBody PerfEvaluationBatchVo evaluationBatchVo) {
        return perfEvaluationCheckService.delCheck(evaluationBatchVo);
    }

    @ApiOperation("评估删除校验 true|false")
    @PostMapping("/del/bool/check")
    public BaseResult<Boolean> delBoolCheck(@Validate @RequestBody PerfEvaluationBatchVo evaluationBatchVo) {
        return perfEvaluationCheckService.delBoolCheck(evaluationBatchVo);
    }

    @ApiOperation("评估删除")
    @SysLog(value = "评估删除", logType = LogEnumType.DEL)
    @PostMapping("/del")
    public BaseResult<Boolean> del(@Validate @RequestBody PerfEvaluationBatchVo evaluationBatchVo) {
        return perfEvaluationService.del(evaluationBatchVo);
    }

    @ApiOperation("作废校验")
    @PostMapping("/cancel/check")
    public BaseResult<Boolean> cancelCheck(@Validate @RequestBody PerfEvaluationBatchVo evaluationBatchVo) {
        return perfEvaluationCheckService.cancelCheck(evaluationBatchVo);
    }

    @ApiOperation("评估删除校验 true|false")
    @PostMapping("/cancel/bool/check")
    public BaseResult<Boolean> cancelBoolCheck(@Validate @RequestBody PerfEvaluationBatchVo evaluationBatchVo) {
        return perfEvaluationCheckService.cancelBoolCheck(evaluationBatchVo);
    }

    @ApiOperation("评估作废")
    @PostMapping("/cancel")
    @SysLog(value = "作废", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> cancel(@Validate @RequestBody PerfEvaluationBatchVo evaluationBatchVo) {
        return perfEvaluationService.cancel(evaluationBatchVo);
    }

    @ApiOperation("获取待我自评分以及待我评分的数据(工作台跳转使用)")
    @GetMapping("/work")
    public BaseResult<PerfWorkTodoRespVo> getWork() {
        return perfEvaluationService.getWork();
    }

}
