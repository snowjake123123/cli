package com.huake.erp.business.excel.handler;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 读取excel数据的方法
 *
 * @author heyangyang
 * @since 2024-08-14
 */
public class EasyExcelReadListener implements ReadListener<Map<Integer, Object>> {

    private List<List<Object>> data;
    private List<WriteCellStyle> cellStyles;

    public EasyExcelReadListener(List<List<Object>> data, List<WriteCellStyle> cellStyles) {
        this.data = data;
        this.cellStyles = cellStyles;
    }

    @Override
    public void invoke(Map<Integer, Object> dataMap, AnalysisContext context) {
        List<Object> rowData = new ArrayList<>(dataMap.values());
        data.add(rowData);
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext analysisContext) {

    }

}
