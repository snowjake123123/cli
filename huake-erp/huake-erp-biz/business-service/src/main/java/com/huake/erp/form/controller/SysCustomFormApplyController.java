package com.huake.erp.form.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.form.service.SysCustomFormApplyService;
import com.huake.erp.form.vo.req.SysCustomFormApplyPageReqVo;
import com.huake.erp.form.vo.req.SysCustomFormApplySaveReqVo;
import com.huake.erp.form.vo.req.SysCustomFormApplyStartCheckReqVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyDetailRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyPageRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyPreparedByFunnelRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplySaveRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyShowTeamRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyTreeRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormDetailRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormSelectTreeRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.vo.resp.PcsOperationVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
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
 * 自定义表单申请表 Controller
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@RestController
@RequestMapping(ApiUrlConstant.FORM + "custom/apply")
@Api(tags = "自定义表单申请表")
public class SysCustomFormApplyController {

    @Resource
    private SysCustomFormApplyService sysCustomFormApplyService;

    @GetMapping("formTree")
    @ApiOperation("新增申请-表单名称下拉树")
    public BaseResult<List<SysCustomFormSelectTreeRespVo>> formTree() {
        return sysCustomFormApplyService.formTree();
    }

    @GetMapping("tree")
    @ApiOperation("我的申请左侧树")
    public BaseResult<List<SysCustomFormApplyTreeRespVo>> tree() {
        return sysCustomFormApplyService.tree();
    }

    @GetMapping("showTeamApply")
    @ApiOperation("是否显示团队申请")
    public BaseResult<SysCustomFormApplyShowTeamRespVo> showTeamApply() {
        return sysCustomFormApplyService.showTeamApply();
    }

    @PostMapping("preparedByFunnel")
    @ApiOperation("申请人漏斗")
    public BaseResult<Page<SysCustomFormApplyPreparedByFunnelRespVo>> preparedByFunnel(@RequestBody SysCustomFormApplyPageReqVo reqVo) {
        return sysCustomFormApplyService.preparedByFunnel(reqVo);
    }

    @PostMapping("page")
    @ApiOperation("我的申请分页")
    public BaseResult<Page<SysCustomFormApplyPageRespVo>> page(@RequestBody SysCustomFormApplyPageReqVo reqVo) {
        return sysCustomFormApplyService.page(reqVo);
    }

    @GetMapping("form/{id}")
    @ApiOperation("申请单表单详情")
    public BaseResult<SysCustomFormDetailRespVo> form(@PathVariable("id") Long id) {
        return sysCustomFormApplyService.form(id);
    }

    @PostMapping("check/start")
    @ApiOperation("新增复制申请发起前置校验")
    public BaseResult<Object> checkStart(@RequestBody SysCustomFormApplyStartCheckReqVo reqVo) {
        return sysCustomFormApplyService.checkStart(reqVo);
    }

    @GetMapping("{id}")
    @ApiOperation("我的申请详情")
    public BaseResult<SysCustomFormApplyDetailRespVo> detail(@PathVariable("id") Long id) {
        return sysCustomFormApplyService.detail(id);
    }

    @PostMapping("operation")
    @ApiOperation("我的申请操作权限")
    public BaseResult<PcsOperationVo> operation(Long formId) {
        return sysCustomFormApplyService.operation(formId);
    }

    @PostMapping("save")
    @ApiOperation("保存申请")
    @SysLog(value = "保存自定义表单申请", logType = LogEnumType.UPDATE)
    public BaseResult<SysCustomFormApplySaveRespVo> save(@Valid @RequestBody SysCustomFormApplySaveReqVo reqVo) {
        return sysCustomFormApplyService.save(reqVo);
    }

    @PostMapping("submit")
    @ApiOperation("提交申请")
    @SysLog(value = "提交自定义表单申请", logType = LogEnumType.UPDATE)
    public BaseResult<SysCustomFormApplySaveRespVo> submit(@Valid @RequestBody SysCustomFormApplySaveReqVo reqVo) {
        return sysCustomFormApplyService.submit(reqVo);
    }

    @PostMapping("cancel/{id}")
    @ApiOperation("取消提交申请")
    @SysLog(value = "取消提交自定义表单申请", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("id") Long id) {
        return sysCustomFormApplyService.cancelSubmit(id);
    }

    @PostMapping("check/delete")
    @ApiOperation("删除申请前置校验")
    public BaseResult<Object> checkDelete(@RequestBody List<Long> ids) {
        return sysCustomFormApplyService.checkDelete(ids);
    }

    @PostMapping("delete")
    @ApiOperation("删除申请")
    @SysLog(value = "删除自定义表单申请", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return sysCustomFormApplyService.delete(ids);
    }
}
