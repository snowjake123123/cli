package com.huake.erp.business.dao;

import com.huake.erp.business.vo.req.OperationPermissionCheckReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OperationPermissionCheckMapper {


    /**
     * 查询数据总数
     *
     * @param reqVo 查询参数
     * @return 数据总数
     */
    Integer countData(@Param("reqVo") OperationPermissionCheckReqVo reqVo);
}
