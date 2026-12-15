package com.huake.erp.business.vo;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 图片信息
 *
 * @author heyangyang
 * @since 2026-02-05
 */

@Getter
@Setter
public class ExcelImageInfo implements Serializable {

    private final byte[] data;           // 图片数据
    private final String type;           // 图片类型: embedded(内嵌) 或 floating(浮动)
    private final int row;               // 所在行 (0-based)
    private final int col;               // 所在列 (0-based)
    private final String name;           // 图片名称/ID
    private final int endRow;            // 结束行 (0-based)
    private final int endCol;            // 结束列 (0-based)
    private final String sheetName;      // 所在工作表名称
    private final String mimeType;       // 图片MIME类型
    private final int index;             // 图片索引（在工作表中的序号）
    private final boolean isDuplicate;   // 是否为重复图片（内容相同）

    public ExcelImageInfo(byte[] data, String type, int row, int col,
                             String name, int endRow, int endCol,
                             String sheetName, String mimeType,
                             int index, boolean isDuplicate) {
        this.data = data;
        this.type = type;
        this.row = row;
        this.col = col;
        this.name = name;
        this.endRow = endRow;
        this.endCol = endCol;
        this.sheetName = sheetName;
        this.mimeType = mimeType;
        this.index = index;
        this.isDuplicate = isDuplicate;
    }

    // 获取实际行列号（1-based）
    public int getActualRow() {
        return row + 1;
    }

    public int getActualCol() {
        return col + 1;
    }

    public int getActualEndRow() {
        return endRow + 1;
    }

    public int getActualEndCol() {
        return endCol + 1;
    }

    @Override
    public String toString() {
        return String.format("ImageInfo{工作表='%s', 类型='%s', 位置=[%d行%d列]到[%d行%d列], " +
                        "名称='%s', 大小=%d bytes, 类型=%s, 序号=%d, 重复=%s}",
                sheetName, type, getActualRow(), getActualCol(),
                getActualEndRow(), getActualEndCol(), name,
                data != null ? data.length : 0, mimeType, index, isDuplicate);
    }


}
