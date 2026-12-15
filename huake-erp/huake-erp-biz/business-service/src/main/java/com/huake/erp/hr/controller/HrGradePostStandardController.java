package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradePostStandard;
import com.huake.erp.hr.service.HrGradePostStandardService;
import com.huake.erp.hr.vo.req.HrGradePostStandardReqVo;
import com.huake.erp.hr.vo.req.HrGradePostStandardSaveVo;
import com.huake.erp.hr.vo.resp.HrGradePostStandardDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradePostStandardRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 岗位职级标准 控制器
 *
 * @author lwk
 * @since 2026-06-15
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "gradePostStandard")
@Api(tags = "岗位职级标准接口")
public class HrGradePostStandardController {

    @Resource
    private HrGradePostStandardService hrGradePostStandardService;

    @PostMapping("/page")
    @ApiOperation("分页列表")
    public BaseResult<Page<HrGradePostStandardRespVo>> page(@RequestBody HrGradePostStandardReqVo reqVo) {
        return hrGradePostStandardService.getPage(reqVo);
    }

    @PostMapping("/funnel/createBy")
    @ApiOperation("创建人漏斗")
    public BaseResult<Page<DownListVo>> funnelCreateBy(@RequestBody HrGradePostStandardReqVo reqVo) {
        return hrGradePostStandardService.funnelCreateBy(reqVo);
    }

    @PostMapping("/funnel/updateBy")
    @ApiOperation("更新人漏斗")
    public BaseResult<Page<DownListVo>> funnelUpdateBy(@RequestBody HrGradePostStandardReqVo reqVo) {
        return hrGradePostStandardService.funnelUpdateBy(reqVo);
    }

    @PostMapping("/funnel/levelCode")
    @ApiOperation("职级代码漏斗")
    public BaseResult<Page<DownListVo>> funnelLevelCode(@RequestBody HrGradePostStandardReqVo reqVo) {
        return hrGradePostStandardService.funnelLevelCode(reqVo);
    }

    @PostMapping("/funnel/versionCode")
    @ApiOperation("版本号漏斗")
    public BaseResult<Page<DownListVo>> funnelVersionCode(@RequestBody HrGradePostStandardReqVo reqVo) {
        return hrGradePostStandardService.funnelVersionCode(reqVo);
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("查询详情")
    public BaseResult<HrGradePostStandardDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrGradePostStandardService.detail(id);
    }

    @GetMapping("/detail/post/{postId}/level/{levelId}")
    @ApiOperation("通过岗位和职级查询最新岗位标准详情")
    public BaseResult<HrGradePostStandardDetailRespVo> detailByPostAndLevel(@PathVariable("postId") Long postId, @PathVariable("levelId") Long levelId) {
        return hrGradePostStandardService.detailByPostAndLevel(postId, levelId);
    }

    @PostMapping("/save")
    @ApiOperation("保存岗位标准")
    @SysLog(value = "保存岗位标准", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@Valid @RequestBody HrGradePostStandardSaveVo saveVo) {
        return hrGradePostStandardService.save(saveVo);
    }

    @PostMapping("/publish")
    @ApiOperation("发布新版本")
    @SysLog(value = "发布岗位标准", logType = LogEnumType.UPDATE)
    public BaseResult<Object> publish(@Valid @RequestBody HrGradePostStandardSaveVo saveVo) {
        return hrGradePostStandardService.publish(saveVo);
    }

    @PostMapping("/checkDelete")
    @ApiOperation("预校验删除岗位职级标准")
    @SysLog(value = "预校验删除岗位职级标准", logType = LogEnumType.QUERY)
    public BaseResult<Boolean> checkDelete(@RequestBody List<Long> ids) {
        return hrGradePostStandardService.checkDelete(ids);
    }

    @PostMapping("/delete")
    @ApiOperation("删除岗位职级标准")
    @SysLog(value = "删除岗位职级标准", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return hrGradePostStandardService.delete(ids);
    }

    @PostMapping("/checkPublish")
    @ApiOperation("校验岗位标准是否可以发布")
    public BaseResult<Object> checkPublish(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return hrGradePostStandardService.checkPublish(reqVo);
    }

    @PostMapping("/publishOrDeactivate")
    @ApiOperation("发布或停用岗位职级标准")
    @SysLog(value = "发布或停用岗位职级标准", logType = LogEnumType.UPDATE)
    public BaseResult<Object> publishOrDeactivate(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return hrGradePostStandardService.publishOrDeactivate(reqVo);
    }

    @PostMapping("/checkOtherEnabled")
    @ApiOperation("校验同岗位+职级下是否存在其他启用标准")
    public BaseResult<List<HrGradePostStandard>> checkOtherEnabled(@Valid @RequestBody HrGradePostStandardSaveVo saveVo) {
        return hrGradePostStandardService.checkOtherEnabled(saveVo);
    }
}
