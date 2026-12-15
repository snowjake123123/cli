package com.huake.erp.business.util.rate;

import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.business.entity.BizExchangeRate;
import com.huake.erp.business.enums.CountryCurrencyEnum;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * 中国外汇汇率
 *
 * @author xiaokang
 * @since 2024-05-21
 */

@Slf4j
public class ChinaMoneyRateParser {

    private static final String BASE_URL = "https://www.chinamoney.com.cn/r/cms/www/chinamoney/data/fx/ccpr.json";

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
            JSONObject data = JSONObject.parseObject(json.getString("data"));

            String publishTime = data.getString("lastDate");
            JSONArray jsonArray = json.getJSONArray("records");
            for (int i = 0; i < jsonArray.size(); i++) {
                JSONObject jsonObject = jsonArray.getJSONObject(i);
                // 汇率
                String bankConversionRate = jsonObject.getString("price");
                // 外币名称
                String currencyName = jsonObject.getString("foreignCName");
                CountryCurrencyEnum currencyEnum = CountryCurrencyEnum.parseValueByEnName(currencyName);
                BizExchangeRate rate = new BizExchangeRate();
                rate.setExchangeRate(bankConversionRate);
                rate.setCurrencyId(Long.valueOf(currencyEnum.getCurrencyId()));
                rate.setCurrencyNameCn(currencyEnum.getCurrencyNameCn());
                rate.setCurrencyNameEn(currencyEnum.getCurrencyNameEn());
                rate.setUpdateDate(DateUtil.parse(publishTime));
                exchangeRateList.add(rate);
            }
        } catch (Exception e) {
            log.error("china money parse rate exception", e);
        }
    }
}