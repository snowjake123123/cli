package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 行政-通知公告错误码（18000 ~ 18999）
 * 通用错误码名称以 OA_ANNOUNCEMENT 开头，见名知意
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/oaannouncement.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/oaannouncement_en.properties
 *
 * @author huake
 * @since 2026-08-27
 */
public interface OaAnnouncementErrorCode extends BaseErrorCode {

    /***********************通知公告：18000-18099**********************/
    ErrorCodeModel ANNOUNCEMENT_NOT_EXIST = new ErrorCodeModel(18000, "公告不存在");
    ErrorCodeModel ANNOUNCEMENT_DELETED = new ErrorCodeModel(18001, "该信息已删除");
    ErrorCodeModel ANNOUNCEMENT_NOT_PUBLISHED = new ErrorCodeModel(18002, "该信息未发布，无查看权限");
    ErrorCodeModel ANNOUNCEMENT_ARCHIVED = new ErrorCodeModel(18003, "该信息已归档，无查看权限");
    ErrorCodeModel ANNOUNCEMENT_INVALID_OR_NO_PERMISSION = new ErrorCodeModel(18004, "该信息已撤回、失效或无查看权限");
    ErrorCodeModel ANNOUNCEMENT_EXPIRED = new ErrorCodeModel(18005, "该信息已失效");
    ErrorCodeModel ANNOUNCEMENT_NO_READ_PERMISSION = new ErrorCodeModel(18006, "无权限查看阅读明细");
    ErrorCodeModel ANNOUNCEMENT_ALREADY_HANDLED = new ErrorCodeModel(18007, "操作已处理，请刷新查看");

    /***********************通知公告校验：18100-18199**********************/
    ErrorCodeModel NOTICE_ATTR_EMPTY = new ErrorCodeModel(18100, "信息类别不能为空");
    ErrorCodeModel TITLE_EMPTY = new ErrorCodeModel(18101, "标题不能为空");
    ErrorCodeModel CONTENT_EMPTY = new ErrorCodeModel(18102, "正文不能为空");
    ErrorCodeModel DATE_RANGE_INVALID = new ErrorCodeModel(18103, "发布日期不得晚于截止日期");
    ErrorCodeModel PENDING_AUDIT_CANNOT_EDIT = new ErrorCodeModel(18104, "审核中不可修改");
    ErrorCodeModel ONLY_DRAFT_CAN_EDIT = new ErrorCodeModel(18105, "仅草稿状态的信息可修改，已发布信息请先撤回");
    ErrorCodeModel CONCURRENT_MODIFIED = new ErrorCodeModel(18106, "信息已被他人修改，请刷新后重试");
    ErrorCodeModel SCOPE_EMPTY = new ErrorCodeModel(18107, "发布范围不能为空");
    ErrorCodeModel SCOPE_TARGET_INVALID = new ErrorCodeModel(18108, "发布范围包含已禁用或不存在的对象");
    ErrorCodeModel SCOPE_RECIPIENT_EMPTY = new ErrorCodeModel(18109, "发布范围内没有有效接收人");
    ErrorCodeModel PUBLISH_TIME_INVALID = new ErrorCodeModel(18110, "定时发布时间必须晚于当前时间");
    ErrorCodeModel EXPIRE_TIME_INVALID = new ErrorCodeModel(18111, "截止时间不得早于当前时间");

    /***********************通知公告操作：18200-18299**********************/
    ErrorCodeModel ONLY_PUBLISHED_CAN_RECALL = new ErrorCodeModel(18200, "仅已发布的信息可撤回");
    ErrorCodeModel SELECT_ARCHIVE = new ErrorCodeModel(18201, "请选择要归档的信息");
    ErrorCodeModel ONLY_PUBLISHED_CAN_ARCHIVE = new ErrorCodeModel(18202, "仅已发布的信息可归档");
    ErrorCodeModel SELECT_UNARCHIVE = new ErrorCodeModel(18203, "请选择要取消归档的信息");
    ErrorCodeModel ONLY_ARCHIVED_CAN_UNARCHIVE = new ErrorCodeModel(18204, "仅已归档的信息可取消归档");
    ErrorCodeModel SELECT_DELETE = new ErrorCodeModel(18205, "请选择要删除的信息");
    ErrorCodeModel ALREADY_DELETED = new ErrorCodeModel(18206, "该信息已删除，无需重复操作");
    ErrorCodeModel PENDING_AUDIT_CANNOT_DELETE = new ErrorCodeModel(18207, "审核中不可删除");
    ErrorCodeModel ARCHIVED_CANNOT_DELETE = new ErrorCodeModel(18208, "已归档信息不可删除");
    ErrorCodeModel ONLY_RECYCLE_CAN_RESTORE = new ErrorCodeModel(18209, "仅回收站中的信息可恢复");
    ErrorCodeModel SELECT_PERMANENT_DELETE = new ErrorCodeModel(18210, "请选择要彻底删除的信息");
    ErrorCodeModel READ_CONFIRM_NOT_OPEN = new ErrorCodeModel(18211, "该信息未开启确认已知晓");
    ErrorCodeModel UNKNOWN_ENUM_TYPE = new ErrorCodeModel(18212, "未知的枚举类型");
    ErrorCodeModel AUDIT_ENABLED_USE_SUBMIT = new ErrorCodeModel(18213, "系统已启用审核，请使用保存并提交");
    ErrorCodeModel ONLY_PENDING_CAN_APPROVE = new ErrorCodeModel(18214, "仅审核中的信息可审核通过");
    ErrorCodeModel ONLY_PENDING_CAN_REJECT = new ErrorCodeModel(18215, "仅审核中的信息可审核退回");
    ErrorCodeModel OPERATION_NO_PERMISSION = new ErrorCodeModel(18216, "无权操作该通知公告");

    @Override
    void empty();
}
