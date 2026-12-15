package com.huake.erp.model.system.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 服务订单联动目标类型枚举（订单/商品的 link_target_type）。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Getter
@AllArgsConstructor
public enum SrvLinkTargetTypeEnum {

    /**
     * 版本（link_target_value 为目标 pv_id；本期订单提交时跳过联动，仅记录单据）
     */
    PV(1, "版本"),

    /**
     * 菜单（link_target_value 为授权 menu_id 逗号串；提交时校验不超租户当前版本并追加授权）
     */
    MENU(2, "菜单"),

    /**
     * 资源池（link_target_value 为池编号：1=WhatsApp账号上限 2=组织数上限 3=物流查询余量 4=邮件营销余量 5=用户数量上限）
     */
    QUOTA_POOL(3, "资源池");

    /**
     * 类型值
     */
    private final int value;

    /**
     * 类型中文名
     */
    private final String desc;

    /**
     * 根据值获取枚举。
     *
     * @param value 类型值
     * @return 枚举，未匹配返回 null
     */
    public static SrvLinkTargetTypeEnum fromValue(Integer value) {
        return Arrays.stream(SrvLinkTargetTypeEnum.values())
                .filter(e -> e.getValue() == value)
                .findFirst().orElse(null);
    }

    /**
     * 根据值获取中文名。
     *
     * @param value 类型值
     * @return 中文名，未匹配返回空串
     */
    public static String get(Integer value) {
        SrvLinkTargetTypeEnum en = fromValue(value);
        return en == null ? CharSequenceUtil.EMPTY : en.getDesc();
    }
}
