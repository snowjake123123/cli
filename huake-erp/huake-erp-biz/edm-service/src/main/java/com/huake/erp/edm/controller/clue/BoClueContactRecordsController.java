package com.huake.erp.edm.controller.clue;

import com.huake.erp.bo.dto.BoClueContactRecordsDto;
import com.huake.erp.business.vo.req.BoClueContactRecordsRedFlagUpdateVo;
import com.huake.erp.edm.clue.service.BoClueContactRecordsService;
import com.huake.erp.bo.vo.BoClueContactRecordsVo;
import com.huake.erp.bo.vo.CrmClueContactRecordsVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @Author: rex
 * @Description: 线索联系记录表 Controller
 * @Date: 2025-03-05
 */
@Api(tags = "线索联系记录 Controller")
@RestController
@RequestMapping(ApiUrlConstant.BO_CLUE + "boClueContactRecords")
public class BoClueContactRecordsController {

    @Resource
    private BoClueContactRecordsService boClueContactRecordsService;

    /**
     * 列表分页
     */
    @ApiOperation("线索联系记录新增分页查询(排序)")
    @PostMapping("/list")
    public BaseResult<List<BoClueContactRecordsVo>> list(@RequestBody BoClueContactRecordsDto condition) {
        return BaseResult.ofSuccess(boClueContactRecordsService.list(condition));
    }

    /**
     * 新增线索联系记录表
     */
    @ApiOperation("线索联系记录新增")
    @SysLog(value = "线索联系记录新增", logType = LogEnumType.INSERT)
    @PostMapping("/save")
    public BaseResult<Object> save(@Validated @RequestBody BoClueContactRecordsDto dto) {
        boClueContactRecordsService.save(dto);
        return BaseResult.ofSuccess();
    }

    @ApiOperation("线索联系记录 红旗标志修改")
    @SysLog(value = "线索联系记录红旗标志修改", logType = LogEnumType.UPDATE)
    @PostMapping("/red/flag")
    public BaseResult<Object> redFlag(@Validated @RequestBody BoClueContactRecordsRedFlagUpdateVo dto) {
        boClueContactRecordsService.redFlag(dto);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除线索联系记录表
     */
    @ApiOperation("线索联系记录删除")
    @SysLog(value = "线索联系记录删除", logType = LogEnumType.DEL)
    @PostMapping("/delete")
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        boClueContactRecordsService.delete(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 客户跟进记录线索联系记录详情
     */
    @ApiOperation("客户跟进记录线索联系记录详情")
    @PostMapping("/customer/detail/{id}")
    public BaseResult<CrmClueContactRecordsVo> customerDetail(@PathVariable Long id) {
        return BaseResult.ofSuccess(boClueContactRecordsService.customerDetail(id));
    }
}
