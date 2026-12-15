package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wecom.dto.InternalUserPageDto;
import com.huake.erp.wecom.entity.WecomInternalUser;
import com.huake.erp.wecom.vo.req.InternalUserPageReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 企微内部员工数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomInternalUserMapper extends JhBaseMapper<WecomInternalUser> {

    /**
     * 通过单条分页SQL查询企微员工、匹配关系、ERP用户姓名和部门名称。
     *
     * <p>已匹配员工的数据权限必须落在匹配关系对应的sys_user.user_id上，
     * 不能使用企微internal_user_id进行过滤；未匹配员工保留给管理员建立匹配关系。</p>
     */
    @DataScope(tableAlias = "scope_user", tableColumn = "user_id")
    Page<InternalUserPageDto> selectPageByOrgBind(
            Page<InternalUserPageDto> page,
            @Param("corpAppId") Long corpAppId,
            @Param("req") InternalUserPageReqVo req);

    /**
     * 通过单条分页SQL查询企微员工、匹配关系、ERP用户姓名和部门名称。
     *
     * <p>已匹配员工的数据权限必须落在匹配关系对应的sys_user.user_id上，
     * 不能使用企微internal_user_id进行过滤；未匹配员工保留给管理员建立匹配关系。</p>
     */
    @DataScope(tableAlias = "scope_user", tableColumn = "user_id")
    List<InternalUserPageDto> selectPageByOrgBind(
            @Param("corpAppId") Long corpAppId,
            @Param("req") InternalUserPageReqVo req);

    /**
     * 查询当前企微组织的在职接替员工。
     *
     * <p>企微员工是查询主数据源，未匹配ERP用户的在职成员也需要返回；
     * ERP用户信息仅在手工匹配仍有效且账号可用时附带。</p>
     */
    List<InternalUserPageDto> selectActiveSuccessors(
            @Param("corpAppId") Long corpAppId,
            @Param("orgBindId") Long orgBindId,
            @Param("orgId") Long orgId,
            @Param("tenantId") Long tenantId,
            @Param("keyword") String keyword);

    /**
     * 按企微应用和成员userid查询内部员工镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomInternalUser selectByWecomUserId(@Param("corpAppId") Long corpAppId,
                                          @Param("wecomUserId") String wecomUserId,
                                          @Param("tenantId") Long tenantId);

    /**
     * 按企微应用批量查询内部员工镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomInternalUser> selectByWecomUserIds(@Param("corpAppId") Long corpAppId,
                                                 @Param("wecomUserIds") List<String> wecomUserIds,
                                                 @Param("tenantId") Long tenantId);

    /**
     * 按主键、企微应用和租户查询内部员工镜像，供无登录态的OAuth回调使用。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomInternalUser selectByIdAndTenant(@Param("internalUserId") Long internalUserId,
                                          @Param("corpAppId") Long corpAppId,
                                          @Param("tenantId") Long tenantId);

    /**
     * 显式插入企微内部员工镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertInternalUser(@Param("user") WecomInternalUser user);

    /**
     * 按主键、应用和租户更新企微内部员工镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateInternalUser(@Param("user") WecomInternalUser user);

    /**
     * 企微删除成员回调到达后，立即将对应员工镜像标记为离职。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markDepartedByWecomUserId(@Param("corpAppId") Long corpAppId,
                                  @Param("wecomUserId") String wecomUserId,
                                  @Param("tenantId") Long tenantId,
                                  @Param("quitTime") java.util.Date quitTime,
                                  @Param("updateBy") Long updateBy);

    /**
     * 同步员工部门关系后更新主部门镜像ID。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateMainDept(@Param("internalUserId") Long internalUserId,
                       @Param("corpAppId") Long corpAppId,
                       @Param("tenantId") Long tenantId,
                       @Param("mainWecomDeptId") Long mainWecomDeptId,
                       @Param("updateBy") Long updateBy,
                       @Param("updateTime") java.util.Date updateTime);

    /**
     * 全量同步成功后，将本次未出现的员工标记为离职。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markMissingDeparted(@Param("corpAppId") Long corpAppId,
                            @Param("tenantId") Long tenantId,
                            @Param("syncTaskId") Long syncTaskId,
                            @Param("quitTime") java.util.Date quitTime,
                            @Param("updateBy") Long updateBy);
}
