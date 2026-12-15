package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.vo.req.SysProductNameReqVo;
import com.huake.erp.model.system.vo.req.SysProductNameVo;
import com.huake.erp.model.system.vo.resp.SysProductNamePageVo;
import com.huake.erp.system.service.SysProductNameService;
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
 * 产品名称管理
 *
 * @author kimi
 * @since 2022-12-22
 **/
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "productName")
@Api(tags = "产品名称管理")
public class SysProductNameController {
    /**
     * 服务对象
     */
    @Resource
    private SysProductNameService sysProductNameService;

    /**
     * 新增产品名称
     *
     * @param productNameVo 产品名称
     * @return 是否成功
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增产品名称", notes = "productName")
    @SysLog(value = "新增产品名称", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insert(@Valid @RequestBody SysProductNameVo productNameVo) {
        return sysProductNameService.insert(productNameVo);
    }

    /**
     * 修改产品名称
     *
     * @param productNameVo 产品名称
     * @return 是否成功
     */
    @PostMapping("update")
    @ApiOperation(value = "修改产品名称", notes = "productName")
    @SysLog(value = "修改产品名称", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> update(@Validated({UpdateGroup.class}) @RequestBody SysProductNameVo productNameVo) {
        return sysProductNameService.update(productNameVo);
    }

    /**
     * 查询产品名称列表
     *
     * @param productNameReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询产品名称列表", notes = "sysProductNameList")
    public BaseResult<List<SysProductNamePageVo>> getList(@RequestBody SysProductNameReqVo productNameReqVo) {
        return sysProductNameService.getProductNameList(productNameReqVo);
    }

    /**
     * 分页查询产品名称列表
     *
     * @param productNameReqVo 分页对象
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页查询产品名称列表", notes = "sysProductNameList")
    public BaseResult<Page<SysProductNamePageVo>> getPage(@RequestBody SysProductNameReqVo productNameReqVo) {
        return sysProductNameService.getProductNamePage(productNameReqVo);
    }

    /**
     * 查询单条产品名称
     *
     * @param productNameId 产品名称主键
     * @return 查询结果
     */
    @GetMapping("detail/{productNameId}")
    @ApiOperation(value = "查询单条产品名称", notes = "productNameId")
    public BaseResult<SysProductNamePageVo> getById(
            @PathVariable("productNameId") Long productNameId) {
        return sysProductNameService.getProductNameById(productNameId);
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
        return sysProductNameService.delete(idList);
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
        return sysProductNameService.enableOrDisable(reqVo);
    }
}
