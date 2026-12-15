package com.huake.erp.user.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.entity.SysOrgAddressee;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 组织收信人信息表(SysOrgAddressee)表数据库访问层
 *
 * @author kimi
 * @since 2022-11-16
 */
@Mapper
public interface SysOrgAddresseeMapper extends JhBaseMapper<SysOrgAddressee> {
    /**
     * 批量插入数据
     *
     * @param orgAddressees 实例对象集合
     * @return 是否成功
     */
    int insertAll(@Param("addresseeList") List<SysOrgAddressee> orgAddressees);
}

