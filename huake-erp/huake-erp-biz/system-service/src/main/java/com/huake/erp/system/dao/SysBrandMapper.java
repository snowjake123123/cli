package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysBrand;
import com.huake.erp.model.system.vo.req.SysBrandReqVo;
import com.huake.erp.model.system.vo.resp.SysBrandDetailVo;
import com.huake.erp.model.system.vo.resp.SysBrandPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 品牌信息表(SysBrand)表数据库访问层
 *
 * @author kimi
 * @since 2022-11-16
 */
@Mapper
public interface SysBrandMapper extends JhBaseMapper<SysBrand> {

    /**
     * 品牌列表分页
     *
     * @param page       分页对象
     * @param brandReqVo 筛选条件
     * @return 查询结果
     */
    Page<SysBrandPageVo> selectBrandList(Page<SysBrandPageVo> page, @Param("brand") SysBrandReqVo brandReqVo);

    /**
     * 品牌列表全部
     *
     * @param brandReqVo 筛选条件
     * @return 查询结果
     */
    List<SysBrandPageVo> selectBrandList(@Param("brand") SysBrandReqVo brandReqVo);

    /**
     * 批量逻辑删除
     *
     * @param idList 主键集合
     * @return 影响行数
     */
    int delete(@Param("brandIds") List<Long> idList);


    /**
     * 查询单个
     *
     * @param brandId 品牌id
     * @return 查询结果
     */
    SysBrandDetailVo getBrandById(@Param("brandId") Long brandId, @Param("orgId") Long orgId);
}

