package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.HrTalkRuleService;
import com.huake.erp.hr.vo.req.HrTalkEnableReqVo;
import com.huake.erp.hr.vo.req.HrTalkRetentionSaveReqVo;
import com.huake.erp.hr.vo.req.HrTalkRulePageReqVo;
import com.huake.erp.hr.vo.req.HrTalkRuleUpsertVo;
import com.huake.erp.hr.vo.resp.HrTalkRetentionRespVo;
import com.huake.erp.hr.vo.resp.HrTalkRuleListRespVo;
import com.huake.erp.hr.vo.resp.HrTalkRulePageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 面谈自动生成规则 控制器（GGXM-2771 重构 4b/4g：行内启停 + 留存配置）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "talk/rule")
@Api(tags = "面谈自动生成规则接口")
public class HrTalkRuleController {

    @Resource
    private HrTalkRuleService hrTalkRuleService;

    /**
     * 查询启用规则下拉列表
     *
     * @return 统一返回包装
     */
    @PostMapping("list")
    @ApiOperation("查询启用规则下拉列表")
    public BaseResult<List<HrTalkRuleListRespVo>> list() {
        return BaseResult.ofSuccess(hrTalkRuleService.listEnabled());
    }

    /**
     * 分页查询面谈规则
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("page")
    @ApiOperation("分页查询面谈规则")
    public BaseResult<Page<HrTalkRulePageRespVo>> page(@RequestBody HrTalkRulePageReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkRuleService.page(reqVo));
    }

    /**
     * 新增面谈规则
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("insert")
    @SysLog(value = "新增面谈规则", logType = LogEnumType.INSERT)
    @ApiOperation("新增面谈规则")
    public BaseResult<Integer> insert(@Valid @RequestBody HrTalkRuleUpsertVo reqVo) {
        return BaseResult.ofSuccess(hrTalkRuleService.insert(reqVo));
    }

    /**
     * 修改面谈规则
     *
     * @param reqVo 请求条件
     * @return 统一返回包装
     */
    @PostMapping("update")
    @SysLog(value = "修改面谈规则", logType = LogEnumType.UPDATE)
    @ApiOperation("修改面谈规则")
    public BaseResult<Integer> update(@Valid @RequestBody HrTalkRuleUpsertVo reqVo) {
        return BaseResult.ofSuccess(hrTalkRuleService.update(reqVo));
    }

    /**
     * 删除面谈规则
     *
     * @param ids 规则id集合
     * @return 统一返回包装
     */
    @PostMapping("delete")
    @SysLog(value = "删除面谈规则", logType = LogEnumType.DEL)
    @ApiOperation("批量删除面谈规则")
    public BaseResult<Integer> delete(@RequestBody List<Long> ids) {
        return BaseResult.ofSuccess(hrTalkRuleService.delete(ids));
    }

    /**
     * 规则行内启停（停用即时生效不再生成，已生成任务保留）
     *
     * @param reqVo 启停请求
     * @return 统一返回包装
     */
    @PostMapping("enable")
    @SysLog(value = "面谈规则启停", logType = LogEnumType.UPDATE)
    @ApiOperation("面谈规则行内启停")
    public BaseResult<Integer> enable(@Valid @RequestBody HrTalkEnableReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkRuleService.enable(reqVo));
    }

    /**
     * 查询面谈记录保留年限（全局设置，无配置默认 3 年）
     *
     * @return 统一返回包装
     */
    @PostMapping("retention/detail")
    @ApiOperation("查询面谈记录保留年限")
    public BaseResult<HrTalkRetentionRespVo> retentionDetail() {
        return BaseResult.ofSuccess(hrTalkRuleService.retentionDetail());
    }

    /**
     * 保存面谈记录保留年限（仅 1/2/3/4/5 年；服务端校验面谈配置按钮权限）
     *
     * @param reqVo 保存请求
     * @return 统一返回包装
     */
    @PostMapping("retention/save")
    @SysLog(value = "保存面谈记录保留年限", logType = LogEnumType.UPDATE)
    @ApiOperation("保存面谈记录保留年限")
    public BaseResult<Integer> retentionSave(@Valid @RequestBody HrTalkRetentionSaveReqVo reqVo) {
        return BaseResult.ofSuccess(hrTalkRuleService.retentionSave(reqVo));
    }
}
