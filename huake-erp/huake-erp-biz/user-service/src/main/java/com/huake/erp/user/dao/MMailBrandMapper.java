package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.user.entity.MMailBrand;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮箱品牌内置(MailBrand)表数据库访问层
 *
 * @author Kimi
 * @since 2023-09-02
 */
@Mapper
public interface MMailBrandMapper extends BaseMapper<MMailBrand> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    MMailBrand queryById(Long id);

    /**
     * 查询分页数据
     *
     * @param page      分页对象
     * @param condition 查询条件
     * @return 对象列表
     */
    Page<MMailBrand> getPage(Page<MMailBrand> page, @Param("condition") PageVO condition);

    /**
     * 查询分页数据
     *
     * @param condition 查询条件
     * @return 对象列表
     */
    List<MMailBrand> getList(@Param("condition") KeywordVo condition);

    /**
     * 查询重复行
     *
     * @param brandName 品牌名称
     * @param id        品牌id
     * @return 重复的行数
     */
    long getNameCount(@Param("brandName") String brandName, @Param("id") Long id);


}

