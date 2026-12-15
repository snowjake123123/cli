package com.huake.erp.schedule.controller;


import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.schedule.service.SysScheduleRuleService;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
@RequestMapping("test/rule")
@Api(tags = "创建任务测试控制器")
public class ScheduleTestController {

    @Resource
    private SysScheduleRuleService sysScheduleRuleService;

    @PostMapping("testCreate")
    public BaseResult<Object> test() {
        sysScheduleRuleService.checkAndCreateXxlJobInfo();
        return BaseResult.ofSuccess();
    }
}
