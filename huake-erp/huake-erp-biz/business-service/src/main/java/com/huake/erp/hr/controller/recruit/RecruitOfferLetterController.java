package com.huake.erp.hr.controller.recruit;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.recruit.RecruitOfferLetter;
import com.huake.erp.hr.service.recruit.RecruitOfferLetterService;
import com.huake.erp.hr.vo.req.recruit.RecruitOfferLetterReqVo;
import com.huake.erp.hr.vo.req.recruit.RecruitOfferLetterVo;
import com.huake.erp.hr.vo.req.recruit.ResumeManageReqVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitOfferLetterPageVo;
import com.huake.erp.hr.vo.resp.recruit.ResumeManagePageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-27
 */
@Api(tags = "录取通知接口")
@RestController
@RequestMapping(ApiUrlConstant.HR + "offer/letter")
public class RecruitOfferLetterController {

    @Resource
    private RecruitOfferLetterService offerLetterService;

    @ApiOperation("分页列表")
    @PostMapping("/page")
    public BaseResult<Page<RecruitOfferLetterPageVo>> findList(@RequestBody RecruitOfferLetterReqVo reqVo) {
        return offerLetterService.findList(reqVo);
    }

    @ApiOperation("详情")
    @PostMapping("/get/{id}")
    public BaseResult<RecruitOfferLetter> findById(@PathVariable("id") Long id) {
        return offerLetterService.findById(id);
    }

    @ApiOperation("保存")
    @PostMapping("/save")
    @SysLog(value = "新增录取通知", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@Validated @RequestBody RecruitOfferLetterVo offerLetterVo) {
        return offerLetterService.add(offerLetterVo);
    }

    @ApiOperation("删除")
    @PostMapping("/delete")
    @SysLog(value = "删除录取通知", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return offerLetterService.delete(ids);
    }

    @ApiOperation("删除校验")
    @PostMapping("/check/delete")
    public BaseResult<Boolean> checkDel(@RequestBody List<Long> ids) {
        return offerLetterService.checkDel(ids);
    }

    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改录取通知", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id,
                                     @Validated @RequestBody RecruitOfferLetterVo talentFileVo) {
        return offerLetterService.edit(id, talentFileVo);
    }

    @ApiOperation("修改校验")
    @PostMapping("/check/update/{id}")
    public BaseResult<Object> checkUpdate(@PathVariable("id") Long id) {
        return offerLetterService.checkUpdate(id);
    }

    @ApiOperation("修改状态")
    @PostMapping("/update/status/{id}")
    @SysLog(value = "修改录取通知状态", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateStatus(@PathVariable("id") Long id,
                                           @RequestParam("status") Integer status) {
        return offerLetterService.updateStatus(id, status);
    }

    @ApiOperation("全部分类 type:0部门 1岗位")
    @PostMapping("/category/{type}")
    public BaseResult<List<DownListVo>> category(@PathVariable("type") Integer type) {
        return offerLetterService.category(type);
    }

    @ApiOperation("漏斗-岗位名称")
    @PostMapping("/funnel/post")
    public BaseResult<List<String>> postFunnel(@RequestBody RecruitOfferLetterReqVo reqVo) {
        return offerLetterService.postFunnel(reqVo);
    }

    @ApiOperation("新增简历列表")
    @PostMapping("/resume/page")
    public BaseResult<Page<ResumeManagePageVo>> resumeManagePage(@RequestBody ResumeManageReqVo reqVo) {
        return offerLetterService.resumeManagePage(reqVo);
    }

    @ApiOperation("新增简历列表漏斗-岗位名称")
    @PostMapping("/resume/funnel/post")
    public BaseResult<List<DownListVo>> resumePostFunnel() {
        return offerLetterService.resumePostFunnel();
    }

}
