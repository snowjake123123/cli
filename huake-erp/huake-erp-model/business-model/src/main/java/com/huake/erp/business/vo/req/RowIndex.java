package com.huake.erp.business.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 行号
 *
 * @author kimi
 * @since 2024-01-10
 **/
@Data
@ApiModel
public class RowIndex implements Serializable {
    @Serial
    private static final long serialVersionUID = -2120939292691483200L;

    @ExcelIgnore
    private Integer rowIndex;
}
