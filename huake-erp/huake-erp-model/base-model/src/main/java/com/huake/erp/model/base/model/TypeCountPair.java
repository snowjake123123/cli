package com.huake.erp.model.base.model;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Objects;

/**
 * 通用键值对实体类（适配 状态数据统计 类型）
 */
@Data
@ApiModel(value = "键值对实体")
@AllArgsConstructor
@NoArgsConstructor
public class TypeCountPair implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "类型、状态")
    private Integer type;

    @ApiModelProperty(value = "值、数量")
    private Integer count;

    public static TypeCountPair of(Integer type, Integer count) {
        if (Objects.isNull(type)) {
            return new TypeCountPair();
        }
        return new TypeCountPair(type, count);
    }

}
