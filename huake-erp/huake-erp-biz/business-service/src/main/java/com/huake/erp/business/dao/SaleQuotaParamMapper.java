package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.SaleQuotaParam;
import com.huake.erp.business.vo.resp.SaleQuotaParamPageRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaParamVo;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SaleQuotaParamMapper extends BaseMapper<SaleQuotaParam> {

    List<SaleQuotaParamPageRespVo> getList(@Param("year") Integer year, @Param("orgId") Long orgId);

    List<UserIdName> selectUserByYear(@Param("year") Integer year, @Param("deptId") Long deptId, @Param("orgId") Long orgId);

    List<SaleQuotaParamVo> getUserSeniority(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId);

    List<DeptIdName> selectDeptByYear(@Param("year") Integer year, @Param("orgId") Long orgId);

    @DataScope(tableAlias = "p", tableColumn = "user_id")
    List<DeptIdName> selectDataScopeDeptByYear(@Param("year") Integer year,
                                               @Param("orgId") Long orgId,
                                               @Param("reqVo") PermissionParamVo permissionParamVo);
}
