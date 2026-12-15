package com.huake.erp.base.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Param;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * 久火基本mapper
 *
 * @param <T> 泛型实体对象
 * @author Liuzy
 * @since 2023-02-22
 */
public interface JhBaseMapper<T> extends BaseMapper<T> {


    /**
     * 根据 ID 查询
     *
     * @param id 主键ID
     */
    @InterceptorIgnore(tenantLine = "true")
    T selectById(Serializable id);


    /**
     * 查询（根据ID 批量查询）
     *
     * @param idList 主键ID列表(不能为 null 以及 empty)
     */
    @Override
    @InterceptorIgnore(tenantLine = "true")
    List<T> selectByIds(@Param(Constants.COLL) Collection<? extends Serializable> idList);

    /**
     * 根据 ID 删除
     *
     * @param id 主键ID
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteById(Serializable id);

    /**
     * 根据实体(ID)删除
     *
     * @param entity 实体对象
     * @since 3.4.4
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteById(T entity);

    /**
     * 根据 ID 修改
     *
     * @param entity 实体对象
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateById(@Param(Constants.ENTITY) T entity);


    /**
     * 启用|停用
     *
     * @param idList     需要启用|禁用的数据对象
     * @param status     状态
     * @param statusName 状态字段名
     * @return int 数据库中执行的记录
     */
    int enableOrDisable(@Param(Constants.COLL) Collection<Long> idList, @Param("status") Integer status,
                        @Param("statusName") String statusName);

    /**
     * 批量逻辑删除
     *
     * @param idList 主键ids
     * @return 逻辑删除的数量
     */
    @InterceptorIgnore(tenantLine = "true")
    int logicBatchDelete(@Param(Constants.COLL) Collection<Long> idList);

    /**
     * 批量物理删除
     *
     * @param idList 主键ids
     * @return 物理删除的数量
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalBatchDelete(@Param(Constants.COLL) Collection<Long> idList);

    void insertBatchSomeColumn(List<T> entityList);
}
