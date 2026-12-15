package com.huake.erp.co.controller.report;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.enums.report.ReportTypeEnum;
import com.huake.erp.co.service.report.CoWrExportService;
import com.huake.erp.co.service.report.CoWrRecordService;
import com.huake.erp.co.vo.req.report.CoWrRecordPageReqVo;
import com.huake.erp.co.vo.resp.report.CoWrExportFileRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordPageRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.msg.WrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 工作报告中心-公共 Controller（导出）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "wr")
@Api(tags = "工作报告中心-公共")
public class CoWrCommonController {

    /**
     * CSV 表头
     */
    private static final String[] CSV_HEADERS = {"报告编号", "报告名称", "汇报人", "汇报部门", "报告类型",
            "周期", "提交方式", "提交截止时间", "是否逾期", "状态"};

    @Resource
    private CoWrRecordService coWrRecordService;

    @Resource
    private CoWrExportService coWrExportService;

    /**
     * 导出当前页报告，生成文件并返回预览链接
     *
     * @param reqVo 查询参数（与列表一致，含分页）
     * @return 导出文件链接
     */
    @ApiOperation("工作报告中心-导出当前页")
    @PostMapping("common/exportCsv")
    public BaseResult<CoWrExportFileRespVo> exportCsv(@RequestBody CoWrRecordPageReqVo reqVo) {
        // 勾选导出时按勾选数量一次取回，避免受默认分页大小影响
        if (CollUtil.isNotEmpty(reqVo.getRecordIds())) {
            reqVo.setPageNum(1);
            reqVo.setPageSize(reqVo.getRecordIds().size());
        }
        BaseResult<Page<CoWrRecordPageRespVo>> result = coWrRecordService.page(reqVo);
        List<CoWrRecordPageRespVo> records = result.getData() == null ? null : result.getData().getRecords();
        if (CollUtil.isEmpty(records)) {
            throw new ServiceException(WrErrorCode.WR_EXPORT_EMPTY);
        }
        List<String[]> rows = new ArrayList<>(records.size());
        for (CoWrRecordPageRespVo record : records) {
            rows.add(new String[]{
                    record.getCode(),
                    record.getTitle(),
                    record.getReporterName(),
                    record.getDeptName(),
                    record.getReportTypeName(),
                    periodShowForExport(record),
                    submitModeName(record.getSubmitMode()),
                    record.getDeadline() == null ? null : DateUtil.formatDateTime(record.getDeadline()),
                    Boolean.TRUE.equals(record.getLateFlag()) ? "是" : "否",
                    record.getStatusName()
            });
        }
        String fileName = "工作报告-" + DateUtil.format(new Date(), "yyyyMMddHHmmss") + ".csv";
        String fileUrl = coWrExportService.upload(coWrExportService.buildCsv(CSV_HEADERS, rows),
                ".csv", "text/csv;charset=UTF-8");
        CoWrExportFileRespVo respVo = new CoWrExportFileRespVo();
        respVo.setFileType(2);
        respVo.setFileUrl(fileUrl);
        respVo.setFileName(fileName);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 导出周期文案：月报使用中文年月，避免 Excel 把 yyyy-MM 识别为日期后显示为 Nov-26。
     *
     * @param record 报告数据
     * @return 周期文案
     */
    private String periodShowForExport(CoWrRecordPageRespVo record) {
        if (Objects.equals(ReportTypeEnum.MONTHLY.getCode(), record.getReportType())
                && record.getPeriodStart() != null) {
            return DateUtil.format(record.getPeriodStart(), "yyyy年MM月");
        }
        return record.getPeriodShow();
    }

    /**
     * 提交方式名称
     *
     * @param submitMode 提交方式
     * @return 名称
     */
    private String submitModeName(Integer submitMode) {
        if (submitMode == null) {
            return null;
        }
        return submitMode == 2 ? "文件上传" : "在线填写";
    }
}
