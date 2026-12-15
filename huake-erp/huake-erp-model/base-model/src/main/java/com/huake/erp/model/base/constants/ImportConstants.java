package com.huake.erp.model.base.constants;

/**
 * @author rex
 * @since 2023-01-13
 */
public final class ImportConstants {
    // 通用导入流程提示
    public static final String DETECTING_MSG = "ImportConstants.DETECTING_MSG";
    public static final String ANALYZING = "ImportConstants.ANALYZING";
    public static final String SUCCESS = "ImportConstants.SUCCESS";
    public static final String IMPORT_DATA_FAILED = "ImportConstants.IMPORT_DATA_FAILED";
    public static final String DATA_VALIDATED_COMPLETE_START_IMPORT = "ImportConstants.DATA_VALIDATED_COMPLETE_START_IMPORT";
    public static final String ANALYSIS_FINISHED_VALID_PENDING_SAVE = "ImportConstants.ANALYSIS_FINISHED_VALID_PENDING_SAVE";
    public static final String IMPORT_COMPLETE_PRODUCT_INFO = "ImportConstants.IMPORT_COMPLETE_PRODUCT_INFO";
    public static final String IMPORT_FAILED_NO_VALID_DATA = "ImportConstants.IMPORT_FAILED_NO_VALID_DATA";
    public static final String IMPORT_CANCELLED = "ImportConstants.IMPORT_CANCELLED";
    public static final String IMPORT_TEMPLATE_ERROR = "ImportConstants.IMPORT_TEMPLATE_ERROR";
    public static final String IMPORT_FAILED_100_PERCENT_ERROR = "ImportConstants.IMPORT_FAILED_100_PERCENT_ERROR";
    public static final String IMPORT_FAILED_NO_DATA = "ImportConstants.IMPORT_FAILED_NO_DATA";
    public static final String IMPORT_DATA_SIZE_EXCEEDED_1000 = "ImportConstants.IMPORT_DATA_SIZE_EXCEEDED_1000";

    // 数据过滤提示
    public static final String FILTER_EMPTY_PRODUCT_CODE_DATA_REMAINING = "ImportConstants.FILTER_EMPTY_PRODUCT_CODE_DATA_REMAINING";
    public static final String FILTER_EMPTY_INVENTORY_NAME_DATA_REMAINING = "ImportConstants.FILTER_EMPTY_INVENTORY_NAME_DATA_REMAINING";
    public static final String FILTER_INVALID_INVENTORY_QUANTITY_DATA_REMAINING = "ImportConstants.FILTER_INVALID_INVENTORY_QUANTITY_DATA_REMAINING";
    public static final String INVENTORY_SUM_ZERO = "ImportConstants.INVENTORY_SUM_ZERO";

    // 供货商相关
    public static final String SUPPLIER_CATEGORY_NOT_EXIST_IMPORTED_UNGROUPED = "ImportConstants.SUPPLIER_CATEGORY_NOT_EXIST_IMPORTED_UNGROUPED";
    public static final String SUPPLIER_CATEGORY_EMPTY_IMPORTED_UNGROUPED = "ImportConstants.SUPPLIER_CATEGORY_EMPTY_IMPORTED_UNGROUPED";
    public static final String SUPPLIER_CHARGE_USER_NOT_EXIST = "ImportConstants.SUPPLIER_CHARGE_USER_NOT_EXIST";
    public static final String SUPPLIER_CHARGE_USER_ALL_NOT_EXIST = "ImportConstants.SUPPLIER_CHARGE_USER_ALL_NOT_EXIST";
    public static final String SUPPLIER_CHARGE_USER_NOT_EMPTY = "ImportConstants.SUPPLIER_CHARGE_USER_NOT_EMPTY";
    public static final String SUPPLIER_NOT_ARCHIVED = "ImportConstants.SUPPLIER_NOT_ARCHIVED";
    public static final String SUPPLIER_TAX_REFUND_RATE_FORMAT_ERROR = "ImportConstants.SUPPLIER_TAX_REFUND_RATE_FORMAT_ERROR";
    public static final String SUPPLIER_NOT_EXIST = "ImportConstants.SUPPLIER_NOT_EXIST";
    public static final String SUPPLIER_NAME_NOT_EMPTY = "ImportConstants.SUPPLIER_NAME_NOT_EMPTY";
    public static final String SUPPLIER_NAME_EXISTED = "ImportConstants.SUPPLIER_NAME_EXISTED";
    public static final String SUPPLIER_CODE_EXISTED = "ImportConstants.SUPPLIER_CODE_EXISTED";
    public static final String SUPPLIER_DATA_DUPLICATE = "ImportConstants.SUPPLIER_DATA_DUPLICATE";
    public static final String SUPPLIER_NAME_SAME_CODE_DIFFERENT = "ImportConstants.SUPPLIER_NAME_SAME_CODE_DIFFERENT";
    public static final String SUPPLIER_CODE_NOT_EMPTY = "ImportConstants.SUPPLIER_CODE_NOT_EMPTY";
    public static final String SUPPLIER_CODE_DUPLICATE = "ImportConstants.SUPPLIER_CODE_DUPLICATE";
    public static final String SUPPLIER_PIPE_COUNT_MISMATCH = "ImportConstants.SUPPLIER_PIPE_COUNT_MISMATCH";
    public static final String SUPPLIER_PIPE_HAS_NULL = "ImportConstants.SUPPLIER_PIPE_HAS_NULL";

    // 客户相关
    public static final String CUSTOMER_CHARGE_USER_NOT_EXIST = "ImportConstants.CUSTOMER_CHARGE_USER_NOT_EXIST";
    public static final String CUSTOMER_BUSINESS_TYPE_NOT_EXIST = "ImportConstants.CUSTOMER_BUSINESS_TYPE_NOT_EXIST";
    public static final String CUSTOMER_BUSINESS_TYPE_NOT_EXIST_NEED_CREATE = "ImportConstants.CUSTOMER_BUSINESS_TYPE_NOT_EXIST_NEED_CREATE";
    public static final String CUSTOMER_SOURCE_NOT_EXIST = "ImportConstants.CUSTOMER_SOURCE_NOT_EXIST";
    public static final String CUSTOMER_SOURCE_NOT_EXIST_NEED_CREATE = "ImportConstants.CUSTOMER_SOURCE_NOT_EXIST_NEED_CREATE";
    public static final String CUSTOMER_CREATOR_NOT_EXIST = "ImportConstants.CUSTOMER_CREATOR_NOT_EXIST";
    public static final String CUSTOMER_TYPE_NOT_EXIST = "ImportConstants.CUSTOMER_TYPE_NOT_EXIST";
    public static final String CUSTOMER_TYPE_NOT_EXIST_NEED_CREATE = "ImportConstants.CUSTOMER_TYPE_NOT_EXIST_NEED_CREATE";
    public static final String CUSTOMER_CREATE_TIME_FORMAT_ERROR = "ImportConstants.CUSTOMER_CREATE_TIME_FORMAT_ERROR";
    public static final String CUSTOMER_CONTACT_GENDER_NOT_EXIST = "ImportConstants.CUSTOMER_CONTACT_GENDER_NOT_EXIST";
    public static final String CUSTOMER_CONTACT_PRIMARY_NOT_EXIST = "ImportConstants.CUSTOMER_CONTACT_PRIMARY_NOT_EXIST";
    public static final String CUSTOMER_CONTACT_EMAIL_FORMAT_ERROR = "ImportConstants.CUSTOMER_CONTACT_EMAIL_FORMAT_ERROR";
    public static final String CUSTOMER_DEPT_NOT_EXIST = "ImportConstants.CUSTOMER_DEPT_NOT_EXIST";
    public static final String CUSTOMER_STATUS_NOT_EXIST = "ImportConstants.CUSTOMER_STATUS_NOT_EXIST";
    public static final String CUSTOMER_LEVEL_NOT_EXIST = "ImportConstants.CUSTOMER_LEVEL_NOT_EXIST";
    public static final String CUSTOMER_FOCUS_PRODUCT_LIMIT = "ImportConstants.CUSTOMER_FOCUS_PRODUCT_LIMIT";
    public static final String CUSTOMER_COUNTRY_NOT_EXIST = "ImportConstants.CUSTOMER_COUNTRY_NOT_EXIST";
    public static final String CUSTOMER_PROVINCE_NOT_EXIST = "ImportConstants.CUSTOMER_PROVINCE_NOT_EXIST";
    public static final String CUSTOMER_CITY_NOT_EXIST = "ImportConstants.CUSTOMER_CITY_NOT_EXIST";
    public static final String CUSTOMER_CHARGE_USER_DUPLICATE = "ImportConstants.CUSTOMER_CHARGE_USER_DUPLICATE";
    public static final String CUSTOMER_LAST_CONTACT_TIME_FORMAT_ERROR = "ImportConstants.CUSTOMER_LAST_CONTACT_TIME_FORMAT_ERROR";
    public static final String CUSTOMER_NO_AVAILABLE_CHARGE_USER = "ImportConstants.CUSTOMER_NO_AVAILABLE_CHARGE_USER";
    public static final String CUSTOMER_CHARGE_USER_NOT_EMPTY = "ImportConstants.CUSTOMER_CHARGE_USER_NOT_EMPTY";
    public static final String CUSTOMER_CODE_EMPTY = "ImportConstants.CUSTOMER_CODE_EMPTY";
    public static final String CUSTOMER_CODE_EXISTED = "ImportConstants.CUSTOMER_CODE_EXISTED";
    public static final String CUSTOMER_NAME_EMPTY = "ImportConstants.CUSTOMER_NAME_EMPTY";
    public static final String CUSTOMER_NAME_NOT_FILLED = "ImportConstants.CUSTOMER_NAME_NOT_FILLED";
    public static final String CUSTOMER_REPEATED_TIP = "ImportConstants.CUSTOMER_REPEATED_TIP";

    // 产品相关
    public static final String PRODUCT_CHINESE_MODEL_LENGTH_LIMIT = "ImportConstants.PRODUCT_CHINESE_MODEL_LENGTH_LIMIT";
    public static final String PRODUCT_ENGLISH_MODEL_LENGTH_LIMIT = "ImportConstants.PRODUCT_ENGLISH_MODEL_LENGTH_LIMIT";
    public static final String PRODUCT_CHINESE_SPEC_LENGTH_LIMIT = "ImportConstants.PRODUCT_CHINESE_SPEC_LENGTH_LIMIT";
    public static final String PRODUCT_ENGLISH_SPEC_LENGTH_LIMIT = "ImportConstants.PRODUCT_ENGLISH_SPEC_LENGTH_LIMIT";
    public static final String PRODUCT_CATEGORY_EMPTY_UNGROUPED = "ImportConstants.PRODUCT_CATEGORY_EMPTY_UNGROUPED";
    public static final String PRODUCT_CATEGORY_NOT_EXIST_UNGROUPED = "ImportConstants.PRODUCT_CATEGORY_NOT_EXIST_UNGROUPED";
    public static final String PRODUCT_WAREHOUSE_INFO_MISSING = "ImportConstants.PRODUCT_WAREHOUSE_INFO_MISSING";
    public static final String PRODUCT_DATA_MISSING = "ImportConstants.PRODUCT_DATA_MISSING";
    public static final String PRODUCT_WAREHOUSE_ROW_ERROR = "ImportConstants.PRODUCT_WAREHOUSE_ROW_ERROR";
    public static final String PRODUCT_WAREHOUSE_CODE_ERROR = "ImportConstants.PRODUCT_WAREHOUSE_CODE_ERROR";
    public static final String PRODUCT_WAREHOUSE_CODE_TABLE_DATA_MISSING = "ImportConstants.PRODUCT_WAREHOUSE_CODE_TABLE_DATA_MISSING";
    public static final String PRODUCT_CODE_NOT_EXIST = "ImportConstants.PRODUCT_CODE_NOT_EXIST";
    public static final String PRODUCT_CHECK_AMOUNT_ERROR = "ImportConstants.PRODUCT_CHECK_AMOUNT_ERROR";
    public static final String PRODUCT_CHINESE_NAME_ERROR = "ImportConstants.PRODUCT_CHINESE_NAME_ERROR";
    public static final String PRODUCT_UNIT_NAME_ERROR = "ImportConstants.PRODUCT_UNIT_NAME_ERROR";
    public static final String PRODUCT_NOT_ARCHIVED = "ImportConstants.PRODUCT_NOT_ARCHIVED";
    public static final String ALL_PRODUCTS_NOT_ARCHIVED = "ImportConstants.ALL_PRODUCTS_NOT_ARCHIVED";
    public static final String PRODUCT_CODE_NOT_EMPTY = "ImportConstants.PRODUCT_CODE_NOT_EMPTY"; // 补充遗漏的Key
    public static final String PD_CODE_NOT_EMPTY = "ImportConstants.PD_CODE_NOT_EMPTY";
    public static final String PD_CODE_EXISTED = "ImportConstants.PD_CODE_EXISTED";
    public static final String PD_CN_NAME_NOT_EMPTY = "ImportConstants.PD_CN_NAME_NOT_EMPTY";
    public static final String PRODUCT_ARCHIVE_EXISTED = "ImportConstants.PRODUCT_ARCHIVE_EXISTED";
    public static final String PD_CODE_EXISTED_IN_SYSTEM = "ImportConstants.PD_CODE_EXISTED_IN_SYSTEM";
    public static final String SPECS_CN_NAME_NOT_EMPTY = "ImportConstants.SPECS_CN_NAME_NOT_EMPTY";
    public static final String SPECS_EN_NAME_NOT_EMPTY = "ImportConstants.SPECS_EN_NAME_NOT_EMPTY";
    public static final String METER_UNIT_NAME_NOT_EMPTY = "ImportConstants.METER_UNIT_NAME_NOT_EMPTY";

    // SKU/库存相关
    public static final String SKU_CODE_NOT_EMPTY = "ImportConstants.SKU_CODE_NOT_EMPTY";
    public static final String SKU_CODE_NOT_EXIST = "ImportConstants.SKU_CODE_NOT_EXIST";
    public static final String SKU_CODE_DUPLICATE = "ImportConstants.SKU_CODE_DUPLICATE";
    public static final String SKU_CODE_EXISTED = "ImportConstants.SKU_CODE_EXISTED";
    public static final String INVENTORY_QUANTITY_ZERO = "ImportConstants.INVENTORY_QUANTITY_ZERO";
    public static final String INVENTORY_QUANTITY_NOT_ZERO = "ImportConstants.INVENTORY_QUANTITY_NOT_ZERO";
    public static final String INVENTORY_QUANTITY_NOT_EMPTY = "ImportConstants.INVENTORY_QUANTITY_NOT_EMPTY";
    public static final String INVENTORY_QUANTITY_NOT_NEGATIVE = "ImportConstants.INVENTORY_QUANTITY_NOT_NEGATIVE";
    public static final String INVENTORY_QUANTITY_ONLY_NUMBER = "ImportConstants.INVENTORY_QUANTITY_ONLY_NUMBER";
    public static final String ALL_INVENTORY_QUANTITY_EMPTY = "ImportConstants.ALL_INVENTORY_QUANTITY_EMPTY";

    // 入库价格相关
    public static final String INBOUND_PRICE_NOT_EMPTY = "ImportConstants.INBOUND_PRICE_NOT_EMPTY";
    public static final String INBOUND_PRICE_NOT_NEGATIVE = "ImportConstants.INBOUND_PRICE_NOT_NEGATIVE";
    public static final String INBOUND_PRICE_ONLY_NUMBER = "ImportConstants.INBOUND_PRICE_ONLY_NUMBER";
    public static final String ALL_INBOUND_PRICE_EMPTY = "ImportConstants.ALL_INBOUND_PRICE_EMPTY";

    // 仓库/盘点单相关
    public static final String WAREHOUSE_NOT_EXIST_AUTO_CREATE = "ImportConstants.WAREHOUSE_NOT_EXIST_AUTO_CREATE";
    public static final String WAREHOUSE_NOT_STARTED = "ImportConstants.WAREHOUSE_NOT_STARTED";
    public static final String WAREHOUSE_CANCELLED = "ImportConstants.WAREHOUSE_CANCELLED";
    public static final String WAREHOUSE_SUBMITTED = "ImportConstants.WAREHOUSE_SUBMITTED";
    public static final String WAREHOUSE_COMPLETED = "ImportConstants.WAREHOUSE_COMPLETED";
    public static final String WAREHOUSE_FINISHED = "ImportConstants.WAREHOUSE_FINISHED";
    public static final String WAREHOUSE_NAME_ERROR = "ImportConstants.WAREHOUSE_NAME_ERROR";
    public static final String WAREHOUSE_POSITION_NO_INVENTORY = "ImportConstants.WAREHOUSE_POSITION_NO_INVENTORY";
    public static final String WAREHOUSE_NAME_NOT_EMPTY = "ImportConstants.WAREHOUSE_NAME_NOT_EMPTY";
    public static final String WAREHOUSE_POSITION_MANAGEMENT_ENABLED = "ImportConstants.WAREHOUSE_POSITION_MANAGEMENT_ENABLED";
    public static final String ALL_WAREHOUSE_NAME_EMPTY = "ImportConstants.ALL_WAREHOUSE_NAME_EMPTY";

    // 联系人相关
    public static final String CONTACT_NAME_NOT_EMPTY = "ImportConstants.CONTACT_NAME_NOT_EMPTY";
    public static final String CONTACT_TELEPHONE_NOT_EMPTY = "ImportConstants.CONTACT_TELEPHONE_NOT_EMPTY";
    public static final String CONTACT_NAME_REQUIRED = "ImportConstants.CONTACT_NAME_REQUIRED";
    public static final String CONTACT_TELEPHONE_REQUIRED = "ImportConstants.CONTACT_TELEPHONE_REQUIRED";
    public static final String CONTACT_NAME_NOT_FILLED = "ImportConstants.CONTACT_NAME_NOT_FILLED";
    public static final String EMAIL_FORMAT_INCORRECT = "ImportConstants.EMAIL_FORMAT_INCORRECT";
    public static final String CONTACT_INFO_AT_LEAST_ONE_REQUIRED = "ImportConstants.CONTACT_INFO_AT_LEAST_ONE_REQUIRED";

    // 通用格式/长度校验
    public static final String DATE_ESTABLISH_FORMAT_ERROR = "ImportConstants.DATE_ESTABLISH_FORMAT_ERROR";
    public static final String CREDIT_LIMIT_FORMAT_ERROR = "ImportConstants.CREDIT_LIMIT_FORMAT_ERROR";
    public static final String FIELD_EXCEED_CHAR_LENGTH = "ImportConstants.FIELD_EXCEED_CHAR_LENGTH";
    public static final String FIELD_WITH_VALUE_EXCEED_CHAR_LENGTH = "ImportConstants.FIELD_WITH_VALUE_EXCEED_CHAR_LENGTH";
    public static final String FIELD_LENGTH_EXCEED_MAX = "ImportConstants.FIELD_LENGTH_EXCEED_MAX";
    public static final String TAX_REFUND_RATE_ONLY_NUMBER = "ImportConstants.TAX_REFUND_RATE_ONLY_NUMBER";
    public static final String ADDED_TAX_RATE_ONLY_NUMBER = "ImportConstants.ADDED_TAX_RATE_ONLY_NUMBER";

    // 线索相关
    public static final String CLUE_STAGE_NOT_EXIST = "ImportConstants.CLUE_STAGE_NOT_EXIST";
    public static final String TRACE_STATUS_NOT_EXIST = "ImportConstants.TRACE_STATUS_NOT_EXIST";
    public static final String OWNER_USER_NOT_EXIST = "ImportConstants.OWNER_USER_NOT_EXIST";

    // 地区相关
    public static final String COUNTRY_NOT_EXIST = "ImportConstants.COUNTRY_NOT_EXIST";
    public static final String CITY_NOT_EXIST = "ImportConstants.CITY_NOT_EXIST";
    // 询价相关
    // 询价产品ID为空
    public static final String INQUIRY_PRODUCT_ID_EMPTY = "ImportConstants.INQUIRY_PRODUCT_ID_EMPTY";
    //询价单产品已全部删除
    public static final String INQUIRY_PRODUCT_ALL_DELETED = "ImportConstants.INQUIRY_PRODUCT_ALL_DELETED";
    // 录入的 ID 有误
    public static final String IMPORT_ID_ERROR = "ImportConstants.IMPORT_ID_ERROR";
    // 无产品导入权限，无法导入报价
    public static final String INQUIRY_PRODUCT_IMPORT_NO_AUTH = "ImportConstants.INQUIRY_PRODUCT_IMPORT_NO_AUTH";
    // 未建档产品名称不能为空
    public static final String IMPORT_UN_FIEL_PD_NAME_EMPTY = "ImportConstants.IMPORT_UN_FIEL_PD_NAME_EMPTY";
    // 未建档产品计量单位不能为空
    public static final String IMPORT_UN_FIEL_PD_METER_UNIT_EMPTY = "ImportConstants.IMPORT_UN_FIEL_PD_METER_UNIT_EMPTY";
    //供货商名称不能为空
    public static final String IMPORT_SUPPLIER_NAME_EMPTY = "ImportConstants.IMPORT_SUPPLIER_NAME_EMPTY";
    // 数量不能为空
    public static final String IMPORT_PD_NUMBER_EMPTY = "ImportConstants.IMPORT_PD_NUMBER_EMPTY";
    public static final String IMPORT_QUOTA_METER_UNIT_EMPTY = "ImportConstants.IMPORT_QUOTA_METER_UNIT_EMPTY";
    // 供货商报价不能为空
    public static final String IMPORT_PURCHASE_GUIDANCE_PRICE_EMPTY = "ImportConstants.IMPORT_PURCHASE_GUIDANCE_PRICE_EMPTY";
    // 销售指导价不能为空
    public static final String IMPORT_SALE_GUIDANCE_PRICE_EMPTY = "ImportConstants.IMPORT_SALE_GUIDANCE_PRICE_EMPTY";
    //报价有效期不能为空
    public static final String IMPORT_QUOTATION_VALIDITY_DATE_COUNT_EMPTY = "ImportConstants.IMPORT_QUOTATION_VALIDITY_DATE_COUNT_EMPTY";
    //交货周期不能为空
    public static final String IMPORT_DELIVERY_CYCLE_EMPTY = "ImportConstants.IMPORT_DELIVERY_CYCLE_EMPTY";
    //供货商不存在
    public static final String IMPORT_SUPPLIER_NOT_EXIST = "ImportConstants.IMPORT_SUPPLIER_NOT_EXIST";
    //产品已有报价人选择此供货商，不可重复选择
    public static final String SUPPLIER_OTHER_QUOTED_FOR_PD = "ImportConstants.SUPPLIER_OTHER_QUOTED_FOR_PD";
    //询价数量填写有误
    public static final String IMPORT_PD_NUMBER_ERROR = "ImportConstants.IMPORT_PD_NUMBER_ERROR";
    public static final String IMPORT_PD_NUMBER_MUST_BE_GREATER_THAN_ZERO = "ImportConstants.IMPORT_PD_NUMBER_MUST_BE_GREATER_THAN_ZERO";
    //销售指导价填写有误
    public static final String IMPORT_SALE_GUIDANCE_PRICE_ERROR = "ImportConstants.IMPORT_SALE_GUIDANCE_PRICE_ERROR";
    //供货商报价填写有误
    public static final String IMPORT_PURCHASE_GUIDANCE_PRICE_ERROR = "ImportConstants.IMPORT_PURCHASE_GUIDANCE_PRICE_ERROR";
    //报价有效期填写有误
    public static final String IMPORT_QUOTATION_VALIDITY_DATE_COUNT_ERROR = "ImportConstants.IMPORT_QUOTATION_VALIDITY_DATE_COUNT_ERROR";
    //交货周期填写有误
    public static final String IMPORT_DELIVERY_CYCLE_ERROR = "ImportConstants.IMPORT_DELIVERY_CYCLE_ERROR";
    // 本行与{}行供货商重复
    public static final String IMPORT_PD_QUOTATION_DUPLICATE = "ImportConstants.IMPORT_PD_QUOTATION_DUPLICATE";
    public static final String IMPORT_UN_FIEL_PD_METER_UNIT_NOT_EXIST = "ImportConstants.IMPORT_UN_FIEL_PD_METER_UNIT_NOT_EXIST";
    public static final String IMPORT_QUOTA_METER_UNIT_NOT_EXIST = "ImportConstants.IMPORT_QUOTA_METER_UNIT_NOT_EXIST";
    public static final String IMPORT_PD_NUMBER_SCALE_ERROR = "ImportConstants.IMPORT_PD_NUMBER_SCALE_ERROR";
    public static final String IMPORT_PURCHASE_GUIDANCE_PRICE_SCALE_ERROR = "ImportConstants.IMPORT_PURCHASE_GUIDANCE_PRICE_SCALE_ERROR";
    public static final String IMPORT_SALE_GUIDANCE_PRICE_SCALE_ERROR = "ImportConstants.IMPORT_SALE_GUIDANCE_PRICE_SCALE_ERROR";

    // 销售询价单产品导入
    public static final String IMPORT_INQ_PRODUCT_PD_NAME_NOT_EMPTY = "ImportConstants.IMPORT_INQ_PRODUCT_PD_NAME_NOT_EMPTY";
    public static final String IMPORT_INQ_PRODUCT_PD_METER_UNIT_NAME_NOT_EMPTY = "ImportConstants.IMPORT_INQ_PRODUCT_PD_METER_UNIT_NAME_NOT_EMPTY";
    public static final String IMPORT_INQ_PRODUCT_PD_COUNT_NOT_EMPTY = "ImportConstants.IMPORT_INQ_PRODUCT_PD_COUNT_NOT_EMPTY";
    public static final String IMPORT_INQ_PRODUCT_PD_COUNT_DATA_ERROR_NOT_EMPTY = "ImportConstants.IMPORT_INQ_PRODUCT_PD_COUNT_DATA_ERROR_NOT_EMPTY";
    public static final String IMPORT_INQ_PRODUCT_PD_COUNT_CANNOT_LESS_THAN_ZERO = "ImportConstants.IMPORT_INQ_PRODUCT_PD_COUNT_CANNOT_LESS_THAN_ZERO";
    public static final String IMPORT_INQ_PRODUCT_PD_COUNT_DATA_FORMAT_INCORRECT = "ImportConstants.IMPORT_INQ_PRODUCT_PD_COUNT_DATA_FORMAT_INCORRECT";
    public static final String IMPORT_INQ_PRODUCT_PD_CODE_REPEAT = "ImportConstants.IMPORT_INQ_PRODUCT_PD_CODE_REPEAT";
    public static final String IMPORT_INQ_PRODUCT_DISCONTINUED = "ImportConstants.IMPORT_INQ_PRODUCT_DISCONTINUED";
    public static final String IMPORT_INQ_PRODUCT_NAME_LENGTH_WARN = "ImportConstants.IMPORT_INQ_PRODUCT_NAME_LENGTH_WARN";
    public static final String IMPORT_INQ_PRODUCT_MODEL_LENGTH_WARN = "ImportConstants.IMPORT_INQ_PRODUCT_MODEL_LENGTH_WARN";
    public static final String IMPORT_INQ_PRODUCT_SPECS_LENGTH_WARN = "ImportConstants.IMPORT_INQ_PRODUCT_SPECS_LENGTH_WARN";
    public static final String IMPORT_INQ_PRODUCT_SALE_REMARK_LENGTH_WARN = "ImportConstants.IMPORT_INQ_PRODUCT_SALE_REMARK_LENGTH_WARN";
    public static final String IMPORT_INQ_PRODUCT_CODE_NOT_EXISTS = "ImportConstants.IMPORT_INQ_PRODUCT_CODE_NOT_EXISTS";
    public static final String IMPORT_INQ_PRODUCT_UNREGISTERED_METER_UNIT_NAME_NOT_EXISTS = "ImportConstants.IMPORT_INQ_PRODUCT_UNREGISTERED_METER_UNIT_NAME_NOT_EXISTS";
    public static final String IMPORT_INQ_PRODUCT_CUSTOMER_IMG_ERROR = "ImportConstants.IMPORT_INQ_PRODUCT_CUSTOMER_IMG_ERROR";
    public static final String IMPORT_INQ_PRODUCT_CUSTOMER_IMG_VERIFICATION_FAILED = "ImportConstants.IMPORT_INQ_PRODUCT_CUSTOMER_IMG_VERIFICATION_FAILED";

    public static final String INQUIRY_PRODUCT_IMPORT_NO_AUTH_QUOTER = "ImportConstants.INQUIRY_PRODUCT_IMPORT_NO_AUTH_QUOTER";
    public static final String IMPORT_PURCHASE_QUOTER_NAME_EMPTY = "ImportConstants.IMPORT_PURCHASE_QUOTER_NAME_EMPTY";
    public static final String IMPORT_PURCHASE_QUOTER_NOT_EXIST = "ImportConstants.IMPORT_PURCHASE_QUOTER_NOT_EXIST";
    // 产品名称长度超50
    public static final String PD_CN_NAME_LENGTH_ERROR_FIFTY = "ImportConstants.PD_CN_NAME_LENGTH_ERROR_FIFTY";
    // 产品型号长度超255
    public static final String PD_CN_MODEL_LENGTH_ERROR_TWO_FIVE_FIVE = "ImportConstants.PD_CN_MODEL_LENGTH_ERROR_TWO_FIVE_FIVE";
    // 产品规格长度超3000
    public static final String SPECS_CN_NAME_LENGTH_ERROR_THREE_THOUSAND = "ImportConstants.SPECS_CN_NAME_LENGTH_ERROR_THREE_THOUSAND";
    // 计量单位/报价单位长度超15（复用，二者限制一致）
    public static final String METER_UNIT_NAME_LENGTH_ERROR_FIFTEEN = "ImportConstants.METER_UNIT_NAME_LENGTH_ERROR_FIFTEEN";
    // 工厂货号长度超50
    public static final String FACTORY_PRODUCT_NO_LENGTH_ERROR_FIFTY = "ImportConstants.FACTORY_PRODUCT_NO_LENGTH_ERROR_FIFTY";
    // 供货商名称长度超100
    public static final String SUPPLIER_NAME_LENGTH_ERROR_ONE_HUNDRED = "ImportConstants.SUPPLIER_NAME_LENGTH_ERROR_ONE_HUNDRED";
    // 产品数量长度超20
    public static final String PD_NUMBER_STR_LENGTH_ERROR_TWENTY = "ImportConstants.PD_NUMBER_STR_LENGTH_ERROR_TWENTY";
    // 供货商报价长度超50
    public static final String PURCHASE_GUIDANCE_PRICE_STR_LENGTH_ERROR_FIFTY = "ImportConstants.PURCHASE_GUIDANCE_PRICE_STR_LENGTH_ERROR_FIFTY";
    // 销售指导价长度超50
    public static final String SALE_GUIDANCE_PRICE_STR_LENGTH_ERROR_FIFTY = "ImportConstants.SALE_GUIDANCE_PRICE_STR_LENGTH_ERROR_FIFTY";
    // 报价有效期（天）长度超8
    public static final String QUOTATION_VALIDITY_DATE_COUNT_STR_LENGTH_ERROR_EIGHT = "ImportConstants.QUOTATION_VALIDITY_DATE_COUNT_STR_LENGTH_ERROR_EIGHT";
    // 交货周期（天）长度超8
    public static final String DELIVERY_CYCLE_STR_LENGTH_ERROR_EIGHT = "ImportConstants.DELIVERY_CYCLE_STR_LENGTH_ERROR_EIGHT";
    // 采购备注长度超300
    public static final String PURCHASE_REMARK_LENGTH_ERROR_THREE_HUNDRED = "ImportConstants.PURCHASE_REMARK_LENGTH_ERROR_THREE_HUNDRED";

    // 客群
    public static final String EDM_EMAIL_NOT_BE_NULL = "ImportConstants.EDM_EMAIL_NOT_BE_NULL";
    public static final String EDM_EMAIL_INVALID = "ImportConstants.EDM_EMAIL_INVALID";

    // 员工
    public static final String EMPLOYEE_PHONE_ALREADY_EXIST = "ImportConstants.EMPLOYEE_PHONE_ALREADY_EXIST";
    public static final String EMPLOYEE_EMAIL_ALREADY_EXIST = "ImportConstants.EMPLOYEE_EMAIL_ALREADY_EXIST";
    public static final String EMPLOYEE_ID_TYPE_AND_NO_ALREADY_EXIST = "ImportConstants.EMPLOYEE_ID_TYPE_AND_NO_ALREADY_EXIST";
    public static final String EMPLOYEE_TYPE_UN_SUPPORT = "ImportConstants.EMPLOYEE_TYPE_UN_SUPPORT";
    public static final String EMPLOYEE_STATUS_UN_SUPPORT = "ImportConstants.EMPLOYEE_STATUS_UN_SUPPORT";
    public static final String EMPLOYEE_ENTRY_DATE_ERROR = "ImportConstants.EMPLOYEE_ENTRY_DATE_ERROR";
    public static final String EMPLOYEE_REGULAR_DATE_ERROR = "ImportConstants.EMPLOYEE_REGULAR_DATE_ERROR";
    public static final String EMPLOYEE_BIRTH_DATE_ERROR = "ImportConstants.EMPLOYEE_BIRTH_DATE_ERROR";
    public static final String EMPLOYEE_POLITICAL_STATUS_UN_SUPPORT = "ImportConstants.EMPLOYEE_POLITICAL_STATUS_UN_SUPPORT";
    public static final String EMPLOYEE_MARITAL_STATUS_UN_SUPPORT = "ImportConstants.EMPLOYEE_MARITAL_STATUS_UN_SUPPORT";
    public static final String EMPLOYEE_ID_CARD_TYPE_UN_SUPPORT = "ImportConstants.EMPLOYEE_ID_CARD_TYPE_UN_SUPPORT";
    public static final String EMPLOYEE_FOREIGN_LANGUAGE_UN_SUPPORT = "ImportConstants.EMPLOYEE_FOREIGN_LANGUAGE_UN_SUPPORT";
    public static final String EMPLOYEE_ID_DATE_BOTH_REQUIRE = "ImportConstants.EMPLOYEE_ID_DATE_BOTH_REQUIRE";

    public static final String EMPLOYEE_ID_START_DATE_ERROR = "ImportConstants.EMPLOYEE_ID_START_DATE_ERROR";
    public static final String EMPLOYEE_ID_EMD_DATE_ERROR = "ImportConstants.EMPLOYEE_ID_EMD_DATE_ERROR";
    public static final String EMPLOYEE_FIRST_WORK_DATE_ERROR = "ImportConstants.EMPLOYEE_FIRST_WORK_DATE_ERROR";
    public static final String EMPLOYEE_EDUCATION_LEVEL_UN_SUPPORT = "ImportConstants.EMPLOYEE_EDUCATION_LEVEL_UN_SUPPORT";
    public static final String EMPLOYEE_EDUCATION_START_DATE_ERROR = "ImportConstants.EMPLOYEE_EDUCATION_START_DATE_ERROR";
    public static final String EMPLOYEE_EDUCATION_END_DATE_ERROR = "ImportConstants.EMPLOYEE_EDUCATION_END_DATE_ERROR";
    public static final String EMPLOYEE_EDUCATION_TYPE_UN_SUPPORT = "ImportConstants.EMPLOYEE_EDUCATION_TYPE_UN_SUPPORT";
    public static final String EMPLOYEE_BEFORE_WORK_START_DATE_ERROR = "ImportConstants.EMPLOYEE_BEFORE_WORK_START_DATE_ERROR";
    public static final String EMPLOYEE_BEFORE_WORK_END_DATE_ERROR = "ImportConstants.EMPLOYEE_BEFORE_WORK_END_DATE_ERROR";
    public static final String EMPLOYEE_CONTRACT_START_DATE_ERROR = "ImportConstants.EMPLOYEE_CONTRACT_START_DATE_ERROR";
    public static final String EMPLOYEE_CONTRACT_END_DATE_ERROR = "ImportConstants.EMPLOYEE_CONTRACT_END_DATE_ERROR";
    public static final String EMPLOYEE_DEPT_NAME_MULTIPLE = "ImportConstants.EMPLOYEE_DEPT_NAME_MULTIPLE";
    public static final String EMPLOYEE_POST_NAME_MULTIPLE = "ImportConstants.EMPLOYEE_POST_NAME_MULTIPLE";
    public static final String EMPLOYEE_POST_NOT_SUCH_IN_DEPT = "ImportConstants.EMPLOYEE_POST_NOT_SUCH_IN_DEPT";
    public static final String EMPLOYEE_GENDER_UN_SUPPORT = "ImportConstants.EMPLOYEE_GENDER_UN_SUPPORT";


    public static final String EMPLOYEE_JOB_INCOMPLETE = "ImportConstants.EMPLOYEE_JOB_INCOMPLETE";
    public static final String EMPLOYEE_EDUCATION_INCOMPLETE = "ImportConstants.EMPLOYEE_EDUCATION_INCOMPLETE";
    public static final String EMPLOYEE_COMPANY_INCOMPLETE = "ImportConstants.EMPLOYEE_COMPANY_INCOMPLETE";
    public static final String EMPLOYEE_CONTRACT_INCOMPLETE = "ImportConstants.EMPLOYEE_CONTRACT_INCOMPLETE";

    public static final String EMPLOYEE_POST_NOT_EXIST = "ImportConstants.EMPLOYEE_POST_NOT_EXIST";
    public static final String EMPLOYEE_DEPT_NOT_EXIST = "ImportConstants.EMPLOYEE_DEPT_NOT_EXIST";
    public static final String EMPLOYEE_DIRECT_MANAGER_NOT_EXIST = "ImportConstants.EMPLOYEE_DIRECT_MANAGER_NOT_EXIST";
    public static final String EMPLOYEE_SUB_MANAGER_NOT_EXIST = "ImportConstants.EMPLOYEE_SUB_MANAGER_NOT_EXIST";
    public static final String EMPLOYEE_BANK_NAME_UN_SUPPORT = "ImportConstants.EMPLOYEE_BANK_NAME_UN_SUPPORT";


    // ==================== 发票存根导入 ====================
    public static final String INVOICE_NUMBER_EXISTED = "ImportConstants.INVOICE_NUMBER_EXISTED";
    public static final String INVOICE_DATE_FORMAT_ERROR = "ImportConstants.INVOICE_DATE_FORMAT_ERROR";
    public static final String INVOICE_KIND_FORMAT_ERROR = "ImportConstants.INVOICE_KIND_FORMAT_ERROR";
    public static final String NEGATIVE_INVOICE_AMOUNT_MUST_NEGATIVE = "ImportConstants.NEGATIVE_INVOICE_AMOUNT_MUST_NEGATIVE";
    public static final String NEGATIVE_INVOICE_AMOUNT_BLANK = "ImportConstants.NEGATIVE_INVOICE_AMOUNT_BLANK";
    public static final String NEGATIVE_INVOICE_RELATED_NUM_MISSING = "ImportConstants.NEGATIVE_INVOICE_RELATED_NUM_MISSING";
    public static final String NEGATIVE_INVOICE_RELATED_NOT_FOUND = "ImportConstants.NEGATIVE_INVOICE_RELATED_NOT_FOUND";
    public static final String NEGATIVE_INVOICE_RELATED_FULL_REVERSED = "ImportConstants.NEGATIVE_INVOICE_RELATED_FULL_REVERSED";
    public static final String NEGATIVE_INVOICE_REVERSE_EXCEED = "ImportConstants.NEGATIVE_INVOICE_REVERSE_EXCEED";
    public static final String POSITIVE_FLAG_FORMAT_ERROR = "ImportConstants.POSITIVE_FLAG_FORMAT_ERROR";
    public static final String ATTACHMENT_MD5_EXISTED = "ImportConstants.ATTACHMENT_MD5_EXISTED";
    public static final String QUANTITY_FORMAT_ERROR = "ImportConstants.QUANTITY_FORMAT_ERROR";
    public static final String UNIT_PRICE_FORMAT_ERROR = "ImportConstants.UNIT_PRICE_FORMAT_ERROR";
    public static final String AMOUNT_FORMAT_ERROR = "ImportConstants.AMOUNT_FORMAT_ERROR";
    public static final String TAX_RATE_FORMAT_ERROR = "ImportConstants.TAX_RATE_FORMAT_ERROR";
    public static final String TAX_RATE_NOT_EXIST = "ImportConstants.TAX_RATE_NOT_EXIST";
    public static final String TAX_AMOUNT_FORMAT_ERROR = "ImportConstants.TAX_AMOUNT_FORMAT_ERROR";
    public static final String TOTAL_AMOUNT_FORMAT_ERROR = "ImportConstants.TOTAL_AMOUNT_FORMAT_ERROR";
    public static final String TOTAL_AMOUNT_INCONSISTENT = "ImportConstants.TOTAL_AMOUNT_INCONSISTENT";
    public static final String ATTACHMENT_MISSING_IMPORT_FAILED = "ImportConstants.ATTACHMENT_MISSING_IMPORT_FAILED";
    public static final String QUANTITY_DECIMAL_PLACE_ERROR = "ImportConstants.QUANTITY_DECIMAL_PLACE_ERROR";
    public static final String UNIT_PRICE_DECIMAL_PLACE_ERROR = "ImportConstants.UNIT_PRICE_DECIMAL_PLACE_ERROR";
    public static final String AMOUNT_DECIMAL_PLACE_ERROR = "ImportConstants.AMOUNT_DECIMAL_PLACE_ERROR";
    public static final String TAX_RATE_NEGATIVE_ERROR = "ImportConstants.TAX_RATE_NEGATIVE_ERROR";
    public static final String TAX_RATE_DECIMAL_PLACE_ERROR = "ImportConstants.TAX_RATE_DECIMAL_PLACE_ERROR";
    public static final String TAX_AMOUNT_DECIMAL_PLACE_ERROR = "ImportConstants.TAX_AMOUNT_DECIMAL_PLACE_ERROR";
    public static final String TOTAL_AMOUNT_DECIMAL_PLACE_ERROR = "ImportConstants.TOTAL_AMOUNT_DECIMAL_PLACE_ERROR";


    // ==================== 退税申报单导入 ====================
    public static final String TAX_REFUND_IMPORT_AMOUNT_ERROR = "ImportConstants.TAX_REFUND_IMPORT_AMOUNT_ERROR";
    public static final String TAX_REFUND_IMPORT_QUANTITY_ERROR = "ImportConstants.TAX_REFUND_IMPORT_QUANTITY_ERROR";
    public static final String TAX_REFUND_IMPORT_FOB_ERROR = "ImportConstants.TAX_REFUND_IMPORT_FOB_ERROR";
    public static final String TAX_REFUND_IMPORT_DATE_ERROR = "ImportConstants.TAX_REFUND_IMPORT_DATE_ERROR";
    public static final String TAX_REFUND_IMPORT_DATE_FUTURE_WARN = "ImportConstants.TAX_REFUND_IMPORT_DATE_FUTURE_WARN";
    public static final String TAX_REFUND_IMPORT_SUSPEND_ERROR = "ImportConstants.TAX_REFUND_IMPORT_SUSPEND_ERROR";
    public static final String TAX_REFUND_IMPORT_BATCH_COVERED = "ImportConstants.TAX_REFUND_IMPORT_BATCH_COVERED";
    public static final String TAX_REFUND_IMPORT_FILE_DUPLICATE = "ImportConstants.TAX_REFUND_IMPORT_FILE_DUPLICATE";
    public static final String TAX_REFUND_IMPORT_ITEM_COVERED = "ImportConstants.TAX_REFUND_IMPORT_ITEM_COVERED";
    public static final String TAX_REFUND_IMPORT_ITEM_DELETED = "ImportConstants.TAX_REFUND_IMPORT_ITEM_DELETED";
    public static final String TAX_REFUND_IMPORT_SUMMARY = "ImportConstants.TAX_REFUND_IMPORT_SUMMARY";

    // 产品档案期初导入（DES-0005）
    public static final String PD_IMPORT_TEMPLATE_MISSING_COLUMN = "ImportConstants.PD_IMPORT_TEMPLATE_MISSING_COLUMN";
    public static final String PD_IMPORT_REQUIRED = "ImportConstants.PD_IMPORT_REQUIRED";
    public static final String PD_IMPORT_NUMBER_INVALID = "ImportConstants.PD_IMPORT_NUMBER_INVALID";
    public static final String PD_IMPORT_PACKAGE_PAIR = "ImportConstants.PD_IMPORT_PACKAGE_PAIR";
    public static final String PD_IMPORT_WEIGHT_UNIT = "ImportConstants.PD_IMPORT_WEIGHT_UNIT";
    public static final String PD_IMPORT_SUPPLIER_NOT_FOUND = "ImportConstants.PD_IMPORT_SUPPLIER_NOT_FOUND";
    public static final String PD_IMPORT_SUPPLIER_NAME_AMBIGUOUS = "ImportConstants.PD_IMPORT_SUPPLIER_NAME_AMBIGUOUS";
    public static final String PD_IMPORT_SUPPLIER_PIPE_NEW_COLUMNS = "ImportConstants.PD_IMPORT_SUPPLIER_PIPE_NEW_COLUMNS";
    public static final String PD_IMPORT_BARCODE_INVALID = "ImportConstants.PD_IMPORT_BARCODE_INVALID";
    public static final String PD_IMPORT_BARCODE_USED = "ImportConstants.PD_IMPORT_BARCODE_USED";
    public static final String PD_IMPORT_BARCODE_DUPLICATE = "ImportConstants.PD_IMPORT_BARCODE_DUPLICATE";
    public static final String PD_IMPORT_CODE_IN_RECYCLE = "ImportConstants.PD_IMPORT_CODE_IN_RECYCLE";
    public static final String PD_IMPORT_PRODUCT_AMBIGUOUS = "ImportConstants.PD_IMPORT_PRODUCT_AMBIGUOUS";
    public static final String PD_IMPORT_ROW_IDENTITY_SKIPPED = "ImportConstants.PD_IMPORT_ROW_IDENTITY_SKIPPED";
    public static final String PD_IMPORT_EXISTING_IDENTITY_SKIPPED = "ImportConstants.PD_IMPORT_EXISTING_IDENTITY_SKIPPED";
    public static final String PD_IMPORT_SAME_EXISTING_SKIPPED = "ImportConstants.PD_IMPORT_SAME_EXISTING_SKIPPED";
    public static final String PD_IMPORT_COLUMN_OVERRIDDEN = "ImportConstants.PD_IMPORT_COLUMN_OVERRIDDEN";
    public static final String PD_IMPORT_NOT_MERGED_WITHOUT_CODE = "ImportConstants.PD_IMPORT_NOT_MERGED_WITHOUT_CODE";
    public static final String PD_IMPORT_NO_SUPPLIER_DROPPED = "ImportConstants.PD_IMPORT_NO_SUPPLIER_DROPPED";
    public static final String PD_IMPORT_BRAND_CREATED = "ImportConstants.PD_IMPORT_BRAND_CREATED";
    public static final String PD_IMPORT_TEXT_TRUNCATED = "ImportConstants.PD_IMPORT_TEXT_TRUNCATED";
    public static final String PD_IMPORT_IMAGE_FAILED = "ImportConstants.PD_IMPORT_IMAGE_FAILED";
    public static final String PD_IMPORT_IMAGE_MULTIPLE = "ImportConstants.PD_IMPORT_IMAGE_MULTIPLE";
    public static final String PD_IMPORT_IMAGE_OUTSIDE = "ImportConstants.PD_IMPORT_IMAGE_OUTSIDE";
    public static final String PD_IMPORT_IMAGE_XLS = "ImportConstants.PD_IMPORT_IMAGE_XLS";
    public static final String PD_IMPORT_UPDATED = "ImportConstants.PD_IMPORT_UPDATED";
    public static final String PD_IMPORT_BARCODE_ON_OTHER_SUPPLIER = "ImportConstants.PD_IMPORT_BARCODE_ON_OTHER_SUPPLIER";
    public static final String PD_IMPORT_MIN_ORDER_QTY_TEXT = "ImportConstants.PD_IMPORT_MIN_ORDER_QTY_TEXT";
    public static final String PD_IMPORT_MIN_PURCHASE_QTY_TEXT = "ImportConstants.PD_IMPORT_MIN_PURCHASE_QTY_TEXT";
    public static final String PD_IMPORT_IMAGE_REASON_INVALID_URL = "ImportConstants.PD_IMPORT_IMAGE_REASON_INVALID_URL";
    public static final String PD_IMPORT_IMAGE_REASON_BLOCKED_ADDRESS = "ImportConstants.PD_IMPORT_IMAGE_REASON_BLOCKED_ADDRESS";
    public static final String PD_IMPORT_IMAGE_REASON_TIMEOUT = "ImportConstants.PD_IMPORT_IMAGE_REASON_TIMEOUT";
    public static final String PD_IMPORT_IMAGE_REASON_TOO_LARGE = "ImportConstants.PD_IMPORT_IMAGE_REASON_TOO_LARGE";
    public static final String PD_IMPORT_IMAGE_REASON_HTTP_ERROR = "ImportConstants.PD_IMPORT_IMAGE_REASON_HTTP_ERROR";
    public static final String PD_IMPORT_IMAGE_REASON_NOT_IMAGE = "ImportConstants.PD_IMPORT_IMAGE_REASON_NOT_IMAGE";
    public static final String PD_IMPORT_IMAGE_REASON_IO_ERROR = "ImportConstants.PD_IMPORT_IMAGE_REASON_IO_ERROR";
    public static final String PD_IMPORT_IMAGE_REASON_EXPIRED = "ImportConstants.PD_IMPORT_IMAGE_REASON_EXPIRED";
}
