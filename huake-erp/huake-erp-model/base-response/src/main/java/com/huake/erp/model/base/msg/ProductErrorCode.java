package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 产品错误码 50000 - 59999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/product.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/product_en.properties
 *
 * @author heyangyang
 * @version 1.0
 * @since 2023-02-06
 */
public interface ProductErrorCode extends BaseErrorCode {

    /**
     * 产品基础错误码50000-50999
     */
    ErrorCodeModel BASE_NOT_EXIST = new ErrorCodeModel(50001, "产品不存在!");

    ErrorCodeModel BASE_ORDER_USED = new ErrorCodeModel(50002, "产品【{0}】已被其他业务单据所引用,不能删除");
    ErrorCodeModel BASE_EXIST_BALANCE = new ErrorCodeModel(50003, "产品【{0}】已被库存引用,不能删除");
    ErrorCodeModel BASE_ID_IS_NOT_EXIST = new ErrorCodeModel(50004, "请选择需要操作的数据!");
    ErrorCodeModel BASE_NOT_PERMISSION = new ErrorCodeModel(50005, "所选数据没有查看权限!");
    ErrorCodeModel BASE_RELATION_IMG_NAME_EXIST = new ErrorCodeModel(50006, "产品重复!请检查产品编码为%s的产品信息!");
    ErrorCodeModel PLEASE_SELECT_THE_PRODUCT = new ErrorCodeModel(50007, "请选择产品!");
    ErrorCodeModel PRODUCT_CODE_ALREADY_EXISTS = new ErrorCodeModel(50008, "以下产品编码已存在,{0}!");


    /**
     * 产品分类52000-52999
     */
    ErrorCodeModel CATEGORY_NOT_EXIST = new ErrorCodeModel(52000, "存在未知的产品分类");
    ErrorCodeModel CATEGORY_NAME_EXIST = new ErrorCodeModel(52001, "该分类名称已存在，请重新输入!");
    ErrorCodeModel LEVEL_OVER_LIMIT = new ErrorCodeModel(52002, "产品分类的层级不能超过3级");
    ErrorCodeModel INCLUSION_SUBCLASS = new ErrorCodeModel(52003, "选择的分类中某一个或多个包含子类,不能删除");
    ErrorCodeModel FORBID_DELETION = new ErrorCodeModel(52004, "所选分类下还包含产品档案,请彻底移除后再删除分类");
    ErrorCodeModel NOT_CHOOSE_MYSELF = new ErrorCodeModel(52005, "不能选择自己或自己的子节点作为上级节点!");

    ErrorCodeModel NOT_EXIST = new ErrorCodeModel(52006, "所选分类已经不存在!");
    ErrorCodeModel CATEGORY_PARENT_NOT_EXISTS = new ErrorCodeModel(52007, "所选父节点已不存在,请刷新页面重试");
    ErrorCodeModel CATEGORY_DUPLICATE_NAME_NOT_SORT = new ErrorCodeModel(52008, "操作失败,%s下已存在相同名称的产品分类,不允许排序");
    ErrorCodeModel CATEGORY_DELETE_NOT_SORT = new ErrorCodeModel(52009, "存在被删除的产品分类,请刷新后再排序");
    ErrorCodeModel CATEGORY_CANNOT_ADD = new ErrorCodeModel(52010, "系统内置分组下不允许创建子节点!");
    ErrorCodeModel CATEGORY_CANNOT_DELETE = new ErrorCodeModel(52011, "系统内置分组下不允许删除!");
    ErrorCodeModel CATEGORY_INIT_DATA_FAIL = new ErrorCodeModel(52012, "系统初始化分组异常,请联系管理员!");
    ErrorCodeModel CATEGORY_CANNOT_EDIT = new ErrorCodeModel(52013, "系统内置分组下不允许编辑!");
    ErrorCodeModel CATEGORY_CHANGE_EXCEPTION = new ErrorCodeModel(52014, "所选分类下级分类异常，请刷新重试!");
    ErrorCodeModel CATEGORY_VERIFY_DEPT_FAIL = new ErrorCodeModel(52015, "部门权限范围超出最大范围，请重新选择!");
    ErrorCodeModel CATEGORY_VERIFY_USER_FAIL = new ErrorCodeModel(52016, "用户权限范围超出最大范围，请重新选择!");
    ErrorCodeModel THERE_IS_A_PROBLEM_WITH_THE_PRODUCT_CATEGORY = new ErrorCodeModel(52017, "以下产品分类存在问题：{0}");
    ErrorCodeModel THERE_IS_A_PROBLEM_WITH_THE_BRAND_INFORMATION = new ErrorCodeModel(52018, "以下品牌信息存在问题：{0}");
    ErrorCodeModel THERE_IS_A_PROBLEM_WITH_THE_TAX_RATE_VALUE = new ErrorCodeModel(52019, "以下税率值存在问题：{0}");
    ErrorCodeModel THERE_IS_A_PROBLEM_WITH_THE_TAX_REBATE_RATE = new ErrorCodeModel(52020, "以下退税率存在问题：{0}");
    ErrorCodeModel THERE_IS_A_PROBLEM_WITH_THE_COUNTRY_OF_ORIGIN = new ErrorCodeModel(52021, "以下原产国家存在问题：{0}");
    ErrorCodeModel THERE_IS_AN_UNRECOGNIZED_PRODUCT_STATUS = new ErrorCodeModel(52022, "存在未识别的产品状态：{0}");
    ErrorCodeModel THERE_IS_AN_UNRECOGNIZED_SUPPLIER_CODE = new ErrorCodeModel(52023, "存在未识别的供货商编码：{0}");
    ErrorCodeModel NO_DATA_TO_BE_IMPORTED_DETECTED = new ErrorCodeModel(52024, "未检测到需要导入的数据，请核实！");

    /**
     * 产品供货商关联信息53000-53999
     */
    ErrorCodeModel PD_EXIST_THIS_PRICE_TYPE = new ErrorCodeModel(53002, "该产品已有此类型指导价");
    ErrorCodeModel PRICE_TYPE_ONLY_ONE = new ErrorCodeModel(53007, "指导价类型重复");
    ErrorCodeModel PRICE_TYPE_PRICE_MIN_CANNOT_GREATER_MAX = new ErrorCodeModel(53008, "指导价最小数量小于最大数量");
    ErrorCodeModel PRICE_TYPE_QUANTITY_INTERSECTS = new ErrorCodeModel(53009, "数量存在交集,请检查");
    ErrorCodeModel PD_SUPPLIER_NOT_EXIST = new ErrorCodeModel(53010, "所有数据缺失供货商数据，是否需要导入！");


    /**
     * 产品类型错误码54000
     */
    ErrorCodeModel PRODUCTS_ERROR = new ErrorCodeModel(54001, "选择产品信息有误,请注意核实");


    /**
     * 主营行业分类错误码55000
     */
    ErrorCodeModel INDUSTRY_CATEGORY_NAME_EXIST = new ErrorCodeModel(55001, "该上级分类下已经存在同名分类");
    ErrorCodeModel INDUSTRY_CATEGORY_LEVEL_OVER_LIMIT = new ErrorCodeModel(55002, "行业分类的层级不能超过3级,请重新选择上级分类");
    ErrorCodeModel SELECTED_INDUSTRY_LIST_CONTAINS_ABNORMAL_INFORMATION = new ErrorCodeModel(55003, "所选行业列表中存在异常信息");

    /**
     * 主营行业错误码56000
     */
    ErrorCodeModel MAIN_INDUSTRY_NAME_EXIST = new ErrorCodeModel(56000, "所选行业分类存在同名主营行业");
    ErrorCodeModel MAIN_INDUSTRY_LEVEL_OVER_LIMIT = new ErrorCodeModel(56001, "主营行业分类的层级不能超过3级");
    ErrorCodeModel MAIN_INDUSTRY_CATEGORY_DELETE_NOT_SORT = new ErrorCodeModel(56002, "存在被删除的主营行业分类,请刷新后再排序");
    ErrorCodeModel THE_MAIN_INDUSTRY_HAS_BEEN_CITED = new ErrorCodeModel(56003, "该主营行业已被引用，无法删除");
    ErrorCodeModel OPERATED_SELECTED_INDUSTRY_LIST_CONTAINS_ENABLED_STATUS_DATA = new ErrorCodeModel(56004, "操作所选行业列表包含启用状态数据");
    ErrorCodeModel OPERATED_SELECTED_INDUSTRY_LIST_CONTAINS_DISABLED_STATUS_DATA = new ErrorCodeModel(56005, "操作所选行业列表包含禁用状态数据");

    /**
     * 其他信息错误码57000
     */
    ErrorCodeModel PD_IN_WAREHOUSE_RECEIPT_PROPORTION = new ErrorCodeModel(57000, "入库抽检比例不能为空");
    ErrorCodeModel PD_IN_WAREHOUSE_OUTBOUND_PROPORTION = new ErrorCodeModel(57001, "出库抽检比例不能为空");
    ErrorCodeModel PD_EXPIRY_ENABLED_INVALID = new ErrorCodeModel(57002, "是否启用效期管理参数错误");


    /**
     * 产品图库 58000
     */
    ErrorCodeModel PD_IMG_ALBUM_NOT_EXIST = new ErrorCodeModel(58000, "所选图集不存在");
    ErrorCodeModel PD_IMG_ALBUM_EXIST = new ErrorCodeModel(58001, "图集名称已存在");
    /**
     * /**
     * 产品手册 59000
     */
    ErrorCodeModel PD_HANDBOOK_ONLY_SUPPORTED_SINGLE_FILE = new ErrorCodeModel(59000, "产品手册仅支持单文件上传!");
    ErrorCodeModel PD_HANDBOOK_SELECT_FILE_TO_DELETE = new ErrorCodeModel(59001, "请选择需要删除的文件!");
    ErrorCodeModel PD_HANDBOOK_SELECT_DATA_NOT_EXIST = new ErrorCodeModel(59002, "所选数据不存在!");
    ErrorCodeModel PD_HANDBOOK_FILE_NAME_EXIST = new ErrorCodeModel(59003, "文件名称重复!");
    ErrorCodeModel PD_HANDBOOK_SELECT_CATEGORY_NOT_AUTH = new ErrorCodeModel(59005, "所选分类没有权限!");
    ErrorCodeModel THE_MANUAL_WILL_NOT_BE_VISIBLE = new ErrorCodeModel(59006, "以下手册将不可见：{0}");

    /**
     * BOM清单 59100 - 59299
     */
    ErrorCodeModel BOM_NOT_EXIST = new ErrorCodeModel(59100, "BOM清单不存在!");
    ErrorCodeModel BOM_SAME_PRODUCT_ERROR = new ErrorCodeModel(59101, "BOM产品和BOM物料产品不能一致!");
    ErrorCodeModel BOM_SUPERIORS_SUBORDINATES_ERROR = new ErrorCodeModel(59102, "无法添加上级产品为物料,请重新选择!");

    /**
     * BOM清单分类 59200 ~ 59299
     */
    ErrorCodeModel BOM_CATEGORY_DUPLICATE_NAME = new ErrorCodeModel(59200, "分类名称重复了!");
    ErrorCodeModel BOM_CATEGORY_PARENT_NOT_EXISTS = new ErrorCodeModel(59201, "父节点不存在!");
    ErrorCodeModel BOM_CATEGORY_SUPERIOR_THREE = new ErrorCodeModel(59202, "层级不能超过3级!");
    ErrorCodeModel BOM_CATEGORY_NOT_EXISTS = new ErrorCodeModel(59203, "BOM清单分类有误,请刷新页面重试!");
    ErrorCodeModel BOM_CATEGORY_QUOTE_NOT_DEL = new ErrorCodeModel(59204, "所选BOM分类正在被其他业务单据所引用,不能删除!");
    ErrorCodeModel BOM_QUOTE_ERROR = new ErrorCodeModel(59205, "bom被引用了,不能进行此操作");
    /**
     * 产品通用码错误码 59300-59399
     */
    ErrorCodeModel E59300 = new ErrorCodeModel(59300, "我的文档编码{0}已被关联");
    ErrorCodeModel E59301 = new ErrorCodeModel(59301, "公共文档编码{0}已被关联");
    ErrorCodeModel E59302 = new ErrorCodeModel(59302, "产品手册编码{0}已被关联");
    ErrorCodeModel E59303 = new ErrorCodeModel(59303, "SKU编码{0}重复，请检查数据");
    ErrorCodeModel E59304 = new ErrorCodeModel(59304, "供货商{0}重复，请检查数据");
    ErrorCodeModel E59305 = new ErrorCodeModel(59305, "产品SKU{0}被引用，不能删除或修改供货商");
    ErrorCodeModel E59306 = new ErrorCodeModel(59306, "转换数量数据有误");
    ErrorCodeModel E59307 = new ErrorCodeModel(59307, "存在产品的检验方式为空,请先维护资料再送检");
    ErrorCodeModel E59308 = new ErrorCodeModel(59308, "产品档案修改中，稍后重试");
    ErrorCodeModel E59309 = new ErrorCodeModel(59309, "产品档案数据导入失败");
    ErrorCodeModel E59310 = new ErrorCodeModel(59310, "产品skuID不能为空");
    ErrorCodeModel E59311 = new ErrorCodeModel(59311, "产品分类不存在");
    ErrorCodeModel E59312 = new ErrorCodeModel(59312, "包装信息已不存在");

    ErrorCodeModel PD_BARCODE_SKU_NOT_FOUND = new ErrorCodeModel(59320, "SKU不存在或无权限");
    ErrorCodeModel PD_BARCODE_SKU_DISABLED = new ErrorCodeModel(59321, "SKU已停用");
    ErrorCodeModel PD_BARCODE_PACKAGE_NOT_FOUND = new ErrorCodeModel(59322, "包装规格不存在或不属于当前SKU");
    ErrorCodeModel PD_BARCODE_PACKAGE_RATE_INVALID = new ErrorCodeModel(59323, "包装换算率必须大于零");
    ErrorCodeModel PD_BARCODE_FORMAT_INVALID = new ErrorCodeModel(59324, "条码格式不合法");
    ErrorCodeModel PD_BARCODE_DUPLICATE = new ErrorCodeModel(59325, "条码编号已存在");
    ErrorCodeModel PD_BARCODE_NOT_FOUND = new ErrorCodeModel(59326, "条码不存在或无权限");
    ErrorCodeModel PD_BARCODE_ALREADY_DISABLED = new ErrorCodeModel(59327, "条码已停用");
    ErrorCodeModel PD_BARCODE_PRIMARY_CONFLICT = new ErrorCodeModel(59328, "条码主码设置冲突");
    ErrorCodeModel PD_BARCODE_PRINT_SCOPE_EMPTY = new ErrorCodeModel(59330, "没有可打印的产品条码");
    ErrorCodeModel PD_BARCODE_PACKAGE_IN_USE = new ErrorCodeModel(59333, "包装规格已被条码引用，不能删除或修改核心字段");
    ErrorCodeModel PD_BARCODE_PRIMARY_TARGET_DISABLED = new ErrorCodeModel(59334, "停用条码不能设为主码");
    ErrorCodeModel PD_BARCODE_SKU_MISMATCH = new ErrorCodeModel(59335, "条码与所选产品不匹配");
    ErrorCodeModel PD_BARCODE_PRIMARY_NOT_FOUND = new ErrorCodeModel(59336, "当前SKU不存在主条码，无法取消主条码设置");


    @Override
    void empty();
}
