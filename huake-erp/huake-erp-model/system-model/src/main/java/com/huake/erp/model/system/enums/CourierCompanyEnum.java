package com.huake.erp.model.system.enums;

import lombok.Getter;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * @author jiangzc
 * @since 2025-05-14
 */
@Getter
public enum CourierCompanyEnum {


    YUANTONG("yuantong", "圆通速递", "【[^】]*】\\s*的\\s*(\\S+?)（(\\d+)）"),
    ZHONGTONG("zhongtong", "中通快递", "业务员【([^,]+),([0-9]{11})】"),
    YUNDA("yunda", "韵达快递", "快递员\\s+([\\u4e00-\\u9fa5]{2,})\\s*[(](\\d{11})[)]"),
    SHENTONG("shentong", "申通快递", "快递员\\(([^/]+)/([0-9]{11})\\)"),
    SHUNFENG("shunfeng", "顺丰速递", "快件交给【([^，]+)，联系电话：([0-9]{11})】"),
    YOUZHENG("youzhengguonei", "邮政快递包裹", ""),
    JT_EXPRESS("jtexpress", "极兔速递", "兔兔快递员：([\\u4e00-\\u9fa5]+)（(\\d{11})）"),
    JD("jd", "京东快递", "快递员：([^，,]+)[，,]联系电话：([0-9]{11})"),
    EMS("ems", "EMS", "快递员【([^，,]+)[，,]电话:([0-9]{11})】"),
    DEBANGKUAIJI("debangkuaidi", "德邦快递", ""),
    YOUZHENGDGSBK("youzhengdgsbk", "邮政电商标快", ""),
    YOUZHENGBK("youzhengbk", "邮政标准快递", ""),
    DANNIAO("danniao", "菜鸟速递", ""),
    USPS("usps", "USPS", ""),
    ZHONGTONGKUAIYUN("zhongtongkuaiyun", "中通快运", "【([^】]+)】[（(](\\d{11})[）)]"),
    DEBANGWULIU("debangwuliu", "德邦物流", "派送中，派件员：([\\u4e00-\\u9fa5]{2,})，电话：(\\d{11})"),
    JINGDONGKUAIYUN("jingdongkuaiyun", "京东快运", ""),
    KUAYUE("kuayue", "跨越速运", "派件员：([\\u4e00-\\u9fa5\\d]+)，电话：(\\d{11})"),
    ANNENGWULIU("annengwuliu", "安能快运", "派件员:([\\u4e00-\\u9fa5]+)(\\d{11})"),
    JINGUANGSUDIKUAIJIAN("jiguangsudikuaijian", "京广速递", ""),
    BAISHI("baishiwuliu", "百世物流", "派件员【([^】]+)】【(\\d{11})】"),


    DHL("dhl", "DHL-中国件", ""),
    DHL_EN("dhlen", "DHL-全球件", ""),
    FEDEX("fedex", "FedEx", ""),
    FEDEX_CN("fedexcn", "Fedex-国际件-中文", ""),
    UPS("ups", "UPS", ""),
    TNT("tnt", "TNT", "");

    private final String code;        // 快递公司英文标识
    private final String prefix;      // 输出时的前缀
    private final String regex;       // 正则表达式
    private final Pattern pattern;    // 编译后的 Pattern 对象


    // 静态初始化块用于填充缓存Map
    private static final Map<String, CourierCompanyEnum> CODE_TO_ENUM_MAP = new HashMap<>();

    static {
        for (CourierCompanyEnum company : values()) {
            CODE_TO_ENUM_MAP.put(company.code.toLowerCase(), company);
        }
    }

    CourierCompanyEnum(String code, String prefix, String regex) {
        this.code = code;
        this.prefix = prefix;
        this.regex = regex;
        this.pattern = Pattern.compile(regex);
    }


    /**
     * 通过快递公司 code 获取对应的正则表达式
     *
     * @param code 快递公司标识，如 "shentong"
     * @return 正则表达式字符串，如果未找到返回 null
     */
    public static CourierCompanyEnum getRegexByCode(String code) {
        CourierCompanyEnum company = CODE_TO_ENUM_MAP.get(code.toLowerCase());
        return company == null ? null : company;
    }

}
