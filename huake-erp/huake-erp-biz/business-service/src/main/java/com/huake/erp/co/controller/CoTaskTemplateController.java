package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.service.CoTaskTemplateService;
import com.huake.erp.co.vo.req.task.CoTaskTemplatePageReqVo;
import com.huake.erp.co.vo.resp.task.CoTaskManageFunnelRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskTemplatePageRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskTemplateRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskTemplateVo;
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
 * 任务模板 服务类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "template")
@Api(tags = "任务模板")
public class CoTaskTemplateController {

    @Resource
    private CoTaskTemplateService coTaskTemplateService;

    /**
     * 任务模板-获取任务分类数量信息
     *
     * @return 获取任务模板分类数量信息
     */
    @ApiOperation("任务模板-获取任务模板分类数量信息")
    @PostMapping("count")
    public BaseResult<CoTaskTemplateRespVo> templateCount() {
        return coTaskTemplateService.templateCount();
    }

    /**
     * 任务模板-获取任务列表信息
     *
     * @param pageReqVo 请求参数
     * @return 获取任务列表信息
     */
    @ApiOperation("任务模板-获取模板列表信息")
    @PostMapping("page")
    public BaseResult<Page<CoTaskTemplatePageRespVo>> page(@RequestBody CoTaskTemplatePageReqVo pageReqVo) {
        return coTaskTemplateService.page(pageReqVo);
    }

    /**
     * 任务模板-新增模板
     *
     * @param coTaskTemplateVo 模板新增VO
     * @return 是否有错
     */
    @ApiOperation("任务模板-新增模板")
    @PostMapping("/insert")
    @SysLog(value = "任务模板-新增模板", logType = LogEnumType.INSERT)
    public BaseResult<CoTaskTemplateVo> insert(@RequestBody @Validated CoTaskTemplateVo coTaskTemplateVo) {
        return coTaskTemplateService.insert(coTaskTemplateVo);
    }

    /**
     * 任务模板-获取模板详情信息
     *
     * @param templateId 模板id
     * @return 任务模板信息
     */
    @ApiOperation("任务模板-获取模板详情信息")
    @GetMapping("/detail/{templateId}")
    public BaseResult<CoTaskTemplateVo> detail(@PathVariable("templateId") Long templateId) {
        return coTaskTemplateService.detail(templateId);
    }

    /**
     * 任务模板-编辑模板信息
     *
     * @param coTaskTemplateVo 任务模板详情信息
     * @return 是否编辑成功
     */
    @ApiOperation("任务模板-编辑模板信息")
    @PostMapping("/edit")
    @SysLog(value = "任务模板-编辑模板信息", logType = LogEnumType.UPDATE)
    public BaseResult<CoTaskTemplateVo> update(@RequestBody @Validated({UpdateGroup.class}) CoTaskTemplateVo coTaskTemplateVo) {
        return coTaskTemplateService.update(coTaskTemplateVo);
    }

    /**
     * 任务模板-批量删除
     *
     * @param templateIds 模板id集合
     * @return 是否正确
     */
    @ApiOperation("任务模板-批量删除模板信息")
    @PostMapping("/delete")
    @SysLog(value = "任务模板-批量删除模板信息", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> templateIds) {
        return coTaskTemplateService.delete(templateIds);
    }

    /**
     * 获取漏斗数据
     *
     * @param pageReqVo 请求参数
     * @return 漏斗数据
     */
    @ApiOperation("获取参与人和抄送人漏斗数据")
    @PostMapping("/all/funnel")
    public BaseResult<CoTaskManageFunnelRespVo> funnel(@RequestBody CoTaskTemplatePageReqVo pageReqVo) {
        return coTaskTemplateService.funnel(pageReqVo);
    }

    @ApiOperation("任务模板-启用禁用")
    @PostMapping("/enable/{templateId}/{enable}")
    public BaseResult<Object> enableOrDisable(@PathVariable("templateId") Long taskId, @PathVariable("enable") Integer enable) {
        return coTaskTemplateService.enableOrDisable(taskId, enable);
    }

    /**
     * 获取漏斗数据
     *
     * @param pageReqVo 请求参数
     * @return 漏斗数据
     */
    @ApiOperation("获取负责人漏斗数据")
    @PostMapping("/funnel/main")
    public BaseResult<CoTaskManageFunnelRespVo> mainFunnel(@RequestBody CoTaskTemplatePageReqVo pageReqVo) {
        return coTaskTemplateService.mainFunnel(pageReqVo);
    }

    /**
     * 获取标签漏斗数据
     *
     * @param pageReqVo 请求参数
     * @return 漏斗数据
     */
    @ApiOperation("获取标签漏斗数据")
    @PostMapping("/funnel/tag")
    public BaseResult<CoTaskManageFunnelRespVo> tagFunnel(@RequestBody CoTaskTemplatePageReqVo pageReqVo) {
        return coTaskTemplateService.tagFunnel(pageReqVo);
    }
}
