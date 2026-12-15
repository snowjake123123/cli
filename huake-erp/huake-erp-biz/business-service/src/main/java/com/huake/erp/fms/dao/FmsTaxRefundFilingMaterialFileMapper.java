package com.huake.erp.fms.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterialFile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 退税备案库资料文件数据访问层。
 *
 * <p>自定义 SQL 统一维护在同名 XML：{@code dao/mapper/FmsTaxRefundFilingMaterialFileMapper.xml}，
 * 接口只保留方法签名；{@code @Param} 名称须与 XML 中 {@code #{}} 占位符保持一致。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Mapper
public interface FmsTaxRefundFilingMaterialFileMapper extends JhBaseMapper<FmsTaxRefundFilingMaterialFile> {

    Long selectDuplicateFileId(@Param("orgId") Long orgId, @Param("materialId") Long materialId,
                               @Param("fileHash") String fileHash);

    int removeSourceReference(@Param("id") Long id);

    List<FmsTaxRefundFilingMaterialFile> selectRemovedSourceFiles(@Param("orgId") Long orgId, @Param("materialIds") List<Long> materialIds);

    /** 读取整票指定资料类型的人工移除记录，包含原资料行已失效的引用。 */
    List<FmsTaxRefundFilingMaterialFile> selectRemovedFilesByFilingAndType(@Param("orgId") Long orgId,
                                                                          @Param("filingId") Long filingId,
                                                                          @Param("materialType") Integer materialType);

    /** 批量清除已经失效或已由手动匹配恢复的移除标记。 */
    int clearSourceRemovals(@Param("orgId") Long orgId, @Param("ids") List<Long> ids);

    int clearSourceRemoval(@Param("id") Long id);
}
