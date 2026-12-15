package com.huake.erp.hr.controller.attendance;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.vo.resp.attendance.HrAttPlaceNearbyRespVo;
import com.huake.erp.hr.service.attendance.HrAttGroupPlaceService;
import com.huake.erp.hr.service.attendance.HrAttGroupPunchService;
import com.huake.erp.hr.service.attendance.HrAttPlaceService;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupNearbyReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPlaceSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupPunchDetailRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * APP 考勤地点接口（考勤组 GPS 维护，PRD 考勤设置-APP-v2.8 §3.3/§3.5）。
 *
 * @author lwk
 * @since 2026-09-15
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/placeApp")
@Api(tags = "APP考勤地点接口")
public class HrAttPlaceAppController {

    @Resource
    private HrAttGroupPunchService punchService;
    @Resource
    private HrAttPlaceService placeService;
    @Resource
    private HrAttGroupPlaceService groupPlaceService;

    /**
     * 维护页回显（GPS/Wi-Fi 开关 + 地点列表 + 并发凭据）。
     *
     * @param groupId 考勤组ID
     * @return 维护回显
     */
    @GetMapping("/list")
    @ApiOperation(value = "考勤组GPS/Wi-Fi维护回显", notes = "返回开关、地点/Wi-Fi引用列表与主档versionNo并发凭据")
    public BaseResult<HrAttGroupPunchDetailRespVo> list(@RequestParam("groupId") Long groupId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return punchService.punchDetail(user.getOrgId(), groupId);
    }

    /**
     * 保存组内 GPS 配置（开关 + 地点引用集合；inline 新增/复用/删除/改范围）。
     *
     * @param reqVo 保存请求
     * @return 操作结果
     */
    @PostMapping("/save")
    @ApiOperation(value = "保存考勤组GPS配置",
            notes = "GPS开关+地点引用集合；组内重叠校验阻止保存；当前与次日版本同写、并发CAS")
    public BaseResult<Void> save(@Valid @RequestBody HrAttPlaceSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return punchService.savePlaceConfig(user, reqVo);
    }

    /**
     * 跨组20米复用提示（groupId 为空时不排除本组已引用地点，适配新增考勤组场景）。
     *
     * @param reqVo 请求
     * @return 命中地点列表
     */
    @PostMapping("/nearby")
    @ApiOperation(value = "跨组20米复用提示", notes = "本组织、本组未引用的地点，与传入经纬度距离小于20米时返回（PRD 3.2.8.2）；groupId为空时不排除")
    public BaseResult<List<HrAttPlaceNearbyRespVo>> nearby(@Validated @RequestBody HrAttGroupNearbyReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return BaseResult.ofSuccess(placeService.nearby(user.getOrgId(), reqVo.getGroupId(), reqVo.getLongitude(), reqVo.getLatitude()));
    }
}