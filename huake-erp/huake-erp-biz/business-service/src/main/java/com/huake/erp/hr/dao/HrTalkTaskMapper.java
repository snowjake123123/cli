package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrTalkTask;
import com.huake.erp.hr.vo.req.HrTalkFunnelReqVo;
import com.huake.erp.hr.vo.req.HrTalkTaskPageReqVo;
import com.huake.erp.hr.vo.resp.HrTalkTaskPageRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;

import java.util.Date;
import java.util.List;

/**
 * 面谈任务主表 Mapper（GGXM-2771 重构：移除看板，新增实际时间写入与物理删除级联）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Mapper
public interface HrTalkTaskMapper extends BaseMapper<HrTalkTask> {

    /**
     * 分页查询面谈任务（身份与数据权限可见性 + 状态升序计划时间倒序；全量例外权限时跳过可见性条件）
     *
     * @param page  分页参数
     * @param reqVo 查询条件（含 Service 组装的权限集合）
     * @return 任务分页数据
     */
    Page<HrTalkTaskPageRespVo> page(Page<HrTalkTaskPageRespVo> page, @Param("reqVo") HrTalkTaskPageReqVo reqVo);

    /**
     * 漏斗-面谈状态（distinct）
     *
     * @param reqVo 查询条件（含可见性集合）
     * @return 状态候选列表
     */
    List<DownListVo> funnelStatus(@Param("reqVo") HrTalkFunnelReqVo reqVo);

    /**
     * 漏斗-面谈场景（distinct）
     *
     * @param reqVo 查询条件（含可见性集合）
     * @return 场景候选列表
     */
    List<DownListVo> funnelScene(@Param("reqVo") HrTalkFunnelReqVo reqVo);

    /**
     * 漏斗-所属部门（动态分页，名称取当前维度表，改名实时生效）
     *
     * @param page  分页参数
     * @param reqVo 查询条件（仅普通查询上下文，漏斗筛选字段由Service剥离）
     * @return 部门候选分页（空桶id=-99，文案由Service按i18n转换）
     */
    Page<DownListVo> funnelDept(Page<DownListVo> page, @Param("reqVo") HrTalkTaskPageReqVo reqVo);

    /**
     * 漏斗-主谈人（动态分页，名称取当前维度表，改名实时生效）
     *
     * @param page  分页参数
     * @param reqVo 查询条件（仅普通查询上下文，漏斗筛选字段由Service剥离）
     * @return 主谈人候选分页（空桶id=-99，文案由Service按i18n转换）
     */
    Page<DownListVo> funnelInterviewer(Page<DownListVo> page, @Param("reqVo") HrTalkTaskPageReqVo reqVo);

    /**
     * 漏斗-被面谈人（动态分页，名称取当前员工档案维度表，改名实时生效）
     *
     * @param page  分页参数
     * @param reqVo 查询条件（仅普通查询上下文，漏斗筛选字段由Service剥离）
     * @return 被面谈人候选分页（空桶id=-99，文案由Service按i18n转换）
     */
    Page<DownListVo> funnelInterviewee(Page<DownListVo> page, @Param("reqVo") HrTalkTaskPageReqVo reqVo);

    /**
     * 漏斗-创建人（动态分页，名称取当前维度表sys_user，改名实时生效；create_by=-1为规则自动生成，
     * 展示名由Service按i18n系统创建文案转换）
     *
     * @param page  分页参数
     * @param reqVo 查询条件（仅普通查询上下文，漏斗筛选字段由Service剥离）
     * @return 创建人候选分页
     */
    Page<DownListVo> funnelCreator(Page<DownListVo> page, @Param("reqVo") HrTalkTaskPageReqVo reqVo);

    /**
     * 左侧状态计数（可见性口径下全量/各状态数量，id=0 为全部）
     *
     * @param reqVo 查询条件（含可见性集合）
     * @return 数量列表
     */
    List<DownListVo> leftCount(@Param("reqVo") HrTalkFunnelReqVo reqVo);

    /**
     * 判断当前用户是否可查看指定任务（详情越权校验，SQL 等价于列表可见条件）
     *
     * @param reqVo 可见性集合
     * @param id    任务id
     * @return 可见返回 1，否则 0
     */
    Integer countVisible(@Param("reqVo") HrTalkFunnelReqVo reqVo, @Param("id") Long id);

    /**
     * 跑批去重预载：查指定员工×场景的未完成任务（携带实际主谈人用于判重）（仅 待面谈/进行中/待确认，R-11 新口径）判定要素
     *
     * <p>跑批无登录上下文，忽略租户拦截，租户条件由 SQL 显式传入。
     *
     * @param tenantId    租户id
     * @param employeeIds 员工档案id集合
     * @param scenes      场景集合
     * @return 判定要素列表（trigger_rule_id 判人工/自动）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrTalkTask> loadDedupCandidates(@Param("tenantId") Long tenantId,
                                         @Param("employeeIds") List<Long> employeeIds, @Param("scenes") List<Integer> scenes);

    /**
     * 更新任务状态（带前置状态条件的 CAS 更新，防并发流转；实际起止时间随流转写入）
     *
     * @param id              任务id
     * @param fromStatus      前置状态（不匹配则影响 0 行）
     * @param toStatus        目标状态
     * @param actualStartTime 实际开始时间（开始面谈时传，其余传 null 不更新）
     * @param actualEndTime   实际结束时间（完成面谈/主谈人签字时传，其余传 null 不更新）
     * @return 影响行数
     */
    Integer casUpdateStatus(@Param("id") Long id, @Param("fromStatus") Integer fromStatus,
                            @Param("toStatus") Integer toStatus,
                            @Param("actualStartTime") Date actualStartTime, @Param("actualEndTime") Date actualEndTime);

    /**
     * 物理删除任务主表（GGXM-2771 重构 B3：绕开 @TableLogic 的级联清理入口之一）
     *
     * @param ids 任务id集合
     * @return 影响行数
     */
    Integer physicalDeleteTasks(@Param("ids") List<Long> ids);

    /**
     * 物理删除旁听人子表
     *
     * @param talkIds 任务id集合
     * @return 影响行数
     */
    Integer physicalDeleteAttendees(@Param("talkIds") List<Long> talkIds);

    /**
     * 物理删除关联对象子表
     *
     * @param talkIds 任务id集合
     * @return 影响行数
     */
    Integer physicalDeleteRelations(@Param("talkIds") List<Long> talkIds);

    /**
     * 物理删除签字确认记录
     *
     * @param talkIds 任务id集合
     * @return 影响行数
     */
    Integer physicalDeleteSignRecords(@Param("talkIds") List<Long> talkIds);

    /**
     * 物理删除自动生成记录（按任务关联）
     *
     * @param taskIds 任务id集合
     * @return 影响行数
     */
    Integer physicalDeleteGenerateRecords(@Param("taskIds") List<Long> taskIds);

    /**
     * 物理删除动态评论
     *
     * @param talkIds 任务id集合
     * @return 影响行数
     */
    Integer physicalDeleteComments(@Param("talkIds") List<Long> talkIds);

    /**
     * 查询达到留存期限的任务（create_time 早于截止时间，全状态，留存清理 Job 用）
     *
     * @param tenantId    租户id
     * @param deadline    截止时间（create_time &lt; deadline 即到期）
     * @param maxRowCount 单批上限（分批删除）
     * @return 到期任务id集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> listRetentionExpiredIds(@Param("tenantId") Long tenantId,
                                       @Param("deadline") Date deadline, @Param("maxRowCount") Integer maxRowCount);

    /**
     * 查询存在未删除任务的租户集合（留存清理 Job 按租户分组用）
     *
     * @param maxRowCount 单批上限
     * @return 租户id集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> listTalkTenantIds(@Param("maxRowCount") Integer maxRowCount);
}
