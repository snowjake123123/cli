package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoPublicDocument;
import com.huake.erp.co.vo.req.CoPublicDocumentReqVo;
import com.huake.erp.co.vo.resp.CoPublicDocumentPageVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 公共文档表(CoPublicDocument)表数据库访问层
 *
 * @author kimi
 * @since 2023-11-21
 */
@Mapper
public interface CoPublicDocumentMapper extends BaseMapper<CoPublicDocument> {

    Page<CoPublicDocumentPageVo> page(Page<CoPublicDocumentPageVo> page,
                                      @Param("selVo") CoPublicDocumentReqVo pageSelVo);

    CoPublicDocumentPageVo detailInfo(@Param("id") Long documentId);

    List<SysUserListVo> creates(@Param("orgId") Long orgId,
                                @Param("categoryIds") List<Long> categoryIds,
                                @Param("docIds") List<Long> docIds);


    List<Long> selectAuthDocIds(@Param("orgId") Long orgId,
                                @Param("userId") Long userId,
                                @Param("categoryIds") List<Long> categoryIds);

    long checkFileName(@Param("orgId") Long orgId,
                       @Param("categoryIds") List<Long> categoryIds,
                       @Param("id") Long id,
                       @Param("name") String name);

    /**
     * 获取权限
     *
     * @param pageSelVo 根据参数获取数据
     * @return 查询到的数据数量
     */
    boolean isPanoramaPermission(@Param("selVo") CoPublicDocumentReqVo pageSelVo);
}
