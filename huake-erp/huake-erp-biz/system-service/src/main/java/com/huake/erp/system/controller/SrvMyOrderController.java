package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SrvMyOrderReqVO;
import com.huake.erp.model.system.vo.resp.SrvMyOrderPageVo;
import com.huake.erp.system.service.SrvMyOrderService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 业务端"我的订单"只读控制器（Header 用户菜单入口）。
 * 鉴权由 filter 链按 sys_menu.permission=srv:order:my 配置驱动。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@RestController
@Api(tags = "我的订单")
@RequestMapping(ApiUrlConstant.SYSTEM + "myOrder")
public class SrvMyOrderController {

    @Resource
    private SrvMyOrderService srvMyOrderService;

    /**
     * 已购服务分页查询（仅本租户已完成订单）。
     *
     * @param reqVo 查询条件（服务类型/支付方式/时间范围+分页）
     * @return 已购服务列表页
     */
    @PostMapping("page")
    @ApiOperation(value = "已购服务分页查询")
    public BaseResult<Page<SrvMyOrderPageVo>> page(@RequestBody SrvMyOrderReqVO reqVo) {
        return BaseResult.ofSuccess(srvMyOrderService.getPage(reqVo));
    }
}
