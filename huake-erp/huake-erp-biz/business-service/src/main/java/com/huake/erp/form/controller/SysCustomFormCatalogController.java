package com.huake.erp.form.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.form.service.SysCustomFormCatalogService;
import com.huake.erp.form.vo.req.SysCustomFormCatalogPageReqVo;
import com.huake.erp.form.vo.req.SysCustomFormCatalogSaveReqVo;
import com.huake.erp.form.vo.resp.SysCustomFormCatalogDetailRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormCatalogPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 自定义表单分类 Controller
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@RestController
@RequestMapping(ApiUrlConstant.FORM + "custom/catalog")
@Api(tags = "自定义表单分类")
public class SysCustomFormCatalogController {

    @Resource
    private SysCustomFormCatalogService sysCustomFormCatalogService;

    @PostMapping("name/list")
    @ApiOperation("查询表单分类名称")
    public BaseResult<List<DownListVo>> nameList() {
        return sysCustomFormCatalogService.nameList();
    }

    @PostMapping("page")
    @ApiOperation("表单分类列表")
    public BaseResult<Page<SysCustomFormCatalogPageRespVo>> page(@RequestBody SysCustomFormCatalogPageReqVo reqVo) {
        return sysCustomFormCatalogService.page(reqVo);
    }

    @GetMapping("{id}")
    @ApiOperation("表单分类详情")
    public BaseResult<SysCustomFormCatalogDetailRespVo> detail(@PathVariable("id") Long id) {
        return sysCustomFormCatalogService.detail(id);
    }

    @PostMapping("save")
    @ApiOperation("表单分类保存或修改")
    @SysLog(value = "表单分类保存或修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> save(@Validated @RequestBody SysCustomFormCatalogSaveReqVo reqVo) {
        return sysCustomFormCatalogService.save(reqVo);
    }

    @PostMapping("check/delete")
    @ApiOperation("表单分类删除前置校验")
    public BaseResult<Object> checkDelete(@RequestBody List<Long> ids) {
        return sysCustomFormCatalogService.checkDelete(ids);
    }

    @PostMapping("delete")
    @ApiOperation("表单分类删除")
    @SysLog(value = "表单分类删除", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return sysCustomFormCatalogService.delete(ids);
    }
}
