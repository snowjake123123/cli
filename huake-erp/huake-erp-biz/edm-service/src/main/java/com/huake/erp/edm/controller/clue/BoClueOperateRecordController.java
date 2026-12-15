package com.huake.erp.edm.controller.clue;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bo.dto.BoClueOperateRecordDto;
import com.huake.erp.bo.vo.BoClueOperateRecordVo;
import com.huake.erp.edm.clue.service.BoClueOperateRecordService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @Author: rex
 * @Description: 线索分配表 Controller
 * @Date: 2025-03-05
 */
@Api(tags = "线索分配 Controller")
@RestController
@RequestMapping(ApiUrlConstant.BO_CLUE + "boClueAllocationRecords")
public class BoClueOperateRecordController {

    @Resource
    private BoClueOperateRecordService boClueOperateRecordService;

    /**
     * 列表分页
     */
    @ApiOperation("线索分配分页查询(排序)")
    @PostMapping("/list")
    public BaseResult<Page<BoClueOperateRecordVo>> list(@RequestBody BoClueOperateRecordDto condition) {
        return BaseResult.ofSuccess(boClueOperateRecordService.list(condition));
    }


    /**
     * 取消分配
     */
    @ApiOperation("取消分配")
    @SysLog(value = "取消分配", logType = LogEnumType.UPDATE)
    @PostMapping("/cancelAllocation")
    public BaseResult<Object> cancelAllocation(@RequestBody BoClueOperateRecordDto dto) {
        boClueOperateRecordService.cancelAllocation(dto);
        return BaseResult.ofSuccess();
    }

    /**
     * 获取创建人/所属人是否在当前登录人的数据权限范围
     */
    @ApiOperation("获取创建人/所属人是否在当前登录人的数据权限范围")
    @PostMapping("/cancelAllocationCheck")
    public BaseResult<Integer> cancelAllocationCheck(@RequestBody BoClueOperateRecordDto dto) {
        return BaseResult.ofSuccess(boClueOperateRecordService.cancelAllocationCheck(dto));
    }

    /**
     * 分配人漏斗
     */
    @ApiOperation("分配人漏斗")
    @PostMapping("/getAllotByList")
    public BaseResult<List<DownListVo>> getAllotByList(@RequestBody BoClueOperateRecordDto reqDto) {
        return BaseResult.ofSuccess(boClueOperateRecordService.getAllotByList(reqDto));
    }

    /**
     * 接收人漏斗
     */
    @ApiOperation("接收人漏斗")
    @PostMapping("/getOwnerNameList")
    public BaseResult<List<DownListVo>> getOwnerNameList(@RequestBody BoClueOperateRecordDto reqDto) {
        return BaseResult.ofSuccess(boClueOperateRecordService.getOwnerNameList(reqDto));
    }

    /**
     * 所属人漏斗
     */
    @ApiOperation("所属人漏斗")
    @PostMapping("/getFinalOwnerNameList")
    public BaseResult<List<DownListVo>> getFinalOwnerNameList(@RequestBody BoClueOperateRecordDto reqDto) {
        return BaseResult.ofSuccess(boClueOperateRecordService.getFinalOwnerNameList(reqDto));
    }
}
