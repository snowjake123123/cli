package com.huake.erp.form.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.form.entity.SysCustomFormApply;
import com.huake.erp.form.vo.req.SysCustomFormApplyPageReqVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyPageRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyPreparedByFunnelRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyFormNodeRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormUsageStatRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
/**
 * 自定义表单申请数据访问层接口
 *
 * @author 杨海生
 * @since 2026-03-12
 */

@Mapper
public interface SysCustomFormApplyMapper extends BaseMapper<SysCustomFormApply> {

    @DataScope(tableAlias = {"a"}, tableColumn = {"prepared_by"})
    Page<SysCustomFormApplyPageRespVo> page(@Param("page") Page<SysCustomFormApplyPageRespVo> page,
                                            @Param("record") SysCustomFormApplyPageReqVo reqVo,
                                            @Param("orgId") Long orgId);

    @DataScope(tableAlias = {"a"}, tableColumn = {"prepared_by"})
    Page<SysCustomFormApplyPreparedByFunnelRespVo> preparedByFunnel(
            @Param("page") Page<SysCustomFormApplyPreparedByFunnelRespVo> page,
            @Param("record") SysCustomFormApplyPageReqVo reqVo,
            @Param("orgId") Long orgId);

    List<SysCustomFormApplyFormNodeRespVo> recentFormNodes(@Param("orgId") Long orgId,
                                                                @Param("userId") Long userId,
                                                                @Param("startTime") Date startTime,
                                                                @Param("formIds") List<Long> formIds);

    List<SysCustomFormUsageStatRespVo> listFormUsageStats(@Param("orgId") Long orgId,
                                                          @Param("userId") Long userId,
                                                          @Param("formIds") List<Long> formIds);

    /**
     * 校验是否是全景权限
     *
     * @param permissionVo 权限校验VO
     * @return 是否是全景权限
     */
    @DataScope(tableAlias = {"a"}, tableColumn = {"prepared_by"})
    boolean isPanoramaPermission(@Param("record") BizOrderPermissionVo permissionVo);
}
