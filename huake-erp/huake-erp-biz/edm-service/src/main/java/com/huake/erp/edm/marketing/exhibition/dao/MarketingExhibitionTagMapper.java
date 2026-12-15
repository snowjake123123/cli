package com.huake.erp.edm.marketing.exhibition.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionTag;
import com.huake.erp.model.edm.vo.marketing.exhibition.dto.MarketingExhibitionTagUsedDto;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagRelationListReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagListRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagRelationItemRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 展会标签 Mapper。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Mapper
public interface MarketingExhibitionTagMapper extends JhBaseMapper<MarketingExhibitionTag> {

    /**
     * 查询当前组织标签。
     *
     * @param tenantId 租户 ID
     * @param orgId    组织 ID
     * @return 标签列表
     */
    List<MarketingExhibitionTagListRespVo> listOrgTags(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId);

    /**
     * 查询展会列表展示标签。
     *
     * @param exhibitionIds 展会 ID 集合
     * @param tenantId      租户 ID
     * @param orgId         组织 ID
     * @return 标签列表
     */
    List<MarketingExhibitionTagRespVo> listDisplayTagsByExhibitionIds(@Param("exhibitionIds") List<Long> exhibitionIds,
                                                                       @Param("tenantId") Long tenantId,
                                                                       @Param("orgId") Long orgId);

    /**
     * 查询标签关系弹窗候选标签。
     *
     * @param reqVo    查询条件
     * @param tenantId 租户 ID
     * @param orgId    组织 ID
     * @return 候选标签
     */
    List<MarketingExhibitionTagRelationItemRespVo> listRelationTags(
            @Param("reqVo") MarketingExhibitionTagRelationListReqVo reqVo,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId);

    /**
     * 查询标签使用数量。
     *
     * @param tagIds   标签 ID 集合
     * @param tenantId 租户 ID
     * @param orgId    组织 ID
     * @return 使用数量
     */
    List<MarketingExhibitionTagUsedDto> countUsedByTagIds(@Param("tagIds") List<Long> tagIds,
                                                          @Param("tenantId") Long tenantId,
                                                          @Param("orgId") Long orgId);

    /**
     * 查询标签使用示例展会名。
     *
     * @param tagId    标签 ID
     * @param tenantId 租户 ID
     * @param orgId    组织 ID
     * @return 展会名称
     */
    List<String> listExampleExhibitionNames(@Param("tagId") Long tagId,
                                            @Param("tenantId") Long tenantId,
                                            @Param("orgId") Long orgId);

    /**
     * 恢复当前组织下同名已删除标签。
     *
     * @param tenantId 租户 ID
     * @param orgId    组织 ID
     * @param tagName  标签名称
     * @param color    标签颜色
     * @return 更新行数
     */
    int restoreOrgTagByName(@Param("tenantId") Long tenantId,
                            @Param("orgId") Long orgId,
                            @Param("tagName") String tagName,
                            @Param("color") String color);
}
