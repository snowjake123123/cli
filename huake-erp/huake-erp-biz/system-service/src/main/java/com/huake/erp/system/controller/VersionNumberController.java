package com.huake.erp.system.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.manage.VersionNumber;
import com.huake.erp.system.manage.VersionNumberPageVo;
import com.huake.erp.system.manage.VersionNumberRespVo;
import com.huake.erp.system.service.VersionNumberService;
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
 * (VersionNumber)表控制层
 *
 * @author makejava
 * @since 2024-09-24
 */
@RestController
@Api(tags = "版本号管理")
@RequestMapping(ApiUrlConstant.SYSTEM + "/versionNumber")
public class VersionNumberController {
    /**
     * 服务对象
     */
    @Resource
    private VersionNumberService versionNumberService;

    /**
     * 列表查询
     *
     * @param versionNumber 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询列表")
    public BaseResult<List<VersionNumber>> getVersionNumberList(@RequestBody VersionNumberPageVo versionNumber) {
        return versionNumberService.getVersionNumberByList(versionNumber);
    }


    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("{id}")
    @ApiOperation(value = "查询详情")
    public BaseResult<VersionNumberRespVo> getVersionNumberById(@PathVariable Long id) {
        return versionNumberService.getVersionNumberById(id);
    }

}

