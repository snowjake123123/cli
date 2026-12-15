package com.huake.erp.log.enums;

import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderProduct;
import com.huake.erp.business.entity.BizEcommerceOrderProductSku;
import com.huake.erp.business.entity.inq.InqPurInquiryDutyRelation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;

/**
 * 字段变更日志实体映射枚举
 * 用于配置实体类的元数据信息（表名、主键字段等）
 * <p>
 * 使用示例：
 * <pre>
 * // 在实体类上添加 @FieldChangeLog 注解
 * @FieldChangeLog(entityName = "InqSaleInquiry")
 * public class InqSaleInquiry extends BaseModel {
 *     // ...
 * }
 *
 * // 在枚举中配置映射关系
 * INQ_SALE_INQUIRY("InqSaleInquiry", InqSaleInquiry.class, "inquiryId")
 * </pre>
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Getter
@AllArgsConstructor
public enum FieldChangeLogEntityEnum {

    /**
     * 销售询价单
     */
    INQ_SALE_INQUIRY("InqSaleInquiry", InqSaleInquiry.class, "inquiryId"),

    /**
     * 采购询价单
     */
    INQ_PUR_INQUIRY_SHEET("InqPurInquirySheet", InqPurInquirySheet.class, "inquiryId"),

    /**
     * 销售询价单产品（从表）
     */
    INQ_SALE_INQUIRY_PRODUCT_SPU("InqSaleInquiryProductSpu", InqSaleInquiryProductSpu.class, "inquiryProductId"),

    /**
     * 销售询价单产品数量单位（从表）
     */
    INQ_SALE_INQUIRY_PD_COUNT("InqSaleInquiryPdCount", InqSaleInquiryPdCount.class, "id"),

    /**
     * 采购报价单负责人表
     */
    INQ_PUR_INQUIRY_DUTY_RELATION("InqPurInquiryDutyRelation", InqPurInquiryDutyRelation.class, "id"),

    /**
     * 采购报价信息
     */
    INQ_PUR_INQUIRY_PRODUCT_QUOTATION("InqPurInquiryProductQuotation", InqPurInquiryProductQuotation.class, "id"),

    /**
     * 采购报价推荐产品信息
     */
    INQ_PUR_INQUIRY_PRODUCT_SPU_RECOMMEND("InqPurInquiryProductSpuRecommend", InqPurInquiryProductSpuRecommend.class, "id"),

    /**
     * 电商订单主表
     */
    BIZ_ECOMMERCE_ORDER_BASE("BizEcommerceOrderBase", BizEcommerceOrderBase.class, "orderId"),

    /**
     * 电商订单产品行
     */
    BIZ_ECOMMERCE_ORDER_PRODUCT("BizEcommerceOrderProduct", BizEcommerceOrderProduct.class, "id"),

    /**
     * 电商订单SKU行
     */
    BIZ_ECOMMERCE_ORDER_PRODUCT_SKU("BizEcommerceOrderProductSku", BizEcommerceOrderProductSku.class, "id"),

    /**
     * 电商订单费用行
     */
    BIZ_ECOMMERCE_ORDER_COST("BizEcommerceOrderCost", BizCost.class, "id");

    /**
     * 实体名称（用于日志记录，对应 @FieldChangeLog 注解的 entityName 属性）
     */
    private final String entityName;

    /**
     * 实体类 Class 对象
     */
    private final Class<?> entityClass;

    /**
     * 主键字段名（实体类属性名，驼峰命名）
     * 例如：inquiryId、orderId、id
     */
    private final String primaryKeyFieldName;

    /**
     * 根据实体名称获取枚举
     *
     * @param entityName 实体名称
     * @return 枚举对象，如果找不到则返回 null
     */
    public static FieldChangeLogEntityEnum getByEntityName(String entityName) {
        if (StringUtils.isBlank(entityName)) {
            return null;
        }

        return Arrays.stream(FieldChangeLogEntityEnum.values())
                .filter(item -> item.getEntityName().equals(entityName))
                .findFirst()
                .orElse(null);
    }

    /**
     * 根据实体类 Class 获取枚举
     *
     * @param entityClass 实体类 Class 对象
     * @return 枚举对象，如果找不到则返回 null
     */
    public static FieldChangeLogEntityEnum getByEntityClass(Class<?> entityClass) {
        if (entityClass == null) {
            return null;
        }

        return Arrays.stream(FieldChangeLogEntityEnum.values())
                .filter(item -> item.getEntityClass().equals(entityClass))
                .findFirst()
                .orElse(null);
    }

    /**
     * 获取表名（从 @TableName 注解中读取）
     *
     * @return 表名，如果没有 @TableName 注解则返回 null
     */
    public String getTableName() {
        TableName annotation = entityClass.getAnnotation(TableName.class);
        if (annotation != null) {
            return annotation.value();
        }
        return null;
    }
}
