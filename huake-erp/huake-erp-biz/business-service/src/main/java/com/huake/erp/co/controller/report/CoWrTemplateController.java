package com.huake.erp.co.controller.report;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.service.report.CoWrTemplateService;
import com.huake.erp.co.vo.req.report.CoWrTemplateIdReqVo;
import com.huake.erp.co.vo.req.report.CoWrTemplatePageReqVo;
import com.huake.erp.co.vo.req.report.CoWrTemplatePreviewReqVo;
import com.huake.erp.co.vo.req.report.CoWrTemplateSaveReqVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleMemberRespVo;
import com.huake.erp.co.vo.resp.report.CoWrTemplateDetailRespVo;
import com.huake.erp.co.vo.resp.report.CoWrTemplatePageRespVo;
import com.huake.erp.co.vo.resp.report.CoWrTemplatePreviewRespVo;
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
 * 工作报告中心-模板 Controller
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "wr")
@Api(tags = "工作报告中心-模板")
public class CoWrTemplateController {

    @Resource
    private CoWrTemplateService coWrTemplateService;

    /**
     * 模板分页
     *
     * @param reqVo 查询参数
     * @return 模板分页结果
     */
    @ApiOperation("工作报告中心-模板分页")
    @PostMapping("template/page")
    public BaseResult<Page<CoWrTemplatePageRespVo>> page(@RequestBody CoWrTemplatePageReqVo reqVo) {
        return coWrTemplateService.page(reqVo);
    }

    /**
     * 模板列表动态漏斗
     *
     * @param reqVo 查询参数
     * @return 漏斗选项分页结果
     */
    @ApiOperation("工作报告中心-模板动态漏斗")
    @PostMapping("template/funnel")
    public BaseResult<Page<CoWrFunnelItemVo>> funnel(@RequestBody CoWrTemplatePageReqVo reqVo) {
        return coWrTemplateService.funnel(reqVo);
    }

    /**
     * 模板详情（编辑回显）
     *
     * @param templateId 模板ID
     * @return 模板详情
     */
    @ApiOperation("工作报告中心-模板详情")
    @GetMapping("template/detail")
    public BaseResult<CoWrTemplateDetailRespVo> detail(@RequestParam("templateId") Long templateId,
                                                       @RequestParam(value = "version", required = false) Integer version) {
        return coWrTemplateService.detail(templateId, version);
    }

    /**
     * 保存模板
     *
     * @param reqVo 保存参数
     * @return 模板ID
     */
    @ApiOperation("工作报告中心-保存模板")
    @PostMapping("template/save")
    @SysLog(value = "工作报告中心-保存模板", logType = LogEnumType.UPSERT)
    public BaseResult<Long> save(@RequestBody CoWrTemplateSaveReqVo reqVo) {
        return coWrTemplateService.save(reqVo);
    }

    /**
     * 启用模板
     *
     * @param reqVo 启用参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-启用模板")
    @PostMapping("template/enable")
    @SysLog(value = "工作报告中心-启用模板", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> enable(@RequestBody CoWrTemplateIdReqVo reqVo) {
        return coWrTemplateService.enable(reqVo);
    }

    /**
     * 停用模板
     *
     * @param reqVo 停用参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-停用模板")
    @PostMapping("template/disable")
    @SysLog(value = "工作报告中心-停用模板", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> disable(@RequestBody CoWrTemplateIdReqVo reqVo) {
        return coWrTemplateService.disable(reqVo);
    }

    /**
     * 删除模板
     *
     * @param reqVo 删除参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-删除模板")
    @PostMapping("template/delete")
    @SysLog(value = "工作报告中心-删除模板", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody CoWrTemplateIdReqVo reqVo) {
        return coWrTemplateService.delete(reqVo);
    }

    /**
     * 模板预览
     *
     * @param reqVo 预览参数
     * @return 预览结果
     */
    @ApiOperation("工作报告中心-模板预览")
    @PostMapping("template/preview")
    public BaseResult<CoWrTemplatePreviewRespVo> preview(@RequestBody CoWrTemplatePreviewReqVo reqVo) {
        return coWrTemplateService.preview(reqVo);
    }

    /**
     * 模板适用人员预览
     *
     * @param reqVo 查询参数
     * @return 命中人员列表
     */
    @ApiOperation("工作报告中心-模板适用人员预览")
    @PostMapping("template/members")
    public BaseResult<List<CoWrRuleMemberRespVo>> members(@RequestBody CoWrTemplateIdReqVo reqVo) {
        return coWrTemplateService.members(reqVo);
    }
}
