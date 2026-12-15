package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.HrEmployeeFilePreCheckService;
import com.huake.erp.hr.service.HrEmployeeFileRecordService;
import com.huake.erp.hr.service.HrEmployeeFileService;
import com.huake.erp.hr.vo.req.HrEmployeeFileInsertVo;
import com.huake.erp.hr.vo.req.HrEmployeeFilePageReqVo;
import com.huake.erp.hr.vo.req.HrEmployeeFileSelectReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeChangeRecordRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileDetailVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFilePageRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileSelectRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeStatisticCardVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.List;

/**
 * 员工档案接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-04
 */
@Api(tags = "员工档案接口")
@RestController
@RequestMapping(ApiUrlConstant.HR + "employee/file")
public class HrEmployeeFileController {

    @Resource
    private HrEmployeeFileService employeeFileService;

    @Resource
    private HrEmployeeFileRecordService employeeFileRecordService;

    @Resource
    private HrEmployeeFilePreCheckService employeeFilePreCheckService;

    @ApiOperation("新增员工完整档案（所有信息）")
    @PostMapping("add")
    public BaseResult<Boolean> addEmployeeFile(@RequestBody HrEmployeeFileInsertVo dto) {
        return employeeFileService.addEmployeeFile(dto);
    }

    @PostMapping("statistics")
    @ApiOperation(value = "员工档案统计栏")
    public BaseResult<HrEmployeeStatisticCardVo> getStatisticsCard(@RequestBody HrEmployeeFilePageReqVo reqVo) {
        return employeeFileService.getStatisticsCard(reqVo);
    }

    @PostMapping("funnel/depts")
    @ApiOperation(value = "所属部门漏斗")
    public BaseResult<Page<DownListVo>> deptFunnel(@RequestBody HrEmployeeFilePageReqVo reqVo) {
        return employeeFileService.getDeptFunnel(reqVo);
    }

    @PostMapping("funnel/posts")
    @ApiOperation(value = "岗位名称漏斗")
    public BaseResult<Page<DownListVo>> postFunnel(@RequestBody HrEmployeeFilePageReqVo reqVo) {
        return employeeFileService.getPostFunnel(reqVo);
    }

    @ApiOperation("员工档案分页列表")
    @PostMapping("page")
    public BaseResult<Page<HrEmployeeFilePageRespVo>> employeeFilePage(@RequestBody HrEmployeeFilePageReqVo reqVo) {
        return employeeFileService.employeeFilePage(reqVo);
    }

    @PostMapping("select")
    @ApiOperation(value = "当前组织所有员工")
    public BaseResult<List<HrEmployeeFileSelectRespVo>> employeeSelectList(@RequestBody(required = false) HrEmployeeFileSelectReqVo reqVo) {
        return employeeFileService.employeeSelectList(reqVo);
    }

    @PostMapping("selectAll")
    @ApiOperation(value = "当前组织所有员工无员工权限")
    public BaseResult<List<HrEmployeeFileSelectRespVo>> employeeSelectAllList(@RequestBody(required = false) HrEmployeeFileSelectReqVo reqVo) {
        return employeeFileService.employeeSelectAllList(reqVo);
    }

    @PostMapping("detail/{id}")
    @ApiOperation(value = "员工档案详情")
    public BaseResult<HrEmployeeFileDetailVo> detail(@PathVariable("id") Long employeeId) {
        return employeeFileService.detail(employeeId);
    }

    @PostMapping("serviceYears/{id}")
    @ApiOperation(value = "获取员工司龄")
    public BaseResult<String> serviceYears(@PathVariable("id") Long employeeId) {
        return employeeFileService.serviceYears(employeeId);
    }

    @PostMapping("invitationComplete/{id}")
    @ApiOperation(value = "完善邀请")
    public BaseResult<String> invitationComplete(@PathVariable("id") Long employeeId) {
        return employeeFileService.invitationComplete(employeeId);
    }

    @PostMapping("createUser/check")
    @ApiOperation(value = "基于员工创建用户 - 预校验")
    public BaseResult<List<String>> createUserCheck(@RequestBody List<Long> employeeIds) {
        return employeeFileService.createUserCheck(employeeIds);
    }

    @PostMapping("createUser")
    @ApiOperation(value = "基于员工批量创建用户")
    public BaseResult<Object> createUserFromEmployees(@RequestBody List<Long> employeeIds) {
        return employeeFileService.createUserFromEmployees(employeeIds);
    }

    @PostMapping("delete")
    @ApiOperation(value = "批量删除员工档案", notes = "删除档案的同时禁用员工关联的用户")
    @SysLog(value = "批量删除员工档案", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteEmployeeFile(@RequestBody List<Long> employeeIds) {
        return employeeFileService.deleteEmployeeFiles(employeeIds);
    }

    @PostMapping("init/fromUser")
    @ApiOperation(value = "全量初始化：基于组织下现有用户创建员工档案", notes = "body可传入一个id，传入只同步传入的，不传，全部同步")
    public BaseResult<Boolean> batchInitEmployeeFromUsers(@RequestBody(required = false) Long userId) {
        employeeFileService.batchInitEmployeeFromUsers(userId);
        return BaseResult.ofSuccess(true);
    }

    @ApiOperation("导入")
    @PostMapping("/import")
    @SysLog(value = "导入", logType = LogEnumType.INSERT)
    public BaseResult<Object> employeeImport(@RequestParam("file") MultipartFile file,
                                             @RequestParam("duplicateHandlingMode") Integer duplicateHandlingMode) throws IOException {
        return employeeFileService.employeeImport(file, duplicateHandlingMode);
    }

    @PostMapping("preCheck/regular/{id}")
    @ApiOperation(value = "发起转正前置校验")
    public BaseResult<Boolean> preRegularCheck(@PathVariable("id") Long employeeId) {
        return employeeFilePreCheckService.preRegularCheck(employeeId);
    }

    @PostMapping("preCheck/transfer/{id}")
    @ApiOperation(value = "发起调动前置校验")
    public BaseResult<Boolean> preTransferCheck(@PathVariable("id") Long employeeId) {
        return employeeFilePreCheckService.preTransferCheck(employeeId);
    }

    @PostMapping("preCheck/leave/{id}")
    @ApiOperation(value = "发起离职前置校验")
    public BaseResult<Boolean> preLeaveCheck(@PathVariable("id") Long employeeId) {
        return employeeFilePreCheckService.preLeaveCheck(employeeId);
    }

    @PostMapping("preCheck/delete")
    @ApiOperation(value = "删除员工档案前置校验", notes = "批量校验员工存在性、在途单据（转正/调动/离职）及总经理禁用阻断")
    public BaseResult<Boolean> preDeleteCheck(@RequestBody List<Long> employeeIds) {
        return employeeFilePreCheckService.preDeleteCheck(employeeIds);
    }

    @PostMapping("changeRecords/{id}")
    @ApiOperation(value = "员工异动记录", notes = "已入职的入职单、已转正的转正单、已生效的调动单、已离职的离职单，按异动日期倒序")
    public BaseResult<List<HrEmployeeChangeRecordRespVo>> changeRecords(@PathVariable("id") Long employeeId) {
        return employeeFileRecordService.changeRecords(employeeId);
    }
}

