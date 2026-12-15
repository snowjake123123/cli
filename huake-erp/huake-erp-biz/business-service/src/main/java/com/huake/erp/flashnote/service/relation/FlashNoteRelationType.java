package com.huake.erp.flashnote.service.relation;

import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * 支持关联 AI 云记的业务（关联业务下拉、列表筛选、关联对象检索共用这一份）。
 *
 * <p>每项对应一个业务菜单：用户有这个菜单权限才能选这类业务；关联对象只列出该菜单数据权限范围内的数据。
 * 新增可关联的业务：在这里加一项，并在 {@link com.huake.erp.flashnote.dao.FlashNoteRelationMapper} 加对应查询。</p>
 *
 * @author kian
 * @since 2026-11-19
 */
@Getter
public enum FlashNoteRelationType {

    /**
     * 客户
     */
    CUSTOMER("客户", "crm:private:all"),
    /**
     * 供货商
     */
    SUPPLIER("供货商", "bp:supplier:list"),
    /**
     * 承运商
     */
    CARRIER("承运商", "bp:carrier:list"),
    /**
     * 服务商
     */
    SERVICE_PROVIDER("服务商", "bp:dealings:list"),
    /**
     * 会议预约
     */
    MEETING("会议预约", "conference:reservation:page"),
    /**
     * 面谈任务
     */
    TALK("面谈任务", "hr:talk:task"),
    /**
     * 售后
     */
    AFTER_SALE("售后", "biz:after_sales:list"),
    /**
     * 展会拜访
     */
    EXHIBITION_VISIT("展会拜访", "marketing:exhibition:visit:page"),
    /**
     * 面试
     */
    INTERVIEW("面试", "hr:recruit:interview");

    /**
     * 显示名称
     */
    private final String label;

    /**
     * 对应业务菜单的权限码：决定能不能选这类业务，以及按哪个菜单取数据权限范围
     */
    private final String menuPermission;

    FlashNoteRelationType(String label, String menuPermission) {
        this.label = label;
        this.menuPermission = menuPermission;
    }

    /**
     * 按编码取类型。
     *
     * @param code 编码
     * @return 类型
     */
    public static Optional<FlashNoteRelationType> of(String code) {
        return Arrays.stream(values()).filter(t -> t.name().equalsIgnoreCase(code)).findFirst();
    }

    /**
     * 显示名称；不认识的编码（历史数据）原样返回，空为「未关联」。
     *
     * @param code 编码
     * @return 名称
     */
    public static String labelOf(String code) {
        if (code == null || code.isEmpty()) {
            return "未关联";
        }
        return of(code).map(FlashNoteRelationType::getLabel).orElse(code);
    }
}
