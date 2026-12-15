package com.huake.erp.business.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizAfterSalesOrderProductSkuMapper;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSku;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderProductSkuRespVo;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 售后服务单- 产品SKU信息表
 *
 * @author jiangzc
 * @since 2026-06-08
 */
@Service("BizAfterSalesOrderProductSkuService")
public class BizAfterSalesOrderProductSkuService extends ServiceImpl<BizAfterSalesOrderProductSkuMapper, BizAfterSalesOrderProductSku> {


    public List<BizAfterSalesOrderProductSkuRespVo> getSkuDetailsByBillId(Long id) {
        return baseMapper.getSkuDetailsByBillId(id);
    }
}

