package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.HrTalkTemplateService;
import com.huake.erp.hr.vo.req.HrTalkEnableReqVo;
import com.huake.erp.hr.vo.req.HrTalkTemplatePageReqVo;
import com.huake.erp.hr.vo.req.HrTalkTemplateUpsertVo;
import com.huake.erp.hr.vo.resp.HrTalkTemplateDetailRespVo;
import com.huake.erp.hr.vo.resp.HrTalkTemplatePageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 面谈模板 控制器（GGXM-2771 重构 4k：提纲 JSON 数组 + 行内启停）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "talk/template")
@Api(tags = "面谈模板接口")
public class HrTalkTemplateController {

    @Resource
    private HrTalkTemplateService hrTalkTemplateService;

    /**
     * 分页查询面谈模板
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("page")
    @ApiOperation("分页查询面谈模板")
    public BaseResult<Page<HrTalkTemplatePageRespVo>> page(@RequestBody HrTalkTemplatePageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTemplateService.page(reqVo));
    }

    /**
     * 分页查询创建人漏斗候选（动态漏斗，打开时按当前普通查询条件取选项）
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("funnelCreator")
    @ApiOperation("查询模板创建人漏斗候选")
    public BaseResult<Page<DownListVo>> funnelCreator(@RequestBody HrTalkTemplatePageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTemplateService.funnelCreator(reqVo));
    }

    /**
     * 查询面谈模板详情
     *
     * @param id 业务id
     * @return 统一返回包装
     */
    @PostMapping("detail/{id}")
    @ApiOperation("查询面谈模板详情")
    public BaseResult<HrTalkTemplateDetailRespVo> detail(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(hrTalkTemplateService.detail(id));
    }

    /**
     * 新增面谈模板
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("insert")
    @SysLog(value = "新增面谈模板", logType = LogEnumType.INSERT)
    @ApiOperation("新增面谈模板")
    public BaseResult<Integer> insert(@Valid @RequestBody HrTalkTemplateUpsertVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTemplateService.insert(reqVo));
    }

    /**
     * 修改面谈模板
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("update")
    @SysLog(value = "修改面谈模板", logType = LogEnumType.UPDATE)
    @ApiOperation("修改面谈模板")
    public BaseResult<Integer> update(@Valid @RequestBody HrTalkTemplateUpsertVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTemplateService.update(reqVo));
    }

    /**
     * 面谈模板删除前置校验（通过后再弹出操作确认框）
     *
     * @param ids 待删除的模板id集合
     * @return 校验通过返回true
     */
    @PostMapping("checkDelete")
    @ApiOperation("面谈模板删除前置校验")
    public BaseResult<Boolean> checkDelete(@RequestBody List<Long> ids) {
        return BaseResult.ofSuccess(hrTalkTemplateService.checkDelete(ids));
    }

    /**
     * 删除面谈模板（被启用规则引用时拦截）
     *
     * @param ids 模板id集合
     * @return 统一返回包装
     */
    @PostMapping("delete")
    @SysLog(value = "删除面谈模板", logType = LogEnumType.DEL)
    @ApiOperation("批量删除面谈模板")
    public BaseResult<Integer> delete(@RequestBody List<Long> ids) {
        return BaseResult.ofSuccess(hrTalkTemplateService.delete(ids));
    }

    /**
     * 面谈模板启停前置校验（通过后再弹出操作确认框）
     *
     * @param reqVo 目标启停状态
     * @return 校验通过返回true
     */
    @PostMapping("checkEnable")
    @ApiOperation("面谈模板启停前置校验")
    public BaseResult<Boolean> checkEnable(@Valid @RequestBody HrTalkEnableReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTemplateService.checkEnable(reqVo));
    }

    /**
     * 模板行内启停（被启用的自动生成规则引用的模板不可禁用，后端拦截）
     *
     * @param reqVo 启停请求
     * @return 统一返回包装
     */
    @PostMapping("enable")
    @SysLog(value = "面谈模板启停", logType = LogEnumType.UPDATE)
    @ApiOperation("面谈模板行内启停")
    public BaseResult<Integer> enable(@Valid @RequestBody HrTalkEnableReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkTemplateService.enable(reqVo));
    }
}
