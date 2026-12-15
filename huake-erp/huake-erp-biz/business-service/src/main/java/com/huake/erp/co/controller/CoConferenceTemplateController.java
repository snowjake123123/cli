package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.service.CoConferenceTemplateService;
import com.huake.erp.co.vo.req.CoConferenceTemplatePageReqVo;
import com.huake.erp.co.vo.resp.CoConferenceManageFunnelRespVo;
import com.huake.erp.co.vo.resp.CoConferenceTemplateCountVo;
import com.huake.erp.co.vo.resp.CoConferenceTemplatePageRespVo;
import com.huake.erp.co.vo.resp.CoConferenceTemplateRespVo;
import com.huake.erp.co.vo.resp.CoConferenceTemplateVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * 会议模板控制层
 *
 * @author jiangzc
 * @since 2025-02-24
 */
@Api(tags = "会议模板控制层")
@RestController
@RequestMapping(ApiUrlConstant.CO + "conference/template")
public class CoConferenceTemplateController {

    @Resource
    private CoConferenceTemplateService coConferenceTemplateService;

    /**
     * 会议模板-获取会议分类数量信息
     *
     * @return 获取会议模板分类数量信息
     */
    @ApiOperation("会议模板-获取会议模板分类数量信息")
    @PostMapping("count")
    public BaseResult<CoConferenceTemplateCountVo> templateCount() {
        return coConferenceTemplateService.templateCount();
    }

    /**
     * 会议模板-获取会议列表信息
     *
     * @param pageReqVo 请求参数
     * @return 获取会议列表信息
     */
    @ApiOperation("会议模板-获取模板列表信息")
    @PostMapping("page")
    public BaseResult<Page<CoConferenceTemplatePageRespVo>> page(@RequestBody CoConferenceTemplatePageReqVo pageReqVo) {
        return coConferenceTemplateService.page(pageReqVo);
    }

    /**
     * 会议模板-新增模板
     *
     * @param coConferenceTemplateVo 模板新增VO
     * @return 是否有错
     */
    @ApiOperation("会议模板-新增模板")
    @PostMapping("/insert")
    @SysLog(value = "会议模板-新增模板", logType = LogEnumType.INSERT)
    public BaseResult<CoConferenceTemplateVo> insert(@RequestBody @Validated CoConferenceTemplateVo coConferenceTemplateVo) {
        return coConferenceTemplateService.insert(coConferenceTemplateVo);
    }

    /**
     * 会议模板-获取模板详情信息
     *
     * @param templateId 模板id
     * @return 会议模板信息
     */
    @ApiOperation("会议模板-获取模板详情信息")
    @GetMapping("/detail/{templateId}")
    public BaseResult<CoConferenceTemplateRespVo> detail(@PathVariable("templateId") Long templateId) {
        return coConferenceTemplateService.detail(templateId);
    }

    /**
     * 会议模板-编辑模板信息
     *
     * @param coConferenceTemplateVo 会议模板详情信息
     * @return 是否编辑成功
     */
    @ApiOperation("会议模板-编辑模板信息")
    @PostMapping("/edit")
    @SysLog(value = "会议模板-编辑模板信息", logType = LogEnumType.UPDATE)
    public BaseResult<CoConferenceTemplateVo> update(@RequestBody @Validated({UpdateGroup.class}) CoConferenceTemplateVo coConferenceTemplateVo) {
        return coConferenceTemplateService.update(coConferenceTemplateVo);
    }

    /**
     * 会议模板-批量删除
     *
     * @param templateIds 模板id集合
     * @return 是否正确
     */
    @ApiOperation("会议模板-批量删除模板信息")
    @PostMapping("/delete")
    @SysLog(value = "会议模板-批量删除模板信息", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> templateIds) {
        return coConferenceTemplateService.delete(templateIds);
    }

    @ApiOperation("会议模板-启用禁用")
    @PostMapping("/enable/{templateId}/{enable}")
    public BaseResult<Object> enableOrDisable(@PathVariable("templateId") Long taskId, @PathVariable("enable") Integer enable) {
        return coConferenceTemplateService.enableOrDisable(taskId, enable);
    }

    /**
     * 获取漏斗数据
     *
     * @param pageReqVo 请求参数
     * @return 漏斗数据
     */
    @ApiOperation("获取漏斗数据")
    @PostMapping("/funnel")
    public BaseResult<CoConferenceManageFunnelRespVo> funnel(@RequestBody CoConferenceTemplatePageReqVo pageReqVo) {
        return coConferenceTemplateService.funnel(pageReqVo);
    }
}
