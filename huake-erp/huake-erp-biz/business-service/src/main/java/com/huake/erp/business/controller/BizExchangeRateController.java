package com.huake.erp.business.controller;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizExchangeRate;
import com.huake.erp.business.service.BizExchangeRateService;
import com.huake.erp.business.vo.req.BizExchangeRateReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * (BizExchangeRate)表控制层
 *
 * @author sunxk
 * @since 2023-03-14
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "rate")
@Api(tags = "汇率")
public class BizExchangeRateController {

    @Resource
    private BizExchangeRateService exchangeRateService;

    /**
     * 今日汇率列表查询
     *
     * @return 查询结果
     */
    @GetMapping("list")
    @ApiOperation(value = "今日汇率列表查询")
    public BaseResult<List<BizExchangeRate>> rateList() {
        return BaseResult.ofSuccess(exchangeRateService.getRateList(new BizExchangeRateReqVo(DateUtil.today())));
    }

    /**
     * 汇率历史记录列表查询
     *
     * @param reqVo 查询条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "汇率历史记录列表查询")
    public BaseResult<Page<BizExchangeRate>> ratePage(@RequestBody BizExchangeRateReqVo reqVo) {
        return BaseResult.ofSuccess(exchangeRateService.getPage(reqVo));
    }

    /**
     * 查询币种汇率
     *
     * @param currencyId 币别id
     * @param isRealTime 是否实时
     * @return 查询结果
     */
    @GetMapping("get/{currencyId}")
    @ApiOperation(value = "查询币种汇率")
    public BaseResult<BizExchangeRate> getRateByCurrencyId(
            @PathVariable("currencyId") Long currencyId,
            @RequestParam(value = "isRealTime", defaultValue = "false") Boolean isRealTime) {
        return exchangeRateService.getRateByCurrencyId(currencyId, isRealTime);
    }


    /**
     * 汇率同步
     *
     * @return true or false
     */
    @GetMapping("sync")
    @ApiOperation(value = "汇率同步")
    public BaseResult<Boolean> syncRate() {
        return exchangeRateService.syncRate();
    }

}

