package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author xiaokang
 * @since 2023-02-14
 */
@Getter
@AllArgsConstructor
public enum MailSyncStatusEnum {

    INVALID_ACCOUNT(-2, "无效邮箱账号"),
    NO_ACCOUNT(-1, "该请求没有绑定的邮箱账号 异常结束"),
    COMPLETE(0, "请求结束"),
    CONTINUE(1, "继续发起轮询请求"),
    COMPLETE_WITHOUT(2, "请求结束，收件为0"),
    LAZY_REQUEST(3, "稍后继续");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailSyncStatusEnum.values()).map(MailSyncStatusEnum::getKey).toList();

    private static final Map<Integer, MailSyncStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailSyncStatusEnum::getKey, Function.identity()));

    private final int key;
    private final String value;


}
