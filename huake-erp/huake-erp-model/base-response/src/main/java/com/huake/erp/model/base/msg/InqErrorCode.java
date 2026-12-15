package com.huake.erp.model.base.msg;


import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 系统设置错误码 92000-94000
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/inq.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/inq_en.properties
 *
 * @author xiaokang
 * @since 2022-12-06
 */
public interface InqErrorCode extends BaseErrorCode {

    ErrorCodeModel E92000 = new ErrorCodeModel(92000, "销售询价单不存在");
    ErrorCodeModel E92001 = new ErrorCodeModel(92001, "报价信息不存在");
    ErrorCodeModel E92002 = new ErrorCodeModel(92002, "请先关联供货商");
    ErrorCodeModel E92003 = new ErrorCodeModel(92003, "采购询价单不存在");
    ErrorCodeModel E92004 = new ErrorCodeModel(92004, "存在询价产品已失效或已删除,请刷新页面后重试");
    ErrorCodeModel E92005 = new ErrorCodeModel(92005, "您没有权限进行分配");
    ErrorCodeModel E92006 = new ErrorCodeModel(92006, "请选择要分配的产品");
    ErrorCodeModel E92007 = new ErrorCodeModel(92007, "已过滤失效产品");
    ErrorCodeModel E92008 = new ErrorCodeModel(92008, "您没有权限修改参与人");
    ErrorCodeModel E92009 = new ErrorCodeModel(92009, "销售询价单参与人不能为空");
    ErrorCodeModel E92010 = new ErrorCodeModel(92010, "您没有权限");
    ErrorCodeModel E92011 = new ErrorCodeModel(92011, "当前产品已失效或已删除");
    ErrorCodeModel E92012 = new ErrorCodeModel(92012, "报价信息已删除");
    ErrorCodeModel E92013 = new ErrorCodeModel(92013, "推荐产品已删除");
    ErrorCodeModel E92014 = new ErrorCodeModel(92014, "当前单据已完成不可操作");
    ErrorCodeModel E92015 = new ErrorCodeModel(92015, "没有操作权限");
    ErrorCodeModel E92016 = new ErrorCodeModel(92016, "缺少客户信息");
    ErrorCodeModel E92017 = new ErrorCodeModel(92017, "缺少询价产品");
    ErrorCodeModel E92018 = new ErrorCodeModel(92018, "缺少询价产品名称");
    ErrorCodeModel E92019 = new ErrorCodeModel(92019, "缺少询价产品数量");
    ErrorCodeModel E92020 = new ErrorCodeModel(92020, "缺少询价产品单位");
    // 快捷建档相关错误码
    ErrorCodeModel E92021 = new ErrorCodeModel(92021, "产品不存在");
    ErrorCodeModel E92022 = new ErrorCodeModel(92022, "产品已下架或在回收站，无法引用");
    ErrorCodeModel E92023 = new ErrorCodeModel(92023, "此产品与当前询价单中的其他产品信息重复");
    ErrorCodeModel E92024 = new ErrorCodeModel(92024, "产品已存在但已下架，无法建档");
    ErrorCodeModel E92025 = new ErrorCodeModel(92025, "产品已存在但在回收站中，无法建档");
    ErrorCodeModel E92026 = new ErrorCodeModel(92026, "当前产品疑似与产品档案信息重复，是否直接引用");
    ErrorCodeModel E92027 = new ErrorCodeModel(92027, "建档成功");

    ErrorCodeModel E92050 = new ErrorCodeModel(92050, "您没有权限报价");
    ErrorCodeModel E92051 = new ErrorCodeModel(92051, "报价失败：请选择您要报价的产品");
    ErrorCodeModel E92052 = new ErrorCodeModel(92052, "所选的产品您暂无权限或已失效");
    ErrorCodeModel E92053 = new ErrorCodeModel(92053, "所选的产品数据已被更新，请刷新后重新报价");
    ErrorCodeModel E92054 = new ErrorCodeModel(92054, "推荐产品已删除");
    ErrorCodeModel E92055 = new ErrorCodeModel(92055, "您暂无权限查看该单据");
    ErrorCodeModel E92056 = new ErrorCodeModel(92056, "无权限修改字段：{0},原因如下：{1}");
    ErrorCodeModel E92057 = new ErrorCodeModel(92057, "暂未实现该业务类型的字段保存：{0}");
    ErrorCodeModel E92058 = new ErrorCodeModel(92058, "字段保存失败，请检查参数");
    ErrorCodeModel E92059 = new ErrorCodeModel(92059, "该供货商已存在相同数量和单位的报价");
    ErrorCodeModel E92060 = new ErrorCodeModel(92060, "推荐产品与当前产品重复");
    ErrorCodeModel E92061 = new ErrorCodeModel(92061, "当前产品已推荐此产品");
    ErrorCodeModel E92062 = new ErrorCodeModel(92062, "包装信息不存在");

    // 65 - 90
    ErrorCodeModel E92068 = new ErrorCodeModel(92068, "存在已失效产品报价信息,不能删除");
    ErrorCodeModel E92069 = new ErrorCodeModel(92069, "已存在相同的询价产品");
    ErrorCodeModel E92070 = new ErrorCodeModel(92070, "存在未知的销售询价单,请刷新页面重试");
    ErrorCodeModel E92071 = new ErrorCodeModel(92071, "销售询价单产品已不存在,请刷新页面重试");
    ErrorCodeModel E92072 = new ErrorCodeModel(92072, "迁移后的数据不允许操作");
    ErrorCodeModel E92073 = new ErrorCodeModel(92073, "仅询价人及上级、创建人及上级可操作");
    ErrorCodeModel E92074 = new ErrorCodeModel(92074, "询价产品已发生变更,请重试");
    ErrorCodeModel E92075 = new ErrorCodeModel(92075, "仅可删除咨询中且未报价的单据");
    ErrorCodeModel E92076 = new ErrorCodeModel(92076, "当前产品所属单位数量已不存在,请刷新页面重试");
    ErrorCodeModel E92077 = new ErrorCodeModel(92077, "非同一产品的商品单位,不能删除");
    ErrorCodeModel E92078 = new ErrorCodeModel(92078, "只有咨询中的单据可编辑");
    ErrorCodeModel E92079 = new ErrorCodeModel(92079, "销售询价单询价之后,参与人不能为空");
    ErrorCodeModel E92080 = new ErrorCodeModel(92080, "当前产品下已存在相同数量以及计量单位的信息,不能重复添加");

    // 生成报价单校验相关错误码
    ErrorCodeModel E92081 = new ErrorCodeModel(92081, "当前询价单暂无供应商报价，待采购报价后再生成");
    ErrorCodeModel E92082 = new ErrorCodeModel(92082, "产品未建档，请建档后再生成");
    ErrorCodeModel E92083 = new ErrorCodeModel(92083, "仅销售询价人及其上级可进行此项操作");

    // APP保存校验相关错误码
    ErrorCodeModel E92084 = new ErrorCodeModel(92084, "修改报价信息入参错误");
    ErrorCodeModel E92085 = new ErrorCodeModel(92085, "新增报价信息入参错误");
    ErrorCodeModel E92086 = new ErrorCodeModel(92086, "修改推荐产品报价信息入参错误");
    ErrorCodeModel E92087 = new ErrorCodeModel(92087, "新增推荐产品报价信息入参错误");
    ErrorCodeModel E92088 = new ErrorCodeModel(92088, "存在报价信息已删除");

    /**
     * 该操作仅支持手动新增单，请使用对应的保存入口。
     */
    ErrorCodeModel E92089 = new ErrorCodeModel(92089, "该操作仅支持手动新增单，请使用对应的保存入口");

    /**
     * 合并方向、来源或制单人不符合要求。
     */
    ErrorCodeModel E92090 = new ErrorCodeModel(92090, "合并方向、来源或制单人不符合要求");

    /**
     * 单据为空或没有可以迁入的产品资料。
     */
    ErrorCodeModel E92091 = new ErrorCodeModel(92091, "单据为空或没有可以迁入的产品资料");

    /**
     * 预览已失效，请重新预览并确认。
     */
    ErrorCodeModel E92092 = new ErrorCodeModel(92092, "预览已失效，请重新预览并确认");

    /**
     * 相同请求标识不能用于不同操作或参数。
     */
    ErrorCodeModel E92093 = new ErrorCodeModel(92093, "相同请求标识不能用于不同操作或参数");

    /**
     * 合并产品中存在已下架或已禁用的供货商，无法合并，请检查并处理后重试。。
     */
    ErrorCodeModel E92094 = new ErrorCodeModel(92094, "合并产品中存在已下架或已禁用的供货商，无法合并，请检查并处理后重试。");

    /**
     * 产品已被销售修改、采纳或转换，请刷新后重选。
     */
    ErrorCodeModel E92095 = new ErrorCodeModel(92095, "产品已被销售修改、采纳或转换，请刷新后重选");

    /**
     * 备注累计超过允许长度，请缩短后重试。
     */
    ErrorCodeModel E92096 = new ErrorCodeModel(92096, "备注累计超过允许长度，请缩短后重试");

    /**
     * 询价资料存在冲突，请检查处理后重试。
     */
    ErrorCodeModel E92097 = new ErrorCodeModel(92097, "询价资料存在冲突，请检查处理后重试");

    /**
     * 询价资料已变更，请刷新后重新操作。
     */
    ErrorCodeModel E92098 = new ErrorCodeModel(92098, "询价资料已变更，请刷新后重新操作");

    /**
     * 产品、SKU、包装或附件的归属不正确。
     */
    ErrorCodeModel E92099 = new ErrorCodeModel(92099, "产品、SKU、包装或附件的归属不正确");

    /**
     * 请求参数不正确，请检查后重试。
     */
    ErrorCodeModel E92100 = new ErrorCodeModel(92100, "请求参数不正确，请检查后重试");

    /**
     * 预览服务暂不可用，请稍后重试。
     */
    ErrorCodeModel E92101 = new ErrorCodeModel(92101, "预览服务暂不可用，请稍后重试");

    /**
     * 指定的制单人无效，须为当前组织的启用用户。
     */
    ErrorCodeModel E92102 = new ErrorCodeModel(92102, "制单人必须是当前组织的启用用户，请重新选择");

    /**
     * 合并销售生成单仅允许参与人及其上级操作。
     */
    ErrorCodeModel E92103 = new ErrorCodeModel(92103, "仅参与人以及上级可以合并");

    /**
     * 合并手动新增单仅允许制单人及其上级操作。
     */
    ErrorCodeModel E92104 = new ErrorCodeModel(92104, "仅制单人以及上级可以合并");

    /**
     * 合并产品已询价，候选状态已过期。
     */
    ErrorCodeModel E92105 = new ErrorCodeModel(92105, "产品状态已变化，请刷新后重试");

    /**
     * 合并产品在保留单据中存在多条有效匹配记录，报价归属不明确。
     */
    ErrorCodeModel E92106 = new ErrorCodeModel(92106, "部分产品在保留单据中有多条匹配记录，无法确定报价归属，本次合并未完成。");

    /**
     * 手动新增单制单人仅允许本人及递归下级。
     */
    ErrorCodeModel E92107 = new ErrorCodeModel(92107, "制单人仅可选择本人及下级，请重新选择");

}
