package com.huake.erp.business.service.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqSaleInquiryMapper;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryPageReqVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 销售询价表 漏斗服务实现类
 *
 * @author heyangyang
 * @since 2026-01-08
 */
@Service
public class InqSaleInquiryFunnelService extends ServiceImpl<InqSaleInquiryMapper, InqSaleInquiry> {

    @Resource
    private InqSaleInquiryService inqSaleInquiryService;

    /**
     * 询询价人漏斗
     *
     * @param reqVo 请求参数
     * @return 响应结果
     */
    public BaseResult<Page<SysUser>> funnelPrepared(InqSaleInquiryPageReqVo reqVo) {
        return executeFunnelQuery(reqVo, (page, params) -> baseMapper.funnelPrepared(page, params));
    }

    /**
     * 参与人人漏斗
     *
     * @param reqVo 请求参数
     * @return 响应结果
     */
    public BaseResult<Page<SysUser>> funnelParticipant(InqSaleInquiryPageReqVo reqVo) {
        return executeFunnelQuery(reqVo, (page, params) -> baseMapper.funnelParticipant(page, params));
    }

    /**
     * 创建人漏斗
     *
     * @param reqVo 创建人参数
     * @return 响应结果
     */
    public BaseResult<Page<SysUser>> funnelCreator(InqSaleInquiryPageReqVo reqVo) {
        return executeFunnelQuery(reqVo, (page, params) -> baseMapper.funnelCreator(page, params));
    }
    
    /**
     * 通用的漏斗查询方法
     *
     * @param reqVo 请求参数
     * @param queryFunction 查询函数
     * @return 响应结果
     */
    private BaseResult<Page<SysUser>> executeFunnelQuery(InqSaleInquiryPageReqVo reqVo,
            FunnelQueryFunction queryFunction) {
        inqSaleInquiryService.setParamData(reqVo);
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(queryFunction.apply(page, reqVo));
    }
    
    /**
     * 漏斗查询函数接口
     */
    @FunctionalInterface
    private interface FunnelQueryFunction {
        Page<SysUser> apply(Page<SysUser> page, InqSaleInquiryPageReqVo reqVo);
    }
}
