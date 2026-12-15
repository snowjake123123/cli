package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 业务伙伴错误码 40000 - 49999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/bp.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/bp_en.properties
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-12
 */
public interface BpErrorCode extends BaseErrorCode {

    /**
     * 通用 40000 ~ 40099
     */
    ErrorCodeModel BP_SELECTED_DATA_NOT_EXIST =
            new ErrorCodeModel(40001, "所选数据不存在或已被删除!");
    ErrorCodeModel BP_SUPPLIER_ARCHIVES_NAME_EXIST =
            new ErrorCodeModel(40002, "供货商档案名称已存在!");
    ErrorCodeModel BP_ARCHIVES_CERTIFICATES_NO_EXIST =
            new ErrorCodeModel(40003, "档案统一社会信用代码重复!");
    ErrorCodeModel BP_LEVEL_OUT_OF_RANGE =
            new ErrorCodeModel(40004, "层级超出上限!");
    ErrorCodeModel BP_DELETE_PARAMETER_ERROR =
            new ErrorCodeModel(40005, "请选择需要删除的数据!");
    ErrorCodeModel BP_CATEGORY_DELETE_NOT_SORT =
            new ErrorCodeModel(40006, "存在被删除的文档分类,请刷新后再排序!");
    ErrorCodeModel BP_DUPLICATE_NAME_NOT_SORT =
            new ErrorCodeModel(40007, "操作失败,%s下已存在相同名称的分类,不允许排序");
    ErrorCodeModel BP_CATEGORY_NAME_EXIST =
            new ErrorCodeModel(40008, "分类名称已存在!");
    ErrorCodeModel BP_NOT_MINIMUM_NODE =
            new ErrorCodeModel(40009, "删除失败，所选分类下还存在子类目!");
    ErrorCodeModel BP_EXIST_CHILD_NODE =
            new ErrorCodeModel(40010, "所选分类下还存在数据!");
    ErrorCodeModel BP_NOT_CHOOSE_ONESELF =
            new ErrorCodeModel(40011, "不能选择本身或下级作为上级节点!");
    ErrorCodeModel BP_CERTIFICATION_UPLOAD_FAIL =
            new ErrorCodeModel(40012, "供货商资质上传失败!");
    ErrorCodeModel BP_HAVE_BEEN_CITED =
            new ErrorCodeModel(40013, "该档案已被产品或业务单据引用，无法删除!");
    ErrorCodeModel BP_BANK_ACCOUNT_REPEAT =
            new ErrorCodeModel(40014, "银行卡号重复!");
    ErrorCodeModel BP_SELECT_WANT_MANIPULATE =
            new ErrorCodeModel(40015, "请选择需要操作的数据!");
    ErrorCodeModel BP_SELECT_NOT_PERMISSION =
            new ErrorCodeModel(40016, "所选数据没有查看权限!");
    ErrorCodeModel BP_CARRIER_ARCHIVES_NAME_EXIST =
            new ErrorCodeModel(40017, "承运商档案名称已存在!");
    ErrorCodeModel BP_DEALING_ARCHIVES_NAME_EXIST =
            new ErrorCodeModel(40018, "服务商档案名称已存在!");

    ErrorCodeModel BP_IMPORT_DATA_LEVEL_FAULT =
            new ErrorCodeModel(40020, "导入数据档案等级不合法！");

    ErrorCodeModel BP_INIT_DATA_CANNOT_ADD_CHILD_NODE =
            new ErrorCodeModel(40021, "内置分类下不允许添加子节点！");
    ErrorCodeModel BP_INIT_DATA_CANNOT_EDIT_OR_DELETE =
            new ErrorCodeModel(40022, "内置分类下不允许编辑或删除！");
    ErrorCodeModel BP_ARCHIVES_CATEGORY_INFO_UNUSUAL =
            new ErrorCodeModel(40023, "档案分类信息异常，请联系管理员！");
    /**
     * 业务伙伴导入错误信息
     */
    ErrorCodeModel BP_IMPORT_DATA_EMPTY =
            new ErrorCodeModel(40024, "导入数据为空！");
    ErrorCodeModel BP_IMPORT_DATA_ABNORMAL =
            new ErrorCodeModel(40025, "导入数据异常！");

    ErrorCodeModel BP_RECORD_TYPE_FAIL = new ErrorCodeModel(40026, "跟进记录类型有误!");

    ErrorCodeModel BP_SUPPLIER_DATA_CHANGE = new ErrorCodeModel(40027, "供应商数据可能有变动，请重新查询修改！");

    ErrorCodeModel BP_SUPPLIER_ARCHIVES_BATCH_MODIFYING = new ErrorCodeModel(40028, "供应商档案正在批量修改中，请稍后再试！");
    ErrorCodeModel E40029 = new ErrorCodeModel(40029, "承运商导出错误{0}");
    ErrorCodeModel E40030 = new ErrorCodeModel(40030, "以下联系人关联承运商编码有误：{0}");
    ErrorCodeModel E40031 = new ErrorCodeModel(40031, "关联源单信息异常，请联系管理员！");
    ErrorCodeModel E40032 = new ErrorCodeModel(40032, "服务商导出错误{0}");
    ErrorCodeModel E40033 = new ErrorCodeModel(40033, "以下联系人关联服务商编码有误：{0}");
    ErrorCodeModel E40034 = new ErrorCodeModel(40034, "供货商导出错误{0}");
    ErrorCodeModel E40035 = new ErrorCodeModel(40035, "导入供货商报错文件写错误：{0}");
    ErrorCodeModel E40036 = new ErrorCodeModel(40036, "rebee数据导入失败");
    ErrorCodeModel E40037 = new ErrorCodeModel(40037, "供货商档案导入失败!");
    ErrorCodeModel THE_CARRIER_NAME_IS_DUPLICATED = new ErrorCodeModel(40038, "承运商名称重复！");
    ErrorCodeModel THE_CARRIER_CODE_IS_DUPLICATED = new ErrorCodeModel(40039, "承运商编码重复！");
    ErrorCodeModel PERSON_IN_CHARGE_INFORMATION_IS_INCORRECT = new ErrorCodeModel(40040, "以下分管人信息有误：{0}");
    ErrorCodeModel CLASSIFICATION_INFORMATION_IS_INCORRECT = new ErrorCodeModel(40041, "以下分类信息有误：{0}");
    ErrorCodeModel CREATOR_INFORMATION_IS_INCORRECT = new ErrorCodeModel(40042, "以下创建人信息有误：{0}");
    ErrorCodeModel GEOGRAPHICAL_REGION_VERIFICATION_DOES_NOT_MATCH = new ErrorCodeModel(40043, "以下地理区域校验不匹配：{0}");
    ErrorCodeModel COUNTRY_INFORMATION_IS_INCORRECT = new ErrorCodeModel(40044, "以下国家信息有误：{0}");
    ErrorCodeModel PROVINCE_STATE_INFORMATION_IS_INCORRECT = new ErrorCodeModel(40045, "以下省州信息有误：{0}");
    ErrorCodeModel CITY_INFORMATION_IS_INCORRECT = new ErrorCodeModel(40046, "以下城市信息有误：{0}");
    ErrorCodeModel ASSOCIATED_ENTITY_NAME_IS_DUPLICATED = new ErrorCodeModel(40047, "服务商名称重复！");
    ErrorCodeModel ASSOCIATED_ENTITY_CODE_IS_DUPLICATED = new ErrorCodeModel(40048, "服务商编码重复！");
    ErrorCodeModel BP_CONTACT_RECORD_NOT_ONESELF = new ErrorCodeModel(40049, "存在非当前业务伙伴的联系记录！");

    /**
     * 空方法
     */
    @Override
    void empty();
}
