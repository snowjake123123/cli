package com.huake.erp.crm.dao.app;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.vo.req.CrmCustomerDetailReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerDetailSelVo;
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
public interface CrmCustomerDetailAppMapper extends BaseMapper<CrmCustomerDetail> {

    /**
     * 根据条件查询客户明细列表
     *
     * @param crmCustomerDetail 客户明细查询条件
     * @return 客户明细集合数据
     */
    List<CrmCustomerDetail> selectByCrmCustomerDetailDTO(CrmCustomerDetailSelVo crmCustomerDetail);


    /**
     * 校验当前组织下客户明細的数据查找
     *
     * @param orgId 组织id
     * @param detail       查询的条件数据
     * @return 客户明细信息
     */
    List<CrmCustomerDetail> countData(@Param("orgId") Long orgId,
                                      @Param("detail") CrmCustomerDetailReqVo detail);

    /**
     * 新增客户详情信息
     *
     * @param customerDetail 客户详情信息
     * @return 返回新增的条数
     */
    int updateByPrimaryKeySelective(CrmCustomerDetail customerDetail);
}
