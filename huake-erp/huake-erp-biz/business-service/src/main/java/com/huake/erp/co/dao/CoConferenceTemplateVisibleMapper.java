package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoConferenceTemplateVisible;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 会议参会人关联表 Mapper 接口
 *
 * @author lw
 * @since 2025-03-03
 */
@Mapper
public interface CoConferenceTemplateVisibleMapper extends BaseMapper<CoConferenceTemplateVisible> {

    int saveBatchSql(@Param("list") List<CoConferenceTemplateVisible> visibles);

    List<CoConferenceTemplateVisible> selectListByTemplateIds(@Param("templateIds") List<Long> templateIds,
                                                        @Param("orgId") Long orgId);

    void deleteByTemplateIds(@Param("templateIds") List<Long> templateIds, @Param("orgId") Long orgId);
}
