package com.huake.erp.crm.dao.app;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.app.EmailFrequentContactsReqVo;
import com.huake.erp.crm.vo.resp.app.CustomerIncorporatePageRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 移动端 客户mapper
 *
 * @author heyangyang
 * @since 2024-01-23
 */

@Mapper
public interface CustomerAppMapper extends BaseMapper<CrmCustomerBase> {

    /**
     * 客户归并客户获取
     *
     * @param page  分页数据
     * @param reqVo 请求参数
     * @return 分页数据
     */
    @DataScope(tableAlias = "chargeUser", tableColumn = "user_id")
    Page<CustomerIncorporatePageRespVo> pageIncorporateCustomer(@Param("page") Page<CustomerIncorporatePageRespVo> page,
                                                                @Param("reqVo") EmailFrequentContactsReqVo reqVo);
}
