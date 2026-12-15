package com.huake.erp.report.dao;

import com.huake.erp.business.vo.req.user.UserPermissionReportVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 报表权限类调整
 *
 * @author heyangyang
 * @date 2020/12/31
 */
@Mapper
public interface UserReportPermissionMapper {

    @DataScope(tableAlias = "u", tableColumn = "user_id")
    List<SysUser> getReportUserPermission(@Param("reqVo") UserPermissionReportVo userPermissionReportVo);

    @DataScope(tableAlias = "u", tableColumn = "user_id")
    List<SysDept> getReportDeptPermission(@Param("reqVo") UserPermissionReportVo userPermissionReportVo);

}
