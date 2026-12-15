package com.huake.erp.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDictType;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.vo.req.SysDictTypeReqVo;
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
 * @author xiaokang
 * @since 2022-11-25
 */

@RestController
@RequestMapping(ApiUrlConstant.USER + "dict/type")
@Api(tags = "字典类型")
public class SysDictTypeController {

    @Resource
    private SysDictTypeService dictTypeService;

    /**
     * 字典类型列表
     *
     * @param reqVo 字典类型
     * @return #{@link SysDictType}
     */
    @PostMapping("/list")
    @ApiOperation(value = "字典类型列表")
    public BaseResult<Page<SysDictType>> list(@RequestBody SysDictTypeReqVo reqVo) {
        return dictTypeService.selectDictTypePage(reqVo);
    }


    /**
     * 查询字典类型详细
     */
    @GetMapping(value = "/detail/{dictId}")
    @ApiOperation(value = "查询字典类型详细", notes = "dictId")
    public BaseResult<Object> getInfo(@PathVariable Long dictId) {
        return BaseResult.ofSuccess(dictTypeService.selectDictTypeById(dictId));
    }


    /**
     * 获取字典选择框列表
     */
    @GetMapping("/optionselect")
    @ApiOperation(value = "获取字典选择框列表", notes = "")
    public BaseResult<Object> optionselect() {
        List<SysDictType> dictTypes = dictTypeService.selectDictTypeAll();
        return BaseResult.ofSuccess(dictTypes);
    }

}
