package com.huake.erp.business.enums;

import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.annotation.FieldType;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 电商订单日志字段元数据枚举
 *
 * @author 杨海生
 * @since 2026-04-28
 */
@Getter
@AllArgsConstructor
public enum BizEcommerceOrderLogFieldEnum {

    ORDER_CODE(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "orderCode", "单据编号", "field.BizEcommerceOrderBase.orderCode", FieldType.STRING, null),
    ORDER_DATE(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "orderDate", "单据日期", "field.BizEcommerceOrderBase.orderDate", FieldType.DATE, null),
    CUSTOMER_NAME(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "customerName", "客户名称", "field.BizEcommerceOrderBase.customerName", FieldType.STRING, null),
    CUSTOMER_USER(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "customerUser", "联系人", "field.BizEcommerceOrderBase.customerUser", FieldType.STRING, null),
    CUSTOMER_NUMBER(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "customerNumber", "联系电话", "field.BizEcommerceOrderBase.customerNumber", FieldType.STRING, null),
    VALIDITY_PERIOD(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "validityPeriod", "订单有效期", "field.BizEcommerceOrderBase.validityPeriod", FieldType.DATE, null),
    DELIVERY_DATE_TYPE(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "deliveryDateType", "交货日期类型", "field.BizEcommerceOrderBase.deliveryDateType",
            FieldType.ENUM, "DeliveryDateType"),
    DELIVERY_DATE(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "deliveryDate", "交货日期", "field.BizEcommerceOrderBase.deliveryDate", FieldType.DATE, null),
    DAY(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "day", "交货天数", "field.BizEcommerceOrderBase.day", FieldType.NUMBER, null),
    CURRENCY_NAME(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "currencyName", "币别", "field.BizEcommerceOrderBase.currencyName", FieldType.STRING, null),
    SHIPPING_TYPE_NAME(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "shippingTypeName", "运输方式", "field.BizEcommerceOrderBase.shippingTypeName", FieldType.STRING, null),
    PREPARED_NAME(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "preparedName", "制单人", "field.BizEcommerceOrderBase.preparedName", FieldType.STRING, null),
    COOPERATION_NAME(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "cooperationName", "协作人", "field.BizEcommerceOrderBase.cooperationName", FieldType.STRING, null),
    REMARK(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "remark", "订单备注", "field.BizEcommerceOrderBase.remark", FieldType.STRING, null),
    ADDRESS_LABEL(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "addressLabel", "地址标签", "field.BizEcommerceOrderBase.addressLabel", FieldType.STRING, null),
    COUNTRY_NAME(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "countryName", "国家", "field.BizEcommerceOrderBase.countryName", FieldType.STRING, null),
    PROVINCE_NAME(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "provinceName", "省/州", "field.BizEcommerceOrderBase.provinceName", FieldType.STRING, null),
    CITY_NAME(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "cityName", "城市", "field.BizEcommerceOrderBase.cityName", FieldType.STRING, null),
    DETAIL_ADDRESS(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "detailAddress", "详细地址", "field.BizEcommerceOrderBase.detailAddress", FieldType.STRING, null),
    BANK_ACCOUNT_TYPE(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "bankAccountType", "收款账户", "field.BizEcommerceOrderBase.bankAccountType", FieldType.STRING, null),
    ACCOUNT_NAME(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "accountName", "账户名称", "field.BizEcommerceOrderBase.accountName", FieldType.STRING, null),
    BANK_ACCOUNT(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "bankAccount", "银行账户", "field.BizEcommerceOrderBase.bankAccount", FieldType.STRING, null),
    BANK_OF_DEPOSIT(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName(), "bankOfDeposit", "开户行", "field.BizEcommerceOrderBase.bankOfDeposit", FieldType.STRING, null),

    PRODUCT_CODE(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT.getEntityName(), "pdCode", "产品编码", "field.BizEcommerceOrderProduct.pdCode", FieldType.STRING, null),
    PRODUCT_NAME(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT.getEntityName(), "pdCnName", "产品名称", "field.BizEcommerceOrderProduct.pdCnName", FieldType.STRING, null),
    PRODUCT_MODEL(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT.getEntityName(), "pdCnModel", "产品型号", "field.BizEcommerceOrderProduct.pdCnModel", FieldType.STRING, null),
    PRODUCT_COUNT(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT.getEntityName(), "count", "数量", "field.BizEcommerceOrderProduct.count", FieldType.BIG_DECIMAL, null),
    PRODUCT_UNIT_PRICE(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT.getEntityName(), "unitPrice", "单价", "field.BizEcommerceOrderProduct.unitPrice", FieldType.BIG_DECIMAL, null),
    PRODUCT_ORDER_AMOUNT(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT.getEntityName(), "orderAmount", "金额", "field.BizEcommerceOrderProduct.orderAmount",
            FieldType.BIG_DECIMAL, null),
    PRODUCT_TYPE(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT.getEntityName(), "productType", "产品类型", "field.BizEcommerceOrderProduct.productType",
            FieldType.ENUM, "SalesOrderProductTypeEnum"),
    PRODUCT_SPECS(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT.getEntityName(), "specsCnName", "产品规格", "field.BizEcommerceOrderProduct.specsCnName", FieldType.STRING, null),
    PRODUCT_REMARK(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT.getEntityName(), "remark", "备注", "field.BizEcommerceOrderProduct.remark", FieldType.STRING, null),

    SKU_CODE(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT_SKU.getEntityName(), "skuPdCode", "SKU编码", "field.BizEcommerceOrderProductSku.skuPdCode", FieldType.STRING, null),
    SKU_QUANTITY(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT_SKU.getEntityName(), "skuQuantity", "SKU数量", "field.BizEcommerceOrderProductSku.skuQuantity", FieldType.BIG_DECIMAL, null),

    COST_NAME(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_COST.getEntityName(), "costName", "费用名称", "field.BizEcommerceOrderCost.costName", FieldType.STRING, null),
    COST_AMOUNT(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_COST.getEntityName(), "costAmount", "金额", "field.BizEcommerceOrderCost.costAmount", FieldType.BIG_DECIMAL, null),
    COST_REMARKS(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_COST.getEntityName(), "remarks", "备注", "field.BizEcommerceOrderCost.remarks", FieldType.STRING, null);

    /**
     * 日志实体名
     */
    private final String entityName;

    /**
     * 字段key
     */
    private final String fieldKey;

    /**
     * 默认字段名
     */
    private final String fieldLabel;

    /**
     * 字段国际化key
     */
    private final String fieldLabelI18n;

    /**
     * 字段类型
     */
    private final FieldType fieldType;

    /**
     * 枚举类型
     */
    private final String enumType;
}
