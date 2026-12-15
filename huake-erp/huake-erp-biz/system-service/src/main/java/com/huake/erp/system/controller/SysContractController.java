package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.SysContractByBillReqVo;
import com.huake.erp.model.system.vo.req.SysContractDetailReqVo;
import com.huake.erp.model.system.vo.req.SysContractFileListReqVo;
import com.huake.erp.model.system.vo.req.SysContractOperationReqVo;
import com.huake.erp.model.system.vo.req.SysContractPageReqVo;
import com.huake.erp.model.system.vo.req.SysContractRecycleClearReqVo;
import com.huake.erp.model.system.vo.req.SysContractReqVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.ContractCategoryRespVo;
import com.huake.erp.model.system.vo.resp.ContractDetailRespVo;
import com.huake.erp.model.system.vo.resp.ContractRespVo;
import com.huake.erp.system.service.SysContractService;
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
 * 合同管理控制器
 *
 * @author antigravity
 * @since 2026-05-15
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "contract")
@Api(value = "SysContractController", tags = "合同管理")
public class SysContractController {

    @Resource
    private SysContractService sysContractService;

    @PostMapping("/page")
    @ApiOperation("分页查询合同列表")
    public BaseResult<Page<ContractRespVo>> pageContract(@RequestBody SysContractPageReqVo reqVo) {
        return sysContractService.pageContract(reqVo);
    }

    /**
     * 分页查询当前合同类型的回收站。
     */
    @PostMapping("/recycle/page")
    @ApiOperation("分页查询合同回收站")
    public BaseResult<Page<ContractRespVo>> pageRecycle(@RequestBody SysContractPageReqVo reqVo) {
        return sysContractService.pageRecycle(reqVo);
    }

    /**
     * 清空当前合同类型下有权操作的回收站记录。
     */
    @PostMapping("/recycle/clear")
    @ApiOperation("清空合同回收站")
    @SysLog(value = "清空合同回收站", logType = LogEnumType.DEL)
    public BaseResult<Integer> clearRecycle(@Validated @RequestBody SysContractRecycleClearReqVo reqVo) {
        return sysContractService.clearRecycle(reqVo.getContractType());
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("合同详情")
    public BaseResult<ContractDetailRespVo> detail(@PathVariable Long id) {
        return sysContractService.detail(id);
    }

    /**
     * 合同详情；旧 GET 路径仅作为已发布接口的兼容入口。
     */
    @PostMapping("/detail")
    @ApiOperation("合同详情")
    public BaseResult<ContractDetailRespVo> detail(@Validated @RequestBody SysContractDetailReqVo reqVo) {
        return sysContractService.detail(reqVo.getContractId());
    }

    /**
     * 按来源单据查询业务合同的附件列表。
     */
    @PostMapping("/file/list")
    @ApiOperation("查询合同附件列表")
    public BaseResult<List<BizFileResp>> listFiles(@Validated @RequestBody SysContractFileListReqVo reqVo) {
        return sysContractService.listFiles(reqVo.getBillId(), reqVo.getBillType());
    }

    /**
     * 单独修改合同附件。
     */
    @PostMapping("/file/update")
    @ApiOperation("修改合同附件")
    @SysLog(value = "修改合同附件", logType = LogEnumType.UPDATE)
    public BaseResult<Long> updateFiles(@RequestBody BizFileReq reqVo) {
        return sysContractService.updateFiles(reqVo);
    }

    /**
     * 批量归档。
     */
    @PostMapping("/archive")
    @ApiOperation("归档合同")
    @SysLog(value = "归档合同", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> archive(@Validated @RequestBody SysContractOperationReqVo reqVo) {
        return sysContractService.archive(reqVo.getIdList());
    }

    /**
     * 批量取消归档。
     */
    @PostMapping("/unarchive")
    @ApiOperation("取消归档")
    @SysLog(value = "取消归档", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> unarchive(@Validated @RequestBody SysContractOperationReqVo reqVo) {
        return sysContractService.unarchive(reqVo.getIdList());
    }

    /**
     * 从回收站恢复合同。
     */
    @PostMapping({"/restore", "/recycle/restore"})
    @ApiOperation("恢复合同")
    @SysLog(value = "恢复合同", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> restore(@Validated @RequestBody SysContractOperationReqVo reqVo) {
        return sysContractService.restore(reqVo.getIdList());
    }

    @PostMapping("/add")
    @ApiOperation("新增合同")
    @SysLog(value = "新增合同", logType = LogEnumType.INSERT)
    public BaseResult<Integer> addContract(@Validated @RequestBody SysContractReqVo reqVo) {
        return sysContractService.addContract(reqVo);
    }

    @PostMapping("/update")
    @ApiOperation("修改合同")
    @SysLog(value = "修改合同", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateContract(@Validated @RequestBody SysContractReqVo reqVo) {
        return sysContractService.updateContract(reqVo);
    }

    @PostMapping("/delete")
    @ApiOperation("删除合同")
    @SysLog(value = "删除合同", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteContract(@RequestBody List<Long> idList) {
        return sysContractService.deleteContract(idList);
    }

    @PostMapping("/bound-list")
    @ApiOperation("查询已绑定某合同类型的分类列表")
    public BaseResult<Page<ContractCategoryRespVo>> getBoundCategoryList(@RequestBody SysContractPageReqVo reqVo) {
        return sysContractService.getBoundCategoryList(reqVo);
    }

    @PostMapping("/byBill")
    @ApiOperation("查询单据合同分页列表")
    public BaseResult<Page<ContractRespVo>> getContractByBill(@Validated @RequestBody SysContractByBillReqVo reqVo) {
        return sysContractService.getContractByBill(reqVo);
    }

}
