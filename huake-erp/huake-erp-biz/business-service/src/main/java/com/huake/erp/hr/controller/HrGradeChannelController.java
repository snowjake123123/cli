package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.service.HrGradeChannelService;
import com.huake.erp.hr.vo.req.HrGradeChannelReqVo;
import com.huake.erp.hr.vo.req.HrGradeChannelCheckNameVo;
import com.huake.erp.hr.vo.req.HrGradeChannelSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeChannelRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.user.vo.req.CommonDataVo;
import com.huake.erp.user.vo.resp.OrgTreeNode;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 职级通道 控制器
 *
 * @author lwk
 * @since 2026-05-29
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "gradeChannel")
@Api(tags = "职级通道接口")
public class HrGradeChannelController {

    @Resource
    private HrGradeChannelService hrGradeChannelService;

    @PostMapping("/page")
    @ApiOperation("分页列表")
    public BaseResult<Page<HrGradeChannelRespVo>> page(@RequestBody HrGradeChannelReqVo reqVo) {
        return hrGradeChannelService.getPage(reqVo);
    }

    @PostMapping("/list")
    @ApiOperation("不分页列表")
    public BaseResult<List<HrGradeChannelRespVo>> list(@RequestBody HrGradeChannelReqVo reqVo) {
        return hrGradeChannelService.getList(reqVo);
    }

    @PostMapping("/funnel/createBy")
    @ApiOperation("创建人漏斗")
    public BaseResult<Page<DownListVo>> funnelCreateBy(@RequestBody HrGradeChannelReqVo reqVo) {
        return hrGradeChannelService.funnelCreateBy(reqVo);
    }

    @PostMapping("/checkName")
    @ApiOperation("校验名称")
    @SysLog(value = "校验名称", logType = LogEnumType.QUERY)
    public BaseResult<Object> checkName(@Valid @RequestBody HrGradeChannelCheckNameVo checkNameVo) {
        return hrGradeChannelService.checkName(checkNameVo, SecurityUtil.getUser());
    }

    @PostMapping("/add")
    @ApiOperation("新增职级通道")
    @SysLog(value = "新增职级通道", logType = LogEnumType.INSERT)
    public BaseResult<Object> add(@Valid @RequestBody HrGradeChannelSaveVo saveVo) {
        return hrGradeChannelService.add(saveVo);
    }

    @PostMapping("/edit")
    @ApiOperation("编辑职级通道")
    @SysLog(value = "编辑职级通道", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@Validated({UpdateGroup.class}) @RequestBody HrGradeChannelSaveVo saveVo) {
        return hrGradeChannelService.edit(saveVo);
    }

    @PostMapping("/checkDelete")
    @ApiOperation("校验删除")
    @SysLog(value = "校验删除", logType = LogEnumType.QUERY)
    public BaseResult<Object> checkDelete(@RequestBody List<Long> ids) {
        return hrGradeChannelService.checkDelete(ids);
    }

    @PostMapping("/delete")
    @ApiOperation("删除职级通道")
    @SysLog(value = "删除职级通道", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return hrGradeChannelService.delete(ids);
    }

    @PostMapping("/enableOrDisable")
    @ApiOperation("启用或禁用")
    @SysLog(value = "启用禁用职级通道", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return hrGradeChannelService.enableOrDisable(reqVo);
    }

    @GetMapping("/tree")
    @ApiOperation("获取职级通道树")
    public BaseResult<List<OrgTreeNode>> tree() {
        return hrGradeChannelService.getTree();
    }

    @PostMapping("/sort")
    @ApiOperation("排序")
    @SysLog(value = "职级通道排序", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> sort(@Valid @RequestBody List<CommonDataVo> idList) {
        return hrGradeChannelService.sort(idList);
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("查询详情")
    public BaseResult<HrGradeChannelRespVo> detail(@PathVariable("id") Long id) {
        return hrGradeChannelService.detail(id);
    }

    @PostMapping("/copyPresetData")
    @ApiOperation("复制预置数据到所有组织")
    @SysLog(value = "复制预置职级通道", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> copyPresetData() {
        return hrGradeChannelService.copyPresetData();
    }
}
