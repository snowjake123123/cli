package com.huake.erp.edm.marketing.exhibition.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionOption;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionOptionListReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionOptionRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 展会公共选项 Mapper。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Mapper
public interface MarketingExhibitionOptionMapper extends JhBaseMapper<MarketingExhibitionOption> {

    /**
     * 分页查询展会公共选项。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 公共选项分页
     */
    Page<MarketingExhibitionOptionRespVo> findPage(Page<MarketingExhibitionOptionRespVo> page,
                                                   @Param("reqVo") MarketingExhibitionOptionListReqVo reqVo);

    /**
     * 按类型和名称恢复已逻辑删除的公共选项。
     *
     * @param optionType 选项类型
     * @param optionName 选项名称
     * @return 更新行数
     */
    int restoreByTypeName(@Param("optionType") Integer optionType, @Param("optionName") String optionName);
}
