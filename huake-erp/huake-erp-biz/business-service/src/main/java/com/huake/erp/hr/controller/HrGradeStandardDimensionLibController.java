package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeStandardDimensionLib;
import com.huake.erp.hr.service.HrGradeStandardDimensionLibService;
import com.huake.erp.hr.vo.req.HrGradeStandardDimensionLibReqVo;
import com.huake.erp.hr.vo.req.HrGradeStandardDimensionLibSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeStandardDimensionLibRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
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
 * 关键维度库 控制器
 *
 * @author lwk
 * @since 2026-06-15
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "gradeStandardDimensionLib")
@Api(tags = "关键维度库接口")
public class HrGradeStandardDimensionLibController {

    @Resource
    private HrGradeStandardDimensionLibService hrGradeStandardDimensionLibService;

    @PostMapping("/page")
    @ApiOperation("分页列表")
    public BaseResult<Page<HrGradeStandardDimensionLibRespVo>> page(@RequestBody HrGradeStandardDimensionLibReqVo reqVo) {
        return hrGradeStandardDimensionLibService.getPage(reqVo);
    }

    @PostMapping("/list")
    @ApiOperation("不分页列表")
    public BaseResult<List<HrGradeStandardDimensionLibRespVo>> list(@RequestBody HrGradeStandardDimensionLibReqVo reqVo) {
        return hrGradeStandardDimensionLibService.getList(reqVo);
    }

    @PostMapping("/funnel/createBy")
    @ApiOperation("创建人漏斗")
    public BaseResult<Page<DownListVo>> funnelCreateBy(@RequestBody HrGradeStandardDimensionLibReqVo reqVo) {
        return hrGradeStandardDimensionLibService.funnelCreateBy(reqVo);
    }

    @GetMapping("/listByLevelId/{levelId}")
    @ApiOperation("通过职级ID查询启用的关键维度库列表")
    public BaseResult<List<HrGradeStandardDimensionLib>> listByLevelId(@PathVariable("levelId") Long levelId) {
        return BaseResult.ofSuccess(hrGradeStandardDimensionLibService.selectEnabledByLevelId(levelId));
    }

    @PostMapping("/save")
    @ApiOperation("批量保存关键维度")
    @SysLog(value = "批量保存关键维度", logType = LogEnumType.UPDATE)
    public BaseResult<Object> save(@Valid @RequestBody List<HrGradeStandardDimensionLibSaveVo> items) {
        return hrGradeStandardDimensionLibService.save(items);
    }

    @PostMapping("/checkDelete/{id}")
    @ApiOperation("删除校验")
    public BaseResult<Boolean> checkDelete(@PathVariable Long id) {
        return hrGradeStandardDimensionLibService.checkDelete(id);
    }

    @PostMapping("/delete/{id}")
    @ApiOperation("删除关键维度项")
    @SysLog(value = "删除关键维度项", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@PathVariable Long id) {
        return hrGradeStandardDimensionLibService.delete(id);
    }

    @PostMapping("/copyPresetData")
    @ApiOperation("拷贝预置关键维度数据到所有组织")
    @SysLog(value = "拷贝预置关键维度数据", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> copyPresetData() {
        return hrGradeStandardDimensionLibService.copyPresetData();
    }
}
