package com.huake.erp.hr.controller.recruit;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.recruit.RecruitOfferLetter;
import com.huake.erp.hr.entity.recruit.RecruitTalentFile;
import com.huake.erp.hr.service.recruit.RecruitTalentFileService;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileRelationReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileBaseRespVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFilePageVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFileRelationPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PostIdName;
import com.huake.erp.user.entity.SysUser;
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
 * @since 2025-02-25
 */
@Api(tags = "人才档案接口")
@RestController
@RequestMapping(ApiUrlConstant.HR + "talent/file")
public class RecruitTalentFileController {

    @Resource
    private RecruitTalentFileService recruitTalentFileService;

    @ApiOperation("分页列表")
    @PostMapping("/page")
    public BaseResult<Page<RecruitTalentFilePageVo>> findList(@RequestBody RecruitTalentFileReqVo reqVo) {
        return recruitTalentFileService.findList(reqVo);
    }

    @ApiOperation("详情")
    @PostMapping("/get/{id}")
    public BaseResult<RecruitTalentFileBaseRespVo> findById(@PathVariable("id") Long id) {
        return recruitTalentFileService.findById(id);
    }

    @ApiOperation("详情-简历信息")
    @PostMapping("/relation/resume/{id}")
    public BaseResult<List<RecruitTalentFileRelationPageVo>> listRelationResumeByTalentId(
            @PathVariable("id") Long id, @RequestBody RecruitTalentFileRelationReqVo reqVo) {
        return recruitTalentFileService.listRelationResumeByTalentId(id, reqVo);
    }

    @ApiOperation("详情-offer信息")
    @PostMapping("/relation/offer/{id}")
    public BaseResult<List<RecruitOfferLetter>> listRelationOfferByTalentId(
            @PathVariable("id") Long id, @RequestBody RecruitTalentFileRelationReqVo reqVo) {
        return recruitTalentFileService.listRelationOfferByTalentId(id, reqVo);
    }

    @ApiOperation("保存")
    @PostMapping("/save")
    @SysLog(value = "新增人才档案", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@Validated @RequestBody RecruitTalentFileVo talentFileVo) {
        return recruitTalentFileService.add(talentFileVo);
    }

    @ApiOperation("保存校验")
    @PostMapping("/check/save")
    public BaseResult<List<RecruitTalentFile>> checkSave(@Validated @RequestBody RecruitTalentFile talentFile) {
        return recruitTalentFileService.checkSave(talentFile);
    }

    @ApiOperation("删除")
    @PostMapping("/delete")
    @SysLog(value = "删除人才档案", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return recruitTalentFileService.delete(ids);
    }

    @ApiOperation("删除校验")
    @PostMapping("/check/delete")
    public BaseResult<Boolean> checkDel(@RequestBody List<Long> ids) {
        return recruitTalentFileService.checkDel(ids);
    }

    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改人才档案", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id,
                                     @Validated @RequestBody RecruitTalentFileVo talentFileVo) {
        return recruitTalentFileService.edit(id, talentFileVo);
    }

    @ApiOperation("修改校验")
    @PostMapping("/check/update/{id}")
    public BaseResult<Object> checkUpdate(@PathVariable("id") Long id) {
        return recruitTalentFileService.checkUpdate(id);
    }

    @ApiOperation("岗位漏斗")
    @PostMapping("/post/funnel")
    public BaseResult<List<PostIdName>> postFunnel(@RequestBody RecruitTalentFileReqVo reqVo) {
        return recruitTalentFileService.postFunnel(reqVo);
    }

    @ApiOperation("人才管理-创建人漏斗")
    @PostMapping("/creator/funnel")
    public BaseResult<List<SysUser>> creatorFunnel(@RequestBody RecruitTalentFileReqVo reqVo) {
        return recruitTalentFileService.creatorFunnel(reqVo);
    }

}
