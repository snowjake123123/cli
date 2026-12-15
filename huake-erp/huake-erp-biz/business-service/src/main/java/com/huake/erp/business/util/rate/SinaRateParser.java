package com.huake.erp.business.util.rate;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.business.entity.BizExchangeRate;
import com.huake.erp.business.enums.CountryCurrencyEnum;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 中国外汇汇率
 *
 * @author xiaokang
 * @since 2024-05-21
 */

@Slf4j
public class SinaRateParser {

    private static final String BASE_URL = "https://vip.stock.finance.sina.com.cn/forex/api/openapi.php/ForexService.getBankForex";

    public static List<BizExchangeRate> parse() {
        List<BizExchangeRate> exchangeRateList = new ArrayList<>();
        try {
            URL url = new URL(BASE_URL);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.connect();

            BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder content = new StringBuilder();
            String inputLine;
            while ((inputLine = in.readLine()) != null) {
                content.append(inputLine);
            }
            in.close();
            connection.disconnect();
            parse(content.toString(), exchangeRateList);
        } catch (Exception e) {
            log.error("china money get rate exception", e);
        }
        return exchangeRateList;
    }

    private static void parse(String jsonString, List<BizExchangeRate> exchangeRateList) {
        try {
            JSONObject json = JSONObject.parseObject(jsonString);
            JSONObject result = JSONObject.parseObject(json.getString("result"));
            JSONObject status = JSONObject.parseObject(result.getString("status"));
            Integer code = status.getInteger("code");
            if (code != 0) {
                return;
            }

            Date date = new Date();
            JSONObject data = JSONObject.parseObject(result.getString("data"));
            JSONObject bank = JSONObject.parseObject(data.getString("bank"));
            for (CountryCurrencyEnum value : CountryCurrencyEnum.values()) {
                String currencyName = value.getCurrencyNameEn();
                JSONArray jsonArray = bank.getJSONArray(currencyName);
                if (jsonArray == null) {
                    log.info(currencyName + " not parsed");
                    continue;
                }
                for (Object o : jsonArray) {
                    JSONObject jsonObject = JSONObject.parseObject(o.toString());
                    if ("boc".equals(jsonObject.getString("bank"))) {
                        // 汇率
                        String bankConversionRate = jsonObject.getString("mid_price");

                        BigDecimal spotBuyingRateNum = jsonObject.getString("xc_buy_price").equals("--") ? BigDecimal.ZERO : jsonObject.getBigDecimal("xc_buy_price");
                        BigDecimal cashBuyingRateNum = jsonObject.getString("xh_buy_price").equals("--") ? BigDecimal.ZERO : jsonObject.getBigDecimal("xh_buy_price");
                        BigDecimal spotSellingRateNum = jsonObject.getString("xc_sell_price").equals("--") ? BigDecimal.ZERO : jsonObject.getBigDecimal("xc_sell_price");
                        BigDecimal cashSellingRateNum = jsonObject.getString("xh_sell_price").equals("--") ? BigDecimal.ZERO : jsonObject.getBigDecimal("xh_sell_price");

                        // 外币名称
                        CountryCurrencyEnum currencyEnum = CountryCurrencyEnum.parseValueByEnName(value.getCurrencyNameEn());
                        BizExchangeRate rate = new BizExchangeRate();
                        rate.setExchangeRate(bankConversionRate);
                        rate.setCurrencyId(Long.valueOf(currencyEnum.getCurrencyId()));
                        rate.setCurrencyNameCn(currencyEnum.getCurrencyNameCn());
                        rate.setCurrencyNameEn(currencyEnum.getCurrencyNameEn());
                        rate.setSpotBuy(spotBuyingRateNum);
                        rate.setCashBuy(cashBuyingRateNum);
                        rate.setSpotSell(spotSellingRateNum);
                        rate.setCashSell(cashSellingRateNum);
                        rate.setUpdateDate(date);
                        log.info(String.valueOf(rate));
                        exchangeRateList.add(rate);
                    }
                }
            }
        } catch (Exception e) {
            log.error("china money parse rate exception", e);
        }
    }

    public static void main(String[] args) {
        parse();
    }
}