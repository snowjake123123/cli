package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.perf.PerfIndicatorInfoManagement;
import com.huake.erp.hr.service.PerfIndicatorInfoMgtService;
import com.huake.erp.hr.vo.req.PerfIndicatorInfoManagementVo;
import com.huake.erp.hr.vo.req.PerfIndicatorInfoReqVo;
import com.huake.erp.hr.vo.resp.PerfIndicatorInfoRespVo;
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
 * 指标信息管理控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-22
 */
@Api(tags = "指标信息管理控制层")
@RestController
@RequestMapping(ApiUrlConstant.HR + "perf/indicator/info")
public class PerfIndicatorInfoMgtController {

    @Resource
    private PerfIndicatorInfoMgtService perfIndicatorInfoMgtService;

    /**
     * 查询信息管理列表
     *
     * @param reqVo 查询条件
     * @return 信息管理列表
     */
    @ApiOperation("查询信息管理列表")
    @PostMapping("/page")
    public BaseResult<Page<PerfIndicatorInfoRespVo>> findList(@RequestBody PerfIndicatorInfoReqVo reqVo) {
        return perfIndicatorInfoMgtService.pageList(reqVo);
    }

    /**
     * 查询信息管理列表
     *
     * @param reqVo 查询条件
     * @return 信息管理列表
     */
    @ApiOperation("查询信息管理列表")
    @PostMapping("/all")
    public BaseResult<List<PerfIndicatorInfoRespVo>> findAll(@RequestBody PerfIndicatorInfoReqVo reqVo) {
        return perfIndicatorInfoMgtService.allList(reqVo);
    }

    /**
     * 新增
     *
     * @param addVo 信息对象
     * @return 添加的新对象
     */
    @ApiOperation("新增")
    @PostMapping("/save")
    @SysLog(value = "新增指标信息管理数据", logType = LogEnumType.INSERT)
    public BaseResult<PerfIndicatorInfoManagement> save(@Validated @RequestBody PerfIndicatorInfoManagementVo addVo) {
        return perfIndicatorInfoMgtService.add(addVo);
    }

    /**
     * 删除
     *
     * @param ids 数据id集合
     * @return 是否成功
     */
    @ApiOperation("删除（批量）")
    @PostMapping("/delete")
    @SysLog(value = "删除指标信息管理数据", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return perfIndicatorInfoMgtService.delete(ids);
    }

    /**
     * 修改
     *
     * @param updateVo 信息对象
     * @return 修改后的新对象
     */
    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改指标信息管理数据", logType = LogEnumType.UPDATE)
    public BaseResult<PerfIndicatorInfoManagement> update(@PathVariable("id") Long id,
                                                          @Validated
                                                          @RequestBody PerfIndicatorInfoManagementVo updateVo) {
        return perfIndicatorInfoMgtService.edit(id, updateVo);
    }

    /**
     * 启用
     *
     * @param ids 数据id
     * @return 是否成功
     */
    @ApiOperation("启用")
    @PostMapping("/enable")
    @SysLog(value = "启用指标信息管理数据", logType = LogEnumType.UPDATE)
    public BaseResult<Object> enable(@RequestBody List<Long> ids) {
        return perfIndicatorInfoMgtService.enable(ids);
    }

    /**
     * 禁用
     *
     * @param ids 数据id
     * @return 是否成功
     */
    @ApiOperation("禁用")
    @PostMapping("/disabled")
    @SysLog(value = "禁用指标信息管理数据", logType = LogEnumType.UPDATE)
    public BaseResult<Object> disabled(@RequestBody List<Long> ids) {
        return perfIndicatorInfoMgtService.disabled(ids);
    }

}
