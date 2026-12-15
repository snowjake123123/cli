package com.huake.erp.crm.constants;

/**
 * 客户ES的常量类
 *
 * @author lwk
 * @date 2024/07/31
 */
public class CrmEsConstant {

    public static final String[] BLACK_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName", "countryName", "countryNameEn",
            "countryNameEn", "customerStatus", "dealStatus", "traceStatus", "traceStatusName", "orgId", "contactTime", "businessTypeName",
            "customerSourceName", "customerLevel", "customerTypeName", "starLevel", "starLevelName", "createName", "createTime", "createBy",
            "hasSupervise", "hasRed", "remarks", "focusProduct", "reason", "chargeUsers.followedUpReason"};

    public static final String[] CONFLICT_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName", "customerShortName",
            "countryName", "countryNameEn", "customerStatus", "dealStatus", "traceStatus", "traceStatusName", "orgId", "contactTime",
            "businessTypeName", "customerSourceName", "customerLevel", "customerTypeName", "starLevel", "starLevelName", "recycleType",
            "createName", "createTime", "createBy", "hasSupervise", "hasRed", "remarks", "releaseTime", "chargeUsers.followedUpReason",
            "chargeUsers", "depts"};

    public static final String[] INNER_CUSTOMER_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName",
            "countryId", "countryName", "countryNameEn", "customerStatus", "dealStatus", "traceStatus", "traceStatusName", "orgId", "contactTime", "businessTypeName",
            "focusProduct", "customerSourceName", "customerLevel", "customerTypeName", "createName", "createTime", "createBy",
            "hasSupervise", "hasRed", "remarks"};

    public static final String[] MONITOR_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName",
            "customerStatus", "dealStatus", "traceStatus", "traceStatusName", "orgId", "contactTime", "businessTypeName", "customerSourceName",
            "customerLevel", "customerTypeName", "starLevel", "starLevelName", "createName", "createTime", "createBy",
            "hasSupervise", "hasRed", "remarks", "chargeUsers.followedUpReason", "chargeUsers", "depts", "minChargeDate", "maxReleaseDate"};
    public static final String[] OPEN_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName", "customerShortName",
            "countryName", "countryNameEn", "customerStatus", "dealStatus", "traceStatus", "traceStatusName", "orgId", "contactTime", "businessTypeName",
            "customerSourceName", "customerLevel", "customerTypeName", "starLevel", "starLevelName", "countryName", "countryNameEn", "createName", "createTime",
            "createBy", "hasSupervise", "hasRed", "remarks", "focusProduct", "releaseTime", "reason", "chargeUsers"};

    public static final String[] POOL_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName", "countryName", "countryNameEn",
            "countryNameEn", "customerStatus", "dealStatus", "traceStatus", "traceStatusName", "orgId", "contactTime",
            "businessTypeName", "customerSourceName", "customerLevel", "customerTypeName", "starLevel", "starLevelName",
            "createName", "createTime", "createBy", "hasSupervise", "hasRed", "focusProduct", "remarks"};
    public static final String[] PRIVATE_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName", "countryName", "countryNameEn", "countryNameEn",
            "customerStatus", "dealStatus", "traceStatus", "traceStatusName", "orgId", "contactTime", "businessTypeName", "focusProduct",
            "customerSourceName", "customerLevel", "customerTypeName", "starLevel", "starLevelName", "followerId",
            "createName", "createTime", "createBy", "hasSupervise", "hasRed", "remarks"};

    /**
     * 私海团队与公海合并列表所需的 ES 字段。
     */
    public static final String[] PRIVATE_OPEN_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName",
            "customerShortName", "countryId", "countryName", "countryNameEn", "customerStatus", "dealStatus", "traceStatus", "traceStatusName", "orgId", "recycleType",
            "tenantId", "customerSourceType", "customerType", "businessType", "contactTime", "businessTypeName", "customerSourceName", "customerLevel",
            "customerTypeName", "starLevel",
            "starLevelName", "createName", "createTime", "createBy", "updateTime", "hasSupervise", "hasRed", "remarks",
            "focusProduct", "minChargeDate", "releaseTime", "maxReleaseDate", "chargeUsers"};

    public static final String[] RECYCLE_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName", "countryName", "countryNameEn",
            "countryNameEn", "customerStatus", "dealStatus", "traceStatus", "traceStatusName", "orgId", "recycleType", "contactTime",
            "businessTypeName", "customerSourceName", "customerLevel", "customerTypeName", "starLevel", "starLevelName", "deleteDate",
            "createName", "createTime", "createBy"};

    public static final String[] ORDER_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName",
            "countryId", "countryName", "countryNameEn", "cityId", "cityName", "provinceId", "provinceName", "region", "regionName",
            "customerStatus", "dealStatus", "traceStatus", "traceStatusName", "orgId", "contactTime", "businessTypeName", "customerSourceName",
            "customerLevel", "customerTypeName", "starLevel", "starLevelName", "createName", "createTime", "createBy",
            "hasSupervise", "hasRed", "remarks", "chargeUsers"};

    public static final String[] MERGE_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName", "countryName", "countryNameEn",
            "customerSourceName", "customerStatus", "dealStatus", "traceStatus", "traceStatusName", "orgId", "recycleType", "chargeUsers"};

    public static final String[] CHAT_INCLUDE_FIELDS = new String[]{"customerId", "customerCode", "customerName", "countryName", "countryNameEn",
            "countryNameEn", "customerStatus", "dealStatus", "orgId", "depts", "customerShortName", "chargeUsers"};

    public static final String[] EDM_CUSTOMER_INCLUDE_FIELDS = new String[]{"customerId", "customerName", "countryName", "customerStatus", "contacts"};
    /**
     * 客户来源聚合
     */
    public static final String CUSTOMER_SOURCE_NAME = "customerSourceName";
    /**
     * 客户跟进状态
     */
    public static final String CUSTOMER_TRACE_STATUS = "traceStatusName";
    /**
     * 客户业务类型
     */
    public static final String CUSTOMER_BUSINESS_TYPE_NAME = "businessTypeName";
    /**
     * 星级标签
     */
    public static final String CUSTOMER_TAGS = "customerTags";
    /**
     * 星级标签
     */
    public static final String CUSTOMER_TAG_NAME = "customerTagName";
    /**
     * 星级标签
     */
    public static final String CUSTOMER_TAG_FIELD_NAME = "customerTags.customerTagName";

    /**
     * 客户分管人信息
     */
    public static final String CUSTOMER_CHANGER_USER = "chargeUsers";

    /**
     * 客户分管人信息
     */
    public static final String CUSTOMER_CHANGER_USER_NAME = "userId";

    /**
     * 客户分管人信息
     */
    public static final String CUSTOMER_CHANGER_USER_FIELD_NAME = "chargeUsers.userId";

    /**
     * 部门信息
     */
    public static final String CUSTOMER_DEPT = "depts";

    /**
     * 部门信息
     */
    public static final String CUSTOMER_DEPT_NAME = "deptId";
    /**
     * 部门信息
     */
    public static final String CUSTOMER_DEPT_FIELD_NAME = "depts.deptId";

    /**
     * 客户标签
     */
    public static final String FOLLOWER_ID = "followerId";
}
