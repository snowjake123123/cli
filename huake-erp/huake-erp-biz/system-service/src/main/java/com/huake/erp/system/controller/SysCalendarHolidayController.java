package com.huake.erp.system.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SysCalendarHolidayI18nUpdateItemVo;
import com.huake.erp.model.system.vo.resp.SysCalendarHolidayI18nMissingRespVo;
import com.huake.erp.model.system.vo.resp.SysCalendarHolidayI18nUpdateRespVo;
import com.huake.erp.system.service.SysCalendarHolidayService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 日历节日控制层
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "calendar/holiday")
@Api(tags = "日历节日")
public class SysCalendarHolidayController {

    @Resource
    private SysCalendarHolidayService calendarHolidayService;

    /**
     * 查询缺失的节日国际化资源
     *
     * @return 缺失资源列表
     */
    @PostMapping("i18n/missing")
    @ApiOperation(value = "查询缺失的节日国际化资源")
    public BaseResult<List<SysCalendarHolidayI18nMissingRespVo>> queryMissingHolidayI18n() {
        return BaseResult.ofSuccess(calendarHolidayService.queryMissingHolidayI18n());
    }

    /**
     * 更新节日国际化资源
     *
     * @param items 翻译结果
     * @return 更新结果
     */
    @PostMapping("i18n/update")
    @ApiOperation(value = "更新节日国际化资源")
    public BaseResult<SysCalendarHolidayI18nUpdateRespVo> updateHolidayI18n(
            @RequestBody(required = false) List<SysCalendarHolidayI18nUpdateItemVo> items) {
        return BaseResult.ofSuccess(calendarHolidayService.updateHolidayI18nResources(items));
    }
}
