package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 订单变更相关错误码集合86000-86999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/orderchange.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/orderchange_en.properties
 *
 * @author kimi
 * @since 2024-11-12
 **/

public interface OrderChangeErrorCode extends BaseErrorCode {
    ErrorCodeModel E86000 = new ErrorCodeModel(86000, "产品【{0}】已入库数量 > 0，不可删除");
    ErrorCodeModel E86001 = new ErrorCodeModel(86001, "修改失败：采购订单不存在");
    ErrorCodeModel E86002 = new ErrorCodeModel(86002, "修改失败：合并采购单不允许变更");
    ErrorCodeModel E86003 = new ErrorCodeModel(86003, "修改币别失败：该单据已存在入库产品");
    ErrorCodeModel E86004 = new ErrorCodeModel(86004, "修改产品失败：该行不存在");
    ErrorCodeModel E86005 = new ErrorCodeModel(86005, "修改失败：产品【{0}】已入库数量 > 0");
    ErrorCodeModel E86006 = new ErrorCodeModel(86006, "修改失败：产品【{0}】已存在赠品入库");
    ErrorCodeModel E86007 = new ErrorCodeModel(86007, "修改失败：产品【{0}】已入库或部分入库，不可修改赠品数量");
    ErrorCodeModel E86009 = new ErrorCodeModel(86009, "修改失败：产品【{0}】存在超量入库，建议修改赠品数量");
    ErrorCodeModel E86010 = new ErrorCodeModel(86010, "修改失败：产品【{0}】超量入库，修改后采购数量+赠品数量必须等于已入库数量");
    ErrorCodeModel E86011 = new ErrorCodeModel(86011, "修改失败：产品【{0}】修改后采购数量+赠品数量必须大于等于已入库数量");
    ErrorCodeModel E86012 = new ErrorCodeModel(86012, "修改失败：产品【{0}】存在赠品数量，不允许修改采购数量");
    ErrorCodeModel E86013 = new ErrorCodeModel(86013, "当前订单存在已完成工厂发货单，不可变更");
    ErrorCodeModel E86014 = new ErrorCodeModel(86014, "删除失败：产品【{0}】为销售订单生成，不能删除！");
}
