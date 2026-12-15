package com.huake.erp.model.system.enums;

import cn.hutool.core.text.StrPool;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 编码规则与单据 枚举
 *
 * @author jiangzc
 * @since 2022-12-06
 */

@Getter
@AllArgsConstructor
public enum RuleNumberEnum {

    CUSTOMER_CREAT("CrmCustomerBaseService.insert", 7),
    TEST("CrmAttachmentService.getAttachmentList", 7),
    SYS_ENTERPRISE("SysEnterpriseService.insert", 54),
    SYS_BANK_ACCOUNT("SysBankAccountService.insert", 61),
    SYS_BRAND("SysBrandService.insert", 55),
    SYS_METERING_UNIT("SysMeteringUnitService.insert", 58),
    SYS_ORDER_CLAUSE("SysOrderClauseService.insert", 57),
    SYS_PRODUCT_ATTRIBUTE("SysProductAttributeService.insert", 56),
    DEPT_CREAT("SysDeptService.saveDept", 52),
    /*辅助资料*/
    AUXILIARY_CUSTOMER_SOURCE("SysAuxiliaryService.CustomerSource", 69),
    AUXILIARY_FILE_TYPE("SysAuxiliaryService.FileType", 71),
    AUXILIARY_EXHIBITION_TYPE("SysAuxiliaryService.ExhibitionType", 74),
    AUXILIARY_KEY_MARKETS("SysAuxiliaryService.PrincipalMarket", 75),
    AUXILIARY_ATTACHMENT_TYPE("SysAuxiliaryService.AttachmentType", 78),
    AUXILIARY_QUALIFICATION_TYPE("SysAuxiliaryService.QualificationType", 79)
    /*基础资料*/,
    AUXILIARY_CURRENCY("SysBaseDataService.Currency", 62),
    AUXILIARY_BANK("SysBaseDataService.Bank", 63),
    AUXILIARY_TAX_RATE("SysBaseDataService.TaxRate", 64),
    AUXILIARY_CLEARING_FORM("SysBaseDataService.ClearingForm", 65),
    AUXILIARY_SETTLEMENT_EXCHANGE_FORM("SysBaseDataService.SettlementExchangeForm", 66),
    AUXILIARY_REVENUE_EXPENDITURE_ITEM("SysBaseDataService.IncomeItem", 67),
    AUXILIARY_FINANCE("SysBaseDataService.ClasificacionContable", 68),
    AUXILIARY_COST_ITEM("SysBaseDataService.ExpenseItem", 70),
    AUXILIARY_DOCUMENT_TYPE("SysBaseDataService.IDType", 72),
    AUXILIARY_BUSINESS_TYPE("SysBaseDataService.BusinessType", 73),
    AUXILIARY_SHIPPING_TYPE("SysBaseDataService.ShoppingType", 76),
    AUXILIARY_PORT("SysBaseDataService.Port", 77),
    /**
     * 供货商编码
     */
    SUPPLIER_ARCHIVES("BpSupplierArchivesService.save", 4),
    CARRIER_ARCHIVES("BpCarrierArchivesService.save", 5),
    DEALINGS_ARCHIVES("BpDealingsArchivesService.save", 6),

    /**
     * 产品管理
     */
    PRODUCT_CREAT("PdInfoSpuService.insert", 1);


    private final String methodName;
    private final Integer billId;


    /**
     * 获取对应的单据id
     *
     * @param simpleName 类名 this.getClass().getSimpleName(),
     * @param methodName 方法名 Thread.currentThread().getStackTrace()[1].getMethodName());
     * @return 单据id
     */
    public static Integer getBill(String simpleName, String methodName) {
        StringBuilder append = new StringBuilder(simpleName).append(StrPool.DOT).append(methodName);
        RuleNumberEnum[] values = RuleNumberEnum.values();
        for (RuleNumberEnum ruleNumberEnum : values) {
            if (ruleNumberEnum.methodName.equals(append.toString())) {
                return ruleNumberEnum.billId;
            }
        }
        return null;
    }


    /**
     * 获取对应的单据id
     *
     * @return 单据id
     */
    public static Integer getBill(String classMethod) {
        RuleNumberEnum[] values = RuleNumberEnum.values();
        for (RuleNumberEnum ruleNumberEnum : values) {
            if (ruleNumberEnum.methodName.equals(classMethod)) {
                return ruleNumberEnum.billId;
            }
        }
        return null;
    }

}
