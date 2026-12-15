package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmFollowupAction;
import com.huake.erp.crm.entity.CrmFollowupItem;
import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 成功跟进事实、期限周期和兼容投影的批量持久化。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Mapper
public interface CrmFollowupLedgerMapper {

    /**
     * 按固定顺序锁定当前分管关系，使同一关系的新增、删除和来源重算串行生效。
     *
     * @param customerIds 客户范围
     * @param userIds 人员范围；空表示客户的全部当前分管人
     * @param orgId 组织
     * @param tenantId 租户
     * @param ownerKeys 精确客户与人员组合；空集合表示不额外限制
     * @return 当前有效关系及计时依据
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmChargeUser> lockAssignments(@Param("customerIds") List<Long> customerIds,
                                      @Param("userIds") List<Long> userIds,
                                      @Param("orgId") Long orgId, @Param("tenantId") Long tenantId,
                                      @Param("ownerKeys") Set<String> ownerKeys);

    /**
     * 锁定组织行，串行化订单预警快照、恢复和提前天数保存。
     *
     * @param orgId 组织
     * @param tenantId 租户
     * @return 已锁定的组织主键
     */
    @InterceptorIgnore(tenantLine = "true")
    Long lockWarningOrganization(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 绑定当前周期与解除或切换它的订单，保存提交前实际生效的预警。
     *
     * @param order 解除或切换周期的订单
     * @param advanceDays 提交时有效的提前天数
     * @param contact 是否保存未跟进周期
     * @param currentTime 本次判断预警状态的时间
     * @return 更新的周期数
     */
    int captureOrderWarnings(@Param("order") CrmFollowupAction order, @Param("advanceDays") Integer advanceDays,
                             @Param("contact") boolean contact, @Param("currentTime") Date currentTime);

    /**
     * 锁定当前分管代次正在计时或预警的期限。
     *
     * @param orgId 组织
     * @param tenantId 租户
     * @param customerId 撤回影响的客户，组织改参时为空
     * @param chargeUserId 仅重算原提交人的未下单周期时指定
     * @param paramKey 仅重算指定期限参数时指定
     * @return 已锁定的周期及其归属
     */
    List<CrmFollowupItem> lockActiveDeadlineItems(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId,
                                                  @Param("customerId") Long customerId, @Param("chargeUserId") Long chargeUserId,
                                                  @Param("paramKey") String paramKey);

    /**
     * 根据保留的起点和当前配置刷新期限和预警。
     *
     * @param ids 已锁定的周期主键
     * @param days 按参数键索引的期限配置
     * @param advanceDays 当前提前天数
     * @param currentTime ERP 时间
     * @param advanceOnly 是否只改提前天数
     * @return 更新的周期数
     */
    int updateActiveDeadlines(@Param("ids") List<Long> ids, @Param("days") Map<String, Integer> days,
                              @Param("advanceDays") Integer advanceDays, @Param("currentTime") Date currentTime,
                              @Param("advanceOnly") boolean advanceOnly);

    /**
     * 只失效指定提交动作，避免覆盖同一订单另一版本。
     *
     * @param order 原提交动作
     * @return 失效的动作数
     */
    int invalidateOrderAction(@Param("order") CrmFollowupAction order);

    /**
     * 幂等登记成功事实；重复通知不能刷新首次成功时间或复活失效动作。
     *
     * @param records 已确认归属的成功动作
     * @return 新增数量
     */
    int insertActions(@Param("records") List<CrmFollowupAction> records);

    /**
     * 读取本批技术主键实际写入的动作，用于区分混合批次中的重复动作。
     *
     * @param ids 尝试写入的技术主键
     * @return 成功写入的主键
     */
    Set<Long> selectInsertedActionIds(@Param("ids") List<Long> ids);

    /**
     * 第一次登记前保留可证明的存量个人联系时点，不用当前时间代替历史事实。
     */
    int captureContactBaselines(@Param("records") List<CrmFollowupAction> records);

    /**
     * 找出以被删联系记录为依据的个人联系基线。
     *
     * @param sourceIds 被删除的联系记录
     * @param orgId 当前组织
     * @return 待失效的基线主键
     */
    List<Long> selectContactBaselineIds(@Param("sourceIds") List<Long> sourceIds, @Param("orgId") Long orgId);

    /**
     * 按主键失效已匹配的联系基线。
     *
     * @param ids 基线主键
     * @return 失效数量
     */
    int invalidateContactBaselines(@Param("ids") List<Long> ids);

    /**
     * 全局最近联系恰好来自被删记录时，按仍有效的联系和成功事实回算。
     *
     * @param sourceIds 已删除的联系记录主键
     * @param customerIds 原记录对应的客户
     * @param orgId 组织
     * @param tenantId 租户
     * @return 回算客户数量
     */
    int restoreCustomerContact(@Param("sourceIds") List<Long> sourceIds, @Param("customerIds") List<Long> customerIds,
                               @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 读取线索联系首次成功时冻结的归属，不依赖线索当前的客户关联。
     *
     * @param sourceIds 原线索联系记录主键
     * @param orgId 当前组织
     * @return 尚有效的原跟进动作
     */
    List<CrmFollowupAction> selectClueContactActions(@Param("sourceIds") List<Long> sourceIds, @Param("orgId") Long orgId);

    /**
     * 线索依据失效后按剩余有效事实回算客户全局联系时间，保留并发的新跟进。
     *
     * @param sourceIds 已删除的线索联系记录主键
     * @param customerIds 原动作对应的客户
     * @param orgId 当前组织
     * @param tenantId 租户
     * @return 回算客户数量
     */
    int restoreClueCustomerContact(@Param("sourceIds") List<Long> sourceIds, @Param("customerIds") List<Long> customerIds,
                                   @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 按原来源使动作失效，保留用于恢复原期限和删除回算的事实。
     *
     * @param actionType 动作类型
     * @param sourceType 来源类型
     * @param sourceIds 来源主键
     * @param orgId 组织
     * @param tenantId 租户
     * @return 失效数量
     */
    int invalidateActions(@Param("actionType") Integer actionType, @Param("sourceType") Integer sourceType,
                          @Param("sourceIds") List<Long> sourceIds,
                          @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 删除时补录剩余联系记录的可证明成功事实，不回放历史提醒。
     *
     * @param ids 已锁定的分管关系
     * @return 新增数量
     */
    int importContactFacts(@Param("ids") List<Long> ids);

    /**
     * 从仍有效动作恢复人员联系、下单时点，不使用删除当天作为保护起点。
     *
     * @param ids 已锁定的分管关系
     * @param reasonType 指定期限类别，空表示两个时钟
     * @param orgId 组织
     * @param tenantId 租户
     * @return 更新数量
     */
    int restoreClocks(@Param("ids") List<Long> ids, @Param("reasonType") Integer reasonType,
                      @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 按成功时点和动作能力重新推导每项来信、建议的处理状态。
     *
     * @param ids 已锁定的分管关系
     * @param mailOnly 是否仅处理来信
     * @return 更新数量
     */
    int recomputeRecordItems(@Param("ids") List<Long> ids, @Param("mailOnly") boolean mailOnly);

    /**
     * 归档本次重算范围内的上轮期限，保留其起点、参数及原截止时间。
     *
     * @param ids 已锁定的分管关系
     * @param reasonType 指定期限类别，空表示全部
     * @return 归档数量
     */
    int archiveDeadlineItems(@Param("ids") List<Long> ids, @Param("reasonType") Integer reasonType);

    /**
     * 取得仍由旧标记承载的期限，局部重算时只取另一类。
     *
     * @param ids 已锁定的分管关系
     * @param reasonType 本次重算的期限类别，空表示全部
     * @return 旧标记下的原截止时间和起点
     */
    List<CrmChargeUser> selectLegacyDeadlines(@Param("ids") List<Long> ids, @Param("reasonType") Integer reasonType);

    /**
     * 读取当前分管关系在成交状态切换后仍须保留的原期限快照。
     *
     * @param ids 已锁定的分管关系
     * @param reasonType 本次重算的期限类别，空表示全部
     * @param currentTime 本批次 ERP 当前时间
     * @return 仍需沿用的原期限
     */
    List<CrmFollowupItem> selectRetainedDeadlines(@Param("ids") List<Long> ids, @Param("reasonType") Integer reasonType,
                                                  @Param("currentTime") Date currentTime);

    /**
     * 查询已有下单事实、需要保留原截止快照的订单周期。
     *
     * @param ids 已锁定的分管关系
     * @return 需要冻结的周期编码
     */
    List<String> selectFrozenOrderCycleCodes(@Param("ids") List<Long> ids);

    /**
     * 保存当前各条独立期限规则及其周期快照。
     *
     * @param records 本次规则计算结果
     * @param frozenCodes 需要保留原截止快照的周期编码
     * @param currentTime 本批次 ERP 当前时间，冻结周期按此时间判断原预警是否已到
     * @return 写入数量
     */
    int upsertDeadlineItems(@Param("records") List<CrmFollowupItem> records,
                            @Param("frozenCodes") List<String> frozenCodes,
                            @Param("currentTime") Date currentTime);

    /**
     * 例外人员不参与期限提醒和强开，记录类原因仍独立保留。
     *
     * @param ids 当前关系
     * @param reasonType 指定期限类别，空表示全部
     * @return 更新数量
     */
    int suppressExceptionDeadlines(@Param("ids") List<Long> ids, @Param("reasonType") Integer reasonType);

    /**
     * 查询原来信已经确定的客户身份，供转发沿用。
     *
     * @param mailId 原来源
     * @param dispenseType 来源类型
     * @param orgId 组织
     * @return 客户
     */
    List<Long> selectMailCustomers(@Param("mailId") Long mailId, @Param("dispenseType") Integer dispenseType,
                                  @Param("orgId") Long orgId);

    /**
     * 查询邮件失效会影响的当前客户，不丢失已处理来源。
     */
    List<Long> selectMailSourceCustomers(@Param("sources") List<MailFollowedVo> sources, @Param("orgId") Long orgId);

    /**
     * 批量沿用来源已确定的客户，联系人邮箱后续变动不改变原事项归属。
     */
    List<CrmFollowupItem> selectMailSourceRelations(@Param("sources") List<MailFollowedVo> sources,
                                                  @Param("orgId") Long orgId);

    /**
     * 持久化来源失效墓碑，并使已存在的该来源提醒失效，阻止迟到收信重建。
     */
    int invalidateMailSources(@Param("sources") List<MailFollowedVo> sources,
                              @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 将已存在的邮件事项标为来源失效。
     */
    int invalidateMailItems(@Param("sources") List<MailFollowedVo> sources,
                            @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 清理已无窗口内日程的旧日程标记。
     *
     * @param ids 当前分管关系
     * @param startAt 窗口起点
     * @param endAt 窗口结束边界
     * @return 更新数量
     */
    int clearLegacyScheduleFlags(@Param("ids") List<Long> ids, @Param("startAt") Date startAt, @Param("endAt") Date endAt);

    /**
     * 从完整有效事项生成旧客户端标志；强开日期独立于提醒是否显示。
     *
     * @param ids 已锁定的分管关系
     * @return 更新数量
     */
    int updateProjection(@Param("ids") List<Long> ids);

    /**
     * 来信回算后更新待跟进标记与投影版本。
     *
     * @param ids 当前来信事务已确认的分管关系
     * @return 更新数量
     */
    int updateIncomingMailProjection(@Param("ids") List<Long> ids);
}
