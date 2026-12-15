package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmGuidingSuggestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 客户指导建议表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-04-10
 */
@Mapper
public interface CrmGuidingSuggestionMapper extends BaseMapper<CrmGuidingSuggestion> {

    List<CrmGuidingSuggestion> getByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 根据客户id查询接收人
     *
     * @param customerId 客户id
     * @return 接收人
     */
    List<Long> getRecipientByCustomerId(@Param("customerId") Long customerId);

    /**
     * 跟进记录迁移：更新指导建议的关联客户
     */
    int updateForMigration(@Param("targetCustomerId") Long targetCustomerId,
                           @Param("sourceCustomerId") Long sourceCustomerId,
                           @Param("startTime") Date startTime,
                           @Param("endTime") Date endTime);

    /**
     * 跟进记录迁移：统计符合条件的指导建议预计数量（非精确值）
     */
    @com.baomidou.mybatisplus.annotation.InterceptorIgnore(tenantLine = "true")
    int countForMigration(@Param("sourceCustomerId") Long sourceCustomerId,
                          @Param("startTime") Date startTime,
                          @Param("endTime") Date endTime);

}
