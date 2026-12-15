package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroup;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentUpdateParcelGroup;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 报关单证 报关要素表数据库访问层
 *
 * @author jiangzc
 * @since 2023-12-25
 */
@Mapper
public interface WmsDeclarationDocumentsParcelGroupMapper extends BaseMapper<WmsDeclarationDocumentsParcelGroup> {


    List<WmsDeclarationDocumentUpdateParcelGroup> findParcelGroupsByDocumentIds(@Param("documentIds") List<Long> documentIds);

    List<WmsDeclarationDocumentUpdateParcelGroup> findParcelGroupsByDocumentIdsAndMergedStatus(@Param("documentIds") List<Long> documentIds,
                                                                                               @Param("productMergedStatus") Boolean productMergedStatus);
}
