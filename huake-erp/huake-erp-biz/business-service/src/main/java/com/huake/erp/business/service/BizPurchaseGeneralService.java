package com.huake.erp.business.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurchaseGeneralMapper;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.vo.req.BizPurchaseListGeneralReq;
import com.huake.erp.business.vo.resp.BizPurchaseListGeneralResp;
import com.huake.erp.common.tools.util.ReqParamUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 采购订单通用业务层
 *
 * @author wangkai
 * @since 2023-06-15
 */
@Service
public class BizPurchaseGeneralService extends ServiceImpl<BizPurchaseOrderBaseMapper, BizPurchaseOrderBase> {

    @Resource
    private BizPurchaseGeneralMapper bizPurchaseGeneralMapper;

    /**
     * 采购订单-通用查询
     *
     * @param req 查询条件
     * @return 采购订单列表
     */
    public Page<BizPurchaseListGeneralResp> pageAll(BizPurchaseListGeneralReq req) {
        ReqParamUtil.format(req, BizPurchaseListGeneralResp.class);
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setCreateBy(user.getUserId());
        Page<BizPurchaseListGeneralResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        return bizPurchaseGeneralMapper.pageAll(req, page);
    }

}
