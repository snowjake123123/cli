package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoDocument;
import com.huake.erp.co.vo.req.CoDocumentPageSelVo;
import com.huake.erp.co.vo.resp.CoDocumentPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 文档表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Mapper
public interface CoDocumentMapper extends BaseMapper<CoDocument> {

    /**
     * 文档-分页
     *
     * @param page      分页参数
     * @param pageSelVo 搜索条件
     * @return 分页数据
     */
    Page<CoDocumentPageRespVo> page(
            @Param("page") Page<CoDocumentPageRespVo> page,
            @Param("selVo") CoDocumentPageSelVo pageSelVo);

    /**
     * 根据文档id集合获取分类信息
     *
     * @param documentIds 文档集合
     * @return 文档和类目的关系信息
     */
    List<CoDocumentPageRespVo> selectCategoryByDocumentIds(@Param("documentIds") List<Long> documentIds);

    /**
     * 获取详情
     *
     * @param documentId 文档id
     * @return 文档详情
     */
    List<CoDocumentPageRespVo> detailInfo(@Param("documentId") Long documentId);

    /**
     * 判断是否有权限查看
     *
     * @param pageSelVo 查询条件
     * @return 是否存在权限
     */
    boolean isPanoramaPermission(@Param("selVo") CoDocumentPageSelVo pageSelVo);
}
