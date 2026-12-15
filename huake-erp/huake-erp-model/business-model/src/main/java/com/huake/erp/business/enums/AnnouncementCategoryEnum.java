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
 * 通知公告内容分类枚举
 *
 * @author sunxk
 * @since 2026-08-26
 */
@Getter
@AllArgsConstructor
public enum AnnouncementCategoryEnum {

    REGULATION(1, "制度规范类", "AnnouncementCategoryEnum.REGULATION"),
    PUBLICITY(2, "公示通报类", "AnnouncementCategoryEnum.PUBLICITY"),
    AFFAIR(3, "事务通知类", "AnnouncementCategoryEnum.AFFAIR"),
    CULTURE(4, "文化宣导类", "AnnouncementCategoryEnum.CULTURE");

    private static final Map<Integer, AnnouncementCategoryEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AnnouncementCategoryEnum::getValue, Function.identity()));

    /**
     * 内容分类值
     */
    private final Integer value;

    /**
     * 内容分类名称
     */
    private final String label;

    /**
     * 国际化 key
     */
    private final String i18nKey;

    /**
     * 根据值获取枚举
     *
     * @param value 内容分类值
     * @return 枚举，未匹配返回 null
     */
    public static AnnouncementCategoryEnum getByValue(Integer value) {
        return KEY_MAP.get(value);
    }

    /**
     * 根据值获取名称
     *
     * @param value 内容分类值
     * @return 名称，未匹配返回 null
     */
    public static String getLabelByValue(Integer value) {
        AnnouncementCategoryEnum en = KEY_MAP.get(value);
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
