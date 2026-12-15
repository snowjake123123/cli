package com.huake.erp.crm.dao;

import com.huake.erp.crm.vo.resp.CrmFollowupIndexFactVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.vo.resp.CrmChargeUserEsVo;
import com.huake.erp.crm.vo.resp.CrmContactEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerDeptEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerScheduleEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerSuggestionEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerTagEsVo;
import com.huake.erp.crm.vo.resp.CrmMainIndustryEsVo;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface CrmCustomerEsMapper extends BaseMapper<CrmCustomerBaseEsVo> {

    /**
     * 分页查询所有数据
     *
     * @param page 分页新
     * @return 团队冲突查询的数据
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<CrmCustomerBaseEsVo> pageAllCustomers(@Param("page") Page<CrmCustomerBaseEsVo> page);

    /**
     * 根据客户id获取客户信息
     *
     * @param customerId
     * @return {@link CrmCustomerBaseEsVo }
     */
    @InterceptorIgnore(tenantLine = "true")
    CrmCustomerBaseEsVo getCustomerByCustomerId(@Param("customerId") Long customerId);

    /**
     * 批量获取客户信息
     *
     * @param customerIds 客户id集合
     * @return {@link List }<{@link CrmCustomerBaseEsVo }>
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerBaseEsVo> getCustomersByCustomerIds(@Param("customerIds") List<Long> customerIds);

    List<CrmCustomerDeptEsVo> getCustomerDeptByCustomerIds(@Param("customerIds") List<Long> customerIds);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmChargeUserEsVo> getChargeUserByCustomerIds(@Param("customerIds") List<Long> customerIds);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmContactEsVo> getContactsByCustomerIds(@Param("customerIds") List<Long> customerIds);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmMainIndustryEsVo> getIndustryByCustomerIds(@Param("customerIds") List<Long> customerIds);

    @InterceptorIgnore(tenantLine = "true")
    @MapKey("customer_id")
    Map<Long, Map<String, Object>> getOpenCustomerByCustomeIds(@Param("customerIds") List<Long> customerIds);

    @InterceptorIgnore(tenantLine = "true")
    @MapKey("customer_id")
    Map<Long, Map<String, Object>> getBlackCustomerByCustomerIds(@Param("customerIds") List<Long> customerIds);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerTagEsVo> getCustomerTagsByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 批量获取客户日程信息（主键+创建时间，用于高级搜索筛选）
     *
     * @param customerIds 客户id集合
     * @return {@link List }<{@link CrmCustomerScheduleEsVo }>
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerScheduleEsVo> getScheduleInfosByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 批量获取客户指导建议信息（主键+创建时间，内容非空，用于高级搜索筛选）
     *
     * @param customerIds 客户id集合
     * @return {@link List }<{@link CrmCustomerSuggestionEsVo }>
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerSuggestionEsVo> getSuggestionsByCustomerIds(@Param("customerIds") List<Long> customerIds);

    @InterceptorIgnore(tenantLine = "true")
    Long getOrgIdByCustomerId(@Param("customerId") Long customerId);
    /**
     * 读取一批客户的参数无关期限、当前未处理记录和日程执行事实。
     */
    List<CrmFollowupIndexFactVo> selectFollowupIndexFacts(@Param("record") PermissionParamVo record,
                                                         @Param("orgId") Long orgId,
                                                         @Param("customerIds") List<Long> customerIds);

    /**
     * 按客户 ID 游标回填现有客户索引。
     */
    List<Long> followupBackfillCustomerIds(@Param("orgId") Long orgId, @Param("afterId") long afterId,
                                           @Param("limit") int limit);
}
