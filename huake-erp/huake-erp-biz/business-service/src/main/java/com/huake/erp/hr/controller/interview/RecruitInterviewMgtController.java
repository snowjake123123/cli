package com.huake.erp.hr.controller.interview;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.interview.RecruitInterviewMgtService;
import com.huake.erp.hr.vo.req.interview.RecruitInterviewMgtAddVo;
import com.huake.erp.hr.vo.req.interview.RecruitInterviewMgtEditVo;
import com.huake.erp.hr.vo.req.interview.RecruitInterviewMgtReqVo;
import com.huake.erp.hr.vo.resp.interview.RecruitInterviewMgtPageVo;
import com.huake.erp.hr.vo.resp.interview.RecruitInterviewMgtRespVo;
import com.huake.erp.hr.vo.resp.interview.RecruitInterviewRecordRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * 面试管理控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-03
 */
@Api(tags = "面试管理")
@RestController
@RequestMapping(ApiUrlConstant.HR + "interview")
public class RecruitInterviewMgtController {

    @Resource
    private RecruitInterviewMgtService recruitInterviewMgtService;

    @ApiOperation("分页列表")
    @PostMapping("/page")
    public BaseResult<Page<RecruitInterviewMgtPageVo>> page(@RequestBody RecruitInterviewMgtReqVo reqVo) {
        return recruitInterviewMgtService.findList(reqVo);
    }

    @ApiOperation("详情")
    @PostMapping("/get/{id}")
    public BaseResult<RecruitInterviewMgtRespVo> getById(@PathVariable("id") Long id) {
        return recruitInterviewMgtService.findById(id);
    }

    @ApiOperation("新增")
    @PostMapping("/insert")
    public BaseResult<Object> insert(@Validated @RequestBody RecruitInterviewMgtAddVo addVo) {
        return recruitInterviewMgtService.insert(addVo);
    }

    @ApiOperation("删除")
    @PostMapping("/delete")
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return recruitInterviewMgtService.delete(ids);
    }

    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    public BaseResult<Object> update(@PathVariable("id") Long id, @RequestBody RecruitInterviewMgtEditVo editVo) {
        return recruitInterviewMgtService.edit(id, editVo, false);
    }

    @ApiOperation("提交")
    @PostMapping("/submit/{id}")
    public BaseResult<Object> submit(@PathVariable("id") Long id, @RequestBody RecruitInterviewMgtEditVo editVo) {
        return recruitInterviewMgtService.submit(id, editVo);
    }

    @ApiOperation("漏斗-岗位名称")
    @PostMapping("/funnel/post")
    public BaseResult<List<String>> postFunnel(@RequestBody RecruitInterviewMgtReqVo reqVo) {
        return recruitInterviewMgtService.postFunnel(reqVo);
    }

    @ApiOperation("面试记录列表")
    @PostMapping("/record/{id}")
    public BaseResult<List<RecruitInterviewRecordRespVo>> listInterviewRecordByResumeId(@PathVariable("id") Long id) {
        List<RecruitInterviewRecordRespVo> recordRespVos = recruitInterviewMgtService.listInterviewRecordByResumeId(id);
        return BaseResult.ofSuccess(recordRespVos);
    }

}
