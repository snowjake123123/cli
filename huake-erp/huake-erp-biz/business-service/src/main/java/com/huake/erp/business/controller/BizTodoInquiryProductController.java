package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizTodoInquiryProductService;
import com.huake.erp.business.vo.req.BizTodoInquiryAllotReqVo;
import com.huake.erp.business.vo.req.BizTodoInquiryJoinReqVo;
import com.huake.erp.business.vo.req.BizTodoInquiryProductReqVO;
import com.huake.erp.business.vo.resp.BizGeneratePurInquiryVo;
import com.huake.erp.business.vo.resp.BizTodoInquiryProductPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 待询价产品控制层
 *
 * @author lw
 * @version 1.0
 * @since 2025-07-09
 */
@Api(tags = "待询价产品控制层")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "todo/inquiry/product")
public class BizTodoInquiryProductController {

    @Resource
    private BizTodoInquiryProductService todoInquiryProductService;

    /**
     * 列表
     *
     * @param reqVo 查询参数包装类
     * @return 销售询价单列表
     */
    @ApiOperation("列表")
    @PostMapping("/page")
    public BaseResult<Page<BizTodoInquiryProductPageVo>> findList(@RequestBody BizTodoInquiryProductReqVO reqVo) {
        return todoInquiryProductService.findList(reqVo);
    }

    /**
     * 校验产品是否已经生成采购询价单
     *
     * @param ids 待询价产品主键id
     * @return 是否成功
     */
    @ApiOperation("校验产品是否已经生成采购询价单")
    @PostMapping("/checkGenPurInquiry")
    public BaseResult<Boolean> checkGenPurInquiry(@RequestBody List<Long> ids) {
        return todoInquiryProductService.checkGenPurInquiryByIds(ids);
    }


    /**
     * 分配
     *
     * @param reqVo 入参
     * @return 是否成功
     */
    @ApiOperation("分配")
    @PostMapping("/allot")
    @SysLog(value = "分配", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> allot(@RequestBody BizTodoInquiryAllotReqVo reqVo) {
        return todoInquiryProductService.allot(reqVo);
    }

    /**
     * 取消分配
     *
     * @param reqVo 入参
     * @return 是否成功
     */
    @ApiOperation("取消分配")
    @PostMapping("/cancel/allot")
    @SysLog(value = "取消分配", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> cancelAllot(@RequestBody BizTodoInquiryAllotReqVo reqVo) {
        return todoInquiryProductService.cancelAllot(reqVo);
    }

    /**
     * 分配权限校验
     *
     * @param reqVo 入参
     * @return 是否成功
     */
    @ApiOperation("分配权限校验")
    @PostMapping("/check/allot")
    public BaseResult<Boolean> checkAllotAuth(@RequestBody BizTodoInquiryAllotReqVo reqVo) {
        return todoInquiryProductService.checkAllotAuth(reqVo);
    }

    /**
     * 选单加入
     *
     * @param reqVo 销售询价单id
     * @return 是否成功
     */
    @ApiOperation("选单加入")
    @PostMapping("/join")
    @SysLog(value = "选单加入", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> join(@RequestBody BizTodoInquiryJoinReqVo reqVo) {
        return todoInquiryProductService.join(reqVo);
    }

    /**
     * 询价人漏斗
     *
     * @return 询价人漏斗
     */
    @ApiOperation("询价人漏斗")
    @PostMapping("/funnel/prepared")
    public BaseResult<List<DownListVo>> funnelPrepared(@RequestBody BizTodoInquiryProductReqVO reqVo) {
        return BaseResult.ofSuccess(todoInquiryProductService.funnelPrepared(reqVo));
    }

    /**
     * 所属部门漏斗
     *
     * @return 所属部门列表
     */
    @ApiOperation("所属部门漏斗")
    @PostMapping("/funnel/dept")
    public BaseResult<List<DownListVo>> funnelDept(@RequestBody BizTodoInquiryProductReqVO reqVo) {
        return BaseResult.ofSuccess(todoInquiryProductService.funnelDept(reqVo));
    }

    /**
     * 生成采购询价单组装数据
     *
     * @param ids 待询价产品主键id
     * @return 是否成功
     */
    @ApiOperation("生成采购询价单（组装数据）")
    @PostMapping("/generatePurInquiry")
    public BaseResult<BizGeneratePurInquiryVo> generatePurInquiry(@RequestBody List<Long> ids) {
        return todoInquiryProductService.generatePurInquiry(ids);
    }
}
