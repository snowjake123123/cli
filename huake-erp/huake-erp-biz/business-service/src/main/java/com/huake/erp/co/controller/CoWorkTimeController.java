package com.huake.erp.co.controller;

import com.huake.erp.co.entity.CoWorkTime;
import com.huake.erp.co.service.CoWorkTimeService;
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

/**
 * 工作时间设置管理表控制层
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "workTime/setting")
@Api(tags = "工作时间设置管理")
public class CoWorkTimeController {

    @Resource
    private CoWorkTimeService coWorkTimeService;

    /**
     * 查询工作时间详情
     *
     * @return 单条数据
     */
    @GetMapping("detail")
    @ApiOperation(value = "查询工作时间详情")
    public BaseResult<CoWorkTime> detail() {
        return BaseResult.ofSuccess(coWorkTimeService.detail());
    }

    /**
     * 编辑工作时间
     *
     * @param coWorkTime 实体
     * @return 编辑结果
     */
    @PostMapping(value = "insertAndUpdate")
    @ApiOperation(value = "编辑工作时间")
    @SysLog(value = "编辑工作时间", logType = LogEnumType.UPDATE)
    public BaseResult<Object> insertAndUpdate(@RequestBody CoWorkTime coWorkTime) {
        return coWorkTimeService.insertAndUpdate(coWorkTime);
    }
}


