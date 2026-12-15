package com.huake.erp.form.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.form.service.SysCustomFormService;
import com.huake.erp.form.vo.req.SysCustomFormPageReqVo;
import com.huake.erp.form.vo.req.SysCustomFormSaveReqVo;
import com.huake.erp.form.vo.req.SysCustomFormStatusReqVo;
import com.huake.erp.form.vo.resp.SysCustomFormCreateByFunnelRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormDetailRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormPageRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormSaveRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * 自定义表单
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@RestController
@RequestMapping(ApiUrlConstant.FORM + "custom")
@Api(tags = "自定义表单")
public class SysCustomFormController {

    @Resource
    private SysCustomFormService sysCustomFormService;

    @PostMapping("save")
    @ApiOperation("表单保存")
    @SysLog(value = "表单保存", logType = LogEnumType.UPDATE)
    public BaseResult<SysCustomFormSaveRespVo> save(@RequestBody SysCustomFormSaveReqVo reqVo) {
        return sysCustomFormService.save(reqVo);
    }

    @GetMapping("{id}")
    @ApiOperation("表单详情")
    public BaseResult<SysCustomFormDetailRespVo> detail(@PathVariable("id") Long id) {
        return sysCustomFormService.detail(id);
    }

    @PostMapping("page")
    @ApiOperation("表单分页")
    public BaseResult<Page<SysCustomFormPageRespVo>> page(@RequestBody SysCustomFormPageReqVo reqVo) {
        return sysCustomFormService.page(reqVo);
    }

    @PostMapping("check/delete")
    @ApiOperation("表单删除前置校验")
    public BaseResult<Object> checkDelete(@RequestBody List<Long> ids) {
        return sysCustomFormService.checkDelete(ids);
    }

    @PostMapping("delete")
    @ApiOperation("表单删除")
    @SysLog(value = "表单删除", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return sysCustomFormService.delete(ids);
    }

    @PostMapping("check/enableOrDisable")
    @ApiOperation("表单启用禁用前置校验")
    public BaseResult<Object> checkEnableOrDisable(@RequestBody SysCustomFormStatusReqVo reqVo) {
        return sysCustomFormService.checkEnableOrDisable(reqVo);
    }

    @PostMapping("enableOrDisable")
    @ApiOperation("表单启用禁用")
    @SysLog(value = "表单启用禁用", logType = LogEnumType.UPDATE)
    public BaseResult<Object> enableOrDisable(@RequestBody SysCustomFormStatusReqVo reqVo) {
        return sysCustomFormService.enableOrDisable(reqVo);
    }

    /**
     * 创建人漏斗
     */
    @PostMapping("createByFunnel")
    @ApiOperation("创建人漏斗")
    public BaseResult<Page<SysCustomFormCreateByFunnelRespVo>> createByFunnel(@RequestBody SysCustomFormPageReqVo reqVo) {
        return sysCustomFormService.createByFunnel(reqVo);
    }

}
