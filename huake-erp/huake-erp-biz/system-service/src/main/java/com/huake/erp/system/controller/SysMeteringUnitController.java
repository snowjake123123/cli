package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.vo.req.SysMeteringUnitReqVo;
import com.huake.erp.model.system.vo.req.SysMeteringUnitVo;
import com.huake.erp.model.system.vo.resp.SysMeteringUnitPageVo;
import com.huake.erp.system.service.SysMeteringUnitService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 计量单位信息表(SysMeteringUnit)表控制层
 *
 * @author kimi
 * @since 2022-11-24
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "meteringUnit/")
@Api(tags = "计量单位管理")
public class SysMeteringUnitController {
    /**
     * 服务对象
     */
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;

    /**
     * 分页查询
     *
     * @param sysMeteringUnit 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页查询计量单位", notes = "pageNum|pageSize")
    public BaseResult<Page<SysMeteringUnitPageVo>> page(@RequestBody SysMeteringUnitReqVo sysMeteringUnit) {
        return sysMeteringUnitService.queryPage(sysMeteringUnit);
    }

    /**
     * 列表查询
     *
     * @param sysMeteringUnit 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询计量单位列表", notes = "meteringUnitList")
    public BaseResult<List<SysMeteringUnitPageVo>> list(@RequestBody SysMeteringUnitReqVo sysMeteringUnit) {
        return sysMeteringUnitService.selectMeteringUnitList(sysMeteringUnit);
    }

    /**
     * 下拉列表查询
     *
     * @param sysMeteringUnit 筛选条件
     * @return 查询结果
     */
    @PostMapping("pull_down/list")
    @ApiOperation(value = "查询计量单位下拉列表")
    public BaseResult<List<SysMeteringUnitPageVo>> listPullDown(@RequestBody SysMeteringUnitReqVo sysMeteringUnit) {
        return sysMeteringUnitService.listPullDown(sysMeteringUnit);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param unitId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{unitId}")
    @ApiOperation(value = "查询单条计量单位", notes = "unitId")
    public BaseResult<SysMeteringUnitPageVo> queryById(@PathVariable("unitId") Long unitId) {
        return sysMeteringUnitService.selectMeteringUnitById(unitId);
    }

    /**
     * 新增数据
     *
     * @param meteringUnitVo 实体
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增计量单位", notes = "meteringUnitVo")
    @SysLog(value = "新增计量单位", logType = LogEnumType.INSERT)
    public BaseResult<Integer> add(@Validated @RequestBody SysMeteringUnitVo meteringUnitVo) {
        return sysMeteringUnitService.insert(meteringUnitVo);
    }

    /**
     * 编辑数据
     *
     * @param meteringUnitVo 实体
     * @return 编辑结果
     */
    @PostMapping("update")
    @ApiOperation(value = "修改计量单位", notes = "meteringUnitVo")
    @SysLog(value = "修改计量单位", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@Validated({UpdateGroup.class}) @RequestBody SysMeteringUnitVo meteringUnitVo) {
        return sysMeteringUnitService.update(meteringUnitVo);
    }

    /**
     * 删除数据
     *
     * @param unitIds 主键
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "批量删除计量单位", notes = "unitIds")
    @SysLog(value = "批量删除计量单位", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> unitIds) {
        return sysMeteringUnitService.deleteMeteringUnit(unitIds);
    }

    /**
     * 启用或禁用
     *
     * @param reqVo 主键
     * @return 删除是否成功
     */
    @PostMapping("enableOrDisable")
    @ApiOperation(value = "禁用和启用", notes = "EnableOrDisableReqVo")
    @SysLog(value = "禁用和启用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysMeteringUnitService.enableOrDisable(reqVo);
    }

}

