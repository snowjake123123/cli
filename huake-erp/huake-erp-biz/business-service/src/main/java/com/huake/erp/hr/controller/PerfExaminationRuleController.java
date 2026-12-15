package com.huake.erp.hr.controller;

import com.huake.erp.hr.service.PerfExaminationRuleService;
import com.huake.erp.hr.vo.req.rule.PerfExaminationRuleData;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.simpleframework.xml.core.Validate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 考核规则表 服务类
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Api(tags = "考核规则控制层")
@RestController
@RequestMapping(ApiUrlConstant.HR + "/perf/examination/rule")
public class PerfExaminationRuleController {

    @Resource
    private PerfExaminationRuleService perfExaminationRuleService;

    /**
     * 获取考核规则
     *
     * @return 考核规则信息
     */
    @GetMapping({"/get"})
    @ApiOperation("获取考核规则")
    public BaseResult<PerfExaminationRuleData> get() {
        PerfExaminationRuleData rule = perfExaminationRuleService.getRule();
        return BaseResult.ofSuccess(rule);
    }

    /**
     * 获取考核规则(校验是否存在绩效设置)
     *
     * @return 是否存在考核规则 true 是 false 否
     */
    @GetMapping("/check/exist")
    @ApiOperation("校验是否存在绩效设置")
    public BaseResult<Boolean> getCheck() {
        return BaseResult.ofSuccess(perfExaminationRuleService.checkExistsRule());
    }

    /**
     * 获取默认考核规则
     *
     * @return 默认考核规则
     */
    @GetMapping("/default")
    @ApiOperation("获取默认考核规则")
    public BaseResult<PerfExaminationRuleData> getDefaultRule() {
        return BaseResult.ofSuccess(perfExaminationRuleService.getDefaultRule());
    }

    /**
     * 设置考核规则
     *
     * @param reqVo 考核规则设置
     * @return 设置结果
     */
    @PostMapping("/set")
    @ApiOperation("设置考核规则")
    @SysLog(value = "人力资源考核规则设置", logType = LogEnumType.UPDATE)
    public BaseResult<Object> set(@Validate @RequestBody PerfExaminationRuleData reqVo) {
        return perfExaminationRuleService.set(reqVo, Boolean.FALSE);
    }

    /**
     * 设置理解生效考核规则
     *
     * @param reqVo 考核规则设置
     * @return 设置结果
     */
    @PostMapping("/set/effective/immediately")
    @ApiOperation("设置立即生效考核规则")
    @SysLog(value = "设置立即生效考核规则设置", logType = LogEnumType.UPDATE)
    public BaseResult<Object> setEffectiveImmediately(@Validate @RequestBody PerfExaminationRuleData reqVo) {
        return perfExaminationRuleService.set(reqVo, Boolean.TRUE);
    }



}
