package com.huake.erp.business.enums;


import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 售后类型枚举
 *
 * @author lw
 * @version 1.0
 * @since 2024-12-04
 */
@Getter
@AllArgsConstructor
public enum BizAfterSaleTypeEnum {


    JTH("JTH", "仅退货", false, false, false),

    PUG("PUG", "产品使用指导", false, false, false),
    MIR("MIR", "漏发补货补寄", false, true, false),
    RO("RO", "仅退款不退货", false, false, true),
    PRR("PRR", "部分退货退款", true, false, true),
    SIRE("SIRE", "同款退货换新", true, true, false),
    WFR("WFR", "质保返厂维修", true, true, false),
    FRR("FRR", "全额退货退款", true, false, true),
    PFR("PFR", "有偿返厂维修", true, true, false),
    DIR("DIR", "破损商品补寄", false, true, false),
    DIDR("DIDR", "瑕疵折价留用", false, false, true),
    UEPD("UEPD", "差价升级换货", true, true, false),
    LRR("LRR", "物流拒签退回", true, false, false),
    ACR("ACR", "配件耗材补寄", false, true, false);
    /**
     * 类型编码
     */
    private final String code;
    /**
     * 类型名称
     */
    private final String desc;

    // 核心业务属性（直接写在枚举里，统一维护）
    private final boolean needReturn;    // 是否需要退货
    private final boolean needShipping;  // 是否需要发货
    private final boolean needRefund;    // 是否需要退款

    // ====================== 你原有代码 100% 保留 ======================
    private static final List<String> DESC_ENUM_VALUE_LIST =
            Arrays.stream(BizAfterSaleTypeEnum.values()).map(BizAfterSaleTypeEnum::getDesc).toList();

    private static final Map<String, BizAfterSaleTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(
                    Collectors.toMap(BizAfterSaleTypeEnum::getCode, Function.identity()));

    /**
     * 检查枚举合法性
     */
    public static Boolean checkDesc(String desc) {
        return DESC_ENUM_VALUE_LIST.contains(desc);
    }

    /**
     * 根据code获取desc
     */
    public static String getDescByValue(String value) {
        BizAfterSaleTypeEnum en = KEY_MAP.get(value);
        if (en == null) {
            return null;
        }
        return en.getDesc();
    }

    /**
     * 根据名称获取code
     */
    public static String getValueByDesc(String desc) {
        BizAfterSaleTypeEnum en = Arrays.stream(BizAfterSaleTypeEnum.values())
                .filter(e -> CharSequenceUtil.equals(e.getDesc(), desc))
                .findFirst()
                .orElse(null);
        if (en == null) {
            throw new ServiceException(CommonErrorCode.ENUM_TYPE_NOT_EXIST);
        }
        return en.getCode();
    }

    /**
     * 根据code获取枚举
     */
    public static BizAfterSaleTypeEnum getByCode(String code) {
        return KEY_MAP.get(code);
    }
}
