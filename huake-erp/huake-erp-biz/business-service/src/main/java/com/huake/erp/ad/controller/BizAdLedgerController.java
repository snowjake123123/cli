package com.huake.erp.ad.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.ad.service.BizAdLedgerService;
import com.huake.erp.ad.vo.req.AdLedgerReqVo;
import com.huake.erp.ad.vo.req.AdLedgerUpdateReqVo;
import com.huake.erp.ad.vo.resp.AdBrandCardVo;
import com.huake.erp.ad.vo.resp.AdFunnelOptionVo;
import com.huake.erp.ad.vo.resp.AdLedgerPageVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 广告台账Controller（PRD 4.2）
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@RestController
@Api(tags = "广告台账接口")
@RequestMapping(ApiUrlConstant.AD + "ledger")
public class BizAdLedgerController {

    @Resource
    private BizAdLedgerService ledgerService;

    @ApiOperation("台账执行列表（分页）")
    @PostMapping("/list")
    public BaseResult<Page<AdLedgerPageVo>> list(@RequestBody AdLedgerReqVo reqVo) {
        return ledgerService.listAdLedger(reqVo);
    }

    @ApiOperation("品牌卡片数据（按品牌视图展示）")
    @PostMapping("/brand-cards")
    public BaseResult<List<AdBrandCardVo>> brandCards(@RequestBody AdLedgerReqVo reqVo) {
        return ledgerService.listBrandCards(reqVo);
    }

    @ApiOperation("编辑台账行（实际开始/结束日期、备注，联动资源状态）")
    @PostMapping("/update")
    @SysLog(value = "编辑广告台账行", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@RequestBody @Valid AdLedgerUpdateReqVo reqVo) {
        return ledgerService.updateLedgerRow(reqVo);
    }

    @ApiOperation("动态漏斗选项（品牌/渠道/申请人去重值，按列表同源筛选条件返回实际数据）")
    @GetMapping("/funnel")
    public BaseResult<List<AdFunnelOptionVo>> funnelOptions(AdLedgerReqVo reqVo) {
        return ledgerService.listFunnelOptions(reqVo);
    }
}
