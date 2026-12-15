package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.co.entity.CoTaskTag;
import com.huake.erp.co.vo.req.task.CoTaskTagReferenceVo;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.model.base.vo.PageVO;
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
public interface CoTaskTagMapper extends JhBaseMapper<CoTaskTag> {


    Page<CoTaskTag> getPage(Page<CoTaskTag> page, @Param("condition") PageVO searchVo);

    Integer getMaxSort(@Param("orgId") Long defaultOrgId);
    @InterceptorIgnore(tenantLine = "true")
    List<CoTaskTagReferenceVo> getTagByTaskIds(@Param("taskIds") List<Long> taskIds);

    List<CoTaskTag> selectTaskTagList(@Param("condition") KeywordVo searchVo);
}

