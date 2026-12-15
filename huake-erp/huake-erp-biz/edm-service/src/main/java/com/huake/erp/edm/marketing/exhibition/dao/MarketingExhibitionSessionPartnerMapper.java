package com.huake.erp.edm.marketing.exhibition.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionSessionPartner;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionPartnerRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 展会届次合作方 Mapper。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Mapper
public interface MarketingExhibitionSessionPartnerMapper extends JhBaseMapper<MarketingExhibitionSessionPartner> {

    /**
     * 查询届次合作方列表。
     *
     * @param sessionId 届次 ID
     * @return 合作方列表
     */
    List<MarketingExhibitionSessionPartnerRespVo> listBySessionId(@Param("sessionId") Long sessionId);
}
