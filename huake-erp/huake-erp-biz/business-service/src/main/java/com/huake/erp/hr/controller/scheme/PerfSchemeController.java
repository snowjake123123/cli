package com.huake.erp.hr.controller.scheme;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.vo.req.plan.CoPlanManagePageReqVo;
import com.huake.erp.co.vo.req.task.CoTaskManagePageReqVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManagePageRespVo;
import com.huake.erp.co.vo.resp.task.CoTaskManagePageRespVo;
import com.huake.erp.hr.entity.PerfIndicatorCategory;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.hr.service.scheme.PerfSchemeService;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeDownListReqVo;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeEvaluateTimeReqVo;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeReqVo;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeUpsertVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeCategoryVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeEvaluateTimeRespVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeExamCandidatePageVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeItemRespVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemePageVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.vo.resp.SysDeptFindUserAndPostVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 绩效方案接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Api(tags = "绩效方案接口")
@RestController
@RequestMapping(ApiUrlConstant.HR + "scheme")
public class PerfSchemeController {

    @Resource
    private PerfSchemeService schemeService;

    /**
     * 分页查询
     *
     * @param reqVo 查询参数实体类
     * @return 分页列表数据
     */
    @ApiOperation("分页查询")
    @PostMapping("/page")
    public BaseResult<Page<PerfSchemePageVo>> findList(@RequestBody PerfSchemeReqVo reqVo) {
        return schemeService.findList(reqVo);
    }

    @PostMapping(value = "getDeptFindUser")
    @ApiOperation(value = "获取部门下的岗位信息和人员信息")
    public BaseResult<SysDeptFindUserAndPostVo> getDeptFindUser() {
        return schemeService.getDeptFindUser();
    }

    /**
     * 列表分类
     *
     * @return 列表分类
     */
    @ApiOperation("列表分类")
    @PostMapping("/category")
    public BaseResult<PerfSchemeCategoryVo> categoryByDept() {
        return schemeService.categoryByDept();
    }

    /**
     * 根据考核周期获取方案评估日期。
     */
    @ApiOperation("获取绩效方案评估日期")
    @PostMapping("/evaluate/time")
    public BaseResult<PerfSchemeEvaluateTimeRespVo> getEvaluateTime(@Validated @RequestBody PerfSchemeEvaluateTimeReqVo reqVo) {
        return BaseResult.ofSuccess(schemeService.getEvaluateTime(reqVo));
    }

    /**
     * 新增
     *
     * @param upsertVo 方案信息
     * @return 是否成功
     */
    @ApiOperation("新增")
    @PostMapping("/save")
    @SysLog(value = "新增绩效方案", logType = LogEnumType.INSERT)
    public BaseResult<Long> save(@RequestBody PerfSchemeUpsertVo upsertVo) {
        PerfSchemeBase base = schemeService.add(upsertVo, false);
        return BaseResult.ofSuccess(base.getId());
    }

    /**
     * 批量删除
     *
     * @param ids 方案id集合
     * @return 是否成功
     */
    @ApiOperation("批量删除")
    @PostMapping("/delete")
    @SysLog(value = "批量删除方案", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return schemeService.delete(ids);
    }

    /**
     * 删除校验
     *
     * @param ids 方案id集合
     * @return 是否成功
     */
    @ApiOperation("删除校验")
    @PostMapping("/check/delete")
    public BaseResult<Boolean> checkDel(@RequestBody List<Long> ids) {
        return schemeService.checkDel(ids);
    }

    /**
     * 修改
     *
     * @param upsertVo 方案信息
     * @return 是否成功
     */
    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改绩效方案", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@PathVariable("id") Long id, @RequestBody PerfSchemeUpsertVo upsertVo) {
        Long schemeId = schemeService.edit(id, upsertVo, false);
        return BaseResult.ofSuccess(schemeId);
    }

    /**
     * 详情
     *
     * @param id 方案id
     * @return 方案详情
     */
    @ApiOperation("详情")
    @PostMapping("/get/{id}")
    public BaseResult<PerfSchemeRespVo> getById(@PathVariable("id") Long id) {
        return schemeService.findById(id);
    }

    /**
     * 审核
     *
     * @param upsertVo 方案信息
     * @return 是否成功
     */
    @ApiOperation("审核")
    @PostMapping("/approval/{id}")
    @SysLog(value = "审核绩效方案", logType = LogEnumType.UPSERT)
    public BaseResult<Long> approval(@PathVariable("id") Long id, @Validated @RequestBody PerfSchemeUpsertVo upsertVo) {
        return schemeService.approval(id, upsertVo);
    }

    /**
     * 取消审核
     *
     * @param id 方案id
     * @return 是否成功
     */
    @ApiOperation("取消审核")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelApproval(@PathVariable("id") Long id) {
        return schemeService.cancelApproval(id);
    }

    /**
     * 提交
     *
     * @param upsertVo 方案信息
     * @return 是否成功
     */
    @ApiOperation("提交")
    @PostMapping("/submit/{id}")
    @SysLog(value = "提交绩效方案", logType = LogEnumType.UPSERT)
    public BaseResult<Long> submit(@PathVariable("id") Long id, @Validated @RequestBody PerfSchemeUpsertVo upsertVo) {
        return schemeService.submit(id, upsertVo);
    }

    /**
     * 分页查看被考核人
     *
     * @param reqVo 查询参数实体类
     * @return 分页列表数据
     */
    @ApiOperation("分页查看被考核人")
    @PostMapping("/view/{id}")
    public BaseResult<Page<PerfSchemeExamCandidatePageVo>> viewExamCandidate(@PathVariable("id") Long id,
                                                                             @RequestBody PerfSchemeReqVo reqVo) {
        return schemeService.viewExamCandidate(id, reqVo);
    }

    /**
     * 考核项目下拉数据
     *
     * @param reqVo 分页参数
     * @return 考核项目下拉数据
     */
    @ApiOperation("考核项目下拉数据")
    @PostMapping("/pull/down/item")
    public BaseResult<Page<PerfSchemeItemRespVo>> itemDownList(@RequestBody PerfSchemeDownListReqVo reqVo) {
        return schemeService.itemDownList(reqVo);
    }

    /**
     * 作废
     *
     * @return 是否成功
     */
    @ApiOperation("作废")
    @PostMapping("/invalid/{id}")
    @SysLog(value = "作废绩效方案", logType = LogEnumType.UPSERT)
    public BaseResult<Long> invalid(@PathVariable("id") Long id) {
        return schemeService.invalid(id);
    }

    /**
     * 作废校验
     *
     * @return 是否成功
     */
    @ApiOperation("作废校验")
    @PostMapping("/check/invalid/{id}")
    public BaseResult<Boolean> checkInvalid(@PathVariable("id") Long id) {
        return schemeService.checkInvalid(id);
    }

    /**
     * 下拉-指标
     *
     * @param reqVo 参数
     * @return 下拉-指标
     */
    @ApiOperation("下拉-指标")
    @PostMapping("/pull/down/kpi")
    public BaseResult<Page<PerfSchemeItemRespVo>> kpiDownList(@RequestBody PerfSchemeDownListReqVo reqVo) {
        return schemeService.kpiDownList(reqVo);
    }

    /**
     * 下拉-指标
     *
     * @param reqVo 参数
     * @return 下拉-指标
     */
    @ApiOperation("下拉-任务")
    @PostMapping("/pull/down/task")
    public BaseResult<Page<CoTaskManagePageRespVo>> taskDownList(@RequestBody CoTaskManagePageReqVo reqVo) {
        return schemeService.taskDownList(reqVo);
    }

    /**
     * 下拉-指标
     *
     * @param reqVo 参数
     * @return 下拉-指标
     */
    @ApiOperation("下拉-计划")
    @PostMapping("/pull/down/plan")
    public BaseResult<Page<CoPlanManagePageRespVo>> planDownList(@RequestBody CoPlanManagePageReqVo reqVo) {
        return schemeService.planDownList(reqVo);
    }

    /**
     * 漏斗-岗位数据
     *
     * @param reqVo 方案id
     * @return 分页列表数据
     */
    @ApiOperation("漏斗-指标分类")
    @PostMapping("/funnel/category")
    public BaseResult<List<PerfIndicatorCategory>> categoryFunnel(@RequestBody PerfSchemeDownListReqVo reqVo) {
        return schemeService.categoryFunnel(reqVo);
    }

    @ApiOperation("处理旧数据")
    @PostMapping("/process/historical")
    public BaseResult<Object> processHistoricalData() {
        return schemeService.processHistoricalDataTwo();
    }

    @ApiOperation("方案设置校验")
    @PostMapping("/setting/verify")
    public BaseResult<Object> schemeSettingVerify(@RequestBody PerfSchemeUpsertVo upsertVo) {
        return schemeService.schemeSettingVerify(upsertVo);
    }

    @ApiOperation("未下发方案手动下发")
    @PostMapping("/manual/issue")
    @SysLog(value = "未下发方案手动下发", logType = LogEnumType.UPSERT)
    public BaseResult<Object> manualIssue() {
        return schemeService.manualIssue();
    }

}
