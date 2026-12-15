package com.huake.erp.crm.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.annotation.CrmOperationLog;
import com.huake.erp.crm.service.CrmOpenPoolFunnelService;
import com.huake.erp.crm.service.app.CrmOpenPoolAppService;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolReceiveReqVo;
import com.huake.erp.crm.vo.req.app.CrmCustomerOpenPoolPageReqVo;
import com.huake.erp.crm.vo.resp.app.CrmCustomerOpenPoolPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * 移动端 公海客户控制器
 *
 * @author heyangyang
 * @since 2024-01-31
 */
@RestController
@Api(tags = "移动端公海池")
@RequestMapping(ApiUrlConstant.CRM_APP + "openPool")
public class CrmOpenPoolAppController {

    @Resource
    private CrmOpenPoolAppService crmOpenPoolAppService;

    @Resource
    private CrmOpenPoolFunnelService crmOpenPoolFunnelService;

    /**
     * 按公海可见范围查询原分管人，funnelKeyword 为姓名搜索词。
     */
    @PostMapping("/funnel/user")
    @ApiOperation("原分管人搜索（分页）")
    public BaseResult<Page<SysUser>> funnelUser(@RequestBody CrmOpenPoolQueryReqVo reqVo) {
        return crmOpenPoolFunnelService.funnelUser(reqVo);
    }

    /**
     * 公海池列表
     *
     * @param reqVo 查询条件
     * @return 公海池列表
     */
    @PostMapping("page")
    @ApiOperation("分页列表查询")
    public BaseResult<Page<CrmCustomerOpenPoolPageRespVo>> page(@RequestBody CrmCustomerOpenPoolPageReqVo reqVo) {
        return crmOpenPoolAppService.page(reqVo);
    }

    /**
     * 领取客户
     *
     * @param crmOpenPoolReqVo 公海池领取操作入参
     * @return 领取数量
     */
    @PostMapping("/receive")
    @ApiOperation("领取客户")
    @SysLog(value = "领取客户", logType = LogEnumType.UPDATE)
    @CrmOperationLog(operateType = OperateTypeEnum.RECEIVE)
    public BaseResult<Object> receiveCustomer(@Valid @RequestBody CrmOpenPoolReceiveReqVo crmOpenPoolReqVo) {
        return crmOpenPoolAppService.receiveCustomer(crmOpenPoolReqVo);
    }

}
