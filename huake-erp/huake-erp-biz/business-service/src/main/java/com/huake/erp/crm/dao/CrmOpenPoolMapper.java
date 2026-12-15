package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmOpenPool;
import com.huake.erp.crm.entity.CrmOpenPoolDeptRelation;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2022-12-23
 */
@Mapper
public interface CrmOpenPoolMapper extends BaseMapper<CrmOpenPool> {
    /**
     * 分页查询公海池列表
     *
     * @param crmOpenPoolReqVo 查询条件
     * @param page             分页参数
     * @return 分页数据
     */
    Page<CrmOpenPoolPageVo> selectOpenPoolList(@Param("record") CrmOpenPoolQueryReqVo crmOpenPoolReqVo,
                                               Page<CrmOpenPoolPageVo> page);


    /**
     * 查询客户权限客户数
     *
     * @param crmOpenPoolReqVo 查询条件
     * @return 数量
     */
    int selectAuthorityCustomerCount(@Param("record") CrmOpenPoolQueryReqVo crmOpenPoolReqVo);

    /**
     * 批量新增客户公海池信息
     *
     * @param insertBatchData 数据
     */
    void insertRecords(@Param("records") List<CrmOpenPool> insertBatchData);

    /**
     * 获取公海池用户id
     *
     * @param orgId   默认组织id
     * @param userIds 用户id集合
     * @return 用户id集合
     */
    List<Long> getOpenUserIds(@Param("orgId") Long orgId, @Param("userIds") List<Long> userIds);

    /**
     * 根据客户id删除公海池信息
     *
     * @param customerIds 客户id集合
     */
    void deleteByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 根据客户id删除客户与部门关联信息
     *
     * @param customerIds
     */
    void deleteDeptRelationsByCustomerIds(@Param("customerIds")  List<Long> customerIds);

    /**
     * 批量新增客户与部门关联信息
     *
     * @param insertList 实体对象集合
     */
    void batchInsertDeptRelations(@Param("list") List<CrmOpenPoolDeptRelation> insertList);

    List<Long> selectOpenPoolCustomerId(@Param("record") CrmOpenPoolQueryReqVo crmOpenPoolReqVo);

    Long selectOpenPoolCount(@Param("record") CrmOpenPoolQueryReqVo crmOpenPoolReqVo);

    List<String> funnelUser(@Param("record") CrmOpenPoolQueryReqVo crmOpenPoolReqVo,
                            @Param("fuzzyMatch") Boolean fuzzyMatch);

    Page<String> funnelSource(@Param("record") CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo,
                              Page<String> stringPage,
                              @Param("fuzzyMatch") Boolean fuzzyMatch);

    Page<String> funnelTraceStatus(@Param("record") CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo,
                                   Page<String> stringPage,
                                   @Param("fuzzyMatch") Boolean fuzzyMatch);

    Page<String> funnelBusinessType(@Param("record") CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo,
                                    Page<String> stringPage,
                                    @Param("fuzzyMatch") Boolean fuzzyMatch);

    Page<String> funnelCustomerTagName(@Param("record") CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo,
                                       Page<String> stringPage,
                                       @Param("fuzzyMatch") Boolean fuzzyMatch);

    List<String> listDeptIds(@Param("record") CrmOpenPoolQueryReqVo crmOpenPoolReqVo,
                             @Param("fuzzyMatch") Boolean fuzzyMatch);
}
