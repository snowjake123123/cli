package com.huake.erp.edm.service;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.edm.dao.BomEnquiryContactInfoMapper;
import com.huake.erp.model.edm.entity.BomEnquiryContactInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Slf4j
@Service
public class BomEnquiryContactInfoService extends ServiceImpl<BomEnquiryContactInfoMapper, BomEnquiryContactInfo> implements IService<BomEnquiryContactInfo> {


    public void deleteByEnquiryId(Long id) {
        baseMapper.delete(new LambdaQueryWrapper<BomEnquiryContactInfo>().eq(BomEnquiryContactInfo::getEnquiryId, id));
    }
}

