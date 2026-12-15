package com.huake.erp.business.controller.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.inq.InqPurInquiryPersonalService;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonalCreateReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonalDeleteReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonalProductCreateReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonalProductDeleteReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquirySheetQueryVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryPersonalCreateRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryPersonalProductCreateRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;

import javax.annotation.Resource;
import javax.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * PC手动新增单入口；APP新增使用独立路由并复用相同业务服务。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@RestController
@RequestMapping({ApiUrlConstant.BIZ + "inq/pur"})
@Api(tags = "采购询价单-手动新增单")
public class InqPurInquiryPersonalController {

    @Resource
    private InqPurInquiryPersonalService personalService;

    /**
     * 创建独立手动新增单。
     *
     * @param request 建单信息，可选指定单据编号
     * @return 新单主键与实际保存编号
     */
    @PostMapping("/personal/create")
    @ApiOperation("创建手动新增单")
    @SysLog(value = "手动新增单-创建", logType = LogEnumType.INSERT)
    public BaseResult<InqPurInquiryPersonalCreateRespVo> create(@Valid @RequestBody InqPurInquiryPersonalCreateReqVo request) {
        return BaseResult.ofSuccess(personalService.create(request));
    }

    /**
     * 分页查询新增手动单可选制单人。
     *
     * @param query 分页和模糊搜索条件
     * @return 当前用户及下级用户分页
     */
    @PostMapping("/personal/preparedBy/funnel")
    @ApiOperation("手动新增单-制单人候选")
    public BaseResult<Page<SysUserListVo>> funnelPreparedByCandidates(
            @RequestBody InqPurInquirySheetQueryVo query) {
        return BaseResult.ofSuccess(personalService.funnelPreparedByCandidates(query));
    }

    /**
     * 为已保存手动新增单新增一张持久化的空普通产品卡。
     *
     * @param request 手动新增单主键
     * @return 产品主键和创建时间
     */
    @PostMapping("/personal/product/create")
    @ApiOperation("为手动新增单新增空普通产品卡")
    @SysLog(value = "手动新增单-新增普通产品", logType = LogEnumType.INSERT)
    public BaseResult<InqPurInquiryPersonalProductCreateRespVo> createProduct(
            @Valid @RequestBody InqPurInquiryPersonalProductCreateReqVo request) {
        return BaseResult.ofSuccess(personalService.createProduct(request));
    }

    /**
     * 原子删除本手动新增单选中的普通产品及其报价、附件关联。
     *
     * @param request 单据和普通产品主键
     * @return 已删除产品主键
     */
    @PostMapping("/personal/product/delete/batch")
    @ApiOperation("批量删除手动新增单普通产品卡")
    @SysLog(value = "手动新增单-批量删除普通产品", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteProducts(
            @Valid @RequestBody InqPurInquiryPersonalProductDeleteReqVo request) {
        personalService.deleteProducts(request);
        return BaseResult.ofSuccess();
    }

    /**
     * 批量只读检查手动新增单。
     *
     * @param request 待删对象
     * @return 检查通过时为真；不可删除时抛出具体业务错误
     */
    @PostMapping("/personal/delete/batch/check")
    @ApiOperation("检查手动新增单能否删除")
    public BaseResult<Boolean> deleteCheck(@Valid @RequestBody InqPurInquiryPersonalDeleteReqVo request) {
        return BaseResult.ofSuccess(personalService.deleteCheck(request));
    }

    /**
     * 原子批量删除手动新增单。
     *
     * @param request 待删除单据
     * @return 本次成功删除对象
     */
    @PostMapping("/personal/delete/batch")
    @ApiOperation("批量删除手动新增单")
    @SysLog(value = "手动新增单-批量删除", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@Valid @RequestBody InqPurInquiryPersonalDeleteReqVo request) {
        personalService.delete(request);
        return BaseResult.ofSuccess();
    }

}
