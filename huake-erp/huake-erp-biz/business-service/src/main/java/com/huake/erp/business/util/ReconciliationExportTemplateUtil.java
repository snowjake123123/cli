package com.huake.erp.business.util;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * 对账导出模板的本位币表头替换，保留原单元格样式与合并区域。
 *
 * @author 杨海生
 * @since 2026-11-12
 */
public final class ReconciliationExportTemplateUtil {

    private ReconciliationExportTemplateUtil() {
    }

    /**
     * 将模板内标记的本位币表头替换为当前组织的币别代码。
     *
     * @param template 模板输入流，由本方法关闭
     * @param baseCurrency 当前组织本位币代码
     * @return 已替换表头的内存模板流
     * @throws IOException 模板读取或写入失败
     */
    public static InputStream withBaseCurrency(InputStream template, String baseCurrency) throws IOException {
        try (InputStream input = template;
             Workbook workbook = WorkbookFactory.create(input);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            // 模板仅对本位币列设置占位符，原币金额及币别列不参与替换。
            for (Sheet sheet : workbook) {
                for (Row row : sheet) {
                    for (Cell cell : row) {
                        if (cell.getCellType() == CellType.STRING) {
                            String value = cell.getStringCellValue();
                            if (value.contains("{baseCurrency}")) {
                                cell.setCellValue(value.replace("{baseCurrency}", baseCurrency));
                            }
                        }
                    }
                }
            }
            workbook.write(output);
            return new ByteArrayInputStream(output.toByteArray());
        }
    }
}
