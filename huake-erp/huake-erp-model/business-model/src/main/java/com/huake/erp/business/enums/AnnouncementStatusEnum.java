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
 * 通知公告生命周期状态枚举
 *
 * @author sunxk
 * @since 2026-08-26
 */
@Getter
@AllArgsConstructor
public enum AnnouncementStatusEnum {

    DRAFT(1, "草稿", "AnnouncementStatusEnum.DRAFT"),
    PENDING_AUDIT(2, "审核中", "AnnouncementStatusEnum.PENDING_AUDIT"),
    PENDING_TIMED(4, "待发布", "AnnouncementStatusEnum.PENDING_TIMED"),
    PUBLISHED(3, "已发布", "AnnouncementStatusEnum.PUBLISHED"),
    ARCHIVED(6, "已归档", "AnnouncementStatusEnum.ARCHIVED"),
    DELETED(7, "已删除", "AnnouncementStatusEnum.DELETED");

    private static final Map<Integer, AnnouncementStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AnnouncementStatusEnum::getValue, Function.identity()));

    /**
     * 状态值
     */
    private final Integer value;

    /**
     * 状态名称
     */
    private final String label;

    /**
     * 国际化 key
     */
    private final String i18nKey;

    /**
     * 根据值获取枚举
     *
     * @param value 状态值
     * @return 枚举，未匹配返回 null
     */
    public static AnnouncementStatusEnum getByValue(Integer value) {
        return KEY_MAP.get(value);
    }

    /**
     * 根据值获取名称
     *
     * @param value 状态值
     * @return 名称，未匹配返回 null
     */
    public static String getLabelByValue(Integer value) {
        AnnouncementStatusEnum en = KEY_MAP.get(value);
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
