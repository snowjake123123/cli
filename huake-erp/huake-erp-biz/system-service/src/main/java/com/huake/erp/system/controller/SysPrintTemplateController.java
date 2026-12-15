package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.entity.SysPrintTemplateData;
import com.huake.erp.model.system.vo.req.SysPrintBillSetUpReqVo;
import com.huake.erp.model.system.vo.req.SysPrintDataReq;
import com.huake.erp.model.system.vo.req.SysPrintDictionaryReq;
import com.huake.erp.model.system.vo.req.SysPrintTemplateDeleteVo;
import com.huake.erp.model.system.vo.req.SysPrintTemplateReqVo;
import com.huake.erp.model.system.vo.req.SysPrintTemplateUpsertVo;
import com.huake.erp.model.system.vo.resp.SysPrintDictionaryResp;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateCustomsDocumentsResp;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateDataColumnVo;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateDetailVo;
import com.huake.erp.model.system.vo.resp.SysPrintTemplatePageRespVo;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateResp;
import com.huake.erp.system.service.SysPrintTemplateDataService;
import com.huake.erp.system.service.SysPrintTemplateService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 打印模板(SysPrintTemplate)控制层
 *
 * @author sunxk
 * @since 2023-07-24
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "print")
@Api(tags = "打印模板配置")
public class SysPrintTemplateController {

    @Resource
    private SysPrintTemplateService printTemplateService;

    @Resource
    private SysPrintTemplateDataService sysPrintTemplateDataService;

    /**
     * 分页查询打印模板
     *
     * @param page 分页条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页列查询")
    public BaseResult<Page<SysPrintTemplatePageRespVo>> getPage(@RequestBody SysPrintTemplateReqVo page,
                                                                @RequestParam("billId") Long billId) {
        return printTemplateService.getPage(page, billId);
    }

    /**
     * 查询打印模板详情
     *
     * @param templateId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{templateId}")
    @ApiOperation(value = "查询打印模板详情")
    public BaseResult<SysPrintTemplateDetailVo> queryById(@PathVariable("templateId") Long templateId) {
        return BaseResult.ofSuccess(printTemplateService.queryById(templateId));
    }

    /**
     * 新增数据
     *
     * @param sysPrintTemplate 实体
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增打印模板")
    @SysLog(value = "新增打印模板", logType = LogEnumType.INSERT)
    public BaseResult<Object> add(@Validated({InsertGroup.class}) @RequestBody SysPrintTemplateUpsertVo sysPrintTemplate) {
        return printTemplateService.insert(sysPrintTemplate);
    }

    /**
     * 编辑数据
     *
     * @param sysPrintTemplate 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit")
    @ApiOperation(value = "编辑打印模板")
    @SysLog(value = "编辑打印模板", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@Validated({UpdateGroup.class}) @RequestBody SysPrintTemplateUpsertVo sysPrintTemplate) {
        return printTemplateService.update(sysPrintTemplate);
    }

    /**
     * 删除数据-已经弃用
     *
     * @param ids 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除打印模板")
    @SysLog(value = "删除打印模板", logType = LogEnumType.DEL)
    @Deprecated
    public BaseResult<Object> deleteByIds(@RequestBody List<Long> ids) {
        return printTemplateService.deleteByIds(ids);
    }

    /**
     * 检查并删除数据
     *
     * @param deleteVoList 删除模板信息vo集合
     * @return 删除是否成功
     */
    @PostMapping(value = "check/delete")
    @ApiOperation(value = "删除打印模板")
    @SysLog(value = "删除打印模板", logType = LogEnumType.DEL)
    public BaseResult<Object> checkAndDeleteByIds(@RequestBody List<SysPrintTemplateDeleteVo> deleteVoList) {
        return printTemplateService.checkAndDeleteByIds(deleteVoList);
    }


    /**
     * 查询可选打印模板
     *
     * @return 查询结果
     */
    @PostMapping("listForMenu")
    @ApiOperation(value = "查询可选打印模板")
    public BaseResult<List<SysPrintTemplateResp>> listTemplateForMenu(HttpServletRequest servletRequest) {
        return printTemplateService.listTemplateForMenu(servletRequest);
    }

    /**
     * 查询打印模板数据源
     *
     * @param billId 单据ID
     * @return 数据源
     */
    @PostMapping(value = "data/{billId}")
    @ApiOperation(value = "查询打印模板数据源")
    public BaseResult<List<SysPrintTemplateData>> listData(@PathVariable("billId") Long billId) {
        return BaseResult.ofSuccess(sysPrintTemplateDataService.listData(billId));
    }

    /**
     * 查询打印模板数据源字段
     *
     * @param req 查询条件
     * @return list
     */
    @PostMapping(value = "data/field")
    @ApiOperation(value = "查询打印模板数据源字段")
    public BaseResult<List<SysPrintTemplateDataColumnVo>> listField(@RequestBody SysPrintDataReq req) {
        return BaseResult.ofSuccess(sysPrintTemplateDataService.listTree(req));
    }


    /**
     * 查询模板词典
     *
     * @param req 模板词典查询条件
     * @return map 数据映射
     */
    @PostMapping(value = "data/dictionary")
    @ApiOperation(value = "查询模板词典")
    public BaseResult<List<SysPrintDictionaryResp>> dataDictionary(@RequestBody SysPrintDictionaryReq req) {
        return BaseResult.ofSuccess(sysPrintTemplateDataService.dataDictionary(req));
    }

    /**
     * 设置 报关单证 打印设置(
     * 1申报要素
     * 2报关委托书
     * 3装箱单
     * 4商业发票
     * 5报关单
     * 6报关合同  )
     *
     * @return 打印设置
     */
    @PostMapping("data/setCustomsDocuments")
    @ApiOperation(value = "设置可选打印模板")
    public BaseResult setCustomsDocuments(@RequestBody SysPrintBillSetUpReqVo req) {
        printTemplateService.setCustomsDocuments(req);
        return BaseResult.ofSuccess();
    }

    /**
     * 获取 报关单证 打印设置(
     * 1申报要素
     * 2报关委托书
     * 3装箱单
     * 4商业发票
     * 5报关单
     * 6报关合同  )
     *
     * @return 打印设置
     */
    @PostMapping("data/getCustomsDocumentsList")
    @ApiOperation(value = "查询可选打印模板")
    public BaseResult<SysPrintTemplateCustomsDocumentsResp> getCustomsDocumentsList() {
        return printTemplateService.getCustomsDocumentsList();
    }
}

