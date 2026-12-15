package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.vo.folder.MailFolderReqVo;
import com.huake.erp.mail.vo.folder.MailFolderVo;
import com.mysql.cj.jdbc.exceptions.MySQLTransactionRollbackException;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;

import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 邮件文件夹信息表(MailFolderInfo)表数据库访问层
 *
 * @author sunxk
 * @since 2025-01-08
 */
@Mapper
public interface MailFolderInfoMapper extends JhBaseMapper<MailFolderInfo> {

    /**
     * 通过ID查询单条数据
     *
     * @param folderId 主键
     * @return 实例对象
     */
    @InterceptorIgnore(tenantLine = "true")
    MailFolderVo queryById(@Param("folderId") Long folderId);

    /**
     * 通过文件夹id批量查询
     *
     * @param folderIds 文件夹id
     * @return #{@link MailFolderVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailFolderVo> queryByFolderIds(@Param("folderIds") Collection<Long> folderIds);

    /**
     * 查询分页数据
     *
     * @param page      分页对象
     * @param condition 查询条件
     * @return 对象列表
     */
    Page<MailFolderVo> getPage(Page<MailFolderVo> page, @Param("condition") MailFolderReqVo condition);

    /**
     * 文件夹列表
     *
     * @param condition 查询条件
     * @return #{@link MailFolderVo}
     */
    List<MailFolderVo> getList(@Param("condition") MailFolderReqVo condition);

    /**
     * 根据邮箱账户ID查询文件夹列表
     *
     * @param accountId 邮箱账户ID
     * @return 文件夹列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailFolderVo> getByAccountId(@Param("accountId") Long accountId);

    /**
     * 根据邮箱账户ID查询文件夹列表
     *
     * @param accountId 邮箱账户ID
     * @return 文件夹列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailFolderInfo> getFolderInfoByAccountId(@Param("accountId") Long accountId);

    /**
     * 查询组织下所有未删除的文件夹
     *
     * @param orgId 组织ID
     * @return 文件夹列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailFolderVo> getAllFolderByOrgId(@Param("orgId") Long orgId);

    /**
     * 更新文件夹同步信息
     *
     * @param folderId    文件夹ID
     * @param lastSyncUid 最后同步UID
     * @return 更新结果
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateSyncInfo(@Param("folderId") Long folderId, @Param("lastSyncUid") String lastSyncUid);


    /**
     * 批量更新文件夹信息
     *
     * @param folderInfoList 文件夹信息列表
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateBatchById(@Param("list") List<MailFolderInfo> folderInfoList);

    /**
     * 批量删除文件夹信息
     *
     * @param folderIds 文件夹ID列表
     */
    @InterceptorIgnore(tenantLine = "true")
    void deleteByIds(@Param("folderIds") Set<Long> folderIds);

    /**
     * 批量更新文件夹同步信息
     *
     * @param folderInfoList 文件夹信息列表
     */
    @InterceptorIgnore(tenantLine = "true")
    void batchInsert(@Param("folders") Collection<MailFolderInfo> folderInfoList);

    /**
     * 获取文件夹同步信息
     *
     * @param folderId 文件夹ID
     * @return 文件夹同步信息
     */
    @InterceptorIgnore(tenantLine = "true")
    Long getLastSyncUid(@Param("folderId") Long folderId);

    /**
     * 批量更新文件夹同步信息
     *
     * @param updateUidFolders 文件夹信息列表
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateLastSyncUid(@Param("list") List<MailFolderInfo> updateUidFolders);


    /**
     * 批量更新文件夹同步时间
     *
     * @param folderId     文件夹ID
     * @param lastSyncTime 最后同步时间
     * @return 更新结果
     */
    @InterceptorIgnore(tenantLine = "true")
    @Retryable(value = {MySQLTransactionRollbackException.class}, backoff = @Backoff(delay = 100))
    int updateSyncTime(@Param("folderId") Long folderId, @Param("lastSyncTime") Date lastSyncTime);
}
