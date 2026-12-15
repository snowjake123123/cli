package com.huake.erp.business.util.rate;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.business.entity.BizExchangeRate;
import com.huake.erp.business.enums.CountryCurrencyEnum;
import com.huake.erp.model.base.constants.NumberConstants;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 中国银行外汇挂牌价解析器
 *
 * @author xiaokang
 * @since 2024-05-21
 */
@Slf4j
public class BocCurrencyParser {
    private static final String BASE_URL = "https://www.boc.cn/sourcedb/whpj/index.html";

    /**
     * 中行页面币别中文名与 {@link CountryCurrencyEnum} 收录名不一致的别名。
     */
    private static final Map<String, CountryCurrencyEnum> CN_NAME_ALIAS_MAP = Map.of(
            "巴西雷亚尔", CountryCurrencyEnum.BRL
    );

    public static List<BizExchangeRate> parse() {
        List<BizExchangeRate> exchangeRateList = new ArrayList<>();
        try {
            // 目标URL

            // 使用Jsoup连接到网页并获取HTML内容
            Document doc = Jsoup.connect(BASE_URL).get();

            // 选择所有包含外汇牌价信息的表格行
            Elements rows = doc.select("table tr");

            // 跳过表头，从第二行开始处理数据
            for (Element row : rows) {
                // 确保是有效行且非表头
                if (row.siblingIndex() == 0) {
                    continue;
                }
                Elements tds = row.select("td");
                if (tds.size() >= 7 && !tds.get(0).text().isEmpty()) {
                    String currencyName = tds.get(0).text();
                    String spotBuyingRate = tds.size() > 1 ? tds.get(1).text() : "";
                    String cashBuyingRate = tds.size() > 2 ? tds.get(2).text() : "";
                    String spotSellingRate = tds.size() > 3 ? tds.get(3).text() : "";
                    String cashSellingRate = tds.size() > 4 ? tds.get(4).text() : "";
                    String bankConversionRate = tds.size() > 5 ? tds.get(5).text() : "";
                    String publishTime = tds.size() > 6 ? tds.get(6).text() : "";

                    // 转换为数字时需要处理空字符串或特殊字符
                    BigDecimal spotBuyingRateNum = spotBuyingRate.isEmpty() ? BigDecimal.ZERO : new BigDecimal(spotBuyingRate);
                    BigDecimal cashBuyingRateNum = cashBuyingRate.isEmpty() ? BigDecimal.ZERO : new BigDecimal(cashBuyingRate);
                    BigDecimal spotSellingRateNum = spotSellingRate.isEmpty() ? BigDecimal.ZERO : new BigDecimal(spotSellingRate);
                    BigDecimal cashSellingRateNum = cashSellingRate.isEmpty() ? BigDecimal.ZERO : new BigDecimal(cashSellingRate);

                    CountryCurrencyEnum currencyEnum = CountryCurrencyEnum.parseValueByCnName(currencyName);
                    if (currencyEnum == null) {
                        currencyEnum = CN_NAME_ALIAS_MAP.get(currencyName);
                    }
                    if (currencyEnum == null) {
                        // 中行牌价表会逐步扩充币别（如文莱元、哈萨克斯坦坚戈），
                        // 超出系统收录范围的币别跳过不导入，避免整轮同步中断
                        log.info("skip boc currency not in CountryCurrencyEnum: {}", currencyName);
                        continue;
                    }
                    BizExchangeRate rate = new BizExchangeRate();
                    rate.setExchangeRate(new BigDecimal(bankConversionRate).divide(new BigDecimal(NumberConstants.ONE_HUNDRED),
                            NumberConstants.FOUR, RoundingMode.HALF_UP).toString());
                    rate.setCurrencyId(Long.valueOf(currencyEnum.getCurrencyId()));
                    rate.setCurrencyNameCn(currencyEnum.getCurrencyNameCn());
                    rate.setCurrencyNameEn(currencyEnum.getCurrencyNameEn());
                    rate.setUpdateDate(DateUtil.parse(publishTime));
                    rate.setSpotBuy(spotBuyingRateNum);
                    rate.setCashBuy(cashBuyingRateNum);
                    rate.setSpotSell(spotSellingRateNum);
                    rate.setCashSell(cashSellingRateNum);
                    exchangeRateList.add(rate);
                }
            }
        } catch (IOException e) {
            log.error("boc rate date parse exception", e);
        }
        return exchangeRateList;
    }

    public static void main(String[] args) {
        parse();
    }

}