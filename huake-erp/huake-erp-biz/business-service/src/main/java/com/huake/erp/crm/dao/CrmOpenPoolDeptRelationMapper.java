package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmOpenPoolDeptRelation;
import com.huake.erp.crm.vo.resp.CrmOpenPoolDeptRelationVo;
import com.huake.erp.user.entity.SysDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author kimi
 * @since 2024-07-25
 **/
@Mapper
public interface CrmOpenPoolDeptRelationMapper extends BaseMapper<CrmOpenPoolDeptRelation> {
    /**
     * 批量新增公海部门信息
     *
     * @param openPoolDeptRelationList 批量新增的数据
     */
    void saveBatch(@Param("records") List<CrmOpenPoolDeptRelation> openPoolDeptRelationList);

    /**
     * 根据客户id物流删除数据
     *
     * @param removeCustomerIds
     */
    void physicsDeleteByCustomerIds(@Param("customerIds") List<Long> removeCustomerIds);

    /** 根据客户id获取部门信息
     * @param customerIds
     * @return {@link List }<{@link SysDept }>
     */
    List<CrmOpenPoolDeptRelationVo> getOpenPoolDeptsByCustomerIds(@Param("customerIds") List<Long> customerIds);
}
