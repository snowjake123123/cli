package com.huake.erp.crm.constants;

public class CrmConstant {
    /**
     * 默认客户邮箱关联表名
     */
    public static final String DEFAULT_CRM_MAIL_TABLE_NAME = "crm_mail_relation";

    /**
     * 同步邮件-私海客户列表按钮权限码
     */
    public static final String MAIL_SYNC_PERMISSION_PRIVATE = "crm:private:mail:sync";

    /**
     * 同步邮件-公海客户列表按钮权限码
     */
    public static final String MAIL_SYNC_PERMISSION_OPEN = "crm:open:mail:sync";

    /**
     * 同步邮件场景-私海客户列表
     */
    public static final String MAIL_SYNC_SCENE_PRIVATE = "private";

    /**
     * 同步邮件场景-公海客户列表
     */
    public static final String MAIL_SYNC_SCENE_OPEN = "open";

    /**
     * 同步邮件范围-按当前列表条件命中的全部客户
     */
    public static final String MAIL_SYNC_SCOPE_ALL = "all";

    /**
     * 同步邮件范围-仅已勾选客户
     */
    public static final String MAIL_SYNC_SCOPE_SELECTED = "selected";

    /**
     * 同步邮件任务状态-执行中
     */
    public static final String MAIL_SYNC_STATUS_RUNNING = "RUNNING";

    /**
     * 同步邮件任务状态-执行成功
     */
    public static final String MAIL_SYNC_STATUS_SUCCESS = "SUCCESS";

    /**
     * 同步邮件任务状态-执行失败
     */
    public static final String MAIL_SYNC_STATUS_FAILED = "FAILED";

    /**
     * 同步邮件任务互斥锁（组织维度，任务结束即释放）
     */
    public static final String MAIL_SYNC_TASK_LOCK_KEY_PREFIX = "crm:mail:sync:lock:";

    /**
     * 同步邮件任务信息（组织维度，保留一段时间供前端查询结果）
     */
    public static final String MAIL_SYNC_TASK_KEY_PREFIX = "crm:mail:sync:task:";

    /**
     * 同步邮件任务互斥锁/任务信息缓存时长（秒）：24 小时，覆盖大批量客户的长耗时任务
     */
    public static final long MAIL_SYNC_TASK_EXPIRE_SECONDS = 86400L;

    /**
     * 同步邮件批次大小：每次批量读取的联系人/客户数量
     */
    public static final int MAIL_SYNC_BATCH_SIZE = 200;

    /**
     * 同步邮件-单客户邮件量阈值，超过后按单客户走分页保护（分页大小固定 1000）
     */
    public static final int MAIL_SYNC_MAIL_PAGE_SIZE = 1000;

    /**
     * 同步邮件-预估耗时基准：每分钟处理的客户数
     */
    public static final int MAIL_SYNC_CUSTOMERS_PER_MINUTE = 100;

    /**
     * 同步邮件-无匹配数据提示
     */
    public static final String MAIL_SYNC_NO_MATCH_MESSAGE = "未匹配到需要同步的邮件关联，新增 0 条";

    /**
     * 同步邮件-任务完成提示
     */
    public static final String MAIL_SYNC_FINISH_MESSAGE = "同步完成";
}
