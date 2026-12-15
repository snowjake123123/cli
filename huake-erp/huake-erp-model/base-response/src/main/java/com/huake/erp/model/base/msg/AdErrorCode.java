package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 广告管理错误码
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/ad.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/ad_en.properties
 *
 * @author 苗朝府
 * @since 2026-07-31
 */
public interface AdErrorCode extends BaseErrorCode {

    /***********************广告申请:93000-93009**********************/
    ErrorCodeModel AD_APPLY_ID_NOT_NULL = new ErrorCodeModel(93000, "申请ID不能为空");
    ErrorCodeModel AD_APPLY_NOT_EXIST = new ErrorCodeModel(93001, "广告申请不存在");
    ErrorCodeModel AD_APPLY_IN_APPROVAL_CANNOT_EDIT = new ErrorCodeModel(93002, "单据正在审批中，请先撤回后再编辑");
    ErrorCodeModel AD_APPLY_STATUS_CANNOT_EDIT = new ErrorCodeModel(93003, "当前状态不允许编辑");
    ErrorCodeModel AD_APPLY_ONLY_PENDING_CAN_CANCEL = new ErrorCodeModel(93004, "仅审批中的申请可撤回");
    ErrorCodeModel AD_APPLY_STATUS_CANNOT_DELETE = new ErrorCodeModel(93005, "仅草稿、已驳回状态的广告申请可删除");
    ErrorCodeModel AD_APPLY_NO_REPEATED = new ErrorCodeModel(93006, "编码已存在，请重新填写，也可清空后保存时系统自动生成");
    ErrorCodeModel AD_APPLY_NO_INVALID = new ErrorCodeModel(93007, "编码格式不合法：长度不能超过32个字符且不可包含中文");
    ErrorCodeModel AD_APPLY_DETAIL_AMOUNT_INVALID = new ErrorCodeModel(93008, "第{0}行资源明细费用金额必须大于0（免费赠送除外）");

    /***********************付款申请生成:93010-93019**********************/
    ErrorCodeModel AD_PAYMENT_SELECT_RECORD = new ErrorCodeModel(93010, "请选择要生成付款申请单的记录");
    ErrorCodeModel AD_PAYMENT_ONLY_ONE_RECORD = new ErrorCodeModel(93011, "每次仅支持选择一条广告申请生成付款申请单");
    ErrorCodeModel AD_PAYMENT_NO_VALID_RECORD = new ErrorCodeModel(93012, "没有可生成付款申请单的记录：{0}");

    /***********************渠道店铺配置:93020-93029**********************/
    ErrorCodeModel AD_CHANNEL_SHOP_ID_NOT_NULL = new ErrorCodeModel(93020, "配置ID不能为空");
    ErrorCodeModel AD_CHANNEL_SHOP_DELETE_FAIL = new ErrorCodeModel(93021, "删除失败");
    ErrorCodeModel AD_CHANNEL_SHOP_EXIST = new ErrorCodeModel(93022, "店铺编号已存在，请更换或直接编辑原配置");
    ErrorCodeModel AD_RESOURCE_TYPE_APPLICABLE_CHANNELS_EMPTY = new ErrorCodeModel(93023, "适用渠道不能为空");
    ErrorCodeModel AD_RESOURCE_TYPE_APPLICABLE_CHANNELS_INVALID = new ErrorCodeModel(93024, "适用渠道包含无效的客户来源：{0}");

    /***********************广告台账:93030-93039**********************/
    ErrorCodeModel AD_MATERIAL_ID_NOT_NULL = new ErrorCodeModel(93030, "素材ID不能为空");
    ErrorCodeModel AD_LEDGER_NOT_EXIST = new ErrorCodeModel(93031, "台账记录不存在");

    /***********************消费台账:93040-93041、93076-93079（93042-93075 已被工作报告中心占用）**********************/
    ErrorCodeModel AD_CONSUMPTION_CHANNEL_NOT_NULL = new ErrorCodeModel(93040, "请先选择渠道后再添加记录");
    ErrorCodeModel AD_CONSUMPTION_ID_NOT_NULL = new ErrorCodeModel(93041, "消费记录ID不能为空");
    ErrorCodeModel AD_CONSUMPTION_NOT_EXIST = new ErrorCodeModel(93076, "消费记录不存在");

}
