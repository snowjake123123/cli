package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 邮件分发归并类型
 *
 * @author xiaokang
 * @since 2024-05-15
 */
@Getter
@AllArgsConstructor
public enum MailDispenseTypeEnum {

    ORIGIN(0, "原始"),
    DISPENSE(1, "分发"),
    MERGER(2, "归并"),
    CLUE(3, "线索");

    private final Integer key;
    private final String value;


}
