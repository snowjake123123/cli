package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.service.CoDocumentService;
import com.huake.erp.co.vo.req.CoDocumentPageSelVo;
import com.huake.erp.co.vo.req.CoDocumentUpsertVo;
import com.huake.erp.co.vo.resp.CoDocumentPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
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
 * 文档表 服务类
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "document")
@Api(tags = "我的文档")
public class CoDocumentController {

    @Resource
    private CoDocumentService coDocumentService;

    /**
     * 文档-分页
     *
     * @param pageSelVo 请求数据
     * @return 文档分页数据
     */
    @ApiOperation(value = "我的文档-分页")
    @PostMapping("/page")
    public BaseResult<Page<CoDocumentPageRespVo>> page(@RequestBody @Validated CoDocumentPageSelVo pageSelVo) {
        return coDocumentService.page(pageSelVo);
    }

    /**
     * 文档-新增
     *
     * @param upsertVo 请求参数
     * @return 新增是否成功
     */
    @ApiOperation(value = "我的文档-新增")
    @PostMapping("/insert")
    @SysLog(value = "我的文档-新增", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody @Validated CoDocumentUpsertVo upsertVo) {
        return coDocumentService.insert(upsertVo);
    }

    /**
     * 我的文档-获取详情
     *
     * @param documentId 我的文档id
     * @return 文档
     */
    @ApiOperation(value = "我的文档-获取详情")
    @GetMapping("/detail/{documentId}")
    public BaseResult<CoDocumentPageRespVo> detail(@PathVariable("documentId") Long documentId) {
        return coDocumentService.detail(documentId);
    }

    /**
     * 我的文档-编辑
     *
     * @param upsertVo 参数
     * @return 是否修改成功
     */
    @ApiOperation("我的文档-编辑")
    @PostMapping("/edit")
    @SysLog(value = "我的文档-编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody @Validated({UpdateGroup.class}) CoDocumentUpsertVo upsertVo) {
        return coDocumentService.edit(upsertVo);
    }

    /**
     * 我的文档-删除
     *
     * @param documentIds 删除的文档id
     * @return 是否修改成功
     */
    @ApiOperation("我的文档-删除")
    @PostMapping("/delete")
    @SysLog(value = "我的文档-删除", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> documentIds) {
        return coDocumentService.delete(documentIds);
    }

    /**
     * 我的文档-删除回收站文档数据
     *
     * @param documentIds 删除的文档id
     * @return 是否删除回收站文档数据
     */
    @ApiOperation("我的文档-删除回收站文档数据")
    @PostMapping("/recycle")
    @SysLog(value = "我的文档-删除回收站文档数据", logType = LogEnumType.DEL)
    public BaseResult<Object> recycle(@RequestBody List<Long> documentIds) {
        return coDocumentService.recycle(documentIds);
    }

    /**
     * 我的文档-回收站文档恢复
     *
     * @param documentIds 删除的文档id
     * @return 回收站文档恢复
     */
    @ApiOperation("我的文档-回收站文档恢复")
    @PostMapping("/recovery/recycle")
    @SysLog(value = "我的文档-回收站文档恢复", logType = LogEnumType.UPDATE)
    public BaseResult<Object> recoveryRecycle(@RequestBody List<Long> documentIds) {
        return coDocumentService.recoveryRecycle(documentIds);
    }
}
