package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.vo.req.SysAccountReqVo;
import com.huake.erp.user.vo.resp.SysAccountRespVo;
import com.huake.erp.user.vo.resp.SysAccountUserRespVo;
import com.huake.erp.user.vo.resp.SysUserAvatarVo;
import com.huake.erp.user.vo.resp.SysUserElectronicSignatureVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 系统账号
 *
 * @author xiaokang
 * @since 2024-08-19
 */
@Mapper
public interface SysAccountMapper extends JhBaseMapper<SysAccount> {

    SysAccount getByPhone(@Param("accountPhone") String accountPhone);

    SysAccount getByEmail(@Param("accountEmail") String accountEmail);

    SysAccount getByPhoneOrEmail(@Param("accountPhone") String accountPhone, @Param("accountEmail") String accountEmail);

    @InterceptorIgnore(tenantLine = "true")
    SysAccount getByUserNameNoTenant(@Param("userName") String userName, @Param("accountSource") Integer accountSource);

    SysAccount getByKeyword(@Param("keyword") String keyword);

    @InterceptorIgnore(tenantLine = "true")
    SysAccount selectByUserName(@Param("userName") String userName);

    SysAccount getAccountByUserId(@Param("userId") Long userId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysAccount> getAccountsByIdsIgnoreTenant(@Param("accountIds") List<Long> accountIds);

    @InterceptorIgnore(tenantLine = "true")
    List<SysUserAvatarVo> getAvatarByUserIds(@Param("userIds") List<Long> userIds);

    @InterceptorIgnore(tenantLine = "true")
    List<SysUserElectronicSignatureVo> getElectronicSignatureByUserIds(@Param("userIds") List<Long> userIds);

    @InterceptorIgnore(tenantLine = "true")
    Long getCountByPhoneOrEmailOrCard(@Param("accountPhone") String accountPhone,
                                      @Param("accountEmail") String accountEmail,
                                      @Param("idCardNumber") String idCardNumber);

    @InterceptorIgnore(tenantLine = "true")
    Set<Long> getUserIdsByAccountId(@Param("accountId") Long accountId);

    /**
     * 账号分页列表
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return #{@link SysAccountRespVo}
     */
    @DataScope(tableAlias = "su", tableColumn = "user_id")
    Page<SysAccountRespVo> getPage(Page<SysAccountRespVo> page, @Param("reqVo") SysAccountReqVo reqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<Long> getEnableUserAccountIds(@Param("accountIds") List<Long> accountIds);

    @InterceptorIgnore(tenantLine = "true")
    void updateStatus(@Param("accountIds") List<Long> allDisableAccountIds, @Param("accountStatus") Integer accountStatus);

    SysAccountUserRespVo getAccountUserByKeyword(@Param("keyword") String keyword,
                                                 @Param("orgId") Long orgId);
}




