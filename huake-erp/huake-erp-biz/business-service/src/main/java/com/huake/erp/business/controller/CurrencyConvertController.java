package com.huake.erp.business.controller;

/**
 * 金额转换问题
 *
 * @author heyangyang
 * @since 2024-03-22
 */

import com.huake.erp.business.service.CurrencyConvertService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.CurrencyConvertReqVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping(ApiUrlConstant.BIZ + "currency")
@Api(tags = "多币别金额转换")
public class CurrencyConvertController {

    @Resource
    private CurrencyConvertService currencyConvertService;

    @PostMapping("convert")
    @ApiOperation("币别转换")
    public BaseResult<List<String>> convert(@RequestBody CurrencyConvertReqVo currencyConvertReqVo) {
        return currencyConvertService.convert(currencyConvertReqVo);
    }

}
