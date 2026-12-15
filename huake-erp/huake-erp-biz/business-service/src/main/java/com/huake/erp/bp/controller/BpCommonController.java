package com.huake.erp.bp.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.service.BpCommonService;
import com.huake.erp.bp.vo.req.BpCommonBankAccountReqVo;
import com.huake.erp.bp.vo.resp.BpCommonRespVo;
import com.huake.erp.bp.vo.resp.SysBankAccountExtVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 业务伙伴公共接口控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-06
 */
@Api(tags = "业务伙伴公共接口控制层")
@RestController
@RequestMapping(ApiUrlConstant.BP + "common")
public class BpCommonController {

    @Resource
    private BpCommonService commonService;

    /**
     * 查询全部业务伙伴信息
     *
     * @return 全部业务伙伴信息
     */
    @ApiOperation("查询全部业务伙伴信息")
    @PostMapping("/all")
    public BaseResult<List<BpCommonRespVo>> findAll() {
        return commonService.findAll();
    }

    /**
     * 资质/附件上传
     *
     * @param fileReq 附件信息
     * @return 是否成功
     */
    @ApiOperation("资质/附件上传")
    @PostMapping("/file_upload")
    @SysLog(value = "资质/附件上传", logType = LogEnumType.INSERT)
    public BaseResult<Object> fileUpload(@RequestBody List<BizFileReq> fileReq) {
        return commonService.fileHandle(fileReq);
    }

    /**
     * 资质/附件删除
     *
     * @param fileReq 附件信息
     * @return 是否成功
     */
    @ApiOperation("资质/附件删除")
    @PostMapping("/file_delete")
    @SysLog(value = "资质/附件删除", logType = LogEnumType.DEL)
    public BaseResult<Object> fileDelete(@RequestBody List<BizFileReq> fileReq) {
        return commonService.fileHandle(fileReq);
    }

    /**
     * 查询文件信息
     *
     * @param id      模块id
     * @param objType 模块类型
     * @return 文件信息
     */
    @ApiOperation("查询文件信息")
    @PostMapping("/list/{id}")
    public BaseResult<List<BizFileResp>> listFile(@PathVariable("id") Long id,
                                                  @RequestParam("objType") Integer objType) {
        return commonService.listFile(id, objType);
    }

    /**
     * 查询文件信息
     *
     * @param id      模块id
     * @param objType 模块类型
     * @return 文件信息
     */
    @ApiOperation("分页查询文件信息")
    @PostMapping("/page/{id}")
    public BaseResult<Page<BizFileResp>> pageFile(@PathVariable("id") Long id,
                                                  @RequestParam("objType") Integer objType,
                                                  @RequestParam("pageNum") Integer pageNum,
                                                  @RequestParam("pageSize") Integer pageSize) {
        return commonService.pageFile(id, objType, pageNum, pageSize);
    }

    /**
     * 付款申请单查询银行账户列表
     *
     * @param reqVo 查询条件
     * @return 银行账户列表
     */
    @ApiOperation("付款申请单查询银行账户列表")
    @PostMapping("/list/bank/account")
    public BaseResult<SysBankAccountExtVo> paymentBillCheckListOfBank(@Validated
                                                                      @RequestBody BpCommonBankAccountReqVo reqVo) {
        SysBankAccountExtVo result = commonService.paymentBillCheckListOfBank(reqVo);
        return BaseResult.ofSuccess(result);
    }

}
