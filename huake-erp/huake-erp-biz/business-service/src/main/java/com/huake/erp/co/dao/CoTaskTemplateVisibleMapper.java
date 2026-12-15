package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoTaskTemplateVisible;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 任务参与人关联表 Mapper 接口
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Mapper
public interface CoTaskTemplateVisibleMapper extends BaseMapper<CoTaskTemplateVisible> {

    int saveBatchSql(@Param("list") List<CoTaskTemplateVisible> visibles);

    List<CoTaskTemplateVisible> selectListByTemplateIds(@Param("templateIds") List<Long> templateIds,
                                                        @Param("orgId") Long orgId);

    void deleteByTemplateIds(@Param("templateIds") List<Long> templateIds, @Param("orgId") Long orgId);
}
