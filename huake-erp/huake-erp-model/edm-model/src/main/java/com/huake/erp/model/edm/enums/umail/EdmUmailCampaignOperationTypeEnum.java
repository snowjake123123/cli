package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 营销活动操作类型枚举
 *
 * @author 杨海生
 * @since 2026-04-01
 */
@Getter
@AllArgsConstructor
public enum EdmUmailCampaignOperationTypeEnum {

    /** 保存并关闭 */
    SAVE_AND_CLOSE(1, "保存并关闭"),

    /** 下一步 */
    NEXT_STEP(2, "下一步"),

    /** 发送 */
    SEND(3, "发送");

    private final Integer key;
    private final String desc;

    public static EdmUmailCampaignOperationTypeEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        for (EdmUmailCampaignOperationTypeEnum e : values()) {
            if (e.getKey().equals(key)) {
                return e;
            }
        }
        return null;
    }
}
