package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoPlanComment;
import com.huake.erp.co.entity.CoPlanKeyResults;
import com.huake.erp.co.service.CoPlanKeyResultsService;
import com.huake.erp.co.service.CoPlanManageService;
import com.huake.erp.co.vo.req.CoRelationReqVo;
import com.huake.erp.co.vo.req.plan.CoPlanCommentVo;
import com.huake.erp.co.vo.req.plan.CoPlanDeleteVo;
import com.huake.erp.co.vo.req.plan.CoPlanManageEditVo;
import com.huake.erp.co.vo.req.plan.CoPlanManageListReqVo;
import com.huake.erp.co.vo.req.plan.CoPlanManagePageReqVo;
import com.huake.erp.co.vo.resp.plan.CoPlanCountRespVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManageDetailRespVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManageFunnelRespVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManagePageRespVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManageVo;
import com.huake.erp.co.vo.resp.plan.CoPlanRelatedCountRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 计划管理表 服务类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "plan/manage")
@Api(tags = "计划管理")
public class CoPlanManageController {

    @Resource
    private CoPlanManageService coPlanManageService;
    @Resource
    private CoPlanKeyResultsService coPlanKeyResultsService;

    /**
     * 查询未关联(会议或任务)的计划信息
     */
    @ApiOperation("查询未关联计划信息(提供给会议或任务)")
    @PostMapping("/unrelated/plan")
    public BaseResult<Page<CoPlanManagePageRespVo>> noRelatedPlan(@RequestBody CoRelationReqVo reqVo) {
        return coPlanManageService.unrelatedPlan(reqVo);
    }

    /**
     * 查询已关联计划信息（提供给会议或任务）
     * id 协同办公外部模块id
     * 关联计信息
     */
    @ApiOperation("查询已关联计划信息(提供给会议或任务)")
    @PostMapping("/related/plan")
    public BaseResult<List<CoPlanManagePageRespVo>> relatedPlan(@RequestBody CoRelationReqVo reqVo) {
        return coPlanManageService.relatedPlan(reqVo);
    }

    /**
     * 计划管理-获取计划分类数量信息
     *
     * @return 获取计划分类数量信息
     */
    @ApiOperation("计划管理-获取计划分类数量信息")
    @PostMapping("count")
    public BaseResult<CoPlanCountRespVo> planCount(@RequestBody CoPlanManagePageReqVo pageReqVo, HttpServletRequest request) {
        return coPlanManageService.planCount(pageReqVo, request);
    }

    /**
     * 计划管理-获取计划关联项数量
     *
     * @return 获取计划分类数量信息
     */
    @ApiOperation("计划管理-获取计划关联项数量")
    @GetMapping("related/count/{planId}")
    public BaseResult<CoPlanRelatedCountRespVo> planRelatedCount(@PathVariable("planId") Long planId) {
        return coPlanManageService.planRelatedCount(planId);
    }

    /**
     * 计划管理-获取计划列表信息
     *
     * @param pageReqVo 请求参数
     * @return 获取计划列表信息
     */
    @ApiOperation("计划管理-获取计划列表信息")
    @PostMapping("page")
    public BaseResult<Page<CoPlanManagePageRespVo>> page(@RequestBody CoPlanManagePageReqVo pageReqVo) {
        return coPlanManageService.page(pageReqVo);
    }

    /**
     * 计划管理-新增计划
     *
     * @param coPlanManageEditVo 计划新增VO
     * @return 是否有错
     */
    @ApiOperation("计划管理-新增计划")
    @PostMapping("/insert")
    @SysLog(value = "计划管理-新增计划", logType = LogEnumType.INSERT)
    public BaseResult<CoPlanManageEditVo> insert(@Validated({InsertGroup.class}) @RequestBody CoPlanManageEditVo coPlanManageEditVo) {
        return coPlanManageService.insert(coPlanManageEditVo);
    }

    /**
     * 计划管理-获取计划详情信息
     *
     * @param planId 计划id
     * @return 计划管理信息
     */
    @ApiOperation("计划管理-获取计划详情信息")
    @GetMapping("/detail/{planId}")
    public BaseResult<CoPlanManageDetailRespVo> detail(@PathVariable("planId") Long planId) {
        return coPlanManageService.detail(planId);
    }

    /**
     * 计划管理-校验是否有计划详情查看权限
     *
     * @param planId 计划id
     * @return 计划管理信息
     */
    @ApiOperation("计划管理-校验是否有计划详情查看权限")
    @GetMapping("access/check/{planId}")
    public BaseResult<Boolean> checkPlanAccess(@PathVariable("planId") Long planId) {
        return BaseResult.ofSuccess(coPlanManageService.checkPlanAccess(planId));
    }

    /**
     * 计划管理-编辑计划信息
     *
     * @param coPlanManageEditVo 计划详情信息
     * @return 是否编辑成功
     */
    @ApiOperation("计划管理-编辑计划信息")
    @PostMapping("/edit")
    @SysLog(value = "计划管理-编辑计划信息", logType = LogEnumType.UPDATE)
    public BaseResult<CoPlanManageEditVo> edit(@RequestBody @Validated({UpdateGroup.class}) CoPlanManageEditVo coPlanManageEditVo) {
        return coPlanManageService.edit(coPlanManageEditVo);
    }

    /**
     * 计划管理-批量删除
     *
     * @param deleteVo 计划删除vo
     * @return 是否正确
     */
    @ApiOperation("计划管理-批量删除计划信息")
    @PostMapping("/delete")
    @SysLog(value = "计划管理-批量删除计划信息", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody CoPlanDeleteVo deleteVo) {
        return coPlanManageService.delete(deleteVo);
    }

    /**
     * 计划管理-查询可关联的父计划
     *
     * @param req 可关联列表查询
     * @return 可关联的父计划列表
     */
    @ApiOperation("计划管理-查询可关联的父计划")
    @PostMapping("/parent/plan")
    public BaseResult<Page<CoPlanManagePageRespVo>> parentPlan(@RequestBody CoPlanManagePageReqVo req) {
        return coPlanManageService.parentPlanPage(req);
    }


    /**
     * 计划管理-查询可关联的子计划
     *
     * @param req 可关联列表查询
     * @return 可关联的子计划列表
     */
    @ApiOperation("计划管理-查询可关联的子计划")
    @PostMapping("/sub/plan")
    public BaseResult<Page<CoPlanManagePageRespVo>> subPlan(@RequestBody CoPlanManagePageReqVo req) {
        return coPlanManageService.subPlanPage(req);
    }

    /**
     * 计划管理-查询计划动态评论信息
     * planId 计划id
     * 计划动态评论信息
     */
    @ApiOperation("计划管理-查询计划动态评论信息")
    @GetMapping("/comment/{planId}")
    public BaseResult<List<CoPlanComment>> getCommentByPlanId(@PathVariable("planId") Long planId) {
        return coPlanManageService.getCommentByPlanId(planId);
    }

    /**
     * 计划管理-计划动态评论信息新增
     * commentVo 评论新增对象
     * 动态评论信息新增
     */
    @ApiOperation("计划管理-计划动态评论信息新增")
    @PostMapping("/comment/add")
    public BaseResult<Long> cooperatePlan(@RequestBody CoPlanCommentVo commentVo) {
        return coPlanManageService.commentInsert(commentVo);
    }


    /**
     * 计划管理-动态评论删除接口
     *
     * @param id 动态评论id
     * @return 计划管理-动态评论删除接口
     */
    @ApiOperation("计划管理-动态评论删除接口")
    @GetMapping("/comment/delete/{id}")
    @SysLog(value = "计划管理-动态评论删除接口", logType = LogEnumType.DEL)
    public BaseResult<Object> commentDelete(@PathVariable("id") Long id) {
        return coPlanManageService.commentDelete(id);
    }

    /**
     * 计划管理-绑定父计划信息
     * planId 计划id
     */
    @ApiOperation("计划管理-关联父计划信息")
    @GetMapping("/parent_plan/bind/{planId}/{parentId}")
    public BaseResult<Object> parentPlanBind(@PathVariable("planId") Long planId, @PathVariable("parentId") Long parentId) {
        return coPlanManageService.parentPlanBind(planId, parentId);
    }

    /**
     * 计划管理-解除绑定子计划信息
     * planId 计划id subplanId 解除绑定子计划id
     */
    @ApiOperation("计划管理-移除父计划信息")
    @GetMapping("/parent_plan/unbind/{planId}/{parentId}")
    public BaseResult<Object> parentPlanUnBind(@PathVariable("planId") Long planId, @PathVariable("parentId") Long parentId) {
        return coPlanManageService.parentPlanUnBind(planId, parentId);
    }

    /**
     * 计划管理-查询计划子计划信息
     *
     * @param reqVo 查询条件
     * @return {@link BaseResult }<{@link List }<{@link CoPlanManageVo }>>
     */
    @ApiOperation("计划管理-查询计划一级子计划信息")
    @PostMapping("/sub_plan")
    public BaseResult<List<CoPlanManagePageRespVo>> getSubPlanByPlanId(@RequestBody CoPlanManageListReqVo reqVo) {
        return coPlanManageService.getSubPlanByPlanId(reqVo);
    }

    /**
     * 计划管理-查询计划子计划信息-负责人漏斗
     *
     * @param reqVo 查询条件
     * @return {@link BaseResult }<{@link List }<{@link CoPlanManageVo }>>
     */
    @ApiOperation("计划管理-查询计划一级子计划信息-负责人漏斗")
    @PostMapping("/sub_plan/funnel")
    public BaseResult<List<DownListVo>> getSubPlanMainFunnel(@RequestBody CoPlanManageListReqVo reqVo) {
        return coPlanManageService.getSubPlanMainFunnel(reqVo);
    }

    /**
     * 计划管理-查询计划所有子计划数量
     *
     * @param planId 计划id
     * @return {@link BaseResult }<{@link List }<{@link CoPlanManageVo }>>
     */
    @ApiOperation("计划管理-查询计划所有子计划数量")
    @PostMapping("/sub_plan/count/{planId}")
    public BaseResult<Long> selectAllSubPlanCount(@PathVariable("planId") Long planId) {
        return coPlanManageService.selectAllSubPlanCount(planId);
    }

    /**
     * 计划管理-绑定子计划信息
     * planId 计划id
     */
    @ApiOperation("计划管理-绑定子计划信息")
    @GetMapping("/sub_plan/bind/{planId}/{subPlanId}")
    public BaseResult<Object> subPlanBind(@PathVariable("planId") Long planId, @PathVariable("subPlanId") Long subPlanId) {
        return coPlanManageService.subPlanBind(planId, subPlanId);
    }

    /**
     * 计划管理-解除绑定子计划信息
     * planId 计划id subPlanId 解除绑定子计划id
     */
    @ApiOperation("计划管理-解除绑定子计划信息")
    @GetMapping("/sub_plan/unbind/{planId}/{subPlanId}")
    public BaseResult<Object> subPlanUnBind(@PathVariable("planId") Long planId, @PathVariable("subPlanId") Long subPlanId) {
        return coPlanManageService.subPlanUnBind(planId, subPlanId);
    }

    @ApiOperation("计划管理-计划状态变更")
    @PostMapping("/state/{planId}/{state}")
    public BaseResult<Object> state(@PathVariable("planId") Long planId, @PathVariable("state") Integer state) {
        return coPlanManageService.state(planId, state);
    }

    /**
     * 计划管理-查询计划关键结果信息
     * planId 计划id
     * 计划关键结果信息
     */
    @ApiOperation("计划管理-查询计划关键结果信息")
    @GetMapping("/key_result/{planId}")
    public BaseResult<List<CoPlanKeyResults>> getKeyResultByPlanId(@PathVariable("planId") Long planId) {
        return BaseResult.ofSuccess(coPlanKeyResultsService.getKeyResultByPlanId(planId));
    }

    /**
     * 获取漏斗数据
     *
     * @param pageReqVo 请求参数
     * @return 漏斗数据
     */
    @ApiOperation("获取漏斗数据")
    @PostMapping("/all/funnel")
    public BaseResult<CoPlanManageFunnelRespVo> funnel(@RequestBody CoPlanManagePageReqVo pageReqVo) {
        return coPlanManageService.funnel(pageReqVo);
    }
}
