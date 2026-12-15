package com.huake.erp.model.system.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 关联单据打印
 *
 * @author heyangyang
 * @since 2024-06-11
 */
@Getter
public enum AttachmentTypeEnum {

    DOCUMENT_ATTACHMENT(1, "单据附件"),
    PRODUCT_ASSOCIATION_FILE(2, "产品关联文件"),
    ALL(3, "单据附件 + 产品关联文件");

    private final Integer value;
    private final String desc;

    AttachmentTypeEnum(Integer value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 附件类型枚举
     */
    private static final Map<Integer, AttachmentTypeEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(AttachmentTypeEnum::getValue, Function.identity()));

    /**
     * 获取附件类型
     *
     * @param attachmentType 附件类型
     */
    public static AttachmentTypeEnum getAttachment(Integer attachmentType) {
        return VALUE_MAP.getOrDefault(attachmentType, null);
    }
}
