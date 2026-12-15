package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.edm.entity.EdmTag;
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
public interface EdmTagMapper extends JhBaseMapper<EdmTag> {


    Page<EdmTag> getPage(Page<EdmTag> page, @Param("condition") PageVO searchVo);

    Integer getMaxSort(@Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<EdmTag> queryBuildInTag();


}

