package com.huake.erp.business.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizProductionGeneralMapper;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.vo.req.BizProductionListGeneralReq;
import com.huake.erp.business.vo.resp.BizProductionListGeneralResp;
import com.huake.erp.common.tools.util.ReqParamUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 生产订单通用业务层
 *
 * @author wangkai
 * @since 2023-06-15
 */
@Service
public class BizProductionGeneralService extends ServiceImpl<BizProductionOrderBaseMapper,
        BizProductionOrderBase> {

    @Resource
    private BizProductionGeneralMapper bizProductionGeneralMapper;

    /**
     * 生产订单-通用查询
     *
     * @param req 查询条件
     * @return 生产订单列表
     */
    public Page<BizProductionListGeneralResp> pageAll(BizProductionListGeneralReq req) {
        ReqParamUtil.format(req, BizProductionListGeneralResp.class);
        SecurityUserInfo user = SecurityUtil.getUser();
        req.setOrgId(user.getOrgId());
        req.setCreateBy(user.getUserId());
        Page<BizProductionListGeneralResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        return bizProductionGeneralMapper.pageAll(req, page);
    }
}
