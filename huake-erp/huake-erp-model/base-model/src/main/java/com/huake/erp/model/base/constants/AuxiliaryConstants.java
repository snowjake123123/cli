package com.huake.erp.model.base.constants;

/**
 * 辅助资料类型参数常量
 *
 * @author kimi
 * @since 2023-01-04
 **/
public final class AuxiliaryConstants {
    /**
     * 辅助资料-客户来源
     */
    public static final String AUXILIARY_CUSTOMER_SOURCE = "CustomerSource";
    /**
     * 辅助资料-附件类型
     */
    public static final String AUXILIARY_ATTACHMENT_TYPE = "AttachmentType";
    /**
     * 辅助资料-费用项目
     */
    public static final String EXPENSE_ITEM = "ExpenseItem";
    /**
     * 辅助资料-资质类别
     */
    public static final String AUXILIARY_QUALIFICATION_TYPE = "QualificationType";
    /**
     * 客户联系方式-跟进方式
     */
    public static final String CONTACT_TYPE = "ContactType";

    public static final String BUSINESS_TYPE = "BusinessType";
    /**
     * 辅助资料-客户跟进方式
     */
    public static final String CRM_FOLLOW_UP_STATUS = "CrmFollowUpStatus";
    public static final String CONTRACT_TYPE = "contractType";

    /**
     * 辅助资料-广告资源类型（仅广告申请-资源明细使用，含「适用渠道」）
     */
    public static final String AUXILIARY_AD_RESOURCE_TYPE = "AdResourceType";

    /**
     * 适用渠道特殊值：表示「全部启用客户来源」
     */
    public static final String APPLICABLE_CHANNELS_ALL = "all";


    private AuxiliaryConstants() {
    }
}
