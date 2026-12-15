package com.huake.erp.fms.filing.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Getter;

/**
 * 退税备案库资料上传状态。
 */
@Getter
public enum FilingMaterialStatusEnum {

    /**
     * 未上传。
     */
    NONE(1, "未上传"),

    /**
     * 部分上传，仅销售/采购合同按订单数判定。
     */
    PARTIAL(2, "部分上传"),

    /**
     * 全部上传。
     */
    UPLOADED(3, "全部上传");

    @Getter(onMethod_ = @JsonValue)
    private final int value;

    private final String desc;

    FilingMaterialStatusEnum(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 按 value 查找枚举，未匹配返回 null。
     */
    public static FilingMaterialStatusEnum getByValue(Integer value) {
        if (value == null) {
            return null;
        }
        for (FilingMaterialStatusEnum e : values()) {
            if (e.value == value) {
                return e;
            }
        }
        return null;
    }

    /** 兼容旧请求的枚举名称，状态按业务值解析。 */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static FilingMaterialStatusEnum fromJson(JsonNode node) {
        if (node != null && (node.isIntegralNumber() || node.isTextual())) {
            String input = node.asText();
            for (FilingMaterialStatusEnum status : values()) {
                if (Integer.toString(status.value).equals(input) || status.name().equals(input)) {
                    return status;
                }
            }
        }
        throw new IllegalArgumentException("资料状态仅支持 1、2、3");
    }
}
