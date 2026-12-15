package com.huake.erp.hr.vo.excel.attendance.template;

import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import lombok.Getter;
import lombok.Setter;

/**
 * 久火模板请假审批 Excel 行数据。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
public final class HrAttTemplateLeaveExcelVo extends RowIndex {
    @ExcelProperty(value = "姓名", index = 0)
    private String employeeName;
    @ExcelProperty(value = "工号", index = 1)
    private String jobNumber;
    @ExcelProperty(value = "审批编号", index = 2)
    private String businessCode;
    @ExcelProperty(value = "审批结果", index = 3)
    private String approvalResult;
    @ExcelProperty(value = "开始时间", index = 4)
    private String startTimeText;
    @ExcelProperty(value = "结束时间", index = 5)
    private String endTimeText;
    @ExcelProperty(value = "时长", index = 6)
    private String durationText;
    @ExcelProperty(value = "请假类型", index = 7)
    private String leaveTypeName;
    @ExcelProperty(value = "请假事由", index = 8)
    private String reason;
}
