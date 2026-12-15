package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.service.attendance.HrAttGroupService;
import com.huake.erp.hr.service.attendance.HrAttPlaceService;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupNearbyReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupScopeConflictReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupEmployeeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupScopeConflictRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPlaceNearbyRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.vo.resp.SysDeptFindUserVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.validation.annotation.Validated;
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
 * 行政考勤组接口。
 *
 * @author lwk
 * @since 2026-09-04
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/group")
@Api(tags = "行政考勤组接口")
public class HrAttGroupController {

    @Resource
    private HrAttGroupService hrAttGroupService;
    @Resource
    private HrAttPlaceService hrAttPlaceService;

    @PostMapping("/page")
    @ApiOperation("考勤组分页")
    public BaseResult<Page<HrAttGroupPageRespVo>> page(@RequestBody HrAttGroupPageReqVo reqVo) {
        return hrAttGroupService.page(reqVo);
    }

    /**
     * 查询指定考勤组版本下需要打卡或无需打卡的有效员工。
     *
     * @param groupVersionId 列表返回的考勤组版本ID，支持尚未生效的版本
     * @param scopeUsage 范围用途：1需要打卡，2无需打卡
     * @return 员工列表，无匹配人员时返回空集合
     */
    @GetMapping("/employees/{groupVersionId}/{scopeUsage}")
    @ApiOperation("查询考勤组范围员工")
    public BaseResult<List<HrAttGroupEmployeeRespVo>> employees(
            @ApiParam(value = "考勤组版本ID", required = true) @PathVariable("groupVersionId") Long groupVersionId,
            @ApiParam(value = "范围用途：1需要打卡 2无需打卡", allowableValues = "1,2", required = true)
            @PathVariable("scopeUsage") Integer scopeUsage) {
        return hrAttGroupService.listGroupEmployees(groupVersionId, scopeUsage);
    }

    @PostMapping("/funnelLeader")
    @ApiOperation("动态漏斗-负责人")
    public BaseResult<Page<DownListVo>> funnelLeader(@RequestBody HrAttGroupPageReqVo reqVo) {
        return hrAttGroupService.funnelLeader(reqVo);
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("考勤组详情")
    public BaseResult<HrAttGroupDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrAttGroupService.detail(id);
    }

    @PostMapping("/save")
    @ApiOperation("新增考勤组")
    @SysLog(value = "新增考勤组", logType = LogEnumType.INSERT)
    public BaseResult<Long> save(@Validated(InsertGroup.class) @RequestBody HrAttGroupSaveReqVo reqVo) {
        return hrAttGroupService.save(reqVo);
    }

    @PostMapping("/update")
    @ApiOperation("修改考勤组")
    @SysLog(value = "修改考勤组", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@Validated(UpdateGroup.class) @RequestBody HrAttGroupSaveReqVo reqVo) {
        return hrAttGroupService.update(reqVo);
    }

    @PostMapping("/remove")
    @ApiOperation("批量删除考勤组（逻辑删除）")
    @SysLog(value = "删除考勤组", logType = LogEnumType.DEL)
    public BaseResult<Void> remove(@RequestBody List<Long> ids) {
        return hrAttGroupService.remove(ids);
    }

    @PostMapping("/scope-conflict")
    @ApiOperation("保存前冲突检测：本次人员范围是否与其他考勤组冲突")
    public BaseResult<HrAttGroupScopeConflictRespVo> scopeConflict(@Validated @RequestBody HrAttGroupScopeConflictReqVo reqVo) {
        return hrAttGroupService.checkScopeConflict(reqVo);
    }

    /**
     * 跨组20米复用提示（复制自 HrAttPlaceAppController.nearby）。
     * groupId 为空时不排除本组已引用地点（新增考勤组场景）。
     *
     * @param reqVo 请求
     * @return 命中地点列表
     */
    @PostMapping("/nearby")
    @ApiOperation(value = "跨组20米复用提示", notes = "本组织、本组未引用的地点，与传入经纬度距离小于20米时返回（PRD 3.2.8.2）；groupId为空时不排除")
    public BaseResult<List<HrAttPlaceNearbyRespVo>> nearby(@Validated @RequestBody HrAttGroupNearbyReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return BaseResult.ofSuccess(hrAttPlaceService.nearby(user.getOrgId(), reqVo.getGroupId(), reqVo.getLongitude(), reqVo.getLatitude()));
    }

    @GetMapping("/deptFindUser")
    @ApiOperation(value = "部门与在职员工树数据", notes = "结构对齐部门查询用户接口：dept全量部门 + userDept员工主部门行（未关联账号的员工不返回）")
    public BaseResult<SysDeptFindUserVo> deptFindUser(@RequestParam(value = "excludeSelf", required = false) Boolean excludeSelf) {
        return hrAttGroupService.listDeptFindUser(excludeSelf);
    }
}
