package com.huake.erp.co.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.co.entity.CoTaskTagReference;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮件营销标签
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Mapper
public interface CoTaskTagReferenceMapper extends JhBaseMapper<CoTaskTagReference> {

    void deleteTagByTagIds(@Param("tagIds") List<Long> tagIds, @Param("orgId") Long orgId);

    int saveAll(@Param("coTaskTagReferences") List<CoTaskTagReference> coTaskTagReferences);

    void deleteTagByTaskIds(@Param("taskIds") List<Long> taskIds, @Param("orgId") Long orgId);
}
