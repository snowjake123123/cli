package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wecom.dto.DepartedUserReconcileItem;
import com.huake.erp.wecom.entity.WecomInternalUserBind;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 企微员工与ERP用户绑定数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomInternalUserBindMapper extends JhBaseMapper<WecomInternalUserBind> {

    /**
     * 员工扫码身份校验通过后，将当前ERP用户原子绑定到企微员工。
     */
    @InterceptorIgnore(tenantLine = "true")
    int confirmForCallback(@Param("internalUserBindId") Long internalUserBindId,
                           @Param("orgBindId") Long orgBindId,
                           @Param("internalUserId") Long internalUserId,
                           @Param("tenantId") Long tenantId,
                           @Param("sysUserId") Long sysUserId,
                           @Param("accountId") Long accountId,
                           @Param("bindStatus") Integer bindStatus,
                           @Param("confirmTime") java.util.Date confirmTime,
                           @Param("updateBy") Long updateBy);

    /**
     * 按组织绑定和ERP用户查询当前有效手工匹配。
     */
    WecomInternalUserBind selectMatchedByOrgAndSysUser(@Param("orgBindId") Long orgBindId,
                                                       @Param("sysUserId") Long sysUserId,
                                                       @Param("tenantId") Long tenantId);

    /**
     * 管理员原子建立手工匹配关系。
     */
    int matchInternalUser(@Param("internalUserBindId") Long internalUserBindId,
                          @Param("orgBindId") Long orgBindId,
                          @Param("tenantId") Long tenantId,
                          @Param("sysUserId") Long sysUserId,
                          @Param("accountId") Long accountId,
                          @Param("matchStatus") Integer matchStatus,
                          @Param("bindStatus") Integer bindStatus,
                          @Param("matchBy") Long matchBy,
                          @Param("matchTime") java.util.Date matchTime);

    /**
     * 管理员取消尚未确认或已解绑的手工匹配。
     */
    int unmatchInternalUser(@Param("internalUserBindId") Long internalUserBindId,
                            @Param("orgBindId") Long orgBindId,
                            @Param("tenantId") Long tenantId,
                            @Param("matchedStatus") Integer matchedStatus,
                            @Param("confirmedStatus") Integer confirmedStatus,
                            @Param("unmatchedStatus") Integer unmatchedStatus,
                            @Param("unboundStatus") Integer unboundStatus,
                            @Param("updateBy") Long updateBy,
                            @Param("updateTime") java.util.Date updateTime);

    /**
     * 解除员工本人确认状态，保留管理员手工匹配。
     */
    int unbindConfirmedUser(@Param("internalUserBindId") Long internalUserBindId,
                            @Param("orgBindId") Long orgBindId,
                            @Param("tenantId") Long tenantId,
                            @Param("matchedStatus") Integer matchedStatus,
                            @Param("confirmedStatus") Integer confirmedStatus,
                            @Param("unboundStatus") Integer unboundStatus,
                            @Param("updateBy") Long updateBy,
                            @Param("updateTime") java.util.Date updateTime);

    /**
     * 同步员工时查询其ERP绑定镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomInternalUserBind selectByOrgAndInternalUser(@Param("orgBindId") Long orgBindId,
                                                     @Param("internalUserId") Long internalUserId,
                                                     @Param("tenantId") Long tenantId);

    /**
     * 公开登录回调按用户主键和租户查询ERP用户。
     *
     * <p>该方法忽略租户插件，但SQL必须显式携带tenant_id，禁止仅按用户主键查询。</p>
     *
     * @param sysUserId ERP用户ID
     * @param tenantId  租户ID
     * @return ERP用户；不存在或已删除时返回null
     */
    @InterceptorIgnore(tenantLine = "true")
    SysUser selectErpUserByIdAndTenant(@Param("sysUserId") Long sysUserId,
                                       @Param("tenantId") Long tenantId);

    /**
     * 为新同步员工创建待绑定记录。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertInternalUserBind(@Param("bind") WecomInternalUserBind bind);

    /**
     * 查询已离职且已手工匹配ERP用户的企微员工。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<DepartedUserReconcileItem> selectMatchedDepartedUsers(
            @Param("orgBindId") Long orgBindId,
            @Param("corpAppId") Long corpAppId,
            @Param("tenantId") Long tenantId);
}
