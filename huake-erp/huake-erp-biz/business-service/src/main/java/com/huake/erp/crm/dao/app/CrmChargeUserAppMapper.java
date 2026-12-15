package com.huake.erp.crm.dao.app;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.vo.req.CrmChargeUserSelVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 移动端 客户mapper
 *
 * @author heyangyang
 * @since 2024-01-23
 */

@Mapper
public interface CrmChargeUserAppMapper extends BaseMapper<CrmChargeUser> {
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
     * 更新分管人信息
     *
     * @param chargeUser 分管人条件信息
     * @param ids        分管人主键id
     * @return 返回更新的数量
     */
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
     * 删除历史分管人信息
     *
     * @param updatePickDateIds 历史分管人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    void deleteByIds(@Param("ids") List<Long> updatePickDateIds);

    /**
     * 释放客户
     *
     * @param customerIds 释放客户id集合
     * @param freeReason  释放原因
     */
    @InterceptorIgnore(tenantLine = "true")
    void releaseCustomer(@Param("customerIds") List<Long> customerIds, @Param("freeReason") String freeReason);

    /**
     * 根据客户id查询已经释放的分管人
     *
     * @param customerId 客户id
     * @return 返回分管人列表
     */
    List<CrmChargeUser> selectReleasedByCustomerId(@Param("customerId") Long customerId);
}
