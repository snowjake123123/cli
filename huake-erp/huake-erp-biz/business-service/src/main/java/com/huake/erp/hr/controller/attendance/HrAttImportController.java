package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttImportDeleteService;
import com.huake.erp.hr.service.attendance.HrAttImportService;
import com.huake.erp.hr.vo.req.attendance.HrAttImportBatchDeleteReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttImportBatchIdReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttImportBatchPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttImportEmployeePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttImportMappingSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportBatchRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportEmployeePageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportPreviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportResultRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportUploadRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 行政考勤导入接口。
 *
 * @author lwk
 * @since 2026-08-11
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/import")
@Api(tags = "行政考勤导入接口")
public class HrAttImportController {

    @Resource
    private HrAttImportService hrAttImportService;
    @Resource
    private HrAttImportDeleteService hrAttImportDeleteService;

    /**
     * 上传同一考勤类型的钉钉Excel文件并返回解析及人员映射结果。
     *
     * @param sourceType     导入来源，本次仅支持1钉钉
     * @param attendanceType 考勤类型：1每日统计、2请假、3加班、4出差、5外出
     * @param files          同一批次的Excel文件，1至3个
     * @return 批次ID、第二步人员映射及日期忽略数据
     */
    @PostMapping(value = "/upload")
    @ApiOperation(value = "上传并解析考勤文件", notes = "使用multipart/form-data，多个文件重复使用files字段；仅支持历史数据")
    @SysLog(value = "上传考勤导入文件", logType = LogEnumType.INSERT)
    public BaseResult<HrAttImportUploadRespVo> upload(
            @ApiParam(value = "导入来源：1钉钉", required = true, allowableValues = "1")
            @RequestParam Integer sourceType,
            @ApiParam(value = "考勤类型：1每日统计、2请假、3加班、4出差、5外出", required = true,
                    allowableValues = "1,2,3,4,5") @RequestParam Integer attendanceType,
            @ApiParam(value = "同一类型的Excel文件，支持xls、xlsx，1至3个", required = true)
            @RequestParam("files") MultipartFile[] files) {
        return hrAttImportService.upload(sourceType, attendanceType, files);
    }

    /**
     * 第二步点击下一步，保存人员选择并返回第三步导入计划。
     *
     * @param reqVo 批次ID及页面全部人员的匹配或忽略选择
     * @return 第三步计划数量及来源附件，不返回第二步人员明细
     */
    @PostMapping("/mapping/save")
    @ApiOperation(value = "保存人员映射并进入第三步", notes = "items提交页面全部人员；无需要处理人员才允许[]；漏项或待确认时拒绝进入第三步")
    @SysLog(value = "保存考勤导入人员映射", logType = LogEnumType.UPDATE)
    public BaseResult<HrAttImportPreviewRespVo> saveMapping(
            @ApiParam(value = "批次及页面全部人员的匹配或忽略选择，后端只更新实际变化", required = true)
            @Validated @RequestBody HrAttImportMappingSaveReqVo reqVo) {
        return hrAttImportService.saveMappings(reqVo);
    }

    /**
     * 按页面要求全量查询当前组织内可手动匹配的员工候选，不再分页。
     *
     * @param reqVo 批次ID及姓名或工号关键字
     * @return 员工候选列表，包含任职状态
     */
    @PostMapping("/mapping/employee/page")
    @ApiOperation(value = "查询导入手动匹配员工候选", notes = "地址保留，返回当前组织全量候选列表，不分页；支持姓名或工号关键字")
    public BaseResult<List<HrAttImportEmployeePageRespVo>> employeePage(
            @ApiParam(value = "批次及员工关键字条件，不接收分页参数", required = true)
            @Validated @RequestBody HrAttImportEmployeePageReqVo reqVo) {
        return hrAttImportService.employeePage(reqVo);
    }

    /**
     * 确认导入并登记异步任务。
     *
     * @param reqVo 待确认的导入批次ID
     * @return 已确认的批次及当前处理状态
     */
    @PostMapping("/confirm")
    @ApiOperation("确认考勤导入")
    @SysLog(value = "确认考勤导入", logType = LogEnumType.UPDATE)
    public BaseResult<HrAttImportBatchRespVo> confirm(
            @ApiParam(value = "待确认的导入批次ID", required = true)
            @Validated @RequestBody HrAttImportBatchIdReqVo reqVo) {
        return hrAttImportService.confirm(reqVo);
    }

    /**
     * 轮询异步导入的批次状态及处理数量。
     *
     * @param reqVo 导入批次ID
     * @return 批次当前状态及各类来源行计数
     */
    @PostMapping("/status")
    @ApiOperation("查询考勤导入状态")
    public BaseResult<HrAttImportBatchRespVo> status(
            @ApiParam(value = "需要轮询状态的导入批次ID", required = true)
            @Validated @RequestBody HrAttImportBatchIdReqVo reqVo) {
        return hrAttImportService.status(reqVo);
    }

    /**
     * 查询导入结果及问题报告信息。
     *
     * @param reqVo 导入批次ID
     * @return 批次汇总、问题行及报告文件关联ID
     */
    @PostMapping("/result")
    @ApiOperation("查询考勤导入结果")
    public BaseResult<HrAttImportResultRespVo> result(
            @ApiParam(value = "需要查询结果的导入批次ID", required = true)
            @Validated @RequestBody HrAttImportBatchIdReqVo reqVo) {
        return hrAttImportService.result(reqVo);
    }

    /**
     * 下载本批导入的问题报告文件。
     *
     * @param batchId  导入批次ID
     * @param request  当前下载请求
     * @param response 输出问题报告文件的响应
     */
    @PostMapping("/report/download")
    @ApiOperation(value = "下载考勤导入问题报告", notes = "返回文件流，不返回BaseResult；batchId作为请求参数传入")
    @SysLog(value = "下载考勤导入问题报告", logType = LogEnumType.DOWNLOAD)
    public void downloadReport(
            @ApiParam(value = "需要下载问题报告的导入批次ID", required = true)
            @RequestParam Long batchId, HttpServletRequest request,
            HttpServletResponse response) {
        HrAttImportBatchIdReqVo reqVo = new HrAttImportBatchIdReqVo();
        reqVo.setBatchId(batchId);
        hrAttImportService.downloadReport(reqVo, request, response);
    }

    /**
     * 分页查询当前组织的导入批次。
     *
     * @param reqVo 分页、来源、考勤类型及批次状态筛选
     * @return 导入批次分页
     */
    @PostMapping("/batch/page")
    @ApiOperation("考勤导入批次分页")
    public BaseResult<Page<HrAttImportBatchRespVo>> batchPage(
            @ApiParam(value = "分页、来源、考勤类型及状态筛选", required = true)
            @Validated @RequestBody HrAttImportBatchPageReqVo reqVo) {
        return hrAttImportService.batchPage(reqVo);
    }

    /**
     * 查询指定导入批次的详情。
     *
     * @param reqVo 导入批次ID
     * @return 批次、来源附件、问题行及报告关联ID
     */
    @PostMapping("/batch/detail")
    @ApiOperation("考勤导入批次详情")
    public BaseResult<HrAttImportResultRespVo> batchDetail(
            @ApiParam(value = "需要查询详情的导入批次ID", required = true)
            @Validated @RequestBody HrAttImportBatchIdReqVo reqVo) {
        return hrAttImportService.result(reqVo);
    }

    /**
     * 批量删除已完成批次及仍归属这些批次的外部历史数据，任一失败则全部回滚。
     *
     * @param reqVo 待删除批次ID集合，仅允许状态5成功、6部分成功、7失败
     * @return 操作结果，响应数据为空
     */
    @PostMapping("/batch/delete")
    @ApiOperation(value = "批量删除考勤导入批次", notes = "仅支持状态5、6、7，删除批次及当前归属导入数据，整批事务提交")
    @SysLog(value = "批量删除考勤导入批次", logType = LogEnumType.DEL)
    public BaseResult<Void> delete(
            @ApiParam(value = "待删除批次ID集合", required = true)
            @Validated @RequestBody HrAttImportBatchDeleteReqVo reqVo) {
        return hrAttImportDeleteService.delete(reqVo);
    }
}
