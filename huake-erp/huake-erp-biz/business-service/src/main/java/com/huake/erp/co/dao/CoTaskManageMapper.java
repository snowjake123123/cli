package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoTaskManage;
import com.huake.erp.co.entity.CoTaskParticipant;
import com.huake.erp.co.vo.req.task.CoTaskManageListReqVo;
import com.huake.erp.co.vo.req.task.CoTaskManagePageReqVo;
import com.huake.erp.co.vo.req.work.CoWorkHourReqVo;
import com.huake.erp.co.vo.resp.task.CoTaskManagePageRespVo;
import com.huake.erp.co.vo.resp.work.CoWorkHourPageRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 任务管理表 Mapper 接口
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Mapper
public interface CoTaskManageMapper extends BaseMapper<CoTaskManage> {

    @InterceptorIgnore(tenantLine = "true")
    CoTaskManage getTaskById(@Param("taskId") Long taskId);

    /**
     * 任务列表查询
     *
     * @param page      分页参数
     * @param pageReqVo 分页请求参数
     * @return Page<CoTaskManagePageRespVo> 分页结果
     */
    @AccessControl()
    Page<CoTaskManagePageRespVo> page(Page<CoTaskManagePageRespVo> page,
                                      @Param("reqVo") CoTaskManagePageReqVo pageReqVo);

    /**
     * 任务列表查询
     *
     * @param page      分页参数
     * @param pageReqVo 分页请求参数
     * @return Page<CoTaskManagePageRespVo> 分页结果
     */
    @AccessControl()
    Page<CoTaskManagePageRespVo> unrelatedPage(Page<CoTaskManagePageRespVo> page,
                                               @Param("reqVo") CoTaskManagePageReqVo pageReqVo);

    /**
     * 任务列表查询
     *
     * @param pageReqVo 分页请求参数
     * @return Page<CoTaskManagePageRespVo> 分页结果
     */
    List<CoTaskManagePageRespVo> relatedList(@Param("reqVo") CoTaskManagePageReqVo pageReqVo);

    List<DownListVo> relatedTaskMainFunnel(@Param("reqVo") CoTaskManagePageReqVo pageReqVo);

    /**
     * 更新子任务数量
     *
     * @param taskId 任务id
     * @param count  数量
     */
    void updateSubTaskCount(@Param("taskId") Long taskId, @Param("count") int count);

    /**
     * 自减子任务数量
     *
     * @param taskId 任务id
     */
    void decrSubOneTaskCount(@Param("taskId") Long taskId);

    /**
     * 自增子任务数量
     *
     * @param taskId 任务id
     */
    void incrSubOneTaskCount(@Param("taskId") Long taskId);

    int saveBatchSql(@Param("tasks") List<CoTaskManage> tasks);

    void removeTaskDatas(@Param("taskIds") List<Long> taskIds);

    /**
     * 分页查询任务维度的工时统计
     *
     * @param req 查询条件
     * @return 统计结果
     */
    List<CoWorkHourPageRespVo> workHourTaskStatistics(@Param("reqVo") CoWorkHourReqVo req);

    /**
     * 反向查找任务的层级数
     *
     * @param taskId 任务id
     * @param orgId  组织id
     * @return int
     */
    Long selectAllSubTaskCount(@Param("taskId") Long taskId, @Param("orgId") Long orgId);

    /**
     * 查询出全部任务（权限向下穿透）
     *
     * @param pageReqVo 请求条件
     * @return {@link List }<{@link CoTaskManage }>
     */
    @AccessControl()
    Long countAllPermission(@Param("reqVo") CoTaskManagePageReqVo pageReqVo);

    @AccessControl()
    Page<CoTaskManagePageRespVo> subTaskPage(@Param("reqVo") CoTaskManagePageReqVo req, Page<CoTaskManagePageRespVo> page);

    List<CoTaskManagePageRespVo> selectFirstSubTask(@Param("reqVo") CoTaskManageListReqVo reqVo);

    Long selectFirstSubTaskCount(@Param("taskId") Long taskId);

    List<Long> existSubTaskByParentTaskId(@Param("taskIds") List<Long> taskIds, @Param("orgId") Long orgId);

    Page<CoTaskManagePageRespVo> parentTaskPage(@Param("reqVo") CoTaskManagePageReqVo req, Page<CoTaskManagePageRespVo> page);

    Long checkParentTask(@Param("taskId") Long taskId, @Param("parentId") Long parentId, @Param("orgId") Long orgId);

    Long checkSubTask(@Param("taskId") Long taskId, @Param("subId") Long subId, @Param("orgId") Long orgId);

    List<CoTaskManage> getTaskAndSubByTaskIds(@Param("taskIds") List<Long> taskIds, @Param("orgId") Long orgId);

    void deleteAllSubTasks(@Param("taskIds") List<Long> taskIds, @Param("orgId") Long orgId);

    void deleteAllSubTaskParticipant(@Param("taskIds") List<Long> taskIds, @Param("orgId") Long orgId);

    List<CoTaskParticipant> getSubTaskMains(@Param("taskId") Long taskId, @Param("orgId") Long orgId);

    @AccessControl()
    List<String> tagFunnel(@Param("reqVo") CoTaskManagePageReqVo pageReqVo);

    @AccessControl()
    List<CoTaskParticipant> taskParticipantFunnel(@Param("reqVo") CoTaskManagePageReqVo pageReqVo);

    @AccessControl()
    Integer noPartPerson(@Param("reqVo") CoTaskManagePageReqVo pageReqVo);

    int updateSubTaskParentIds(@Param("taskIds") List<Long> taskIds, @Param("orgId") Long orgId);

    boolean isPanoramaPermission(@Param("reqVo") CoTaskManagePageReqVo pageReqVo);
}
