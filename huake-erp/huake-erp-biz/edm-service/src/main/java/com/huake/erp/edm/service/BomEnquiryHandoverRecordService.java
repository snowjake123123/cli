package com.huake.erp.edm.service;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.BomEnquiryHandoverRecordMapper;
import com.huake.erp.model.edm.entity.BomEnquiryHandoverRecord;
import com.huake.erp.model.edm.vo.BomEnquiryHandoverRecordsPageReqVo;
import com.huake.erp.model.edm.vo.resp.BomEnquiryHandoverRecordsPageRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Slf4j
@Service
public class BomEnquiryHandoverRecordService extends ServiceImpl<BomEnquiryHandoverRecordMapper, BomEnquiryHandoverRecord> implements IService<BomEnquiryHandoverRecord> {


    public Page<BomEnquiryHandoverRecordsPageRespVo> handoverRecords(BomEnquiryHandoverRecordsPageReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<BizDomesticOrderProduct> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.handoverRecords(reqVo, page);
    }

    public void deleteByEnquiryId(Long id) {
        baseMapper.delete(new LambdaQueryWrapper<BomEnquiryHandoverRecord>().eq(BomEnquiryHandoverRecord::getEnquiryId, id));
    }
}

