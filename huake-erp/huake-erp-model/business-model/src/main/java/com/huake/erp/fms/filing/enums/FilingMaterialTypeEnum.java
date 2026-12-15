package com.huake.erp.fms.filing.enums;

import lombok.Getter;

/**
 * 退税备案库资料类型（8 类）。
 */
@Getter
public enum FilingMaterialTypeEnum {

    /**
     * 销售合同，来源：报关单关联的销售订单的合同附件。
     */
    SALES_CONTRACT(1, "销售合同"),

    /**
     * 采购合同，来源：报关单关联销售订单对应采购订单的合同附件。
     */
    PURCHASE_CONTRACT(2, "采购合同"),

    /**
     * 进项发票，来源：报关单关联销售订单对应采购订单关联的进项发票存根原件。
     */
    VAT_INVOICE(3, "进项发票"),

    /**
     * 报关单证，来源：货物报关单该票的单证原件。
     */
    CUSTOMS_ORIGINAL(4, "报关单证"),

    /**
     * 收汇凭证，来源：报关单关联销售订单关联的收款认领单水单附件。
     */
    RECEIPT_VOUCHER(5, "收汇凭证"),

    /**
     * 提运单，系统内无来源节点，支持手动上传。
     */
    TRANSPORT_DOC(6, "提运单"),

    /**
     * 运单，来源：销售出库单关联的物流结算单附件，支持手动上传。
     */
    WAYBILL(7, "运单"),

    /**
     * 退税申报表，来源：报关单关联退税申报单中导入的退税申报表附件。
     */
    REFUND_SUMMARY(8, "退税申报表");

    private final int value;

    private final String desc;

    FilingMaterialTypeEnum(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 是否按订单数三态判定（销售/采购合同：全部订单合同均未上传=未上传、部分=部分上传、全部=全部上传）。
     */
    public boolean isOrderBased() {
        return this == SALES_CONTRACT || this == PURCHASE_CONTRACT;
    }

    /**
     * 按 value 查找枚举，未匹配返回 null。
     */
    public static FilingMaterialTypeEnum getByValue(Integer value) {
        if (value == null) {
            return null;
        }
        for (FilingMaterialTypeEnum e : values()) {
            if (e.value == value) {
                return e;
            }
        }
        return null;
    }
}
