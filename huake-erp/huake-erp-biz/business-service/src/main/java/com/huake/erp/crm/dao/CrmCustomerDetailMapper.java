package com.huake.erp.crm.dao;


import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.vo.req.CrmCustomerDetailReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerDetailSelVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户明细查询条件
 *
 * @author heyangyang
 * @since 2022-12-01
 */
@Mapper
public interface CrmCustomerDetailMapper extends BaseMapper<CrmCustomerDetail> {

    /**
     * 新增客户详情信息
     *
     * @param customerDetail 客户详情信息
     * @return 返回新增的条数
     */
    int insertSelective(CrmCustomerDetail customerDetail);

    /**
     * 新增客户详情信息
     *
     * @param detailId 客户详情主键信息
     * @return 客户详情
     */
    CrmCustomerDetail selectByPrimaryKey(Long detailId);

    /**
     * 新增客户详情信息
     *
     * @param customerDetail 客户详情信息
     * @return 返回新增的条数
     */
    int updateByPrimaryKeySelective(CrmCustomerDetail customerDetail);

    /**
     * 新增客户详情信息
     *
     * @param customerDetails 客户详情信息
     * @return 返回新增的条数
     */
    int batchUpdateImport(@Param("records") List<CrmCustomerDetail> customerDetails);

    /**
     * 根据条件查询客户明细列表
     *
     * @param crmCustomerDetail 客户明细查询条件
     * @return 客户明细集合数据
     */
    List<CrmCustomerDetail> selectByCrmCustomerDetailDTO(CrmCustomerDetailSelVo crmCustomerDetail);

    /**
     * 根据客户id更新客户明细信息
     *
     * @param detail 要更新的数据
     * @param ids    客户id集合
     * @return 更新的数据
     */
    Integer updateByCustomerIdSelective(@Param("record") CrmCustomerDetail detail,
                                        @Param("customerIds") List<Long> ids);

    /**
     * 根据客户集合获取国家信息
     *
     * @param customerIds 客户id集合
     * @return 客户对应的国家信息
     */
    List<CrmCustomerDetail> selectCountryNameByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 校验当前组织下客户明細的数据查找
     *
     * @param orgId 组织id
     * @param detail       查询的条件数据
     * @return 客户明细信息
     */
    List<CrmCustomerDetail> countData(@Param("orgId") Long orgId,
                                      @Param("detail") CrmCustomerDetailReqVo detail);

    int physicsDeleteByCustomerIds(@Param("ids") List<Long> batchIds);

    int saveCrmDetailBatch(@Param("details") List<CrmCustomerDetail> detailList);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerDetail> getCustomerDetailByCustomerIds(@Param("customerIds") List<Long> customerIds);
}
