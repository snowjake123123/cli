package com.huake.erp.edm.clue.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.bo.entity.BoClueContactTypeValue;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author: rex
 * @Description: 联系人联系方式字段值关联表 Dao
 * @Date: 2025-03-06
 */
@Mapper
public interface BoClueContactTypeValueMapper extends BaseMapper<BoClueContactTypeValue> {

    void insertBatch(@Param("contactTypeList")  List<BoClueContactTypeValue> contactTypeList);

    void deleteByClueIds(@Param("clueIds") List<Long> clueIds);
}
