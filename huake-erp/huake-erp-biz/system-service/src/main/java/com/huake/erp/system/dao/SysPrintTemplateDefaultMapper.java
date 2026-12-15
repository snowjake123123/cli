package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysPrintTemplateDefault;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 打印模板表默认模板信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-06-10
 */
@Mapper
public interface SysPrintTemplateDefaultMapper extends BaseMapper<SysPrintTemplateDefault> {

    /**
     * 查询默认模板
     *
     * @param req 条件
     * @return entity list
     */
    List<SysPrintTemplateDefault> templateList(@Param("req") SysPrintTemplateDefault req,
                                               @Param("billIds") List<Long> billId,
                                               @Param("templateTypeList") List<Integer> templateTypeList);

}
