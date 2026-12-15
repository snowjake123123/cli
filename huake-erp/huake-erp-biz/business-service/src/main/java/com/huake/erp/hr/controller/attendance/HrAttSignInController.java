package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttSignInService;
import com.huake.erp.hr.service.attendance.HrAttSignInSettingService;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInSettingSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInPcDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInSettingRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 行政考勤-工作签到 PC 接口（签到记录分页、漏斗、详情、签到设置查询与保存）。
 *
 * <p>APP 侧接口见 {@link HrAttSignInAppController}，两端共用同一 Service。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/sign-in")
@Api(tags = "行政考勤-工作签到接口")
public class HrAttSignInController {

    @Resource
    private HrAttSignInService hrAttSignInService;

    @Resource
    private HrAttSignInSettingService hrAttSignInSettingService;

    @PostMapping("/page")
    @ApiOperation("PC 签到记录分页")
    public BaseResult<Page<HrAttSignInPageRespVo>> page(@RequestBody HrAttSignInPageReqVo reqVo) {
        return hrAttSignInService.page(reqVo);
    }

    @PostMapping("/funnelSignInUser")
    @ApiOperation("动态漏斗-签到用户")
    public BaseResult<Page<DownListVo>> funnelSignInUser(@RequestBody HrAttSignInPageReqVo reqVo) {
        return hrAttSignInService.funnelSignInUser(reqVo);
    }

    @GetMapping("detail/{id}")
    @ApiOperation("PC 签到记录详情（含签到/签退/跟进照片列表，不含精确经纬度）")
    public BaseResult<HrAttSignInPcDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrAttSignInService.detail(id);
    }

    @GetMapping("/setting")
    @ApiOperation("PC 签到设置查询")
    public BaseResult<HrAttSignInSettingRespVo> getSetting() {
        return hrAttSignInSettingService.getSetting();
    }

    @PostMapping("/setting")
    @ApiOperation("PC 签到设置保存")
    public BaseResult<Long> saveSetting(@Validated @RequestBody HrAttSignInSettingSaveReqVo reqVo) {
        return hrAttSignInSettingService.save(reqVo);
    }
}
