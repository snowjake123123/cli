package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.BizSaleOrderProductPageVo;
import com.huake.erp.crm.vo.req.CrmOrderProductSelVo;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.service.FmsCollectionClaimService;
import com.huake.erp.fms.service.cancel.FmsCollectionClaimCancelService;
import com.huake.erp.fms.vo.req.FmsClaimSelOrderReqVo;
import com.huake.erp.fms.vo.req.FmsCollectionClaimReqVo;
import com.huake.erp.fms.vo.req.FmsCollectionClaimUpsertVo;
import com.huake.erp.fms.vo.resp.FmsCollectionClaimDetailVo;
import com.huake.erp.fms.vo.resp.FmsCollectionClaimPageVo;
import com.huake.erp.fms.vo.resp.FmsCollectionClaimPublishListVo;
import com.huake.erp.fms.vo.resp.FmsSaleListVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 收款认领单基础信息表(FmsCollectionClaim)表控制层
 *
 * @author kimi
 * @since 2023-05-25
 */
@RestController
@Api(tags = "收款认领单管理")
@RequestMapping(ApiUrlConstant.FMS + "fmsCollectionClaim")
public class FmsCollectionClaimController {
    @Resource
    private FmsCollectionClaimService baseService;
    @Resource
    private FmsCollectionClaimCancelService cancelService;

    @PostMapping("cancel/{claimId}")
    @ApiOperation("解除认领")
    @SysLog(logType = LogEnumType.UPDATE, value = "解除收款认")
    public BaseResult<Object> cancelClaim(@PathVariable("claimId") Long claimId) {
        return cancelService.cancelClaim(claimId);
    }

    @PostMapping("cancel/check/{claimId}")
    @ApiOperation("解除认领校验")
    @SysLog(logType = LogEnumType.QUERY, value = "解除认领校验")
    public BaseResult<Object> cancelClaimCheck(@PathVariable("claimId") Long claimId) {
        return cancelService.cancelClaimCheck(claimId);
    }

    /**
     * 选单制单人漏斗
     *
     * @return 查询结果
     */
    @PostMapping("saleList/createUsers")
    @ApiOperation("选单制单人漏斗")
    public BaseResult<List<SysUserListVo>> getSaleListCreateUsers() {
        return BaseResult.ofSuccess(baseService.getSaleListCreateUsers());
    }

    /**
     * 选单客户漏斗
     *
     * @return 查询结果
     */
    @PostMapping("saleList/customers")
    @ApiOperation("选单客户漏斗")
    public BaseResult<List<DownListVo>> getSaleListCustomers() {
        return BaseResult.ofSuccess(baseService.getSaleListCustomers());
    }

    /**
     * 选单国家漏斗
     *
     * @return 查询结果
     */
    @PostMapping("saleList/countries")
    @ApiOperation("选单国家漏斗")
    public BaseResult<List<String>> getSaleListCountries() {
        return BaseResult.ofSuccess(baseService.getSaleListCountries());
    }

    /**
     * 收款未完成的销售订单列表
     *
     * @param reqVo 收款认领单选单筛选条件
     * @return 收款未完成的销售订单列表
     */
    @ApiOperation("收款未完成的销售订单列表")
    @PostMapping("/saleList")
    public BaseResult<Page<FmsSaleListVo>> getSaleList(@RequestBody FmsClaimSelOrderReqVo reqVo) {
        return BaseResult.ofSuccess(baseService.getSaleList(reqVo));
    }

    /**
     * 查询公告栏认领公告
     *
     * @return 查询结果
     */
    @ApiOperation("查询公告栏认领公告")
    @PostMapping("/getPublishList")
    public BaseResult<List<FmsCollectionClaimPublishListVo>> getPublishList() {
        return BaseResult.ofSuccess(baseService.getPublishList());
    }

    /**
     * 查询关联订单产品信息
     *
     * @param selVo 入参
     * @return 查询结果
     */
    @ApiOperation("查询关联订单产品信息")
    @PostMapping("/sale/product")
    public BaseResult<Page<BizSaleOrderProductPageVo>> getSaleProductList(@Validated @RequestBody
                                                                          CrmOrderProductSelVo selVo) {
        return BaseResult.ofSuccess(baseService.getSaleProductList(selVo));
    }

    /**
     * 获取收款认领单认领人
     *
     * @return 查询结果
     */
    @PostMapping("/getClaimantUsers")
    @ApiOperation("获取收款认领单认领人")
    public BaseResult<List<SysUserListVo>> getClaimantUsers(@RequestBody FmsCollectionClaimReqVo reqVo) {
        return BaseResult.ofSuccess(baseService.getClaimantUsers(reqVo));
    }

    /**
     * 获取收款认领单制单人
     *
     * @return 查询结果
     */
    @GetMapping("/getCreateUsers")
    @ApiOperation("获取收款认领单制单人")
    public BaseResult<List<SysUserListVo>> getCreateUsers() {
        return BaseResult.ofSuccess(baseService.getCreateUsers());
    }

    /**
     * 查询分页列表
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("/page")
    @ApiOperation("收款认领单分页列表")
    public BaseResult<Page<FmsCollectionClaimPageVo>> page(@RequestBody FmsCollectionClaimReqVo reqVo) {
        return BaseResult.ofSuccess(baseService.getPage(reqVo));
    }

    /**
     * 查询已完成分页列表
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("/page/completed")
    @ApiOperation("收款认领单已完成分页列表")
    public BaseResult<Page<FmsCollectionClaimPageVo>> pageCompleted(@RequestBody FmsCollectionClaimReqVo reqVo) {
        return BaseResult.ofSuccess(baseService.getPage(reqVo));
    }

    /**
     * 收款认领单未完成分页列表
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("/page/uncompleted")
    @ApiOperation("收款认领单未完成分页列表")
    public BaseResult<Page<FmsCollectionClaimPageVo>> pageUncompleted(@RequestBody FmsCollectionClaimReqVo reqVo) {
        return BaseResult.ofSuccess(baseService.getPage(reqVo));
    }

    /**
     * 详情
     *
     * @param id 主键
     * @return 详情
     */
    @PostMapping("/detail/{id}")
    @ApiOperation("收款认领单详情页")
    public BaseResult<FmsCollectionClaimDetailVo> detail(@PathVariable("id") Long id) {
        return baseService.detail(id);
    }

    /**
     * 新增数据
     *
     * @param upsertVo 实体
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增收款认领单")
    @SysLog(value = "新增收款认领单", logType = LogEnumType.INSERT)
    public BaseResult<FmsCollectionClaim> insert(@RequestBody @Validated FmsCollectionClaimUpsertVo upsertVo) {
        return baseService.insert(upsertVo);
    }

    /**
     * 编辑数据
     *
     * @param id       主键
     * @param upsertVo 实体
     * @return 编辑结果
     */
    @PostMapping("update/{id}")
    @ApiOperation(value = "修改收款认领单")
    @SysLog(value = "修改收款认领单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id,
                                     @RequestBody @Validated FmsCollectionClaimUpsertVo upsertVo) {
        return baseService.edit(id, upsertVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除收款认领单")
    @SysLog(value = "删除收款认领单", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return baseService.delete(idList);
    }

    /**
     * 发布收款认领单(只能单个发布)
     *
     * @param id       主键
     * @param upsertVo 入参实体
     * @return 提交的订单数
     */
    @ApiOperation("发布收款认领单")
    @PostMapping("/publish/{id}")
    @SysLog(value = "发布收款认领单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> publish(@PathVariable("id") Long id,
                                      @RequestBody @Validated FmsCollectionClaimUpsertVo upsertVo) {
        return baseService.publish(id, upsertVo);
    }

    /**
     * 提交收款认领单(只能单个提交审核)
     *
     * @param id       主键
     * @param upsertVo 入参实体
     * @return 提交的订单数
     */
    @ApiOperation("提交收款认领单")
    @PostMapping("/submit/{id}")
    @SysLog(value = "提交收款认领单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@PathVariable("id") Long id,
                                     @RequestBody @Validated FmsCollectionClaimUpsertVo upsertVo) {
        return baseService.submit(id, upsertVo);
    }

}

