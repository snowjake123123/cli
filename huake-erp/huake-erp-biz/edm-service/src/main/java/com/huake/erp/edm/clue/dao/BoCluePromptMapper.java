package com.huake.erp.edm.clue.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.bo.entity.BoCluePrompt;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author: rex
 * @Description: 线索快捷提示语表 Dao
 * @Date: 2025-03-05
 */
@Mapper
public interface BoCluePromptMapper extends BaseMapper<BoCluePrompt> {

    void insertBatch(@Param("list") List<BoCluePrompt> list);

    BoCluePrompt selectDefaultPrompt(@Param("userId") Long userId, @Param("orgId") Long orgId);
}
