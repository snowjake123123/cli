package com.huake.erp.system.util;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import com.huake.erp.business.vo.resp.CnInvestingHistoryExchangeRateResp;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

/**
 * @author jiangzc
 * @since 2024-10-18
 */
@Slf4j
public class CnInvestingHistoryRateParser {

    private static final String BASE_URL = "https://api.investing.com/api/financialdata/historical/2050?start-date=2024-10-17&end-date=2024-10-28&time-frame=Daily&add-missing-rows=false";
    private static final int MAX_RETRIES = 10;
    private static final long RETRY_INTERVAL_SECONDS = 10;

    public static CnInvestingHistoryExchangeRateResp parse() {
        try {
            // 重试次数计数器
            int retryCount = 0;

            // 发起HTTP GET请求并获取响应
            //美元：2111 USD/CNY       https://cn.investing.com/currencies/usd-cny-historical-data     ✓
            //欧元：1623 EUR/CNY       https://cn.investing.com/currencies/eur-cny-historical-data     ✓
            //港币：1817 HKD/CNY       https://cn.investing.com/currencies/hkd-cny-historical-data     ✓
            //英镑：1740 GBP/CNY       https://cn.investing.com/currencies/gbp-cny-historical-data     ✓
            //日元: 1893 JPY/CNY       https://cn.investing.com/currencies/jpy-cny-historical-data     ✓

            //澳大利亚元: 1486 AUD/CNY     https://cn.investing.com/currencies/aud-cny-historical-data ✓
            //新西兰元: 1981 NZD/CNY      https://cn.investing.com/currencies/nzd-cny-historical-data  ✓
            //新加坡元: 2030 SGD/CNY      https://cn.investing.com/currencies/sgd-cny-historical-data   ✓
            //瑞士法郎: 1546 CHF/CNY      https://cn.investing.com/currencies/chf-cny-historical-data   ✓
            //加拿大元: 1524 CAD/CNY      https://cn.investing.com/currencies/cad-cny-historical-data   ✓

            //澳门元:       MOP/CNY      ×
            //林吉特: 1955 MYR/CNY      https://cn.investing.com/currencies/myr-cny-historical-data     ✓
            //卢布: 10027 RUB/CNY      https://cn.investing.com/currencies/rub-cny-historical-data    ✓
            //南非兰特: 2235 ZAR/CNY      https://cn.investing.com/currencies/zar-cny-historical-data   ✓
            //韩国元: 1915 KRW/CNY      https://cn.investing.com/currencies/krw-cny-historical-data    ✓

            //阿联酋迪拉姆: 9281 AED/CNY      https://cn.investing.com/currencies/aed-cny-historical-data ✓
            //沙特里亚尔: 10078 SAR/CNY      https://cn.investing.com/currencies/sar-cny-historical-data ✓
            //HUF 匈牙利 福林:  HUF/CNY  ×
            //PLN 波兰兹 罗提: 9980 PLN/CNY      https://cn.investing.com/currencies/pln-cny-historical-data ✓
            //DKK 丹麦克朗: 1583 DKK/CNY      https://cn.investing.com/currencies/dkk-cny-historical-data ✓

            //瑞典克朗: 10133 SEK/CNY      https://cn.investing.com/currencies/sek-cny-historical-data
            //挪威克朗: 9844 NOK/CNY      https://cn.investing.com/currencies/nok-cny-historical-data
            //土耳其里拉: 10249 TRY/CNY      https://cn.investing.com/currencies/try-cny-historical-data
            //MXN 墨西哥比索: 9796 MXN/CNY      https://cn.investing.com/currencies/mxn-cny-historical-data
            //泰国铢: 2050 THB/CNY      https://cn.investing.com/currencies/thb-cny-historical-data

            while (retryCount < MAX_RETRIES) {
                HttpResponse response = HttpRequest.get(BASE_URL)
                        .header("domain-id", "cn")
                        .header("authority", "api.investing.com")
                        .execute(); // 执行请求

                // 检查是否成功响应
                if (response.isOk()) {
                    // 将JSON字符串解析为Java对象
                    String responseContent = response.body();
                    if (CharSequenceUtil.isNotBlank(responseContent)) {
                        CnInvestingHistoryExchangeRateResp responseObject = JSONUtil.toBean(responseContent, CnInvestingHistoryExchangeRateResp.class, false);
                        return responseObject;
                    }
                } else {
                    log.error("Get History rate error on attempt {}.", retryCount + 1);
                }
                // 如果没有成功，增加重试次数并等待10秒后再次尝试
                retryCount++;
                if (retryCount < MAX_RETRIES) {
                    TimeUnit.SECONDS.sleep(RETRY_INTERVAL_SECONDS);
                }
            }
            log.error("Failed to get history rate after {} attempts.", MAX_RETRIES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // 恢复中断状态
            log.error("Thread was interrupted during sleep.", e);
        } catch (Exception e) {
            log.error("An error occurred while parsing exchange rates.", e);
        }
        return null;
    }
}
