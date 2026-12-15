package com.huake.erp.crm.dao.app;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.app.CrmConflictPageAppReqVo;
import com.huake.erp.crm.vo.resp.app.CrmConflictPageAppRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 移动端 客户mapper
 *
 * @author heyangyang
 * @since 2024-01-23
 */
@Mapper
public interface CrmConflictAppMapper extends BaseMapper<CrmCustomerBase> {

    /**
     * 移动端 客户分页查询
     *
     * @param page  分页对象
     * @param reqVo 查询条件
     * @return 分页对象
     */
    Page<CrmConflictPageAppRespVo> page(@Param("page") Page<CrmConflictPageAppRespVo> page,
                                        @Param("reqVo") CrmConflictPageAppReqVo reqVo);
}
