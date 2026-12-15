package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrEmployeeRegularApplyBase;
import com.huake.erp.hr.service.HrEmployeeRegularApplyService;
import com.huake.erp.hr.vo.req.HrEmployeeRegularApplyInsertVo;
import com.huake.erp.hr.vo.req.HrEmployeeRegularApplyPageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeRegularApplySubmitVo;
import com.huake.erp.hr.vo.req.HrEmployeeRegularApplyUpdateVo;
import com.huake.erp.hr.vo.req.HrEmployeeRegularListSubmitVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRegularApplyDetailRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRegularApplyPageRespVo;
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
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 员工转正申请接口
 *
 * @author jiangzc
 * @since 2026-05-19
 */
@Api(tags = "员工转正申请接口")
@RestController
@RequestMapping(ApiUrlConstant.HR + "employee/relation/regular/apply")
@RequiredArgsConstructor
public class HrEmployeeRegularApplyController {

    @Resource
    private HrEmployeeRegularApplyService regularApplyService;

    @ApiOperation("转正申请列表")
    @PostMapping("/page")
    public BaseResult<Page<HrEmployeeRegularApplyPageRespVo>> page(@RequestBody HrEmployeeRegularApplyPageReqVo pageReqVo) {
        return regularApplyService.pageList(pageReqVo);
    }

    @ApiOperation("新增保存")
    @PostMapping("/save")
    public BaseResult<HrEmployeeRegularApplyBase> save(@RequestBody HrEmployeeRegularApplyInsertVo insertVo) {
        return regularApplyService.saveRegularApply(insertVo);
    }

    @ApiOperation("校验员工是否满足条件")
    @GetMapping("/regularing/{employeeId}")
    public BaseResult<Boolean> regularing(@PathVariable Long employeeId) {
        return regularApplyService.regularing(employeeId);
    }


    @ApiOperation("详情")
    @GetMapping("/detail/{id}")
    public BaseResult<HrEmployeeRegularApplyDetailRespVo> detail(@PathVariable Long id) {
        return regularApplyService.getRegularApplyDetail(id);
    }

    @ApiOperation("修改保存")
    @PostMapping("/update")
    public BaseResult<HrEmployeeRegularApplyBase> update(@RequestBody HrEmployeeRegularApplyUpdateVo updateVo) {
        return regularApplyService.updateRegularApply(updateVo);
    }

    @ApiOperation("提交审批")
    @PostMapping("/listSubmit")
    public BaseResult<Boolean> submit(@RequestBody HrEmployeeRegularListSubmitVo submitVo) {
        return regularApplyService.listSubmitRegularApply(submitVo);
    }

   @ApiOperation("提交审批")
    @PostMapping("/detailSubmit")
    public BaseResult<Boolean> submit(@RequestBody HrEmployeeRegularApplySubmitVo submitVo) {
        return regularApplyService.submitRegularApply(submitVo);
    }

    @ApiOperation("撤回")
    @PostMapping("/withdraw/{id}")
    public BaseResult<Boolean> withdraw(@PathVariable Long id) {
        return regularApplyService.withdrawRegularApply(id);
    }

    @ApiOperation("删除")
    @PostMapping("/delete")
    public BaseResult<Boolean> delete(@RequestBody List<Long> ids) {
        return regularApplyService.deleteRegularApply(ids);
    }

    @ApiOperation("申请人漏斗")
    @PostMapping("/funnel/creators")
    public BaseResult<Page<DownListVo>> creatorFunnel(@RequestBody HrEmployeeRegularApplyPageReqVo pageReqVo) {
        return regularApplyService.getCreatorFunnel(pageReqVo);
    }

    @ApiOperation("员工漏斗")
    @PostMapping("/funnel/employees")
    public BaseResult<Page<DownListVo>> employeeFunnel(@RequestBody HrEmployeeRegularApplyPageReqVo pageReqVo) {
        return regularApplyService.getEmployeeFunnel(pageReqVo);
    }

    @ApiOperation("部门漏斗")
    @PostMapping("/funnel/depts")
    public BaseResult<Page<DownListVo>> deptFunnel(@RequestBody HrEmployeeRegularApplyPageReqVo pageReqVo) {
        return regularApplyService.getDeptFunnel(pageReqVo);
    }

    @ApiOperation("岗位名称漏斗")
    @PostMapping("/funnel/posts")
    public BaseResult<Page<DownListVo>> postFunnel(@RequestBody HrEmployeeRegularApplyPageReqVo pageReqVo) {
        return regularApplyService.getPostFunnel(pageReqVo);
    }

}