package com.huake.erp.model.base.model;

import cn.hutool.core.util.StrUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.io.Serializable;
import java.util.Objects;

/**
 * 通用键值对实体类（适配 KEY_VALUE_PAIR 类型）
 */
@Data
@ApiModel(value = "键值对实体")
@AllArgsConstructor
@NoArgsConstructor
public class KeyValuePair implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "键（如国家编码：CN/US）")
    private Long key;

    @ApiModelProperty(value = "值（如国家名称：中国/美国）")
    private String value;

    public static KeyValuePair of(Object key, Object value) {
        if (Objects.isNull(key) || StringUtils.isBlank(key.toString())) {
            return new KeyValuePair();
        }
        return new KeyValuePair(Long.valueOf(key.toString()), Objects.isNull(value) ? StrUtil.EMPTY : value.toString());
    }

}
