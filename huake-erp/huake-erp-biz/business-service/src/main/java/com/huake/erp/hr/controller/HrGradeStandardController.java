package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeStandard;
import com.huake.erp.hr.entity.HrGradeStandardDimension;
import com.huake.erp.hr.service.HrGradeStandardService;
import com.huake.erp.hr.vo.req.HrGradeStandardReqVo;
import com.huake.erp.hr.vo.req.HrGradeStandardSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeStandardDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeStandardRespVo;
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
 * 通用职级标准 控制器
 *
 * @author lwk
 * @since 2026-06-15
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "gradeStandard")
@Api(tags = "通用职级标准接口")
public class HrGradeStandardController {

    @Resource
    private HrGradeStandardService hrGradeStandardService;

    @PostMapping("/page")
    @ApiOperation("分页列表")
    public BaseResult<Page<HrGradeStandardRespVo>> page(@RequestBody HrGradeStandardReqVo reqVo) {
        return hrGradeStandardService.getPage(reqVo);
    }

    @PostMapping("/funnel/createBy")
    @ApiOperation("创建人漏斗")
    public BaseResult<Page<DownListVo>> funnelCreateBy(@RequestBody HrGradeStandardReqVo reqVo) {
        return hrGradeStandardService.funnelCreateBy(reqVo);
    }

    @PostMapping("/funnel/updateBy")
    @ApiOperation("更新人漏斗")
    public BaseResult<Page<DownListVo>> funnelUpdateBy(@RequestBody HrGradeStandardReqVo reqVo) {
        return hrGradeStandardService.funnelUpdateBy(reqVo);
    }

    @PostMapping("/funnel/versionCode")
    @ApiOperation("版本号漏斗")
    public BaseResult<Page<DownListVo>> funnelVersionCode(@RequestBody HrGradeStandardReqVo reqVo) {
        return hrGradeStandardService.funnelVersionCode(reqVo);
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("查询详情")
    public BaseResult<HrGradeStandardDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrGradeStandardService.detail(id);
    }

    @GetMapping("/detail/level/{levelId}")
    @ApiOperation("通过职级查询通用标准内容")
    public BaseResult<HrGradeStandardDetailRespVo> detailByLevelId(@PathVariable("levelId") Long levelId) {
        return hrGradeStandardService.detailByLevelId(levelId);
    }

    @GetMapping("/dimension/level/{levelId}")
    @ApiOperation("通过职级查询通用标准关键维度")
    public BaseResult<List<HrGradeStandardDimension>> listDimensionsByLevelId(@PathVariable("levelId") Long levelId) {
        return hrGradeStandardService.listDimensionsByLevelId(levelId);
    }

    @PostMapping("/save")
    @ApiOperation("保存通用标准")
    @SysLog(value = "保存通用标准", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@Valid @RequestBody HrGradeStandardSaveVo saveVo) {
        return hrGradeStandardService.save(saveVo);
    }

    @PostMapping("/publish")
    @ApiOperation("发布新版本")
    @SysLog(value = "发布通用标准", logType = LogEnumType.UPDATE)
    public BaseResult<Object> publish(@Valid @RequestBody HrGradeStandardSaveVo saveVo) {
        return hrGradeStandardService.publish(saveVo);
    }

    @PostMapping("/checkDelete")
    @ApiOperation("预校验删除通用职级标准")
    @SysLog(value = "预校验删除通用职级标准", logType = LogEnumType.QUERY)
    public BaseResult<Boolean> checkDelete(@RequestBody List<Long> ids) {
        return hrGradeStandardService.checkDelete(ids);
    }

    @PostMapping("/delete")
    @ApiOperation("删除通用职级标准")
    @SysLog(value = "删除通用职级标准", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return hrGradeStandardService.delete(ids);
    }

    @PostMapping("/checkPublish")
    @ApiOperation("校验通用标准是否可以发布")
    public BaseResult<Object> checkPublish(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return hrGradeStandardService.checkPublish(reqVo);
    }

    @PostMapping("/publishOrDeactivate")
    @ApiOperation("发布或停用通用职级标准")
    @SysLog(value = "发布或停用通用职级标准", logType = LogEnumType.UPDATE)
    public BaseResult<Object> publishOrDeactivate(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return hrGradeStandardService.publishOrDeactivate(reqVo);
    }

    @PostMapping("/checkOtherEnabled")
    @ApiOperation("校验同职级下是否存在其他启用标准")
    public BaseResult<List<HrGradeStandard>> checkOtherEnabled(@Valid @RequestBody HrGradeStandardSaveVo saveVo) {
        return hrGradeStandardService.checkOtherEnabled(saveVo);
    }
}
