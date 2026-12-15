package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.MapperProxyMetadata;
import com.baomidou.mybatisplus.core.toolkit.MybatisBatchUtils;
import com.baomidou.mybatisplus.core.toolkit.MybatisUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmFollowupItem;
import com.huake.erp.crm.vo.CrmFollowupMailParticipantVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmFollowupReasonRecordsPageReqVo;
import com.huake.erp.crm.vo.resp.CrmFollowupSourceRecordRespVo;
import com.huake.erp.crm.vo.resp.CrmFollowupSummaryRowVo;
import com.huake.erp.model.system.vo.resp.CrmFollowupScheduleSourceVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.executor.BatchResult;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.transaction.SpringManagedTransactionFactory;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 客户商机待跟进原因事项持久化接口。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Mapper
public interface CrmFollowupItemMapper extends BaseMapper<CrmFollowupItem> {

    /**
     * 在来源失效前保留投影刷新范围，包含原本已经处理的事项。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectSourceCustomers(@Param("sourceType") Integer sourceType, @Param("sourceIds") List<Long> sourceIds,
                                     @Param("tenantId") Long tenantId, @Param("orgId") Long orgId);

    /**
     * 幂等批量新增来源原因事项；同一来源在当前分管代次只保留一条。
     *
     * @param records 待保存事项
     * @return 新增行数
     */
    int insertBatchIgnore(@Param("records") List<CrmFollowupItem> records);

    /**
     * 查询客户当前有效的分管人员关系。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param customerId 客户 ID
     * @param userIds 分管人员 ID 集合
     * @return 当前分管关系
     */
    List<CrmChargeUser> selectCurrentAssignments(@Param("tenantId") Long tenantId,
                                                  @Param("orgId") Long orgId,
                                                  @Param("customerId") Long customerId,
                                                  @Param("userIds") List<Long> userIds);

    /**
     * 批量查询邮件涉及客户的当前分管关系，避免按邮件或客户逐条查询。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param customerIds 客户 ID 集合
     * @param userIds 邮件实际接收人员 ID 集合
     * @return 当前有效分管关系
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmChargeUser> selectCurrentMailAssignments(@Param("tenantId") Long tenantId,
                                                      @Param("orgId") Long orgId,
                                                      @Param("customerIds") List<Long> customerIds,
                                                      @Param("userIds") List<Long> userIds);

    /**
     * 批量确认仍有效的来信归属，按各条更新结果排除已释放、回收或换代的关系。
     *
     * @param assignments 按分管关系 ID 排序的候选
     * @return 本事务成功更新的分管关系
     */
    default List<CrmChargeUser> confirmMailAssignments(List<CrmChargeUser> assignments) {
        MapperProxyMetadata proxy = MybatisUtils.getMapperProxy(this);
        SqlSessionFactory factory = MybatisUtils.getSqlSessionFactory(proxy.getSqlSession());
        Environment environment = factory.getConfiguration().getEnvironment();
        // JDBC 批量执行必须使用原业务事务的连接，才能按其提交或回滚。
        if (!TransactionSynchronizationManager.isActualTransactionActive() || environment == null
                || !(environment.getTransactionFactory() instanceof SpringManagedTransactionFactory)
                || !TransactionSynchronizationManager.hasResource(environment.getDataSource())) {
            throw new IllegalStateException("确认来信归属需要当前业务事务");
        }
        List<CrmChargeUser> confirmed = new ArrayList<>(assignments.size());
        for (BatchResult result : MybatisBatchUtils.execute(factory, assignments,
                CrmFollowupItemMapper.class.getName() + ".touchCurrentMailAssignment")) {
            int[] counts = result.getUpdateCounts();
            List<Object> parameters = result.getParameterObjects();
            if (counts.length != parameters.size()) {
                throw new IllegalStateException("来信归属批量更新结果数量不一致");
            }
            for (int index = 0; index < counts.length; index++) {
                if (counts[index] == 1) {
                    confirmed.add((CrmChargeUser) parameters.get(index));
                } else if (counts[index] != 0) {
                    throw new IllegalStateException("无法确认来信归属更新结果");
                }
            }
        }
        return confirmed;
    }

    /**
     * 在写入来信事项前确认分管关系仍属于原代次。
     *
     * @param assignment 从同租户组织查询出的候选分管关系
     * @return 当前关系仍有效时为 1，否则为 0
     */
    @InterceptorIgnore(tenantLine = "true")
    int touchCurrentMailAssignment(CrmChargeUser assignment);

    /**
     * 按客户页数据权限查询新原因与可映射旧标记，由 SQL 显式限定租户。
     *
     * @param record 客户动态分页条件
     * @param customerIds 当前页客户 ID 集合
     * @param orgId 当前登录组织 ID
     * @param tenantId 当前登录租户 ID
     * @return 按客户、人员和原因类别分组的摘要行
     */
    @InterceptorIgnore(tenantLine = "true")
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<CrmFollowupSummaryRowVo> selectSummaryRows(
            @Param("record") CrmCustomerBaseDynamicDataPageSelVo record,
            @Param("customerIds") List<Long> customerIds,
            @Param("orgId") Long orgId,
            @Param("tenantId") Long tenantId);

    /**
     * 仅按本页客户和可见分管关系取当前释放日期。
     *
     * @param record 已准备时间、规则及权限的请求
     * @param customerIds 本页客户 ID
     * @param orgId 当前登录组织 ID
     * @param tenantId 当前登录租户 ID
     * @return 客户释放日期
     */
    @InterceptorIgnore(tenantLine = "true")
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<CrmFollowupSummaryRowVo> selectPageReleaseDates(
            @Param("record") CrmCustomerBaseDynamicDataPageSelVo record,
            @Param("customerIds") List<Long> customerIds,
            @Param("orgId") Long orgId,
            @Param("tenantId") Long tenantId);

    /**
     * 按客户数据权限分页查询有效来源记录。
     *
     * @param page 分页对象
     * @param record 原因记录查询条件
     * @return 当前权限范围内的来源记录
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<CrmFollowupSourceRecordRespVo> selectRecordsPage(
            Page<CrmFollowupSourceRecordRespVo> page,
            @Param("record") CrmFollowupReasonRecordsPageReqVo record,
            @Param("orgId") Long orgId);

    /**
     * 团队按可见客户关联的未完成日程分页，保留实际日程人员，不要求其为客户分管人。
     *
     * @param page 分页对象
     * @param record 原因记录条件及服务端提醒窗口
     * @param orgId 当前组织 ID
     * @return 当前客户的有效日程记录
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<CrmFollowupSourceRecordRespVo> selectTeamScheduleRecordsPage(
            Page<CrmFollowupSourceRecordRespVo> page,
            @Param("record") CrmFollowupReasonRecordsPageReqVo record,
            @Param("orgId") Long orgId);

    /**
     * 批量匹配当前客户联系人与组织邮箱所属人员，不按邮件逐条查询。
     *
     * @param addresses 当前页涉及的标准小写邮箱地址
     * @param customerId 当前客户 ID
     * @param orgId 当前登录组织 ID
     * @return 邮箱对应的可确认姓名
     */
    List<CrmFollowupMailParticipantVo> selectMailParticipants(@Param("addresses") List<String> addresses,
                                                            @Param("customerId") Long customerId,
                                                            @Param("orgId") Long orgId);

    /**
     * 将指定来源的未解除提醒标记为失效。
     *
     * @param sourceType 来源类型
     * @param sourceIds 来源主键集合
     * @param sourceSubIds 来源子键集合
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @return 更新行数
     */
    int invalidateBySource(@Param("sourceType") Integer sourceType,
                           @Param("sourceIds") List<Long> sourceIds,
                           @Param("sourceSubIds") List<Long> sourceSubIds,
                           @Param("tenantId") Long tenantId,
                           @Param("orgId") Long orgId);

    /**
     * 使接收人已移出建议的活跃原因事项失效。
     *
     * @param suggestionId 指导建议 ID
     * @param userIds 当前仍接收建议的人员 ID
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @return 失效事项数量
     */
    int invalidateGuideSuggestionRecipients(@Param("suggestionId") Long suggestionId,
                                            @Param("userIds") List<Long> userIds,
                                            @Param("tenantId") Long tenantId,
                                            @Param("orgId") Long orgId);

    /**
     * 更新仍活跃的建议事项摘要；不重开已处理或已失效事项。
     *
     * @param suggestionId 指导建议 ID
     * @param userIds 当前分管人员 ID
     * @param summary 建议主题摘要
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @return 更新事项数量
     */
    int updateGuideSuggestionSummary(@Param("suggestionId") Long suggestionId,
                                     @Param("userIds") List<Long> userIds,
                                     @Param("summary") String summary,
                                     @Param("tenantId") Long tenantId,
                                     @Param("orgId") Long orgId);

    /**
     * 查询当前客户日程提醒窗口内、尚未完成的执行实例和分管关系。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param startAt 窗口起始时间
     * @param endAt 窗口结束时间，不包含该时点
     * @param customerType 客户单据类型
     * @param scheduleIds 限定日程 ID；空值表示扫描当前组织
     * @return 待写入的日程提醒来源
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmFollowupScheduleSourceVo> selectScheduleSources(@Param("tenantId") Long tenantId,
                                                            @Param("orgId") Long orgId,
                                                            @Param("startAt") Date startAt,
                                                            @Param("endAt") Date endAt,
                                                            @Param("customerType") Integer customerType,
                                                            @Param("scheduleIds") List<Long> scheduleIds);

    /**
     * 批量新增或重新进入窗口的日程原因。
     *
     * @param records 当前提醒窗口内的日程原因
     * @return 插入或更新行数
     */
    int upsertScheduleItems(@Param("records") List<CrmFollowupItem> records);

    /**
     * 退出提醒窗口、已完成或已删除日程对应的活跃原因。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param startAt 窗口起始时间
     * @param endAt 窗口结束时间，不包含该时点
     * @param customerType 客户单据类型
     * @param scheduleIds 限定日程 ID；空值表示扫描当前组织
     * @return 失效事项数量
     */
    @InterceptorIgnore(tenantLine = "true")
    int expireScheduleItems(@Param("tenantId") Long tenantId,
                            @Param("orgId") Long orgId,
                            @Param("startAt") Date startAt,
                            @Param("endAt") Date endAt,
                            @Param("customerType") Integer customerType,
                            @Param("scheduleIds") List<Long> scheduleIds);
}
