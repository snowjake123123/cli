package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoConferenceProfile;
import com.huake.erp.co.vo.req.CoConferenceSettingReqVo;
import com.huake.erp.co.vo.resp.CoConferenceTypeVo;
import com.huake.erp.co.vo.resp.CoConferenceVenueVo;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-02
 */
@Mapper
public interface CoConferenceProfileMapper extends BaseMapper<CoConferenceProfile> {

    /**
     * 会议类型分页列表
     *
     * @param page
     * @param reqVo
     * @return
     */
    Page<CoConferenceTypeVo> typePageList(Page<CoConferenceTypeVo> page,
                                          @Param("reqVo") CoConferenceSettingReqVo reqVo);

    /**
     * 会议地点分页列表
     *
     * @param page
     * @param pageVO
     * @return
     */
    Page<CoConferenceVenueVo> venuePageList(Page<CoConferenceVenueVo> page,
                                            @Param("reqVo") CoConferenceSettingReqVo pageVO);

    List<SysUser> typeCreators(@Param("orgId") Long orgId);


    List<SysUser> venueCreators(@Param("orgId") Long orgId);

    List<CoConferenceTypeVo> selectAvailableTypeByOrgId(@Param("orgId") Long orgId);

    List<CoConferenceVenueVo> selectAvailableVenueByOrgId(@Param("orgId") Long orgId);
}
