package com.huake.erp.business.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizTodoInquiryPurPreparedMapper;
import com.huake.erp.business.entity.BizTodoInquiryPurPrepared;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 待询价列表采购询价人关联信息服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-08-26
 */
@Service
public class BizTodoInquiryPurPreparedService extends ServiceImpl<BizTodoInquiryPurPreparedMapper, BizTodoInquiryPurPrepared> {
    public void deleteBySaleInquiryProductIds(List<Long> ids) {
        remove(new LambdaQueryWrapper<BizTodoInquiryPurPrepared>()
                .in(BizTodoInquiryPurPrepared::getSaleInquiryProductId, ids));
    }

    public List<BizTodoInquiryPurPrepared> listBySaleInquiryProductIds(List<Long> ids) {
        return baseMapper.listBySaleInquiryProductIds(ids);
    }
}
