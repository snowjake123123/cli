package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttConfirmChangeService;
import com.huake.erp.hr.service.attendance.HrAttConfirmExportService;
import com.huake.erp.hr.service.attendance.HrAttConfirmFileService;
import com.huake.erp.hr.service.attendance.HrAttConfirmFlowService;
import com.huake.erp.hr.service.attendance.HrAttConfirmPdfService;
import com.huake.erp.hr.service.attendance.HrAttConfirmService;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmActionReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCertDetailReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCertExportReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmChangeReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCreateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCreateSendReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmDetailPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmDetailReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmEmployeeReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmMyPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmPreviewEmployeeReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmPreviewIdReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmSnapshotQueryReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmAppDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmAppPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmCertDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmCertRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmChangeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmCreateSendRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmOverviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmPreviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmRevisionPreviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmRevisionRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmSnapshotRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmVersionRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;

/**
 * 行政考勤确认后端接口。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "att/confirm")
@Api(tags = "行政考勤确认")
public class HrAttConfirmController {

    @Resource
    private HrAttConfirmService hrAttConfirmService;
    @Resource
    private HrAttConfirmPdfService hrAttConfirmPdfService;

    @Resource
    private HrAttConfirmFlowService hrAttConfirmFlowService;

    @Resource
    private HrAttConfirmFileService hrAttConfirmFileService;

    @Resource
    private HrAttConfirmExportService hrAttConfirmExportService;

    @Resource
    private HrAttConfirmChangeService hrAttConfirmChangeService;

    @PostMapping("/page")
    @ApiOperation(value = "02. 确认单列表：按条件分页查询")
    public BaseResult<Page<HrAttConfirmPageRespVo>> page(@RequestBody HrAttConfirmPageReqVo reqVo) {
        return hrAttConfirmService.page(reqVo);
    }

    @PostMapping("/overview")
    @ApiOperation(value = "01. 确认单概览：查看确认单数及人员确认、撤回数量")
    public BaseResult<HrAttConfirmOverviewRespVo> overview(@RequestBody HrAttConfirmPageReqVo reqVo) {
        return hrAttConfirmService.overview(reqVo);
    }

    @PostMapping("/preview")
    @ApiOperation(value = "03. 新建确认单：选择月份和人员，生成考勤预览", notes = "返回全部人员摘要，由前端分页展示；此时尚未创建确认单。")
    public BaseResult<HrAttConfirmPreviewRespVo> preview(@Validated @RequestBody HrAttConfirmCreateReqVo reqVo) {
        return hrAttConfirmFlowService.preview(reqVo);
    }

    @PostMapping("/preview/data")
    @ApiOperation(value = "06. 新建确认单：查看导入后的完整考勤预览", notes = "返回当前预览的全部人员摘要，包含已导入的修改，由前端分页展示；未导入时返回系统底稿。")
    public BaseResult<HrAttConfirmPreviewRespVo> previewData(
            @Validated @RequestBody HrAttConfirmPreviewIdReqVo reqVo) {
        return hrAttConfirmFlowService.previewData(reqVo);
    }

    @PostMapping("/preview/employee")
    @ApiOperation(value = "07. 新建确认单：查看某位员工的月度汇总和逐日明细")
    public BaseResult<HrAttConfirmSnapshotRespVo> previewEmployee(
            @Validated @RequestBody HrAttConfirmPreviewEmployeeReqVo reqVo) {
        return hrAttConfirmFlowService.previewEmployee(reqVo);
    }

    @PostMapping("/create-send")
    @ApiOperation(value = "09. 新建确认单：核对完成后创建并发送给员工", notes = "逐人发送并返回成功、失败结果；发送失败的员工可单独重试。")
    public BaseResult<HrAttConfirmCreateSendRespVo> createSend(@Validated @RequestBody HrAttConfirmCreateSendReqVo reqVo) {
        return hrAttConfirmFlowService.createSend(reqVo);
    }

    @PostMapping("/preview/download")
    @ApiOperation(value = "04. 新建确认单：下载可修改的考勤底稿Excel")
    public void downloadPreview(@Validated @RequestBody HrAttConfirmPreviewIdReqVo reqVo,
                                HttpServletResponse response) {
        hrAttConfirmFileService.download(reqVo.getPreviewId(), response);
    }

    @PostMapping("/preview/import")
    @ApiOperation(value = "05. 新建确认单：上传修改后的底稿并查看差异", notes = "校验通过后保存本次预览修订；不修改正式考勤数据。")
    public BaseResult<HrAttConfirmRevisionPreviewRespVo> importPreview(
            @RequestParam("previewId") String previewId, @RequestParam("file") MultipartFile file) {
        return hrAttConfirmFileService.importPreview(previewId, file);
    }

    @PostMapping("/preview/restore")
    @ApiOperation(value = "08. 新建确认单：放弃导入修改，恢复系统底稿")
    public BaseResult<HrAttConfirmPreviewRespVo> restorePreview(
            @Validated @RequestBody HrAttConfirmPreviewIdReqVo reqVo) {
        return hrAttConfirmFlowService.restorePreview(reqVo);
    }

    @SysLog(value = "考勤确认结果导出", logType = LogEnumType.DOWNLOAD)
    @PostMapping("/export")
    @ApiOperation(value = "18. 确认单列表：导出当前筛选范围内的全部确认单及明细")
    public void export(@RequestBody HrAttConfirmPageReqVo reqVo, HttpServletResponse response) {
        hrAttConfirmExportService.exportList(reqVo, response);
    }

    @SysLog(value = "单张考勤确认结果导出", logType = LogEnumType.DOWNLOAD)
    @PostMapping("/export/row")
    @ApiOperation(value = "19. 确认单详情：导出本张确认单及人员考勤明细")
    public void exportRow(@Validated @RequestBody HrAttConfirmDetailReqVo reqVo, HttpServletResponse response) {
        hrAttConfirmExportService.exportOne(reqVo.getConfirmId(), response);
    }

    @PostMapping("/cert/page")
    @ApiOperation(value = "20. 管理端确认凭证：分页查询员工确认记录")
    public BaseResult<Page<HrAttConfirmCertRespVo>> certPage(@RequestBody HrAttConfirmPageReqVo reqVo) {
        return hrAttConfirmService.adminCerts(reqVo);
    }

    @PostMapping("/cert/detail")
    @ApiOperation(value = "21. 管理端确认凭证：查看确认信息和对应考勤内容")
    public BaseResult<HrAttConfirmCertDetailRespVo> certDetail(
            @Validated @RequestBody HrAttConfirmCertDetailReqVo reqVo) {
        return hrAttConfirmService.adminCertDetail(reqVo.getCertId());
    }

    /**
     * 单凭证PDF下载：certId唯一定位历史发送版本，失效后仍可下载。
     */
    @SysLog(value = "考勤确认凭证PDF下载", logType = LogEnumType.DOWNLOAD)
    @PostMapping("/cert/download")
    @ApiOperation(value = "29. 管理端确认凭证：下载指定凭证PDF", notes = "按certId下载单个PDF，已失效凭证每页水印；不提供批量PDF或ZIP。")
    public void certDownload(@Validated @RequestBody HrAttConfirmCertDetailReqVo reqVo, HttpServletResponse response) {
        hrAttConfirmPdfService.download(reqVo.getCertId(), response);
    }

    @SysLog(value = "考勤确认凭证清单导出", logType = LogEnumType.DOWNLOAD)
    @PostMapping("/cert/export")
    @ApiOperation(value = "22. 管理端确认凭证：导出所选或全部凭证", notes = "始终返回13列Excel清单；ids与筛选及权限取交集，空集合导出全部，不生成PDF。")
    public void certExport(@RequestBody HrAttConfirmCertExportReqVo reqVo, HttpServletResponse response) {
        hrAttConfirmExportService.exportCerts(reqVo, response);
    }

    @PostMapping("/withdraw-failure/page")
    @ApiOperation(value = "23. 异常处理：分页查询正式考勤变化后自动撤回失败的记录")
    public BaseResult<Page<HrAttConfirmChangeRespVo>> withdrawFailures(@RequestBody HrAttConfirmPageReqVo reqVo) {
        return hrAttConfirmChangeService.failedPage(reqVo);
    }

    @PostMapping("/withdraw-failure/retry")
    @ApiOperation(value = "24. 异常处理：重试一条自动撤回失败记录")
    public BaseResult<Void> retryWithdraw(@Validated @RequestBody HrAttConfirmChangeReqVo reqVo) {
        return hrAttConfirmChangeService.retry(reqVo.getChangeId());
    }

    @PostMapping("/detail")
    @ApiOperation(value = "10. 确认单详情：查看基本信息、状态统计和人员确认明细")
    public BaseResult<HrAttConfirmDetailRespVo> detail(@Validated @RequestBody HrAttConfirmDetailReqVo reqVo) {
        return hrAttConfirmService.detail(reqVo.getConfirmId());
    }

    /**
     * 查询详情页的发送版本历史。
     */
    @PostMapping("/detail/versions")
    @ApiOperation(value = "12. 确认单详情：分页查看历次发送版本")
    public BaseResult<Page<HrAttConfirmVersionRespVo>> versions(
            @Validated @RequestBody HrAttConfirmDetailPageReqVo reqVo) {
        return hrAttConfirmService.versions(reqVo);
    }

    /**
     * 查询详情页的数据修订记录。
     */
    @PostMapping("/detail/revisions")
    @ApiOperation(value = "13. 确认单详情：分页查看导入修改记录", notes = "查看修改前后内容及修订说明，分钟类时长按小时展示。")
    public BaseResult<Page<HrAttConfirmRevisionRespVo>> revisions(
            @Validated @RequestBody HrAttConfirmDetailPageReqVo reqVo) {
        return hrAttConfirmService.revisions(reqVo);
    }

    @PostMapping("/draft/refresh")
    @ApiOperation(value = "16. 确认单详情：按最新正式考勤刷新某位员工的未发送底稿")
    public BaseResult<Void> refreshDraft(@Validated @RequestBody HrAttConfirmEmployeeReqVo reqVo) {
        return hrAttConfirmService.refreshDraft(reqVo);
    }

    @PostMapping("/send")
    @ApiOperation(value = "17. 确认单详情：为某位员工重试发送或撤回后重新发送")
    public BaseResult<Void> send(@Validated @RequestBody HrAttConfirmActionReqVo reqVo) {
        return hrAttConfirmService.send(reqVo);
    }

    @PostMapping("/remind")
    @ApiOperation(value = "14. 确认单详情：提醒某位员工确认已发送的考勤")
    public BaseResult<Void> remind(@Validated @RequestBody HrAttConfirmActionReqVo reqVo) {
        return hrAttConfirmService.remind(reqVo);
    }

    @SysLog(value = "管理员撤回指定版本考勤确认", logType = LogEnumType.UPDATE)
    @PostMapping("/withdraw")
    @ApiOperation(value = "15. 确认单详情：撤回某位员工已查看版本的考勤",
            notes = "必须原样回传详情中的expectedSnapshotId和expectedSendTimes；缺失、状态或版本变化时拒绝操作并提示刷新。")
    public BaseResult<Void> withdraw(@Validated @RequestBody HrAttConfirmActionReqVo reqVo) {
        return hrAttConfirmService.withdraw(reqVo);
    }

    @SysLog(value = "员工确认本人考勤", logType = LogEnumType.UPDATE)
    @PostMapping("/app/confirm")
    @ApiOperation(value = "27. 员工端：确认本人已查看版本的考勤",
            notes = "必须原样回传app/detail中的expectedSnapshotId和expectedSendTimes；仅同一发送快照的重复确认可幂等成功。")
    public BaseResult<Void> employeeConfirm(@Validated @RequestBody HrAttConfirmEmployeeReqVo reqVo) {
        return hrAttConfirmService.employeeConfirm(reqVo);
    }

    @PostMapping("/app/list")
    @ApiOperation(value = "25. 员工端：分页查看本人收到或已撤回的考勤确认单")
    public BaseResult<Page<HrAttConfirmAppPageRespVo>> appPage(@RequestBody PageVO pageVo) {
        return hrAttConfirmService.appPage(pageVo.getPageNum() == null ? null : pageVo.getPageNum().longValue(),
                pageVo.getPageSize() == null ? null : pageVo.getPageSize().longValue());
    }

    @PostMapping("/app/detail")
    @ApiOperation(value = "26. 员工端：查看本人确认单信息、月度指标、每日明细和签名设置",
            notes = "响应expectedSnapshotId和expectedSendTimes为本次查看的版本，确认时必须原样回传；查询本身不要求版本参数。")
    public BaseResult<HrAttConfirmAppDetailRespVo> appDetail(@Validated @RequestBody HrAttConfirmEmployeeReqVo reqVo) {
        return hrAttConfirmService.appDetail(reqVo);
    }

    @PostMapping("/app/cert/list")
    @ApiOperation(value = "28. 员工端：分页查看本人已发送的考勤确认记录", notes = "支持keyword模糊匹配确认单名称或考勤月份；发送后即可查看，无需先确认。已撤回记录和失效凭证不显示；无凭证时id为空，使用confirmEmployeeId查看确认详情。")
    public BaseResult<Page<HrAttConfirmCertRespVo>> myCerts(@RequestBody HrAttConfirmMyPageReqVo reqVo) {
        return hrAttConfirmService.myCerts(reqVo);
    }

    @PostMapping("/snapshot")
    @ApiOperation(value = "11. 确认单详情：查看某位员工的考勤汇总和逐日明细", notes = "不传发送次数时查看当前发送版本，尚未发送时查看底稿；传0查看最新底稿，传正整数查看对应历史发送版本。")
    public BaseResult<HrAttConfirmSnapshotRespVo> snapshot(@Validated @RequestBody HrAttConfirmSnapshotQueryReqVo reqVo) {
        return hrAttConfirmService.adminSnapshot(reqVo);
    }
}
