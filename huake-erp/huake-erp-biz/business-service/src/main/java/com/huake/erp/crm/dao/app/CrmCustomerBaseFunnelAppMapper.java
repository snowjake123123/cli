package com.huake.erp.crm.dao.app;

import com.huake.erp.crm.vo.req.app.CrmCustomerBaseFunnelRangeReqVo;
import com.huake.erp.crm.vo.req.app.CrmOpenPoolBaseConditionAppReqVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysDept;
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
public interface CrmCustomerBaseFunnelAppMapper {

    /**
     * 查询客户数量
     *
     * @param rangeReqVo 查询参数
     * @return 客户数量
     */
    @DataScope(tableAlias = "chargeUser", tableColumn = "user_id")
    Integer count(@Param("reqVo") CrmCustomerBaseFunnelRangeReqVo rangeReqVo);

    /**
     * 查询公海池客户来源
     *
     * @param condition 查询参数
     * @return 公海池客户来源
     */
    List<Long> openPoolCustomerSource(@Param("condition") CrmOpenPoolBaseConditionAppReqVo condition);

    /**
     * 查询公海客户成交状态
     *
     * @param condition 查询参数
     * @return 客户成交状态
     */
    List<String> openPoolDealStatus(@Param("condition") CrmOpenPoolBaseConditionAppReqVo condition);

    /**
     * 查询公海客户跟进状态
     *
     * @param condition 查询参数
     * @return 客户跟进状态
     */
    List<String> openPoolTraceStatus(@Param("condition") CrmOpenPoolBaseConditionAppReqVo condition);

    /**
     * 查询公海客户业务类型
     *
     * @param condition 查询参数
     * @return 客户业务类型
     */
    List<Long> openPoolBusinessType(@Param("condition") CrmOpenPoolBaseConditionAppReqVo condition);

    /**
     * 查询公海客户部门
     *
     * @param condition 查询参数
     * @return 客户部门
     */
    List<Long> openPoolCustomerDepartment(@Param("condition") CrmOpenPoolBaseConditionAppReqVo condition);

    List<SysDept> getOpenCustomerRelationDetps(@Param("orgId") Long orgId, @Param("deptList") List<Long> deptList);
}
