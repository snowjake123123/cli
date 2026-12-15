package com.huake.erp.edm.controller.clue;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bo.dto.BoClueOperateLogReqDto;
import com.huake.erp.edm.clue.service.BoClueOperateLogService;
import com.huake.erp.bo.vo.BoClueOperateLogVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * @Author: rex
 * @Description: 线索日志表 Controller
 * @Date: 2025-03-05
 */
@Api(tags = "线索日志 Controller")
@RestController
@RequestMapping(ApiUrlConstant.BO_CLUE + "boClueOperateLog")
public class BoClueOperateLogController {

    @Resource
    private BoClueOperateLogService boClueOperateLogService;

    /**
     * 列表分页
     */
    @ApiOperation("线索日志分页查询(排序)")
    @PostMapping("/list")
    public BaseResult<Page<BoClueOperateLogVo>> list(@RequestBody BoClueOperateLogReqDto condition) {
        return BaseResult.ofSuccess(boClueOperateLogService.selectPageList(condition));
    }

    /**
     * 线索日志 操作人漏斗
     */
    @ApiOperation("线索日志 操作人漏斗")
    @PostMapping("/getClueoFunnelPerateBy")
    public BaseResult<Object> getClueoFunnelPerateBy(@RequestBody BoClueOperateLogReqDto condition) {
        return BaseResult.ofSuccess(boClueOperateLogService.getClueoFunnelPerateBy(condition));
    }

    /**
     * 线索日志 类型漏斗
     */
    @ApiOperation("线索日志 类型漏斗")
    @PostMapping("/getClueFunnelOperateType")
    public BaseResult<Object> getClueFunnelOperateType(@RequestBody BoClueOperateLogReqDto condition) {
        return BaseResult.ofSuccess(boClueOperateLogService.getClueFunnelOperateType(condition));
    }

}
