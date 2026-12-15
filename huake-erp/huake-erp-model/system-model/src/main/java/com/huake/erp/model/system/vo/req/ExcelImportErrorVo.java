package com.huake.erp.model.system.vo.req;

import lombok.Getter;
import lombok.Setter;

import java.io.InputStream;
import java.io.Serializable;
import java.util.List;

/**
 * Excel导出参数
 *
 * @author wangkai
 * @since 2023-03-20
 */
@Getter
@Setter
public class ExcelImportErrorVo implements Serializable {
    private static final long serialVersionUID = -6996809166412887870L;
    /**
     * 模板文件流
     */
    private transient InputStream inputStream;
    /**
     * 起始数据行号
     */
    private Integer dataRowIndex;
    /**
     * 表头起始行号
     */
    private Integer headRowIndex;
    /**
     * 第几列
     */
    private Integer colIndex;
    /**
     * 列名
     */
    private String colName;
    /**
     * 导出文件名
     */
    private String fileName;
    /**
     * 导出文件sheet序号
     */
    private Integer sheetNo;
    /**
     * 错误提示信息集合
     */
    private transient List<String> commentList;
}
