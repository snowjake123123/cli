package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttOvertimeRuleService;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeConflictReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeRulePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeRuleSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeConflictRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeRuleDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeRulePageRespVo;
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
 * 行政考勤加班规则接口。
 *
 * @author lwk
 * @since 2026-09-08
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/overtimeRule")
@Api(tags = "行政考勤加班规则接口")
public class HrAttOvertimeRuleController {

    @Resource
    private HrAttOvertimeRuleService hrAttOvertimeRuleService;

    @PostMapping("/page")
    @ApiOperation("加班规则分页")
    public BaseResult<Page<HrAttOvertimeRulePageRespVo>> page(@RequestBody HrAttOvertimeRulePageReqVo reqVo) {
        return hrAttOvertimeRuleService.page(reqVo);
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("加班规则详情")
    public BaseResult<HrAttOvertimeRuleDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrAttOvertimeRuleService.detail(id);
    }

    @PostMapping("/save")
    @ApiOperation("新增加班规则（自定义规则）")
    @SysLog(value = "新增加班规则", logType = LogEnumType.INSERT)
    public BaseResult<Long> save(@Validated(InsertGroup.class) @RequestBody HrAttOvertimeRuleSaveReqVo reqVo) {
        return hrAttOvertimeRuleService.save(reqVo);
    }

    @PostMapping("/update")
    @ApiOperation("修改加班规则（默认规则适用范围不可改）")
    @SysLog(value = "修改加班规则", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@Validated(UpdateGroup.class) @RequestBody HrAttOvertimeRuleSaveReqVo reqVo) {
        return hrAttOvertimeRuleService.update(reqVo);
    }

    @PostMapping("/remove")
    @ApiOperation("批量删除加班规则（全公司默认规则禁止删除）")
    @SysLog(value = "删除加班规则", logType = LogEnumType.DEL)
    public BaseResult<Void> remove(@RequestBody List<Long> ids) {
        return hrAttOvertimeRuleService.remove(ids);
    }

    @PostMapping("/scope-conflict")
    @ApiOperation(value = "保存前冲突预检：本次适用范围是否与其他加班规则完全重复",
            notes = "只校验是否存在完全相同的（对象类型+对象ID）声明范围，返回冲突规则名称与冲突范围信息，由前端拦截；"
                    + "默认规则固定全公司、不落范围行，不参与冲突判定")
    public BaseResult<HrAttOvertimeConflictRespVo> scopeConflict(@Validated @RequestBody HrAttOvertimeConflictReqVo reqVo) {
        return hrAttOvertimeRuleService.checkScopeConflict(reqVo);
    }
}
