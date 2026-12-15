package com.huake.erp.model.base.constants;

/**
 * 接口路由配置类
 *
 * @author xiaokang
 * @since 2023-03-01
 */
public final class ApiUrlConstant {


    public static final String APP = "app/";
    /**
     * 账号相关
     */
    public static final String ACCOUNT = "account/";

    /**
     * 系统设置模块
     */
    public static final String SYSTEM = "system/";
    /**
     * app-系统设置模块
     */
    public static final String SYSTEM_APP = APP + SYSTEM;
    /**
     * 用户相关模块
     */
    public static final String USER = "user/";
    /**
     * 用户相关模块
     */
    public static final String APP_USER = APP + USER;
    /**
     * 附件服务模块
     */
    public static final String FILES = "files/";
    /**
     * 邮件服务
     */
    public static final String MAIL = "mail/";
    /**
     * 邮件服务
     */
    public static final String EDM_MAIL = "edm/mail/";

    /**
     * 展会营销
     */
    public static final String MARKETING_EXHIBITION = "/marketing/exhibition";

    /**
     * 邮件服务
     */
    public static final String MAIL_APP = APP + MAIL;

    /**
     * 业务伙伴
     */
    public static final String BP = "bp/";
    /**
     * app-业务伙伴
     */
    public static final String BP_APP = APP + BP;
    /**
     * 客户管理
     */
    public static final String CRM = "crm/";
    /**
     * 客户管理
     */
    public static final String CRM_APP = APP + CRM;
    /**
     * 产品管理
     */
    public static final String PRODUCT = "product/";
    public static final String PRODUCT_APP = APP + PRODUCT;
    /**
     * BOM清单
     */
    public static final String BOM = "bom/";
    /**
     * 公用管理
     */
    public static final String COMMON = "common/";

    /**
     * app客户管理
     */
    public static final String COMMON_APP = APP + COMMON;
    /**
     * 业务中心
     */
    public static final String BIZ = "biz/";
    /**
     * 业务中心
     */
    public static final String BIZ_APP = APP + BIZ;
    /**
     * 期初数据
     */
    public static final String INITIAL = "initial/";

    /**
     * 业务中心
     */
    public static final String WORKFLOW = "workflow/";

    /**
     * 业务中心 app端
     */
    public static final String WORKFLOW_APP = APP + WORKFLOW;
    /**
     * 仓储中心
     */
    public static final String WMS = "wms/";
    /**
     * 移动端-仓储中心
     */
    public static final String WMS_APP = APP + WMS;
    /**
     * 财务管理
     */
    public static final String FMS = "fms/";
    /**
     * 生产管理
     */
    public static final String PM = "pm/";
    /**
     * 工作台
     */
    public static final String WORK_BENCH = "work/";
    /**
     * app工作台
     */
    public static final String WORK_BENCH_APP = APP + WORK_BENCH;
    /**
     * 协同办公
     */
    public static final String CO = "co/";
    /**
     * 人力资源
     */
    public static final String HR = "hr/";
    /**
     * 系统页眉
     */
    public static final String HEADER = "header/";
    /**
     * 消息
     */
    public static final String MESSAGE = "message/";
    /**
     * app - 消息
     */
    public static final String MESSAGE_APP = APP + MESSAGE;
    /**
     * 数据管家
     */
    public static final String REPORT = "report/";
    /**
     * 周期组件
     */
    public static final String SCHEDULE = "schedule/";

    /**
     * 询盘管理
     */
    public static final String EDM_ENQUIRY = "edm/bom/enquiry/";
    /**
     * 运营相关
     */
    public static final String OPS = "ops/";

    /**
     * 商机线索 boClueBase
     */
    public static final String BO_CLUE = "bo/clue/";

    /**
     * 沟通板块
     */
    public static final String CHAT = "chat/";

    /**
     * 跟单配置
     */
    public static final String FOLLOWER = "follower/";
    /**
     * 制单配置
     */
    public static final String PREPARED = "prepared/";

    /**
     * 自定义表单
     */
    public static final String FORM = "form/";

    /**
     * 用户相关模块
     */
    public static final String WE_COM = "wecom/";

    /**
     * 广告管理
     */
    public static final String AD = "ad/";

    /**
     * 资产管理
     */
    public static final String ASSET = "asset/";

    private ApiUrlConstant() {
    }
}
