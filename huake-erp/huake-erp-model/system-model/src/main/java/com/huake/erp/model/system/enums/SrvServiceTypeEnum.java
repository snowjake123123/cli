package com.huake.erp.model.system.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 服务订单服务类型枚举。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Getter
@AllArgsConstructor
public enum SrvServiceTypeEnum {

    /**
     * 版本套餐（本期订单仅记录单据，不联动切换版本）
     */
    PACKAGE(1, "版本套餐"),

    /**
     * 功能模块（提交时按商品配置授权租户菜单）
     */
    MODULE(2, "功能模块"),

    /**
     * 资源增购（提交时按池编号调整账号上限/组织上限/余量）
     */
    RESOURCE(3, "资源增购");

    /**
     * 类型值，对应 sys_service_order.service_type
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
    public static SrvServiceTypeEnum fromValue(Integer value) {
        return Arrays.stream(SrvServiceTypeEnum.values())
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
        SrvServiceTypeEnum en = fromValue(value);
        return en == null ? CharSequenceUtil.EMPTY : en.getDesc();
    }
}
