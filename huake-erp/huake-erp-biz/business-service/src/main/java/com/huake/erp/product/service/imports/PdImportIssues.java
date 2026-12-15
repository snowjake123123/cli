package com.huake.erp.product.service.imports;

import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.vo.ImportResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 导入过程中按行收集的错误和提醒。每行最后只输出一条结果：错误文件按行号写原因，同一行出现多条结果会冲突。
 * 文案取自 ImportConstants（已按语言解析好的 {@code messages}），占位符用 {}。
 *
 * @author kian
 * @since 2026-11-30
 */
public class PdImportIssues {

    private final Map<String, String> messages;
    private final Map<Integer, List<ImportResult>> byRow = new TreeMap<>();
    private final List<ImportValidatorResult> general = new ArrayList<>();
    private boolean hasError;

    public PdImportIssues(Map<String, String> messages) {
        this.messages = messages;
    }

    /**
     * 某行的错误：整批不导
     *
     * @param rowNumber Excel 行号
     * @param key       ImportConstants 文案键
     * @param args      占位参数
     */
    public void error(int rowNumber, String key, Object... args) {
        hasError = true;
        byRow.computeIfAbsent(rowNumber, k -> new ArrayList<>()).add(ImportResult.error(text(key), args));
    }

    /**
     * 某行的错误，原因是已经翻译好的文字（例如业务异常的提示）
     *
     * @param rowNumber Excel 行号
     * @param message   提示文字
     */
    public void errorText(int rowNumber, String message) {
        hasError = true;
        byRow.computeIfAbsent(rowNumber, k -> new ArrayList<>()).add(ImportResult.error(message));
    }

    /**
     * 某行的提醒：照常导入
     *
     * @param rowNumber Excel 行号
     * @param key       ImportConstants 文案键
     * @param args      占位参数
     */
    public void warn(int rowNumber, String key, Object... args) {
        byRow.computeIfAbsent(rowNumber, k -> new ArrayList<>()).add(ImportResult.warn(text(key), args));
    }

    /**
     * 不属于某一行的提醒
     *
     * @param key  ImportConstants 文案键
     * @param args 占位参数
     */
    public void warnGeneral(String key, Object... args) {
        general.add(ImportValidatorResult.warn(text(key), args));
    }

    /**
     * 不属于某一行的错误（例如模板不对）
     *
     * @param key  ImportConstants 文案键
     * @param args 占位参数
     */
    public void errorGeneral(String key, Object... args) {
        hasError = true;
        general.add(ImportValidatorResult.error(text(key), args));
    }

    public boolean hasError() {
        return hasError;
    }

    /**
     * 有错误的行数
     *
     * @return 行数
     */
    public long errorRowCount() {
        return byRow.values().stream().filter(ImportResult::containErrorResult).count();
    }

    /**
     * 输出到导入结果：不属于某行的在前，然后按行号每行一条
     *
     * @param irList 导入结果
     */
    public void drainTo(List<ImportValidatorResult> irList) {
        irList.addAll(general);
        byRow.forEach((rowNumber, results) -> {
            ImportValidatorResult result = new ImportValidatorResult(results, ImportResultTypeEnum.NORMAL.getValue());
            result.setRowNumber(rowNumber);
            irList.add(result);
        });
        general.clear();
        byRow.clear();
    }

    /**
     * 取文案
     *
     * @param key ImportConstants 文案键
     * @return 当前语言的文案
     */
    public String text(String key) {
        return messages.getOrDefault(key, key);
    }
}
