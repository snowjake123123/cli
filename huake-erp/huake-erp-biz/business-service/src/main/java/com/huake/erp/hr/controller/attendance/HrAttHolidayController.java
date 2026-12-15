package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttHolidayService;
import com.huake.erp.hr.vo.req.HrEnableOrDisableReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttHolidayGenerateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttHolidayPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttHolidaySaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttHolidayDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttHolidayPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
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
import java.util.List;

/**
 * 行政考勤节假日接口。
 *
 * @author lwk
 * @since 2026-09-07
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/holiday")
@Api(tags = "行政考勤节假日接口")
public class HrAttHolidayController {

    @Resource
    private HrAttHolidayService hrAttHolidayService;

    @PostMapping("/page")
    @ApiOperation("节假日分页（按年份，开始日期倒序、法定在前）")
    public BaseResult<Page<HrAttHolidayPageRespVo>> page(@Validated @RequestBody HrAttHolidayPageReqVo reqVo) {
        return hrAttHolidayService.page(reqVo);
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("节假日详情（含节日日期与调休上班日期）")
    public BaseResult<HrAttHolidayDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrAttHolidayService.detail(id);
    }

    @PostMapping("/save")
    @ApiOperation("新增节假日（仅手动新建，默认启用）")
    @SysLog(value = "新增节假日", logType = LogEnumType.INSERT)
    public BaseResult<Long> save(@Validated(InsertGroup.class) @RequestBody HrAttHolidaySaveReqVo reqVo) {
        return hrAttHolidayService.save(reqVo);
    }

    @PostMapping("/update")
    @ApiOperation("修改节假日（仅手动新建；已开始记录仅可改名称与说明）")
    @SysLog(value = "修改节假日", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@Validated(UpdateGroup.class) @RequestBody HrAttHolidaySaveReqVo reqVo) {
        return hrAttHolidayService.update(reqVo);
    }

    @PostMapping("/enableOrDisable")
    @ApiOperation("启用/停用节假日（批量，启用前重新校验区间重叠）")
    @SysLog(value = "启用/停用节假日", logType = LogEnumType.UPDATE)
    public BaseResult<Void> enableOrDisable(@Validated @RequestBody HrEnableOrDisableReqVo reqVo) {
        return hrAttHolidayService.enableOrDisable(reqVo);
    }

    @PostMapping("/remove")
    @ApiOperation("批量删除节假日（仅手动新建：须已停用且节日与调休日期均未开始）")
    @SysLog(value = "删除节假日", logType = LogEnumType.DEL)
    public BaseResult<Void> remove(@RequestBody List<Long> ids) {
        return hrAttHolidayService.remove(ids);
    }

    /**
     * 为当前登录组织批量生成多个年份的法定节假日。
     *
     * @param reqVo 生成年份集合
     * @return 全部年份的生成结果，任一年失败则整批回滚
     */
    @PostMapping("/generate")
    @ApiOperation("法定节假日多年份生成（请求体years集合，按组织幂等，整批成功或回滚）")
    @SysLog(value = "法定节假日多年份生成", logType = LogEnumType.INSERT)
    public BaseResult<Void> generate(@Validated @RequestBody HrAttHolidayGenerateReqVo reqVo) {
        return hrAttHolidayService.generate(reqVo);
    }
}
