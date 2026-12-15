package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmAttachmentService;
import com.huake.erp.crm.vo.req.CrmAttachmentPageReqVo;
import com.huake.erp.crm.vo.resp.CrmAttachmentPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
 * @author jiangzc
 * @since 2022-12-01
 */


@RestController
@Api(tags = "客户往来附件信息管理")
@RequestMapping(ApiUrlConstant.CRM + "attachment")
public class CrmAttachmentController {

    @Resource
    private CrmAttachmentService crmAttachmentService;

    /**
     * 查询客户往来附件
     *
     * @param id 客户id
     * @return 文件信息
     */
    @ApiOperation("查询客户往来附件")
    @PostMapping("/list/{id}")
    public BaseResult<List<BizFileResp>> listFile(@PathVariable("id") Long id) {
        return crmAttachmentService.listFile(id);
    }

    /**
     * 分页查询客户往来附件
     *
     * @param attachmentPageReqVo 查询条件
     * @return 文件信息
     */
    @ApiOperation("查询客户往来附件")
    @PostMapping("/page")
    public BaseResult<Page<CrmAttachmentPageRespVo>> page(@RequestBody CrmAttachmentPageReqVo attachmentPageReqVo) {
        return crmAttachmentService.page(attachmentPageReqVo);
    }

    /**
     * 文件上传
     *
     * @param fileReq 业务附件信息
     * @return 上传文件数量
     */
    @PostMapping("/uploadFile")
    @ApiOperation(value = "上传附件")
    @SysLog(value = "上传附件", logType = LogEnumType.INSERT)
    public BaseResult<String> uploadFile(@RequestBody List<BizFileReq> fileReq) {
        return crmAttachmentService.uploadFile(fileReq);
    }

    /**
     * 删除附件
     *
     * @param fileReq 附件ids
     * @return 删除成功数量
     */
    @PostMapping("/deleteFile")
    @ApiOperation(value = "删除附件")
    @SysLog(value = "删除附件", logType = LogEnumType.DEL)
    public BaseResult<String> deleteFile(@RequestBody List<BizFileReq> fileReq) {
        return crmAttachmentService.deleteFile(fileReq);
    }


}
