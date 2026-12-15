package com.huake.erp.co.controller.report;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.service.report.CoWrRuleService;
import com.huake.erp.co.vo.req.report.CoWrRuleEnableReqVo;
import com.huake.erp.co.vo.req.report.CoWrRuleIdReqVo;
import com.huake.erp.co.vo.req.report.CoWrRuleMembersReqVo;
import com.huake.erp.co.vo.req.report.CoWrRulePageReqVo;
import com.huake.erp.co.vo.req.report.CoWrRuleSaveReqVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleConflictRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleDetailRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleMemberRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRulePageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 工作报告中心-规则 Controller
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "wr")
@Api(tags = "工作报告中心-规则")
public class CoWrRuleController {

    @Resource
    private CoWrRuleService coWrRuleService;

    /**
     * 规则分页
     *
     * @param reqVo 查询参数
     * @return 规则分页结果
     */
    @ApiOperation("工作报告中心-规则分页")
    @PostMapping("rule/page")
    public BaseResult<Page<CoWrRulePageRespVo>> page(@RequestBody CoWrRulePageReqVo reqVo) {
        return coWrRuleService.page(reqVo);
    }

    /**
     * 规则列表动态漏斗
     *
     * @param reqVo 查询参数
     * @return 漏斗选项分页结果
     */
    @ApiOperation("工作报告中心-规则动态漏斗")
    @PostMapping("rule/funnel")
    public BaseResult<Page<CoWrFunnelItemVo>> funnel(@RequestBody CoWrRulePageReqVo reqVo) {
        return coWrRuleService.funnel(reqVo);
    }

    /**
     * 保存规则
     *
     * @param reqVo 保存参数
     * @return 规则ID
     */
    @ApiOperation("工作报告中心-保存规则")
    @PostMapping("rule/save")
    @SysLog(value = "工作报告中心-保存规则", logType = LogEnumType.UPSERT)
    public BaseResult<Long> save(@RequestBody CoWrRuleSaveReqVo reqVo) {
        return coWrRuleService.save(reqVo);
    }

    /**
     * 启用规则
     *
     * @param reqVo 启用参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-启用规则")
    @PostMapping("rule/enable")
    @SysLog(value = "工作报告中心-启用规则", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> enable(@RequestBody CoWrRuleEnableReqVo reqVo) {
        return coWrRuleService.enable(reqVo);
    }

    /**
     * 停用规则
     *
     * @param reqVo 停用参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-停用规则")
    @PostMapping("rule/disable")
    @SysLog(value = "工作报告中心-停用规则", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> disable(@RequestBody CoWrRuleEnableReqVo reqVo) {
        return coWrRuleService.disable(reqVo);
    }

    /**
     * 删除规则
     *
     * @param reqVo 删除参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-删除规则")
    @PostMapping("rule/delete")
    @SysLog(value = "工作报告中心-删除规则", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody CoWrRuleIdReqVo reqVo) {
        return coWrRuleService.delete(reqVo);
    }

    /**
     * 规则冲突检测
     *
     * @param reqVo 待校验规则
     * @return 冲突检测结果
     */
    @ApiOperation("工作报告中心-规则冲突检测")
    @PostMapping("rule/conflictCheck")
    public BaseResult<CoWrRuleConflictRespVo> conflictCheck(@RequestBody CoWrRuleSaveReqVo reqVo) {
        return coWrRuleService.conflictCheck(reqVo);
    }

    /**
     * 适用人员预览
     *
     * @param ruleId 规则ID
     * @return 命中人员列表
     */
    @ApiOperation("工作报告中心-规则适用人员预览")
    @GetMapping("rule/members")
    public BaseResult<List<CoWrRuleMemberRespVo>> members(@RequestParam("ruleId") Long ruleId) {
        CoWrRuleMembersReqVo reqVo = new CoWrRuleMembersReqVo();
        reqVo.setRuleId(ruleId);
        return coWrRuleService.members(reqVo);
    }

    /**
     * 规则详情
     *
     * @param ruleId 规则ID
     * @return 规则详情
     */
    @ApiOperation("工作报告中心-规则详情")
    @GetMapping("rule/detail")
    public BaseResult<CoWrRuleDetailRespVo> detail(@RequestParam("ruleId") Long ruleId) {
        return coWrRuleService.detail(ruleId);
    }
}
