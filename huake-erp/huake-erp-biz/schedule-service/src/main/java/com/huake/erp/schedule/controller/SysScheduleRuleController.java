package com.huake.erp.schedule.controller;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysScheduleRule;
import com.huake.erp.schedule.service.SysScheduleRuleService;
import com.huake.erp.security.model.SecurityUserInfo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 周期组件控制器
 *
 * @author lwk
 * @date 2024/10/07
 */
@RestController
@RequestMapping(ApiUrlConstant.SCHEDULE + "/rule")
@Api(tags = "周期组件控制器")
public class SysScheduleRuleController {
    @Resource
    private SysScheduleRuleService sysScheduleRuleService;

    @PostMapping("insert")
    @ApiOperation("添加周期规则")
    @SysLog(value = "添加周期规则", logType = LogEnumType.INSERT)
    public BaseResult<SysScheduleRule> insert(@RequestBody @Validated SysScheduleRule sysScheduleRuleVo) {
        return sysScheduleRuleService.insert(sysScheduleRuleVo);
    }

    @GetMapping("/{id}")
    @ApiOperation("获取周期规则详情")
    public BaseResult<SysScheduleRule> getById(@PathVariable Long id) {
        return sysScheduleRuleService.getSysScheduleRuleById(id);
    }

    @PostMapping("update")
    @ApiOperation("更新周期规则")
    @SysLog(value = "更新周期规则", logType = LogEnumType.UPDATE)
    public BaseResult<SysScheduleRule> update(@RequestBody @Validated SysScheduleRule sysScheduleRule) {
        return sysScheduleRuleService.updateSysScheduleRuleById(sysScheduleRule);
    }

    @PostMapping("delete")
    @ApiOperation("删除周期规则")
    @SysLog(value = "删除周期规则", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> ids) {
        return sysScheduleRuleService.deleteByIds(ids);
    }

    @GetMapping("getByObjectId/{objectId}")
    @ApiOperation("通过业务id获取周期规则详情")
    public BaseResult<List<SysScheduleRule>> getByObjectId(@PathVariable Long objectId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(sysScheduleRuleService.getByObjectId(objectId, user.getOrgId()));
    }
}


