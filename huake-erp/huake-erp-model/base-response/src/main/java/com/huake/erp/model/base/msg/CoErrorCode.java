package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 协同办公（71000 ~ 71999）
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/co.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/co_en.properties
 *
 * @author heyangyanbg
 * @version 1.0
 * @since 2023-06-29
 */

public interface CoErrorCode extends BaseErrorCode {

    /**
     * 我的文档分类 （71000 ~ 71099）
     */
    ErrorCodeModel CO_CATEGORY_PARENT_NOT_EXISTS = new ErrorCodeModel(71000, "父级文档分类不存在");
    ErrorCodeModel CO_CATEGORY_NAME_REPEAT = new ErrorCodeModel(71001, "存在重复的文档分类");
    ErrorCodeModel CO_CATEGORY_SUPERIOR_THREE = new ErrorCodeModel(71002, "文档分类层级不能超过3级");
    ErrorCodeModel CO_CATEGORY_NOT_EXISTS = new ErrorCodeModel(71004, "文档分类不存在");
    ErrorCodeModel CO_CATEGORY_PARENT_NOT_SELF = new ErrorCodeModel(71005, "父级分类不能是自己或自己的下级分类");
    ErrorCodeModel CO_CATEGORY_EXISTS_DOCUMENT_NOT_DELETE = new ErrorCodeModel(71006, "删除的文档分类中含有文档信息，不能删除");
    ErrorCodeModel CO_CATEGORY_EXISTS_CHILD_CATEGORY_NOT_DELETE = new ErrorCodeModel(71007, "删除的文档分类中含有子分类，不能删除");
    ErrorCodeModel CO_CATEGORY_EXISTS_UNKNOWN_CATEGORY_NOT_DELETE = new ErrorCodeModel(71008, "存在未知的分类，不能删除");
    ErrorCodeModel CO_CATEGORY_DELETE_NOT_SORT = new ErrorCodeModel(71009, "存在被删除的文档分类,请刷新后再排序");
    ErrorCodeModel CO_CATEGORY_DUPLICATE_NAME_NOT_SORT = new ErrorCodeModel(71011, "操作失败,%s下已存在相同名称的文档分类,不允许排序");

    /**
     * 我的文档 (71100 ~ 71199)
     */
    ErrorCodeModel CO_DOCUMENT_NOT_EXISTS = new ErrorCodeModel(71100, "文档不存在");
    ErrorCodeModel CO_DOCUMENT_RECYCLE_NOT_EXISTS = new ErrorCodeModel(71101, "被删除的文档不存在");
    ErrorCodeModel CO_DOCUMENT_SELF_NOT_DELETE = new ErrorCodeModel(71103, "存在非本人的文档，不能删除");
    ErrorCodeModel CO_DOCUMENT_SELF_NOT_MODIFY = new ErrorCodeModel(71104, "非本人的文档，不能修改");
    ErrorCodeModel CO_DOCUMENT_SELF_NOT_RECYCLE = new ErrorCodeModel(71105, "非本人的文档，不能清空回收站文档");
    ErrorCodeModel CO_DOCUMENT_SELF_NOT_RECOVERY_RECYCLE = new ErrorCodeModel(71106, "非本人的文档，不能恢复");
    ErrorCodeModel CO_DOCUMENT_NAME_EXISTS = new ErrorCodeModel(71107, "同一分类存在重复文件名");
    /**
     * 公共文档分类（71200-71399）
     */
    ErrorCodeModel NO_AUTH_PARENT_CATEGORY = new ErrorCodeModel(71200, "上级分类您无权限，请重新选择");
    ErrorCodeModel DOCUMENT_CATEGORY_NOT_EXISTS = new ErrorCodeModel(71201, "原文档分类已不存在，不可恢复");
    ErrorCodeModel CATEGORY_AUTH_CHANGED = new ErrorCodeModel(71202, "所选分类权限已被改动，请刷新重试");
    ErrorCodeModel CATEGORY_NOT_EXISTS = new ErrorCodeModel(71203, "存在分类已被删除，请刷新重试");
    ErrorCodeModel CURRENT_EXISTS_NO_AUTH_CATEGORY = new ErrorCodeModel(71204, "当前所选分类存在您暂无权限分类，请刷新重试");
    ErrorCodeModel SOURCE_EXISTS_NO_AUTH_CATEGORY = new ErrorCodeModel(71205, "原分类存在您暂无权限分类，请刷新重试");
    ErrorCodeModel CURRENT_SEL_CATEGORY_EXISTS_NOAUTH = new ErrorCodeModel(71206, "当前所选分类存在您暂无权限分类，请刷新重试");
    ErrorCodeModel CURRENT_SEL_CATEGORY_HAVE_NOT_EXISTS = new ErrorCodeModel(71207, "存在所选分类不存在或已被删除，请刷新重试");
    ErrorCodeModel CATEGORY_NOT_AUTH = new ErrorCodeModel(71208, "当前分类您无权限，请重新选择");
    /**
     * 公共文档（71400-71499）
     */
    ErrorCodeModel DOCUMENT_NOT_EXISTS = new ErrorCodeModel(71400, "公共文档不存在");
    ErrorCodeModel DOCUMENT_NO_AUTH = new ErrorCodeModel(71401, "此文档您暂无权限，请刷新重试");
    ErrorCodeModel EXISTS_DOCUMENT_NO_AUTH = new ErrorCodeModel(71402, "存在文档您暂无权限，请刷新重试");
    ErrorCodeModel DOCUMENT_EXISTS_CATEGORY_NO_AUTH = new ErrorCodeModel(71403, "存在所选文档的原分类您暂无权限，请刷新页面");
    ErrorCodeModel CURRENT_SEL_HAVE_DOCUMENT_NOT_EXISTS = new ErrorCodeModel(71404, "存在所选文档不存在或已被删除，请刷新重试");
    /**
     * 会议管理 76000 ~ 76100
     */

    ErrorCodeModel MT_SELECT_DATA_TO_DELETE =
            new ErrorCodeModel(76001, "请选择需要删除的数据！");
    ErrorCodeModel MT_SELECT_DATA_NOT_DELETE =
            new ErrorCodeModel(76002, "所选单据中包含不能删除的数据！");
    ErrorCodeModel MT_SELECT_DATA_NOT_EXIST =
            new ErrorCodeModel(76003, "所选单据不存在或已被删除！");

    ErrorCodeModel MT_ONLY_MODERATOR_CAN_START =
            new ErrorCodeModel(76005, "只有创建人、会议主持人及上级才能开始会议");
    ErrorCodeModel MEETING_CANNOT_CANCELLED =
            new ErrorCodeModel(76006, "该会议不可取消会议！");
    ErrorCodeModel MEETING_CANNOT_ENDED =
            new ErrorCodeModel(76007, "不能结束当前会议！");

    ErrorCodeModel PARTICIPANTS_CANNOT_EMPTY =
            new ErrorCodeModel(76009, "参会人不能为空！");
    ErrorCodeModel DEPARTMENT_CANNOT_EMPTY =
            new ErrorCodeModel(76010, "参会部门不能为空！");
    ErrorCodeModel MT_MODERATOR_INFO_CANNOT_BE_EMPTY =
            new ErrorCodeModel(76011, "主持人信息不能为空！");
    ErrorCodeModel MT_RESERVATION_TIME_CANNOT_EMPTY =
            new ErrorCodeModel(76012, "预约时间不能为空！");
    ErrorCodeModel MT_RESERVATION_LOCATION_CANNOT_EMPTY =
            new ErrorCodeModel(76013, "预约地点信息不能为空！");

    ErrorCodeModel CO_CONFERENCE_IS_CLOSE =
            new ErrorCodeModel(76015, "该会议已关闭或不存在！");

    ErrorCodeModel MT_THEME_CANNOT_BE_EMPTY =
            new ErrorCodeModel(76019, "请填写会议主题！");
    ErrorCodeModel MT_ONLY_MODERATOR_AND_CREATOR_CAN_EDIT =
            new ErrorCodeModel(76022, "只有创建人、会议主持人及上级才能删除！");
    ErrorCodeModel NAME_ALREADY_EXISTS =
            new ErrorCodeModel(76023, "该名称已存在！");
    ErrorCodeModel ONLY_MEETINGS_IN_THE_NOT_STARTED_STATUS_CAN_BE_STARTED = new ErrorCodeModel(76030, "仅未开始状态可以开始会议！");

    /**
     * 任务管理 71500 ~ 71599
     */
    ErrorCodeModel TASK_PARTICIPANTS_NOT_NULL = new ErrorCodeModel(71501, "任务相关人员不可以为空！");
    ErrorCodeModel TASK_MANAGER_NOT_NULL = new ErrorCodeModel(71502, "任务负责人不可以为空！");
    ErrorCodeModel TASK_START_NOT_LT_END_TIME = new ErrorCodeModel(71503, "任务计划开始时间不能大于等于任务计划完成时间！");
    ErrorCodeModel TASK_ESTIMATED_WORK_HOUR = new ErrorCodeModel(71504, "任务预计工时不能小于0.5！");
    ErrorCodeModel TASK_NOT_EXIST = new ErrorCodeModel(71505, "任务不存在！");
    ErrorCodeModel TASK_JOIN_NOT_EXIST = new ErrorCodeModel(71506, "该任务无参与人，不支持下发！");
    ErrorCodeModel TASK_TAG_EXIST = new ErrorCodeModel(71507, "任务标签已存在");
    ErrorCodeModel WORK_TIME_NOT_EXIST = new ErrorCodeModel(71508, "请先配置工作时间的设置!");
    ErrorCodeModel NOT_PERMISSION_DELETE = new ErrorCodeModel(71511, "没有权限删除任务！");
    ErrorCodeModel SUB_TASK_NOT_EXIST = new ErrorCodeModel(71513, "子任务不存在！");
    ErrorCodeModel SUB_TASK_NOT_BIND_PARENT_TASK = new ErrorCodeModel(71514, "子任务不能绑定为父任务！");
    ErrorCodeModel PARENT_TASK_NOT_EXIST = new ErrorCodeModel(71515, "父任务不存在！");
    ErrorCodeModel PARENT_TASK_NOT_BIND_SUB_TASK = new ErrorCodeModel(71516, "父任务不能绑定为子任务！");
    ErrorCodeModel TASK_STATE_NOT_SUPPORT = new ErrorCodeModel(71517, "不支持该状态切换！");
    ErrorCodeModel TASK_TEMPLATE_PARTICIPANTS_NOT_NULL = new ErrorCodeModel(71519, "任务模板相关人员不可以为空！");
    ErrorCodeModel MANAGER_NOT_NULL = new ErrorCodeModel(71520, "负责人不可以为空！");
    ErrorCodeModel TASK_TEMPLATE_NOT_EXIST = new ErrorCodeModel(71521, "任务模板不存在！");
    ErrorCodeModel TASK_TEMPLATE_NOT_PERMISSION_DELETE = new ErrorCodeModel(71522, "没有权限删除任务模板！");
    /**
     * 计划管理 71600 ~ 71699
     */
    ErrorCodeModel PLAN_NOT_EXIST = new ErrorCodeModel(71600, "计划不存在！");
    ErrorCodeModel PLAN_START_NOT_LT_END_TIME = new ErrorCodeModel(71601, "计划开始时间不能大于等于计划完成时间！");
    ErrorCodeModel PLAN_COUNT_ERROR = new ErrorCodeModel(71602, "计划数量统计错误！");
    ErrorCodeModel PARENT_PLAN_NOT_EXIST = new ErrorCodeModel(71603, "父计划不存在！");
    ErrorCodeModel SUB_PLAN_NOT_EXIST = new ErrorCodeModel(71604, "子计划不存在！");
    ErrorCodeModel PARENT_PLAN_NOT_BIND_SUB_PLAN = new ErrorCodeModel(71605, "父计划不能绑定为子计划！");
    ErrorCodeModel SUB_PLAN_NOT_BIND_PARENT_PLAN = new ErrorCodeModel(71606, "子计划不能绑定为父计划！");
    ErrorCodeModel PLAN_KEY_RESULT_WEIGHT_GT_100 = new ErrorCodeModel(71607, "计划关键结果权重不能大于100%！");
    ErrorCodeModel PLAN_KEY_RESULT_PROGRESS_GT_100 = new ErrorCodeModel(71608, "计划关键结果目标进度不能大于100%！");
    ErrorCodeModel PLAN_KEY_RESULT_WEIGHT_SUM_GT_100 = new ErrorCodeModel(71609, "计划关键结果权重总和要为100%！");
    ErrorCodeModel CANCEL_NOT_ALLOW_COOPERATE = new ErrorCodeModel(71610, "已取消计划不能关联其他计划！");
    ErrorCodeModel NOT_ALLOW_COOPERATE_CANCEL = new ErrorCodeModel(71611, "不能关联已取消计划！");
    ErrorCodeModel ONLY_THE_CREATOR_AND_THEIR_SUPERVISOR_CAN_DELETE = new ErrorCodeModel(71612, "仅创建人及上级才能删除！");
    ErrorCodeModel NO_PERMISSION_TO_SWITCH_PLAN_STATUS = new ErrorCodeModel(71613, "无权限切换计划状态！");
    /**
     * co 71700 ~ 71799
     */
    ErrorCodeModel E71700 = new ErrorCodeModel(71700, "关联关系已存在");
    ErrorCodeModel E71701 = new ErrorCodeModel(71701, "只有创建人、会议主持人及直属上级才能编辑！");
    ErrorCodeModel E71702 = new ErrorCodeModel(71702, "只有创建人、会议主持人及直属上级才能取消会议");
    ErrorCodeModel E71703 = new ErrorCodeModel(71703, "只有创建人、会议主持人及直属上级才能结束会议");
    ErrorCodeModel E71704 = new ErrorCodeModel(71704, "评论只有创建者本人可删除");
    ErrorCodeModel E71705 = new ErrorCodeModel(71705, "只有创建人、会议主持人及直属上级才能操作");
    ErrorCodeModel E71706 = new ErrorCodeModel(71706, "文件分类不能为空");
    ErrorCodeModel E71707 = new ErrorCodeModel(71707, "计划负责人不能为空");
    ErrorCodeModel E71708 = new ErrorCodeModel(71708, "计划参与人类型错误");
    ErrorCodeModel E71709 = new ErrorCodeModel(71709, "暂无权限操作");
    ErrorCodeModel E71710 = new ErrorCodeModel(71710, "任务/计划id集合不能为空");

    /**
     * 工作时间 71800 ~ 71899
     */
    ErrorCodeModel WORKING_HOURS_CANNOT_BE_EMPTY = new ErrorCodeModel(71800, "上班时间不能为空！");
    ErrorCodeModel OFF_WORK_TIME_CANNOT_BE_EMPTY = new ErrorCodeModel(71801, "下班时间不能为空！");
    ErrorCodeModel WORKING_HOURS_CANNOT_BE_LATER_THAN_THE_OFF_WORK_TIME = new ErrorCodeModel(71802, "上班时间不能大于下班时间！");
    ErrorCodeModel REST_START_TIME_CANNOT_BE_EMPTY = new ErrorCodeModel(71803, "休息开始时间不能为空！");
    ErrorCodeModel REST_START_TIME_CANNOT_BE_EARLIER_THAN_THE_WORK_END_TIME = new ErrorCodeModel(71804, "休息开始时间不能小于工作结束时间！");
    ErrorCodeModel REST_END_TIME_CANNOT_BE_EMPTY = new ErrorCodeModel(71805, "休息结束时间不能为空！");
    ErrorCodeModel REST_END_TIME_CANNOT_BE_LATER_THAN_THE_WORK_END_TIME = new ErrorCodeModel(71806, "休息结束时间不能大于工作结束时间！");
    ErrorCodeModel REST_START_TIME_CANNOT_BE_LATER_THAN_THE_REST_END_TIME = new ErrorCodeModel(71807, "休息开始时间不能大于休息结束时间！");

    /**
     * 空方法
     */
    void empty();


}

