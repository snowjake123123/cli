package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttShiftService;
import com.huake.erp.hr.vo.req.attendance.HrAttShiftPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttShiftReferenceReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttShiftSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftReferenceRespVo;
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
 * 行政考勤班次接口。
 *
 * @author lwk
 * @since 2026-09-07
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/shift")
@Api(tags = "行政考勤班次接口")
public class HrAttShiftController {

    @Resource
    private HrAttShiftService hrAttShiftService;

    /**
     * 批量预检班次引用，合并返回去重考勤组名单。
     *
     * @param reqVo 待预检的班次ID集合
     * @return 整批班次的引用名单及删除资格
     */
    @PostMapping("/reference")
    @ApiOperation("班次修改和删除共用批量引用预检")
    public BaseResult<HrAttShiftReferenceRespVo> reference(@Validated @RequestBody HrAttShiftReferenceReqVo reqVo) {
        return hrAttShiftService.reference(reqVo.getIds());
    }

    @PostMapping("/page")
    @ApiOperation("班次分页")
    public BaseResult<Page<HrAttShiftPageRespVo>> page(@RequestBody HrAttShiftPageReqVo reqVo) {
        return hrAttShiftService.page(reqVo);
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("班次详情")
    public BaseResult<HrAttShiftDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrAttShiftService.detail(id);
    }

    @GetMapping("/defaultDetail")
    @ApiOperation("组织默认班次详情（每组织一个，未初始化时返回空）")
    public BaseResult<HrAttShiftDetailRespVo> defaultDetail() {
        return hrAttShiftService.defaultDetail();
    }

    @PostMapping("/save")
    @ApiOperation("新增班次")
    @SysLog(value = "新增班次", logType = LogEnumType.INSERT)
    public BaseResult<Long> save(@Validated(InsertGroup.class) @RequestBody HrAttShiftSaveReqVo reqVo) {
        return hrAttShiftService.save(reqVo);
    }

    @PostMapping("/update")
    @ApiOperation("修改班次")
    @SysLog(value = "修改班次", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@Validated(UpdateGroup.class) @RequestBody HrAttShiftSaveReqVo reqVo) {
        return hrAttShiftService.update(reqVo);
    }

    @PostMapping("/copy/{id}")
    @ApiOperation("复制班次（自动生成副本名称并复制全部子表）")
    @SysLog(value = "复制班次", logType = LogEnumType.INSERT)
    public BaseResult<Long> copy(@PathVariable("id") Long id) {
        return hrAttShiftService.copy(id);
    }

    @PostMapping("/remove")
    @ApiOperation("批量删除班次（当前被考勤组引用时阻断）")
    @SysLog(value = "删除班次", logType = LogEnumType.DEL)
    public BaseResult<Void> remove(@RequestBody List<Long> ids) {
        return hrAttShiftService.remove(ids);
    }
}
