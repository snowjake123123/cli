package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.crm.entity.CrmConsigneeAddress;
import com.huake.erp.crm.vo.req.CrmConsigneeAddressReqVo;
import com.huake.erp.crm.vo.resp.CrmConsigneeAddressPageVo;
import com.huake.erp.crm.vo.resp.CrmConsigneeOrderAddressVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 客户收件地址表(CrmConsigneeAddress)表数据库访问层
 *
 * @author kimi
 * @since 2022-11-28
 */
@Mapper
public interface CrmConsigneeAddressMapper extends JhBaseMapper<CrmConsigneeAddress> {

    /**
     * 通过ID查询单条数据
     *
     * @param addressId 主键
     * @return 实例对象
     */
    CrmConsigneeAddressPageVo getConsigneeAddressOne(@Param("addressId") Long addressId);

    /**
     * 列表查询
     *
     * @param crmConsigneeAddress 筛选条件
     * @return 对象列表
     */
    List<CrmConsigneeAddressPageVo> getCrmConsigneeAddressList(
            @Param("consigneeAddress") CrmConsigneeAddressReqVo crmConsigneeAddress);

    /**
     * 分页查询
     *
     * @param crmConsigneeAddress 筛选条件
     * @param page                分页对象
     * @return 对象列表
     */
    Page<CrmConsigneeAddressPageVo> getCrmConsigneeAddressList(
            @Param("page") Page<CrmConsigneeAddressPageVo> page,
            @Param("consigneeAddress") CrmConsigneeAddressReqVo crmConsigneeAddress);

    /**
     * 查询一个客户的收件地址列表
     *
     * @param customerId 筛选条件
     * @return 对象列表
     */
    List<CrmConsigneeAddressPageVo> getCrmConsigneeAddressListByCustomerId(
            @Param("customerId") Long customerId);

    /**
     * 分页查询一个客户的收件地址列表
     *
     * @param customerId 筛选条件
     * @param page       分页对象
     * @return 对象列表
     */
    Page<CrmConsigneeAddressPageVo> getCrmConsigneeAddressListByCustomerId(
            @Param("page") Page<CrmConsigneeAddressPageVo> page,
            @Param("customerId") Long customerId);

    /**
     * 逻辑删除数据
     *
     * @param addressIds 主键集合
     * @return 影响行数
     */
    int delete(@Param("idList") List<Long> addressIds);

    /**
     * 订单获取客户地址信息 先取默认地址 后取最新的地址
     *
     * @param customerId 客户id
     * @return 返回客户信息
     */
    List<CrmConsigneeOrderAddressVo> getConsigneeOrderAddressByCustomerId(@Param("customerId") Long customerId);

    /**
     * 批量新增
     *
     * @param addressList 实体集合
     * @return 是否成功
     */
    int insertBatch(@Param("addressList") Collection<CrmConsigneeAddress> addressList);

    List<CrmConsigneeAddress> getCrmConsigneeAddressListByCustomerIds(@Param("customerIds") List<Long> customerIds);
}

