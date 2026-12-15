package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmBillingInfo;
import com.huake.erp.crm.vo.req.CrmBillingInfoReqVo;
import com.huake.erp.crm.vo.resp.CrmBillingInfoPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @since 2022-11-28
 */
@Mapper
public interface CrmBillingInfoMapper extends BaseMapper<CrmBillingInfo> {

    /**
     * 根据条件查询客户开票信息列表
     *
     * @param page                分页模型
     * @param crmBillingInfoReqVo 查询条件对象
     * @return 客户开票信息列表
     */
    Page<CrmBillingInfoPageVo> findList(Page<CrmBillingInfoPageVo> page,
                                        @Param("billing") CrmBillingInfoReqVo crmBillingInfoReqVo);

    /**
     * 根据id查询客户开票信息
     *
     * @param id 客户开票信息id
     * @return 客户开票信息
     */
    CrmBillingInfoPageVo findById(@Param("id") Long id);

    /**
     * 批量操作客户开票信息启用或禁用
     *
     * @param idList        主键集合
     * @param billingStatus 操作状态
     */
    void enableOrDisable(@Param("idList") List<Long> idList, @Param("billingStatus") Integer billingStatus);

    /**
     * 根据条件查询全部客户开票信息
     *
     * @param crmBillingInfoReqVo 查询条件对象
     * @return 客户开票信息列表
     */
    List<CrmBillingInfoPageVo> findAll(@Param("billing") CrmBillingInfoReqVo crmBillingInfoReqVo);

    /**
     * 根据客户id批量删除客户开票信息
     *
     * @param customerIds 客户ids
     */
    void batchDeleteByCustomerId(@Param("customerIds") List<Long> customerIds);

    /**
     * 判断纳税人识别号是否存在
     *
     * @param customerId      客户id
     * @param orgId           组织id
     * @param taxpayerNoList  纳税人识别号
     * @param bankAccountList 银行账号信息
     * @return 银行账户数量
     */
    List<CrmBillingInfoPageVo> countTaxpayerNo(@Param("customerId") Long customerId,
                                               @Param("orgId") Long orgId,
                                               @Param("taxpayerNoList") List<String> taxpayerNoList,
                                               @Param("bankAccountList") List<String> bankAccountList);

    /**
     * 开票信息批量新增
     *
     * @param insertBatch 新增开票信息
     */
    void insertBatch(@Param("items") List<CrmBillingInfo> insertBatch);

    List<CrmBillingInfo> findAllByCustomerIds(@Param("customerIds") List<Long> customerIds);

}
