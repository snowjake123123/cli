package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 财务管理错误码（72000 ~ 72999）
 * 通用错误码名称以 HR 开头,各模块以模块名称开头,不同单词以下划线分隔
 * 尽量见名知意,不要在乎长短,避免含糊不清
 * 能用通用错误码尽量避免重复创建意思相近的错误信息
 * <p>
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/hr.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/hr_en.properties
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-04
 */
public interface HrErrorCode extends BaseErrorCode {

    /**
     * 人力资源模块通用错误码 （72000 ~ 72049）
     */
    ErrorCodeModel HR_SELECTED_BILL_NOT_EXIST = new ErrorCodeModel(72001, "所选单据不存在或已被删除!");
    ErrorCodeModel HR_FAIL_TO_DELETE = new ErrorCodeModel(72002, "删除失败或所选数据已被删除!");
    ErrorCodeModel HR_DATA_ALREADY_EXISTS = new ErrorCodeModel(72003, "数据已存在!");
    ErrorCodeModel HR_SELECTED_BILL_CANNOT_UPDATE = new ErrorCodeModel(72004, "所选单据不允许修改!");
    ErrorCodeModel HR_CAN_ONLY_MODIFY_YOUR_OWN_DOC = new ErrorCodeModel(72005, "仅可以修改自己的数据");
    ErrorCodeModel PLEASE_SELECT_THE_DATA_TO_OPERATE = new ErrorCodeModel(72007, "请选择想要操作的数据!");
    ErrorCodeModel APPROVAL_CANNOT_INITIATED_IF_APPROVAL_IS_NOT_ENABLED = new ErrorCodeModel(72008, "未开启审批不允许发起审批!");

    /**
     * 绩效管理 分类  72050 ~ 72099
     */
    ErrorCodeModel HR_PERF_INDICATOR_CATEGORY_DUPLICATE_NAME = new ErrorCodeModel(72050, "分类名称重复了!");
    ErrorCodeModel HR_PERF_INDICATOR_CATEGORY_PARENT_NOT_EXISTS = new ErrorCodeModel(72051, "父节点不存在!");
    ErrorCodeModel HR_PERF_INDICATOR_CATEGORY_SUPERIOR_THREE = new ErrorCodeModel(72052, "层级不能超过3级!");
    ErrorCodeModel HR_PERF_INDICATOR_CATEGORY_NOT_EXISTS = new ErrorCodeModel(72053, "分类被删除了!");
    ErrorCodeModel HR_PERF_INDICATOR_CATEGORY_QUOTE_NOT_DEL = new ErrorCodeModel(72054, "存在被指标引用的分类信息,不能删除!");

    /**
     * 绩效指标 72100 ~ 72149
     */
    ErrorCodeModel HR_PERF_INDICATOR_NOT_EXISTS = new ErrorCodeModel(72100, "指标不存在!");

    /**
     * 绩效设置 72150 ~ 72199
     */
    ErrorCodeModel HR_PERF_SETTING_FIVE_SCORE = new ErrorCodeModel(72150, "开启5分制时,分制分数必须是5分!");
    ErrorCodeModel HR_PERF_SETTING_SCORE_RATIO_ERROR = new ErrorCodeModel(72151, "评分占比总数需等于100!");
    ErrorCodeModel HR_PERF_SETTING_AUGMENTED_ENTRY_CANNOT_GREATER_SCORE_SETTING = new ErrorCodeModel(72152, "增分项分值仅可输入大于0小于等于考核分值的数字");
    ErrorCodeModel HR_PERF_SETTING_DEDUCTION_CANNOT_GREATER_SCORE_SETTING = new ErrorCodeModel(72153, "减分项分值仅可输入大于0小于等于考核分值的数字");
    ErrorCodeModel HR_PERF_SETTING_DIRECT_SUPERVISOR_SOLE_ERROR = new ErrorCodeModel(72154, "直属主管唯只能设置一个!");
    ErrorCodeModel HR_PERF_SETTING_BELONG_SUPERVISOR_ONLY_ERROR = new ErrorCodeModel(72155, "分属主管唯只能设置一个!");
    ErrorCodeModel HR_PERF_SETTING_SET_FIRST = new ErrorCodeModel(72156, "请先配置绩效设置数据!");

    /**
     * 绩效方案 72200 ~ 72249
     */
    ErrorCodeModel EXAM_CONTENT_INFO_EMPTY = new ErrorCodeModel(72201, "考核内容为空!");
    ErrorCodeModel EXAMINE_RULE_EXCEPTION = new ErrorCodeModel(72202, "考核规则类型异常,请联系管理员!");
    ErrorCodeModel INVALID_WEIGHT_VALUE = new ErrorCodeModel(72203, "非法的权重值!");
    ErrorCodeModel INVALID_SCORE_VALUE = new ErrorCodeModel(72204, "非法的分值!");
    ErrorCodeModel NO_SUBMISSION_ALLOWED_WITHOUT_APPROVAL = new ErrorCodeModel(72205, "审批未通过不允许提交!");
    ErrorCodeModel APPROVAL_FUNCTION_DISABLED = new ErrorCodeModel(72206, "未开启审批不允许发起审核!");

    /**
     * 绩效评估  72250 ~ 72299
     */
    ErrorCodeModel HR_PERF_EVALUATION_NOT_EXISTS = new ErrorCodeModel(72250, "绩效评估不存在!");
    ErrorCodeModel HR_PERF_EVALUATION_NOT_AUTH = new ErrorCodeModel(72251, "仅评分人可以评分!");
    ErrorCodeModel HR_PERF_EVALUATION_DATA_ERROR = new ErrorCodeModel(72252, "数据异常,联系管理员!");
    ErrorCodeModel HR_PERF_EVALUATION_MARK_ERROR = new ErrorCodeModel(72253, "评分异常,打分数据不能大于绩效设置分制设置!");
    ErrorCodeModel HR_PERF_EVALUATION_SCORE_ERROR = new ErrorCodeModel(72254, "评分异常,打分数据不能大于考核项最大分!");
    ErrorCodeModel HR_PERF_EVALUATION_STATUS_ERROR = new ErrorCodeModel(72255, "所选绩效不允许评分!");
    ErrorCodeModel HR_PERF_EVALUATION_INSUFFICIENT_ASSESSMENT = new ErrorCodeModel(72256, "考核项不全,请返回重试!");
    ErrorCodeModel HR_PERF_SCORE_ADD_EXCEED_MAXIMUM = new ErrorCodeModel(72257, "增分项超过最大限度,请重试!");
    ErrorCodeModel HR_PERF_SCORE_SUBTRACT_EXCEED_MAXIMUM = new ErrorCodeModel(72258, "减分项超过最大限度,请重试!");
    ErrorCodeModel HR_PERF_SCORE_ADD_NOT_ZERO = new ErrorCodeModel(72259, "增分项不能为0");
    ErrorCodeModel HR_PERF_SCORE_SUBTRACT_NOT_ZERO = new ErrorCodeModel(72260, "减分项不能为0");
    ErrorCodeModel HR_PERF_SCORE_MARK_DATE_LIMIT = new ErrorCodeModel(72261, "绩效评分期限已过");
    ErrorCodeModel HR_PERF_EVALUATION_STATUS_CANCEL_ERROR = new ErrorCodeModel(72262, "此绩效评估已被作废,评估已终止");
    ErrorCodeModel HR_PERF_EVALUATION_CANNOT_SCORE_ERROR = new ErrorCodeModel(72263, "当前评分人不能进行增减分项");


    ErrorCodeModel HR_PERF_EVALUATION_TIP_1 = new ErrorCodeModel(72267, "特权用户已变更,您已不是特权用户");
    ErrorCodeModel HR_PERF_EVALUATION_TIP_2 = new ErrorCodeModel(72268, "当前绩效评估已作废,不可再评分");
    ErrorCodeModel HR_PERF_EVALUATION_TIP_3 = new ErrorCodeModel(72269, "当前绩效评估已归档,不可再评分");
    ErrorCodeModel HR_PERF_EVALUATION_TIP_4 = new ErrorCodeModel(72270, "绩效已评分无需再评分");
    ErrorCodeModel HR_PERF_EVALUATION_TIP_5 = new ErrorCodeModel(72274, "只有当前绩效评估的特权用户才能评分");
    ErrorCodeModel HR_PERF_EVALUATION_TIP_6 = new ErrorCodeModel(72275, "仅被考核人自己可以确认");
    ErrorCodeModel HR_PERF_EVALUATION_TIP_7 = new ErrorCodeModel(72276, "仅可确认已评估的绩效");
    ErrorCodeModel HR_PERF_EVALUATION_TIP_8 = new ErrorCodeModel(72277, "仅可归档已评估或已确认的绩效");
    ErrorCodeModel HR_PERF_EVALUATION_TIP_9 = new ErrorCodeModel(72278, "仅特权用户、方案创建人及上级可删除已作废的绩效");
    ErrorCodeModel HR_PERF_EVALUATION_TIP_10 = new ErrorCodeModel(72281, "仅评分人可以评分");
    ErrorCodeModel HR_PERF_EVALUATION_TIP_11 = new ErrorCodeModel(72282, "仅特权用户、方案创建人及上级可作废未评估、评估中的绩效");
    ErrorCodeModel HR_PERF_EVALUATION_TIP_12 = new ErrorCodeModel(72285, "存在已删除的绩效评估,请刷新页面重试");

    /**
     * 绩效评估  72300 ~ 72349
     */
    ErrorCodeModel HR_PERF_EVALUATION_AUTH_NOT_ADD = new ErrorCodeModel(72300, "不能添加评估小结!");
    ErrorCodeModel HR_PERF_EVALUATION_AUTH_NOT_DEL = new ErrorCodeModel(72301, "不能删除评估小结!");
    ErrorCodeModel HR_PERF_EVALUATION_NOT_EXIST = new ErrorCodeModel(72302, "存在未知的评估小结,请刷新页面重试!");
    ErrorCodeModel HR_PERF_EVALUATION_NOT_CREATED_BY_MYSELF = new ErrorCodeModel(72303, "存在非本人创建的评估小结,不能删除!");
    ErrorCodeModel THERE_ARE_UNFINISHED_REVIEW_FORMS_FOR_THE_CURRENT_PERFORMANCE = new ErrorCodeModel(72304, "当前绩效有未完成的复审单!");
    ErrorCodeModel THE_PERFORMANCE_CANNOT_BE_APPEALED_AGAIN = new ErrorCodeModel(72305, "此绩效已申诉两次，不可再次申诉!");

    /**
     * 绩效转交提示 72350 ~ 72399
     */
    ErrorCodeModel HR_PERF_TRANSFER_ASSESSED_PERSON_ALLOWED = new ErrorCodeModel(72350, "被考核人不允许转交!");
    ErrorCodeModel HR_PERF_TRANSFER_STATUS_ERROR = new ErrorCodeModel(72351, "只有未评估以及评估中的才能转交!");
    ErrorCodeModel HR_PERF_TRANSFER_CURRENT_ALLOW_ONE = new ErrorCodeModel(72352, "当前评估只允许转交一次!");
    ErrorCodeModel HR_PERF_TRANSFER_ALL_ALLOW = new ErrorCodeModel(72353, "当前评估需要全部转交,请刷新页面重试!");
    ErrorCodeModel HR_PERF_TRANSFER_NOT_ASSESSED_PERSON = new ErrorCodeModel(72354, "被转交人不能是被考核人!");
    ErrorCodeModel HR_PERF_TRANSFER_SELF_NOT_ALLOWED = new ErrorCodeModel(72356, "自评的评估不允许转交!");
    ErrorCodeModel HR_PERF_EVALUATION_LEAVE_INCONSISTENCY = new ErrorCodeModel(72357, "所选评估的评估节点不统一,请单独转交");
    ErrorCodeModel HR_PERF_EVALUATION_LEAVE_CHANGE = new ErrorCodeModel(72358, "转交的评估节点有变化,请重新调整");
    /**
     * 72400-72499 hr通用错误码
     */
    ErrorCodeModel E72400 = new ErrorCodeModel(72400, "仅创建人及其上级可以修改");
    ErrorCodeModel E72401 = new ErrorCodeModel(72401, "申请部门已被禁用，请重新选择");
    ErrorCodeModel E72402 = new ErrorCodeModel(72402, "所选岗位已被禁用，请重新选择");
    ErrorCodeModel E72403 = new ErrorCodeModel(72403, "申请人已被禁用，请重新选择");
    ErrorCodeModel E72404 = new ErrorCodeModel(72404, "负责人已被禁用，请重新选择");
    ErrorCodeModel E72405 = new ErrorCodeModel(72405, "未审批通过的计划不允许修改状态");
    ErrorCodeModel E72406 = new ErrorCodeModel(72406, "所选数据不存在或已被删除");
    ErrorCodeModel E72407 = new ErrorCodeModel(72407, "所选单据不允许提交");
    ErrorCodeModel E72408 = new ErrorCodeModel(72408, "仅未开始且未提交的单据可以发起审批");
    ErrorCodeModel E72409 = new ErrorCodeModel(72409, "修改数据不存在或已被删除，请刷新页面重试");
    ErrorCodeModel E72410 = new ErrorCodeModel(72410, "已完成单据不允许修改计划状态");
    ErrorCodeModel E72411 = new ErrorCodeModel(72411, "审核未通过的单据不允许修改计划状态");
    ErrorCodeModel E72412 = new ErrorCodeModel(72412, "请选择需要操作的数据");
    ErrorCodeModel E72413 = new ErrorCodeModel(72413, "所选数据异常，请刷新重试");
    ErrorCodeModel E72414 = new ErrorCodeModel(72414, "删除人才档案失败，请重试");
    ErrorCodeModel E72415 = new ErrorCodeModel(72415, "人才档案保存失败，请重试");
    ErrorCodeModel E72416 = new ErrorCodeModel(72416, "评估单不存在");
    ErrorCodeModel E72417 = new ErrorCodeModel(72417, "评估单的完成日期异常");
    ErrorCodeModel E72418 = new ErrorCodeModel(72418, "已过申诉期限");
    ErrorCodeModel E72419 = new ErrorCodeModel(72419, "当前绩效已被申诉");
    ErrorCodeModel E72420 = new ErrorCodeModel(72420, "请至少填写一个面试官！");
    ErrorCodeModel E72421 = new ErrorCodeModel(72421, "当前复审单已被申诉");
    ErrorCodeModel E72422 = new ErrorCodeModel(72422, "此绩效复审单对应的考核方案已被作废，复审流程已终止。");
    ErrorCodeModel E72423 = new ErrorCodeModel(72423, "仅第二次申诉复审人可复审");
    ErrorCodeModel E72424 = new ErrorCodeModel(72424, "仅可删除申诉人为本人的未完成或已作废的复审单");
    ErrorCodeModel E72425 = new ErrorCodeModel(72425, "仅第一次申诉复审人可复审");
    ErrorCodeModel E72426 = new ErrorCodeModel(72426, "请填写复审意见");
    ErrorCodeModel E72427 = new ErrorCodeModel(72427, "最终评分不能为空");
    ErrorCodeModel E72428 = new ErrorCodeModel(72428, "仅可填写大于0小于满分制的数字");
    ErrorCodeModel E72429 = new ErrorCodeModel(72429, "仅可提交自己的复审单");
    ErrorCodeModel E72430 = new ErrorCodeModel(72430, "仅可修改申诉人为本人的未完成复审单");
    ErrorCodeModel E72431 = new ErrorCodeModel(72431, "只能修改自己的复审单");
    ErrorCodeModel E72433 = new ErrorCodeModel(72433, "所选简历已有已完成的面试记录,不允许修改");
    ErrorCodeModel E72434 = new ErrorCodeModel(72434, "考核对象的所选人员为空，请重新选择");
    ErrorCodeModel E72435 = new ErrorCodeModel(72435, "审核中的方案不允许作废，请先撤回审核");
    ErrorCodeModel E72436 = new ErrorCodeModel(72436, "仅创建人及其直属上级可以作废");
    ErrorCodeModel E72437 = new ErrorCodeModel(72437, "系统设置异常，请刷新重试");
    ErrorCodeModel E72438 = new ErrorCodeModel(72438, "基础信息异常，请刷新重试");
    ErrorCodeModel E72439 = new ErrorCodeModel(72439, "考核规则数据异常");
    ErrorCodeModel E72440 = new ErrorCodeModel(72440, "考核周期异常，请刷新重试");
    ErrorCodeModel E72441 = new ErrorCodeModel(72441, "绩效评估快照信息不存在");
    ErrorCodeModel E72442 = new ErrorCodeModel(72442, "权重值不能小于等于'0'或大于'100'");
    ErrorCodeModel E72443 = new ErrorCodeModel(72443, "权重值只能填写整数类型值");
    ErrorCodeModel E72444 = new ErrorCodeModel(72444, "仅创建人可以删除");
    ErrorCodeModel E72445 = new ErrorCodeModel(72445, "仅可删除未开始的面试");
    ErrorCodeModel E72446 = new ErrorCodeModel(72446, "绩效评估导出失败");
    ErrorCodeModel E72447 = new ErrorCodeModel(72447, "绩效评估单信息异常，请联系管理员！");
    ErrorCodeModel INTERVIEW_INFORMATION_IS_ABNORMAL = new ErrorCodeModel(72448, "面试信息异常，请联系管理员！");
    ErrorCodeModel ONLY_INTERVIEWS_THAT_HAVE_NOT_STARTED_CAN_BE_MODIFIED = new ErrorCodeModel(72449, "仅可修改未开始的面试");
    ErrorCodeModel ONLY_THE_CREATOR_OR_INTERVIEWER_CAN_MODIFY = new ErrorCodeModel(72450, "仅创建人或面试官可以修改");
    ErrorCodeModel THE_TAG_ALREADY_EXISTS = new ErrorCodeModel(72451, "此标签已存在，请重新输入");
    ErrorCodeModel E72452 = new ErrorCodeModel(72452, "已完成计划不允许修改");
    ErrorCodeModel E72453 = new ErrorCodeModel(72453, "已发起审批,不能修改");
    ErrorCodeModel E72454 = new ErrorCodeModel(72454, "仅创建人及其上级,或计划负责人可以修改");
    ErrorCodeModel E72455 = new ErrorCodeModel(72455, "仅可删除未开始的计划");
    ErrorCodeModel E72456 = new ErrorCodeModel(72456, "存在不能删除的计划");
    ErrorCodeModel E72457 = new ErrorCodeModel(72457, "仅创建人及其上级可以删除");
    ErrorCodeModel E72458 = new ErrorCodeModel(72458, "请输入姓名");
    ErrorCodeModel E72459 = new ErrorCodeModel(72459, "请输入手机号");
    ErrorCodeModel E72460 = new ErrorCodeModel(72460, "已存在相同的姓名及联系电话");
    ErrorCodeModel E72461 = new ErrorCodeModel(72461, "所选简历已有已完成的面试记录,不允许删除!");
    ErrorCodeModel E72462 = new ErrorCodeModel(72462, "存在不能删除的简历");
    ErrorCodeModel E72463 = new ErrorCodeModel(72463, "请选择您要删除的数据");
    ErrorCodeModel E72464 = new ErrorCodeModel(72464, "所选方案不允许删除");
    ErrorCodeModel E72465 = new ErrorCodeModel(72465, "被考核人：{0},在{1}已存在考核方案,是否继续提交?");
    ErrorCodeModel E72466 = new ErrorCodeModel(72466, "所选单据不允许复审！");
    ErrorCodeModel E72467 = new ErrorCodeModel(72467, "仅复审人可以复审！");
    ErrorCodeModel E72468 = new ErrorCodeModel(72468, "简历数据已不存在，请重新创建面试!");
    /**
     * 72500-72599 hr员工管理错误码
     */
    ErrorCodeModel HR_EMPLOYEE_ALREADY_EXISTS = new ErrorCodeModel(72500, "该员工已存在，不能重复添加!");
    ErrorCodeModel HR_EMPLOYEE_NOT_EXIST = new ErrorCodeModel(72501, "员工档案不存在");
    ErrorCodeModel HR_EMPLOYEE_NOT_SELECTED = new ErrorCodeModel(72502, "请选择需要操作的员工！");
    ErrorCodeModel HR_EMPLOYEE_INFO_NOT_FOUND = new ErrorCodeModel(72503, "未找到对应的员工信息！");
    ErrorCodeModel HR_EMPLOYEE_NO_CREATABLE_USER = new ErrorCodeModel(72504, "没有可创建用户的员工！");
    ErrorCodeModel HR_EMPLOYEE_STATUS_ERROR = new ErrorCodeModel(72505, "仅支持试用期或者已转正的员工创建用户！");
    ErrorCodeModel HR_EMPLOYEE_UPDATE_PARAM_ERROR = new ErrorCodeModel(72506, "修改参数异常！");
    ErrorCodeModel HR_EMPLOYEE_NOT_INVITATION = new ErrorCodeModel(72507, "该员工未创建用户，无法邀请！");

    ErrorCodeModel HR_EMPLOYEE_NOT_YOUR_OWN_SUPERIOR = new ErrorCodeModel(72508, "不可将员工自己设置为自己的上级");
    ErrorCodeModel HR_EMPLOYEE_USER_MATCHED = new ErrorCodeModel(72509, "该用户信息已有关联的员工档案，请基于员工档案创建用户！");
    ErrorCodeModel HR_EMPLOYEE_USER_ALREADY_LINKED = new ErrorCodeModel(72510, "该员工信息已创建用户，不能重复创建！");
    ErrorCodeModel HR_EMPLOYEE_INFO_INCOMPLETE_FOR_CREATE_USER = new ErrorCodeModel(72511, "员工信息不完善，请完善联系电话、联系邮箱、证件号码后创建用户！");
    ErrorCodeModel HR_EMPLOYEE_IMPORT_FAILED = new ErrorCodeModel(72512, "员工档案导入失败");
    ErrorCodeModel HR_EMPLOYEE_EDUCATION_DUPLICATE = new ErrorCodeModel(72528, "教育背景，数据重复，请确认！");
    ErrorCodeModel HR_EMPLOYEE_WORK_EXP_DUPLICATE = new ErrorCodeModel(72529, "工作经历，数据重复，请确认！");
    ErrorCodeModel HR_EMPLOYEE_CONTRACT_DUPLICATE = new ErrorCodeModel(72530, "合同信息，数据重复，请确认！");
    ErrorCodeModel HR_EMPLOYEE_ALREADY_LEFT = new ErrorCodeModel(72513, "该员工已离职，无需办理离职！");
    ErrorCodeModel HR_EMPLOYEE_TRANSFER_DUPLICATE = new ErrorCodeModel(72515, "该员工已存在待生效的调动申请！");
    ErrorCodeModel HR_EMPLOYEE_LEAVE_DUPLICATE = new ErrorCodeModel(72516, "该员工已有待离职的离职申请，无需重复办理！");
    ErrorCodeModel HR_EMPLOYEE_LEAVE_ALREADY_EXISTS = new ErrorCodeModel(72517, "该员工已离职，无需调动！");
    ErrorCodeModel HR_EMPLOYEE_RELATION_STATUS_ERROR = new ErrorCodeModel(72518, "当前申请状态不允许执行该操作");
    ErrorCodeModel HR_EMPLOYEE_TRANSFER_TARGET_SAME = new ErrorCodeModel(72519, "该员工已属于{0}，无需调动！");
    ErrorCodeModel HR_EMPLOYEE_PHONE_DUPLICATE = new ErrorCodeModel(72520, "当前员工联系电话重复，不可再次新增员工！");
    ErrorCodeModel HR_EMPLOYEE_LEAVE_DATE_ERROR = new ErrorCodeModel(72521, "离职日期不能早于当前日期");
    ErrorCodeModel HR_EMPLOYEE_LEAVE_HANDOVER_EMPTY = new ErrorCodeModel(72522, "请选择交接人");
    ErrorCodeModel HR_EMPLOYEE_LEAVE_HANDOVER_SELF = new ErrorCodeModel(72523, "交接人不能包含离职员工本人");
    /**
     * 用户选择同步员工离职时，关联员工仍存在未完成申请。
     */
    ErrorCodeModel HR_EMPLOYEE_USER_DISABLE_PENDING_LEAVE = new ErrorCodeModel(72525,
            "禁用用户失败：员工{0}存在未完成的离职申请（{1}），请先处理该申请。");
    ErrorCodeModel HR_EMPLOYEE_LEAVE_HANDOVER_STATUS_ERROR = new ErrorCodeModel(72524, "交接人不能选择离职员工");
    ErrorCodeModel HR_EMPLOYEE_RELATION_APPLY_NOT_EXIST = new ErrorCodeModel(72527, "所选员工关系申请不存在");


    ErrorCodeModel HR_EMPLOYEE_ONBOARD_ALREADY_EXISTS = new ErrorCodeModel(72600, "该员工已有待入职的入职申请，无需重复办理！");
    ErrorCodeModel HR_EMPLOYEE_ONBOARD_NOT_EXISTS = new ErrorCodeModel(72601, "员工入职申请不存在");
    ErrorCodeModel HR_EMPLOYEE_FILE_ALREADY_EXISTS = new ErrorCodeModel(72602, "该员工已经是在职状态，无需办理入职！");
    ErrorCodeModel HR_EMPLOYEE_ONBOARD_NOT_ALLOW_CANCEL = new ErrorCodeModel(72603, "该员工不满足取消条件，无法取消入职！");
    ErrorCodeModel HR_EMPLOYEE_ONBOARD_NOT_NEED_WITHDRAW = new ErrorCodeModel(72604, "当前申请无需撤回！");
    ErrorCodeModel HR_EMPLOYEE_ONBOARD_NOT_ALLOW_WITHDRAW = new ErrorCodeModel(72605, "当前申请不可撤回！");
    ErrorCodeModel HR_EMPLOYEE_ONBOARD_NOT_ALLOW_DELETE = new ErrorCodeModel(72606, "当前申请不可删除！");
    ErrorCodeModel HR_EMPLOYEE_ONBOARD_FORBID_WITHDRAW = new ErrorCodeModel(72607, "仅申请人及上级，可撤回！");
    ErrorCodeModel HR_EMPLOYEE_REGULAR_APPLY_EXIST = new ErrorCodeModel(72608, "该员工已有待转正的转正申请，无需重复办理！");
    ErrorCodeModel HR_EMPLOYEE_NOT_PROBATION_STATUS = new ErrorCodeModel(72609, "该员工已有待转正的转正申请，无需重复办理！");
    ErrorCodeModel HR_EMPLOYEE_REGULAR_APPLY_NOT_EXIST = new ErrorCodeModel(72610, "员工转正申请不存在");
    ErrorCodeModel HR_EMPLOYEE_REGULAR_APPLY_CANNOT_WITHDRAW = new ErrorCodeModel(72611, "员工转正当前状态不允许撤回");
    ErrorCodeModel HR_EMPLOYEE_REGULAR_APPLY_NOT_ALLOW_DELETE = new ErrorCodeModel(72612, "当前转正申请不可删除！");

    /**
     * 员工档案删除错误码 72613 ~ 72614
     */
    ErrorCodeModel HR_EMPLOYEE_FILE_DELETE_HAS_PENDING_APPLY = new ErrorCodeModel(72613, "员工{0}存在在途的转正、调动或离职申请，不可删除！");
    ErrorCodeModel HR_EMPLOYEE_FILE_DELETE_GENERAL_MANAGER = new ErrorCodeModel(72614, "员工{0}关联的用户为总经理，不能被禁用，删除失败！");

    /**
     * 员工档案编辑错误码 72615
     */
    ErrorCodeModel HR_EMPLOYEE_LEAVE_DATE_REQUIRED = new ErrorCodeModel(72615, "已离职员工的离职日期不能为空！");

    /**
     * 面谈管理错误码 72650 ~ 72687（GGXM-2771 重构后全量）
     */
    ErrorCodeModel HR_TALK_NOT_EXISTS = new ErrorCodeModel(72650, "面谈任务不存在或已被删除");
    ErrorCodeModel HR_TALK_START_STATUS_ERROR = new ErrorCodeModel(72651, "当前任务状态不允许开始面谈");
    ErrorCodeModel HR_TALK_CANCEL_STATUS_ERROR = new ErrorCodeModel(72652, "当前任务状态不允许取消面谈");
    ErrorCodeModel HR_TALK_FINISH_STATUS_ERROR = new ErrorCodeModel(72653, "当前任务状态不允许完成面谈");
    ErrorCodeModel HR_TALK_SUBMIT_STATUS_ERROR = new ErrorCodeModel(72654, "当前任务状态不允许提交签字确认");
    ErrorCodeModel HR_TALK_UPDATE_STATUS_ERROR = new ErrorCodeModel(72655, "仅待面谈和进行中的任务允许编辑");
    ErrorCodeModel HR_TALK_DELETE_STATUS_ERROR = new ErrorCodeModel(72656, "仅待面谈和已取消的任务可删除");
    ErrorCodeModel HR_TALK_FINISH_DELETE_ERROR = new ErrorCodeModel(72657, "已完成的面谈任务不可删除");
    ErrorCodeModel HR_TALK_DELETE_AFTER_CANCEL_ERROR = new ErrorCodeModel(72658, "请先取消面谈任务后再删除");
    ErrorCodeModel HR_TALK_NO_OPERATE_PERMISSION = new ErrorCodeModel(72659, "您没有该面谈任务的操作权限");
    ErrorCodeModel HR_TALK_INTERVIEWEE_NO_ACCOUNT = new ErrorCodeModel(72660, "被面谈人未绑定系统账号，无法发起签字确认");
    ErrorCodeModel HR_TALK_INTERVIEWEE_NOT_SIGNED = new ErrorCodeModel(72661, "被面谈人尚未签字，请等待被面谈人先签字");
    ErrorCodeModel HR_TALK_SIGN_ROLE_ERROR = new ErrorCodeModel(72662, "仅被面谈人本人可签字或驳回");
    ErrorCodeModel HR_TALK_SIGN_PARTY_ONLY = new ErrorCodeModel(72663, "仅面谈双方当事人可操作签字或驳回");
    ErrorCodeModel HR_TALK_REJECT_REASON_REQUIRED = new ErrorCodeModel(72664, "驳回原因不能为空");
    ErrorCodeModel HR_TALK_INTERVIEWER_SAME_AS_INTERVIEWEE = new ErrorCodeModel(72665, "主谈人不能与被面谈人相同");
    ErrorCodeModel HR_TALK_NOT_NEED_SIGN = new ErrorCodeModel(72666, "该任务未开启签字确认");
    ErrorCodeModel HR_TALK_PLACE_REQUIRED = new ErrorCodeModel(72668, "面谈地点不能为空");
    ErrorCodeModel HR_TALK_PLAN_TIME_REQUIRED = new ErrorCodeModel(72669, "计划开始时间与结束时间不能为空");
    ErrorCodeModel HR_TALK_INTERVIEWEE_LEFT = new ErrorCodeModel(72670, "被面谈人已离职，不允许选择");
    ErrorCodeModel HR_TALK_TEMPLATE_NOT_EXISTS = new ErrorCodeModel(72671, "面谈模板不存在或已删除");
    ErrorCodeModel HR_TALK_TEMPLATE_DISABLED = new ErrorCodeModel(72672, "已禁用的模板不能发起面谈");
    ErrorCodeModel HR_TALK_RULE_NOT_EXISTS = new ErrorCodeModel(72673, "自动生成规则不存在或已删除");
    ErrorCodeModel HR_TALK_VIEW_PERMISSION_DENIED = new ErrorCodeModel(72674, "您没有查看该面谈任务的权限");
    ErrorCodeModel HR_TALK_NEED_SIGN_CONFIRM_FIRST = new ErrorCodeModel(72675, "该任务已开启签字确认，请通过提交签字确认完成");
    ErrorCodeModel HR_TALK_RULE_SCENE_FORBIDDEN = new ErrorCodeModel(72676, "自动生成规则不可选择绩改面谈");
    ErrorCodeModel HR_TALK_TEMPLATE_REFERENCED_DELETE = new ErrorCodeModel(72677, "模板已被启用的自动生成规则引用，不可删除；须先调整该规则的模板引用或停用规则后再试");
    ErrorCodeModel HR_TALK_TEMPLATE_REFERENCED_DISABLE = new ErrorCodeModel(72678, "模板已被启用的自动生成规则引用，不可禁用；须先调整该规则的模板引用或停用规则后再试");
    ErrorCodeModel HR_TALK_DEPT_NOT_MATCH = new ErrorCodeModel(72679, "所属部门必须为被面谈人所属部门");
    ErrorCodeModel HR_TALK_RULE_INTERVIEWER_DEPT_REQUIRED = new ErrorCodeModel(72680, "主谈人为部门负责人时必须选择部门");
    ErrorCodeModel HR_TALK_RULE_INTERVIEWER_USER_REQUIRED = new ErrorCodeModel(72681, "主谈人为指定人员时必须选择人员");
    ErrorCodeModel HR_TALK_RULE_SCOPE_REQUIRED = new ErrorCodeModel(72682, "请选择适用范围或计划时间的完整取值");
    ErrorCodeModel HR_TALK_COMMENT_NOT_EXISTS = new ErrorCodeModel(72683, "评论不存在或已被删除");
    ErrorCodeModel HR_TALK_COMMENT_NO_DELETE_PERMISSION = new ErrorCodeModel(72684, "仅评论发布人可删除评论");
    ErrorCodeModel HR_TALK_CANCEL_AFTER_SIGNED = new ErrorCodeModel(72685, "被面谈人已签字，不可取消面谈");
    ErrorCodeModel HR_TALK_DELETE_AFTER_SIGNED = new ErrorCodeModel(72686, "已签字的面谈任务不可删除");
    ErrorCodeModel HR_TALK_RETENTION_YEARS_ERROR = new ErrorCodeModel(72687, "面谈记录保留年限仅可选择1、2、3、4、5年");
    ErrorCodeModel HR_TALK_DUPLICATE_UNCONFIRMED = new ErrorCodeModel(72688, "该被面谈人已存在同一面谈场景的未完成面谈任务（{0}），如确认继续请重新提交");

    /**
     * 参与人不可包含被面谈人绑定的账号
     */
    ErrorCodeModel HR_TALK_ATTENDEE_SAME_AS_INTERVIEWEE = new ErrorCodeModel(72689, "参与人不能与被面谈人相同");

    /**
     * 计划结束时间必须晚于开始时间
     */
    ErrorCodeModel HR_TALK_PLAN_END_AFTER_START = new ErrorCodeModel(72690, "计划结束时间必须晚于计划开始时间");

    /**
     * 被面谈人超出当前操作人可选择的员工数据权限范围
     */
    ErrorCodeModel HR_TALK_INTERVIEWEE_NOT_IN_SCOPE = new ErrorCodeModel(72691, "被面谈人不在您可选择的员工范围内");

    /**
     * 参与人不可包含主谈人账号（主谈人、被面谈人、参与人三者互斥）
     */
    ErrorCodeModel HR_TALK_ATTENDEE_SAME_AS_INTERVIEWER = new ErrorCodeModel(72692, "参与人不能与主谈人相同");

    /**
     * 关联类型非法（仅支持 1 工作任务 2 工作计划 3 会议记录）
     */
    ErrorCodeModel HR_TALK_RELATION_TYPE_ERROR = new ErrorCodeModel(72693, "关联类型不正确");

    /**
     * 关联对象已关联（同一面谈任务同一对象不可重复关联）
     */
    ErrorCodeModel HR_TALK_RELATION_EXISTS = new ErrorCodeModel(72694, "该对象已关联，请勿重复关联");

    /**
     * 关联对象不存在或已被删除
     */
    ErrorCodeModel HR_TALK_RELATION_NOT_EXISTS = new ErrorCodeModel(72695, "关联对象不存在或已被删除");

    /**
     * 重复签字拦截（被面谈人签字后 R-06 不允许再次签字，防止产生重复确认记录）
     */
    ErrorCodeModel HR_TALK_ALREADY_SIGNED = new ErrorCodeModel(72696, "您已签字确认，无需重复签字");

    /**
     * 面谈任务保存：主谈人账号已被禁用或已删除（R-13 编辑态保存校验）
     */
    ErrorCodeModel HR_TALK_INTERVIEWER_DISABLED = new ErrorCodeModel(72697, "主谈人【{0}】已禁用或已删除，请重新选择");

    /**
     * 面谈任务保存：参与人账号已被禁用或已删除（R-13 编辑态保存校验）
     */
    ErrorCodeModel HR_TALK_ATTENDEE_DISABLED = new ErrorCodeModel(72698, "参与人【{0}】已禁用或已删除，请移除或更换");

    /**
     * 面谈规则保存：指定人员/备选人员账号已被禁用或已删除（R-13 编辑态保存校验）
     */
    ErrorCodeModel HR_TALK_RULE_USER_DISABLED = new ErrorCodeModel(72699, "面谈规则中的人员【{0}】已禁用或已删除，请更换");

    /**
     * 面谈任务保存：被面谈人不能为当前登录用户（产品定案 2026-10-22）。
     *
     * <p>被面谈人=创建人时详情"更多设置"按被面谈人视角强制隐藏（hideMoreSetting），本人虽是创建人也不可见，
     * 故保存侧直接拦截自谈；错误码与 test 分支保持一致，使用面谈段 72644。</p>
     */
    ErrorCodeModel HR_TALK_INTERVIEWEE_IS_SELF = new ErrorCodeModel(72644, "被面谈人不能为当前登录用户");

    /**
     * 面谈签字确认：签字人须先在 APP 完善个人签章。
     */
    ErrorCodeModel HR_TALK_SEAL_REQUIRED = new ErrorCodeModel(72643, "请在久火APP上完善个人签章");

    /**
     * 面谈任务修改按钮权限不足。
     */
    ErrorCodeModel HR_TALK_UPDATE_BUTTON_PERMISSION_DENIED = new ErrorCodeModel(72645, "您没有修改面谈任务的权限");

    /**
     * 面谈任务删除按钮权限不足。
     */
    ErrorCodeModel HR_TALK_DELETE_BUTTON_PERMISSION_DENIED = new ErrorCodeModel(72646, "您没有删除面谈任务的权限");

    /**
     * 面谈规则保存：部门负责人主谈人的配置部门已被禁用或已删除（R-13 编辑态保存校验）
     * <p>原占用 72700，与 master 退税申报段 72700 ~ 72799 撞号，合并 master 时改号为 72647。</p>
     */
    ErrorCodeModel HR_TALK_RULE_DEPT_DISABLED = new ErrorCodeModel(72647, "面谈规则中的部门【{0}】已禁用或已删除，请更换");

    /**
     * 面谈规则保存：适用范围中的部门/岗位已被禁用或已删除（R-13 编辑态保存校验）
     * <p>原占用 72701，与 master 退税申报段撞号，合并 master 时改号为 72648。</p>
     */
    ErrorCodeModel HR_TALK_RULE_SCOPE_DISABLED = new ErrorCodeModel(72648, "适用范围中的【{0}】已禁用或已删除，请移除或更换");

    /**
     * 面谈场景不正确（任务保存校验：仅支持 11 值场景，B8①；防绕过前端直传非法值）
     * <p>原占用 72702，与 master 退税申报段撞号，合并 master 时改号为 72649。</p>
     */
    ErrorCodeModel HR_TALK_SCENE_INVALID = new ErrorCodeModel(72649, "面谈场景不正确");

    ErrorCodeModel HR_GRADE_CHANNEL_NAME_EXISTS = new ErrorCodeModel(72532, "通道名称已存在，请重新输入!");
    ErrorCodeModel HR_POST_SEQ_PARENT_DISABLE = new ErrorCodeModel(72533, "上级序列不存在或已禁用，不能添加子序列!");
    ErrorCodeModel HR_GRADE_CHANNEL_DISABLE_HAS_ACTIVE_CHILDREN = new ErrorCodeModel(72534, "该通道下还有 {0} 个子通道，请先禁用子通道");
    ErrorCodeModel HR_POST_SEQ_DISABLE_HAS_ACTIVE_CHILDREN = new ErrorCodeModel(72535, "该序列下还有 {0} 个子序列，请先禁用子序列");
    ErrorCodeModel DATA_CHANGED = new ErrorCodeModel(72536, "数据可能有变动，请重新查询修改！");
    ErrorCodeModel DOING_BATCH_MODIFYING = new ErrorCodeModel(72537, "正在批量修改中，请稍后再试！");
    ErrorCodeModel HR_GRADE_CHANNEL_PARENT_DISABLE = new ErrorCodeModel(72538, "上级通道不存在或已禁用，不能添加子通道!");
    ErrorCodeModel HR_GRADE_LEVEL_MARK_NUM_INVALID = new ErrorCodeModel(72539, "职级数字范围必须在0-100之间!");
    ErrorCodeModel HR_POST_SEQ_OVER_LEVEL_LIMIT = new ErrorCodeModel(72540, "岗位序列层级不能超过3级!");
    ErrorCodeModel HR_GRADE_LEVEL_NAME_EXISTS = new ErrorCodeModel(72541, "该通道下已存在相同的职级名称，请勿重复添加!");
    ErrorCodeModel HR_GRADE_LEVEL_MARK_EXISTS = new ErrorCodeModel(72542, "该通道下已存在相同的职级代码，请勿重复添加!");
    ErrorCodeModel HR_GRADE_CHANNEL_NOT_EXIST = new ErrorCodeModel(72543, "通道不存在!");
    ErrorCodeModel HR_GRADE_CHANNEL_DISABLED = new ErrorCodeModel(72553, "通道【{0}】已禁用!");
    ErrorCodeModel HR_GRADE_CHANNEL_HAS_CHILDREN = new ErrorCodeModel(72544, "该通道存在子级，请先删除子级!");
    ErrorCodeModel HR_GRADE_CHANNEL_HAS_LEVELS = new ErrorCodeModel(72545, "该通道已关联职级，无法删除，建议禁用!");
    ErrorCodeModel HR_POST_SEQ_CODE_EXISTS = new ErrorCodeModel(72546, "序列编码已存在，请重新输入!");
    ErrorCodeModel HR_POST_SEQ_HAS_CHILDREN = new ErrorCodeModel(72547, "该序列存在子级，请先删除子级!");
    ErrorCodeModel HR_POST_SEQ_REFERENCED = new ErrorCodeModel(72548, "该序列已关联岗位，无法删除，建议禁用!");
    ErrorCodeModel HR_GRADE_LEVEL_REFERENCED = new ErrorCodeModel(72549, "该职级下存在关联岗位，不允许删除!");
    ErrorCodeModel HR_GRADE_CHANNEL_OVER_LEVEL_LIMIT = new ErrorCodeModel(72550, "职级通道层级不能超过3级!");
    ErrorCodeModel HR_GRADE_CHANNEL_OVER_COUNT_LIMIT = new ErrorCodeModel(72551, "最多只能添加10个顶级职级通道!");
    ErrorCodeModel HR_GRADE_LEVEL_NOT_EXIST = new ErrorCodeModel(72552, "职级不存在!");
    /**
     * 职级标准库相关错误码 72560 ~ 72563
     */
    ErrorCodeModel HR_GRADE_STANDARD_ITEM_LIB_NAME_EXISTS = new ErrorCodeModel(72560, "入围标准项名称已存在，请重新输入!");
    ErrorCodeModel HR_GRADE_STANDARD_DIMENSION_LIB_NAME_EXISTS = new ErrorCodeModel(72561, "关键维度名称已存在，请重新输入!");
    ErrorCodeModel HR_GRADE_STANDARD_ITEM_LIB_REFERENCED = new ErrorCodeModel(72562, "该入围标准项已被引用，不允许删除!");
    ErrorCodeModel HR_GRADE_STANDARD_DIMENSION_LIB_REFERENCED = new ErrorCodeModel(72563, "该关键维度已被引用，不允许删除!");

    /**
     * 职级标准相关错误码 72564 ~ 72570
     */
    ErrorCodeModel HR_GRADE_STANDARD_WEIGHT_NOT_100 = new ErrorCodeModel(72564, "标准权重合计必须为100%!");
    ErrorCodeModel HR_GRADE_STANDARD_NO_ITEMS = new ErrorCodeModel(72565, "至少有一条不为空的入围门槛!");
    ErrorCodeModel HR_GRADE_STANDARD_NO_DIMENSIONS = new ErrorCodeModel(72566, "至少有一条不为空的关键维度!");
    ErrorCodeModel HR_GRADE_STANDARD_ALREADY_PUBLISHED = new ErrorCodeModel(72567, "不能存在相同的维度名称!");
    ErrorCodeModel HR_GRADE_STANDARD_DRAFT_EXISTS = new ErrorCodeModel(72568, "该标准已存在草稿，请先保存草稿!");
    ErrorCodeModel HR_GRADE_STANDARD_PUBLISHED_CANNOT_DELETE = new ErrorCodeModel(72569, "该标准已发布，不可删除!");
    ErrorCodeModel HR_GRADE_POST_STANDARD_PUBLISHED_CANNOT_DELETE = new ErrorCodeModel(72570, "该岗位标准已发布，不可删除!");

    /**
     * 职级档案相关错误码 72571 ~ 72573
     */
    ErrorCodeModel HR_GRADE_ARCHIVE_EMPLOYEE_EXISTS = new ErrorCodeModel(72571, "该员工已存在职级档案，不能重复创建!");
    ErrorCodeModel HR_GRADE_ARCHIVE_NO_LEVELS = new ErrorCodeModel(72572, "请填写职级信息!");
    ErrorCodeModel HR_GRADE_ARCHIVE_DELETE_FAILED = new ErrorCodeModel(72573, "删除职级档案失败!");

    /**
     * 标准子表批量保存错误码 72574 ~ 72575
     */
    ErrorCodeModel HR_GRADE_STANDARD_LEVEL_NOT_ENABLED = new ErrorCodeModel(72576, "职级未启用!");
    ErrorCodeModel HR_GRADE_LEVEL_HAS_ENABLED_STANDARD = new ErrorCodeModel(72577, "所选职级已被启用的岗位标准或职级标准引用!");
    ErrorCodeModel HR_GRADE_STANDARD_DRAFT_CANNOT_ENABLE = new ErrorCodeModel(72578, "所选职级已被岗位标准或职级标准引用!");
    ErrorCodeModel HR_GRADE_STANDARD_DUPLICATE_ENABLED = new ErrorCodeModel(72579, "同一职级仅可存在一个已发布版本!");
    ErrorCodeModel HR_GRADE_POST_STANDARD_DUPLICATE_ENABLED = new ErrorCodeModel(72580, "同一职级对应的岗位标准仅可存在一个已发布版本!");

    /**
     * 职级申请与评估相关错误码 72581 ~ 72589
     */
    ErrorCodeModel HR_GRADE_APPLICATION_NOT_IN_YEAR = new ErrorCodeModel(72581, "当前不在年度评审申请窗口期内,可申请窗口为{0}，请届时发起申请。");
    ErrorCodeModel HR_GRADE_APPLICATION_NOT_IN_MOTH = new ErrorCodeModel(72574, "当前不在半年评审申请窗口期内,可申请窗口为{0}，请届时发起申请。");
    ErrorCodeModel HR_GRADE_APPLICATION_NOT_IN_DAY = new ErrorCodeModel(72575, "当前不在季度评审申请窗口期内,可申请窗口为{0}，请届时发起申请。");
    ErrorCodeModel HR_GRADE_LEVEL_ADJUST_NOT_ENOUGH_YEAR = new ErrorCodeModel(72582, "申请人{0}距离上次职级生效时间未满1年，暂不符合年度评审发起资格。");
    ErrorCodeModel HR_GRADE_APPLICATION_IMMEDIATE_NO_PERMISSION = new ErrorCodeModel(72583, "即时申请仅限评估负责人及其上级发起!");
    ErrorCodeModel HR_GRADE_APPLICATION_CANNOT_MODIFY = new ErrorCodeModel(72584, "仅可修改未提交的申请!");
    ErrorCodeModel HR_GRADE_EVALUATION_CANNOT_MODIFY = new ErrorCodeModel(72585, "当前状态不可修改评分!");
    ErrorCodeModel HR_GRADE_EVALUATION_COMMITTEE_INCOMPLETE = new ErrorCodeModel(72586, "待所有评估委员的评分及评分决策完成后才可提交!");
    ErrorCodeModel HR_GRADE_LEVEL_ADJUST_NOT_ENOUGH_MOTH = new ErrorCodeModel(72587, "申请人{0}距离上次职级生效时间未满半年，暂不符合年度评审发起资格。");
    ErrorCodeModel HR_GRADE_LEVEL_ADJUST_NOT_ENOUGH_DAY = new ErrorCodeModel(72588, "申请人{0}距离上次职级生效时间未满90天，暂不符合年度评审发起资格。");
    ErrorCodeModel HR_GRADE_EVALUATION_CANNOT_CLOSE = new ErrorCodeModel(72589, "当前评估状态无法关闭!");

    /**
     * 职级评估评分错误码 72590
     */
    ErrorCodeModel HR_GRADE_EVALUATION_CANNOT_SCORE = new ErrorCodeModel(72590, "当前状态不可修改评分");

    /**
     * 职级设置校验错误码 72591 ~ 72595
     */
    ErrorCodeModel HR_GRADE_SETTING_SCORE_TYPE_REQUIRED = new ErrorCodeModel(72591, "分制类型不能为空");
    ErrorCodeModel HR_GRADE_SETTING_CUSTOM_TOTAL_SCORE_INVALID = new ErrorCodeModel(72592, "自定义分制总分值必须大于0");
    ErrorCodeModel HR_GRADE_SETTING_PASS_LINE_INVALID = new ErrorCodeModel(72593, "合格分数线必须在0到总分值之间");
    ErrorCodeModel HR_GRADE_SETTING_CYCLE_CONFLICT = new ErrorCodeModel(72594, "年度、半年、季度评审周期最多启用一个");
    ErrorCodeModel HR_GRADE_SETTING_COMMITTEE_REQUIRED = new ErrorCodeModel(72595, "评估负责人和评估委员不能为空");
    ErrorCodeModel HR_GRADE_SETTING_APPLICATION_BASIS_INVALID = new ErrorCodeModel(72596, "申请依据类型无效，仅允许1（通用标准）或2（岗位标准）");
    ErrorCodeModel HR_GRADE_EVALUATION_SCORE_OUT_OF_RANGE = new ErrorCodeModel(72597, "评分超出分制范围");
    ErrorCodeModel HR_GRADE_EVALUATION_DECISION_INVALID = new ErrorCodeModel(72598, "评估决策值无效");
    ErrorCodeModel HR_GRADE_EVALUATION_RESPONSIBLE_REQUIRED = new ErrorCodeModel(72599, "评估委员会必须包含至少一个评估负责人");

    /**
     * 行政考勤导入及考勤记录错误码 72800 ~ 72815
     */
    ErrorCodeModel HR_ATT_IMPORT_SOURCE_INVALID = new ErrorCodeModel(72800, "考勤导入来源无效");
    ErrorCodeModel HR_ATT_IMPORT_TYPE_INVALID = new ErrorCodeModel(72801, "考勤导入类型无效");
    ErrorCodeModel HR_ATT_IMPORT_FILE_COUNT_INVALID = new ErrorCodeModel(72802, "单次只能上传1至3个同类型Excel文件");
    ErrorCodeModel HR_ATT_IMPORT_FILE_DUPLICATED = new ErrorCodeModel(72803, "同一批次不能上传重复文件");
    ErrorCodeModel HR_ATT_IMPORT_FILE_PARSE_FAILED = new ErrorCodeModel(72804, "考勤文件解析失败");
    ErrorCodeModel HR_ATT_IMPORT_BATCH_NOT_FOUND = new ErrorCodeModel(72805, "考勤导入批次不存在");
    ErrorCodeModel HR_ATT_IMPORT_BATCH_STATUS_INVALID = new ErrorCodeModel(72806, "当前导入批次状态不允许执行此操作");
    ErrorCodeModel HR_ATT_IMPORT_MAPPING_INVALID = new ErrorCodeModel(72807, "人员映射数据无效");
    ErrorCodeModel HR_ATT_IMPORT_EMPLOYEE_NOT_FOUND = new ErrorCodeModel(72808, "系统员工档案不存在");
    ErrorCodeModel HR_ATT_IMPORT_CONCURRENT = new ErrorCodeModel(72809, "考勤导入正在处理中，请稍后重试");
    ErrorCodeModel HR_ATT_RECORD_NOT_FOUND = new ErrorCodeModel(72811, "考勤记录不存在或无权查看");
    ErrorCodeModel HR_ATT_RECORD_VERSION_CONFLICT = new ErrorCodeModel(72812, "考勤记录已被修改，请刷新后重试");
    ErrorCodeModel HR_ATT_IMPORT_REPORT_NOT_FOUND = new ErrorCodeModel(72813, "当前批次没有问题数据报告");
    ErrorCodeModel HR_ATT_IMPORT_FILE_TYPE_INVALID = new ErrorCodeModel(72814, "仅支持Excel文件");
    /**
     * 原生或其他非钉钉冲突目标不能覆盖。
     */
    ErrorCodeModel HR_ATT_IMPORT_OVERWRITE_FORBIDDEN = new ErrorCodeModel(730040, "仅允许覆盖钉钉历史数据");
    /**
     * 原生申请不允许覆盖钉钉历史日期和已通过申请。
     */
    ErrorCodeModel HR_ATT_APPLY_DING_HISTORY = new ErrorCodeModel(730041, "申请区间已有钉钉导入数据，不能提交");
    /**
     * 上传文件与选定导入类型的必要表头不一致。
     */
    ErrorCodeModel HR_ATT_IMPORT_HEADER_INVALID = new ErrorCodeModel(730042, "文件{0}表头不匹配：{1}");
    /**
     * 确认导入与可靠任务必须同事务保存。
     */
    ErrorCodeModel HR_ATT_IMPORT_TASK_FAILED = new ErrorCodeModel(730043, "考勤导入任务登记失败，请重试");
    ErrorCodeModel HR_ATT_RECORD_DURATION_INVALID = new ErrorCodeModel(72815, "假勤时长必须大于0");

    /**
     * 行政考勤节假日与防作弊错误码 72816 ~ 72835（72830 批量删除通用）
     */
    ErrorCodeModel HR_ATT_HOLIDAY_NAME_DUPLICATE = new ErrorCodeModel(72816, "{0}年度已存在同名的节假日!");
    ErrorCodeModel HR_ATT_HOLIDAY_DATE_RANGE_INVALID = new ErrorCodeModel(72817, "开始日期与结束日期必须在当前自然年内、开始日期晚于今天且假期最长30天!");
    ErrorCodeModel HR_ATT_HOLIDAY_FESTIVAL_DATE_INVALID = new ErrorCodeModel(72818, "节日日期必须落在开始日期与结束日期之间!");
    ErrorCodeModel HR_ATT_HOLIDAY_SWAP_DATE_INVALID = new ErrorCodeModel(72819, "调休上班日期必须晚于今天、年份为当前年或下一年且不得与节日日期重复!");
    ErrorCodeModel HR_ATT_HOLIDAY_OVERLAP = new ErrorCodeModel(72820, "保存失败：节假日''{0}''与''{1}''在 {2}~{3} 重叠，请调整日期范围!");
    ErrorCodeModel HR_ATT_HOLIDAY_LEGAL_FORBID_MODIFY = new ErrorCodeModel(72821, "法定生成记录不允许修改或删除!");
    ErrorCodeModel HR_ATT_HOLIDAY_DELETE_ENABLED = new ErrorCodeModel(72822, "请先停用该节假日后再删除!");
    ErrorCodeModel HR_ATT_HOLIDAY_DELETE_STARTED = new ErrorCodeModel(72823, "删除失败：该节假日已开始生效，不能删除!");
    ErrorCodeModel HR_ATT_HOLIDAY_DELETE_SWAP_STARTED = new ErrorCodeModel(72824, "删除失败：调休上班日期 {0} 已生效或正在生效，不能删除!");
    ErrorCodeModel HR_ATT_HOLIDAY_LEGAL_DATA_MISSING = new ErrorCodeModel(72825, "该年度法定节假日标准数据尚未发布，无法生成!");
    ErrorCodeModel HR_ATT_ANTICHEAT_RULE_REQUIRED = new ErrorCodeModel(72826, "开启防作弊时请至少勾选一种判定类型!");
    ErrorCodeModel HR_ATT_ANTICHEAT_DEVICE_COUNT_INVALID = new ErrorCodeModel(72827, "同一考勤人员最多可绑定设备数必须在1~10之间!");
    ErrorCodeModel HR_ATT_DEVICE_ALREADY_UNBOUND = new ErrorCodeModel(72828, "该设备已解绑!");
    ErrorCodeModel HR_ATT_DEVICE_UNBIND_EMPTY = new ErrorCodeModel(72829, "请选择需要解绑的设备!");
    ErrorCodeModel HR_ATT_DELETE_IDS_EMPTY = new ErrorCodeModel(72830, "请选择需要删除的数据!");

    /**
     * 基础设置-考勤管理员 72831~72832
     */
    ErrorCodeModel HR_ATT_ADMIN_IDS_EMPTY = new ErrorCodeModel(72831, "至少保留一名有效考勤管理员。");
    ErrorCodeModel HR_ATT_ADMIN_USER_DISABLED = new ErrorCodeModel(72832, "{0}已被禁用，请先移除或更换。");

    /**
     * 配置版本并发冲突 72848
     */
    ErrorCodeModel HR_ATT_VERSION_CONFLICT = new ErrorCodeModel(72848, "配置已被其他管理员修改，请刷新后重试。");

    /**
     * 考勤设置-加班规则保存校验 72849~72851
     */
    ErrorCodeModel HR_ATT_OT_QUOTA_PERIOD_OVERLAP = new ErrorCodeModel(72849, "同一累计周期内，各条加班额度规则的日期类型不允许重叠");

    /**
     * 考勤设置-班次保存跨字段校验 72833~72839
     */
    ErrorCodeModel HR_ATT_SHIFT_SEGMENT_TIME_INVALID = new ErrorCodeModel(72833, "时段{0}：下班时间必须晚于上班时间");
    ErrorCodeModel HR_ATT_SHIFT_SEGMENT_OVERLAP = new ErrorCodeModel(72834, "相邻上班时段不得重叠");
    ErrorCodeModel HR_ATT_SHIFT_REST_NOT_IN_SEGMENT = new ErrorCodeModel(72835, "休息时段{0}：必须完整包含在同一工作时段允许的休息范围内");
    ErrorCodeModel HR_ATT_SHIFT_REST_OVERLAP = new ErrorCodeModel(72836, "休息时段之间不得重叠");
    ErrorCodeModel HR_ATT_SHIFT_THRESHOLD_REQUIRED = new ErrorCodeModel(72837, "开启严重迟到/旷工迟到后，阈值分钟及各时段上班缺卡时点必填");
    ErrorCodeModel HR_ATT_SHIFT_SEGMENT_THRESHOLD_INVALID = new ErrorCodeModel(72838, "时段{0}：需满足旷工迟到 > 严重迟到 > 迟到，且旷工迟到早于缺卡时点");
    ErrorCodeModel HR_ATT_SHIFT_LATE_STAY_DUPLICATE = new ErrorCodeModel(72839, "晚走次日晚到：同一晚走时长不允许重复配置");

    /**
     * 考勤设置-假期类型保存校验 72840~72844（删除校验 72852）
     */
    ErrorCodeModel HR_ATT_LEAVE_SCOPE_GROUP_DUPLICATE = new ErrorCodeModel(72840, "存在完全重复的适用人员条件组，请调整后再保存");
    ErrorCodeModel HR_ATT_LEAVE_LADDER_START_INVALID = new ErrorCodeModel(72841, "发放阶梯第一行必须从0年开始");
    ErrorCodeModel HR_ATT_LEAVE_LADDER_UPPER_INVALID = new ErrorCodeModel(72842, "发放阶梯只能有一条“满X年及以上”，且其起点必须最大");
    ErrorCodeModel HR_ATT_LEAVE_LADDER_BOUNDARY_INVALID = new ErrorCodeModel(72843, "发放阶梯相邻区间边界必须相等，不能重叠、留空档或出现结束年≤起始年");
    ErrorCodeModel HR_ATT_LEAVE_LADDER_QTY_INVALID = new ErrorCodeModel(72844, "发放数量必填、0~9999之间且为0.5的整数倍");
    ErrorCodeModel HR_ATT_LEAVE_TYPE_DELETE_ENABLED = new ErrorCodeModel(72852, "请先停用该假期类型后再删除!");
    ErrorCodeModel HR_ATT_LEAVE_TYPE_DUPLICATE_ENABLED = new ErrorCodeModel(72850, "当前组织已启用{0}“{1}”，请先停用后再操作");

    /**
     * 行政考勤-工作签到与签到记录 72845~72859
     */
    ErrorCodeModel HR_ATT_SIGN_IN_SETTING_VERSION_CONFLICT = new ErrorCodeModel(72845, "签到设置已被他人修改，请刷新后再保存");
    ErrorCodeModel HR_ATT_SIGN_IN_NOT_FOUND = new ErrorCodeModel(72846, "签到记录不存在或无权查看");
    ErrorCodeModel HR_ATT_SIGN_IN_SETTING_THRESHOLD_REQUIRED = new ErrorCodeModel(72847, "开启校验项后，对应阈值必填且在范围内");

    /**
     * 考勤设置-假期余额发放 72852~72858
     */
    ErrorCodeModel HR_ATT_BALANCE_LEAVE_TYPE_INVALID = new ErrorCodeModel(72853, "假期类型不存在或未启用限额发放");
    ErrorCodeModel HR_ATT_BALANCE_DECREASE_OVERFLOW = new ErrorCodeModel(72854, "调减数量超过批次可用余额");
    ErrorCodeModel HR_ATT_BALANCE_REVOKE_FORBID = new ErrorCodeModel(72855, "仅手动发放且未使用、未冻结的余额可撤回");
    ErrorCodeModel HR_ATT_BALANCE_EMPLOYEE_INVALID = new ErrorCodeModel(72857, "员工不存在或已离职");
    ErrorCodeModel HR_ATT_BALANCE_ADJUST_QTY_INVALID = new ErrorCodeModel(72859, "修改数量必须大于0且为0.5的正整数倍");
    ErrorCodeModel HR_ATT_BALANCE_BATCH_ADJUST_FORBID = new ErrorCodeModel(72860, "仅手动发放且未使用、未冻结的余额可修改");
    ErrorCodeModel HR_ATT_BALANCE_ADJUST_NEGATIVE_REMAIN = new ErrorCodeModel(72861, "调整后剩余数量不得小于0");

    /**
     * 考勤设置-考勤地点与Wi-Fi（72862~72866）
     */
    ErrorCodeModel HR_ATT_PLACE_GEO_REQUIRED = new ErrorCodeModel(72862, "考勤地点名称、详细地址和经纬度必须填写完整");
    ErrorCodeModel HR_ATT_PLACE_OVERLAP = new ErrorCodeModel(72863, "已有相邻考勤地点");
    ErrorCodeModel HR_ATT_WIFI_BSSID_INVALID = new ErrorCodeModel(72864, "Wi-Fi设备标识BSSID无效或不支持");
    ErrorCodeModel HR_ATT_WIFI_GROUP_DUPLICATE = new ErrorCodeModel(72865, "同一考勤组内不允许重复添加相同BSSID的Wi-Fi");

    /**
     * APP 考勤打卡 72866~72884
     */
    ErrorCodeModel HR_ATT_PUNCH_NO_GROUP = new ErrorCodeModel(72866, "当前未加入考勤组");
    ErrorCodeModel HR_ATT_PUNCH_NOT_REQUIRED = new ErrorCodeModel(72868, "当前无需打卡");
    ErrorCodeModel HR_ATT_PUNCH_CONTEXT_CHANGED = new ErrorCodeModel(72869, "考勤规则已变化，请刷新后重试");
    ErrorCodeModel HR_ATT_PUNCH_WINDOW_CLOSED = new ErrorCodeModel(72870, "当前不在可打卡时间范围内");
    ErrorCodeModel HR_ATT_PUNCH_NODE_COMPLETED = new ErrorCodeModel(72871, "当前节点已完成打卡");
    ErrorCodeModel HR_ATT_PUNCH_UPDATE_ON_TOO_LATE = new ErrorCodeModel(72872, "已超过应上班时间，无法更新上班打卡");
    ErrorCodeModel HR_ATT_PUNCH_UPDATE_EVENT_MISSING = new ErrorCodeModel(72873, "未找到可更新的打卡记录");
    ErrorCodeModel HR_ATT_PUNCH_UPDATE_ON_ABNORMAL = new ErrorCodeModel(730107, "异常上班打卡无法更新");
    ErrorCodeModel HR_ATT_PUNCH_UPDATE_FIELD_CANCEL_FAILED = new ErrorCodeModel(730108, "旧外勤审批取消失败，请刷新后重试");
    ErrorCodeModel HR_ATT_PUNCH_METHOD_NOT_MATCH = new ErrorCodeModel(72874, "当前位置或Wi-Fi不在考勤范围内");
    ErrorCodeModel HR_ATT_PUNCH_AUTO_DISABLED = new ErrorCodeModel(72875, "当前设备未开启自动打卡");
    ErrorCodeModel HR_ATT_PUNCH_CONCURRENT = new ErrorCodeModel(72876, "打卡正在处理中，请稍后重试");
    ErrorCodeModel HR_ATT_FIELD_FLOW_NOT_CONFIGURED = new ErrorCodeModel(72858, "尚未配置对应审批流程，请联系管理员");
    ErrorCodeModel HR_ATT_PUNCH_PARAM_INVALID = new ErrorCodeModel(72878, "打卡参数无效");
    ErrorCodeModel HR_ATT_PUNCH_EXTERNAL_RESULT = new ErrorCodeModel(72879, "当前外部考勤结果不能由原生打卡覆盖");

    /**
     * 打卡节点已失效：节点不存在或归属人员不匹配，需重新进入打卡页获取节点
     */
    ErrorCodeModel HR_ATT_PUNCH_NODE_INVALID = new ErrorCodeModel(72900, "节点已失效，请重新进入打卡页");
    /**
     * 考勤归属已变更：当前考勤组与节点记录不一致
     */
    ErrorCodeModel HR_ATT_PUNCH_GROUP_CHANGED = new ErrorCodeModel(72901, "考勤归属已变更，请刷新后重试");
    /**
     * 考勤数据计算中：日结果处于重算状态，需稍后重试
     */
    ErrorCodeModel HR_ATT_PUNCH_RECALCULATING = new ErrorCodeModel(72902, "考勤数据计算中，请稍后重试");
    /**
     * 打卡请求无效：操作类型超出允许范围
     */
    ErrorCodeModel HR_ATT_PUNCH_OPERATE_TYPE_INVALID = new ErrorCodeModel(72903, "打卡请求无效");
    /**
     * 自动打卡命中设备风险，需转人工打卡
     */
    ErrorCodeModel HR_ATT_PUNCH_DEVICE_RISK = new ErrorCodeModel(72904, "设备存在风险，请手动打卡");
    /**
     * 自动打卡触发时当前没有处于可打卡状态且未打卡的节点
     */
    ErrorCodeModel HR_ATT_PUNCH_NO_AVAILABLE_NODE = new ErrorCodeModel(72905, "当前没有可自动打卡节点");
    ErrorCodeModel HR_ATT_PUNCH_DEVICE_NOT_BOUND = new ErrorCodeModel(72880, "当前设备尚未绑定");
    ErrorCodeModel HR_ATT_PUNCH_LOCATION_INVALID = new ErrorCodeModel(72881, "定位坐标无效");
    ErrorCodeModel HR_ATT_PUNCH_RULE_FORBIDDEN = new ErrorCodeModel(72882, "当前不允许查看个人考勤规则");
    ErrorCodeModel HR_ATT_DEVICE_TOKEN_INVALID = new ErrorCodeModel(72883, "设备安全凭据无效，请重新绑定或联系管理员");
    ErrorCodeModel HR_ATT_PUNCH_GROUP_CONFLICT = new ErrorCodeModel(72884, "当前员工命中多个考勤组：{0}，请联系管理员处理");
    ErrorCodeModel HR_ATT_SIGN_IN_ACTIVE_EXISTS = new ErrorCodeModel(72885, "当前已有进行中的工作签到，请先签退");

    /**
     * 考勤设置-假期类型模板矩阵校验 72886~72890（PRD 3.4.5 类型驱动矩阵）
     */
    ErrorCodeModel HR_ATT_LEAVE_TEMPLATE_FIXED_UNLIMITED = new ErrorCodeModel(72886, "{0}固定不限额、不可修改，请勿将「是否限额」设置为限额");
    ErrorCodeModel HR_ATT_LEAVE_TEMPLATE_NO_GRANT_RULE = new ErrorCodeModel(72887, "{0}不展示发放规则，请勿提交发放规则相关配置");
    ErrorCodeModel HR_ATT_LEAVE_TEMPLATE_COMPENSATORY_FIXED = new ErrorCodeModel(72888, "调休假固定限额、不可修改，请勿将「是否限额」设置为不限额");
    ErrorCodeModel HR_ATT_LEAVE_TEMPLATE_RULE_REQUIRED = new ErrorCodeModel(72889, "{0}选择「限额」时必须配置发放规则");
    ErrorCodeModel HR_ATT_LEAVE_TEMPLATE_RULE_FORBIDDEN = new ErrorCodeModel(72890, "{0}选择「不限额」时不得配置发放规则");

    /**
     * 考勤设置-假期类型保存校验补充 72891~72892
     */
    ErrorCodeModel HR_ATT_LEAVE_TEMPLATE_TYPE_IMMUTABLE = new ErrorCodeModel(72891, "假期保存后模板类型不可修改，如需转换请先停用该假期并新增正确类型");
    ErrorCodeModel HR_ATT_LEAVE_NAME_DUPLICATE = new ErrorCodeModel(72892, "假期名称已存在，请更换名称");

    /**
     * 考勤组人员范围冲突（保存/修改时不可解） 72893
     */
    ErrorCodeModel HR_ATT_GROUP_SCOPE_CONFLICT = new ErrorCodeModel(72893, "当前考勤组与\"{0}\"的人员范围冲突，请修改设置。");

    /**
     * 考勤-工作签到签退 72894~72897
     */
    ErrorCodeModel HR_ATT_SIGN_OUT_WINDOW_CLOSED = new ErrorCodeModel(72894, "签退入口已关闭：已过签退截止时间或该记录已不在签到中状态");
    ErrorCodeModel HR_ATT_SIGN_OUT_FOLLOW_UP_PARAM_INVALID = new ErrorCodeModel(72895, "跟进参数不符合当前对象类型或签到设置要求");
    ErrorCodeModel HR_ATT_SIGN_IN_OUT_APPLY_INVALID = new ErrorCodeModel(72896, "关联外出申请已失效，请移除关联后重新提交");
    ErrorCodeModel HR_ATT_SIGN_IN_OBJECT_REQUIRED = new ErrorCodeModel(72897, "请先选择拜访对象");


    /**
     * 行政考勤申请组 72950~72999
     */
    ErrorCodeModel HR_ATT_APPLY_NOT_FOUND = new ErrorCodeModel(72950, "考勤申请不存在或无权操作");
    ErrorCodeModel HR_ATT_APPLY_STATUS_INVALID = new ErrorCodeModel(72951, "当前申请状态不允许执行该操作");
    ErrorCodeModel HR_ATT_APPLY_TIME_INVALID = new ErrorCodeModel(72952, "申请时间或时长不合法");
    ErrorCodeModel HR_ATT_APPLY_TIME_CONFLICT = new ErrorCodeModel(72953, "申请时间与已有审批中或已通过申请冲突");
    ErrorCodeModel HR_ATT_APPLY_FLOW_NOT_CONFIGURED = new ErrorCodeModel(72954, "当前申请场景未配置审批流程");
    ErrorCodeModel HR_ATT_PATCH_NODE_OCCUPIED = new ErrorCodeModel(72955, "该补卡节点已有审批中或已通过的申请");
    ErrorCodeModel HR_ATT_PATCH_RULE_INVALID = new ErrorCodeModel(72956, "补卡节点、时间窗口或次数限制不满足");
    ErrorCodeModel HR_ATT_APPLY_IDEMPOTENT_CONFLICT = new ErrorCodeModel(72957, "幂等请求号已用于其他申请内容");
    ErrorCodeModel HR_ATT_APPLY_BALANCE_INSUFFICIENT = new ErrorCodeModel(72958, "假期余额不足");
    ErrorCodeModel HR_ATT_APPLY_EVENT_PROCESSING = new ErrorCodeModel(72959, "申请生效任务正在处理中");
    ErrorCodeModel HR_ATT_OVERTIME_TIME_NOT_ALLOWED = new ErrorCodeModel(72960, "所选时段不在可加班时段内或低于最小加班时长");
    ErrorCodeModel HR_EMPLOYEE_STATUS_INVALID = new ErrorCodeModel(72961, "当前员工已离职，无法发起申请");
    ErrorCodeModel HR_USER_WITHOUT_EMPLOYEE_STATUS_INVALID = new ErrorCodeModel(72962, "当前用户未关联员工档案，无法发起申请");
    ErrorCodeModel HR_ATT_LEAVE_TYPE_LIMIT_ONE = new ErrorCodeModel(72963, "【年假、产假、产检假、调休假】各类型启用数量不能超过1条，当前已存在多条！");
    ErrorCodeModel HR_ATT_PATCH_DATE_NO_NODE = new ErrorCodeModel(72964, "该日期不存在可补卡异常记录");
    ErrorCodeModel HR_ATT_LEAVE_NOT_APPLICABLE = new ErrorCodeModel(72965, "当前员工不适用该假期");
    ErrorCodeModel HR_ATT_LEAVE_DATE_TYPE_INVALID = new ErrorCodeModel(72966, "申请日期不符合假期计入规则");
    ErrorCodeModel HR_ATT_LEAVE_DURATION_RULE_INVALID = new ErrorCodeModel(72967, "请假时长不符合单次或步长规则");
    ErrorCodeModel HR_ATT_LEAVE_CUMULATIVE_LIMIT = new ErrorCodeModel(72968, "超过累计请假上限");
    ErrorCodeModel HR_ATT_LEAVE_SUBMIT_LIMIT = new ErrorCodeModel(72969, "不符合提交时间限制");
    ErrorCodeModel HR_ATT_LEAVE_QUALIFICATION_INVALID = new ErrorCodeModel(72970, "不符合假期申请资格");
    ErrorCodeModel HR_ATT_LEAVE_PROOF_REQUIRED = new ErrorCodeModel(72971, "请上传请假证明");
    ErrorCodeModel HR_ATT_LEAVE_HANDOVER_INVALID = new ErrorCodeModel(72972, "请填写有效工作交接人");
    ErrorCodeModel HR_ATT_LEAVE_MATERNITY_LIMIT = new ErrorCodeModel(72973, "当前生育情况最多可休{0}天产假（已扣除关联产检假），请调整申请时间");
    ErrorCodeModel HR_ATT_LEAVE_PRENATAL_LIMIT = new ErrorCodeModel(72974, "已怀孕{0}个月，对应孕月可享产检假{1}天；已用{2}天，本次申请{3}天，超出额度。请缩短请假时长，未使用的孕月额度不结转。");
    ErrorCodeModel HR_ATT_APPLY_TYPE_INVALID = new ErrorCodeModel(72975, "申请类型无效");
    ErrorCodeModel HR_ATT_APPLY_PARAM_REQUIRED = new ErrorCodeModel(72976, "申请必填参数缺失");
    ErrorCodeModel HR_ATT_APPLY_DETAIL_NOT_FOUND = new ErrorCodeModel(72977, "申请差异明细不存在");
    ErrorCodeModel HR_ATT_APPLY_FILE_UNSUPPORTED = new ErrorCodeModel(72978, "补卡申请不支持附件");
    ErrorCodeModel HR_ATT_APPLY_FILE_INVALID = new ErrorCodeModel(72979, "附件维护参数或关联无效");
    ErrorCodeModel HR_ATT_LEAVE_SNAPSHOT_INVALID = new ErrorCodeModel(72980, "请假明细快照不完整或不合法");
    ErrorCodeModel HR_ATT_APPLY_REASON_INVALID = new ErrorCodeModel(72981, "申请事由必填且长度超限");
    ErrorCodeModel HR_ATT_OUT_TYPE_INVALID = new ErrorCodeModel(72982, "外出类型无效");
    ErrorCodeModel HR_ATT_OUT_VISIT_INVALID = new ErrorCodeModel(72983, "外出拜访行地点与对象必须成对填写");
    ErrorCodeModel HR_ATT_TRAVEL_SEGMENT_REQUIRED = new ErrorCodeModel(72984, "请填写出差行程");
    ErrorCodeModel HR_ATT_TRAVEL_SEGMENT_INVALID = new ErrorCodeModel(72985, "出差行程不完整或半日区间重叠");
    ErrorCodeModel HR_ATT_TRAVEL_OBJECT_INVALID = new ErrorCodeModel(72986, "出差关联对象不完整或重复");
    ErrorCodeModel HR_ATT_TRAVEL_EXPENSE_INVALID = new ErrorCodeModel(72987, "出差报销关联无效或已结算");
    ErrorCodeModel HR_ATT_OVERTIME_RULE_INVALID = new ErrorCodeModel(72988, "加班规则字段缺失或不合法");
    ErrorCodeModel HR_ATT_PATCH_DETAIL_INVALID = new ErrorCodeModel(72989, "补卡明细字段不完整或不合法");
    ErrorCodeModel HR_ATT_APPLY_RELATED_EMPLOYEE_INVALID = new ErrorCodeModel(72990, "申请关联人员无效或不可用");
    ErrorCodeModel HR_ATT_APPLY_RELATED_EMPLOYEE_DUPLICATE = new ErrorCodeModel(72991, "申请关联人员重复");
    ErrorCodeModel HR_ATT_APPLY_GROUP_CHANGED = new ErrorCodeModel(72992, "申请所属考勤组已变更，请刷新后重试");
    ErrorCodeModel HR_ATT_LEAVE_MATERNITY_FIELD_REQUIRED = new ErrorCodeModel(72993, "产假申请的预产期、生育状态、胎次等信息不完整");
    ErrorCodeModel HR_ATT_LEAVE_PRENATAL_RULE_NOT_MATCHED = new ErrorCodeModel(72994, "填写的已怀孕月数未匹配到产检假规则，请核对月数或联系考勤管理员");
    ErrorCodeModel HR_ATT_MATERNITY_EDIT_EXPIRED = new ErrorCodeModel(73010, "超过产假申请结束后30日的修改期限");
    ErrorCodeModel HR_ATT_LEAVE_TYPE_INVALID = new ErrorCodeModel(72996, "假期类型不存在或不属于当前组织");
    ErrorCodeModel HR_ATT_OVERTIME_RULE_AMBIGUOUS = new ErrorCodeModel(72997, "当前没有唯一适用的加班规则，请联系考勤管理员处理");
    ErrorCodeModel HR_ATT_OVERTIME_DATE_NOT_ALLOWED = new ErrorCodeModel(72998, "当前日期类型不允许加班");
    ErrorCodeModel HR_ATT_OVERTIME_SPAN_INVALID = new ErrorCodeModel(72898, "加班时间跨度超出规则限制");
    ErrorCodeModel HR_ATT_OVERTIME_SUBMIT_WINDOW_INVALID = new ErrorCodeModel(72899, "当前不在可提交时间范围内");
    ErrorCodeModel HR_ATT_OVERTIME_QUOTA_EXCEED = new ErrorCodeModel(72856, "加班时长超出额度限制，不可申请");
    ErrorCodeModel HR_ATT_OVERTIME_CALC_PUNCH_ONLY = new ErrorCodeModel(72867, "当前加班按打卡时长计算，无需提交申请");
    ErrorCodeModel HR_ATT_OVERTIME_COMP_INVALID = new ErrorCodeModel(72810, "加班补偿选择与加班规则不符");
    ErrorCodeModel HR_ATT_APPLY_SOURCE_READONLY = new ErrorCodeModel(72999, "导入或管理员维护的申请仅支持查看，不支持编辑或变更");
    ErrorCodeModel HR_ATT_GROUP_SCOPE_ITEM_INVALID = new ErrorCodeModel(72851, "考勤组人员范围声明不完整：{0}");

    /**
     * 行政考勤加班规则范围与裁决 72906~72910
     */
    ErrorCodeModel HR_ATT_OVERTIME_DEPT_ORG_MISMATCH = new ErrorCodeModel(72906, "加班申请部门不属于当前组织");
    ErrorCodeModel HR_ATT_OVERTIME_RULE_DEFAULT_CANNOT_DELETE = new ErrorCodeModel(72907, "默认加班规则不允许删除");
    ErrorCodeModel HR_ATT_OVERTIME_SCOPE_REQUIRED = new ErrorCodeModel(72908, "自定义加班规则必须配置适用范围");
    ErrorCodeModel HR_ATT_OVERTIME_SCOPE_OBJECT_INVALID = new ErrorCodeModel(72909, "加班规则适用对象不存在或不属于当前组织：{0}");
    ErrorCodeModel HR_ATT_OVERTIME_SCOPE_CONFLICT = new ErrorCodeModel(72910, "加班规则适用范围与已有规则重复：{0}");

    /**
     * 行政考勤-班次 72911
     */
    ErrorCodeModel HR_ATT_SHIFT_NAME_DUPLICATE = new ErrorCodeModel(72911, "当前名称已存在，请修改后保存！");

    /**
     * 行政考勤出差报销关联 730000~
     */
    ErrorCodeModel HR_ATT_TRAVEL_EXPENSE_BOUND = new ErrorCodeModel(730000, "差旅报销单已被其他出差申请关联");

    /**
     * 行政考勤 PC 统计 730001~
     */
    ErrorCodeModel HR_ATT_STAT_PARAM_INVALID = new ErrorCodeModel(730001, "考勤统计查询参数无效");
    ErrorCodeModel HR_ATT_STAT_EXPORT_OVERFLOW = new ErrorCodeModel(730002, "考勤统计导出数据超出工作簿上限，请缩小查询范围");

    /**
     * 行政考勤确认流程 730003~
     */
    ErrorCodeModel HR_ATT_CONFIRM_PREVIEW_EXPIRED = new ErrorCodeModel(730003, "确认预览已过期，请重新预览");
    ErrorCodeModel HR_ATT_CONFIRM_PREVIEW_CHANGED = new ErrorCodeModel(730004, "确认范围或正式考勤已变化，请重新预览");
    ErrorCodeModel HR_ATT_CONFIRM_SCOPE_CHANGED = new ErrorCodeModel(730005, "确认人员范围或权限已变化，请重新选择");
    ErrorCodeModel HR_ATT_CONFIRM_DAY_MISSING = new ErrorCodeModel(730006, "{0} 缺少 {1} 月考勤日结果，请补齐考勤数据或调整确认范围");
    ErrorCodeModel HR_ATT_CONFIRM_MONTH_CONFLICT = new ErrorCodeModel(730007, "{0} 在 {1} 月已有发送中的确认单，请先处理原确认单");
    ErrorCodeModel HR_ATT_CONFIRM_CHECK_REQUIRED = new ErrorCodeModel(730008, "请完成确认范围与底稿核对");
    ErrorCodeModel HR_ATT_CONFIRM_SEND_FAILED = new ErrorCodeModel(730009, "人员确认发送失败，请重试");
    ErrorCodeModel HR_ATT_CONFIRM_ALREADY_SENT = new ErrorCodeModel(730010, "该人员确认单已经发送");
    ErrorCodeModel HR_ATT_CONFIRM_REVISION_INVALID = new ErrorCodeModel(730011, "底稿修订尚未通过校验");
    ErrorCodeModel HR_ATT_CONFIRM_SUBMIT_BUSY = new ErrorCodeModel(730012, "确认单正在提交，请稍后重试");
    ErrorCodeModel HR_ATT_CONFIRM_FILE_INVALID = new ErrorCodeModel(730013, "底稿文件无效或含非法修订，请重新下载底稿");
    ErrorCodeModel HR_ATT_CONFIRM_SIGNATURE_MISSING = new ErrorCodeModel(730014, "请先保存本人电子签名");
    ErrorCodeModel HR_ATT_CONFIRM_SCHEDULE_FAILED = new ErrorCodeModel(730015, "考勤确认日程创建失败，系统将重试");
    ErrorCodeModel HR_ATT_CONFIRM_MESSAGE_FAILED = new ErrorCodeModel(730016, "考勤确认消息发送失败，系统将重试");
    ErrorCodeModel HR_ATT_CONFIRM_AUTO_TIME_INVALID = new ErrorCodeModel(730017, "请正确设置系统自动确认的发送后天数和时刻");
    ErrorCodeModel HR_ATT_CONFIRM_SCHEDULE_TIME_INVALID = new ErrorCodeModel(730018, "请正确设置晚于本次发送时间的日程时间");
    ErrorCodeModel HR_ATT_CONFIRM_TIME_ORDER_INVALID = new ErrorCodeModel(730019, "日程时间不得晚于系统自动确认时间");
    ErrorCodeModel HR_ATT_CONFIRM_REMIND_TIME_INVALID = new ErrorCodeModel(730020, "请设置有效的日程提前提醒小时数");

    /**
     * 行政考勤配置保存 730021~730021
     */
    ErrorCodeModel HR_ATT_GROUP_SAVE_FAILED = new ErrorCodeModel(730021, "考勤组保存失败");

    /**
     * 考勤确认导出与历史签名读取 730022~730023。
     */
    ErrorCodeModel HR_ATT_CONFIRM_SIGNATURE_READ_FAILED = new ErrorCodeModel(730022, "历史签名图片读取失败，请重试或联系管理员检查原始文件");
    ErrorCodeModel HR_ATT_CONFIRM_EXPORT_FAILED = new ErrorCodeModel(730023, "考勤确认文件生成或下载失败，请重试");

    /**
     * 考勤导出下载前权限复核失败。
     */
    ErrorCodeModel HR_ATT_RECORD_EXPORT_SCOPE_CHANGED = new ErrorCodeModel(730024, "员工权限已变化，请按最新权限重新导出");
    ErrorCodeModel E730025 = new ErrorCodeModel(730025, "审批中及通过后7天内的审批单可维护附件");

    /**
     * 法定节假日标准数据存在日期、性质或归属冲突。
     */
    ErrorCodeModel HR_ATT_HOLIDAY_LEGAL_DATA_INVALID = new ErrorCodeModel(730026, "法定节假日标准数据存在日期、类型或归属冲突，无法生成");

    /**
     * 批量生成结束后存在失败的组织年度事务，不能作为全部成功返回。
     */
    ErrorCodeModel HR_ATT_HOLIDAY_GENERATE_FAILED = new ErrorCodeModel(730027, "法定节假日生成有{0}项失败，请查看任务日志");

    /**
     * 工作签到对象当前不可选择，要求显式切换通用跟进。
     */
    ErrorCodeModel HR_ATT_SIGN_OUT_OBJECT_UNAVAILABLE = new ErrorCodeModel(730028, "原拜访对象当前不可用，请切换为无对象通用跟进后签退");

    /**
     * 考勤申请保存与取消链路语义化 730029。
     *
     * <p>与 72985「出差行程不完整或半日区间重叠」解耦：同城出差是行程内容不合规而非行程不完整，
     * 单独错误码便于前端给出精确提示，也避免与区间重叠混淆排查方向。</p>
     */
    ErrorCodeModel HR_ATT_TRAVEL_SAME_CITY = new ErrorCodeModel(730029, "出差目的地不得与出发地相同");

    /**
     * 外出申请已产生关联工作签到，禁止取消以保持外出与签到事实一致。
     */
    ErrorCodeModel HR_ATT_OUT_CANCEL_HAS_SIGN_IN = new ErrorCodeModel(730030, "该外出申请已有签到记录，不能发起取消");

    /**
     * 考勤设置操作日志 Outbox 登记失败，配置事务回滚。
     */
    ErrorCodeModel HR_ATT_OPERATION_LOG_ENQUEUE_FAILED = new ErrorCodeModel(730031, "考勤设置保存失败，请重试");

    /**
     * 产假及产检假按不同生育情形给出具体字段提示。
     */
    ErrorCodeModel HR_ATT_MATERNITY_FERTILITY_STATUS_INVALID = new ErrorCodeModel(730032, "请选择有效的生育情况");
    ErrorCodeModel HR_ATT_LEAVE_EXPECTED_DATE_REQUIRED = new ErrorCodeModel(730033, "请选择预产期");
    ErrorCodeModel HR_ATT_MATERNITY_BABY_COUNT_INVALID = new ErrorCodeModel(730034, "请填写大于0的胎儿数量");
    ErrorCodeModel HR_ATT_MATERNITY_DYSTOCIA_INVALID = new ErrorCodeModel(730035, "请选择有效的是否难产选项");
    ErrorCodeModel HR_ATT_MATERNITY_MISCARRIAGE_MONTH_INVALID = new ErrorCodeModel(730036, "请选择流产时是否满4个月");
    ErrorCodeModel HR_ATT_DEVICE_OWNED_BY_OTHER = new ErrorCodeModel(730037, "当前设备已绑定其他员工，无法设置自动打卡");

    /**
     * 产检假提交时必须填写正整数孕月，允许不完整草稿保存。
     */
    ErrorCodeModel HR_ATT_LEAVE_PREGNANCY_MONTH_INVALID = new ErrorCodeModel(730038, "请填写已怀孕的月数，例如怀孕2个月填写2（须为正整数）");

    /**
     * 小时制请假区间均为无排班节假日时，不将空覆盖误作有效的0时长。
     */
    ErrorCodeModel HR_ATT_LEAVE_HOLIDAY_NO_SHIFT = new ErrorCodeModel(730039, "所选日期为节假日且未排班，无需请假");

    /**
     * 确认底稿导入时，定位被修改的每日只读字段。
     */
    ErrorCodeModel HR_ATT_CONFIRM_READONLY_FIELD_CHANGED = new ErrorCodeModel(730044, "每日考勤明细第{0}行的“{1}”为只读内容，不允许修改");
    /**
     * 确认底稿修改时长后，逐行校验修订说明。
     */
    ErrorCodeModel HR_ATT_CONFIRM_REVISION_REASON_INVALID = new ErrorCodeModel(730045, "每日考勤明细第{0}行的修订说明不合法：修改时长时必填，最多500字");

    /**
     * 确认底稿必须与本次导入使用同一预览及数据版本。
     */
    ErrorCodeModel HR_ATT_CONFIRM_FILE_PREVIEW_MISMATCH = new ErrorCodeModel(730046, "底稿与当前预览不匹配，请在当前确认数据页重新下载底稿后导入");

    /**
     * 加班申请校验按具体失败分支提示，限制值与北京时间作为国际化参数返回。
     */
    ErrorCodeModel HR_ATT_OVERTIME_SUBMIT_TOO_EARLY = new ErrorCodeModel(730047, "加班申请最早可在开始前{0}天内提交，请于{1}及以后提交（北京时间）");
    ErrorCodeModel HR_ATT_OVERTIME_SUBMIT_BEFORE_START_EXPIRED = new ErrorCodeModel(730048, "加班申请须至少提前{0}天提交，最晚提交时间为{1}（北京时间），当前已超时");
    ErrorCodeModel HR_ATT_OVERTIME_SUBMIT_AFTER_END_EXPIRED = new ErrorCodeModel(730049, "加班申请须在结束后{0}天内提交，最晚提交时间为{1}（北京时间），当前已超时");
    ErrorCodeModel HR_ATT_OVERTIME_SPAN_DAYS_EXCEEDED = new ErrorCodeModel(730050, "加班开始日期与结束日期最多相差{0}天，请缩短申请日期范围");
    ErrorCodeModel HR_ATT_OVERTIME_SPAN_HOURS_EXCEEDED = new ErrorCodeModel(730051, "加班开始至结束的连续时长不得超过{0}小时，请缩短申请时段");
    ErrorCodeModel HR_ATT_OVERTIME_TIME_REQUIRED = new ErrorCodeModel(730052, "请填写加班开始时间和结束时间");
    ErrorCodeModel HR_ATT_OVERTIME_END_NOT_AFTER_START = new ErrorCodeModel(730053, "加班结束时间必须晚于开始时间");
    ErrorCodeModel HR_ATT_OVERTIME_TIME_STEP_INVALID = new ErrorCodeModel(730054, "加班申请时长须为{0}分钟的整数倍，请调整开始或结束时间");
    ErrorCodeModel HR_ATT_OVERTIME_EVALUATION_RANGE_EXCEEDED = new ErrorCodeModel(730055, "单次加班申请的开始日期与结束日期须相差小于{0}天，请拆分申请");
    ErrorCodeModel HR_ATT_OVERTIME_DAY_RULE_MISSING = new ErrorCodeModel(730056, "未能确定{0}的考勤日期类型，请联系考勤管理员检查考勤日历");
    ErrorCodeModel HR_ATT_OVERTIME_DATE_RULE_MISSING = new ErrorCodeModel(730057, "{0}缺少适用的日期类型加班规则，请联系考勤管理员补齐配置");
    ErrorCodeModel HR_ATT_OVERTIME_WORKDAY_NOT_ALLOWED = new ErrorCodeModel(730058, "{0}为工作日，当前加班规则不允许工作日加班");
    ErrorCodeModel HR_ATT_OVERTIME_RESTDAY_NOT_ALLOWED = new ErrorCodeModel(730059, "{0}为休息日，当前加班规则不允许休息日加班");
    ErrorCodeModel HR_ATT_OVERTIME_HOLIDAY_NOT_ALLOWED = new ErrorCodeModel(730060, "{0}为节假日，当前加班规则不允许节假日加班");
    ErrorCodeModel HR_ATT_OVERTIME_NO_EFFECTIVE_INTERVAL = new ErrorCodeModel(730061, "{0}排除不允许加班的时段和休息时间后，无可计入的加班时长，请调整申请时段");
    ErrorCodeModel HR_ATT_OVERTIME_BEFORE_WORK_MIN_NOT_MET = new ErrorCodeModel(730062, "{0}上班前的有效加班时长不足规则要求的{1}小时，无法计入加班");
    ErrorCodeModel HR_ATT_OVERTIME_REST_MIN_NOT_MET = new ErrorCodeModel(730063, "{0}班内休息时段的有效加班时长不足规则要求的{1}小时，无法计入加班");
    ErrorCodeModel HR_ATT_OVERTIME_AFTER_WORK_MIN_NOT_MET = new ErrorCodeModel(730064, "{0}下班后的有效加班时长不足规则要求的{1}小时，无法计入加班");
    ErrorCodeModel HR_ATT_OVERTIME_DAY_MIN_NOT_MET = new ErrorCodeModel(730065, "{0}的有效加班总时长不足规则要求的{1}小时，无法计入加班");
    ErrorCodeModel HR_ATT_OVERTIME_DAY_ROUNDED_ZERO = new ErrorCodeModel(730066, "{0}按天取整后为0天（{1}小时折算1天），请调整申请时段或联系管理员核对取整规则");
    ErrorCodeModel HR_ATT_OVERTIME_HOUR_ROUNDED_ZERO = new ErrorCodeModel(730067, "{0}按0.5小时取整后为0小时，请调整申请时段或联系管理员核对取整规则");
    ErrorCodeModel HR_ATT_OVERTIME_QUOTA_DETAILS_EXCEEDED = new ErrorCodeModel(730068, "{0}至{1}的加班额度为{2}小时，审批中及已通过申请已占用{3}小时，本次申请{4}小时，合计超出额度，无法申请");
    ErrorCodeModel HR_ATT_OVERTIME_COMP_CHOICE_REQUIRED = new ErrorCodeModel(730069, "{0}的加班规则要求员工选择补偿方式，请选择加班费或转调休");
    ErrorCodeModel HR_ATT_OVERTIME_RULE_DAY_HOURS_INVALID = new ErrorCodeModel(730070, "加班规则的日时长折算配置不合法，须为1至24小时且为0.5小时的整数倍，请联系考勤管理员");
    ErrorCodeModel HR_ATT_OVERTIME_RULE_UNIT_INVALID = new ErrorCodeModel(730071, "加班规则的时长单位配置不合法，仅支持天或小时，请联系考勤管理员");
    ErrorCodeModel HR_ATT_OVERTIME_RULE_ROUND_MODE_INVALID = new ErrorCodeModel(730072, "加班规则的取整方式配置不合法，请联系考勤管理员设置向下取整、向上取整或四舍五入");
    ErrorCodeModel HR_ATT_OVERTIME_RULE_SETTLE_TYPE_INVALID = new ErrorCodeModel(730073, "加班规则的结算方式未配置或不合法，请联系考勤管理员");
    ErrorCodeModel HR_ATT_OVERTIME_RULE_COMP_RATIO_INVALID = new ErrorCodeModel(730074, "加班规则的调休目标或换算比例配置不合法，比例须为0.10至5.00且最多两位小数，请联系考勤管理员");
    ErrorCodeModel HR_ATT_OVERTIME_COMP_TARGET_INVALID = new ErrorCodeModel(730075, "加班规则关联的调休假不可用，或每日换算时长不合法，请联系考勤管理员检查假期状态、类型及换算配置");
    ErrorCodeModel HR_ATT_OVERTIME_COMP_CALCULATION_OVERFLOW = new ErrorCodeModel(730076, "加班转调休的计算结果超出支持范围，请联系考勤管理员检查换算配置");
    ErrorCodeModel HR_ATT_OVERTIME_DATE_PUNCH_ONLY = new ErrorCodeModel(730077, "{0}的加班规则按打卡时长计算，无需提交加班申请");

    /**
     * 关联产假额度不足与孕月产检额度超限分别提示。
     */
    ErrorCodeModel HR_ATT_LEAVE_PRENATAL_MATERNITY_LIMIT = new ErrorCodeModel(730078, "本次产检假计入最近一轮有效产假后超出该轮额度，请调整申请时长或联系考勤管理员核对产假额度");

    /**
     * 钉钉按列名导入的文件结构、来源值与审批编号校验。
     */
    ErrorCodeModel HR_ATT_IMPORT_COLUMNS_INVALID = new ErrorCodeModel(730079,
            "文件【{0}】的{1}导入表头不合法；缺少必需列：{2}；重复必需列及列位置：{3}");
    ErrorCodeModel HR_ATT_IMPORT_BILL_CODE_OCCUPIED = new ErrorCodeModel(730080,
            "审批编号【{0}】已被其他申请占用，本行未导入，原数据未变。");
    ErrorCodeModel HR_ATT_IMPORT_BILL_CODE_DUPLICATED = new ErrorCodeModel(730081,
            "审批编号【{0}】在本批次待导入数据中重复，本行未导入。");
    ErrorCodeModel HR_ATT_IMPORT_BILL_CODE_INVALID = new ErrorCodeModel(730082, "审批编号为空或超过64字符");
    ErrorCodeModel HR_ATT_IMPORT_TYPE_NAME_INVALID = new ErrorCodeModel(730083, "申请类型名称超过128字符");
    ErrorCodeModel HR_ATT_IMPORT_FLOW_STATUS_INVALID = new ErrorCodeModel(730084, "审批状态与审批结果不一致");

    /**
     * 多程出差必须按一致的审批头聚合成整单，失败时保留全部来源行。
     */
    ErrorCodeModel HR_ATT_IMPORT_TRAVEL_GROUP_INVALID = new ErrorCodeModel(730112,
            "出差审批编号【{0}】的多程数据不可合并：{1}；涉及来源行：{2}，整单未导入。");

    /**
     * 调休余额必须按配置的有效月数生成到期日期，非法配置不能静默发放为永久有效。
     */
    ErrorCodeModel HR_ATT_COMP_VALID_MONTHS_INVALID = new ErrorCodeModel(730085, "调休假有效期配置不合法，请联系考勤管理员设置为1至12个月后重试");

    /**
     * 余额消费迁移必须与批次和原申请流水对账一致。
     */
    ErrorCodeModel HR_ATT_BALANCE_ALLOCATION_INVALID = new ErrorCodeModel(730086,
            "假期余额消费归属与批次数据不一致，请联系管理员核对后重试");

    /** 月度确认不得将缺失逐日依据的跨日申请按当前规则重新分摊。 */
    ErrorCodeModel HR_ATT_CONFIRM_APPLY_DAY_MISSING = new ErrorCodeModel(730087,
            "考勤业务{0}缺少有效的逐日冻结时长，请补齐数据后重新预览");

    /**
     * 弹性班次只允许配置一个工作时段。
     */
    ErrorCodeModel HR_ATT_SHIFT_ELASTIC_SEGMENT_COUNT = new ErrorCodeModel(730088, "弹性时间班次只能设置一个工作时段");

    /**
     * 班次上班打卡窗口必须早于本段计划下班时间。
     */
    ErrorCodeModel HR_ATT_SHIFT_ON_WINDOW_END_INVALID = new ErrorCodeModel(730089,
            "时段{0}：上班打卡窗口结束时间必须早于应下班时间，请调整缺卡阈值或晚到额度");

    /**
     * 取消申请会使审批中的补卡目标失效。
     */
    ErrorCodeModel HR_ATT_CANCEL_HAS_APPROVING_PATCH = new ErrorCodeModel(730090, "存在正在审批中的补卡申请{0}，请先处理该申请");

    /**
     * 补卡目标节点关联的申请正在取消。
     */
    ErrorCodeModel HR_ATT_PATCH_TARGET_CANCELLING = new ErrorCodeModel(730091, "该补卡节点关联的考勤申请{0}正在取消，请先处理该申请");

    /** 无月内考勤事实的人员自动排除后，不得创建空确认单。 */
    ErrorCodeModel HR_ATT_CONFIRM_NO_ELIGIBLE_EMPLOYEE = new ErrorCodeModel(730092,
            "所选范围内暂无有效考勤记录，无需下发考勤确认");

    /** 原异常或拟补时间超过迟到/早退允许时长，不得误报为次数不足。 */
    ErrorCodeModel HR_ATT_PATCH_LATE_LIMIT_EXCEEDED = new ErrorCodeModel(730093,
            "迟到{0}分钟，超过允许补卡的{1}分钟上限，不允许补卡");
    ErrorCodeModel HR_ATT_PATCH_EARLY_LIMIT_EXCEEDED = new ErrorCodeModel(730094,
            "早退{0}分钟，超过允许补卡的{1}分钟上限，不允许补卡");
    ErrorCodeModel HR_ATT_PATCH_QUOTA_EXHAUSTED = new ErrorCodeModel(730095,
            "本月可用补卡次数已用完，不允许补卡");

    /** 补卡申请日期按当前生效考勤组设置独立校验。 */
    ErrorCodeModel HR_ATT_PATCH_TODAY_ONLY = new ErrorCodeModel(730096,
            "当前考勤组仅允许申请当天的补卡，请重新选择异常日期");
    ErrorCodeModel HR_ATT_PATCH_DATE_RANGE_EXCEEDED = new ErrorCodeModel(730097,
            "当前考勤组仅允许申请{0}至{1}的补卡，请重新选择异常日期");
    ErrorCodeModel HR_ATT_PATCH_FUTURE_DATE_NOT_ALLOWED = new ErrorCodeModel(730098,
            "不允许申请未来日期的补卡，请选择今天或之前的异常日期");

    /**
     * 产检假月份区间必须连续覆盖，且仅最后一段无上限。
     */
    ErrorCodeModel HR_ATT_LEAVE_PRENATAL_RANGE_INVALID = new ErrorCodeModel(730099,
            "产检假月份规则须从第1个月连续设置，不得有空档或重叠，且仅最后一段不设上限");

    ErrorCodeModel HR_ATT_OVERTIME_DAY_CONFLICT = new ErrorCodeModel(730100,
            "加班申请在{0}已有单据{1}，同一天只能申请一次加班");
    ErrorCodeModel HR_ATT_OVERTIME_WORK_TIME_CONFLICT = new ErrorCodeModel(730101,
            "加班申请与正常工作时段重叠（{0} 至 {1}），请调整申请时间");

    ErrorCodeModel HR_ATT_FIELD_PUNCH_DISABLED = new ErrorCodeModel(730102,
            "当前考勤组未开启外勤打卡，请在考勤范围内打卡");
    ErrorCodeModel HR_ATT_FIELD_PHOTO_REQUIRED = new ErrorCodeModel(730103,
            "当前考勤组要求外勤打卡拍照，请拍照后提交");

    ErrorCodeModel HR_ATT_PATCH_TIME_OUTSIDE_WINDOW = new ErrorCodeModel(730104,
            "补卡时间须在 {0} 至 {1} 之间，请重新选择");
    ErrorCodeModel HR_ATT_PATCH_NO_AVAILABLE_TIME = new ErrorCodeModel(730105,
            "当前节点没有可选的补卡时间，请刷新后重试");

    /** 页面查看的确认发送版本已失效，不能将旧页面操作套用到新版本。 */
    ErrorCodeModel HR_ATT_CONFIRM_VERSION_CHANGED = new ErrorCodeModel(730106,
            "确认单已更新，请刷新后重新查看");

    /** Wi-Fi名称为空白或系统未知占位值。 */
    ErrorCodeModel HR_ATT_WIFI_SSID_INVALID = new ErrorCodeModel(730109,
            "Wi-Fi名称SSID无效，请重新获取");

    /** 加班取消时本单发放的调休批次仍被在途请假冻结占用，须先撤回请假再取消。 */
    ErrorCodeModel HR_ATT_OVERTIME_CANCEL_COMP_FROZEN = new ErrorCodeModel(730110,
            "该加班单发放的调休{0}分钟正在请假审批中占用，请先撤回相关请假申请再取消加班");

    /** 报销单组织、数据权限及有效状态校验失败，避免泄露越权单据是否存在。 */
    ErrorCodeModel HR_ATT_TRAVEL_EXPENSE_NOT_LINKABLE = new ErrorCodeModel(730111,
            "差旅报销单不存在、无权关联或已作废");

    /** 管理员调整时间的固定槽没有有效需卡节点，或已被申请覆盖为免卡。 */
    ErrorCodeModel HR_ATT_RECORD_ADJUST_NODE_INVALID = new ErrorCodeModel(730113,
            "调整的考勤节点不存在或无需打卡，请刷新后重试");

    /** 管理员调整后的时间未落在对应节点的打卡窗口内。 */
    ErrorCodeModel HR_ATT_RECORD_ADJUST_TIME_OUT_OF_WINDOW = new ErrorCodeModel(730114,
            "调整时间须在 {0} 至 {1} 之间，请重新选择");

    /** 假期余额批次调减或撤回后，员工该假期全部有效批次的带符号净额为负（存在负数量批次时单批次非负不够）。 */
    ErrorCodeModel HR_ATT_BALANCE_NET_NEGATIVE = new ErrorCodeModel(730115,
            "操作后该假期总余额将为负数，请先核对负数量批次后再试");

    ErrorCodeModel HR_ATT_LEAVE_TYPE_DELETE_REFERENCED = new ErrorCodeModel(730116,
            "假期类型“{0}”已有余额或申请记录，无法删除");
    ErrorCodeModel HR_ATT_LEAVE_TYPE_DELETE_OVERTIME_RULE = new ErrorCodeModel(730117,
            "假期类型“{0}”已被加班规则引用，请先解除引用再删除");

    /**
     * 空方法
     */
    @Override
    void empty();
}
