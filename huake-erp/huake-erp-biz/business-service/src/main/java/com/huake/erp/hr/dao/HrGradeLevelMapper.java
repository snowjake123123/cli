package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.vo.req.HrGradeLevelListReqVo;
import com.huake.erp.hr.vo.req.HrGradeLevelReqVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveLevelVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HrGradeLevelMapper extends BaseMapper<HrGradeLevel> {

    Page<HrGradeLevelRespVo> getPage(Page<HrGradeLevelRespVo> page, @Param("reqVo") HrGradeLevelReqVo reqVo);

    Page<DownListVo> funnelCreateBy(Page<DownListVo> page, @Param("reqVo") HrGradeLevelReqVo reqVo);

    List<HrGradeLevelRespVo> getList(@Param("reqVo") HrGradeLevelListReqVo reqVo);

    List<Long> selectLevelIds(@Param("reqVo") HrGradeLevelReqVo reqVo);

    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("batch") List<HrGradeLevel> batch);

    void updateChannelMark(@Param("channelId") Long channelId, @Param("newMark") String newMark);

    /**
     * 根据职级ID查询职级信息及通道类别
     *
     * @param levelId 职级ID
     * @return 职级档案关联的职级标准信息
     */
    HrGradeArchiveLevelVo getArchiveLevelVoByLevelId(@Param("levelId") Long levelId);

    /**
     * 查询指定通道代码下的所有职级（忽略租户）
     *
     * @param channelMarks 通道代码列表（如 T、M、H、P）
     * @return 职级列表（含orgId）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<HrGradeLevel> listByChannelMarks(@Param("channelMarks") List<String> channelMarks);
}
