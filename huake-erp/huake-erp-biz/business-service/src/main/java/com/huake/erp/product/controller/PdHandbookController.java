package com.huake.erp.product.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.product.service.PdHandbookService;
import com.huake.erp.product.vo.req.PdHandbookMoveReqVo;
import com.huake.erp.product.vo.req.PdHandbookReqVo;
import com.huake.erp.product.vo.req.PdHandbookVo;
import com.huake.erp.product.vo.resp.PdHandbookPageExtVo;
import com.huake.erp.product.vo.resp.PdHandbookRespVo;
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
 * 产品手册控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-23
 */
@Api(tags = "产品手册")
@RestController
@RequestMapping(ApiUrlConstant.PRODUCT + "handbook")
public class PdHandbookController {

    @Resource
    private PdHandbookService handbookService;

    /**
     * 新增
     *
     * @param handbookVo 产品手册基础信息
     * @return 是否成功
     */
    @ApiOperation("新增")
    @PostMapping("/insert")
    @SysLog(value = "新增产品手册", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody @Validated(value = InsertGroup.class) PdHandbookVo handbookVo) {
        return handbookService.insert(handbookVo, null);
    }

    /**
     * 删除
     *
     * @param ids 产品手册id集合
     * @return 是否成功
     */
    @ApiOperation("删除")
    @PostMapping("/delete")
    @SysLog(value = "删除产品手册", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return handbookService.delete(ids);
    }

    /**
     * 修改
     *
     * @param handbookVo 产品手册基础信息
     * @return 是否成功
     */
    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改产品手册", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id, @RequestBody PdHandbookVo handbookVo) {
        return handbookService.edit(id, handbookVo);
    }

    /**
     * 根据id查询
     *
     * @param id 产品手册id
     * @return 产品手册基础信息
     */
    @ApiOperation("根据id查询")
    @PostMapping("/get/{id}")
    public BaseResult<PdHandbookRespVo> getById(@PathVariable("id") Long id) {
        return handbookService.findById(id);
    }

    /**
     * 分页查询
     *
     * @param reqVo 分页信息
     * @return 分页信息
     */
    @ApiOperation("分页查询")
    @PostMapping("/list")
    public BaseResult<PdHandbookPageExtVo> list(@RequestBody PdHandbookReqVo reqVo) {
        return handbookService.listPage(reqVo);
    }

    @ApiOperation("产品手册分页数据")
    @PostMapping("/page/category/funnel")
    public BaseResult<List<DownListVo>> pageCategoryFunnel(@RequestParam Long categoryId) {
        return handbookService.pageCategoryFunnel(categoryId);
    }

    /**
     * 恢复
     *
     * @param ids 产品手册id集合
     * @return 是否成功
     */
    @ApiOperation("恢复")
    @PostMapping("/recover")
    @SysLog(value = "恢复产品手册", logType = LogEnumType.UPDATE)
    public BaseResult<Object> recover(@RequestBody List<Long> ids) {
        return handbookService.recover(ids);
    }

    /**
     * 清空
     *
     * @return 是否成功
     */
    @ApiOperation("清空回收站")
    @PostMapping("/empty")
    @SysLog(value = "清空回收站", logType = LogEnumType.DEL)
    public BaseResult<Object> empty() {
        return handbookService.empty();
    }

    /**
     * 移动手册
     *
     * @param reqVo 请求参数
     * @return 是否成功
     */
    @ApiOperation("移动手册")
    @PostMapping("/move")
    @SysLog(value = "移动手册", logType = LogEnumType.UPDATE)
    public BaseResult<Object> batchMove(@RequestBody @Validated PdHandbookMoveReqVo reqVo) {
        return handbookService.batchMove(reqVo);
    }

    /**
     * 校验权限
     *
     * @param reqVo 请求参数
     * @return 错误信息
     */
    @ApiOperation("校验权限")
    @PostMapping("/verify_auth")
    public BaseResult<Object> verifyAuth(@RequestBody @Validated PdHandbookMoveReqVo reqVo) {
        return handbookService.verifyAuth(reqVo);
    }

}
