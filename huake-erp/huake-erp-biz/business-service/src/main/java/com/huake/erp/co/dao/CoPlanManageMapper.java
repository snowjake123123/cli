package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoPlanManage;
import com.huake.erp.co.entity.CoPlanParticipants;
import com.huake.erp.co.vo.req.plan.CoCooperatePlanPageReqVo;
import com.huake.erp.co.vo.req.plan.CoPlanManageListReqVo;
import com.huake.erp.co.vo.req.plan.CoPlanManagePageReqVo;
import com.huake.erp.co.vo.req.work.CoWorkHourManagerReqVo;
import com.huake.erp.co.vo.req.work.CoWorkHourReqVo;
import com.huake.erp.co.vo.req.work.CoWorkItemReqVo;
import com.huake.erp.co.vo.resp.plan.CoPlanManagePageRespVo;
import com.huake.erp.co.vo.resp.work.CoWorkHourManagerPageRespVo;
import com.huake.erp.co.vo.resp.work.CoWorkHourPageRespVo;
import com.huake.erp.co.vo.resp.work.CoWorkItemPageRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 计划管理表 Mapper 接口
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Mapper
public interface CoPlanManageMapper extends BaseMapper<CoPlanManage> {

    /**
     * 未关联计划列表查询
     *
     * @param page      分页参数
     * @param pageReqVo 分页请求参数
     * @return Page<CoPlanManagePageRespVo> 分页结果
     */
    @AccessControl()
    Page<CoPlanManagePageRespVo> unrelatedPage(Page<CoPlanManagePageRespVo> page,
                                               @Param("reqVo") CoPlanManagePageReqVo pageReqVo);

    List<CoPlanManagePageRespVo> relatedList(@Param("reqVo") CoPlanManagePageReqVo pageReqVo);

    /**
     * 查询出全部任务（权限向下穿透）
     *
     * @param pageReqVo 请求条件
     * @return {@link List }<{@link CoPlanManage }>
     */
    @AccessControl()
    Long countAllPermission(@Param("reqVo") CoPlanManagePageReqVo pageReqVo);

    /**
     * 分页获取计划管理数据
     *
     * @param page      分页数据
     * @param pageReqVo 请求数据
     * @return 计划管理数据
     */
    @AccessControl()
    Page<CoPlanManagePageRespVo> page(@Param("page") Page<CoPlanManagePageRespVo> page,
                                      @Param("reqVo") CoPlanManagePageReqVo pageReqVo);

    /**
     * 外部模块分页获取计划管理数据
     *
     * @param page
     * @param req
     * @return
     */
    Page<CoPlanManagePageRespVo> cooperatePlanPage(@Param("page") Page<CoPlanManagePageRespVo> page,
                                                   @Param("planVo") CoCooperatePlanPageReqVo req);

    @AccessControl()
    Page<CoPlanManagePageRespVo> subPlanPage(@Param("reqVo") CoPlanManagePageReqVo req, Page<CoPlanManagePageRespVo> page);

    List<CoPlanManagePageRespVo> selectFirstSubPlan(@Param("reqVo") CoPlanManageListReqVo reqVo);

    List<DownListVo> selectFirstSubPlanMainFunnel(@Param("reqVo") CoPlanManageListReqVo reqVo);

    Long selectFirstSubPlanCount(@Param("planId") Long planId);

    List<Long> existSubPlanByParentPlanId(@Param("planIds") List<Long> planIds, @Param("orgId") Long orgId);

    @AccessControl()
    Page<CoPlanManagePageRespVo> parentPlanPage(@Param("reqVo") CoPlanManagePageReqVo req, Page<CoPlanManagePageRespVo> page);

    Long checkParentPlan(@Param("planId") Long planId, @Param("parentId") Long parentId, @Param("orgId") Long orgId);

    Long checkSubPlan(@Param("planId") Long planId, @Param("subId") Long subId, @Param("orgId") Long orgId);

    List<CoPlanManage> getPlanAndSubByPlanIds(@Param("planIds") List<Long> planIds, @Param("orgId") Long orgId);

    void deleteAllSubPlans(@Param("planIds") List<Long> planIds, @Param("orgId") Long orgId);

    void deleteAllSubPlanParticipant(@Param("planIds") List<Long> planIds, @Param("orgId") Long orgId);

    List<CoPlanParticipants> getSubPlanMains(@Param("planId") Long planId, @Param("orgId") Long orgId);

    /**
     * 反向查找任务的层级数
     *
     * @param planId 任务id
     * @param orgId  组织id
     * @return int
     */
    Long selectAllSubPlanCount(@Param("planId") Long planId, @Param("orgId") Long orgId);

    @AccessControl()
    List<CoPlanParticipants> planParticipantFunnel(@Param("reqVo") CoPlanManagePageReqVo reqVo);

    @AccessControl()
    List<DownListVo> planCreateByFunnel(@Param("reqVo") CoPlanManagePageReqVo reqVo);

    int updateSubPlanParentIds(@Param("planIds") List<Long> planIds, @Param("orgId") Long orgId);

    void removePlanDatas(@Param("planIds") List<Long> planIds);

    /**
     * 分页查询计划维度的工时统计
     *
     * @param req 查询条件
     * @return 统计结果
     */
    List<CoWorkHourPageRespVo> workHourPlanStatistics(@Param("req") CoWorkHourReqVo req);

    /**
     * 分页查询负责人维度的工时统计
     *
     * @param req 查询条件
     * @return 统计结果
     */
    Page<CoWorkHourManagerPageRespVo> pageWorkHour(@Param("page") Page<CoWorkHourManagerPageRespVo> page,
                                                   @Param("req") CoWorkHourManagerReqVo req);

    /**
     * 分页查询id下的所有计划和任务
     *
     * @param page 分页条件
     * @param req  查询条件
     * @return 统计结果
     */
    Page<CoWorkItemPageRespVo> coWorkItem(@Param("page") Page<CoWorkItemPageRespVo> page,
                                          @Param("req") CoWorkItemReqVo req);

    /**
     * 校验是否有计划的查看权限
     *
     * @param pageReqVo 查询条件
     * @return
     */
    @AccessControl()
    boolean checkPlanAccess(@Param("reqVo") CoPlanManagePageReqVo pageReqVo);

    /**
     * 校验是否有计划的查看权限
     *
     * @param pageReqVo 查询条件
     * @return 是否有权限
     */
    boolean isPanoramaPermission(@Param("reqVo") CoPlanManagePageReqVo pageReqVo);
}
