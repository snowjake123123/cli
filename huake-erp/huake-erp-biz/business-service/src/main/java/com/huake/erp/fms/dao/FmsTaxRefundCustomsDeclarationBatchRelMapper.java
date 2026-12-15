package com.huake.erp.fms.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclarationBatchRel;
import com.huake.erp.fms.customs.vo.resp.CustomsRelatedDocumentRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 电子报关单与退税申报批次关联表数据访问层。
 *
 * @author sunxk
 * @since 2026-09-16
 */
@Mapper
public interface FmsTaxRefundCustomsDeclarationBatchRelMapper extends JhBaseMapper<FmsTaxRefundCustomsDeclarationBatchRel> {

    /**
     * 按报关单ID批量查询申报批次关联，结果形状对齐 {@code toSimpleDocuments} 的入参。
     *
     * @param orgId          组织ID
     * @param declarationIds 报关单主表ID集合
     * @return 关联视图集合，按报关单ID、批次号升序
     */
    List<CustomsRelatedDocumentRespVo> selectByDeclarationIds(@Param("orgId") Long orgId,
                                                              @Param("declarationIds") List<Long> declarationIds);

    /**
     * 按报关单ID物理删除申报批次关联（整表重建用）。
     * <p>不可使用 MyBatis-Plus 的逻辑删除：唯一键包含 delete_flag，
     * 逻辑删除后再插入同键记录会触发 Duplicate entry。</p>
     *
     * @param orgId          组织ID
     * @param declarationIds 报关单主表ID集合
     * @return 影响行数
     */
    int deleteByDeclarationIds(@Param("orgId") Long orgId,
                               @Param("declarationIds") List<Long> declarationIds);

    /**
     * 批量插入申报批次关联（多值 insert，审计字段由调用方填充）
     *
     * @param list 关联集合
     * @return 影响行数
     */
    int insertBatch(@Param("list") List<FmsTaxRefundCustomsDeclarationBatchRel> list);
}
