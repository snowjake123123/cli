package com.huake.erp.wecom.constant;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WecomErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 企微领域状态和任务类型枚举，与数据库DDL字段值保持一致。
 *
 * <p>实体仍以{@link Integer}持久化，业务代码必须使用本类枚举的{@code value}，
 * 禁止直接书写状态魔法值。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
public final class WecomConstants {

    /**
     * 企微配置开关值。
     */
    @Getter
    @AllArgsConstructor
    public enum SwitchStatus {
        /**
         * 关闭。
         */
        CLOSE(0, "关闭"),
        /**
         * 打开。
         */
        OPEN(1, "打开");

        private final Integer value;
        private final String description;

        /**
         * 判断持久化值是否匹配当前开关状态。
         */
        public boolean matches(Integer actualValue) {
            return value.equals(actualValue);
        }
    }

    /**
     * 企微自建应用配置状态，对应wecom_corp_app.app_status。
     */
    @Getter
    @AllArgsConstructor
    public enum AppStatus {
        /**
         * 凭证待校验。
         */
        PENDING(0, "待校验"),
        /**
         * 凭证有效，可调用企微API。
         */
        AVAILABLE(1, "可用"),
        /**
         * 凭证校验失败或企微调用异常。
         */
        ERROR(2, "异常"),
        /**
         * 管理员主动停用。
         */
        DISABLED(3, "停用");

        /**
         * 数据库存储值。
         */
        private final Integer value;
        /**
         * 状态中文说明。
         */
        private final String description;
    }

    /**
     * 企微回调配置状态，对应wecom_corp_app.callback_status。
     */
    @Getter
    @AllArgsConstructor
    public enum CallbackStatus {
        /**
         * 尚未生成或配置回调参数。
         */
        NOT_CONFIGURED(0, "未配置"),
        /**
         * 已生成回调参数，等待企微后台验证。
         */
        PENDING(1, "待验证"),
        /**
         * 企微回调地址验证成功。
         */
        VERIFIED(2, "已验证"),
        /**
         * 最近一次企微回调地址验证失败。
         */
        FAILED(3, "验证失败");

        /**
         * 数据库存储值。
         */
        private final Integer value;
        /**
         * 状态中文说明。
         */
        private final String description;
    }

    /**
     * 企微可信域名验证状态，对应wecom_domain_verification.verify_status。
     */
    @Getter
    @AllArgsConstructor
    public enum DomainVerificationStatus {
        /**
         * 验证文件已上传，等待检测并启用。
         */
        PENDING(0, "待验证"),
        /**
         * 域名已检测通过，并作为应用企微公网入口使用。
         */
        ACTIVE(1, "已启用"),
        /**
         * 历史记录或被新配置替换的记录。
         */
        DISABLED(2, "已停用"),
        /**
         * 最近一次域名访问检测失败，可修复配置后重试。
         */
        FAILED(3, "验证失败");

        /**
         * 数据库存储值。
         */
        private final Integer value;

        /**
         * 状态中文说明。
         */
        private final String description;
    }

    /**
     * ERP组织与企微组织绑定状态，对应wecom_org_bind.bind_status。
     */
    @Getter
    @AllArgsConstructor
    public enum OrgBindStatus {
        /**
         * 绑定已创建，等待企微回调验证。
         */
        PENDING_CALLBACK(0, "待激活"),
        /**
         * 绑定已激活，可执行同步和员工敏感信息授权。
         */
        ACTIVE(1, "已绑定"),
        /**
         * 凭证或回调异常导致连接不可用。
         */
        CONNECTION_ERROR(2, "连接异常"),
        /**
         * 管理员已解绑。
         */
        UNBOUND(3, "已解绑");

        /**
         * 数据库存储值。
         */
        private final Integer value;
        /**
         * 状态中文说明。
         */
        private final String description;
    }

    /**
     * 企微自建应用创建或重绑方式，仅用于接入接口响应，不落库。
     */
    @Getter
    @AllArgsConstructor
    public enum CorpAppBindMode {
        /**
         * 当前租户首次接入该企微组织。
         */
        NEW_CORP_APP("NEW_CORP_APP", "新建企微应用"),
        /**
         * 复用当前租户已解绑的企微组织应用配置。
         */
        REBIND_EXISTING_CORP_APP("REBIND_EXISTING_CORP_APP", "重绑既有企微应用"),
        /**
         * ERP组织存在解绑历史，本次接入了不同的企微组织。
         */
        SWITCH_CORP("SWITCH_CORP", "切换企微组织");

        /**
         * 接口返回值。
         */
        private final String value;
        /**
         * 状态中文说明。
         */
        private final String description;
    }

    /**
     * 企微自建应用接入向导步骤，仅用于前端恢复接入流程，不落库。
     */
    @Getter
    @AllArgsConstructor
    public enum CorpAppOnboardingStep {
        /**
         * 尚未上传可公开访问的域名验证文件。
         */
        PREPARE_DOMAIN("PREPARE_DOMAIN", "准备可信域名"),
        /**
         * 验证文件已可公开访问，等待管理员在企微后台验证域名并配置企业可信IP。
         */
        CONFIGURE_WECOM_DOMAIN_AND_IP("CONFIGURE_WECOM_DOMAIN_AND_IP", "配置企微域名和可信IP"),
        /**
         * 可信域名已启用，等待展示和配置回调材料。
         */
        SHOW_CALLBACK_CONFIG("SHOW_CALLBACK_CONFIG", "配置回调材料"),
        /**
         * 企微回调已验证，组织绑定已激活。
         */
        COMPLETED("COMPLETED", "接入完成");

        /**
         * 接口返回值。
         */
        private final String value;
        /**
         * 状态中文说明。
         */
        private final String description;
    }

    /**
     * 最近一次同步汇总状态，对应wecom_org_bind.sync_status。
     */
    @Getter
    @AllArgsConstructor
    public enum SyncStatus {
        /**
         * 尚未执行同步。
         */
        NOT_STARTED(0, "未同步"),
        /**
         * 同步任务正在执行。
         */
        RUNNING(1, "同步中"),
        /**
         * 最近一次同步全部成功。
         */
        SUCCESS(2, "成功"),
        /**
         * 最近一次同步部分成功。
         */
        PARTIAL(3, "部分成功"),
        /**
         * 最近一次同步失败。
         */
        FAILED(4, "失败");

        /**
         * 数据库存储值。
         */
        private final Integer value;
        /**
         * 状态中文说明。
         */
        private final String description;
    }

    /**
     * 同步任务执行状态，对应wecom_sync_task.task_status。
     */
    @Getter
    @AllArgsConstructor
    public enum SyncTaskStatus {
        /**
         * 任务已入队，等待执行。
         */
        PENDING(0, "待执行"),
        /**
         * 任务正在执行。
         */
        RUNNING(1, "执行中"),
        /**
         * 任务执行成功。
         */
        SUCCESS(2, "成功"),
        /**
         * 任务部分成功。
         */
        PARTIAL(3, "部分成功"),
        /**
         * 任务执行失败。
         */
        FAILED(4, "失败"),
        /**
         * 任务被管理员取消。
         */
        CANCELLED(5, "取消");

        /**
         * 数据库存储值。
         */
        private final Integer value;
        /**
         * 状态中文说明。
         */
        private final String description;
    }

    /**
     * 同步任务来源类型，对应wecom_sync_task.task_type。
     */
    @Getter
    @AllArgsConstructor
    public enum SyncTaskType {
        /**
         * 绑定激活后自动执行的首次全量同步。
         */
        INITIAL_FULL(1, "首次全量"),
        /**
         * 管理员主动发起的全量同步。
         */
        MANUAL_FULL(2, "人工全量"),
        /**
         * 定时任务发起的增量同步。
         */
        SCHEDULE_INCREMENTAL(3, "定时增量"),
        /**
         * 企微数据回调触发的增量同步。
         */
        CALLBACK_INCREMENTAL(4, "回调增量"),
        /**
         * 企微员工离职后的客户资产同步。
         */
        LEAVE_ASSET_SYNC(5, "离职资产同步"),
        /**
         * 开启“企微跟进人追加为客户分管人”后执行的历史数据对账。
         */
        CUSTOMER_OWNER_RECONCILIATION(6, "客户分管人对账"),
        /**
         * 开启“企微离职自动禁用ERP用户”后执行的历史数据对账。
         */
        DEPARTED_USER_DISABLE_RECONCILIATION(7, "离职账号禁用对账");

        /**
         * 数据库存储值。
         */
        private final Integer value;
        /**
         * 类型中文说明。
         */
        private final String description;

        /**
         * 将外部请求或数据库中的任务类型值转换为枚举。
         *
         * @param value 数据库存储值
         * @return 对应同步任务类型
         * @throws IllegalArgumentException 值未定义时抛出，避免以未知类型创建任务
         */
        public static SyncTaskType fromValue(Integer value) {
            for (SyncTaskType type : values()) {
                if (type.getValue().equals(value)) {
                    return type;
                }
            }
            throw new ServiceException(WecomErrorCode.SYNC_TASK_TYPE_INVALID);
        }
    }

    /**
     * 企微内部员工身份确认状态，对应wecom_internal_user_bind.bind_status。
     */
    @Getter
    @AllArgsConstructor
    public enum InternalUserBindStatus {
        /**
         * 尚未完成企微扫码绑定。
         */
        NONE(0, "未绑定"),
        /**
         * 员工已扫码绑定企微身份与当前ERP用户。
         */
        BIND(1, "已绑定"),
        /**
         * 管理员已解除已确认的身份关系。
         */
        UNBOUND(2, "已解绑");

        /**
         * 数据库存储值。
         */
        private final Integer value;
        /**
         * 状态中文说明。
         */
        private final String description;
    }

    /**
     * 企微内部员工与ERP用户的管理员手工匹配状态。
     */
    @Getter
    @AllArgsConstructor
    public enum InternalUserMatchStatus {
        /**
         * 尚未由管理员指定ERP用户。
         */
        UNMATCHED(0, "未匹配"),
        /**
         * 管理员已指定唯一ERP用户，等待员工本人扫码确认。
         */
        MATCHED(1, "已匹配");

        /**
         * 数据库存储值。
         */
        private final Integer value;
        /**
         * 状态中文说明。
         */
        private final String description;
    }

    /**
     * 企微内部员工在职状态，对应wecom_internal_user.is_active。
     */
    @Getter
    @AllArgsConstructor
    public enum InternalUserActiveStatus {
        /**
         * 员工已离职或不再属于当前企微组织。
         */
        DEPARTED(0, "离职"),
        /**
         * 员工当前仍在职。
         */
        ACTIVE(1, "在职");

        /**
         * 数据库存储值。
         */
        private final Integer value;
        /**
         * 状态中文说明。
         */
        private final String description;
    }

    /**
     * 企微客户跟进关系状态，对应wecom_external_customer_follow.follow_status。
     */
    @Getter
    @AllArgsConstructor
    public enum ExternalCustomerFollowStatus {
        /**
         * 跟进关系正常。
         */
        NORMAL(0, "正常"),
        /**
         * 企微侧已删除或不可见。
         */
        DELETED(1, "已删除"),
        /**
         * 离职客户待分配。
         */
        PENDING_HANDOVER(2, "待交接");

        private final Integer value;
        private final String description;
    }

    /**
     * 外部联系人可关联的ERP档案类型。
     */
    @Getter
    @AllArgsConstructor
    public enum ArchiveType {
        CUSTOMER("CUSTOMER", "Customer"),
        SUPPLIER("SUPPLIER", "Supplier"),
        CARRIER("CARRIER", "Carrier"),
        PROVIDER("PROVIDER", "DealingsCompany");

        /**
         * API及数据库保存值。
         */
        private final String value;
        /**
         * sys_contact.module_name保存值。
         */
        private final String moduleName;

        /**
         * 校验并转换API档案类型。
         */
        public static ArchiveType fromValue(String value) {
            for (ArchiveType type : values()) {
                if (type.value.equalsIgnoreCase(value)) {
                    return type;
                }
            }
            throw new ServiceException(WecomErrorCode.ARCHIVE_TYPE_UNSUPPORTED);
        }

        /**
         * 按sys_contact.module_name转换档案类型。
         */
        public static ArchiveType fromModuleName(String moduleName) {
            for (ArchiveType type : values()) {
                if (type.moduleName.equalsIgnoreCase(moduleName)) {
                    return type;
                }
            }
            throw new ServiceException(WecomErrorCode.ARCHIVE_TYPE_UNSUPPORTED);
        }
    }

    /**
     * 外部联系人档案关系状态。
     */
    @Getter
    @AllArgsConstructor
    public enum ExternalRelationStatus {
        ACTIVE(1, "有效"),
        INVALID(2, "已失效");

        private final Integer value;
        private final String description;
    }

    /**
     * 外部联系人档案关系来源。
     */
    @Getter
    @AllArgsConstructor
    public enum ExternalRelationSource {
        AUTO_MOBILE(1, "手机号自动匹配"),
        MANUAL(2, "手工关联");

        private final Integer value;
        private final String description;
    }

    /**
     * 外部联系人档案主关联状态。
     */
    @Getter
    @AllArgsConstructor
    public enum ExternalRelationPrimaryStatus {
        NORMAL(0, "普通关联"),
        PRIMARY(1, "主关联");

        private final Integer value;
        private final String description;
    }

    /**
     * 外部联系人档案关联确认操作类型。
     */
    @Getter
    @AllArgsConstructor
    public enum ExternalRelationPromptAction {
        ASSOCIATE("ASSOCIATE", "关联"),
        CHANGE_PRIMARY("CHANGE_PRIMARY", "更换主关联"),
        CANCEL_PRIMARY("CANCEL_PRIMARY", "取消主关联");

        private final String value;
        private final String description;

        public static ExternalRelationPromptAction fromValue(String value) {
            for (ExternalRelationPromptAction action : values()) {
                if (action.value.equalsIgnoreCase(value)) {
                    return action;
                }
            }
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_PROMPT_ACTION_INVALID);
        }
    }

    /**
     * 离职客户继承任务状态。
     */
    @Getter
    @AllArgsConstructor
    public enum ResignationTaskStatus {
        PENDING(0, "待执行"),
        RUNNING(1, "执行中"),
        SUCCESS(2, "成功"),
        PARTIAL(3, "部分成功"),
        FAILED(4, "失败"),
        CANCELLED(5, "取消");

        private final Integer value;
        private final String description;
    }

    /**
     * 离职客户在企微侧的接替状态。
     */
    @Getter
    @AllArgsConstructor
    public enum ResignationTransferStatus {
        PENDING(0, "待提交"),
        SUBMITTED(1, "已提交"),
        WAITING(2, "等待接替"),
        SUCCESS(3, "接替完毕"),
        REJECTED(4, "客户拒绝"),
        CUSTOMER_LIMIT(5, "接替成员客户达到上限"),
        API_FAILED(6, "接口失败");

        private final Integer value;
        private final String description;
    }

    /**
     * 离职继承完成后ERP客户分管人处理状态。
     */
    @Getter
    @AllArgsConstructor
    public enum ResignationErpOwnerStatus {
        NONE(0, "无需处理"),
        PENDING(1, "待处理"),
        SUCCESS(2, "成功"),
        FAILED(3, "失败");

        private final Integer value;
        private final String description;
    }

    /**
     * 离职继承操作日志类型。
     */
    @Getter
    @AllArgsConstructor
    public enum ResignationOperationType {
        CREATED(1, "创建"),
        STARTED(2, "开始"),
        RETRIED(3, "重试"),
        COMPLETED(4, "完成"),
        PARTIAL(5, "部分成功"),
        FAILED(6, "失败"),
        CANCELLED(7, "取消");

        private final Integer value;
        private final String description;
    }

    /**
     * 离职继承日志操作主体。
     */
    @Getter
    @AllArgsConstructor
    public enum ResignationOperatorType {
        ERP_USER(1, "ERP用户"),
        SYSTEM(2, "系统任务");

        private final Integer value;
        private final String description;
    }

    private WecomConstants() {
    }
}
