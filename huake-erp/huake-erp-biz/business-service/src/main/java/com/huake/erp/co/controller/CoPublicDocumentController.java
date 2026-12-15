package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoPublicDocument;
import com.huake.erp.co.service.CoPublicDocumentService;
import com.huake.erp.co.vo.req.CoDocBatchEditReqVo;
import com.huake.erp.co.vo.req.CoPublicDocumentReqVo;
import com.huake.erp.co.vo.resp.CoPublicDocDetailVo;
import com.huake.erp.co.vo.resp.CoPublicDocumentPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.user.vo.resp.SysUserListVo;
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
import java.util.List;

/**
 * 公共文档表(CoPublicDocument)表控制层
 *
 * @author kimi
 * @since 2023-11-21
 */
@RestController
@Api(tags = "公共文档管理")
@RequestMapping(ApiUrlConstant.CO + "/publicDoc")
public class CoPublicDocumentController {

    @Resource
    private CoPublicDocumentService coPublicDocumentService;

    /**
     * 校验移动文档分类后文档是否可见
     */
    @PostMapping("/check")
    @ApiOperation(value = "校验移动文档分类后文档是否可见")
    @SysLog(value = "校验移动文档分类后文档是否可见", logType = LogEnumType.UPDATE)
    public BaseResult<Object> checkDoc(@Validated @RequestBody CoDocBatchEditReqVo vo) {
        return coPublicDocumentService.checkDoc(vo);
    }

    /**
     * 创建人
     *
     * @return 创建人
     */
    @PostMapping("/creates")
    @ApiOperation(value = "创建人")
    public BaseResult<List<SysUserListVo>> creates(@RequestParam(value = "categoryId", required = false) Long categoryId) {
        return coPublicDocumentService.creates(categoryId);
    }

    @PostMapping("/batchEdit")
    @ApiOperation(value = "批量修改分类")
    @SysLog(value = "批量修改分类", logType = LogEnumType.UPDATE)
    public BaseResult<Object> batchEdit(@Validated @RequestBody CoDocBatchEditReqVo vo) {
        return coPublicDocumentService.batchEdit(vo);
    }

    /**
     * 列表查询
     *
     * @param coPublicDocument 筛选条件
     * @return 查询结果
     */
    @PostMapping("/page")
    @ApiOperation(value = "查询公共文档表列表")
    public BaseResult<Page<CoPublicDocumentPageVo>> page(@RequestBody CoPublicDocumentReqVo coPublicDocument) {
        return coPublicDocumentService.page(coPublicDocument);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("/detail/{id}")
    @ApiOperation(value = "查询公共文档表详情")
    public BaseResult<CoPublicDocDetailVo> getCoPublicDocumentById(@PathVariable Long id) {
        return coPublicDocumentService.detail(id);
    }

    /**
     * 新增数据
     *
     * @return 新增结果
     */

    @PostMapping("/insert")
    @ApiOperation(value = "新增公共文档表")
    @SysLog(value = "新增公共文档表", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Validated @RequestBody CoPublicDocument document) {
        return coPublicDocumentService.insert(document);
    }

    /**
     * 编辑数据
     *
     * @return 编辑结果
     */
    @PostMapping("/update")
    @ApiOperation(value = "修改公共文档表")
    @SysLog(value = "修改公共文档表", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@Validated({UpdateGroup.class}) @RequestBody CoPublicDocument document) {
        return coPublicDocumentService.edit(document);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */

    @PostMapping("/delete")
    @ApiOperation(value = "删除公共文档")
    @SysLog(value = "删除公共文档", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return coPublicDocumentService.delete(idList);
    }

    /**
     * 删除回收站文档数据
     *
     * @param documentIds 删除的文档id
     * @return 是否删除回收站文档数据
     */
    @ApiOperation("-删除回收站文档数据")
    @PostMapping("/recycle")
    @SysLog(value = "删除回收站文档数据", logType = LogEnumType.DEL)
    public BaseResult<Object> recycle(@RequestBody List<Long> documentIds) {
        return coPublicDocumentService.recycle(documentIds);
    }

    /**
     * 回收站文档恢复
     *
     * @param documentIds 删除的文档id
     * @return 回收站文档恢复
     */
    @ApiOperation("回收站文档恢复")
    @PostMapping("/recovery/recycle")
    @SysLog(value = "回收站文档恢复", logType = LogEnumType.UPDATE)
    public BaseResult<Object> recoveryRecycle(@RequestBody List<Long> documentIds) {
        return coPublicDocumentService.recoveryRecycle(documentIds);
    }
}

