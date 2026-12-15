package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.recruit.RecruitTalentFile;
import com.huake.erp.hr.vo.req.recruit.RecruitTalentFileReqVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitTalentFilePageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.PostIdName;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-25
 */
@Mapper
public interface RecruitTalentFileMapper extends BaseMapper<RecruitTalentFile> {

    @DataScope(tableAlias = "rtf", tableColumn = "create_by")
    Page<RecruitTalentFilePageVo> findList(Page<RecruitTalentFilePageVo> page,
                                           @Param("reqVo") RecruitTalentFileReqVo reqVo);

    @DataScope(tableAlias = "rtf", tableColumn = "create_by")
    List<PostIdName> postFunnel(@Param("reqVo") RecruitTalentFileReqVo reqVo);

    @DataScope(tableAlias = "rtf", tableColumn = "create_by")
    List<SysUser> creatorFunnel(@Param("reqVo") RecruitTalentFileReqVo reqVo);

    @DataScope(tableAlias = "rtf", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
