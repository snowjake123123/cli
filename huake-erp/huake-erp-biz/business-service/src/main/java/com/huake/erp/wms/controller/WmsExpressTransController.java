package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.entity.WmsExpressTrans;
import com.huake.erp.wms.service.WmsExpressTransService;
import com.huake.erp.wms.vo.req.WmsExpressTransOptionVo;
import com.huake.erp.wms.vo.search.WmsExpressTransSearchVo;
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
 * 快递运输单(WmsExpressTrans)单控制层
 *
 * @author sunxk
 * @since 2023-05-30
 */
@RestController
@RequestMapping(ApiUrlConstant.WMS + "express/trans")
@Api(tags = "快递运输单")
public class WmsExpressTransController {

    @Resource
    private WmsExpressTransService expressTransService;

    /**
     * 分页快递运输单查询
     *
     * @param transSearchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页快递运输单查询")
    public BaseResult<Page<WmsExpressTrans>> getPage(@RequestBody WmsExpressTransSearchVo transSearchVo) {
        return expressTransService.getPage(transSearchVo);
    }

    /**
     * 分页快递运输单查询(无数据权限)
     *
     * @param transSearchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("pageNoPermission")
    @ApiOperation(value = "分页快递运输单查询(无数据权限)")
    public BaseResult<Page<WmsExpressTrans>> getPageNoPermission(@RequestBody WmsExpressTransSearchVo transSearchVo) {
        return expressTransService.getPageNoPermission(transSearchVo);
    }

    /**
     * 查询快递运输单详情
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询快递运输单详情")
    public BaseResult<WmsExpressTrans> queryById(@PathVariable("id") Long id) {
        return expressTransService.queryDetailById(id);
    }

    /**
     * 获取快递运输单下拉框
     *
     * @return 单条数据
     */
    @PostMapping("get/option")
    @ApiOperation(value = "获取快递运输单下拉框")
    public BaseResult<WmsExpressTransOptionVo> getOptionData(@RequestBody List<Integer> transStatus) {
        return expressTransService.getOptionData(transStatus);
    }


    /**
     * 新增数据
     *
     * @param expressTrans 实体
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增快递运输单")
    @SysLog(value = "新增快递运输单", logType = LogEnumType.INSERT)
    public BaseResult<WmsExpressTrans> add(@RequestBody WmsExpressTrans expressTrans) {
        return expressTransService.insert(expressTrans);
    }

    /**
     * 编辑快递运输单
     *
     * @param transId      快递运输单id
     * @param expressTrans 实体
     * @return 新增结果
     */
    @PostMapping(value = "edit/{transId}")
    @ApiOperation(value = "编辑快递运输单")
    @SysLog(value = "编辑快递运输单", logType = LogEnumType.INSERT)
    public BaseResult<WmsExpressTrans> edit(@PathVariable("transId") Long transId,
                                            @RequestBody WmsExpressTrans expressTrans) {
        return expressTransService.edit(false, transId, expressTrans);
    }


    /**
     * 提交快递运输单
     *
     * @param transId      快递运输单id
     * @param expressTrans 快递运输单编辑入参
     * @return 提交结果
     */
    @PostMapping(value = "submit/{transId}")
    @ApiOperation(value = "提交快递运输单")
    @SysLog(value = "提交快递运输单", logType = LogEnumType.UPDATE)
    public BaseResult<WmsExpressTrans> submit(@PathVariable("transId") Long transId,
                                              @RequestBody WmsExpressTrans expressTrans) {
        return expressTransService.submit(transId, expressTrans);
    }


    /**
     * 取消提交快递运输单(只能单个取消)
     *
     * @param transId 快递运输单id
     * @return 取消提交结果
     */
    @ApiOperation("提交快递运输单取消提交")
    @PostMapping("/cancel/submit/{transId}")
    @SysLog(value = "提交快递运输单取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("transId") Long transId) {
        return expressTransService.cancelSubmit(transId);
    }

    /**
     * 删除编辑快递运输单
     *
     * @param transId 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete/{transId}")
    @ApiOperation(value = "删除快递运输单")
    @SysLog(value = "删除快递运输单", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteByIds(@PathVariable("transId") Long transId) {
        return expressTransService.deleteByTransId(transId);
    }

}

