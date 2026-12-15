package com.huake.erp.hr.controller.recruit;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.recruit.RecruitPlanBase;
import com.huake.erp.hr.entity.recruit.RecruitPlanRelatedComment;
import com.huake.erp.hr.service.recruit.RecruitPlanService;
import com.huake.erp.hr.vo.req.recruit.RecruitPlanEditStatusReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitPlanInfoVo;
import com.huake.erp.hr.vo.req.recruit.RecruitPlanRelatedCommentReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitPlanReqVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitPlanPageVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitPlanRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * 招聘计划控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-26
 */
@Api(tags = "招聘计划")
@RestController
@RequestMapping(ApiUrlConstant.HR + "recruit")
public class RecruitPlanController {

    @Resource
    private RecruitPlanService recruitPlanService;

    @ApiOperation("分页列表")
    @PostMapping("/page")
    public BaseResult<Page<RecruitPlanPageVo>> findList(@RequestBody RecruitPlanReqVo reqVo) {
        Page<RecruitPlanPageVo> ipage = recruitPlanService.findList(reqVo);
        return BaseResult.ofSuccess(ipage);
    }

    @ApiOperation("保存")
    @PostMapping("/save")
    @SysLog(value = "保存招聘计划", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@Validated @RequestBody RecruitPlanInfoVo infoVo) {
        RecruitPlanBase base = recruitPlanService.add(infoVo);
        return BaseResult.ofSuccess(base);
    }

    @ApiOperation("删除")
    @PostMapping("/delete")
    @SysLog(value = "删除招聘计划", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return recruitPlanService.delete(ids);
    }

    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改招聘计划", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id, @Validated @RequestBody RecruitPlanInfoVo infoVo) {
        recruitPlanService.edit(id, infoVo);
        return BaseResult.ofSuccess(id);
    }

    @ApiOperation("招聘计划详情")
    @PostMapping("/get/{id}")
    public BaseResult<RecruitPlanRespVo> findById(@PathVariable("id") Long id) {
        RecruitPlanRespVo base = recruitPlanService.findById(id);
        return BaseResult.ofSuccess(base);
    }

    @ApiOperation("相关评论列表")
    @PostMapping("/comment/list/{id}")
    public BaseResult<List<RecruitPlanRelatedComment>> listByPlanId(@PathVariable("id") Long id) {
        List<RecruitPlanRelatedComment> list = recruitPlanService.listByPlanId(id);
        return BaseResult.ofSuccess(list);
    }

    @ApiOperation("评论")
    @PostMapping("/comment")
    public BaseResult<Object> comment(@Validated @RequestBody RecruitPlanRelatedCommentReqVo reqVo) {
        return recruitPlanService.comment(reqVo);
    }

    @ApiOperation("删除评论")
    @PostMapping("/comment/delete/{id}")
    public BaseResult<Object> delComment(@PathVariable("id") Long id) {
        return recruitPlanService.delComment(id);
    }

    @ApiOperation("发起审批")
    @PostMapping("/approve/{id}")
    public BaseResult<Object> approve(@PathVariable("id") Long id, @Validated @RequestBody RecruitPlanInfoVo infoVo) {
        return recruitPlanService.approve(id, infoVo);
    }

    @ApiOperation("取消审核")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelApproval(@PathVariable("id") Long id) {
        return recruitPlanService.cancelApproval(id);
    }

    @ApiOperation("修改状态")
    @PostMapping("/update/status")
    @SysLog(value = "修改状态", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateStatus(@Validated @RequestBody RecruitPlanEditStatusReqVo reqVo) {
        return recruitPlanService.updateStatus(reqVo);
    }

    @ApiOperation("漏斗-岗位数据")
    @PostMapping("/funnel/post")
    public BaseResult<List<String>> postFunnel(@RequestBody RecruitPlanReqVo reqVo) {
        return recruitPlanService.postFunnel(reqVo);
    }

    @ApiOperation("漏斗-部门数据")
    @PostMapping("/funnel/dept")
    public BaseResult<List<String>> deptFunnel(@RequestBody RecruitPlanReqVo reqVo) {
        return recruitPlanService.deptFunnel(reqVo);
    }

    @ApiOperation("漏斗-申请人")
    @PostMapping("/funnel/applicant/name")
    public BaseResult<List<SysUser>> applicantNameFunnel(@RequestBody RecruitPlanReqVo reqVo) {
        return recruitPlanService.applicantNameFunnel(reqVo);
    }

    @ApiOperation("修改权限验证")
    @PostMapping("edit/permission/verify/{id}")
    public BaseResult<Boolean> editPermissionVerify(@PathVariable("id") Long id) {
        return recruitPlanService.editPermissionVerify(id);
    }

    @ApiOperation("删除权限验证")
    @PostMapping("del/permission/verify")
    public BaseResult<Boolean> delPermissionVerify(@RequestBody List<Long> ids) {
        return recruitPlanService.delPermissionVerify(ids);
    }

}
