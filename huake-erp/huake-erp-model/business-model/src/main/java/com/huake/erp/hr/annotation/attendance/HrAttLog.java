package com.huake.erp.hr.annotation.attendance;

import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 考勤设置操作日志注解。
 *
 * <p>标注于配置保存类方法，方法需返回 BaseResult 且成功时才记录。
 * 切面反射调用 beanClass.method(id) 取旧快照，再取新快照，通过
 * SysEditRecordService.buildEditRecordList 生成字段级 diff。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface HrAttLog {

    /**
     * 模块：基础设置/考勤组/班次设置/假期设置/加班规则/节假日/防作弊
     */
    HrAttLogModuleEnum module();

    /**
     * 动作：新增/修改/删除/启用/停用/解绑
     */
    HrAttLogActionEnum action();

    /**
     * 对象类型特殊于模块时显式指定，0表示沿用模块编码。
     */
    int targetType() default 0;

    /**
     * 查询旧对象的 Bean（新增时可传自身，取不到旧值即按新增处理）
     */
    Class<?> beanClass() default Object.class;

    /**
     * 查询旧对象的方法名
     */
    String method() default "getById";

    /**
     * 请求内稳定对象ID字段，组内GPS/Wi-Fi保存使用groupId。
     */
    String idField() default "id";

    /**
     * 组织级单例配置使用无参查询，在请求没有配置ID时也能取得旧快照。
     */
    boolean orgScoped() default false;

    /**
     * 实体中对象名称的字段名（摘要取修改前名称，避免改名断链）
     */
    String nameField() default "name";

    /**
     * 请求对象中生效方式字段名（切面反射读取，1立即 2次日），不需要时传空串
     */
    String effectiveModeField() default "effectiveType";

    /**
     * 固定摘要覆盖（如「修改全局防作弊设置」「系统生成 2026 年法定节假日」）；
     * 非空时直接作为操作摘要，不再按「动作＋模块＋对象名称」拼接
     */
    String summary() default "";
}
