package com.huake.erp.business.controller.inq.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.inq.InqPurInquiryPersonalService;
import com.huake.erp.business.service.inq.InqPurInquirySheetAppService;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquirySheetQueryVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryPersonalCreateRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquirySheetPageRespVo;
import com.huake.erp.business.vo.resp.inq.SkuLadderPackingVo;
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
import javax.validation.Valid;

/**
 * 采购询价单控制器
 *
 * @author kimi
 * @since 2026-01-07
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ_APP + "inq/pur")
@Api(tags = "采购询价单管理-APP")
public class InqPurInquiryAppController {
    @Resource
    private InqPurInquirySheetAppService purInquirySheetAppService;
    @Resource
    private InqPurInquiryPersonalService personalService;

    /**
     * APP独立新增入口，复用编辑入参，与PC共用手动新增单业务和编号规则。
     *
     * @param request 手动新增单参数，可指定单据编号
     * @return 新单主键与实际保存编号
     */
    @PostMapping("/personal/create")
    @ApiOperation("APP创建手动新增单")
    @SysLog(value = "手动新增单-创建", logType = LogEnumType.INSERT)
    public BaseResult<InqPurInquiryPersonalCreateRespVo> create(@Valid @RequestBody InqPurInquiryAppSaveVo request) {
        return BaseResult.ofSuccess(personalService.createApp(request));
    }

    /**
     * 分页查询 APP 端采购询价单。
     *
     * @param queryVO 分页及筛选条件
     * @return 采购询价单分页结果
     */
    @PostMapping("/page")
    @ApiOperation("采购询价单-列表分页查询")
    public BaseResult<Page<InqPurInquirySheetPageRespVo>> pageAppQuery(@RequestBody InqPurInquirySheetQueryVo queryVO) {
        return BaseResult.ofSuccess(purInquirySheetAppService.pageAppQuery(queryVO));
    }

    /**
     * 保存手动新增单或销售生成采购询价单。
     *
     * @param id     采购询价单主键
     * @param saveVo 整单保存参数
     * @return 保存结果
     */
    @PostMapping("/edit/{id}")
    @ApiOperation("采购询价单-保存手动新增单或销售生成单")
    @SysLog(value = "采购询价单-保存", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@PathVariable Long id, @RequestBody InqPurInquiryAppSaveVo saveVo) {
        return purInquirySheetAppService.edit(id, saveVo);
    }

    /**
     * 查询 SKU 档案的阶梯价和包装信息。
     *
     * @param skuPdId SKU 档案主键
     * @return 阶梯价和包装信息
     */
    @PostMapping("/ladderAndPacking/{skuPdId}")
    @ApiOperation("(9月份询价新)采购询价单-阶梯和包装")
    @SysLog(value = "采购询价单-阶梯和包装", logType = LogEnumType.QUERY)
    public BaseResult<SkuLadderPackingVo> ladderAndPackingBySkuPdId(@PathVariable Long skuPdId) {
        return purInquirySheetAppService.ladderAndPackingBySkuPdId(skuPdId);
    }
}
