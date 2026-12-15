package com.huake.erp.model.workflow.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 流程状态枚举
 *
 * @author wangkai
 * @since 2023-03-02
 */
@Getter
public enum PcsFlowStateEnum {

    PENDING(0, "审批中", "PcsFlowStateEnum.PENDING"),
    AGREED(1, "审核通过", "PcsFlowStateEnum.AGREED"),
    REJECTED(2, "审批驳回", "PcsFlowStateEnum.REJECTED"),
    EXCEPTION(3, "异常关闭", "PcsFlowStateEnum.EXCEPTION"),
    NONE_COMMIT(4, "未提交", "PcsFlowStateEnum.NONE_COMMIT"),
    CANCELED(5, "已取消", "PcsFlowStateEnum.CANCELED"),
    EMPTY(6, "-", "PcsFlowStateEnum.EMPTY"),
    RETURNED(7, "审批拒绝", "PcsFlowStateEnum.RETURNED");

    private final Integer code;
    private final String desc;
    private final String i18nKey;

    PcsFlowStateEnum(Integer code, String desc, String i18nKey) {
        this.code = code;
        this.desc = desc;
        this.i18nKey = i18nKey;
    }

    /**
     * 审批通过状态集合
     */
    private static final List<Integer> AGREE_STATE_LIST = Arrays.asList(AGREED.getCode(), EMPTY.getCode());
    /**
     * 发起审批后状态集合
     */
    private static final List<Integer> PENDING_AFTER_STATE_LIST = Arrays.asList(PENDING.getCode(), AGREED.getCode(), EMPTY.getCode());
    /**
     * 可重新提交状态集合（未提交、审批驳回、审批拒绝）
     */
    private static final List<Integer> CAN_RESUBMIT_STATE_LIST = Arrays.asList(NONE_COMMIT.getCode(), REJECTED.getCode(), RETURNED.getCode());
    /**
     * 流程终态集合（审核通过、审批拒绝、异常关闭）
     */
    private static final List<Integer> END_STATE_LIST = Arrays.asList(AGREED.getCode(), RETURNED.getCode(), EXCEPTION.getCode());

    /**
     * 流程终态集合
     */
    public static final List<Integer> TERMINAL_FLOW_STATES = Arrays.asList(AGREED.getCode(), REJECTED.getCode(), EXCEPTION.getCode(), CANCELED.getCode(), RETURNED.getCode());

    /**
     * 获取枚举
     *
     * @param code 类型代码
     * @return 枚举对象
     */
    public static PcsFlowStateEnum getByCode(Integer code) {
        return Arrays.stream(PcsFlowStateEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }


    /**
     * 检查是否审批通过
     *
     * @param value 版本
     * @return 是否存在
     */
    public static Boolean agree(Integer value) {
        return AGREE_STATE_LIST.contains(value);
    }

    /**
     * 检查是否发起审批后
     *
     * @param value 审批状态值
     * @return 是否存在
     */
    public static Boolean pendingAfter(Integer value) {
        return PENDING_AFTER_STATE_LIST.contains(value);
    }

    /**
     * 检查是否可以重新提交
     *
     * @param value 审批状态值
     * @return 是否可以重新提交
     */
    public static Boolean canResubmit(Integer value) {
        return CAN_RESUBMIT_STATE_LIST.contains(value);
    }

    /**
     * 检查是否是流程终态
     *
     * @param value 审批状态值
     * @return 是否是终态
     */
    public static Boolean isEndState(Integer value) {
        return END_STATE_LIST.contains(value);
    }
}
