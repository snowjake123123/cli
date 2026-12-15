package com.huake.erp.hr.controller.recruit;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.recruit.RecruitResumeManageService;
import com.huake.erp.hr.vo.req.recruit.RecruitResumeManageVo;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileRelationReqVo;
import com.huake.erp.hr.vo.req.recruit.ResumeManageReqVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitResumeManageRespVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileRelationPageVo;
import com.huake.erp.hr.vo.resp.recruit.ResumeManagePageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-06
 */
@Api(tags = "简历管理接口")
@RestController
@RequestMapping(ApiUrlConstant.HR + "resume")
public class RecruitResumeManageController {

    @Resource
    private RecruitResumeManageService resumeManageService;

    @ApiOperation("分页列表")
    @PostMapping("/page")
    public BaseResult<Page<ResumeManagePageVo>> findList(@RequestBody ResumeManageReqVo reqVo) {
        Page<ResumeManagePageVo> ipage = resumeManageService.findList(reqVo);
        return BaseResult.ofSuccess(ipage);
    }

    @ApiOperation("保存")
    @PostMapping("/save")
    @SysLog(value = "保存简历", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@RequestBody List<RecruitResumeManageVo> infoVo) {
        return resumeManageService.add(infoVo);
    }

    @ApiOperation("删除")
    @PostMapping("/delete")
    @SysLog(value = "删除简历", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return resumeManageService.delete(ids);
    }

    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改简历", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id,
                                     @Validated @RequestBody RecruitResumeManageVo infoVo) {
        id = resumeManageService.edit(id, infoVo);
        return BaseResult.ofSuccess(id);
    }

    @ApiOperation("详情")
    @PostMapping("/get/{id}")
    public BaseResult<RecruitResumeManageRespVo> findById(@PathVariable("id") Long id) {
        RecruitResumeManageRespVo base = resumeManageService.findById(id);
        return BaseResult.ofSuccess(base);
    }

    @ApiOperation("预览简历")
    @PostMapping("/preview/{id}")
    public BaseResult<List<BizFileResp>> previewFile(@PathVariable("id") Long id) {
        return resumeManageService.previewFile(id);
    }

    @ApiOperation("全部分类")
    @PostMapping("/category")
    public BaseResult<List<String>> category() {
        return resumeManageService.category();
    }

    @ApiOperation("漏斗-岗位名称")
    @PostMapping("/funnel/post")
    public BaseResult<List<String>> postFunnel(@RequestBody ResumeManageReqVo reqVo) {
        return resumeManageService.postFunnel(reqVo);
    }

    @ApiOperation("漏斗-求职状态")
    @PostMapping("/funnel/seek")
    public BaseResult<List<String>> seekStatusFunnel() {
        return resumeManageService.seekStatusFunnel();
    }

    @ApiOperation("漏斗-性别")
    @PostMapping("/funnel/gender")
    public BaseResult<List<String>> genderFunnel() {
        return resumeManageService.genderFunnel();
    }

    @ApiOperation("漏斗-学历")
    @PostMapping("/funnel/education")
    public BaseResult<List<String>> educationFunnel() {
        return resumeManageService.educationFunnel();
    }

    @ApiOperation("是否存在面试记录")
    @PostMapping("/check/interview/record")
    public BaseResult<Boolean> existInterviewRecord(@RequestBody List<Long> ids) {
        return resumeManageService.existInterviewRecord(ids);
    }

    @ApiOperation("人才档案选择简历列表")
    @PostMapping("/talent/page")
    public BaseResult<Page<RecruitTalentFileRelationPageVo>> findListByTalent(@RequestBody RecruitTalentFileRelationReqVo reqVo) {
        Page<RecruitTalentFileRelationPageVo> ipage = resumeManageService.findListByTalent(reqVo);
        return BaseResult.ofSuccess(ipage);
    }

    @ApiOperation("重复校验")
    @PostMapping("/duplicate/check/{id}")
    public BaseResult<Object> duplicateCheck(@PathVariable("id") Long id, @RequestBody RecruitResumeManageVo reqVo) {
        return resumeManageService.duplicateCheck(id, reqVo);
    }

    @ApiOperation("修改权限验证")
    @PostMapping("edit/permission/verify/{id}")
    public BaseResult<Boolean> editPermissionVerify(@PathVariable("id") Long id) {
        return resumeManageService.editPermissionVerify(id);
    }

    @ApiOperation("删除权限验证")
    @PostMapping("del/permission/verify")
    public BaseResult<Boolean> delPermissionVerify(@RequestBody List<Long> ids) {
        return resumeManageService.delPermissionVerify(ids);
    }

}
