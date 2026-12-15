package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.model.edm.entity.BomEnquiryHandoverRecord;
import com.huake.erp.model.edm.vo.BomEnquiryHandoverRecordsPageReqVo;
import com.huake.erp.model.edm.vo.resp.BomEnquiryHandoverRecordsPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Mapper
public interface BomEnquiryHandoverRecordMapper extends BaseMapper<BomEnquiryHandoverRecord> {

    Page<BomEnquiryHandoverRecordsPageRespVo> handoverRecords(@Param("pageVo") BomEnquiryHandoverRecordsPageReqVo reqVo,
                                                              Page<BizDomesticOrderProduct> page);

}
