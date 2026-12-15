package com.huake.erp.business.print;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 删除、隐藏行信息
 *
 * @author heyangyang
 * @since 2025-02-14
 */
@Getter
@Setter
@ToString
public class PrintDeleteHideVo implements Serializable {

    /**
     * 当前行
     */
    private Integer currentRow;

    /**
     * 当前列
     */
    private Integer currentCol;

    /**
     * 替换列
     */
    private Integer replaceCurrentCol;

    /**
     * 当前行数据
     */
    private String value;

    /**
     * 类型 0 隐藏 1 删除
     */
    private Integer type;

    /**
     * 需要删除的行信息 默认1行
     */
    private Integer deleteRow = 1;

}
