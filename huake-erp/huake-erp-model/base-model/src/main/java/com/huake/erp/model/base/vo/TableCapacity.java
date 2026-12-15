package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 数据表容量信息
 *
 * @author heyangyang
 * @since 2025-07-02
 */
@Getter
@Setter
public class TableCapacity implements Serializable {

    @Serial
    private static final long serialVersionUID = 3446430238211788492L;

    @ApiModelProperty(value = "表名")
    private String tableName;

    @ApiModelProperty(value = "表大小(MB)")
    private BigDecimal tableSize;
}
