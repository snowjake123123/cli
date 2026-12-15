package com.huake.erp.edm.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.EdmMailAccountObj;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * edm邮箱账号归属表(EdmMailAccountObj)表数据库访问层
 *
 * @author makejava
 * @since 2024-07-04
 */
@Mapper
public interface EdmMailAccountObjMapper extends JhBaseMapper<EdmMailAccountObj> {


    int deleteUserByAccountId(@Param("accountId") Long accountId);
}

