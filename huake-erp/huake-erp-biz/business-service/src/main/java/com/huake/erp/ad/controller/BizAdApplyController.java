package com.huake.erp.ad.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.ad.service.BizAdApplyService;
import com.huake.erp.ad.vo.req.AdApplyReqVo;
import com.huake.erp.ad.vo.req.AdApplySaveReqVo;
import com.huake.erp.ad.vo.resp.AdApplyDetailVo;
import com.huake.erp.ad.vo.resp.AdApplyPageVo;
import com.huake.erp.ad.vo.resp.AdChannelCardVo;
import com.huake.erp.ad.vo.resp.AdFunnelOptionVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 广告申请Controller
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@RestController
@Api(tags = "广告申请接口")
@RequestMapping(ApiUrlConstant.AD + "apply")
public class BizAdApplyController {

    @Resource
    private BizAdApplyService adApplyService;

    @ApiOperation("新增广告申请")
    @PostMapping("/insert")
    @SysLog(value = "新增广告申请", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody AdApplySaveReqVo reqVo) {
        return adApplyService.insertAdApply(reqVo);
    }

    @ApiOperation("更新广告申请")
    @PostMapping("/update")
    @SysLog(value = "更新广告申请", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@RequestBody AdApplySaveReqVo reqVo) {
        return adApplyService.updateAdApply(reqVo);
    }

    @ApiOperation("撤回广告申请审批")
    @PostMapping("/cancel/{applyId}")
    @SysLog(value = "撤回广告申请审批", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable("applyId") Long applyId) {
        return adApplyService.cancelSubmit(applyId);
    }

    @ApiOperation("删除广告申请")
    @PostMapping("/delete/{applyId}")
    @SysLog(value = "删除广告申请", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@PathVariable("applyId") Long applyId) {
        return adApplyService.deleteAdApply(applyId);
    }

    @ApiOperation("生成付款申请单（对接 FMS 付款申请单模块）")
    @PostMapping("/generate-payment")
    @SysLog(value = "生成付款申请单", logType = LogEnumType.INSERT)
    public BaseResult<Object> generatePaymentApply(@RequestBody List<Long> applyIds) {
        return adApplyService.generatePaymentApply(applyIds);
    }

    @ApiOperation("广告申请列表（分页）")
    @PostMapping("/list")
    public BaseResult<Page<AdApplyPageVo>> list(@RequestBody AdApplyReqVo reqVo) {
        return adApplyService.listAdApply(reqVo);
    }

    @ApiOperation("广告申请详情")
    @GetMapping("/get/{applyId}")
    public BaseResult<AdApplyDetailVo> getDetail(@PathVariable("applyId") Long applyId) {
        return adApplyService.getAdApplyDetail(applyId);
    }

    @ApiOperation("渠道概览卡片数据")
    @GetMapping("/channel-cards")
    public BaseResult<List<AdChannelCardVo>> listChannelCards() {
        return adApplyService.listChannelCards();
    }

    @ApiOperation("动态漏斗选项（申请人/部门/服务商去重值）")
    @GetMapping("/funnel")
    public BaseResult<List<AdFunnelOptionVo>> funnelOptions(
            @RequestParam("fieldType") String fieldType,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return adApplyService.listFunnelOptions(fieldType, keyword);
    }
}
