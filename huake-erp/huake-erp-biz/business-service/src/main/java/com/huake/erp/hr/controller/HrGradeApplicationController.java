package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.enums.HrGradeSettingTypeEnum;
import com.huake.erp.hr.service.HrGradeApplicationService;
import com.huake.erp.hr.service.HrGradeSettingService;
import com.huake.erp.hr.vo.dto.HrGradeRuleSettingDto;
import com.huake.erp.hr.vo.req.HrGradeApplicationReqVo;
import com.huake.erp.hr.vo.req.HrGradeApplicationSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeApplicationDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeApplicationRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 职级申请 控制器
 *
 * @author lwk
 * @since 2026-07-02
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "gradeApplication")
@Api(tags = "职级申请接口")
public class HrGradeApplicationController {

    @Resource
    private HrGradeApplicationService hrGradeApplicationService;
    @Resource
    private HrGradeSettingService hrGradeSettingService;

    @PostMapping("page")
    @ApiOperation("分页查询申请列表")
    public BaseResult<Page<HrGradeApplicationRespVo>> getPage(@RequestBody HrGradeApplicationReqVo reqVo) {
        return hrGradeApplicationService.getPage(reqVo);
    }

    @GetMapping("checkAddCondition")
    @ApiOperation("校验新增申请条件")
    public BaseResult<Object> checkAddCondition() {
        return hrGradeApplicationService.checkAddCondition();
    }

    @PostMapping("funnelCreateBy")
    @ApiOperation("动态漏斗-创建人")
    public BaseResult<Page<DownListVo>> funnelCreateBy(@RequestBody HrGradeApplicationReqVo reqVo) {
        return hrGradeApplicationService.funnelCreateBy(reqVo);
    }

    @PostMapping("funnelDept")
    @ApiOperation("动态漏斗-所属部门")
    public BaseResult<Page<DownListVo>> funnelDept(@RequestBody HrGradeApplicationReqVo reqVo) {
        return hrGradeApplicationService.funnelDept(reqVo);
    }

    @GetMapping("detail/{id}")
    @ApiOperation("查询申请详情")
    public BaseResult<HrGradeApplicationDetailRespVo> detail(@PathVariable("id") Long id) {
        return hrGradeApplicationService.detail(id);
    }

    @PostMapping("save")
    @ApiOperation("保存")
    @SysLog(value = "保存职级申请", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@Valid @RequestBody HrGradeApplicationSaveVo saveVo) {
        return hrGradeApplicationService.save(saveVo);
    }

    @PostMapping("submit")
    @ApiOperation("提交申请")
    @SysLog(value = "提交职级申请", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@Valid @RequestBody HrGradeApplicationSaveVo saveVo) {
        return hrGradeApplicationService.submit(saveVo);
    }

    @PostMapping("withdraw/{id}")
    @ApiOperation("撤回申请")
    @SysLog(value = "撤回职级申请", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> withdraw(@PathVariable Long id) {
        return hrGradeApplicationService.withdraw(id);
    }

    @PostMapping("delete")
    @ApiOperation("删除申请")
    @SysLog(value = "删除职级申请", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody List<Long> ids) {
        return hrGradeApplicationService.delete(ids);
    }

    @PostMapping("uploadFile")
    @ApiOperation("上传附件")
    @SysLog(value = "职级申请上传附件", logType = LogEnumType.INSERT)
    public BaseResult<String> uploadFile(@RequestBody List<BizFileReq> fileReq) {
        return hrGradeApplicationService.uploadFile(fileReq);
    }

    @PostMapping("deleteFile")
    @ApiOperation("删除附件")
    @SysLog(value = "职级申请删除附件", logType = LogEnumType.DEL)
    public BaseResult<String> deleteFile(@RequestBody List<BizFileReq> fileReq) {
        return hrGradeApplicationService.deleteFile(fileReq);
    }

    @GetMapping("/getCycleSetting")
    @ApiOperation("查询评估周期设置")
    public BaseResult<HrGradeRuleSettingDto> getCycleSetting() {
        return BaseResult.ofSuccess(hrGradeSettingService.getSettingDtoByTypeAndOrgId(HrGradeSettingTypeEnum.RULE.getVal(), SecurityUtil.getUser().getOrgId()));
    }

    @PostMapping("checkEmployeeEffect")
    @ApiOperation("校验员工在职级调整满一年")
    public BaseResult<Object> checkEmployeeEffect(@RequestBody HrGradeApplicationSaveVo saveVo) {
        return hrGradeApplicationService.checkEmployeeEffect(saveVo);
    }

    @PostMapping("checkResponsibleOrSuperior")
    @ApiOperation("校验当前登录人是否负责人及其上级")
    public BaseResult<Boolean> checkResponsibleOrSuperior() {
        return hrGradeApplicationService.checkResponsibleOrSuperior();
    }
}
