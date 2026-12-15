package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrEmployeeTransferApply;
import com.huake.erp.hr.service.HrEmployeeTransferService;
import com.huake.erp.hr.vo.req.HrEmployeeDuplicateCheckVo;
import com.huake.erp.hr.vo.req.HrEmployeeTransferPageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeTransferUpsertVo;
import com.huake.erp.hr.vo.resp.HrEmployeeTransferDetailRespVo;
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
 * 员工调动管理
 *
 * @author lwk
 * @since 2026-05-18
 */
@Api(tags = "员工调动管理")
@RestController
@RequestMapping(ApiUrlConstant.HR + "employee/relation/transfer")
public class HrEmployeeTransferController {

    @Resource
    private HrEmployeeTransferService hrEmployeeTransferService;

    @PostMapping("page")
    @ApiOperation("员工调动分页列表")
    public BaseResult<Page<HrEmployeeTransferApply>> page(@RequestBody HrEmployeeTransferPageReqVo reqVo) {
        return hrEmployeeTransferService.page(reqVo);
    }

    @PostMapping("funnel/applicant")
    @ApiOperation("申请人漏斗")
    public BaseResult<Page<DownListVo>> applicantFunnel(@RequestBody HrEmployeeTransferPageReqVo reqVo) {
        return hrEmployeeTransferService.applicantFunnel(reqVo);
    }

    @PostMapping("funnel/employee")
    @ApiOperation("员工姓名漏斗")
    public BaseResult<Page<DownListVo>> employeeFunnel(@RequestBody HrEmployeeTransferPageReqVo reqVo) {
        return hrEmployeeTransferService.employeeFunnel(reqVo);
    }

    @PostMapping("funnel/before/dept")
    @ApiOperation("调动前部门漏斗")
    public BaseResult<Page<DownListVo>> beforeDeptFunnel(@RequestBody HrEmployeeTransferPageReqVo reqVo) {
        return hrEmployeeTransferService.beforeDeptFunnel(reqVo);
    }

    @PostMapping("funnel/after/dept")
    @ApiOperation("调动后部门漏斗")
    public BaseResult<Page<DownListVo>> afterDeptFunnel(@RequestBody HrEmployeeTransferPageReqVo reqVo) {
        return hrEmployeeTransferService.afterDeptFunnel(reqVo);
    }

    @PostMapping("funnel/before/post")
    @ApiOperation("调动前岗位漏斗")
    public BaseResult<Page<DownListVo>> beforePostFunnel(@RequestBody HrEmployeeTransferPageReqVo reqVo) {
        return hrEmployeeTransferService.beforePostFunnel(reqVo);
    }

    @PostMapping("funnel/after/post")
    @ApiOperation("调动后岗位漏斗")
    public BaseResult<Page<DownListVo>> afterPostFunnel(@RequestBody HrEmployeeTransferPageReqVo reqVo) {
        return hrEmployeeTransferService.afterPostFunnel(reqVo);
    }

    @PostMapping("save")
    @ApiOperation("保存调动申请")
    public BaseResult<Long> save(@RequestBody HrEmployeeTransferUpsertVo reqVo) {
        return hrEmployeeTransferService.save(reqVo);
    }

    @PostMapping("submit")
    @ApiOperation("提交调动申请")
    public BaseResult<Object> submit(@RequestBody HrEmployeeTransferUpsertVo reqVo) {
        return hrEmployeeTransferService.submit(reqVo);
    }

    @PostMapping("submit/{id}/{instanceId}")
    @ApiOperation("列表提交调动申请")
    public BaseResult<Object> submit(@PathVariable("id") Long id, @PathVariable("instanceId") Long instanceId) {
        return hrEmployeeTransferService.submit(id, instanceId);
    }

    @PostMapping("detail/{id}")
    @ApiOperation("调动申请详情")
    public BaseResult<HrEmployeeTransferDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrEmployeeTransferService.detail(id);
    }

    @PostMapping("withdraw/{id}")
    @ApiOperation("撤回调动申请")
    public BaseResult<Object> withdraw(@PathVariable("id") Long id) {
        return hrEmployeeTransferService.withdraw(id);
    }

    @PostMapping("delete")
    @ApiOperation("删除调动申请")
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return hrEmployeeTransferService.delete(ids);
    }

    @PostMapping("check/duplicate")
    @ApiOperation("校验员工是否存在待生效申请单")
    public BaseResult<Boolean> checkDuplicate(@RequestBody HrEmployeeDuplicateCheckVo reqVo) {
        Long count = hrEmployeeTransferService.duplicateCount(reqVo.getId(), reqVo.getEmployeeId());
        if (count != null && count > 0) {
            return BaseResult.ofSuccess(true);
        }
        return BaseResult.ofSuccess(false);
    }
}
