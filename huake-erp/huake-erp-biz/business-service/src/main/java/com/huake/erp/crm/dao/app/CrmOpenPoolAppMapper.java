package com.huake.erp.crm.dao.app;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmOpenPool;
import com.huake.erp.crm.vo.req.app.CrmCustomerOpenPoolPageReqVo;
import com.huake.erp.crm.vo.resp.app.CrmCustomerOpenPoolPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 客户公海池 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-01-31
 */

@Mapper
public interface CrmOpenPoolAppMapper extends BaseMapper<CrmOpenPool> {

    /**
     * 分页查询
     *
     * @param page  分页数据
     * @param reqVo 查询条件
     * @return 分页数据
     */
    Page<CrmCustomerOpenPoolPageRespVo> page(@Param("page") Page<CrmCustomerOpenPoolPageRespVo> page,
                                             @Param("reqVo") CrmCustomerOpenPoolPageReqVo reqVo);
}
