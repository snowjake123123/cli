package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 流程中心错误发码 1001～4999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/pcs.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/pcs_en.properties
 *
 * @author kimi
 * @since 2025-09-24
 **/

public interface PcsErrorCode extends BaseErrorCode {

    /**
     * 数据库新增操作失败
     */
    ErrorCodeModel E1001 = new ErrorCodeModel(1001, "数据库新增操作失败");
    /**
     * 用户不存在
     */
    ErrorCodeModel E1002 = new ErrorCodeModel(1002, "用户不存在");
    /**
     * 该单据已提交过,不可重复提交
     */
    ErrorCodeModel E1003 = new ErrorCodeModel(1003, "该单据已提交过,不可重复提交");

    ErrorCodeModel E1011 = new ErrorCodeModel(1011, "流程解析失败");
    ErrorCodeModel E1012 = new ErrorCodeModel(1012, "流程节点部署失败");
    ErrorCodeModel E1013 = new ErrorCodeModel(1013, "流程路由部署失败");
    ErrorCodeModel E1014 = new ErrorCodeModel(1014, "流程变量部署失败");
    ErrorCodeModel E1015 = new ErrorCodeModel(1015, "流程模型保存失败");
    ErrorCodeModel E1016 = new ErrorCodeModel(1016, "流程模型已存在运行历史,不能删除");
    ErrorCodeModel E1017 = new ErrorCodeModel(1017, "该单据已存在绑定流程,不能重复绑定,请修改");
    ErrorCodeModel E1018 = new ErrorCodeModel(1018, "流程模型不存在,请刷新页面重试");


    ErrorCodeModel E1021 = new ErrorCodeModel(1021, "校验不通过:流不能为空");
    ErrorCodeModel E1022 = new ErrorCodeModel(1022, "校验不通过:流变量不能为空");
    ErrorCodeModel E1023 = new ErrorCodeModel(1023, "校验不通过:存在Null节点");
    ErrorCodeModel E1024 = new ErrorCodeModel(1024, "校验不通过:请检查开始/结束节点,必须存在且唯一");
    ErrorCodeModel E1025 = new ErrorCodeModel(1025, "校验不通过:请检查是否存在独立的节点");
    ErrorCodeModel E1026 = new ErrorCodeModel(1026, "校验不通过:请检查节点审核人,规则:1、审核人不能为空,2、会签/或签时,审核人最少为2个");
    ErrorCodeModel E1027 = new ErrorCodeModel(1027, "校验不通过:开始节点之后第一个节点必须为用户节点,且参与人必须是发起人");
    ErrorCodeModel E1031 = new ErrorCodeModel(1031, "校验不通过:排他网关至少需要2条分支");
    ErrorCodeModel E1032 = new ErrorCodeModel(1032, "校验不通过:并行网关存在时至少需要2个");
    ErrorCodeModel E1033 = new ErrorCodeModel(1033, "校验不通过:并行分发网关至少需要2条分支");
    ErrorCodeModel E1034 = new ErrorCodeModel(1034, "校验不通过:并行汇集网关至少需要2条入口流,且出口流为1条");
    ErrorCodeModel E1035 = new ErrorCodeModel(1035, "审批失败");
    ErrorCodeModel E1036 = new ErrorCodeModel(1036, "转交失败");
    ErrorCodeModel E1037 = new ErrorCodeModel(1037, "催办失败");


    ErrorCodeModel E1131 = new ErrorCodeModel(1131, "当前用户不存在反审核任务");
    /**
     * 前置触发器执行异常,请联系管理员
     */
    ErrorCodeModel E2101 = new ErrorCodeModel(2101, "前置触发器执行异常,请联系管理员");
    /**
     * 后置触发器执行异常,请联系管理员
     */
    ErrorCodeModel E2111 = new ErrorCodeModel(2111, "后置触发器执行异常,请联系管理员");
    /**
     * 流程结束触发器执行异常,请联系管理员
     */
    ErrorCodeModel E2112 = new ErrorCodeModel(2112, "流程结束触发器执行异常,请联系管理员");
    ErrorCodeModel E2113 = new ErrorCodeModel(2113, "流程驳回触发器执行异常,请联系管理员");
    ErrorCodeModel E2114 = new ErrorCodeModel(2114, "流程取消触发器执行异常,请联系管理员");
    /**
     * 拦截器执行异常,请联系管理员
     */
    ErrorCodeModel E2121 = new ErrorCodeModel(2121, "拦截器执行异常,请联系管理员");
    ErrorCodeModel E2122 = new ErrorCodeModel(2122, "拦截器执行异常,拦截方法参数超出表单参数");

    ErrorCodeModel E2123 = new ErrorCodeModel(2123, "触发器执行异常 = new ErrorCodeModel(Method Not Found);请联系管理员");

    ErrorCodeModel E3101 = new ErrorCodeModel(3101, "流程执行异常,下个节点找不到可用审核人,请联系管理员");


    /**
     * 内置流程提示
     */
    ErrorCodeModel E4100 = new ErrorCodeModel(4100, "内置的流程不允许修改");
    ErrorCodeModel E4101 = new ErrorCodeModel(4101, "内置的流程不允许删除");

    ErrorCodeModel E4200 = new ErrorCodeModel(4200, "流程参数不能为空");
    ErrorCodeModel E4201 = new ErrorCodeModel(4201, "开启审核流程时,需存在已部署的流程");
    ErrorCodeModel E4202 = new ErrorCodeModel(4202, "流程参数错误");
    ErrorCodeModel E4203 = new ErrorCodeModel(4203, "审批流程未部署，请联系管理员处理！");
    ErrorCodeModel E4204 = new ErrorCodeModel(4204, "非法操作");
    ErrorCodeModel E4205 = new ErrorCodeModel(4205, "流程已结束");
    ErrorCodeModel E4206 = new ErrorCodeModel(4206, "无审核权限");
    ErrorCodeModel E4207 = new ErrorCodeModel(4207, "流程节点不存在");
    ErrorCodeModel E4208 = new ErrorCodeModel(4208, "流程待办节点不存在");
    ErrorCodeModel E4209 = new ErrorCodeModel(4209, "当前流程无法继续流转，请联系管理员修改审批流！");
    ErrorCodeModel E4210 = new ErrorCodeModel(4210, "转交人不能是自己");
    ErrorCodeModel E4211 = new ErrorCodeModel(4211, "转交人不能是发起人");
    ErrorCodeModel E4212 = new ErrorCodeModel(4212, "该业务单号查询出多运行实例");
    ErrorCodeModel E4213 = new ErrorCodeModel(4213, "触发器执行出错: 找不到执行方法");
    ErrorCodeModel E4214 = new ErrorCodeModel(4214, "触发器执行出错: formId不能为null");
    ErrorCodeModel E4215 = new ErrorCodeModel(4215, "触发器执行出错: 返回值不能为null[{}.{}]");

    ErrorCodeModel E4216 = new ErrorCodeModel(4216, "总经理未设置，无法部署");
    ErrorCodeModel E4217 = new ErrorCodeModel(4217, "用户不存在，无法部署");
    ErrorCodeModel E4218 = new ErrorCodeModel(4218, "{0}用户[{1}]已被禁用，无法部署");
    ErrorCodeModel E4219 = new ErrorCodeModel(4219, "流程已不存在,请刷新重试");
    ErrorCodeModel E4221 = new ErrorCodeModel(4221, "同一触发器最大数量不能超过10");
    ErrorCodeModel E4222 = new ErrorCodeModel(4222, "流程图解析出错，请检查");
    ErrorCodeModel E4223 = new ErrorCodeModel(4223, "流程节点参数有误");
    ErrorCodeModel E4224 = new ErrorCodeModel(4224, "事件参数错误: 找不到Bean");
    ErrorCodeModel E4225 = new ErrorCodeModel(4225, "事件参数错误: 找不到方法");
    ErrorCodeModel E4226 = new ErrorCodeModel(4226, "审批流程部署数据缺失，请重新部署该审批流后再发起审批！");


    /**
     * 空方法
     */
    @Override
    void empty();


}

