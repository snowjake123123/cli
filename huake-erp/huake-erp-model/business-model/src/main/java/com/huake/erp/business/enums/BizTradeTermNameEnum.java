package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 交易信息枚举 0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF
 *
 * @author heyangyang
 * @since 2023-09-13
 */
@Getter
@AllArgsConstructor
public enum BizTradeTermNameEnum {

    /**
     * EXW
     */
    EXW(0, "EXW"),
    /**
     * FCA
     */
    FCA(1, "FCA"),
    /**
     * CPT
     */
    CPT(2, "CPT"),
    /**
     * CIP
     */
    CIP(3, "CIP"),
    /**
     * DAT
     */
    DAT(4, "DAT"),
    /**
     * DAP
     */
    DAP(5, "DAP"),
    /**
     * DDP
     */
    DDP(6, "DDP"),
    /**
     * FAS
     */
    FAS(7, "FAS"),
    /**
     * FOB
     */
    FOB(8, "FOB"),
    /**
     * CFR
     */
    CFR(9, "CFR"),
    /**
     * CIF
     */
    CIF(10, "CIF");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, String> KEY_MAP =
            Arrays.stream(values()).collect(
                    Collectors.toMap(BizTradeTermNameEnum::getValue, BizTradeTermNameEnum::getDesc)
            );
    private static final Map<String, Integer> VALUE_MAP =
            Arrays.stream(values()).collect(
                    Collectors.toMap(BizTradeTermNameEnum::getDesc, BizTradeTermNameEnum::getValue)
            );

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        return KEY_MAP.getOrDefault(value, StringUtils.EMPTY);
    }

    /**
     * @param desc 描述
     * @return 名称
     */
    public static Integer getValueByDesc(String desc) {
        return VALUE_MAP.get(desc);
    }

    /**
     * 判断描述是否存在
     */
    public static boolean exists(String desc) {
        return VALUE_MAP.containsKey(desc);
    }

}
