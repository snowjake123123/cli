package com.huake.erp.risk.model.enums;

import lombok.Getter;

/**
 * 数据泄露风控相关枚举集合
 * <p>PRD：【评审稿】PRD-数据泄露风控（浏览量监控与梯次拦截）-v2.1</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
public final class RiskEnums {

    private RiskEnums() {
    }

    /**
     * 梯次触发类型
     */
    @Getter
    public enum TriggerType {
        /**
         * 百分比（相对用户生效限额）
         */
        PERCENT("PERCENT", "百分比"),
        /**
         * 绝对值
         */
        ABSOLUTE("ABSOLUTE", "绝对值");

        private final String value;
        private final String desc;

        TriggerType(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
    }

    /**
     * 梯次处理方式
     */
    @Getter
    public enum HandleType {
        /**
         * 仅通知
         */
        NOTIFY_ONLY("NOTIFY_ONLY", "仅通知"),
        /**
         * 通知+拦截
         */
        NOTIFY_BLOCK("NOTIFY_BLOCK", "通知+拦截"),
        /**
         * 仅拦截
         */
        BLOCK_ONLY("BLOCK_ONLY", "仅拦截");

        private final String value;
        private final String desc;

        HandleType(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }

        /**
         * 是否包含拦截动作
         */
        public static boolean containsBlock(String handleType) {
            return NOTIFY_BLOCK.getValue().equals(handleType) || BLOCK_ONLY.getValue().equals(handleType);
        }

        /**
         * 是否包含通知动作
         */
        public static boolean containsNotify(String handleType) {
            return NOTIFY_BLOCK.getValue().equals(handleType) || NOTIFY_ONLY.getValue().equals(handleType);
        }
    }

    /**
     * 锁定/自动解锁策略
     */
    @Getter
    public enum LockPolicy {
        /**
         * 凌晨自动解锁
         */
        DAWN("DAWN", "凌晨自动解锁"),
        /**
         * 强制 N 小时
         */
        FORCE("FORCE", "强制N小时"),
        /**
         * 跟随全局设置
         */
        FOLLOW_GLOBAL("FOLLOW_GLOBAL", "跟随全局");

        private final String value;
        private final String desc;

        LockPolicy(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
    }

    /**
     * 覆盖限额维度
     */
    @Getter
    public enum ScopeType {
        /**
         * 部门
         */
        DEPT("DEPT", "部门"),
        /**
         * 角色
         */
        ROLE("ROLE", "角色"),
        /**
         * 用户
         */
        USER("USER", "用户");

        private final String value;
        private final String desc;

        ScopeType(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
    }

    /**
     * 风控事件状态
     */
    @Getter
    public enum EventStatus {
        /**
         * 拦截中
         */
        BLOCKED("BLOCKED", "拦截中"),
        /**
         * 已解锁(手动临时解锁)
         */
        UNLOCKED("UNLOCKED", "已解锁"),
        /**
         * 已自动解锁(凌晨到期/系统自动)
         */
        AUTO_UNLOCKED("AUTO_UNLOCKED", "已自动解锁"),
        /**
         * 仅通知(未拦截)
         */
        NOTIFY_ONLY("NOTIFY_ONLY", "仅通知"),
        /**
         * 待验证(命中人机交互验证规则，等待前端 verify)
         */
        PENDING_CHALLENGE("PENDING_CHALLENGE", "待验证"),
        /**
         * 验证通过(人机交互验证回调后置此状态)
         */
        CHALLENGE_PASSED("CHALLENGE_PASSED", "验证通过"),
        /**
         * 已通知(通知已成功发出，等待管理员后续处理)
         */
        NOTIFIED("NOTIFIED", "已通知"),
        /**
         * 已取消(管理员主动撤销拦截态，事件留痕)
         */
        CANCELLED("CANCELLED", "已取消");

        private final String value;
        private final String desc;

        EventStatus(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }

        /**
         * 按值查找，未知值返回 null
         */
        public static EventStatus of(String value) {
            if (value == null) {
                return null;
            }
            for (EventStatus s : values()) {
                if (s.getValue().equals(value)) {
                    return s;
                }
            }
            return null;
        }
    }

    /**
     * 通知渠道
     */
    @Getter
    public enum NotifyChannel {
        /**
         * 站内信
         */
        STATION("STATION", "站内信"),
        /**
         * 邮件
         */
        EMAIL("EMAIL", "邮件");

        private final String value;
        private final String desc;

        NotifyChannel(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
    }

    /**
     * 通知状态
     */
    @Getter
    public enum NotifyStatus {
        /**
         * 无需通知
         */
        NONE("NONE", "无需通知"),
        /**
         * 通知成功
         */
        SUCCESS("SUCCESS", "成功"),
        /**
         * 通知失败
         */
        FAILED("FAILED", "失败");

        private final String value;
        private final String desc;

        NotifyStatus(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
    }

    /**
     * 解锁类型
     */
    @Getter
    public enum UnlockType {
        /**
         * 手动临时解锁
         */
        MANUAL("MANUAL", "临时解锁"),
        /**
         * 自动解锁
         */
        AUTO("AUTO", "自动解锁");

        private final String value;
        private final String desc;

        UnlockType(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
    }

    /**
     * 解锁时长（安全期时长）
     */
    @Getter
    public enum UnlockDuration {
        /**
         * 无安全期：仅解锁并清空计数，不写入临时解锁窗口（等价使用量页面临时解锁）
         */
        NONE("NONE", "无", 0L),
        /**
         * 1 小时
         */
        ONE_HOUR("ONE_HOUR", "1小时", 3600L),
        /**
         * 4 小时
         */
        FOUR_HOUR("FOUR_HOUR", "4小时", 4 * 3600L),
        /**
         * 今日（至当日 24 点）
         */
        TODAY("TODAY", "今日", -1L);

        private final String value;
        private final String desc;
        private final Long seconds;

        UnlockDuration(String value, String desc, Long seconds) {
            this.value = value;
            this.desc = desc;
            this.seconds = seconds;
        }

        /**
         * 按值查找，找不到默认 1 小时
         */
        public static UnlockDuration of(String value) {
            for (UnlockDuration duration : values()) {
                if (duration.getValue().equals(value)) {
                    return duration;
                }
            }
            return ONE_HOUR;
        }
    }

    /**
     * 审计日志动作
     */
    @Getter
    public enum AuditAction {
        /**
         * 新增
         */
        CREATE("CREATE", "新增"),
        /**
         * 修改
         */
        UPDATE("UPDATE", "修改"),
        /**
         * 删除
         */
        DELETE("DELETE", "删除"),
        /**
         * 解锁
         */
        UNLOCK("UNLOCK", "解锁"),
        /**
         * 白名单变更
         */
        WHITELIST("WHITELIST", "白名单变更");

        private final String value;
        private final String desc;

        AuditAction(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
    }

    /**
     * 审计日志对象
     */
    @Getter
    public enum AuditTarget {
        /**
         * 受控模块
         */
        MODULE("MODULE", "受控模块"),
        /**
         * 全局梯次
         */
        TIER("TIER", "全局梯次"),
        /**
         * 覆盖限额
         */
        OVERRIDE("OVERRIDE", "覆盖限额"),
        /**
         * 例外白名单
         */
        WHITELIST("WHITELIST", "例外白名单"),
        /**
         * 风控事件
         */
        EVENT("EVENT", "风控事件"),
        /**
         * 人机交互验证规则
         */
        CAPTCHA("CAPTCHA", "人机交互验证规则");

        private final String value;
        private final String desc;

        AuditTarget(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
    }

    /**
     * 使用量单元格状态
     */
    @Getter
    public enum UsageStatus {
        /**
         * 正常
         */
        NORMAL("NORMAL", "正常"),
        /**
         * 超限
         */
        EXCEED("EXCEED", "超限"),
        /**
         * 拦截中
         */
        BLOCKED("BLOCKED", "拦截中"),
        /**
         * 白名单豁免
         */
        WHITELIST("WHITELIST", "白名单豁免"),
        /**
         * 待验证(命中人机交互验证规则)
         */
        PENDING_CHALLENGE("PENDING_CHALLENGE", "待验证");

        private final String value;
        private final String desc;

        UsageStatus(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
    }

    /**
     * 人机交互验证类型
     */
    @Getter
    public enum ChallengeType {
        /**
         * 滑块验证
         */
        SLIDER("SLIDER", "滑块验证"),
        /**
         * 图片验证码
         */
        IMAGE("IMAGE", "图片验证码");

        private final String value;
        private final String desc;

        ChallengeType(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }

        /**
         * 按值查找，未知值返回 SLIDER
         */
        public static ChallengeType of(String value) {
            for (ChallengeType type : values()) {
                if (type.getValue().equals(value)) {
                    return type;
                }
            }
            return SLIDER;
        }
    }

}
