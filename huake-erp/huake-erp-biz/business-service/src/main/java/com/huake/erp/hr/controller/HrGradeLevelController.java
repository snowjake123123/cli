package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.service.HrGradeChannelService;
import com.huake.erp.hr.service.HrGradeLevelPostService;
import com.huake.erp.hr.service.HrGradeLevelService;
import com.huake.erp.hr.vo.req.HrEnableOrDisableReqVo;
import com.huake.erp.hr.vo.req.HrGradeLevelCheckNameVo;
import com.huake.erp.hr.vo.req.HrGradeLevelListReqVo;
import com.huake.erp.hr.vo.req.HrGradeLevelModifyFieldVo;
import com.huake.erp.hr.vo.req.HrGradeLevelReqVo;
import com.huake.erp.hr.vo.req.HrGradeLevelSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelLibRespVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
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

@RestController
@RequestMapping(ApiUrlConstant.HR + "gradeLevel/")
@Api(tags = "职级管理")
public class HrGradeLevelController {

    @Resource
    private HrGradeLevelService hrGradeLevelService;

    @Resource
    private HrGradeChannelService hrGradeChannelService;

    @Resource
    private HrGradeLevelPostService hrGradeLevelPostService;

    @PostMapping("page")
    @ApiOperation("分页查询职级")
    public BaseResult<Page<HrGradeLevelRespVo>> getPage(@RequestBody HrGradeLevelReqVo reqVo) {
        return hrGradeLevelService.getPage(reqVo);
    }

    @PostMapping("funnel/createBy")
    @ApiOperation(value = "动态漏斗-创建人")
    public BaseResult<Page<DownListVo>> funnelCreateBy(@RequestBody HrGradeLevelReqVo reqVo) {
        return hrGradeLevelService.funnelCreateBy(reqVo);
    }

    @PostMapping("list")
    @ApiOperation("不分页查询职级")
    public BaseResult<List<HrGradeLevelRespVo>> list(@RequestBody HrGradeLevelListReqVo reqVo) {
        return hrGradeLevelService.getList(reqVo);
    }

    @GetMapping("detail/{id}")
    @ApiOperation("查询职级详情")
    public BaseResult<HrGradeLevelDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrGradeLevelService.detail(id);
    }

    @PostMapping("checkName")
    @ApiOperation("校验名称")
    @SysLog(value = "校验名称", logType = LogEnumType.QUERY)
    public BaseResult<Object> checkName(@Valid @RequestBody HrGradeLevelCheckNameVo checkNameVo) {
        return hrGradeLevelService.checkName(checkNameVo, SecurityUtil.getUser());
    }

    @PostMapping("add")
    @ApiOperation("新增职级")
    @SysLog(value = "新增职级", logType = LogEnumType.INSERT)
    public BaseResult<Object> add(@Validated @RequestBody HrGradeLevelSaveVo saveVo) {
        return hrGradeLevelService.add(saveVo);
    }

    @PostMapping("edit")
    @ApiOperation("编辑职级")
    @SysLog(value = "编辑职级", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@Validated(UpdateGroup.class) @RequestBody HrGradeLevelSaveVo saveVo) {
        return hrGradeLevelService.edit(saveVo);
    }

    @PostMapping("delete")
    @ApiOperation("批量删除职级")
    @SysLog(value = "批量删除职级", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody List<Long> ids) {
        return hrGradeLevelService.deleteByIds(ids);
    }

    @PostMapping("enableOrDisable")
    @ApiOperation("启用或禁用职级")
    @SysLog(value = "启用或禁用职级", logType = LogEnumType.UPDATE)
    public BaseResult<Object> enableOrDisable(@Valid @RequestBody HrEnableOrDisableReqVo reqVo) {
        return hrGradeLevelService.enableOrDisable(reqVo);
    }

    @PostMapping("checkDisable")
    @ApiOperation("校验职级是否可以禁用")
    public BaseResult<Object> checkDisable(@Valid @RequestBody HrEnableOrDisableReqVo reqVo) {
        return hrGradeLevelService.checkDisable(reqVo);
    }

    @PostMapping("checkLevelRelationStandard")
    @ApiOperation("校验职级是否关联已发布的标准")
    public BaseResult<Object> checkLevelRelationStandard(@RequestBody List<Long> ids) {
        return hrGradeLevelService.checkLevelRelationStandard(ids, false);
    }

    @PostMapping("batch/edit/count")
    @ApiOperation("获取职级批量修改数量")
    public BaseResult<Long> batchModifyFieldCount(@Valid @RequestBody HrGradeLevelReqVo reqVo) {
        return hrGradeLevelService.batchModifyFieldCount(reqVo);
    }

    @PostMapping("modify/field")
    @ApiOperation("批量修改职级字段")
    @SysLog(value = "批量修改职级字段", logType = LogEnumType.UPDATE)
    public BaseResult<Object> modifyField(@Valid @RequestBody HrGradeLevelModifyFieldVo modifyFieldVo) {
        return hrGradeLevelService.modifyField(modifyFieldVo);
    }

    @PostMapping("copyPresetData")
    @ApiOperation("复制预置数据到所有组织")
    @SysLog(value = "复制预置职级数据", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> copyPresetData() {
        return hrGradeChannelService.copyPresetData();
    }

    @GetMapping("levelIdsByPostId/{postId}")
    @ApiOperation("岗位标准--根据岗位ID查询关联的职级信息列表")
    public BaseResult<List<HrGradeLevelDetailRespVo>> getLevelsByPostId(@PathVariable("postId") Long postId) {
        return BaseResult.ofSuccess(hrGradeLevelPostService.selectLevelsByPostId(postId));
    }

    @GetMapping("getLibRelationLevels")
    @ApiOperation("通用标准--查询人才库关联的职级列表")
    public BaseResult<List<HrGradeLevelDetailRespVo>> getLibRelationLevels() {
        return BaseResult.ofSuccess(hrGradeLevelPostService.getLibRelationLevels());
    }

    @GetMapping("levelLib/{levelId}")
    @ApiOperation("查询职级关联的标准库信息")
    public BaseResult<HrGradeLevelLibRespVo> getLevelLibInfo(@PathVariable("levelId") Long levelId) {
        return hrGradeLevelService.getLevelLibInfo(levelId);
    }

    @GetMapping("/levels/{postId}")
    @ApiOperation(value = "通过岗位id查询有岗位/通用标准的职级")
    public BaseResult<List<HrGradeLevelRespVo>> getLevelsByPostIdAndType(@PathVariable("postId") Long postId) {
        return hrGradeLevelService.getLevelsByPostIdAndType(postId);
    }
}
