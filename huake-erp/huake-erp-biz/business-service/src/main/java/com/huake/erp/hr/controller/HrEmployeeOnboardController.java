package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrEmployeeOnboardBase;
import com.huake.erp.hr.service.HrEmployeeOnboardService;
import com.huake.erp.hr.vo.req.HrEmployeeOnboardCancelVo;
import com.huake.erp.hr.vo.req.HrEmployeeOnboardListSubmitVo;
import com.huake.erp.hr.vo.req.HrEmployeeOnboardPageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeOnboardUpsertVo;
import com.huake.erp.hr.vo.resp.HrEmployeeOnboardDetailRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeOnboardPageRespVo;
import com.huake.erp.hr.vo.resp.RecruitOfferLetterForOnboardVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 员工入职申请接口
 *
 * @author jiangzc
 * @since 2026-05-18
 */
@Api(tags = "员工入职申请接口")
@RestController
@RequestMapping(ApiUrlConstant.HR + "employee/relation/onboard")
@RequiredArgsConstructor
public class HrEmployeeOnboardController {

    @Resource
    private HrEmployeeOnboardService onboardService;


    @ApiOperation("入职申请列表")
    @PostMapping("/page")
    public BaseResult<Page<HrEmployeeOnboardPageRespVo>> page(@RequestBody HrEmployeeOnboardPageReqVo pagReqVo) {
        return onboardService.pageList(pagReqVo);
    }

    @ApiOperation("保存")
    @PostMapping("/save")
    public BaseResult<HrEmployeeOnboardBase> save(@RequestBody HrEmployeeOnboardUpsertVo base) {
        return onboardService.upsertOnboard(base);
    }

    @ApiOperation("详情")
    @GetMapping("/detail/{id}")
    public BaseResult<HrEmployeeOnboardDetailRespVo> detail(@PathVariable Long id) {
        return onboardService.getOnboardDetail(id);
    }

    @ApiOperation("提交审批")
    @PostMapping("/listSubmit")
    public BaseResult<Boolean> submit(@RequestBody HrEmployeeOnboardListSubmitVo submitVo) {
        return onboardService.listSubmitOnboard(submitVo);
    }

    @ApiOperation("提交审批")
    @PostMapping("/detailSubmit")
    public BaseResult<Boolean> submit(@RequestBody HrEmployeeOnboardUpsertVo submitVo) {
        return onboardService.submitOnboard(submitVo);
    }

    @ApiOperation("取消入职")
    @PostMapping("/cancel/{id}")
    public BaseResult<Boolean> cancel(@RequestBody HrEmployeeOnboardCancelVo cancelVo) {
        return onboardService.cancelOnboard(cancelVo);
    }

    @ApiOperation("撤回")
    @PostMapping("/withdraw/{id}")
    public BaseResult<Boolean> withdraw(@PathVariable Long id) {
        return onboardService.withdrawOnboard(id);
    }

    @ApiOperation("删除")
    @PostMapping("/delete")
    public BaseResult<Boolean> delete(@RequestBody List<Long> ids) {
        return onboardService.deleteOnboard(ids);
    }

    @ApiOperation("选择员工")
    @PostMapping("/employees")
    public BaseResult<List<RecruitOfferLetterForOnboardVo>> employees(@RequestParam(required = false) String keyword) {
        return onboardService.listOfferEmployees(keyword);
    }

    @ApiOperation("申请人漏斗")
    @PostMapping("/funnel/creators")
    public BaseResult<Page<DownListVo>> creatorFunnel(@RequestBody HrEmployeeOnboardPageReqVo pagReqVo) {
        return onboardService.getCreatorFunnel(pagReqVo);
    }

    @ApiOperation("部门漏斗")
    @PostMapping("/funnel/depts")
    public BaseResult<Page<DownListVo>> deptFunnel(@RequestBody HrEmployeeOnboardPageReqVo pagReqVo) {
        return onboardService.getDeptFunnel(pagReqVo);
    }

    @ApiOperation("岗位名称漏斗")
    @PostMapping("/funnel/posts")
    public BaseResult<Page<DownListVo>> postFunnel(@RequestBody HrEmployeeOnboardPageReqVo pagReqVo) {
        return onboardService.getPostFunnel(pagReqVo);
    }

}