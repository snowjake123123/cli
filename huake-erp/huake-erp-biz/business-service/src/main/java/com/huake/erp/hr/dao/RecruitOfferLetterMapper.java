package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.recruit.RecruitOfferLetter;
import com.huake.erp.hr.vo.req.recruit.RecruitOfferLetterReqVo;
import com.huake.erp.hr.vo.resp.RecruitOfferLetterForOnboardVo;
import com.huake.erp.hr.vo.resp.recruit.RecruitOfferLetterPageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-27
 */
@Mapper
public interface RecruitOfferLetterMapper extends BaseMapper<RecruitOfferLetter> {

    @DataScope(tableAlias = "rol", tableColumn = "create_by")
    Page<RecruitOfferLetterPageVo> findList(Page<RecruitOfferLetterPageVo> page,
                                            @Param("reqVo") RecruitOfferLetterReqVo reqVo);

    @DataScope(tableAlias = "rol", tableColumn = "create_by")
    List<DownListVo> listPostCategory(@Param("orgId") Long orgId, @Param("paramVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = "rol", tableColumn = "create_by")
    List<DownListVo> listDeptCategory(@Param("orgId") Long orgId, @Param("paramVo") PermissionParamVo permissionParamVo);

    @DataScope(tableAlias = "rol", tableColumn = "create_by")
    List<String> postFunnel(@Param("reqVo") RecruitOfferLetterReqVo reqVo);

    List<RecruitOfferLetterForOnboardVo> getSendOfferListForOnboard(@Param("orgId") Long orgId,
                                                                    @Param("keyword")String keyword);

    @DataScope(tableAlias = "rol", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
