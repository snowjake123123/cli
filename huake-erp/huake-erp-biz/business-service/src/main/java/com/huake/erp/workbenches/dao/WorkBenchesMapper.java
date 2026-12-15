package com.huake.erp.workbenches.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.workbenches.vo.MyToDoVo;
import com.huake.erp.workbenches.vo.MyToDoVo2;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author xiaokang
 * @since 2023-06-27
 */
@Mapper
public interface WorkBenchesMapper extends BaseMapper<MyToDoVo> {

    MyToDoVo2.MySaleVo getMyCrms(@Param("userId") Long userId,
                                 @Param("orgId") Long orgId,
                                 @Param("tenantId") Long tenantId,
                                 @Param("todoPermissionList") String todoPermissionList);

    MyToDoVo2.MyPendingVo getMyPendingVos(@Param("userId") Long userId,
                                          @Param("userIdList") String pendingUserIds,
                                          @Param("orgId") Long orgId,
                                          @Param("tenantId") Long tenantId,
                                          @Param("todoPermissionList") String todoPermissionList,
                                          @Param("bizPermissionList") String bizPermissionList);

    MyToDoVo2.MySaleVo getMySaleVos(@Param("userId") Long userId,
                                    @Param("userIdList") String pendingUserIds,
                                    @Param("orgId") Long orgId,
                                    @Param("tenantId") Long tenantId,
                                    @Param("todoPermissionList") String todoPermissionList,
                                    @Param("bizPermissionList") String bizPermissionList,
                                    @Param("crmPermissionList") String crmPermissionList,
                                    @Param("isTeam") Integer isTeam);

    MyToDoVo2.MySupplyVo getMySupplyVos(@Param("userId") Long userId,
                                        @Param("userIdList") String pendingUserIds,
                                        @Param("orgId") Long orgId,
                                        @Param("tenantId") Long tenantId,
                                        @Param("todoPermissionList") String todoPermissionList,
                                        @Param("bizPermissionList") String bizPermissionList);

    MyToDoVo2.MyQualityVo getMyQualityVos(@Param("userId") Long userId,
                                          @Param("userIdList") String pendingUserIds,
                                          @Param("orgId") Long orgId,
                                          @Param("tenantId") Long tenantId);

    MyToDoVo2.MyLogisticsVo getMyLogisticsVos(@Param("userId") Long userId,
                                              @Param("userIdList") String pendingUserIds,
                                              @Param("orgId") Long orgId,
                                              @Param("tenantId") Long tenantId,
                                              @Param("todoPermissionList") String todoPermissionList,
                                              @Param("wmsPermissionList") String wmsPermissionList);

    MyToDoVo2.MyStorageVo getMyStorageVos(@Param("userId") Long userId,
                                          @Param("userIdList") String pendingUserIds,
                                          @Param("orgId") Long orgId,
                                          @Param("tenantId") Long tenantId,
                                          @Param("todoPermissionList") String todoPermissionList,
                                          @Param("wmsPermissionList") String wmsPermissionList);

    MyToDoVo2.MyFinanceVo getMyFinanceVos(@Param("userId") Long userId,
                                          @Param("userIdList") String pendingUserIds,
                                          @Param("orgId") Long orgId,
                                          @Param("tenantId") Long tenantId,
                                          @Param("todoPermissionList") String todoPermissionList,
                                          @Param("fmsPermissionList") String fmsPermissionList);

    /**
     * 人力资源 - 带评分绩效
     *
     * @param orgId                     组织id
     * @param scopePermissionUserIdList 权限用户id集合
     * @return 待办数量
     */
    Integer getEvaluationNum(@Param("orgId") Long orgId, @Param("scopePermissionUserIdList") List<Long> scopePermissionUserIdList);

    /**
     * 人力资源 - 带评分绩效
     *
     * @param orgId                     组织id
     * @param scopePermissionUserIdList 权限用户id集合
     * @return 待办数量
     */
    Integer getEvaluationTeamNum(@Param("orgId") Long orgId, @Param("scopePermissionUserIdList") List<Long> scopePermissionUserIdList);

    Integer getPendingReviewNum(@Param("orgId") Long orgId, @Param("scopePermissionUserIdList") List<Long> scopePermissionUserIdList);

    Integer getPendingReviewTeamNum(@Param("orgId") Long orgId, @Param("scopePermissionUserIdList") List<Long> scopePermissionUserIdList);

    Integer getWaitEntryNum(@Param("userId") Long userId,
                            @Param("userIdList") Set<Long> pendingUserIds,
                            @Param("orgId") Long orgId);

    Integer getWaitOutboundNum(@Param("userId") Long userId,
                               @Param("userIdList") Set<Long> pendingUserIds,
                               @Param("orgId") Long orgId);

    Integer getPackingNum(@Param("userId") Long userId,
                          @Param("userIdList") Set<Long> pendingUserIds,
                          @Param("orgId") Long orgId);

    Integer getPurchaseNum(@Param("userId") Long userId,
                           @Param("userIdList") Set<Long> pendingUserIds,
                           @Param("orgId") Long orgId);

    Integer getProductionNum(@Param("userId") Long userId,
                             @Param("userIdList") Set<Long> pendingUserIds,
                             @Param("orgId") Long orgId);

    Integer getSupplyNum(@Param("userId") Long userId,
                         @Param("userIdList") Set<Long> pendingUserIds,
                         @Param("orgId") Long orgId);

    Integer getInQualityNum(@Param("userId") Long userId,
                            @Param("userIdList") Set<Long> pendingUserIds,
                            @Param("orgId") Long orgId);

    Integer getOutQualityNum(@Param("userId") Long userId,
                             @Param("userIdList") Set<Long> pendingUserIds,
                             @Param("orgId") Long orgId);

    Integer getTaskNum(@Param("userId") Long userId,
                       @Param("userIdList") Set<Long> pendingUserIds,
                       @Param("orgId") Long orgId);

    Integer getConferenceNum(@Param("userId") Long userId,
                             @Param("userIdList") Set<Long> pendingUserIds,
                             @Param("orgId") Long orgId);

    Integer getPlanNum(@Param("userId") Long userId,
                       @Param("userIdList") Set<Long> pendingUserIds,
                       @Param("orgId") Long orgId);

    /**
     * 待跟进询价单
     *
     * @param userId 用户id集合
     * @param orgId  组织id
     * @return 待跟进询价单数量
     */
    Integer getFollowInquiryNum(@Param("userId") Long userId, @Param("orgId") Long orgId);

    /**
     * 待跟进询价单
     *
     * @param orgId   组织id
     * @param paramVo 权限参数
     * @return 待跟进询价单数量
     */
    @AccessControl
    Integer getAllFollowInquiryNum(@Param("orgId") Long orgId, @Param("paramVo") PermissionParamVo paramVo);

    /**
     * 待处理售后单
     *
     * @param userIds 用户id集合
     * @param orgId   组织id
     * @return 待处理售后单数量
     */
    Integer getAfterSalesNum(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId);

    /**
     * 待处理审批
     *
     * @param userId 用户id
     * @return 待处理审批数量
     */
    Integer getApprovalNum(@Param("userId") Long userId);

    /**
     * 待面试招聘
     *
     * @param orgId   组织id
     * @param userIds 用户id集合
     * @return 待面试招聘数量
     */
    Integer getInterviewNum(@Param("orgId") Long orgId, @Param("userIds") List<Long> userIds);

    /**
     * 团队待面试招聘
     *
     * @param orgId   组织id
     * @param userIds 用户id集合
     * @return 待面试招聘数量
     */
    Integer getInterviewTeamNum(@Param("orgId") Long orgId, @Param("userIds") List<Long> userIds);


    Integer getCollectionNum(@Param("userId") Long userId,
                             @Param("userIdList") Set<Long> pendingUserIds,
                             @Param("orgId") Long orgId);

    Integer getOutputInvoiceNum(@Param("userId") Long userId,
                                @Param("userIdList") Set<Long> pendingUserIds,
                                @Param("orgId") Long orgId);

    Integer getPaymentNum(@Param("userId") Long userId,
                          @Param("userIdList") Set<Long> pendingUserIds,
                          @Param("orgId") Long orgId);

    Integer getInputInvoiceNum(@Param("userId") Long userId,
                               @Param("userIdList") Set<Long> pendingUserIds,
                               @Param("orgId") Long orgId);

    Integer getFollowCustomerNum(@Param("userId") Long userId,
                                 @Param("userIdList") Set<Long> pendingUserIds,
                                 @Param("orgId") Long orgId);

    Integer getInquiryCustomerNum(@Param("userId") Long userId,
                                  @Param("userIdList") Set<Long> pendingUserIds,
                                  @Param("orgId") Long orgId);

    /**
     * 待询价订单
     *
     * @param userId         用户id
     * @param pendingUserIds 用户id集合
     * @param orgId          组织id
     * @return 待询价客户数量
     */
    Integer getInqSaleInquiryNum(@Param("userId") Long userId,
                                 @Param("userIdList") Set<Long> pendingUserIds,
                                 @Param("orgId") Long orgId);

    Integer getQuoteCustomerNum(@Param("userId") Long userId,
                                @Param("userIdList") Set<Long> pendingUserIds,
                                @Param("orgId") Long orgId);

    Integer getInvoiceNum(@Param("userId") Long userId, @Param("userIdList") Set<Long> userIds, @Param("orgId") Long orgId);

    Integer getSettlementNum(@Param("userId") Long userId, @Param("userIdList") Set<Long> userIds, @Param("orgId") Long orgId);

    Integer getPrepareNum(@Param("userId") Long userId, @Param("userIdList") Set<Long> userIds, @Param("orgId") Long orgId);

    /**
     * 待报价订单
     *
     * @param userId  用户id
     * @param userIds 用户id集合
     * @param orgId   组织id
     * @return 待报价订单数量
     */
    Integer getPurInquiryNum(@Param("type") Integer type,
                             @Param("userId") Long userId,
                             @Param("userIdList") Set<Long> userIds,
                             @Param("orgId") Long orgId);

}
