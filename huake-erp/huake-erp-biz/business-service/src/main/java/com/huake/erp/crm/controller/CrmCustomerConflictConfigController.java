package com.huake.erp.crm.controller;

import com.huake.erp.crm.entity.CrmCustomerConflictConfig;
import com.huake.erp.crm.service.CrmCustomerConflictCheckService;
import com.huake.erp.crm.service.CrmCustomerConflictConfigService;
import com.huake.erp.crm.vo.req.CrmCustomerConflictFieldCheckReqVo;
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
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 客户冲突配置控制器
 *
 * @author lwk
 * @since 2026-02-25
 */
@RestController
@RequestMapping(ApiUrlConstant.CRM + "conflict/config")
@Api(tags = "客户冲突配置")
public class CrmCustomerConflictConfigController {

    @Resource
    private CrmCustomerConflictConfigService crmCustomerConflictConfigService;

    @Resource
    private CrmCustomerConflictCheckService crmCustomerConflictCheckService;

    /**
     * 获取当前组织的冲突配置
     */
    @GetMapping("/get")
    @ApiOperation("获取冲突配置")
    @SysLog(value = "获取冲突配置", logType = LogEnumType.QUERY)
    public BaseResult<CrmCustomerConflictConfig> getConfig() {
        return BaseResult.ofSuccess(crmCustomerConflictConfigService.getCurrentConfig());
    }

    /**
     * 保存配置前冲突分析检查
     */
    @PostMapping("/checkAllConflicts")
    @ApiOperation("冲突分析检查")
    @SysLog(value = "冲突分析检查", logType = LogEnumType.QUERY)
    public BaseResult<Object> checkAllConflicts(@RequestBody List<String> conflictFields) {
        return crmCustomerConflictCheckService.checkAllConflicts(conflictFields);
    }

    /**
     * 保存冲突配置（含冲突检测）
     */
    @PostMapping("/save")
    @ApiOperation("保存冲突配置")
    @SysLog(value = "保存冲突配置", logType = LogEnumType.INSERT)
    public BaseResult<Object> saveConfig(@RequestBody List<String> conflictFields) {
        return crmCustomerConflictConfigService.saveConfig(conflictFields);
    }

    /**
     * 字段失去焦点时的单字段校验
     */
    @PostMapping("/field/check")
    @ApiOperation("字段校验是否冲突，是：冲突，否：不冲突")
    @SysLog(value = "字段校验", logType = LogEnumType.QUERY)
    public BaseResult<Object> checkField(@RequestBody CrmCustomerConflictFieldCheckReqVo reqVo) {
        return crmCustomerConflictConfigService.checkSingleFieldConflict(reqVo);
    }
}