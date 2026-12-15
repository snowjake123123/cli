package com.huake.erp.system.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import com.huake.erp.business.vo.resp.BizRealTimeExchangeRateResp;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 实时汇率解析器
 *
 * @author jiangzc
 * @since 2024-10-17
 */

@Slf4j
public class ChinaMoneyRealTimeRateParser {

    private static final String BASE_URL = "https://www.chinamoney.com.cn/r/cms/www/chinamoney/data/fx/rfx-sp-quot.json";

    public static BizRealTimeExchangeRateResp parse() {
        try {
            // 发起HTTP GET请求并获取响应
            String responseContent = HttpUtil.get(BASE_URL);

            // 检查是否成功响应
            if (CharSequenceUtil.isNotBlank(responseContent)) {
                // 将JSON字符串解析为Java对象
                BizRealTimeExchangeRateResp responseObject = JSONUtil.toBean(responseContent, BizRealTimeExchangeRateResp.class, false);
                filterRespones(responseObject);
                return responseObject;
            } else {
                log.error("Request did not work.");
            }
        } catch (Exception e) {
            log.error("ChinaMoneyRealTimeRateParser parse error.", e);
        }
        return null;
    }

    private static void filterRespones(BizRealTimeExchangeRateResp responseObject) {
        List<BizRealTimeExchangeRateResp.Record> records = responseObject.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            for (BizRealTimeExchangeRateResp.Record reteRecord : records) {
                String ccyPair = reteRecord.getCcyPair();
                if (ccyPair.endsWith("/CNY")) {
                    if (ccyPair.contains("100JPY")) {
                        try {
                            BigDecimal jpyRate = new BigDecimal(reteRecord.getBidPrc());
                            reteRecord.setBidPrc(jpyRate.divide(BigDecimal.valueOf(100)).toString());
                        } catch (Exception e) {
                            // log.error("", e);
                            reteRecord.setBidPrc(null);
                        }
                        reteRecord.setCcyPair("JPY");

                    } else {
                        reteRecord.setCcyPair(ccyPair.substring(0, ccyPair.length() - 4));
                    }
                } else if (ccyPair.startsWith("CNY/")) {
                    //部分情况下，获取到的数据可能为"---",表示咱们是
                    try {
                        BigDecimal bidPrc = new BigDecimal(reteRecord.getBidPrc());
                        BigDecimal adjustedBidPrc = BigDecimal.ONE.divide(bidPrc, 6, RoundingMode.HALF_UP);
                        reteRecord.setBidPrc(adjustedBidPrc.toString());
                    } catch (Exception e) {
                        // log.error("", e);
                        reteRecord.setBidPrc(null);
                    }

                    try {
                        BigDecimal askPrc = new BigDecimal(reteRecord.getAskPrc());
                        // 将汇率转换为1/askPrc和1/bidPrc
                        BigDecimal adjustedAskPrc = BigDecimal.ONE.divide(askPrc, 6, RoundingMode.HALF_UP);
                        reteRecord.setAskPrc(adjustedAskPrc.toString());
                    } catch (Exception e) {
                        // log.error("", e);
                        reteRecord.setAskPrc(null);
                    }

                    reteRecord.setCcyPair(ccyPair.substring(4));
                }
            }
        }
    }
}