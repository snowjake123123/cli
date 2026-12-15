package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoDocumentCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文档表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Mapper
public interface CoCommonMapper extends BaseMapper<CoDocumentCategory> {

}
