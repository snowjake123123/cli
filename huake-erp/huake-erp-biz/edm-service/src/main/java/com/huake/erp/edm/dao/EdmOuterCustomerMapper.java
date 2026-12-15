package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.edm.entity.EdmMailAccount;
import com.huake.erp.model.edm.entity.EdmOuterCustomer;
import com.huake.erp.model.edm.vo.EdmOuterCustomerPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface EdmOuterCustomerMapper extends BaseMapper<EdmOuterCustomer> {

    /**
     * 分页获取外部客户列表
     *
     * @param edmOuterCustomerPageVo
     * @param page
     * @return
     */
    Page<EdmOuterCustomer> getPage(@Param("condition") EdmOuterCustomerPageVo edmOuterCustomerPageVo,
                                   Page<EdmMailAccount> page);

    int updateEdmOuterCustomerById(EdmOuterCustomer edmOuterCustomerVo);

    int batchInsert(@Param("list") List<EdmOuterCustomer> edmOuterCustomers);
}
