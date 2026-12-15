package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.EdmMailAccount;
import com.huake.erp.model.edm.vo.EdmMailAccountSearchVo;
import com.huake.erp.model.edm.vo.EdmMailAccountVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * edm邮箱账号表(EdmMailAccount)表数据库访问层
 *
 * @author xiaokang
 * @since 2024-07-02
 */
@Mapper
public interface EdmMailAccountMapper extends JhBaseMapper<EdmMailAccount> {

    /**
     * 通过ID查询单条数据
     *
     * @param accountId 主键
     * @return 实例对象
     */
    @InterceptorIgnore(tenantLine = "true")
    EdmMailAccountVo getEdmMailAccountById(@Param("accountId") Long accountId);

    /**
     * 查询指定行数据
     *
     * @param page     分页对象
     * @param searchVo 查询条件
     * @return 对象列表
     */
    Page<EdmMailAccount> getPage(Page<EdmMailAccount> page, @Param("condition") EdmMailAccountSearchVo searchVo);

    /**
     * 设置默认EDM邮箱账号
     *
     * @param accountId    账号ID
     * @param orgId 组织ID
     */
    int setDefault(@Param("accountId") Long accountId, @Param("orgId") Long orgId);

    /**
     * 查询当前用户可用的edm账号列表
     *
     * @param searchVo 查询条件
     */
    List<EdmMailAccount> getCurrentList(@Param("condition") EdmMailAccountSearchVo searchVo);

    /**
     * 查询edm未删除账号数量
     *
     * @param orgId 组织ID
     * @return 账号数量
     */
    Long selectAccountCount(@Param("orgId") Long orgId);

}


