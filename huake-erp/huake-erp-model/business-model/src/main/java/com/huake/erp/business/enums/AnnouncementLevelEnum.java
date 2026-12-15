package com.huake.erp.business.enums;

import com.huake.erp.business.vo.dto.AnnouncementOptionVo;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 通知公告紧急程度枚举
 *
 * @author sunxk
 * @since 2026-08-26
 */
@Getter
@AllArgsConstructor
public enum AnnouncementLevelEnum {

    NORMAL(1, "普通", "AnnouncementLevelEnum.NORMAL"),
    IMPORTANT(2, "重要", "AnnouncementLevelEnum.IMPORTANT"),
    URGENT(3, "紧急", "AnnouncementLevelEnum.URGENT");

    private static final Map<Integer, AnnouncementLevelEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AnnouncementLevelEnum::getValue, Function.identity()));

    /**
     * 紧急程度值
     */
    private final Integer value;

    /**
     * 紧急程度名称
     */
    private final String label;

    /**
     * 国际化 key
     */
    private final String i18nKey;

    /**
     * 根据值获取枚举
     *
     * @param value 紧急程度值
     * @return 枚举，未匹配返回 null
     */
    public static AnnouncementLevelEnum getByValue(Integer value) {
        return KEY_MAP.get(value);
    }

    /**
     * 根据值获取名称
     *
     * @param value 紧急程度值
     * @return 名称，未匹配返回 null
     */
    public static String getLabelByValue(Integer value) {
        AnnouncementLevelEnum en = KEY_MAP.get(value);
        return en == null ? null : en.getLabel();
    }

    /**
     * 获取下拉选项
     *
     * @return 下拉选项列表
     */
    public static List<AnnouncementOptionVo> options() {
        return Arrays.stream(values())
                .map(e -> new AnnouncementOptionVo(e.getValue(), e.getLabel()))
                .collect(Collectors.toList());
    }
}
