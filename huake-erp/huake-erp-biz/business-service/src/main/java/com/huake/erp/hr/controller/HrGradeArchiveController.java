package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.HrGradeArchiveService;
import com.huake.erp.hr.vo.req.HrGradeArchiveReqVo;
import com.huake.erp.hr.vo.req.HrGradeArchiveSaveVo;
import com.huake.erp.hr.vo.req.HrGradePostLevelDimensionReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileSelectRespVo;
import com.huake.erp.hr.vo.resp.HrGradeApplicationStandardVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveLevelVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveRespVo;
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
 * 职级档案 控制器
 *
 * @author lwk
 * @since 2026-06-15
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "gradeArchive")
@Api(tags = "职级档案接口")
public class HrGradeArchiveController {

    @Resource
    private HrGradeArchiveService hrGradeArchiveService;

    @PostMapping("/page")
    @ApiOperation("分页列表")
    public BaseResult<Page<HrGradeArchiveRespVo>> page(@RequestBody HrGradeArchiveReqVo reqVo) {
        return hrGradeArchiveService.getPage(reqVo);
    }

    @PostMapping("/funnel/createBy")
    @ApiOperation("创建人漏斗")
    public BaseResult<Page<DownListVo>> funnelCreateBy(@RequestBody HrGradeArchiveReqVo reqVo) {
        return hrGradeArchiveService.funnelCreateBy(reqVo);
    }

    @PostMapping("/funnel/updateBy")
    @ApiOperation("更新人漏斗")
    public BaseResult<Page<DownListVo>> funnelUpdateBy(@RequestBody HrGradeArchiveReqVo reqVo) {
        return hrGradeArchiveService.funnelUpdateBy(reqVo);
    }

    @PostMapping("/funnel/dept")
    @ApiOperation("所属部门漏斗")
    public BaseResult<Page<DownListVo>> funnelDept(@RequestBody HrGradeArchiveReqVo reqVo) {
        return hrGradeArchiveService.funnelDept(reqVo);
    }

    @PostMapping("/funnel/post")
    @ApiOperation("岗位漏斗")
    public BaseResult<Page<DownListVo>> funnelPost(@RequestBody HrGradeArchiveReqVo reqVo) {
        return hrGradeArchiveService.funnelPost(reqVo);
    }

    @GetMapping("/detail/{archiveId}")
    @ApiOperation("查询详情")
    public BaseResult<HrGradeArchiveDetailRespVo> detail(@PathVariable("archiveId") Long archiveId) {
        return hrGradeArchiveService.detail(archiveId);
    }

    @GetMapping("/myDetail")
    @ApiOperation("查询当前用户的职级档案详情")
    public BaseResult<HrGradeArchiveDetailRespVo> myDetail() {
        return hrGradeArchiveService.detailByCurrentUser();
    }

    @PostMapping("/standard/dimensions")
    @ApiOperation("通过岗位ID和职级ID查询通用标准关键维度与岗位标准关键维度")
    public BaseResult<List<HrGradeApplicationStandardVo>> getPostLevelDimensions(
            @RequestBody HrGradePostLevelDimensionReqVo reqVo) {
        return hrGradeArchiveService.getPostLevelDimensions(reqVo);
    }

    @GetMapping("/employeesWithoutArchive")
    @ApiOperation("查询无职级档案的未离职员工")
    public BaseResult<List<HrEmployeeFileSelectRespVo>> employeesWithoutArchive() {
        return hrGradeArchiveService.listEmployeesWithoutArchive();
    }

    @GetMapping("/employeesWithArchive")
    @ApiOperation("查询有职级档案的未离职员工")
    public BaseResult<List<HrGradeArchiveDetailRespVo>> employeesWithArchive() {
        return hrGradeArchiveService.listEmployeesWithArchive();
    }

    @GetMapping("/levels/{archiveId}")
    @ApiOperation("查询职级档案的职级")
    public BaseResult<List<HrGradeArchiveLevelVo>> getLevels(@PathVariable("archiveId") Long archiveId) {
        return hrGradeArchiveService.getLevels(archiveId);
    }

    @GetMapping("/gradeStandard/{archiveId}")
    @ApiOperation("查询职级标准")
    public BaseResult<HrGradeArchiveLevelVo> getGradeStandard(@PathVariable("archiveId") Long archiveId) {
        return hrGradeArchiveService.getGradeStandard(archiveId);
    }

    @PostMapping("/save")
    @ApiOperation("保存档案（新增或编辑）")
    @SysLog(value = "保存职级档案", logType = LogEnumType.INSERT)
    public BaseResult<Long> save(@Valid @RequestBody HrGradeArchiveSaveVo saveVo) {
        return hrGradeArchiveService.save(saveVo);
    }

    @PostMapping("/delete")
    @ApiOperation("删除档案")
    @SysLog(value = "删除职级档案", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return hrGradeArchiveService.delete(ids);
    }
}
