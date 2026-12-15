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
 * 通知公告发文类型枚举
 *
 * @author sunxk
 * @since 2026-08-26
 */
@Getter
@AllArgsConstructor
public enum AnnouncementNoticeTypeEnum {

    SYSTEM(1, "制度规定", "AnnouncementNoticeTypeEnum.SYSTEM"),
    HOMEWORK_SPEC(2, "作业规范", "AnnouncementNoticeTypeEnum.HOMEWORK_SPEC"),
    PROMOTION(3, "晋升降级", "AnnouncementNoticeTypeEnum.PROMOTION"),
    ELECTION(4, "竞选评级", "AnnouncementNoticeTypeEnum.ELECTION");

    private static final Map<Integer, AnnouncementNoticeTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AnnouncementNoticeTypeEnum::getValue, Function.identity()));

    /**
     * 发文类型值
     */
    private final Integer value;

    /**
     * 发文类型名称
     */
    private final String label;

    /**
     * 国际化 key
     */
    private final String i18nKey;

    /**
     * 根据值获取枚举
     *
     * @param value 发文类型值
     * @return 枚举，未匹配返回 null
     */
    public static AnnouncementNoticeTypeEnum getByValue(Integer value) {
        return KEY_MAP.get(value);
    }

    /**
     * 根据值获取名称
     *
     * @param value 发文类型值
     * @return 名称，未匹配返回 null
     */
    public static String getLabelByValue(Integer value) {
        AnnouncementNoticeTypeEnum en = KEY_MAP.get(value);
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
