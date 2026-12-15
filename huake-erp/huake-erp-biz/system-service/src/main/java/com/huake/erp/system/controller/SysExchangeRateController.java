package com.huake.erp.system.controller;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysExchangeRate;
import com.huake.erp.model.system.vo.req.SysExchangeRatePageVo;
import com.huake.erp.model.system.vo.resp.SysExchangeRateRespVo;
import com.huake.erp.system.service.OrgBaseCurrencyService;
import com.huake.erp.system.service.SysExchangeRateService;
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
 * @author jiangzc
 * @since 2024-10-16
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "rate")
@Api(tags = "汇率")
public class SysExchangeRateController {
    @Resource
    private SysExchangeRateService exchangeRateService;

    @Resource
    private OrgBaseCurrencyService orgBaseCurrencyService;

    /**
     * 查询今日各币别兑当前组织本位币的汇率，兼容现有 GET 调用。
     *
     * @return 不包含当前本位币的汇率列表
     */
    @GetMapping("list")
    @ApiOperation(value = "今日汇率列表查询")
    public BaseResult<List<SysExchangeRateRespVo>> rateList() {
        return BaseResult.ofSuccess(exchangeRateService.getDisplayRateList(
                new SysExchangeRatePageVo(DateUtil.today()), orgBaseCurrencyService.getCurrentOrgBaseCurrency()));
    }

    /**
     * 按所选日期查询各币别兑当前组织本位币的历史汇率。
     *
     * @param reqVo 查询条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "汇率列表查询")
    public BaseResult<Page<SysExchangeRateRespVo>> ratePage(@RequestBody SysExchangeRatePageVo reqVo) {
        return BaseResult.ofSuccess(exchangeRateService.getDisplayRatePage(
                reqVo, orgBaseCurrencyService.getCurrentOrgBaseCurrency()));
    }


    @GetMapping("sync")
    @ApiOperation(value = "汇率刷新")
    public BaseResult<Boolean> syncRate() {
        return exchangeRateService.syncRealTimeRate();
    }

//    @GetMapping("history/sync")
//    @ApiOperation(value = "历史汇率同步")
//    public BaseResult<Boolean> historySyncRate() {
//        return exchangeRateService.historySyncRate();
//    }

    @GetMapping("get/{currencyId}")
    @ApiOperation(value = "查询币种汇率")
    public BaseResult<SysExchangeRate> getRateByCurrencyId(
            @PathVariable("currencyId") Long currencyId,
            @RequestParam(value = "isRealTime", defaultValue = "false") Boolean isRealTime) {
        return exchangeRateService.getRateByCurrencyId(currencyId, isRealTime);
    }
}
