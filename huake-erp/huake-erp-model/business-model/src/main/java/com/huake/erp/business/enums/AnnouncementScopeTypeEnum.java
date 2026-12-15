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
 * 通知公告发布范围枚举
 *
 * @author sunxk
 * @since 2026-08-26
 */
@Getter
@AllArgsConstructor
public enum AnnouncementScopeTypeEnum {

    ALL(1, "全体员工", "AnnouncementScopeTypeEnum.ALL"),
    DEPT(2, "指定部门", "AnnouncementScopeTypeEnum.DEPT"),
    USER(3, "指定人员", "AnnouncementScopeTypeEnum.USER"),
    ROLE(4, "指定角色", "AnnouncementScopeTypeEnum.ROLE");

    private static final Map<Integer, AnnouncementScopeTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AnnouncementScopeTypeEnum::getValue, Function.identity()));

    /**
     * 发布范围值
     */
    private final Integer value;

    /**
     * 发布范围名称
     */
    private final String label;

    /**
     * 国际化 key
     */
    private final String i18nKey;

    /**
     * 根据值获取枚举
     *
     * @param value 发布范围值
     * @return 枚举，未匹配返回 null
     */
    public static AnnouncementScopeTypeEnum getByValue(Integer value) {
        return KEY_MAP.get(value);
    }

    /**
     * 根据值获取名称
     *
     * @param value 发布范围值
     * @return 名称，未匹配返回 null
     */
    public static String getLabelByValue(Integer value) {
        AnnouncementScopeTypeEnum en = KEY_MAP.get(value);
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
