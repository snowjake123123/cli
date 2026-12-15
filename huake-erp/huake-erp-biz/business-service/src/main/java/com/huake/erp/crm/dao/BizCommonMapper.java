package com.huake.erp.crm.dao;

import com.huake.erp.business.vo.req.BizCommonPdIdReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 业务中心通用mapper
 *
 * @author heyangyang
 * @since 2022-03-16
 */
@Mapper
public interface BizCommonMapper {

    /**
     * 根据客户id集合获取客户被出口订单引用的次数
     *
     * @param customerIds 客户id集合
     * @return 被引用的次数
     */
    Integer countExportOrderCustomer(@Param("customerIds") List<Long> customerIds);

    /**
     * 根据客户id集合获取客户被内销订单引用的次数
     *
     * @param customerIds 客户id集合
     * @return 被引用的次数
     */
    Integer countDomesticOrderCustomer(@Param("customerIds") List<Long> customerIds);

    /**
     * 根据客户id集合获取客户被销售询价单引用的次数
     *
     * @param customerIds 客户id集合
     * @return 被引用的次数
     */
    Integer countInquiryCustomer(@Param("customerIds") List<Long> customerIds);

    /**
     * 根据客户id集合获取客户被销售报价单引用的次数
     *
     * @param customerIds 客户id集合
     * @return 被引用的次数
     */
    Integer countQuotationCustomer(@Param("customerIds") List<Long> customerIds);

    /**
     * 查询销售订单(执行中、已完成、已关闭)客户所关联的产品id集合
     *
     * @param reqVo 查询条件
     * @return 产品id集合
     */
    List<Long> queryProductIdByCustomer(@Param("reqVo") BizCommonPdIdReqVo reqVo);
}
