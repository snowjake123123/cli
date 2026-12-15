package com.huake.erp.model.system.vo.req;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.InputStream;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * Excel导出参数
 *
 * @param <T> t
 * @author wangkai
 * @since 2023-03-20
 */
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ExcelExportVo<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = -6996809166412887870L;

    /**
     * 模板文件流
     */
    private transient InputStream inputStream;
    /**
     * 导出文件名
     */
    private String fileName;
    /**
     * 导出文件sheet名
     */
    private String sheetName;
    /**
     * 导出数据对象Class
     *
     * @param T 泛型限制的导出数据对象Class
     */
    private Class<T> clazz;
    /**
     * 导出数据的集合
     *
     * @param T 泛型限制的导出数据的集合
     */
    private transient List<T> dataList;

    /**
     * sheet页页码
     */
    private Integer sheetIdx;
}
