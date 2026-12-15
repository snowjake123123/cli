package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeArchive;
import com.huake.erp.hr.vo.req.HrEmployeeFileSelectReqVo;
import com.huake.erp.hr.vo.req.HrGradeArchiveReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileSelectRespVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveLevelInfo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveLevelVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveRespVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveTimelineVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 职级档案主表 Mapper
 *
 * @author lwk
 * @since 2026-06-24
 */
@Mapper
public interface HrGradeArchiveMapper extends BaseMapper<HrGradeArchive> {

    @AccessControl()
    Page<HrGradeArchiveRespVo> getPage(Page<HrGradeArchiveRespVo> page, @Param("reqVo") HrGradeArchiveReqVo reqVo);

    List<HrGradeArchiveLevelInfo> selectLevelsByArchiveIds(@Param("archiveIds") List<Long> archiveIds);

    @AccessControl()
    Page<DownListVo> funnelCreateBy(Page<DownListVo> page, @Param("reqVo") HrGradeArchiveReqVo reqVo);

    @AccessControl()
    Page<DownListVo> funnelUpdateBy(Page<DownListVo> page, @Param("reqVo") HrGradeArchiveReqVo reqVo);

    @AccessControl()
    Page<DownListVo> funnelDept(Page<DownListVo> page, @Param("reqVo") HrGradeArchiveReqVo reqVo);

    @AccessControl()
    Page<DownListVo> funnelPost(Page<DownListVo> page, @Param("reqVo") HrGradeArchiveReqVo reqVo);

    List<HrGradeArchiveLevelVo> getDetailByArchiveId(@Param("archiveId") Long archiveId);

    HrGradeArchiveDetailRespVo getArchiveInfo(@Param("archiveId") Long archiveId, @Param("orgId") Long orgId);

    @AccessControl()
    List<HrGradeArchiveDetailRespVo> listEmployeesWithArchive(@Param("reqVo") PermissionParamVo reqVo, @Param("orgId") Long orgId);

    List<HrEmployeeFileSelectRespVo> selectEmployeesWithoutArchive(@Param("reqVo") HrEmployeeFileSelectReqVo reqVo);

    /**
     * 从职级变更表查询职级动态时间线
     *
     * @param archiveId 档案ID
     * @return 职级变更时间线列表
     */
    List<HrGradeArchiveTimelineVo> getLevelChangeTimeline(@Param("archiveId") Long archiveId);

    /**
     * 根据员工ID查询最新的职级生效日期
     *
     * @param employeeId 员工ID
     * @return 最新生效日期，无档案返回null
     */
    Date getLatestEffectiveDateByEmployeeId(@Param("employeeId") Long employeeId, @Param("levelId") Long currentLevelId);

    /**
     * 根据权限VO查询是否为全景权限
     *
     * @param permissionVo 权限VO
     * @return 是否为全景权限
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
