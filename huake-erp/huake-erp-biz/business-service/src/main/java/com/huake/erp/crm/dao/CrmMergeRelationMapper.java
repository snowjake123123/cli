package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmMergeRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户合并关系表Mapper接口
 */
@Mapper
public interface CrmMergeRelationMapper extends BaseMapper<CrmMergeRelation> {


    /**
     * 批量保存客户合并关系
     *
     * @param crmMergeRelations 客户合并关系集合
     * @return int
     */
    int batchInsert(@Param("crmMergeRelations") List<CrmMergeRelation> crmMergeRelations);

    /**
     * 通过多个被删客户ID查询
     *
     * @param customerIds 被删客户ID集合
     * @return {@link List }<{@link CrmMergeRelation }>
     */
    List<CrmMergeRelation> selectByCustomerIds(@Param("customerIds") List<Long> customerIds);
}
