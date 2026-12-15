package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizSaleInquirySheet;
import com.huake.erp.business.vo.req.BizTodoInquiryProductReqVO;
import com.huake.erp.business.vo.resp.BizTodoInquiryProductPageVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author lwk
 * @version 1.0
 * @since 2025-07-09
 */
@Mapper
public interface BizTodoInquiryProductMapper extends BaseMapper<BizSaleInquirySheet> {


    /**
     * 分页待询价产品列表
     *
     * @param reqVo 待询价产品查询参数
     * @return 待询价产品列表
     */
    List<BizTodoInquiryProductPageVo> findList(@Param("reqVo") BizTodoInquiryProductReqVO reqVo);

    List<DownListVo> funnelPrepared(@Param("reqVo") BizTodoInquiryProductReqVO reqVo);


    List<DownListVo> funnelDept(@Param("reqVo") BizTodoInquiryProductReqVO reqVo);
}
