package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductSpuRecommendDetailRespVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 采购询价单推荐产品SPU信息表(InqPurInquiryProductSpuRecommend)表实体类(InqPurInquiryProductSpuRecommend)表数据库访问层
 *
 * @author kimi
 * @since 2026-01-07
 */
@Mapper
public interface InqPurInquiryProductSpuRecommendMapper extends BaseMapper<InqPurInquiryProductSpuRecommend> {

    /**
     * 检查当前询价单推荐产品中是否存在重复产品
     *
     * @param inquiryId   采购询价单ID
     * @param excludeId   排除的产品ID
     * @param pdCnName    产品名称
     * @param specsCnName 产品规格
     * @param pdCnModel   产品型号
     * @return 重复产品数量
     */
    int countDuplicateProduct(@Param("inquiryId") Long inquiryId,
                              @Param("excludeId") Long excludeId,
                              @Param("pdCnName") String pdCnName,
                              @Param("specsCnName") String specsCnName,
                              @Param("pdCnModel") String pdCnModel);

    List<InqPurInquiryProductSpuRecommendDetailRespVO> recommendProductsByPdInfoId(@Param("pdInfoIds") List<Long> pdInfoIds,
                                                                                   @Param("inquiryId") Long inquiryId);
}

