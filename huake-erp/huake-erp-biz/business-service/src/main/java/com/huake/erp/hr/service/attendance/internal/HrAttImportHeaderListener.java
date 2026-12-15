package com.huake.erp.hr.service.attendance.internal;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.enums.CellExtraTypeEnum;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.excel.metadata.CellExtra;
import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 钉钉按完整列名绑定物理列号，并按真实行列恢复合并数据。
 *
 * @param <T> 来源行模型
 * @author lwk
 * @since 2026-10-26
 */
@Slf4j
public class HrAttImportHeaderListener<T extends RowIndex> extends AnalysisEventListener<Map<Integer, String>> {
    private final Class<T> rowType;
    private final String fileName;
    private final int headRows;
    private final Map<String, Field> required;
    private final Map<Integer, String> headers = new HashMap<>();
    private final Map<Integer, Field> bindings = new LinkedHashMap<>();
    private final TreeMap<Integer, Map<Integer, String>> rows = new TreeMap<>();
    private final List<CellExtra> merges = new ArrayList<>();
    private final List<T> results = new ArrayList<>();
    private boolean validated;

    /**
     * 创建独立的文件解析器，列定义只读取缓存元数据。
     *
     * @param rowType 来源行类型
     * @param fileName 来源文件名
     * @param headRows 已约定的表头行数
     */
    public HrAttImportHeaderListener(Class<T> rowType, String fileName, int headRows) {
        this.rowType = rowType;
        this.fileName = fileName;
        this.headRows = headRows;
        this.required = HrAttDingTalkImportColumns.fields(rowType);
    }

    @Override
    public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
        headMap.forEach((column, value) -> {
            if (value != null && !value.isBlank()) {
                String normalized = HrAttDingTalkImportColumns.normalize(value);
                if (!normalized.isEmpty()) {
                    headers.put(column, normalized);
                }
            }
        });
    }

    @Override
    public void invoke(Map<Integer, String> data, AnalysisContext context) {
        validateHeaders();
        // 保留物理行号及空行，合并值恢复后再判断业务行是否为空。
        rows.put(context.readRowHolder().getRowIndex(), new HashMap<>(data));
        if (rows.size() > NumberConstants.FIFTY_THOUSAND) {
            throw new ServiceException(CommonErrorCode.IMPORTED_DATA_ROWS_RESTRICTION);
        }
    }

    @Override
    public void extra(CellExtra extra, AnalysisContext context) {
        if (extra.getType() == CellExtraTypeEnum.MERGE && extra.getFirstRowIndex() >= headRows) {
            merges.add(extra);
        }
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        validateHeaders();
        restoreMerges();
        // 合并值已恢复，逐行移除原始单元格，避免原文和转换结果同时保留整表。
        while (!rows.isEmpty()) {
            Map.Entry<Integer, Map<Integer, String>> entry = rows.pollFirstEntry();
            if (bindings.keySet().stream().anyMatch(column -> nonBlank(entry.getValue().get(column)))) {
                results.add(toSource(entry.getKey(), entry.getValue()));
            }
        }
        log.debug("钉钉表头及合并数据解析完成，file={}，requiredColumns={}，rows={}", fileName, bindings.size(), results.size());
    }

    /**
     * 返回已恢复合并值且排除空业务行的来源数据。
     *
     * @return 来源模型列表，行号为Excel真实行号
     */
    public List<T> results() {
        return results;
    }

    private void validateHeaders() {
        if (validated) {
            return;
        }
        List<String> missing = new ArrayList<>();
        List<String> ambiguous = new ArrayList<>();
        required.forEach((label, field) -> {
            String expected = HrAttDingTalkImportColumns.normalize(label);
            List<Integer> columns = headers.entrySet().stream().filter(entry -> expected.equals(entry.getValue()))
                    .map(Map.Entry::getKey).sorted().toList();
            if (columns.isEmpty()) {
                missing.add(label);
            } else if (columns.size() > 1) {
                ambiguous.add(label + columns.stream().map(column -> column + 1).toList());
            } else {
                bindings.put(columns.get(0), field);
            }
        });
        if (!missing.isEmpty() || !ambiguous.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_COLUMNS_INVALID, fileName,
                    HrAttDingTalkImportColumns.typeName(rowType),
                    String.join("、", missing), String.join("、", ambiguous));
        }
        validated = true;
    }

    private void restoreMerges() {
        for (CellExtra merge : merges) {
            if (!bindings.containsKey(merge.getFirstColumnIndex())) {
                continue;
            }
            String value = rows.getOrDefault(merge.getFirstRowIndex(), Map.of()).get(merge.getFirstColumnIndex());
            if (!nonBlank(value)) {
                continue;
            }
            for (Integer column : bindings.keySet()) {
                if (column < merge.getFirstColumnIndex() || column > merge.getLastColumnIndex()) {
                    continue;
                }
                for (int row = merge.getFirstRowIndex(); row <= merge.getLastRowIndex(); row++) {
                    if (row - headRows >= NumberConstants.FIFTY_THOUSAND) {
                        throw new ServiceException(CommonErrorCode.IMPORTED_DATA_ROWS_RESTRICTION);
                    }
                    rows.computeIfAbsent(row, ignored -> new HashMap<>()).put(column, value);
                }
            }
        }
    }

    private T toSource(Integer index, Map<Integer, String> cells) {
        try {
            T source = rowType.getDeclaredConstructor().newInstance();
            source.setRowIndex(index + 1);
            for (Map.Entry<Integer, Field> binding : bindings.entrySet()) {
                binding.getValue().set(source, cells.get(binding.getKey()));
            }
            return source;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("钉钉来源模型绑定失败：" + rowType.getSimpleName(), exception);
        }
    }

    private boolean nonBlank(String value) {
        return value != null && !value.isBlank();
    }
}
