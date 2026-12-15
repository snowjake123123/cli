package com.huake.erp.edm.controller.clue;

import com.huake.erp.bo.dto.BoCluePromptDto;
import com.huake.erp.bo.entity.BoCluePrompt;
import com.huake.erp.edm.clue.service.BoCluePromptService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * @Description: 线索快捷提示语表 Controller
 * @Date: 2025-03-05
 */
@Api(tags = "线索快捷提示语 Controller")
@RestController
@RequestMapping(ApiUrlConstant.BO_CLUE + "boCluePrompt")
public class BoCluePromptController {
    @Resource
    private BoCluePromptService boCluePromptService;

    /**
     * 列表分页
     */
    @ApiOperation("线索快捷提示语分页查询(排序)")
    @PostMapping("/list")
    public BaseResult<List<BoCluePrompt>> list() {
        return BaseResult.ofSuccess(boCluePromptService.list());
    }

    /**
     * 新增线索快捷提示语表
     */
    @ApiOperation("线索快捷提示语新增")
    @SysLog(value = "线索快捷提示语新增", logType = LogEnumType.INSERT)
    @PostMapping("/save")
    public BaseResult<Object> save(@RequestBody BoCluePromptDto dto) {
        boCluePromptService.save(dto);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除线索快捷提示语表
     */
    @ApiOperation("线索快捷提示语删除")
    @SysLog(value = "线索快捷提示语删除", logType = LogEnumType.DEL)
    @PostMapping("/delete")
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        boCluePromptService.delete(ids);
        return BaseResult.ofSuccess();
    }
}
