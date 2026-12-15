package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.BizOaAnnouncement;
import com.huake.erp.business.vo.resp.BizOaAnnouncementDetailVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementPageReqVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementPageRespVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 行政-通知公告 数据访问层
 *
 * @author huake
 * @since 2026-08-17
 */
@Mapper
public interface BizOaAnnouncementMapper extends JhBaseMapper<BizOaAnnouncement> {

    /**
     * 公告分页查询（创建人数据权限范围内的全部状态，并补充当前用户已发布接收人快照命中的公告）
     *
     * @param page  分页
     * @param reqVo 查询参数
     * @return 分页结果
     */
    @DataScope(tableAlias = "t", tableColumn = "create_by", isSubLastQuota = true)
    Page<BizOaAnnouncementPageRespVo> findList(Page<BizOaAnnouncementPageRespVo> page,
                                               @Param("reqVo") BizOaAnnouncementPageReqVo reqVo);

    /**
     * 公告分页查询（管理视图：全部状态；或接收人视图：仅可见）
     *
     * @param page  分页
     * @param reqVo 查询参数
     * @return 分页结果
     */
    Page<BizOaAnnouncementPageRespVo> visiblePage(Page<BizOaAnnouncementPageRespVo> page,
                                                  @Param("reqVo") BizOaAnnouncementPageReqVo reqVo);

    /**
     * 公告分页查询（管理视图：全部状态；或接收人视图：仅可见）
     *
     * @param page  分页
     * @param reqVo 查询参数
     * @return 分页结果
     */
    Page<BizOaAnnouncementPageRespVo> visiblePageApp(Page<BizOaAnnouncementPageRespVo> page,
                                                     @Param("reqVo") BizOaAnnouncementPageReqVo reqVo);

    /**
     * 公告详情
     *
     * @param announcementId 公告ID
     * @param userId         当前用户ID(用于当前用户已读判断，可空)
     * @return 详情
     */
    BizOaAnnouncementDetailVo detail(@Param("announcementId") Long announcementId,
                                     @Param("userId") Long userId);

    /**
     * 全体人员（按组织）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> selectAllOrgUsers(@Param("orgId") Long orgId);

    /**
     * 按部门查用户
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> selectUsersByDeptIds(@Param("deptIds") List<Long> deptIds, @Param("orgId") Long orgId);

    /**
     * 按用户ID查用户
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> selectUsersByUserIds(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId);

    /**
     * 按角色ID查用户
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> selectUsersByRoleIds(@Param("roleIds") List<Long> roleIds,
                                       @Param("tenantId") Long tenantId,
                                       @Param("orgId") Long orgId);

    /**
     * 工作台未读公告数
     *
     * @param userId 当前用户ID
     * @return 未读条数
     */
    Long countUnread(@Param("userId") Long userId);

    /**
     * 校验公告范围引用的部门是否全部有效。
     */
    int countValidDeptIds(@Param("deptIds") List<Long> deptIds, @Param("orgId") Long orgId);

    /**
     * 校验公告范围引用的角色是否全部有效。
     */
    int countValidRoleIds(@Param("roleIds") List<Long> roleIds, @Param("orgId") Long orgId);

    /**
     * 查询已到发布时间的待发布公告ID（用于定时任务到点发布）
     *
     * @param now 当前时间
     * @return 待发布公告ID列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectPendingTimedIds(@Param("now") Date now);

    /**
     * 查询回收站中已超过保留期的记录ID（用于30天物理清理）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectRecycleExpiredIds(@Param("days") int days);

    /**
     * 物理删除主表记录（回收站满期清理）
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteByIds(@Param("ids") List<Long> ids);


    @InterceptorIgnore(tenantLine = "true")
    BizOaAnnouncement queryById(Long id);

    /**
     * 定时任务发布公告，显式更新避免依赖当前登录用户和自动填充上下文。
     */
    @InterceptorIgnore(tenantLine = "true")
    int publishByScheduler(@Param("announcementId") Long announcementId,
                           @Param("expectedVersion") Integer expectedVersion,
                           @Param("publishVersion") Integer publishVersion,
                           @Param("publishTime") Date publishTime,
                           @Param("validStartTime") Date validStartTime,
                           @Param("auditTime") Date auditTime);

    Page<UserIdName> funnelCreator(Page<UserIdName> page, @Param("reqVo") BizOaAnnouncementPageReqVo reqVo);
}
