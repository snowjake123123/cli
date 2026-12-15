package com.huake.erp.model.base.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 字段变更日志注解
 * 用于标记需要记录字段变更历史的实体类或方法
 * <p>
 * 使用示例1（放在实体类上）：
 * <pre>
 * @FieldChangeLog(entityName = "InqSaleInquiry")
 * public class InqSaleInquiry extends BaseModel {
 *
 *     @FieldConfig(fieldLabel = "客户名称", fieldLabelI18n = "field.inquiry.customerName")
 *     private String customerName;
 *
 *     @FieldConfig(fieldLabel = "单据状态", fieldType = FieldType.ENUM, enumType = "InquirySheetStatus")
 *     private Integer sheetStatus;
 * }
 * </pre>
 * <p>
 * 使用示例2（放在方法上）：
 * <pre>
 * @FieldChangeLog(entityName = "User", entityIdParamName = "userId")
 * public void updateUser(Long userId, UserDTO dto) {
 *     // 更新逻辑
 * }
 * </pre>
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface FieldChangeLog {

    /**
     * 业务对象名称（如：InqSaleInquiry、User）
     * 必填项
     * <p>
     * 当注解放在实体类上时，可以省略此项，自动使用类名
     * 当注解放在方法上时，必须指定
     *
     * @return 业务对象名称
     */
    String entityName() default "";

    /**
     * 业务主键ID的参数名称，从方法参数中获取
     * 默认为 "id"
     * <p>
     * 仅在注解放在方法上时有效
     * 例如：方法参数为 updateUser(Long userId, UserDTO dto)
     * 如果主键是 userId，则设置 entityIdParamName = "userId"
     *
     * @return 业务主键ID的参数名称
     */
    String entityIdParamName() default "id";

    /**
     * 业务主键ID的SpEL表达式（高级用法）
     * 用于从复杂对象中提取ID
     * <p>
     * 仅在注解放在方法上时有效
     * 例如：方法参数为 updateUser(UserDTO dto)，dto中有id字段
     * 可以设置 entityIdExpression = "#dto.id"
     * <p>
     * 注意：如果设置了此项，entityIdParamName 将被忽略
     *
     * @return SpEL表达式
     */
    String entityIdExpression() default "";

    /**
     * 操作类型（UPDATE-修改/CREATE-新增/DELETE-删除/SUBMIT-提交/APPROVE-审核/CANCEL-作废）
     * 默认为 "UPDATE"
     * <p>
     * 用于标识本次操作的类型，会显示在操作日志的行为标题前面
     * 例如：【张三】修改了单据基本信息、【李四】新增了产品
     *
     * @return 操作类型
     */
    String actionType() default "UPDATE";

    /**
     * 行为标题（操作描述）
     * <p>
     * 用于描述本次操作的具体行为，支持国际化key
     * 例如：
     * - "修改了单据基本信息"
     * - "新增了产品"
     * - "action.inquiry.update.base" （国际化key）
     * <p>
     * 如果留空，系统会根据 actionType 自动生成默认标题
     *
     * @return 行为标题
     */
    String actionTitle() default "";

    /**
     * 主表实体名称
     * <p>
     * 当此注解用于从表实体时，设置此属性以关联到主表
     * 例如：产品信息变更时关联到销售询价单
     * 留空表示当前实体即为主表
     *
     * @return 主表实体名称
     */
    String masterEntityName() default "";

    /**
     * 主表ID的字段名（从表实体中关联到主表的外键字段）
     * <p>
     * 例如：InqSaleInquiryProductSpu 中的 saleInquiryId 字段
     *
     * @return 主表ID字段名
     */
    String masterEntityIdField() default "";

    /**
     * 从表实体的唯一标识字段名
     * <p>
     * 用于在日志中显示"产品名称: xxx"等信息
     * 例如：pdCnName（产品名称）
     *
     * @return 从表标识字段名
     */
    String detailIdentifierField() default "";

    /**
     * 从表实体的唯一标识字段名
     * <p>
     * 用于在日志中显示"产品名称: xxx"等信息
     * 例如：pdCnName（产品名称）
     *
     * @return 从表标识字段名
     */
    String detailIdentifierFieldEnum() default "";
}
