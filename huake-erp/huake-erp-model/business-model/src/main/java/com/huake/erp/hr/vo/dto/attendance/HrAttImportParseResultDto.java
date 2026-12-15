package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.enums.attendance.HrAttImportRowParseResultEnum;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤 Excel 来源行解析结果。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
public final class HrAttImportParseResultDto {
    /**
     * Excel来源行号，从1开始。
     */
    private Integer rowNo;
    /**
     * 来源姓名，用于人员映射。
     */
    private String externalEmployeeName;
    /**
     * 来源工号，保留前导零。
     */
    private String externalJobNumber;
    /**
     * 来源考勤业务日期。
     */
    private Date businessDate;
    /**
     * 申请原始开始时间，按系统东八区解析。
     */
    private Date startTime;
    /**
     * 申请原始结束时间，按系统东八区解析。
     */
    private Date endTime;
    /**
     * 来源行解析结果，不改变后续业务结果分类。
     */
    private HrAttImportRowParseResultEnum parseResult;
    /**
     * 行级失败编码，成功和忽略行为空，不改变原结果分类。
     */
    private String resultCode;
    /**
     * 可展示的校验原因，含出错字段和原始值。
     */
    private String resultReason;
    /**
     * 来源字段快照，不覆盖上传原始值。
     */
    private String sourceDataJson;
    /**
     * 通过校验后的标准化数据，解析失败时为空。
     */
    private HrAttImportData data;
}
