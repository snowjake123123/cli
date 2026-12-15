package com.huake.erp.business.controller.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.inq.InqSaleInquiryFunnelService;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryPageReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.io.Serializable;

/**
 * 漏斗查询
 *
 * @author heyangyang
 * @since 2026-01-10
 */

@RestController
@RequestMapping(ApiUrlConstant.BIZ + "inq/sale/funnel")
@Api(tags = "销售询价单漏斗控制层(新)")
public class InqSaleInquiryFunnelController implements Serializable {

    @Resource
    private InqSaleInquiryFunnelService inqSaleInquiryFunnelService;

    @PostMapping("prepared")
    @ApiOperation("询价人漏斗筛选")
    public BaseResult<Page<SysUser>> funnelPrepared(@RequestBody InqSaleInquiryPageReqVo reqVo) {
        return inqSaleInquiryFunnelService.funnelPrepared(reqVo);
    }

    @PostMapping("participant")
    @ApiOperation("参与人漏斗筛选")
    public BaseResult<Page<SysUser>> funnelParticipant(@RequestBody InqSaleInquiryPageReqVo reqVo) {
        return inqSaleInquiryFunnelService.funnelParticipant(reqVo);
    }

    @PostMapping("creator")
    @ApiOperation("创建人漏斗筛选")
    public BaseResult<Page<SysUser>> funnelCreator(@RequestBody InqSaleInquiryPageReqVo reqVo) {
        return inqSaleInquiryFunnelService.funnelCreator(reqVo);
    }

}
