package com.huake.erp.mail.api.enums;

import com.google.common.collect.Sets;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮件收发件文件夹类型
 *
 * @author xiaokang
 * @since 2023-02-14
 */
@Getter
@AllArgsConstructor
public enum MailFolderBoxEnum {

    INBOX(1, "收件箱"),
    SEND(2, "发件箱"),
    JUNK(3, "垃圾箱"),
    DRAFT(4, "草稿箱"),
    DELETED(5, "已删除"),
    CUSTOM_FOLDER(6, "自定义文件夹");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailFolderBoxEnum.values()).map(MailFolderBoxEnum::getKey).toList();

    private static final Map<Integer, MailFolderBoxEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailFolderBoxEnum::getKey, Function.identity()));

    public static final Set<Integer> RECEIVE_JUNK_BOX = Sets.newHashSet(INBOX.getKey(), JUNK.getKey());

    public static final Set<Integer> RECEIVE_SEND_BOX = Sets.newHashSet(INBOX.getKey(), SEND.getKey());

    public static final Set<Integer> ALL_BOX = Sets.newHashSet(INBOX.getKey(), SEND.getKey(), JUNK.getKey(), CUSTOM_FOLDER.getKey());

    private final Integer key;
    private final String value;


    /**
     * 检查枚举合法性
     *
     * @return #{@link Boolean}
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }


    /**
     * 获得MailFolderBoxEnum
     *
     * @return #{@link MailFolderBoxEnum}
     */
    public static MailFolderBoxEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

}
