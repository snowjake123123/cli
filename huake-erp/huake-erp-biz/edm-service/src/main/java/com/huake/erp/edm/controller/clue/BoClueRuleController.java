package com.huake.erp.edm.controller.clue;

import com.huake.erp.business.vo.BoClueRuleVo;
import com.huake.erp.edm.clue.service.BoClueRuleService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @Author: rex
 * @Description: 线索规则设置表 Controller
 * @Date: 2025-03-05
 */
@Api(tags = "线索规则设置 Controller")
@RestController
@RequestMapping(ApiUrlConstant.BO_CLUE + "rule")
public class BoClueRuleController {

    @Resource
    private BoClueRuleService boClueRuleService;

    /**
     * 详情查询
     */
    @ApiOperation("线索规则设置详情查询")
    @GetMapping("/detail")
    public BaseResult<List<BoClueRuleVo>> detail() {
        return BaseResult.ofSuccess(boClueRuleService.detail());
    }

    /**
     * 新增线索规则设置表
     */
    @ApiOperation("线索规则设置新增")
    @SysLog(value = "线索规则设置新增", logType = LogEnumType.INSERT)
    @PostMapping("/save")
    public BaseResult<Object> save(@Validated @RequestBody BoClueRuleVo ruleVo) {
        boClueRuleService.saveRule(ruleVo);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改线索规则设置表
     */
    @ApiOperation("线索规则设置修改")
    @SysLog(value = "线索规则设置修改", logType = LogEnumType.UPDATE)
    @PostMapping("/update")
    public BaseResult<Object> update(@Validated @RequestBody List<BoClueRuleVo> ruleVos) {
        boClueRuleService.updateRule(ruleVos);
        return BaseResult.ofSuccess();
    }
}
