package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.CurrencyConvertReqVo;
import com.huake.erp.system.util.AmountUtil;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 转换币别服务类
 *
 * @author heyangyang
 * @since 2024-03-22
 */

@Service("currencyConvertService")
public class CurrencyConvertService {

    /**
     * 转换币别
     *
     * @param currencyConvertReqVo
     * @return
     */
    public BaseResult<List<String>> convert(CurrencyConvertReqVo currencyConvertReqVo) {
        // 如果原币别和现有币别一致 返回元数据
        if (StringUtils.equals(currencyConvertReqVo.getTargetCurrencyName(), currencyConvertReqVo.getOldCurrencyName())) {
            List<String> result = currencyConvertReqVo.getAmountList().stream()
                    .map(amount -> Objects.isNull(amount) ? "" : AmountUtil.setSevenDecimalPlaces(amount).toString())
                    .collect(Collectors.toList());
            return BaseResult.ofSuccess(result);
        }

        // 数据缺失 不报错返回数据
        if (CollUtil.isEmpty(currencyConvertReqVo.getAmountList())
                || StringUtils.isBlank(currencyConvertReqVo.getOldCurrencyName())
                || StringUtils.isBlank(currencyConvertReqVo.getTargetCurrencyName())) {
            return BaseResult.ofSuccess();
        }

        // 转换数据
        List<String> result = Lists.newArrayList();
        for (BigDecimal amount : currencyConvertReqVo.getAmountList()) {
            // 数据为空 直接返回空字符串
            if (Objects.isNull(amount)) {
                result.add(org.apache.commons.lang3.StringUtils.EMPTY);
                continue;
            }


            // 转换人民币：判空convertPrice，避免后续方法传null
            BigDecimal convertPrice = CurrencyRateConvertUtil.convert(currencyConvertReqVo.getOldCurrencyName(), amount);
            if (Objects.isNull(convertPrice)) {
                result.add("");
                continue;
            }

            // 转换多币别：判空targetPrice，避免工具类传null
            BigDecimal targetPrice = CurrencyRateConvertUtil.convertMultiCurrency(currencyConvertReqVo.getTargetCurrencyName(), convertPrice);
            if (Objects.isNull(targetPrice)) {
                result.add("");
                continue;
            }

            // 双判空后，安全调用工具类
            result.add(AmountUtil.setSevenDecimalPlaces(targetPrice).toString());
        }

        return BaseResult.ofSuccess(result);
    }
}
