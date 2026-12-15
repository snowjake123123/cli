package com.huake.erp.business.controller;

import com.huake.erp.business.service.BizBillRedFlagService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 单据红旗标通用表(BizBillRedFlag)表控制层
 *
 * @author xiaokang
 * @since 2026-01-10
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "/bill/red-flag")
@Api(tags = "单据红旗标管理")
public class BizBillRedFlagController {

    @Resource
    private BizBillRedFlagService bizBillRedFlagService;

    @PostMapping("/add")
    @ApiOperation("添加红旗标记")
    @SysLog(logType = LogEnumType.INSERT, value = "添加红旗标记")
    public BaseResult<Void> addRedFlag(
            @ApiParam(value = "单据类型", required = true) @RequestParam Integer billType,
            @ApiParam(value = "单据ID", required = true) @RequestParam Long billId) {
        return bizBillRedFlagService.addRedFlag(billType, billId);
    }

    @PostMapping("/remove")
    @ApiOperation("删除红旗标记")
    @SysLog(logType = LogEnumType.DEL, value = "删除红旗标记")
    public BaseResult<Void> removeRedFlag(
            @ApiParam(value = "单据类型", required = true) @RequestParam Integer billType,
            @ApiParam(value = "单据ID", required = true) @RequestParam Long billId) {
        return bizBillRedFlagService.removeRedFlag(billType, billId);
    }
}
