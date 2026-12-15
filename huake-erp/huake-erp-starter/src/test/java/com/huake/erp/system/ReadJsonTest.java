package com.huake.erp.system;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * @author heyangyang
 * @since 2024-12-04
 */
@Slf4j
public class ReadJsonTest {

    @Test
    public void test() {
        String str = "[\n" +
                "  { \"name\": \"中国\", \"code\": \"CHN\", \"number\": \"+86\" },\n" +
                "  { \"name\": \"美国\", \"code\": \"USA\", \"number\": \"+1\" },\n" +
                "  { \"name\": \"英国\", \"code\": \"GBR\", \"number\": \"+44\" },\n" +
                "  { \"name\": \"法国\", \"code\": \"FRA\", \"number\": \"+33\" },\n" +
                "  { \"name\": \"德国\", \"code\": \"DEU\", \"number\": \"+49\" },\n" +
                "  { \"name\": \"俄罗斯\", \"code\": \"RUS\", \"number\": \"+7\" },\n" +
                "  { \"name\": \"加拿大\", \"code\": \"CAN\", \"number\": \"+1\" },\n" +
                "  { \"name\": \"韩国\", \"code\": \"KOR\", \"number\": \"+82\" },\n" +
                "  { \"name\": \"朝鲜\", \"code\": \"PRK\", \"number\": \"+850\" },\n" +
                "  { \"name\": \"台湾省\", \"code\": \"TWN\", \"number\": \"+886\" },\n" +
                "  { \"name\": \"中国香港\", \"code\": \"HKG\", \"number\": \"+852\" },\n" +
                "  { \"name\": \"中国澳门\", \"code\": \"MAC\", \"number\": \"+853\" },\n" +
                "  { \"name\": \"越南\", \"code\": \"VNM\", \"number\": \"+84\" },\n" +
                "  { \"name\": \"日本\", \"code\": \"JPN\", \"number\": \"+81\" },\n" +
                "  { \"name\": \"乌克兰\", \"code\": \"UKR\", \"number\": \"+380\" },\n" +
                "  { \"name\": \"阿富汗\", \"code\": \"AFG\", \"number\": \"+93\" },\n" +
                "  { \"name\": \"白俄罗斯\", \"code\": \"BLR\", \"number\": \"+375\" },\n" +
                "  { \"name\": \"比利时\", \"code\": \"BEL\", \"number\": \"+32\" },\n" +
                "  { \"name\": \"芬兰\", \"code\": \"FIN\", \"number\": \"+358\" },\n" +
                "  { \"name\": \"印度\", \"code\": \"IND\", \"number\": \"+91\" },\n" +
                "  { \"name\": \"瑞典\", \"code\": \"SWE\", \"number\": \"+46\" },\n" +
                "  { \"name\": \"瑞士\", \"code\": \"CHE\", \"number\": \"+41\" },\n" +
                "  { \"name\": \"澳大利亚\", \"code\": \"AUS\", \"number\": \"+61\" },\n" +
                "  { \"name\": \"阿尔巴尼亚\", \"code\": \"ALB\", \"number\": \"+355\" },\n" +
                "  { \"name\": \"阿尔及利亚\", \"code\": \"DZA\", \"number\": \"+213\" },\n" +
                "  { \"name\": \"安道尔共和国\", \"code\": \"AND\", \"number\": \"+376\" },\n" +
                "  { \"name\": \"安哥拉\", \"code\": \"AGO\", \"number\": \"+244\" },\n" +
                "  { \"name\": \"阿根廷\", \"code\": \"ARG\", \"number\": \"+54\" },\n" +
                "  { \"name\": \"亚美尼亚\", \"code\": \"ARM\", \"number\": \"+374\" },\n" +
                "  { \"name\": \"奥地利\", \"code\": \"AUT\", \"number\": \"+43\" },\n" +
                "  { \"name\": \"阿塞拜疆\", \"code\": \"AZE\", \"number\": \"+994\" },\n" +
                "  { \"name\": \"巴哈马\", \"code\": \"BHS\", \"number\": \"+1242\" },\n" +
                "  { \"name\": \"巴林\", \"code\": \"BHR\", \"number\": \"+973\" },\n" +
                "  { \"name\": \"孟加拉国\", \"code\": \"BGD\", \"number\": \"+880\" },\n" +
                "  { \"name\": \"巴巴多斯\", \"code\": \"BRB\", \"number\": \"+1246\" },\n" +
                "  { \"name\": \"伯利兹\", \"code\": \"BLZ\", \"number\": \"+501\" },\n" +
                "  { \"name\": \"贝宁\", \"code\": \"BEN\", \"number\": \"+229\" },\n" +
                "  { \"name\": \"百慕大群岛\", \"code\": \"BMU\", \"number\": \"+1441\" },\n" +
                "  { \"name\": \"巴西\", \"code\": \"BRA\", \"number\": \"+55\" },\n" +
                "  { \"name\": \"文莱\", \"code\": \"BRN\", \"number\": \"+673\" },\n" +
                "  { \"name\": \"保加利亚\", \"code\": \"BGR\", \"number\": \"+359\" },\n" +
                "  { \"name\": \"缅甸\", \"code\": \"MMR\", \"number\": \"+95\" },\n" +
                "  { \"name\": \"布隆迪\", \"code\": \"BDI\", \"number\": \"+257\" },\n" +
                "  { \"name\": \"柬埔寨\", \"code\": \"KHM\", \"number\": \"+855\" },\n" +
                "  { \"name\": \"喀麦隆\", \"code\": \"CMR\", \"number\": \"+237\" },\n" +
                "  { \"name\": \"中非共和国\", \"code\": \"CAF\", \"number\": \"+236\" },\n" +
                "  { \"name\": \"乍得\", \"code\": \"TCD\", \"number\": \"+235\" },\n" +
                "  { \"name\": \"智利\", \"code\": \"CHL\", \"number\": \"+56\" },\n" +
                "  { \"name\": \"哥伦比亚\", \"code\": \"COL\", \"number\": \"+57\" },\n" +
                "  { \"name\": \"刚果\", \"code\": \"COG\", \"number\": \"+242\" },\n" +
                "  { \"name\": \"库克群岛\", \"code\": \"COK\", \"number\": \"+652\" },\n" +
                "  { \"name\": \"哥斯达黎加\", \"code\": \"CRI\", \"number\": \"+506\" },\n" +
                "  { \"name\": \"古巴\", \"code\": \"CUB\", \"number\": \"+53\" },\n" +
                "  { \"name\": \"塞浦路斯\", \"code\": \"CYP\", \"number\": \"+357\" },\n" +
                "  { \"name\": \"捷克\", \"code\": \"CZE\", \"number\": \"+420\" },\n" +
                "  { \"name\": \"丹麦\", \"code\": \"DNK\", \"number\": \"+45\" },\n" +
                "  { \"name\": \"吉布提\", \"code\": \"DJI\", \"number\": \"+253\" },\n" +
                "  { \"name\": \"多米尼加共和国\", \"code\": \"DOM\", \"number\": \"+1890\" },\n" +
                "  { \"name\": \"厄瓜多尔\", \"code\": \"ECU\", \"number\": \"+593\" },\n" +
                "  { \"name\": \"埃及\", \"code\": \"EGY\", \"number\": \"+20\" },\n" +
                "  { \"name\": \"萨尔瓦多\", \"code\": \"SLV\", \"number\": \"+503\" },\n" +
                "  { \"name\": \"爱沙尼亚\", \"code\": \"EST\", \"number\": \"+372\" },\n" +
                "  { \"name\": \"埃塞俄比亚\", \"code\": \"ETH\", \"number\": \"+251\" },\n" +
                "  { \"name\": \"斐济\", \"code\": \"FJI\", \"number\": \"+679\" },\n" +
                "  { \"name\": \"法属圭亚那\", \"code\": \"GUF\", \"number\": \"+594\" },\n" +
                "  { \"name\": \"法属玻利尼西亚\", \"code\": \"PYF\", \"number\": \"+689\" },\n" +
                "  { \"name\": \"加蓬\", \"code\": \"GAB\", \"number\": \"+241\" },\n" +
                "  { \"name\": \"冈比亚\", \"code\": \"GMB\", \"number\": \"+220\" },\n" +
                "  { \"name\": \"格鲁吉亚\", \"code\": \"GEO\", \"number\": \"+995\" },\n" +
                "  { \"name\": \"加纳\", \"code\": \"GHA\", \"number\": \"+233\" },\n" +
                "  { \"name\": \"希腊\", \"code\": \"GRC\", \"number\": \"+30\" },\n" +
                "  { \"name\": \"格林纳达\", \"code\": \"GRD\", \"number\": \"+1809\" },\n" +
                "  { \"name\": \"关岛\", \"code\": \"GUM\", \"number\": \"+1671\" },\n" +
                "  { \"name\": \"危地马拉\", \"code\": \"GTM\", \"number\": \"+502\" },\n" +
                "  { \"name\": \"几内亚\", \"code\": \"GIN\", \"number\": \"+224\" },\n" +
                "  { \"name\": \"圭亚那\", \"code\": \"GUY\", \"number\": \"+592\" },\n" +
                "  { \"name\": \"海地\", \"code\": \"HTI\", \"number\": \"+509\" },\n" +
                "  { \"name\": \"洪都拉斯\", \"code\": \"HND\", \"number\": \"+504\" },\n" +
                "  { \"name\": \"匈牙利\", \"code\": \"HUN\", \"number\": \"+36\" },\n" +
                "  { \"name\": \"冰岛\", \"code\": \"ISL\", \"number\": \"+354\" },\n" +
                "  { \"name\": \"印度尼西亚\", \"code\": \"IDN\", \"number\": \"+62\" },\n" +
                "  { \"name\": \"伊朗\", \"code\": \"IRN\", \"number\": \"+98\" },\n" +
                "  { \"name\": \"伊拉克\", \"code\": \"IRQ\", \"number\": \"+964\" },\n" +
                "  { \"name\": \"爱尔兰\", \"code\": \"IRL\", \"number\": \"+353\" },\n" +
                "  { \"name\": \"以色列\", \"code\": \"ISR\", \"number\": \"+972\" },\n" +
                "  { \"name\": \"意大利\", \"code\": \"ITA\", \"number\": \"+39\" },\n" +
                "  { \"name\": \"牙买加\", \"code\": \"JAM\", \"number\": \"+1876\" },\n" +
                "  { \"name\": \"约旦\", \"code\": \"JOR\", \"number\": \"+962\" },\n" +
                "  { \"name\": \"哈萨克斯坦\", \"code\": \"KAZ\", \"number\": \"+327\" },\n" +
                "  { \"name\": \"肯尼亚\", \"code\": \"KEN\", \"number\": \"+254\" },\n" +
                "  { \"name\": \"科威特\", \"code\": \"KWT\", \"number\": \"+965\" },\n" +
                "  { \"name\": \"吉尔吉斯斯坦\", \"code\": \"KGZ\", \"number\": \"+331\" },\n" +
                "  { \"name\": \"老挝\", \"code\": \"LAO\", \"number\": \"+856\" },\n" +
                "  { \"name\": \"拉脱维亚\", \"code\": \"LVA\", \"number\": \"+371\" },\n" +
                "  { \"name\": \"黎巴嫩\", \"code\": \"LBN\", \"number\": \"+961\" },\n" +
                "  { \"name\": \"利比里亚\", \"code\": \"LBR\", \"number\": \"+231\" },\n" +
                "  { \"name\": \"利比亚\", \"code\": \"LBY\", \"number\": \"+218\" },\n" +
                "  { \"name\": \"列支敦士登\", \"code\": \"LIE\", \"number\": \"+423\" },\n" +
                "  { \"name\": \"立陶宛\", \"code\": \"LTU\", \"number\": \"+370\" },\n" +
                "  { \"name\": \"卢森堡\", \"code\": \"LUX\", \"number\": \"+352\" },\n" +
                "  { \"name\": \"马达加斯加\", \"code\": \"MDG\", \"number\": \"+261\" },\n" +
                "  { \"name\": \"马拉维\", \"code\": \"MWI\", \"number\": \"+265\" },\n" +
                "  { \"name\": \"马来西亚\", \"code\": \"MYS\", \"number\": \"+60\" },\n" +
                "  { \"name\": \"马尔代夫\", \"code\": \"MDV\", \"number\": \"+960\" },\n" +
                "  { \"name\": \"马里\", \"code\": \"MLI\", \"number\": \"+223\" },\n" +
                "  { \"name\": \"马耳他\", \"code\": \"MLT\", \"number\": \"+356\" },\n" +
                "  { \"name\": \"毛里求斯\", \"code\": \"MUS\", \"number\": \"+230\" },\n" +
                "  { \"name\": \"墨西哥\", \"code\": \"MEX\", \"number\": \"+52\" },\n" +
                "  { \"name\": \"摩尔多瓦\", \"code\": \"MDA\", \"number\": \"+373\" },\n" +
                "  { \"name\": \"摩纳哥\", \"code\": \"MCO\", \"number\": \"+377\" },\n" +
                "  { \"name\": \"蒙古\", \"code\": \"MNG\", \"number\": \"+976\" },\n" +
                "  { \"name\": \"摩洛哥\", \"code\": \"MAR\", \"number\": \"+212\" },\n" +
                "  { \"name\": \"莫桑比克\", \"code\": \"MOZ\", \"number\": \"+258\" },\n" +
                "  { \"name\": \"开曼群岛\", \"code\": \"CYM\", \"number\": \"+1345\" },\n" +
                "  { \"name\": \"瑙鲁\", \"code\": \"NRU\", \"number\": \"+674\" },\n" +
                "  { \"name\": \"尼泊尔\", \"code\": \"NPL\", \"number\": \"+977\" },\n" +
                "  { \"name\": \"荷兰\", \"code\": \"NLD\", \"number\": \"+31\" },\n" +
                "  { \"name\": \"新西兰\", \"code\": \"NZL\", \"number\": \"+64\" },\n" +
                "  { \"name\": \"尼日尔\", \"code\": \"NER\", \"number\": \"+977\" },\n" +
                "  { \"name\": \"尼日利亚\", \"code\": \"NGA\", \"number\": \"+234\" },\n" +
                "  { \"name\": \"挪威\", \"code\": \"NOR\", \"number\": \"+47\" },\n" +
                "  { \"name\": \"阿曼\", \"code\": \"OMN\", \"number\": \"+968\" },\n" +
                "  { \"name\": \"巴基斯坦\", \"code\": \"PAK\", \"number\": \"+92\" },\n" +
                "  { \"name\": \"巴拿马\", \"code\": \"PAN\", \"number\": \"+507\" },\n" +
                "  { \"name\": \"巴布亚新几内亚\", \"code\": \"PNG\", \"number\": \"+675\" },\n" +
                "  { \"name\": \"巴拉圭\", \"code\": \"PRY\", \"number\": \"+595\" },\n" +
                "  { \"name\": \"秘鲁\", \"code\": \"PER\", \"number\": \"+51\" },\n" +
                "  { \"name\": \"菲律宾\", \"code\": \"PHL\", \"number\": \"+63\" },\n" +
                "  { \"name\": \"波兰\", \"code\": \"POL\", \"number\": \"+48\" },\n" +
                "  { \"name\": \"葡萄牙\", \"code\": \"PRT\", \"number\": \"+351\" },\n" +
                "  { \"name\": \"波多黎各\", \"code\": \"PRI\", \"number\": \"+1787\" },\n" +
                "  { \"name\": \"卡塔尔\", \"code\": \"QAT\", \"number\": \"+974\" },\n" +
                "  { \"name\": \"圣卢西亚\", \"code\": \"LCA\", \"number\": \"+1758\" },\n" +
                "  { \"name\": \"圣文森特岛\", \"code\": \"VCT\", \"number\": \"+1784\" },\n" +
                "  { \"name\": \"圣马力诺\", \"code\": \"SMR\", \"number\": \"+378\" },\n" +
                "  { \"name\": \"圣多美和普林西比\", \"code\": \"STP\", \"number\": \"+239\" },\n" +
                "  { \"name\": \"沙特阿拉伯\", \"code\": \"SAU\", \"number\": \"+966\" },\n" +
                "  { \"name\": \"塞内加尔\", \"code\": \"SEN\", \"number\": \"+221\" },\n" +
                "  { \"name\": \"塞舌尔\", \"code\": \"SYC\", \"number\": \"+248\" },\n" +
                "  { \"name\": \"塞拉利昂\", \"code\": \"SLE\", \"number\": \"+232\" },\n" +
                "  { \"name\": \"斯洛伐克\", \"code\": \"SVK\", \"number\": \"+421\" },\n" +
                "  { \"name\": \"斯洛文尼亚\", \"code\": \"SVN\", \"number\": \"+386\" },\n" +
                "  { \"name\": \"所罗门群岛\", \"code\": \"SLB\", \"number\": \"+677\" },\n" +
                "  { \"name\": \"南非\", \"code\": \"ZAF\", \"number\": \"+27\" },\n" +
                "  { \"name\": \"西班牙\", \"code\": \"ESP\", \"number\": \"+34\" },\n" +
                "  { \"name\": \"斯里兰卡\", \"code\": \"LKA\", \"number\": \"+94\" },\n" +
                "  { \"name\": \"苏丹\", \"code\": \"SDN\", \"number\": \"+249\" },\n" +
                "  { \"name\": \"叙利亚\", \"code\": \"SYR\", \"number\": \"+963\" },\n" +
                "  { \"name\": \"泰国\", \"code\": \"THA\", \"number\": \"+66\" },\n" +
                "  { \"name\": \"汤加\", \"code\": \"TON\", \"number\": \"+676\" },\n" +
                "  { \"name\": \"土耳其\", \"code\": \"TUR\", \"number\": \"+90\" },\n" +
                "  { \"name\": \"突尼斯\", \"code\": \"TUN\", \"number\": \"+216\" },\n" +
                "  { \"name\": \"阿拉伯联合酋长国\", \"code\": \"ARE\", \"number\": \"+971\" },\n" +
                "  { \"name\": \"乌拉圭\", \"code\": \"URY\", \"number\": \"+598\" },\n" +
                "  { \"name\": \"乌兹别克斯坦\", \"code\": \"UZB\", \"number\": \"+233\" },\n" +
                "  { \"name\": \"委内瑞拉\", \"code\": \"VEN\", \"number\": \"+58\" },\n" +
                "  { \"name\": \"也门\", \"code\": \"YEM\", \"number\": \"+967\" },\n" +
                "  { \"name\": \"赞比亚\", \"code\": \"ZMB\", \"number\": \"+260\" },\n" +
                "  { \"name\": \"津巴布韦\", \"code\": \"ZWE\", \"number\": \"+263\" },\n" +
                "  { \"name\": \"玻利维亚\", \"code\": \"BOL\", \"number\": \"+591\" },\n" +
                "  { \"name\": \"巴勒斯坦\", \"code\": \"PSE\", \"number\": \"+970\" },\n" +
                "  { \"name\": \"罗马尼亚\", \"code\": \"ROU\", \"number\": \"+40\" },\n" +
                "  { \"name\": \"新加坡\", \"code\": \"SGP\", \"number\": \"+65\" }\n" +
                "]";

        JSONArray array = JSON.parseArray(str);

        List<String> jsonCountryList = Lists.newArrayList();

        StringBuilder countrySqlBuilder = new StringBuilder("SELECT * FROM sys_geographical_country where cname in (");
        StringBuilder builderSql = new StringBuilder("SELECT * FROM sys_geographical_country where (");
        for (int i = 0; i < array.size(); i++) {
            JSONObject jsonObject = array.getJSONObject(i);
//            log.info("{}-{}-{}",jsonObject.getString("name"),jsonObject.getString("code"),jsonObject.getString("number"));
            builderSql.append("(cname = '").append(jsonObject.getString("name")).append("'");
            builderSql.append(" and code = '").append(jsonObject.getString("code")).append("')");
            jsonCountryList.add(jsonObject.getString("name"));

            countrySqlBuilder.append("'").append(jsonObject.getString("name")).append("'");
            if (i < array.size() - 1) {
                builderSql.append(" or ");
                countrySqlBuilder.append(",");
            }
        }
        builderSql.append(")");
        countrySqlBuilder.append(")");
        log.info("总数：{}", array.size());
        log.info("sql:{}", builderSql);
        log.info("country sql : {}", countrySqlBuilder);


        ArrayList<String> dbCountryList = Lists.newArrayList("中国", "阿富汗", "安哥拉", "安圭拉", "奥兰群岛", "阿尔巴尼亚", "安道尔", "荷属安地列斯群岛", "阿联酋", "阿根廷", "亚美尼亚", "阿森松岛", "美属萨摩亚", "南极洲", "法属南部领地", "安提瓜和巴布达", "澳大利亚", "奥地利", "阿塞拜疆", "布隆迪", "比利时", "贝宁", "布基纳法索", "孟加拉国", "保加利亚", "巴林", "巴哈马", "波斯尼亚和黑塞哥维那", "白俄罗斯", "伯利兹", "百慕大", "玻利维亚", "巴西", "巴巴多斯", "文莱", "不丹", "布韦岛", "博茨瓦纳", "中非", "加拿大", "科科斯群岛", "瑞士", "智利", "阿鲁巴岛", "科特迪瓦", "喀麦隆", "民主刚果", "刚果", "库克群岛", "哥伦比亚", "科摩罗", "佛得角", "哥斯达黎加", "古巴", "圣诞岛", "开曼群岛", "塞浦路斯", "捷克", "德国", "吉布提", "多米尼克", "丹麦", "多米尼加", "阿尔及利亚", "厄瓜多尔", "埃及", "厄立特里亚", "西班牙", "爱沙尼亚", "埃塞俄比亚", "芬兰", "斐济", "弗兰克群岛", "法国", "法罗群岛", "密克罗尼西亚联邦", "加蓬", "英国", "格鲁吉亚", "格恩西岛", "加纳", "直布罗陀", "几内亚", "瓜德罗普", "冈比亚", "几内亚比绍", "希腊", "格林纳达", "格陵兰", "危地马拉", "法属圭亚那", "关岛", "圭亚那", "赫德和麦克唐纳群岛", "洪都拉斯", "克罗地亚", "海地", "匈牙利", "印度尼西亚", "曼岛", "印度", "英属印度洋领地", "爱尔兰", "伊朗", "伊拉克", "冰岛", "以色列", "意大利", "牙买加", "泽西岛", "约旦", "日本", "哈萨克斯坦", "肯尼亚", "吉尔吉斯斯坦", "柬埔寨", "基里巴斯", "圣其茨-尼维斯", "韩国", "科威特", "老挝", "黎巴嫩", "利比里亚", "利比亚", "圣卢西亚", "列支敦士登", "斯里兰卡", "莱索托", "立陶宛", "卢森堡", "拉脱维亚", "摩洛哥", "摩纳哥", "摩尔多瓦", "马达加斯加", "马尔代夫", "墨西哥", "马绍尔群岛", "马其顿", "马里", "马耳他", "缅甸", "蒙古", "北马里亚纳群岛", "莫桑比克", "毛里塔尼亚", "蒙特塞拉特", "马提尼克", "毛里求斯", "马拉维", "马来西亚", "马约特岛", "纳米比亚", "新喀里多尼亚", "尼日尔", "诺福克", "尼日利亚", "尼加拉瓜", "纽埃", "荷兰", "挪威", "尼泊尔", "瑙鲁", "新西兰", "阿曼", "巴基斯坦", "巴拿马", "皮特凯恩", "秘鲁", "菲律宾", "帕劳", "巴布亚新几内亚", "波兰", "波多黎各", "朝鲜", "葡萄牙", "巴拉圭", "巴勒斯坦", "法属玻利尼西亚", "卡塔尔", "留尼汪", "罗马尼亚", "俄罗斯", "卢旺达", "沙特阿拉伯", "塞尔维亚,黑山", "苏丹", "塞内加尔", "新加坡", "南乔治亚和南桑德威奇群岛", "圣赫勒拿", "斯瓦尔巴和扬马廷", "所罗门群岛", "塞拉利昂", "萨尔瓦多", "圣马力诺", "索马里", "圣皮埃尔和密克隆", "圣多美和普林西比", "苏里南", "斯洛伐克", "斯洛文尼亚", "瑞典", "斯威士兰", "塞舌尔", "叙利亚", "特里斯坦达昆哈", "特克斯和凯克特斯群岛", "乍得", "多哥", "泰国", "塔吉克斯坦", "托克劳", "土库曼斯坦", "东帝汶", "汤加", "特立尼达和多巴哥", "突尼斯", "土耳其", "图瓦卢", "坦桑尼亚", "乌干达", "乌克兰", "美属外岛", "乌拉圭", "美国", "乌兹别克斯坦", "梵蒂冈城国", "圣文森特和格纳丁斯", "委内瑞拉", "维尔京群岛，英属", "维尔京群岛，美属", "越南", "瓦努阿图", "瓦利斯和福图纳", "萨摩亚", "也门", "南非", "赞比亚", "津巴布韦", "南苏丹");
        log.info("数据库存在， 现有数据不存在的：{}", CollectionUtils.subtract(dbCountryList, jsonCountryList));
        log.info("现有数据存在，数据库不存在的：{}", CollectionUtils.subtract(jsonCountryList, dbCountryList));

    }

}
