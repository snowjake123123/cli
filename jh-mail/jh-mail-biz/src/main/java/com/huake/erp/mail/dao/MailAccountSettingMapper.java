package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.mail.api.dto.GetRestrictCreateArchivesMailDto;
import com.huake.erp.mail.api.dto.SelectRestrictCreateArchivesDto;
import com.huake.erp.mail.entity.MailAccountSetting;
import com.huake.erp.mail.vo.account.MailAccountSettingSearchVo;
import com.huake.erp.mail.vo.account.MailAccountSettingVo;
import com.huake.erp.mail.vo.black.MailBlackRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 邮箱账号设置(限制建档、建档例外、黑名单、自动清理）(MailAccountSetting)表数据库访问层
 *
 * @author sunxk
 * @since 2023-02-02
 */
@Mapper
public interface MailAccountSettingMapper extends BaseMapper<MailAccountSetting> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    MailAccountSettingVo queryById(Long id);

    /**
     * 查询分页数据
     *
     * @param page      分页对象
     * @param condition 查询条件
     * @return 对象列表
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<MailAccountSettingVo> getPage(Page<MailAccountSetting> page,
                                       @Param("condition") MailAccountSettingSearchVo condition,
                                       @Param("type") Integer type);

    /**
     * 通过主键查询
     *
     * @param ids 分页对象
     * @return 对象列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountSettingVo> getOrgSettingByTypeAndIds(@Param("orgId") Long orgId, @Param("type") Integer type, @Param("ids") List<Long> ids);

    /**
     * 通过主键查询分页
     *
     * @param orgId 分页对象
     * @param type  分页对象
     * @return 对象列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountSettingVo> getOrgSettingByType(@Param("orgId") Long orgId, @Param("type") Integer type);

    /**
     * 根据邮箱集合获取邮箱信息
     *
     * @param orgId           组织id
     * @param mailAccountList 邮箱账号集合
     * @return 匹配到的邮箱账号信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountSetting> queryByMailAccounts(@Param("orgId") Long orgId, @Param("mailAccountList") Set<String> mailAccountList);


    /**
     * 查询内置的邮箱设置信息 包括限制建档和建档例外
     *
     * @return #{@link MailAccountSetting}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountSetting> getMailSettingBuildInList();


    /**
     * 查询所有启用的自动清理的邮箱账号
     *
     * @return #{@link MailAccountSetting}
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<MailAccountSetting> queryAllCleanAccount();


    /**
     * 查询组织内设置邮箱账号信息 包括内置的
     *
     * @param orgId 组织id
     * @return true or false
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailAccountSettingVo> getOrgSettingByTypes(@Param("orgId") Long orgId, @Param("types") List<Integer> types);

    /**
     * 查询xxx拉黑的邮箱地址
     *
     * @param userId 创建人ID
     * @return 拉黑的邮箱地址
     */
    Page<MailBlackRespVo> getBlacklistByUserId(Page<MailBlackRespVo> page, @Param("keyword") String keyword, @Param("userId") Long userId);

    /**
     * 删除xxx拉黑的邮箱地址
     *
     * @param orgId       组织id
     * @param userId      创建人ID
     * @param mailAddress 拉黑的邮箱地址
     */
    int deleteBlackByOrgAndUserId(@Param("orgId") Long orgId, @Param("userId") Long userId, @Param("mailAddress") String mailAddress);

    /**
     * 查询限制创建档案
     *
     * @param reqDto 请求参数
     * @return 统计数量
     */
    @InterceptorIgnore(tenantLine = "true")
    Long selectRestrictCreateArchives(@Param("reqDto") SelectRestrictCreateArchivesDto reqDto);

    /**
     * 获取限制创建档案邮件
     *
     * @param reqDto 请求参数
     * @return 邮件地址列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<String> getRestrictCreateArchivesMail(@Param("reqDto") GetRestrictCreateArchivesMailDto reqDto);

    /**
     * 删除限制建档邮箱账号
     *
     * @param accountNo 账号ID
     * @param orgId     组织ID
     */
    @InterceptorIgnore(tenantLine = "true")
    void deleteRestrictCreateArchivesMail(@Param("accountNo") String accountNo, @Param("orgId") Long orgId);
}

