package com.huake.erp.product.service.imports;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import lombok.Getter;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 产品导入读表：第 3 行是表头，按表头名称对应到列定义，第 4 行起是数据。不认识的列忽略，列的位置不影响导入。
 *
 * @author kian
 * @since 2026-11-30
 */
@Getter
public class PdImportReadListener extends AnalysisEventListener<Map<Integer, String>> {

    /**
     * 表头所在行（从 0 开始）
     */
    public static final int HEAD_ROW_INDEX = 2;
    /**
     * 读取时跳过的行数：说明行、标题行、表头
     */
    public static final int HEAD_ROW_NUMBER = HEAD_ROW_INDEX + 1;

    /**
     * 列序号 → 表头文字（含不认识的列），提醒里用
     */
    private final Map<Integer, String> headers = new HashMap<>();
    private final Map<Integer, PdImportColumn> columnsByIndex = new HashMap<>();
    private final Map<PdImportColumn, Integer> indexByColumn = new EnumMap<>(PdImportColumn.class);
    private final List<PdImportRow> rows = new ArrayList<>();
    /**
     * 表头的列数（含不认识的列），错误原因写在它后面一列
     */
    private int headerCount;

    @Override
    public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
        if (context.readRowHolder().getRowIndex() != HEAD_ROW_INDEX) {
            return;
        }
        headMap.forEach((index, header) -> {
            headerCount = Math.max(headerCount, index + 1);
            if (header != null) {
                headers.put(index, header.strip());
            }
            PdImportColumn column = PdImportColumn.ofHeader(header);
            if (column != null && !indexByColumn.containsKey(column)) {
                columnsByIndex.put(index, column);
                indexByColumn.put(column, index);
            }
        });
    }

    @Override
    public void invoke(Map<Integer, String> data, AnalysisContext context) {
        PdImportRow row = new PdImportRow(context.readRowHolder().getRowIndex() + 1);
        data.forEach((index, value) -> {
            PdImportColumn column = columnsByIndex.get(index);
            if (column != null) {
                row.set(column, PdImportColumn.PERCENT.contains(column) && value != null ? value.strip().replaceAll("%$", "") : value);
            }
        });
        if (row.getValues().isEmpty()) {
            return;
        }
        if (rows.size() >= NumberConstants.FIFTY_THOUSAND) {
            throw new ServiceException(CommonErrorCode.IMPORTED_DATA_ROWS_RESTRICTION);
        }
        rows.add(row);
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        // 读完即可，校验由导入流程统一做
    }

    /**
     * 模板里缺少的必需列
     *
     * @return 缺少的列的表头名
     */
    public List<String> missingRequiredHeaders() {
        Set<PdImportColumn> present = indexByColumn.keySet();
        return PdImportColumn.REQUIRED.stream().filter(c -> !present.contains(c))
                .map(PdImportColumn::getHeader).collect(Collectors.toList());
    }
}
