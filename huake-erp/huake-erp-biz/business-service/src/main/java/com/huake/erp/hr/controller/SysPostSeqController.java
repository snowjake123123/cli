package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.SysPostSeqService;
import com.huake.erp.hr.vo.req.SysPostSeqReqVo;
import com.huake.erp.hr.vo.req.SysPostSeqSaveVo;
import com.huake.erp.hr.vo.resp.SysPostSeqRespVo;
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
 * 岗位序列 控制器
 *
 * @author lwk
 * @since 2026-05-29
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "postSeq")
@Api(tags = "岗位序列接口")
public class SysPostSeqController {

    @Resource
    private SysPostSeqService sysPostSeqService;

    @PostMapping("/page")
    @ApiOperation("分页列表")
    public BaseResult<Page<SysPostSeqRespVo>> page(@RequestBody SysPostSeqReqVo reqVo) {
        return sysPostSeqService.getPage(reqVo);
    }

    @PostMapping("/list")
    @ApiOperation("不分页列表")
    public BaseResult<List<SysPostSeqRespVo>> list(@RequestBody SysPostSeqReqVo reqVo) {
        return sysPostSeqService.getList(reqVo);
    }

    @PostMapping("/funnel/createBy")
    @ApiOperation("创建人漏斗")
    public BaseResult<Page<DownListVo>> funnelCreateBy(@RequestBody SysPostSeqReqVo reqVo) {
        return sysPostSeqService.funnelCreateBy(reqVo);
    }

    @PostMapping("/add")
    @ApiOperation("新增岗位序列")
    @SysLog(value = "新增岗位序列", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> add(@Valid @RequestBody SysPostSeqSaveVo saveVo) {
        return sysPostSeqService.add(saveVo);
    }

    @PostMapping("/edit")
    @ApiOperation("编辑岗位序列")
    @SysLog(value = "编辑岗位序列", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> edit(@Validated({UpdateGroup.class}) @RequestBody SysPostSeqSaveVo saveVo) {
        return sysPostSeqService.edit(saveVo);
    }

    @PostMapping("/checkDelete")
    @ApiOperation("检查删除岗位序列")
    @SysLog(value = "检查删除岗位序列", logType = LogEnumType.QUERY)
    public BaseResult<Object> checkDelete(@RequestBody List<Long> ids) {
        return sysPostSeqService.checkDelete(ids);
    }

    @PostMapping("/delete")
    @ApiOperation("删除岗位序列")
    @SysLog(value = "删除岗位序列", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return sysPostSeqService.delete(ids);
    }

    @PostMapping("/enableOrDisable")
    @ApiOperation("启用或禁用")
    @SysLog(value = "启用禁用岗位序列", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysPostSeqService.enableOrDisable(reqVo);
    }

    @GetMapping("/tree")
    @ApiOperation("获取岗位序列树")
    public BaseResult<List<OrgTreeNode>> tree() {
        return sysPostSeqService.getTree();
    }

    @PostMapping("/sort")
    @ApiOperation("排序")
    @SysLog(value = "岗位序列排序", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> sort(@Valid @RequestBody List<CommonDataVo> idList) {
        return sysPostSeqService.sort(idList);
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("查询详情")
    public BaseResult<SysPostSeqRespVo> detail(@PathVariable("id") Long id) {
        return sysPostSeqService.detail(id);
    }

    @PostMapping("/copyPresetData")
    @ApiOperation("复制预置数据到所有组织")
    @SysLog(value = "复制预置岗位序列", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> copyPresetData() {
        return sysPostSeqService.copyPresetData();
    }
}

