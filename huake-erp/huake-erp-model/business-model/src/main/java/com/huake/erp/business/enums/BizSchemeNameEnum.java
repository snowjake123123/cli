package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 运输方案调整
 *
 * @author heyangyang
 * @since 2023-05-25
 */
@Getter
@AllArgsConstructor
public enum BizSchemeNameEnum {

    /**
     * 客户收货地址
     */
    CUSTOMER_SHIPPING_ADDRESS(0, "客户地址"),
    DOMESTIC_FREIGHT_FORWARDER(1, "国内货代"),
    DOMESTIC_STORAGE(2, "国内仓储"),
    CLIENT_REPRESENTATIVE(3, "客户代理人"),
    /**
     * 物流收货地址
     */
    LOGISTICS_DELIVERY_ADDRESS(4, "物流收货地址"),
    /**
     * 退货地址
     */
    RETURN_ADDRESS(5, "退货地址");

    private final Integer value;

    private final String desc;


    private static final Map<Integer, String> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizSchemeNameEnum::getValue, BizSchemeNameEnum::getDesc));

    private static final Map<String, Integer> VALUE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizSchemeNameEnum::getDesc, BizSchemeNameEnum::getValue));

    /**
     * @param saleType 值
     * @return 名称
     */
    public static String getDescByValue(Integer saleType) {
        return KEY_MAP.getOrDefault(saleType, StringUtils.EMPTY);
    }

    /**
     * @param desc 值
     * @return 名称
     */
    public static Integer getValueByDesc(String desc) {
        return VALUE_MAP.get(desc);
    }

}
