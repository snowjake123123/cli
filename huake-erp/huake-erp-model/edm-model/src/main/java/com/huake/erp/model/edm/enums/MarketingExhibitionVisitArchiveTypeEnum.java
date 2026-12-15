package com.huake.erp.model.edm.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 展会拜访记录档案类型。
 *
 * @author sunxk
 */
@Getter
@AllArgsConstructor
public enum MarketingExhibitionVisitArchiveTypeEnum {

    CUSTOMER("CUSTOMER", "客户", "marketing.exhibition.visit.archive.type.customer"),

    SUPPLIER("SUPPLIER", "供应商", "marketing.exhibition.visit.archive.type.supplier"),

    PROVIDER("PROVIDER", "服务商", "marketing.exhibition.visit.archive.type.provider"),

    CARRIER("CARRIER", "承运商", "marketing.exhibition.visit.archive.type.carrier"),

    OTHER("OTHER", "其他", "marketing.exhibition.visit.archive.type.other");

    private final String code;

    private final String desc;

    private final String i18nKey;

    public static boolean contains(String code) {
        return Arrays.stream(values()).anyMatch(item -> CharSequenceUtil.equals(item.getCode(), code));
    }
}
