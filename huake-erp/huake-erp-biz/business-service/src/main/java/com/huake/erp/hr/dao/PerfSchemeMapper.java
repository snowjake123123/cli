package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.PerfIndicatorCategory;
import com.huake.erp.hr.entity.scheme.PerfSchemeBase;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeDownListReqVo;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeReqVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeCategoryRespVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeDeptPostVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeItemRespVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemePageVo;
import com.huake.erp.hr.vo.resp.scheme.SchemeCyclePersonnelInfo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Mapper
public interface PerfSchemeMapper extends BaseMapper<PerfSchemeBase> {

    /**
     * 分页查询
     *
     * @param reqVo 查询参数实体类
     * @return 分页列表数据
     */
    Page<PerfSchemePageVo> findList(Page<PerfSchemePageVo> page, @Param("reqVo") PerfSchemeReqVo reqVo);

    @AccessControl(post = true, dept = true)
    Page<PerfSchemeItemRespVo> pullDownItemList(Page<PerfSchemeItemRespVo> page,
                                                @Param("reqVo") PerfSchemeDownListReqVo reqVo,
                                                @Param("paramVo") PermissionParamVo paramVo);

    /**
     * 获取所有待分发的方案
     *
     * @return 方案集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PerfSchemeBase> getDistributeData();

    @InterceptorIgnore(tenantLine = "true")
    void updateDistributeStatus(@Param("schemeIds") Set<Long> schemeIds);

    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateReviewStatus(@Param("ids") List<Long> ids, @Param("appealStatus") Integer appealStatus);

    /**
     * 根据方案id集合查询方案集合
     *
     * @param schemeIds 方案id集合
     * @return 考核方案
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PerfSchemeBase> selectBaseByIds(@Param("schemeIds") Set<Long> schemeIds);

    @AccessControl(post = true, dept = true)
    Page<PerfSchemeItemRespVo> kpiDownList(Page<PerfSchemeItemRespVo> page,
                                           @Param("reqVo") PerfSchemeDownListReqVo reqVo);

    List<PerfIndicatorCategory> categoryFunnel(@Param("authUserIds") List<Long> authUserIds,
                                               @Param("reqVo") PerfSchemeDownListReqVo reqVo);

    List<PerfSchemeCategoryRespVo> categoryByDept(@Param("reqVo") PerfSchemeReqVo reqVo);

    long getDataTotal(@Param("reqVo") PerfSchemeReqVo reqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<PerfSchemeDeptPostVo> listDeptAndPostByUserIds(@Param("authIds") Set<Long> authScopeUserIds);

    void updateAllHistorical();

    @InterceptorIgnore(tenantLine = "true")
    List<PerfSchemeBase> getAll();

    /**
     * 获取未下发的方案信息
     *
     * @param orgId 组织id
     * @return 未下发的方案
     */
    List<PerfSchemeBase> selectUndistributedScheme(@Param("orgId") Long orgId);

    List<SchemeCyclePersonnelInfo> schemeSettingVerify(@Param("cycleType") Integer cycleType,
                                                       @Param("cycleTime") Date cycleTime,
                                                       @Param("userIds") List<Long> userIds,
                                                       @Param("orgId") Long orgId);

    boolean isPanoramaPermission(@Param("reqVo") PerfSchemeReqVo reqVo);
}
