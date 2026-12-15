//package com.huake.erp.admin.menu;
//
//import cn.hutool.core.util.StrUtil;
//import com.huake.erp.model.business.entity.BizExchangeRate;
//import lombok.extern.slf4j.Slf4j;
//import org.apache.http.HttpResponse;
//import org.apache.http.client.HttpClient;
//import org.apache.http.client.methods.HttpGet;
//import org.apache.http.impl.client.DefaultHttpClient;
//import org.apache.http.util.EntityUtils;
//
//import java.math.BigDecimal;
//import java.util.ArrayList;
//import java.util.Date;
//import java.util.List;
//
//@Slf4j
//public class ExchangeRateTest {
//
//    public static void main(String[] args) {
//
//        String url = "http://www.boc.cn/sourcedb/whpj/index.html";
//
//        try {
//            HttpClient httpClient = new DefaultHttpClient();
//            HttpGet request = new HttpGet(url);
//            HttpResponse response = httpClient.execute(request);
//            int statusCode = response.getStatusLine().getStatusCode();
//            if (statusCode != 200) {
//                return;
//            }
//
//            String sourceCode = EntityUtils.toString(response.getEntity(), "utf-8");
//            if (StrUtil.isEmpty(sourceCode)) {
//                return;
//            }
//
//            int start = sourceCode.indexOf("<table cellpadding=\"0\" align=\"left\" cellspacing=\"0\" width=\"100%\">");
//            if (start != -1) {
//                sourceCode = sourceCode.substring(start);
//                int end = sourceCode.indexOf("</table>");
//                if (end != -1) {
//                    sourceCode = sourceCode.substring(0, end);
//                    int tr = sourceCode.indexOf("<tr>");
//                    String trCode = null;
//                    String currency = null;
//                    int dispOrder = 1;
//                    List<BizExchangeRate> bizExchangeRateList = new ArrayList<>();
//
//                    while (true) {
//                        if (tr == -1) {
//                            if (bizExchangeRateList.size() > 0) {
////                                    exchangeRateSrv.deleteAll();
//                                BizExchangeRate bizExchangeRate_obj = new BizExchangeRate();
//                                bizExchangeRate_obj.setExchangeRate(BigDecimal.ONE);
//                                bizExchangeRate_obj.setCurrencyNameCn("人民币");
//                                bizExchangeRate_obj.setCurrencyNameEn("RMB");
//                                bizExchangeRate_obj.setOrderNum(0);
//                                bizExchangeRate_obj.setUpdateDate(new Date());
//                                bizExchangeRateList.add(bizExchangeRate_obj);
//
//                                for (BizExchangeRate er : bizExchangeRateList) {
//                                    log.error("BizExchangeRate = {}", er);
////                                        exchangeRateSrv.insert(er);
//                                }
//                            }
//                            break;
//                        }
//
//                        BigDecimal exchangeRate = null;
//                        BigDecimal spotBuy = null;
//                        BigDecimal cashBuy = null;
//                        BigDecimal spotSell = null;
//                        BigDecimal cashSell = null;
//                        String value = null;
//                        sourceCode = sourceCode.substring(tr + 4);
//                        tr = sourceCode.indexOf("</tr>");
//                        trCode = sourceCode.substring(0, tr);
//                        int td = trCode.indexOf("<td>");
//
//                        for (int index = 1; td != -1; ++index) {
//                            trCode = trCode.substring(td + 4);
//                            td = trCode.indexOf("</td>");
//                            value = trCode.substring(0, td);
//                            log.info("value = {}", value);
//                            if (index == 1) {
//                                currency = value;
//                            } else if (index == 2 && StrUtil.isNotBlank(value)) {
//                                exchangeRate = BigDecimal.valueOf(Double.parseDouble(value) / 100.0);
//                                spotBuy = BigDecimal.valueOf(Double.parseDouble(value) / 100.0);
//                            } else if (index == 3 && StrUtil.isNotBlank(value)) {
//                                if (exchangeRate == null) {
//                                    exchangeRate = BigDecimal.valueOf(Double.parseDouble(value) / 100.0);
//                                }
//                                cashBuy = BigDecimal.valueOf(Double.parseDouble(value) / 100.0);
//                            } else if (index == 4 && StrUtil.isNotBlank(value)) {
//                                spotSell = BigDecimal.valueOf(Double.parseDouble(value) / 100.0);
//                            } else if (index == 5 && StrUtil.isNotBlank(value)) {
//                                cashSell = BigDecimal.valueOf(Double.parseDouble(value) / 100.0);
//                            }
//                            td = trCode.indexOf("<td>");
//                        }
//
//                        if (StrUtil.isNotBlank(currency)) {
//                            String currencyEn = countryCurrency(currency);
//                            BizExchangeRate rate = new BizExchangeRate();
//                            rate.setExchangeRate(exchangeRate);
//                            rate.setCurrencyNameCn(currency);
//                            rate.setCurrencyNameEn(currencyEn);
//                            rate.setOrderNum(dispOrder + 1);
//                            rate.setUpdateDate(new Date());
//                            rate.setSpotBuy(spotBuy);
//                            rate.setCashBuy(cashBuy);
//                            rate.setSpotSell(spotSell);
//                            rate.setCashSell(cashSell);
//                            bizExchangeRateList.add(rate);
//                        }
//                        tr = sourceCode.indexOf("<tr>");
//                    }
//                }
//            }
//        } catch (Exception e) {
//            log.error("e", e);
//        }
//
//    }
//
//
//    public static String countryCurrency(String cn) {
//        if (cn != null) {
//            if (cn.equals("阿联酋迪拉姆")) {
//                return "AED";
//            }
//
//            if (cn.equals("澳大利亚元")) {
//                return "AUD";
//            }
//
//            if (cn.equals("巴西里亚尔")) {
//                return "BRL";
//            }
//
//            if (cn.equals("加拿大元")) {
//                return "CAD";
//            }
//
//            if (cn.equals("瑞士法郎")) {
//                return "CHF";
//            }
//
//            if (cn.equals("丹麦克朗")) {
//                return "DDK";
//            }
//
//            if (cn.equals("欧元")) {
//                return "EUR";
//            }
//
//            if (cn.equals("英镑")) {
//                return "GBP";
//            }
//
//            if (cn.equals("港币")) {
//                return "HKD";
//            }
//
//            if (cn.equals("印尼卢比")) {
//                return "IDR";
//            }
//
//            if (cn.equals("印度卢比")) {
//                return "INR";
//            }
//
//            if (cn.equals("日元")) {
//                return "JPY";
//            }
//
//            if (cn.equals("韩国元")) {
//                return "KRW";
//            }
//
//            if (cn.equals("澳门元")) {
//                return "MOP";
//            }
//
//            if (cn.equals("林吉特")) {
//                return "MYR";
//            }
//
//            if (cn.equals("挪威克朗")) {
//                return "NOK";
//            }
//
//            if (cn.equals("新西兰元")) {
//                return "NZD";
//            }
//
//            if (cn.equals("菲律宾比索")) {
//                return "PHP";
//            }
//
//            if (cn.equals("卢布")) {
//                return "RUB";
//            }
//
//            if (cn.equals("沙特里亚尔")) {
//                return "SAR";
//            }
//
//            if (cn.equals("瑞典克朗")) {
//                return "SEK";
//            }
//
//            if (cn.equals("新加坡元")) {
//                return "SGD";
//            }
//
//            if (cn.equals("泰国铢")) {
//                return "THB";
//            }
//
//            if (cn.equals("土耳其里拉")) {
//                return "TRY";
//            }
//
//            if (cn.equals("新台币")) {
//                return "TWD";
//            }
//
//            if (cn.equals("美元")) {
//                return "USD";
//            }
//
//            if (cn.equals("南非兰特")) {
//                return "ZAR";
//            }
//        }
//
//        return "";
//    }
//
//}
