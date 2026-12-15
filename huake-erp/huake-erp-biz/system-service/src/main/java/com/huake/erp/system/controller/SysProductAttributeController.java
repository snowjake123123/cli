package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.vo.req.SysProductAttributeReqVo;
import com.huake.erp.model.system.vo.req.SysProductAttributeVo;
import com.huake.erp.model.system.vo.resp.SysProductAttributePageVo;
import com.huake.erp.system.service.SysProductAttributeService;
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
 * 产品属性
 *
 * @author kimi
 * @since 2022-12-22
 **/
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "/productAttribute")
@Api(tags = "产品属性管理")
public class SysProductAttributeController {
    /**
     * 服务对象
     */
    @Resource
    private SysProductAttributeService sysProductAttributeService;

    /**
     * 产品属性
     *
     * @param productAttribute 产品属性
     * @return 是否成功
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增产品属性", notes = "productAttribute")
    @SysLog(value = "新增产品属性", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insert(
            @Valid @RequestBody SysProductAttributeVo productAttribute) {
        return sysProductAttributeService.insert(productAttribute);
    }

    /**
     * 产品属性
     *
     * @param productAttribute 产品属性
     * @return 是否成功
     */
    @PostMapping("update")
    @ApiOperation(value = "修改产品属性", notes = "productAttributeType")
    @SysLog(value = "修改产品属性", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> update(@Validated({UpdateGroup.class})
                                      @RequestBody SysProductAttributeVo productAttribute) {
        return sysProductAttributeService.update(productAttribute);
    }

    /**
     * 查询产品属性列表
     *
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询产品属性列表", notes = "sysProductAttributeList")
    public BaseResult<List<SysProductAttributePageVo>> getList(
            @RequestBody SysProductAttributeReqVo productAttributeReqVo) {
        return sysProductAttributeService.getAttributeList(productAttributeReqVo);
    }

    /**
     * 分页查询产品属性列表
     *
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页查询产品属性列表", notes = "sysProductAttributeList")
    public BaseResult<Page<SysProductAttributePageVo>> getPage(
            @RequestBody SysProductAttributeReqVo productAttributeReqVo) {
        return sysProductAttributeService.getAttributePage(productAttributeReqVo);
    }

    /**
     * 查询单条产品属性
     *
     * @param attributeId 产品属性主键
     * @return 查询结果
     */
    @GetMapping("detail/{attributeId}")
    @ApiOperation(value = "查询单条产品属性", notes = "attributeId")
    public BaseResult<SysProductAttributePageVo> getById(
            @PathVariable("attributeId") Long attributeId) {
        return sysProductAttributeService.getAttributeById(attributeId);
    }

    /**
     * 批量删除
     *
     * @param idList 主键集合
     * @return 是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "批量删除", notes = "idList")
    @SysLog(value = "批量删除", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return sysProductAttributeService.delete(idList);
    }

    /**
     * 批量启用禁用
     *
     * @param reqVo 启用禁用对象
     * @return 是否成功
     */
    @PostMapping("enableOrDisable")
    @ApiOperation(value = "批量启用禁用", notes = "reqVo")
    @SysLog(value = "批量启用禁用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysProductAttributeService.enableOrDisable(reqVo);
    }
}
