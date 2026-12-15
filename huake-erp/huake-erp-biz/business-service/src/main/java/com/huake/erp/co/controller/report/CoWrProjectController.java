package com.huake.erp.co.controller.report;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.service.report.CoWrExportService;
import com.huake.erp.co.service.report.CoWrProjectActivityService;
import com.huake.erp.co.service.report.CoWrProjectService;
import com.huake.erp.co.vo.req.report.CoWrProjectAttachmentReqVo;
import com.huake.erp.co.vo.req.report.CoWrProjectCommentReqVo;
import com.huake.erp.co.vo.req.report.CoWrProjectIdReqVo;
import com.huake.erp.co.vo.req.report.CoWrProjectImplStatusReqVo;
import com.huake.erp.co.vo.req.report.CoWrProjectPageReqVo;
import com.huake.erp.co.vo.req.report.CoWrProjectSaveReqVo;
import com.huake.erp.co.vo.resp.report.CoWrExportFileRespVo;
import com.huake.erp.co.vo.resp.report.CoWrFlowOptionRespVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectActivityRespVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectCountRespVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectDetailRespVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectMatchRespVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectPageRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.msg.WrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 工作报告中心-项目方案 Controller
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "wr")
@Api(tags = "工作报告中心-项目方案")
public class CoWrProjectController {

    /**
     * 项目方案导出 CSV 表头
     */
    private static final String[] PROJECT_CSV_HEADERS = {"方案编号", "项目方案名称", "汇报人", "汇报部门",
            "审批状态", "实施状态", "项目分类", "提交方式", "项目负责人", "参与人",
            "计划开始日期", "计划结束日期", "实际开始日期", "实际结束日期", "更新日期"};

    @Resource
    private CoWrProjectService coWrProjectService;

    @Resource
    private CoWrProjectActivityService coWrProjectActivityService;

    @Resource
    private CoWrExportService coWrExportService;

    /**
     * 项目方案分页
     *
     * @param reqVo 查询参数
     * @return 分页结果
     */
    @ApiOperation("工作报告中心-项目方案分页")
    @PostMapping("project/page")
    public BaseResult<Page<CoWrProjectPageRespVo>> page(@RequestBody CoWrProjectPageReqVo reqVo) {
        return coWrProjectService.page(reqVo);
    }

    /**
     * 项目方案列表动态漏斗
     *
     * @param reqVo 查询参数
     * @return 漏斗选项分页结果
     */
    @ApiOperation("工作报告中心-项目方案动态漏斗")
    @PostMapping("project/funnel")
    public BaseResult<Page<CoWrFunnelItemVo>> funnel(@RequestBody CoWrProjectPageReqVo reqVo) {
        return coWrProjectService.funnel(reqVo);
    }

    /**
     * 导出当前页项目方案，生成文件并返回预览链接
     *
     * @param reqVo 查询参数（与列表一致，含分页）
     * @return 导出文件链接
     */
    @ApiOperation("工作报告中心-项目方案导出当前页")
    @PostMapping("project/exportCsv")
    public BaseResult<CoWrExportFileRespVo> exportCsv(@RequestBody CoWrProjectPageReqVo reqVo) {
        // 勾选导出时按勾选数量一次取回，避免受默认分页大小影响
        if (CollUtil.isNotEmpty(reqVo.getProjectIds())) {
            reqVo.setPageNum(1);
            reqVo.setPageSize(reqVo.getProjectIds().size());
        }
        BaseResult<Page<CoWrProjectPageRespVo>> result = coWrProjectService.page(reqVo);
        List<CoWrProjectPageRespVo> records = result.getData() == null ? null : result.getData().getRecords();
        if (CollUtil.isEmpty(records)) {
            throw new ServiceException(WrErrorCode.WR_EXPORT_EMPTY);
        }
        List<String[]> rows = new ArrayList<>(records.size());
        for (CoWrProjectPageRespVo project : records) {
            rows.add(new String[]{
                    project.getCode(),
                    project.getTitle(),
                    project.getReporterName(),
                    project.getDeptName(),
                    project.getApprovalStatusName(),
                    project.getImplStatusName(),
                    project.getCategoryName(),
                    project.getSubmitModeName(),
                    project.getOwnerName(),
                    project.getParticipantNames(),
                    project.getPlanStartDate() == null ? null : DateUtil.formatDate(project.getPlanStartDate()),
                    project.getPlanEndDate() == null ? null : DateUtil.formatDate(project.getPlanEndDate()),
                    project.getActualStartDate() == null ? null : DateUtil.formatDate(project.getActualStartDate()),
                    project.getActualEndDate() == null ? null : DateUtil.formatDate(project.getActualEndDate()),
                    project.getUpdateTime() == null ? null : DateUtil.formatDateTime(project.getUpdateTime())
            });
        }
        String fileName = "项目方案-" + DateUtil.format(new Date(), "yyyyMMddHHmmss") + ".csv";
        String fileUrl = coWrExportService.upload(coWrExportService.buildCsv(PROJECT_CSV_HEADERS, rows),
                ".csv", "text/csv;charset=UTF-8");
        CoWrExportFileRespVo respVo = new CoWrExportFileRespVo();
        respVo.setFileType(2);
        respVo.setFileUrl(fileUrl);
        respVo.setFileName(fileName);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 项目方案左侧分类数量
     *
     * @param reqVo 查询参数
     * @return 数量
     */
    @ApiOperation("工作报告中心-项目方案分类数量")
    @PostMapping("project/counts")
    public BaseResult<CoWrProjectCountRespVo> counts(@RequestBody(required = false) CoWrProjectPageReqVo reqVo) {
        return coWrProjectService.counts(reqVo == null ? new CoWrProjectPageReqVo() : reqVo);
    }

    /**
     * 保存项目方案草稿
     *
     * @param reqVo 保存参数
     * @return 项目方案ID
     */
    @ApiOperation("工作报告中心-保存项目方案")
    @PostMapping("project/save")
    @SysLog(value = "工作报告中心-保存项目方案", logType = LogEnumType.UPSERT)
    public BaseResult<Long> save(@RequestBody CoWrProjectSaveReqVo reqVo) {
        return coWrProjectService.save(reqVo);
    }

    /**
     * 提交审批
     *
     * @param reqVo 项目方案ID
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-项目方案提交审批")
    @PostMapping("project/submit")
    @SysLog(value = "工作报告中心-项目方案提交审批", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> submit(@RequestBody CoWrProjectIdReqVo reqVo) {
        return coWrProjectService.submit(reqVo);
    }

    /**
     * 撤回审批
     *
     * @param reqVo 项目方案ID
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-项目方案撤回审批")
    @PostMapping("project/withdraw")
    @SysLog(value = "工作报告中心-项目方案撤回审批", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> withdraw(@RequestBody CoWrProjectIdReqVo reqVo) {
        return coWrProjectService.withdraw(reqVo);
    }

    /**
     * 删除项目方案
     *
     * @param reqVo 项目方案ID集合
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-删除项目方案")
    @PostMapping("project/delete")
    @SysLog(value = "工作报告中心-删除项目方案", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody CoWrProjectIdReqVo reqVo) {
        return coWrProjectService.delete(reqVo);
    }

    /**
     * 复制项目方案
     *
     * @param reqVo 源项目方案ID
     * @return 新项目方案ID
     */
    @ApiOperation("工作报告中心-复制项目方案")
    @PostMapping("project/copy")
    @SysLog(value = "工作报告中心-复制项目方案", logType = LogEnumType.INSERT)
    public BaseResult<Long> copy(@RequestBody CoWrProjectIdReqVo reqVo) {
        return coWrProjectService.copy(reqVo);
    }

    /**
     * 项目方案详情
     *
     * @param projectId 项目方案ID
     * @return 详情
     */
    @ApiOperation("工作报告中心-项目方案详情")
    @GetMapping("project/detail")
    public BaseResult<CoWrProjectDetailRespVo> detail(@RequestParam("projectId") Long projectId) {
        return coWrProjectService.detail(projectId);
    }

    /**
     * 项目方案规则与模板匹配
     *
     * @return 匹配结果
     */
    @ApiOperation("工作报告中心-项目方案规则模板匹配")
    @PostMapping("project/match")
    public BaseResult<CoWrProjectMatchRespVo> match() {
        return coWrProjectService.match();
    }

    /**
     * 项目方案已部署审批流程列表（规则绑定下拉）
     *
     * @return 流程下拉项
     */
    @ApiOperation("工作报告中心-项目方案审批流程列表")
    @GetMapping("project/flowList")
    public BaseResult<List<CoWrFlowOptionRespVo>> flowList() {
        return coWrProjectService.flowList();
    }

    /**
     * 更新实施状态
     *
     * @param reqVo 更新参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-更新项目实施方案状态")
    @PostMapping("project/implStatus/update")
    @SysLog(value = "工作报告中心-更新项目实施方案状态", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> updateImplStatus(@RequestBody CoWrProjectImplStatusReqVo reqVo) {
        return coWrProjectService.updateImplStatus(reqVo);
    }

    /**
     * 审批进度
     *
     * @param projectId 项目方案ID
     * @return 审批记录（倒序）
     */
    @ApiOperation("工作报告中心-项目方案审批进度")
    @GetMapping("project/approvalProgress")
    public BaseResult<List<PcsAppRecordResp>> approvalProgress(@RequestParam("projectId") Long projectId) {
        return coWrProjectService.approvalProgress(projectId);
    }

    /**
     * 项目方案动态/评论列表
     *
     * @param projectId 项目方案ID
     * @return 动态列表
     */
    @ApiOperation("工作报告中心-项目方案动态列表")
    @GetMapping("project/activity/list")
    public BaseResult<List<CoWrProjectActivityRespVo>> activityList(@RequestParam("projectId") Long projectId) {
        return coWrProjectActivityService.timeline(projectId);
    }

    /**
     * 新增项目方案评论
     *
     * @param reqVo 评论参数
     * @return 动态ID
     */
    @ApiOperation("工作报告中心-项目方案评论")
    @PostMapping("project/comment")
    @SysLog(value = "工作报告中心-项目方案评论", logType = LogEnumType.INSERT)
    public BaseResult<Long> comment(@RequestBody CoWrProjectCommentReqVo reqVo) {
        return coWrProjectActivityService.comment(reqVo);
    }

    /**
     * 删除项目方案评论
     *
     * @param activityId 动态ID
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-删除项目方案评论")
    @PostMapping("project/comment/delete")
    @SysLog(value = "工作报告中心-删除项目方案评论", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteComment(@RequestParam("activityId") Long activityId) {
        return coWrProjectActivityService.deleteComment(activityId);
    }

    /**
     * 项目方案关联项附件列表
     *
     * @param projectId 项目方案ID
     * @return 附件列表
     */
    @ApiOperation("工作报告中心-项目方案附件列表")
    @GetMapping("project/attachment/list")
    public BaseResult<List<SysFile>> attachmentList(@RequestParam("projectId") Long projectId) {
        return coWrProjectActivityService.attachments(projectId);
    }

    /**
     * 新增项目方案附件
     *
     * @param reqVo 附件参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-新增项目方案附件")
    @PostMapping("project/attachment/add")
    @SysLog(value = "工作报告中心-新增项目方案附件", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> addAttachment(@RequestBody CoWrProjectAttachmentReqVo reqVo) {
        return coWrProjectActivityService.addAttachment(reqVo);
    }

    /**
     * 删除项目方案附件
     *
     * @param reqVo 附件参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-删除项目方案附件")
    @PostMapping("project/attachment/delete")
    @SysLog(value = "工作报告中心-删除项目方案附件", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteAttachment(@RequestBody CoWrProjectAttachmentReqVo reqVo) {
        return coWrProjectActivityService.deleteAttachment(reqVo);
    }
}
