package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.product.entity.PdHandbook;
import com.huake.erp.product.vo.req.PdHandbookReqVo;
import com.huake.erp.product.vo.req.PdHandbookVo;
import com.huake.erp.product.vo.resp.PdHandbookPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-23
 */
@Mapper
public interface PdHandbookMapper extends BaseMapper<PdHandbook> {

    /**
     * 分页查询
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 分页结果
     */
    Page<PdHandbookPageVo> listPage(Page<PdHandbookPageVo> page, @Param("reqVo") PdHandbookReqVo reqVo);

    /**
     * 根据分类id查询手册数量
     *
     * @param categoryId 分类id
     * @param authIds    当前被授权的手册id
     * @return 数量
     */
    long selectCountByCategoryId(@Param("categoryId") Long categoryId, @Param("authIds") List<Long> authIds);

    /**
     * 校验文件重名
     *
     * @param handbookVo 文件名
     * @param orgId      组织id
     * @param id         手册id
     * @return 重名数据个数
     */
    Long verifyHbFileName(@Param("handbookVo") PdHandbookVo handbookVo,
                          @Param("orgId") Long orgId, @Param("id") Long id);

    /**
     * 根据分类id集合获取分类下所有变更过权限的产品手册集合
     *
     * @param categoryIds 分类id集合
     * @param orgId       组织id
     * @return 产品手册id集合
     */
    List<PdHandbook> listAlteredHandbookByCategoryIds(@Param("categoryIds") List<Long> categoryIds,
                                                      @Param("orgId") Long orgId);
}
