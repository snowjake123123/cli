package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.mail.api.dto.EmailArchiveMailDto;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.vo.MailAccountSortVo;
import com.huake.erp.mail.vo.account.MailAccountReqVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 邮箱信息配置表(MailAccountInfo)表数据库访问层
 *
 * @author sunxk
 * @since 2022-12-01
 */
@Mapper
public interface MailAccountInfoMapper extends BaseMapper<MailAccountInfo> {

    @Select("SELECT * FROM mail_account WHERE account_id=#{accountId} AND tenant_id=#{tenantId} " +
            "AND org_id=#{orgId} AND delete_flag=0 FOR UPDATE")
    @InterceptorIgnore(tenantLine = "true")
    MailAccountInfo selectActiveByIdForUpdate(@Param("accountId") Long accountId,
                                              @Param("tenantId") Long tenantId,
                                              @Param("orgId") Long orgId);

    @Select("SELECT * FROM mail_account WHERE account_id=#{accountId} FOR UPDATE")
    @InterceptorIgnore(tenantLine = "true")
    MailAccountInfo selectByIdForUpdateIgnoreTenant(@Param("accountId") Long accountId);

    /**
     * 更新账号认证失败状态。
     *
     * @param accountId          邮箱账号ID
     * @param authFailDays       连续认证失败天数
     * @param lastAuthFailDate   最近认证失败日期
     * @param lastAuthFailReason 最近认证失败原因
     * @param disableSync        是否关闭服务器同步
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateAuthFailureState(@Param("accountId") Long accountId,
                               @Param("authFailDays") Integer authFailDays,
                               @Param("lastAuthFailDate") LocalDate lastAuthFailDate,
                               @Param("lastAuthFailReason") String lastAuthFailReason,
                               @Param("disableSync") Boolean disableSync);

    /**
     * 清空账号认证失败状态。
     *
     * @param accountId 邮箱账号ID
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int clearAuthFailureState(@Param("accountId") Long accountId);

    /**
     * 在认证成功时清空失败状态并记录成功日期。
     *
     * @param accountId           邮箱账号ID
     * @param lastAuthSuccessDate 最近认证成功日期
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int recordAuthenticationSuccess(@Param("accountId") Long accountId,
                                    @Param("lastAuthSuccessDate") LocalDate lastAuthSuccessDate);

    /**
     * 一次性更新账号认证状态。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateAuthenticationState(@Param("accountId") Long accountId,
                                  @Param("authFailDays") Integer authFailDays,
                                  @Param("lastAuthFailDate") LocalDate lastAuthFailDate,
                                  @Param("lastAuthFailReason") String lastAuthFailReason,
                                  @Param("lastAuthSuccessDate") LocalDate lastAuthSuccessDate,
                                  @Param("disableSync") Boolean disableSync);

    /**
     * 通过ID查询单条数据
     *
     * @param accountId 主键
     * @return 实例对象
     */
    @InterceptorIgnore(tenantLine = "true")
    MailAccountVo queryById(@Param("accountId") Long accountId);

    /**
     * 通过邮箱账号id批量查询
     *
     * @param accountIds 邮箱账号id
     * @return #{@link MailAccountVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountVo> queryByAccountIds(@Param("accountIds") Collection<Long> accountIds);

    /**
     * 查询分页数据
     *
     * @param page    分页对象
     * @param keyword 查询条件
     * @return 对象列表
     */
    Page<MailAccountVo> getPage(Page<MailAccountVo> page, @Param("condition") MailAccountReqVo keyword);


    /**
     * 邮箱账号列表
     *
     * @param keyword 查询条件
     * @return #{@link MailAccountVo}
     */
    List<MailAccountVo> getList(@Param("condition") MailAccountReqVo keyword);


    /**
     * 查询所有租户未删除and启用and正常同步服务器的邮箱账号
     *
     * @return list
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountVo> getAllEnableAndSyncAccount();


    /**
     * 查询所有租户未删除and启用and正常同步服务器的邮箱账号
     *
     * @return list
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountVo> getAllSyncAccount();

    /**
     * 根据accountId查询单个同步账号
     *
     * @param accountId 邮箱账号ID
     * @return 邮箱账号信息
     */
    @InterceptorIgnore(tenantLine = "true")
    MailAccountVo getSyncAccountById(@Param("accountId") Long accountId);

    /**
     * 根据accountIds查询所有租户的启用邮箱账号
     *
     * @return list
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountVo> getAllEnableAccountByAccountIds(@Param("accountIds") List<Long> accountIds);

    /**
     * 查询组织下所有未删除的邮箱账号
     *
     * @return list
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountVo> getAllAccountByOrgId(@Param("orgId") Long orgId);

    /**
     * 查询组织下所有未删除的非虚拟邮箱账号
     *
     * @param orgId 组织ID
     * @return 非虚拟邮箱账号列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountVo> getAllNonVirtualAccountByOrgId(@Param("orgId") Long orgId);

    /**
     * 根据email获得accountIds
     *
     * @param emailList 邮箱集合
     * @return MailAccountInfo集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountInfo> loadMailAccountInfoByEmails(@Param("emails") List<String> emailList);

    /**
     * 跨租户锁定查询指定邮箱已启用的账号。
     *
     * @param accountNos 规范化后的邮箱地址
     * @return 已启用账号
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountInfo> selectEnabledAccountForUpdateByAccountNos(@Param("accountNos") Collection<String> accountNos);

    /**
     * 关闭邮箱垃圾邮件开关
     *
     * @param orgId 组织id
     */
    @InterceptorIgnore(tenantLine = "true")
    void closeJunkSwitch(@Param("orgId") Long orgId);

    /**
     * 获取账号邮件地址列表
     *
     * @param reqVo 邮件请求参数
     * @return 邮件地址列表
     */
    List<String> getAccountMailList(@Param("reqVo") EmailArchiveMailDto reqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountVo> getAllAccount();

    int sortAccount(@Param("sortVos") List<MailAccountSortVo> sortVos);


    /**
     * 查询组织全部的邮箱账号
     *
     * @return 邮箱账号列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountVo> getAllOrgSyncAccount(@Param("orgId") Long orgId);


    /**
     * 更新邮箱账号的监听状态
     *
     * @param notSupportWatchAccountIds 不支持监听的邮箱账号id列表
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateAccountSupportWatch(@Param("accountIds") Set<Long> notSupportWatchAccountIds);


    @InterceptorIgnore(tenantLine = "true")
    int batchInsertPartColumn(@Param("list") List<MailAccountInfo> list);

    /**
     * 查询用户的虚拟邮箱账号
     *
     * @param userId 用户ID
     * @return 虚拟邮箱账号
     */
    @InterceptorIgnore(tenantLine = "true")
    MailAccountInfo queryVirtualAccountByUserId(@Param("userId") Long userId);

    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountInfo> listAll();

    /**
     * 物理删除邮箱账号
     *
     * @param accountId 邮箱账号ID
     */
    @InterceptorIgnore(tenantLine = "true")
    void physicalDeleteById(@Param("accountId") Long accountId);

    /**
     * 查询逻辑已删除的邮箱账号ID列表
     *
     * @return ID列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectDeletedAccountIds();
}
