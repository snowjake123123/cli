package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttRecordService;
import com.huake.erp.hr.service.attendance.HrAttRecordExportService;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordExportReqVo;
import com.huake.erp.hr.service.attendance.HrAttRecordDetailService;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordAdjustCalculateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordAdjustDetailReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordAdjustReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordApplyRecalculateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordDayReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordMonthReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordAdjustDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordAdjustRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordAdjustmentRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordApplicationGroupRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordDayRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordMonthRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordPageResultRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 行政考勤记录接口。
 *
 * @author lwk
 * @since 2026-08-11
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/record")
@Api(tags = "行政考勤记录接口")
public class HrAttRecordController {

    @Resource
    private HrAttRecordService hrAttRecordService;

    @Resource
    private HrAttRecordDetailService hrAttRecordDetailService;

    @Resource
    private HrAttRecordExportService hrAttRecordExportService;

    /**
     * 导出当前权限内勾选或筛选范围的考勤记录，不触发计算。
     *
     * @param reqVo 导出内容及人员日范围
     * @param response 文件下载响应
     * @throws IOException 文件生成或传输失败
     */
    @PostMapping("/export")
    @ApiOperation("按勾选或全部筛选结果导出考勤记录")
    @SysLog(value = "导出考勤记录", logType = LogEnumType.DOWNLOAD)
    public void export(@Validated @RequestBody HrAttRecordExportReqVo reqVo, HttpServletResponse response) throws IOException {
        hrAttRecordExportService.export(reqVo, response);
    }

    /**
     * 查询当前组织考勤记录及组织级动态段列信息。
     *
     * @param reqVo 分页及筛选条件
     * @return 最大段号和筛选后的分页数据
     */
    @PostMapping("/page")
    @ApiOperation("考勤记录分页")
    public BaseResult<HrAttRecordPageResultRespVo> page(@RequestBody HrAttRecordPageReqVo reqVo) {
        return hrAttRecordService.page(reqVo);
    }

    /**
     * 查询姓名多选候选，返回员工档案ID用于employeeIds筛选。
     *
     * @param reqVo 普通查询上下文及漏斗搜索和置顶
     * @return 姓名候选分页
     */
    @PostMapping("/funnelEmployee")
    @ApiOperation("动态漏斗-姓名")
    public BaseResult<Page<DownListVo>> funnelEmployee(@RequestBody HrAttRecordPageReqVo reqVo) {
        return hrAttRecordService.funnelEmployee(reqVo);
    }

    /**
     * 查询部门多选候选，返回部门ID用于deptIds筛选。
     *
     * @param reqVo 普通查询上下文及漏斗搜索和置顶
     * @return 部门候选分页
     */
    @PostMapping("/funnelDept")
    @ApiOperation("动态漏斗-所属部门")
    public BaseResult<Page<DownListVo>> funnelDept(@RequestBody HrAttRecordPageReqVo reqVo) {
        return hrAttRecordService.funnelDept(reqVo);
    }

    /**
     * 查询员工月历及月度汇总，不加载日申请或审计。
     *
     * @param reqVo 员工及自然月
     * @return 月历和汇总
     */
    @PostMapping("/detail/month")
    @ApiOperation("考勤详情月度概览")
    public BaseResult<HrAttRecordMonthRespVo> month(@Validated @RequestBody HrAttRecordMonthReqVo reqVo) {
        return hrAttRecordDetailService.month(reqVo);
    }

    /**
     * 查询指定业务日实际节点时间线，不按固定槽重组。
     *
     * @param reqVo 员工及业务日期
     * @return 日结果摘要及有效节点
     */
    @PostMapping("/detail/day")
    @ApiOperation("考勤详情指定日节点")
    public BaseResult<HrAttRecordDayRespVo> day(@Validated @RequestBody HrAttRecordDayReqVo reqVo) {
        return hrAttRecordDetailService.day(reqVo);
    }

    /**
     * 独立查询指定日申请，请假按假期类型分组。
     *
     * @param reqVo 员工及业务日期
     * @return 当日类型汇总及跳转申请ID，不包含展开明细
     */
    @PostMapping("/detail/applications")
    @ApiOperation("考勤详情指定日申请")
    public BaseResult<List<HrAttRecordApplicationGroupRespVo>> applications(@Validated @RequestBody HrAttRecordDayReqVo reqVo) {
        return hrAttRecordDetailService.applications(reqVo);
    }

    /**
     * 查询指定考勤业务日全部调整记录，不分页。
     *
     * @param reqVo 员工及被调整业务日期
     * @return 调整记录列表
     */
    @PostMapping("/detail/adjustments")
    @ApiOperation("考勤详情指定日调整记录")
    public BaseResult<List<HrAttRecordAdjustmentRespVo>> adjustments(@Validated @RequestBody HrAttRecordDayReqVo reqVo) {
        return hrAttRecordDetailService.adjustments(reqVo);
    }

    /**
     * 管理员按日结果ID读取考勤调整详情，返回人员日摘要和实际存在的固定槽节点。
     *
     * @param reqVo 日结果ID
     * @return 调整详情
     */
    @PostMapping("/adjust/detail")
    @ApiOperation("管理员读取考勤调整详情")
    public BaseResult<HrAttRecordAdjustDetailRespVo> adjustDetail(
            @Validated @RequestBody HrAttRecordAdjustDetailReqVo reqVo) {
        return hrAttRecordService.adjustDetail(reqVo);
    }

    /**
     * 管理员按调整后的节点时间试算节点结果和日汇总，不写库。
     *
     * @param reqVo 日结果、页面版本、组版本和调整时间
     * @return 试算后的调整详情
     */
    @PostMapping("/adjust/calculate")
    @ApiOperation("管理员按调整后的节点时间试算考勤结果")
    public BaseResult<HrAttRecordAdjustDetailRespVo> calculate(
            @Validated @RequestBody HrAttRecordAdjustCalculateReqVo reqVo) {
        return hrAttRecordService.calculate(reqVo);
    }

    /**
     * 管理员调整指定人员日的节点实际时间，节点结果及日汇总由后端统一重算。
     *
     * @param reqVo 调整内容与原版本
     * @return 保存后的日结果ID与版本
     */
    @PostMapping("/adjust")
    @ApiOperation("管理员调整考勤记录")
    @SysLog(value = "管理员调整考勤记录", logType = LogEnumType.UPDATE)
    public BaseResult<HrAttRecordAdjustRespVo> adjust(@Validated @RequestBody HrAttRecordAdjustReqVo reqVo) {
        return hrAttRecordService.adjust(reqVo);
    }

    /**
     * 测试使用：管理员按已生效或已完成取消的申请补算指定原生日，可能重新投影人工槽。
     *
     * @param reqVo 原生日结果ID、当前版本和已生效或已取消申请ID
     * @return 补算成功
     */
    @PostMapping("/recalculate/application")
    @ApiOperation("测试使用：管理员按已生效或已取消申请补算指定日结果，可能覆盖人工槽")
    @SysLog(value = "申请生效结果指定日补算", logType = LogEnumType.UPDATE)
    public BaseResult<Void> recalculateApplication(@Validated @RequestBody HrAttRecordApplyRecalculateReqVo reqVo) {
        return hrAttRecordService.recalculateApplication(reqVo);
    }
}
