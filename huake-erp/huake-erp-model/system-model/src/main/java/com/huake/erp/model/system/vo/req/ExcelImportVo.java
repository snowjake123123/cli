package com.huake.erp.model.system.vo.req;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * Excel导出参数
 *
 * @author wangkai
 * @since 2023-03-20
 */
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ExcelImportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6996809166412887870L;

    /**
     * 文件名
     */
    private String fileName;
    /**
     * 文件类型
     */
    private String fileType;
    /**
     * sheet序号
     */
    private Integer sheetNo = 0;
    /**
     * 导出数据对象Class
     */
    private Class<?> clazz;
    /**
     * 起始表头行号
     */
    private Integer headRowIndex = 0;
    /**
     * 起始数据行号
     */
    private Integer dataRowIndex = 1;
}
