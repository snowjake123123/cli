package com.huake.erp.crm.dao.app;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmCustomerBaseSelVo;
import com.huake.erp.crm.vo.req.app.CrmCustomerNormalAppPageReqVo;
import com.huake.erp.crm.vo.resp.app.CustomerNormalAppPageRespVo;
import com.huake.erp.user.annotation.DataScope;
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
public interface CustomerNormalAppMapper extends BaseMapper<CrmCustomerBase> {


    /**
     * 客户列表获取
     *
     * @param page  分页数据
     * @param reqVo 请求参数
     * @return 分页数据
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<CustomerNormalAppPageRespVo> page(@Param("page") Page<CustomerNormalAppPageRespVo> page,
                                           @Param("reqVo") CrmCustomerNormalAppPageReqVo reqVo);

    /**
     * 更新客户基础信息
     *
     * @param customerBase 客户基础信息
     * @param ids          客户id集合
     * @return 返回更新的条数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateByPrimaryKeySelective(@Param("record") CrmCustomerBase customerBase,
                                    @Param("customerIds") List<Long> ids);

    /**
     * 根据查询条件查询客户基础信息集合
     *
     * @param crmCustomerBaseSelVo 客户基础信息查询条件
     * @return 客户基础信息集合
     */
    List<CrmCustomerBase> selectByCrmCustomerBaseDTO(CrmCustomerBaseSelVo crmCustomerBaseSelVo);
}
