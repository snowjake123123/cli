package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.EdmMailTemplateTag;
import com.huake.erp.model.edm.vo.EdmTemplateTagVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮件营销模板-标签
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Mapper
public interface EdmMailTemplateTagMapper extends BaseMapper<EdmMailTemplateTag> {


    /**
     * 根据模板ID删除标签
     *
     * @param templateId 模板ID
     */
    int deleteTagByTemplateId(@Param("templateId") Long templateId);

    /**
     * 查询模板标签
     *
     * @param templateIds 模板ID
     * @return 模板标签
     */
    List<EdmTemplateTagVo> getTagListByTemplateIds(@Param("templateIds") List<Long> templateIds);


    void deleteTagByTagIds(@Param("tagIds") List<Long> tagIds, @Param("orgId") Long orgId);
}

