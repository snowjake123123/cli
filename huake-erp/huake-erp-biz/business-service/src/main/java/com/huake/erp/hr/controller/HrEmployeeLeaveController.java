package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrEmployeeLeaveApply;
import com.huake.erp.hr.service.HrEmployeeLeaveService;
import com.huake.erp.hr.vo.req.HrEmployeeDuplicateCheckVo;
import com.huake.erp.hr.vo.req.HrEmployeeLeavePageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeLeaveUpsertVo;
import com.huake.erp.hr.vo.resp.HrEmployeeLeaveDetailRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 员工离职管理
 *
 * @author lwk
 * @since 2026-05-18
 */
@Api(tags = "员工离职管理")
@RestController
@RequestMapping(ApiUrlConstant.HR + "employee/relation/leave")
public class HrEmployeeLeaveController {

    @Resource
    private HrEmployeeLeaveService hrEmployeeLeaveService;

    @PostMapping("page")
    @ApiOperation("员工离职分页列表")
    public BaseResult<Page<HrEmployeeLeaveApply>> page(@RequestBody HrEmployeeLeavePageReqVo reqVo) {
        return hrEmployeeLeaveService.page(reqVo);
    }

    @PostMapping("funnel/applicant")
    @ApiOperation("申请人漏斗")
    public BaseResult<Page<DownListVo>> applicantFunnel(@RequestBody HrEmployeeLeavePageReqVo reqVo) {
        return hrEmployeeLeaveService.applicantFunnel(reqVo);
    }

    @PostMapping("funnel/employee")
    @ApiOperation("员工姓名漏斗")
    public BaseResult<Page<DownListVo>> employeeFunnel(@RequestBody HrEmployeeLeavePageReqVo reqVo) {
        return hrEmployeeLeaveService.employeeFunnel(reqVo);
    }

    @PostMapping("funnel/dept")
    @ApiOperation("所属部门漏斗")
    public BaseResult<Page<DownListVo>> deptFunnel(@RequestBody HrEmployeeLeavePageReqVo reqVo) {
        return hrEmployeeLeaveService.deptFunnel(reqVo);
    }

    @PostMapping("funnel/post")
    @ApiOperation("岗位名称漏斗")
    public BaseResult<Page<DownListVo>> postFunnel(@RequestBody HrEmployeeLeavePageReqVo reqVo) {
        return hrEmployeeLeaveService.postFunnel(reqVo);
    }

    @PostMapping("save")
    @ApiOperation("保存离职申请")
    public BaseResult<Long> save(@RequestBody HrEmployeeLeaveUpsertVo reqVo) {
        return hrEmployeeLeaveService.save(reqVo);
    }

    @PostMapping("submit")
    @ApiOperation("提交离职申请")
    public BaseResult<Object> submit(@RequestBody HrEmployeeLeaveUpsertVo reqVo) {
        return hrEmployeeLeaveService.submit(reqVo);
    }

    @PostMapping("submit/{id}/{instanceId}")
    @ApiOperation("列表提交离职申请")
    public BaseResult<Object> submit(@PathVariable("id") Long id, @PathVariable("instanceId") Long instanceId) {
        return hrEmployeeLeaveService.submit(id, instanceId);
    }

    @PostMapping("detail/{id}")
    @ApiOperation("离职申请详情")
    public BaseResult<HrEmployeeLeaveDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrEmployeeLeaveService.detail(id);
    }

    @PostMapping("withdraw/{id}")
    @ApiOperation("撤回离职申请")
    public BaseResult<Object> withdraw(@PathVariable("id") Long id) {
        return hrEmployeeLeaveService.withdraw(id);
    }

    @PostMapping("delete")
    @ApiOperation("删除离职申请")
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return hrEmployeeLeaveService.delete(ids);
    }

    @PostMapping("check/duplicate")
    @ApiOperation("校验员工是否存在待生效申请单")
    public BaseResult<Boolean> checkDuplicate(@RequestBody HrEmployeeDuplicateCheckVo reqVo) {
        Long count = hrEmployeeLeaveService.duplicateCount(reqVo.getId(), reqVo.getEmployeeId());
        if (count != null && count > 0) {
            return BaseResult.ofSuccess(true);
        }
        return BaseResult.ofSuccess(false);
    }
}
