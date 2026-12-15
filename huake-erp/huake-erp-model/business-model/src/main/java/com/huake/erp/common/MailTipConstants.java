package com.huake.erp.common;


/**
 * 邮件提示文件常量类
 *
 * @author xiaokang
 * @since 2024-10-29
 */
public final class MailTipConstants {

    public static final String EMAIL_ERROR = "MailTipConstants.EMAIL_ERROR";

    public static final String UN_ARCHIVE = "MailTipConstants.UN_ARCHIVE";

    public static final String CUSTOMER_RECYCLE_LOCATION = "MailTipConstants.CUSTOMER_RECYCLE_LOCATION";

//    public static final String SUSPECTED_ARCHIVE = "{},档案名称{},分管人({})";
    public static final String SUSPECTED_ARCHIVE = "MailTipConstants.SUSPECTED_ARCHIVE";

//    public static final String SUSPECTED_ARCHIVE_NO_CHARGE_USER = "{},档案名称{},暂无分管人";
    public static final String SUSPECTED_ARCHIVE_NO_CHARGE_USER = "MailTipConstants.SUSPECTED_ARCHIVE_NO_CHARGE_USER";

//    public static final String SUSPECTED_ARCHIVE_PUBLIC = "{},档案名称{},请及时领取跟进";
    public static final String SUSPECTED_ARCHIVE_PUBLIC = "MailTipConstants.SUSPECTED_ARCHIVE_PUBLIC";

//    public static final String CHARGE_USER_NOT_CONTAIN_SELF = "此{}({})分管人为{},请及时通知分管人跟进处理";
    public static final String CHARGE_USER_NOT_CONTAIN_SELF = "MailTipConstants.CHARGE_USER_NOT_CONTAIN_SELF";

//    public static final String ARCHIVE_IN_RECYCLE = "{}({})在回收站";
    public static final String ARCHIVE_IN_RECYCLE = "MailTipConstants.ARCHIVE_IN_RECYCLE";

//    public static final String ARCHIVE_IN_BLACK = "此客户({})为黑名单客户";
    public static final String ARCHIVE_IN_BLACK = "MailTipConstants.ARCHIVE_IN_BLACK";

//    public static final String ARCHIVE_IN_POOL = "此客户({})为静默客户";
    public static final String ARCHIVE_IN_POOL = "MailTipConstants.ARCHIVE_IN_POOL";

//    public static final String ARCHIVE_IN_PUBLIC = "此客户({})为公海客户,请及时领取跟进";
    public static final String ARCHIVE_IN_PUBLIC = "MailTipConstants.ARCHIVE_IN_PUBLIC";

//    public static final String CHARGE_USER_CONTAIN_SELF = "分管人是本人无需提示,档案编号为{},档案位置{}";
    public static final String CHARGE_USER_CONTAIN_SELF = "MailTipConstants.CHARGE_USER_CONTAIN_SELF";

    /**
     * 供应商回收站
     */
    public static final String SUPPLIER_ARCHIVES_RECYCLE_LOCATION = "MailTipConstants.SUPPLIER_ARCHIVES_RECYCLE_LOCATION";

    /**
     * 承运商回收站
     */
    public static final String CARRIER_ARCHIVES_RECYCLE_LOCATION = "MailTipConstants.CARRIER_ARCHIVES_RECYCLE_LOCATION";

    /**
     * 服务商回收站
     */
    public static final String SERVICE_ARCHIVES_RECYCLE_LOCATION = "MailTipConstants.SERVICE_ARCHIVES_RECYCLE_LOCATION";


    /**
     * 排序组 1客户-私域、2客户-公海、3客户-静默、4客户-黑名单、5客户-回收站、6供应商、7供应商-回收站 8承运商、9承运商-回收站 10服务商、11服务商-回收站
     */
    public static final Integer CUSTOMER_PRIVATE = 1;
    public static final Integer CUSTOMER_PUBLIC = 2;
    public static final Integer CUSTOMER_SILENT = 3;
    public static final Integer CUSTOMER_BLACK = 4;
    public static final Integer CUSTOMER_RECYCLE = 5;

    public static final Integer SUPPLIER = 6;
    public static final Integer SUPPLIER_RECYCLE = 7;

    public static final Integer CARRIER = 8;
    public static final Integer CARRIER_RECYCLE = 9;

    public static final Integer DEALINGS = 10;
    public static final Integer DEALINGS_RECYCLE = 11;

    public static final Integer MAX_SORT = 99;


    private MailTipConstants() {
    }



}
