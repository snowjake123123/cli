package com.huake.erp.product.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.FileDelRelateReqVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.service.PdAttachmentService;
import com.huake.erp.product.vo.req.FileOrderReqVo;
import com.huake.erp.product.vo.req.PdAttachmentLocalAddVo;
import com.huake.erp.product.vo.req.PdAttachmentOnlineAddVo;
import com.huake.erp.product.vo.req.PdAttachmentReqVo;
import com.huake.erp.product.vo.resp.PdBizFileResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 产品附件信息表(PdAttachment)表控制层
 *
 * @author kimi
 * @since 2023-02-08
 */
@RestController
@Api(tags = "产品附件信息表管理")
@RequestMapping(ApiUrlConstant.PRODUCT + "pdAttachment")
public class PdAttachmentController {
    /**
     * 服务对象
     */
    @Resource
    private PdAttachmentService pdAttachmentService;

    /**
     * 列表查询
     *
     * @return 查询结果
     */
    @PostMapping("pd/files")
    @ApiOperation(value = "查询产品附件信息表列表--多产品")
    public BaseResult<List<BizFileResp>> getPdFileByPdIds(@RequestBody @Validated FileOrderReqVo reqVo) {
        return pdAttachmentService.getPdFileByPdIds(reqVo);
    }

    /**
     * 查询产品关联文件列表
     *
     * @param pdAttachment 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询产品关联文件列表", notes = "pdAttachment")
    public BaseResult<List<PdBizFileResp>> getPdAttachmentList(@RequestBody PdAttachmentReqVo pdAttachment) {
        return pdAttachmentService.getPdAttachmentByList(pdAttachment);
    }


    /**
     * 在线文件
     *
     * @return 新增结果
     */
    @PostMapping("online")
    @ApiOperation(value = "关联在线文件")
    @SysLog(value = "关联在线文件", logType = LogEnumType.INSERT)
    public BaseResult<Object> online(@Validated @RequestBody PdAttachmentOnlineAddVo onlineAddVo) {
        return pdAttachmentService.online(onlineAddVo);
    }

    /**
     * 本地文件
     *
     * @return 新增结果
     */
    @PostMapping("local")
    @ApiOperation(value = "关联本地文件")
    @SysLog(value = "关联本地文件", logType = LogEnumType.INSERT)
    public BaseResult<Object> local(@Validated @RequestBody PdAttachmentLocalAddVo localAddVo) {
        return pdAttachmentService.local(localAddVo);
    }


    /**
     * 删除数据
     *
     * @param reqVo 主键
     * @return 删除是否成功
     */
    @PostMapping("delete/related")
    @ApiOperation(value = "删除产品附件信息表", notes = "fileIds")
    @SysLog(value = "删除产品附件信息表", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteRelated(@RequestBody FileDelRelateReqVo reqVo) {
        return pdAttachmentService.delete(reqVo);
    }


}

