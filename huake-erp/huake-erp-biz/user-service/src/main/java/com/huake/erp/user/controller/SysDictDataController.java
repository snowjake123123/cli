package com.huake.erp.user.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.service.SysDictDataService;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.vo.req.SysDictDataReqVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;


/**
 * 字典数据
 *
 * @author xiaokang
 * @since 2022-11-25
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "dict/data")
@Api(tags = "字典数据")
public class SysDictDataController {

    @Resource
    private SysDictDataService dictDataService;

    @Resource
    private SysDictTypeService dictTypeService;

    @PostMapping("/list")
    @ApiOperation(value = "字典数据列表")
    public BaseResult<Page<SysDictData>> list(@RequestBody SysDictDataReqVo dictData) {
        return dictDataService.selectDictDataList(dictData);
    }


    /**
     * 查询字典数据详细
     */
    @GetMapping(value = "detail/{dictCode}")
    @ApiOperation(value = "字典数据", notes = "dictCode")
    public BaseResult<SysDictData> getInfo(@PathVariable Long dictCode) {
        return BaseResult.ofSuccess(dictDataService.selectDictDataById(dictCode));
    }

    /**
     * 根据字典类型查询字典数据信息
     */
    @GetMapping(value = "/type/{dictType}")
    @ApiOperation(value = "根据字典类型查询字典数据信息", notes = "dictType")
    public BaseResult<List<SysDictData>> dictType(@PathVariable String dictType) {
        return dictTypeService.selectDictDataByType(dictType);
    }


}
