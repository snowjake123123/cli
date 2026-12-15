package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.service.FmsCollectionService;
import com.huake.erp.fms.vo.req.FmsCollectionPageReqVo;
import com.huake.erp.fms.vo.req.FmsCollectionUpsertVo;
import com.huake.erp.fms.vo.resp.FmsCollectionDetailVo;
import com.huake.erp.fms.vo.resp.FmsCollectionPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 收款单控制层
 *
 * @author heyangyang
 * @since 2023-06-19
 */
@Api(tags = "收款单接口")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "received")
public class FmsCollectionController {

    @Resource
    private FmsCollectionService fmsCollectionService;

    /**
     * 收款单-分页数据
     *
     * @return 查询结果
     */
    @ApiOperation("收款单-分页数据")
    @PostMapping("/page")
    public BaseResult<Page<FmsCollectionPageRespVo>> page(
            @RequestBody FmsCollectionPageReqVo collectionPageReqVo) {
        return fmsCollectionService.page(collectionPageReqVo);
    }

    /**
     * 收款单-新增
     *
     * @return 查询结果
     */
    @ApiOperation("收款单-新增")
    @PostMapping("/insert")
    @SysLog(value = "收款单-新增", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody FmsCollectionUpsertVo upsertVo) {
        return fmsCollectionService.insert(upsertVo);
    }

    /**
     * 收款订单-获取详情
     */
    @ApiOperation("收款单-获取详情")
    @PostMapping("/detail/{orderId}")
    public BaseResult<FmsCollectionDetailVo> detail(@PathVariable("orderId") Long orderId) {
        return fmsCollectionService.detail(orderId);
    }

    /**
     * 收款单-编辑
     *
     * @return 查询结果
     */
    @ApiOperation("收款单-编辑")
    @PostMapping("/edit")
    @SysLog(value = "收款单-编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody @Validated({UpdateGroup.class}) FmsCollectionUpsertVo upsertVo) {
        return fmsCollectionService.edit(upsertVo, Boolean.FALSE);
    }

    /**
     * 收款单-批量删除
     *
     * @param orderIds 收款单id集合
     * @return 是否成功
     */
    @ApiOperation("收款单-批量删除")
    @PostMapping("/delete")
    @SysLog(value = "收款单-批量删除", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> orderIds) {
        return fmsCollectionService.delete(orderIds);
    }

    /**
     * 收款单-提交
     *
     * @param upsertVo 入参
     * @return 返回的信息
     */
    @ApiOperation("收款单-提交")
    @PostMapping("/submit")
    @SysLog(value = "收款单-提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@RequestBody FmsCollectionUpsertVo upsertVo) {
        return fmsCollectionService.submit(upsertVo);
    }


    /**
     * 取消提交
     *
     * @param id 付款单id
     * @return 是否成功
     */
    @ApiOperation("取消提交")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("id") Long id) {
        return fmsCollectionService.cancelSubmit(id);
    }


    /**
     * 收款订单-获取关联订单信息
     */
    @ApiOperation("收款订单-获取关联订单信息")
    @PostMapping("/relate/{orderId}")
    public BaseResult<List<FmsCollectionClaimRelate>> relateOrder(@PathVariable("orderId") Long orderId) {
        return fmsCollectionService.relateOrder(orderId);
    }

}
