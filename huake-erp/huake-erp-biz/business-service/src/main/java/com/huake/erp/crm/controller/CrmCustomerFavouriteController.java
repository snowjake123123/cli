package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmCustomerFavouriteService;
import com.huake.erp.crm.vo.req.CrmCancelFavouriteReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerFavouriteSearchVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 客户收藏夹
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-03-04
 */
@Api(tags = "客户收藏夹")
@RestController
@RequestMapping(ApiUrlConstant.CRM + "favourite")
public class CrmCustomerFavouriteController {

    @Resource
    private CrmCustomerFavouriteService customerFavouriteService;

    @ApiOperation("收藏操作")
    @PostMapping("/favorite/{crmId}")
    @SysLog(value = "我的收藏-收藏操作", logType = LogEnumType.INSERT)
    public BaseResult<Object> favorite(@PathVariable("crmId") Long crmId) {
        return customerFavouriteService.favorite(crmId);
    }

    @ApiOperation("取消收藏操作")
    @PostMapping("/cancel/{crmId}")
    @SysLog(value = "我的收藏-取消收藏操作", logType = LogEnumType.DEL)
    public BaseResult<Object> cancel(@PathVariable("crmId") Long crmId) {
        return customerFavouriteService.cancel(crmId);
    }

    @ApiOperation("批量取消收藏操作")
    @PostMapping("/batch/cancel")
    @SysLog(value = "我的收藏-批量取消收藏操作", logType = LogEnumType.DEL)
    public BaseResult<Object> batchCancel(@RequestBody List<CrmCancelFavouriteReqVo> reqVo) {
        return customerFavouriteService.batchCancel(reqVo);
    }

    @ApiOperation("我的收藏列表")
    @PostMapping("/page")
    public BaseResult<Page<CrmCustomerListVo>> listCrmFavourite(@RequestBody CrmCustomerFavouriteSearchVo searchVo) {
        return customerFavouriteService.listCrmFavourite(searchVo);
    }

}
