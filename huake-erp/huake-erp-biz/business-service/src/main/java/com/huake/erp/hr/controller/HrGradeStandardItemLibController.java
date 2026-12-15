package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeStandardItemLib;
import com.huake.erp.hr.service.HrGradeStandardItemLibService;
import com.huake.erp.hr.vo.req.HrGradeStandardItemLibReqVo;
import com.huake.erp.hr.vo.req.HrGradeStandardItemLibSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeStandardItemLibRespVo;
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
 * 入围标准库 控制器
 *
 * @author lwk
 * @since 2026-06-15
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "gradeStandardItemLib")
@Api(tags = "入围标准库接口")
public class HrGradeStandardItemLibController {

    @Resource
    private HrGradeStandardItemLibService hrGradeStandardItemLibService;

    @PostMapping("/page")
    @ApiOperation("分页列表")
    public BaseResult<Page<HrGradeStandardItemLibRespVo>> page(@RequestBody HrGradeStandardItemLibReqVo reqVo) {
        return hrGradeStandardItemLibService.getPage(reqVo);
    }

    @PostMapping("/list")
    @ApiOperation("不分页列表")
    public BaseResult<List<HrGradeStandardItemLibRespVo>> list(@RequestBody HrGradeStandardItemLibReqVo reqVo) {
        return hrGradeStandardItemLibService.getList(reqVo);
    }

    @PostMapping("/funnel/createBy")
    @ApiOperation("创建人漏斗")
    public BaseResult<Page<DownListVo>> funnelCreateBy(@RequestBody HrGradeStandardItemLibReqVo reqVo) {
        return hrGradeStandardItemLibService.funnelCreateBy(reqVo);
    }

    @PostMapping("/save")
    @ApiOperation("批量保存入围标准项")
    @SysLog(value = "批量保存入围标准项", logType = LogEnumType.UPDATE)
    public BaseResult<Object> save(@Valid @RequestBody List<HrGradeStandardItemLibSaveVo> items) {
        return hrGradeStandardItemLibService.save(items);
    }

    @GetMapping("/listByLevelId/{levelId}")
    @ApiOperation("通过职级ID查询启用的入围标准库列表")
    public BaseResult<List<HrGradeStandardItemLib>> listByLevelId(@PathVariable("levelId") Long levelId) {
        return BaseResult.ofSuccess(hrGradeStandardItemLibService.selectEnabledByLevelId(levelId));
    }

    @PostMapping("/checkDelete/{id}")
    @ApiOperation("删除校验")
    public BaseResult<Boolean> checkDelete(@PathVariable Long id) {
        return hrGradeStandardItemLibService.checkDelete(id);
    }

    @PostMapping("/delete/{id}")
    @ApiOperation("删除入围标准项")
    @SysLog(value = "删除入围标准项", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@PathVariable Long id) {
        return hrGradeStandardItemLibService.delete(id);
    }

    @PostMapping("/copyPresetData")
    @ApiOperation("拷贝预置入围标准数据到所有组织")
    @SysLog(value = "拷贝预置入围标准数据", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> copyPresetData() {
        return hrGradeStandardItemLibService.copyPresetData();
    }
}
