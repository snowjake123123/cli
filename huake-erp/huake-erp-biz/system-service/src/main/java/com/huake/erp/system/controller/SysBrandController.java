package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.vo.req.SysBrandReqVo;
import com.huake.erp.model.system.vo.req.SysBrandVo;
import com.huake.erp.model.system.vo.resp.SysBrandDetailVo;
import com.huake.erp.model.system.vo.resp.SysBrandPageVo;
import com.huake.erp.system.api.dto.BrandSignInfoDto;
import com.huake.erp.system.service.SysBrandService;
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
import javax.validation.Valid;
import java.util.List;

/**
 * 品牌信息表(SysBrand)表控制层
 *
 * @author kimi
 * @since 2022-11-16
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "brand")
@Api(tags = "品牌信息管理")
public class SysBrandController {
    /**
     * 服务对象
     */
    @Resource
    private SysBrandService sysBrandService;

    /**
     * 分页查询
     *
     * @param brandReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "分页查询品牌", notes = "pageNum|pageSize")
    public BaseResult<Page<SysBrandPageVo>> queryByPage(@RequestBody SysBrandReqVo brandReqVo) {
        return sysBrandService.pageBrand(brandReqVo);
    }

    /**
     * 品牌列表
     *
     * @param brandReqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "list")
    @ApiOperation(value = "品牌列表", notes = "brandList")
    public BaseResult<List<SysBrandPageVo>> list(@RequestBody SysBrandReqVo brandReqVo) {
        return sysBrandService.getBrandList(brandReqVo);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param brandId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{brandId}")
    @ApiOperation(value = "查询单个品牌", notes = "brandId")
    public BaseResult<SysBrandDetailVo> queryById(@PathVariable("brandId") Long brandId) {
        return sysBrandService.getBrandById(brandId);
    }

    /**
     * 新增数据
     *
     * @param brandVo 实体
     * @return 新增结果
     */
    @PostMapping(value = "insert")
    @ApiOperation(value = "新增品牌", notes = "brandVo")
    @SysLog(value = "新增品牌", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insert(@Validated({InsertGroup.class}) @RequestBody SysBrandVo brandVo) {
        return sysBrandService.insert(brandVo);
    }

    /**
     * 编辑数据
     *
     * @param brandVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "update")
    @ApiOperation(value = "修改品牌信息", notes = "brandVo")
    @SysLog(value = "修改品牌信息", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> update(@Validated({UpdateGroup.class}) @RequestBody SysBrandVo brandVo) {
        return sysBrandService.update(brandVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键集合
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "批量删除品牌", notes = "idList")
    @SysLog(value = "批量删除品牌", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return sysBrandService.deleteBrand(idList);
    }

    /**
     * 批量操作品牌信息
     *
     * @param reqVo 操作对象
     * @return 操作是否成功
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "批量操作品牌信息|启用或禁用", notes = "idList|brandStatus")
    @SysLog(value = "批量操作品牌信息|启用或禁用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysBrandService.enableOrDisable(reqVo);
    }

    /**
     * 获取品牌信息
     *
     * @param brandId 品牌ID
     * @return 品牌信息
     */
    @GetMapping("getBrandInfo")
    @ApiOperation(value = "获取品牌信息")
    public BaseResult<BrandSignInfoDto> getBrandInfo(@RequestParam("brandId") Long brandId) {
        return sysBrandService.getBrandSignInfo(brandId);
    }

}

