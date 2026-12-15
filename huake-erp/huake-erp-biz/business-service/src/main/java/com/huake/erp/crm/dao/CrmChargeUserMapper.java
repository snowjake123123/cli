package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.vo.req.CrmChargeUserSelVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmFollowupSummaryRowVo;
import com.huake.erp.crm.vo.resp.CrmOperationStatisticVo;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.vo.PermissionParamVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 分管人信息
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@Mapper
public interface CrmChargeUserMapper extends BaseMapper<CrmChargeUser> {

    /**
     * 根据用户ID获取客户ID集
     *
     * @param userId
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> listPrivateCustomerIdsByUserIds(@Param("userId") Long userId);

    /**
     * 新增分管人信息
     *
     * @param chargeUser 分管人数据
     * @return 新增的条数
     */
    int insertSelective(CrmChargeUser chargeUser);

    /**
     * 根据主键查询风分管人信息
     *
     * @param key 分管人主键
     * @return 查询的分管人信息
     */
    CrmChargeUser selectByPrimaryKey(Long key);

    /**
     * 更新分管人信息
     *
     * @param chargeUser 分管人条件信息
     * @param ids        分管人主键id
     * @return 返回更新的数量
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateByPrimaryKeySelective(@Param("record") CrmChargeUser chargeUser, @Param("ids") List<Long> ids);

    /**
     * 重新启用已删除的分管关系并开启新代次。
     *
     * @param ids 分管关系 ID 集合
     * @param userId 当前操作人 ID
     * @return 更新行数
     */
    int reactivateAssignments(@Param("ids") List<Long> ids, @Param("userId") Long userId);

    /**
     * 根据条件查询分管人信息
     *
     * @param crmChargeUserSelVo 分管人查询条件
     * @return 查询的分管人信息列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmChargeUserVo> selectByCrmChargeUserDTO(CrmChargeUserSelVo crmChargeUserSelVo);

    /**
     * 根据客户id更新分管人信息
     *
     * @param rec 分管人信息
     * @param ids 客户id集合
     * @return 更新客户分管人的数量
     */
    @InterceptorIgnore(tenantLine = "true")
    Integer updateByCustomerIdSelective(@Param("record") CrmChargeUser rec, @Param("customerIds") List<Long> ids);

    /**
     * 根据客户id查询已经释放的分管人
     *
     * @param customerIds 客户id
     * @return 返回分管人列表
     */
    List<CrmChargeUser> selectReleasedByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 测试重算后清空指定客户已释放关系的时间，使领取等待校验跳过这些关系。
     *
     * @param customerId 客户 ID
     * @param orgId 客户实际组织 ID
     * @return 清除的关系数
     */
    int clearReceiveCooldown(@Param("customerId") Long customerId, @Param("orgId") Long orgId);


    /**
     * 根据客户id修改已经释放的分管人
     *
     * @param customerId 客户id
     * @param userIds    分管人id列表
     * @return 返回分管人列表
     */
    Integer updateReleasedByCustomerId(@Param("customerId") Long customerId, @Param("userIds") List<Long> userIds);

    /**
     * 根据客户id集合查询分管人信息
     *
     * @param crmCustomerIds 客户id集合
     * @return 分管人
     */
    List<CrmChargeUser> selectIgnoreDeleteByCustomerIds(@Param("crmCustomerIds") List<Long> crmCustomerIds);

    /**
     * 异步根据客户获取分管人信息
     *
     * @param customerIds 客户集合
     * @return 客户分管人
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmChargeUser> asyncCrmChargeUserByCustomIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 删除历史分管人信息
     *
     * @param removeIds 历史分管人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    void deleteByIds(@Param("ids") List<Long> removeIds);

    /**
     * 删除历史分管人信息
     *
     * @param customerIds 客户id集合
     */
    @InterceptorIgnore(tenantLine = "true")
    void deleteChargeUserByCustomerIds(@Param("customerIds") List<Long> customerIds, @Param("orgId") Long orgId);

    /**
     * 删除历史分管人信息
     *
     * @param crmChargeUser 分管人信息
     * @param removeIds     删除的联系人id
     */
    @InterceptorIgnore(tenantLine = "true")
    void deleteLogicalChargeUser(@Param("crmChargeUser") CrmChargeUser crmChargeUser,
                                 @Param("ids") List<Long> removeIds);


    /**
     * 根据分管人查询被分管的客户 ids
     *
     * @param userIds 分管人id集合
     * @return 客户 ids
     */
    List<Long> getCustomerIdsByUserIds(@Param("orgId") Long orgId, @Param("userIds") List<Long> userIds);


    /**
     * 查询分管人成交客户数量排行
     *
     * @param orgId         组织ID
     * @param chargeUserIds 分管人id集合
     * @return #{@link CrmOperationStatisticVo}
     */
    List<CrmOperationStatisticVo> getChargeUserDealCustomerRank(@Param("orgId") Long orgId,
                                                                @Param("userIds") List<Long> chargeUserIds);

    /**
     * 按客户 ID 游标分页查找当前到期或进入预警的客户。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectReleaseCandidateCustomerIds(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId,
                                                  @Param("record") PermissionParamVo record,
                                                  @Param("customerIds") List<Long> customerIds,
                                                  @Param("afterCustomerId") long afterCustomerId,
                                                  @Param("warning") boolean warning);

    /**
     * 按客户批量读取当前各分管人最早到期规则，限定原因时用于撤销后的即时检查。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmFollowupSummaryRowVo> selectLiveReleaseOwners(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId,
                                                         @Param("record") PermissionParamVo record,
                                                         @Param("customerIds") List<Long> customerIds,
                                                         @Param("reasonType") Integer reasonType,
                                                         @Param("warning") boolean warning);

    /**
     * 释放客户
     *
     * @param customerIds          释放客户id集合
     * @param freeReason           释放原因
     * @param followedUpReasonI18n 多语言释放原因
     */
    @InterceptorIgnore(tenantLine = "true")
    void releaseCustomer(@Param("customerIds") List<Long> customerIds, @Param("freeReason") String freeReason,
                         @Param("followedUpReasonI18n") I18nParam followedUpReasonI18n);

    int saveChargeUserBatch(@Param("chargeUsers") List<CrmChargeUser> chargeUserList);

    @InterceptorIgnore(tenantLine = "true")
    void updateFollowedUpReasonById(@Param("reasonType") Integer reasonType,
                                    @Param("followedUpReason") String followedUpReason,
                                    @Param("isFollowUp") Boolean isFollowUp,
                                    @Param("ids") List<Long> ids);

    List<CrmChargeUser> getAllUseFulChargeUserByUserIds(@Param("userIds") List<Long> userIds);
}
