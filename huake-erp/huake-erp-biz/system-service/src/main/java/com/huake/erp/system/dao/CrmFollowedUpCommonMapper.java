package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmCustomerBaseTimeVo;
import com.huake.erp.model.system.vo.req.CrmChargeUserUpdateVo;
import com.huake.erp.model.system.vo.req.CrmScheduleHandlerVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 客户统一处理类
 *
 * @author heyangyang
 * @since 2023-08-02
 */
@Mapper
public interface CrmFollowedUpCommonMapper {
    /**
     * 更新客户的联系时间
     *
     * @param customerBase 要更新的数据
     * @param customerIds  客户id集合
     * @param contactTime  更新时间
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateContactTime(@Param("customerBase") CrmCustomerBase customerBase,
                           @Param("customerIds") List<Long> customerIds, @Param("contactTime") Date contactTime);

    /**
     * 获取客户信息
     *
     * @param customerIds 客户id集合
     * @return 客户信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerBase> getCustomerBaseByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 获取新客户需要进入待跟进的客户信息
     *
     * @param customerIds 客户id集合
     * @param userIds     用户id
     * @return 符合条件的客户
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmChargeUser> listNewCustomer(@Param("customerIds") List<Long> customerIds,
                                        @Param("userIds") List<Long> userIds);

    /**
     * 更新客户基础信息
     *
     * @param customerBase 客户基础信息
     * @return 返回更新的条数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateByPrimaryKeySelective(@Param("record") CrmCustomerBase customerBase,
                                    @Param("customerIds") List<Long> ids);


    /**
     * 根据客户id设置客户对应的时间 联系时间 / 订单时间
     *
     * @param crmCustomerBaseTimeVo 需要修改的参数信息
     * @param customerIds           客户id集合
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateTime(@Param("record") CrmCustomerBaseTimeVo crmCustomerBaseTimeVo,
                    @Param("customerIds") List<Long> customerIds);

    /**
     * 更新客户的分管人联系时间
     *
     * @param chargeUser  分管人信息
     * @param customerIds 客户id集合
     * @param userId      用户id
     * @param contactTime 发送时间
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateChargeUserContactTime(@Param("record") CrmChargeUser chargeUser,
                                     @Param("customerIds") List<Long> customerIds,
                                     @Param("userId") Long userId,
                                     @Param("contactTime") Date contactTime);

    /**
     * 查询客户下的负责人
     *
     * @param customerIds 客户id集合
     * @param userIds     用户id集合
     * @return 返回查询到的结果
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmChargeUser> selectChargeUserByCustomerIdAndUserId(@Param("customerIds") List<Long> customerIds,
                                                              @Param("userIds") List<Long> userIds);

    /**
     * 更新客户的分管人信息
     *
     * @param chargeUser 分管人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateChargeUserInfo(@Param("record") CrmChargeUser chargeUser);

    /**
     * 查询私海客户id集合
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 返回查询到的结果
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> findPrivateCustomerIds(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 查询私海客户用户id集合
     *
     * @param customerIds 客户id集合
     * @return 返回查询到的结果
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> findPrivateCustomerUserIds(@Param("customerIds") List<Long> customerIds);


    /**
     * 根据id获取指导建议进入的待跟进 以及 收到邮件进入到待跟进的客户
     *
     * @param chargeUserIds 业务id集合
     * @return 返回查询到的结果
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmChargeUser> selectSpecialChargeUserByIds(@Param("chargeUserIds") List<Long> chargeUserIds);

    /**
     * 根据id更新待跟进数据
     *
     * @param chargeUser 待跟进信息
     * @param dbIds      逐渐id
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateFollowUpdCustomer(@Param("record") CrmChargeUser chargeUser, @Param("dbIds") List<Long> dbIds);

    /**
     * 更新默认组织机构的客户联系时间以及下单时间
     *
     * @param orgId 组织id
     */
    void updateChargeUserInfoDate(@Param("orgId") Long orgId);

    /**
     * 将客户从待跟进移出去
     *
     * @param updateVo 更改数据的条件
     * @return 返回更新的条数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateChargeUserFollowedUp(@Param("updateVo") CrmChargeUserUpdateVo updateVo);

    List<CrmChargeUser> getCustomerByChargeUserOrgId(@Param("orgId") Long orgId);

    /**
     * 获取日程待跟进数据
     *
     * @param crmScheduleHandler 查询日程待跟进数据
     * @return 日程待跟进数据
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmChargeUser> selectFollowUpScheduleData(@Param("crmScheduleHandler") CrmScheduleHandlerVo crmScheduleHandler);

    /**
     * 批量更新待跟进数据为false
     *
     * @param chargeUserIdList 待跟进id集合
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateFollowUpFalseByIdList(@Param("chargeUserIdList") List<Long> chargeUserIdList);
}
