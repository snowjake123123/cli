package com.huake.erp.bp.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.service.BpArchivesChatService;
import com.huake.erp.bp.vo.req.BpArchivesChatPageReqVo;
import com.huake.erp.bp.vo.resp.BpArchivesChatPageVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 沟通-关联档案信息控制层
 *
 * @author jiang.zc
 * @since 2025-12-03
 */
@Api(tags = "沟通-关联档案信息控制层")
@RestController
@RequestMapping(ApiUrlConstant.BP + "archives/chat")
public class BpArchivesChatController {

    @Resource
    private BpArchivesChatService bpArchivesChatService;

    @ApiOperation("供货商 分页查询列表")
    @PostMapping("/supplier/page")
    public BaseResult<Page<BpArchivesChatPageVo>> supplierPage(@RequestBody BpArchivesChatPageReqVo reqVo) {
        return bpArchivesChatService.supplierPage(reqVo);
    }

    @ApiOperation("供货商 分管人动态漏斗")
    @PostMapping("/supplier/funnel/changeUser")
    public BaseResult<Page<SysUser>> supplierChangeUserFunnel(@RequestBody BpArchivesChatPageReqVo reqVo) {
        return bpArchivesChatService.supplierChangeUserFunnel(reqVo);
    }

    @ApiOperation("供货商 分类动态漏斗")
    @PostMapping("/supplier/funnel/category")
    public BaseResult<Page<BpCategory>> supplierCategoryFunnel(@RequestBody BpArchivesChatPageReqVo reqVo) {
        return bpArchivesChatService.supplierCategoryFunnel(reqVo);
    }

    @ApiOperation("供货商 联系人权限校验")
    @GetMapping("/supplier/permission/check/{id}")
    public BaseResult<String> supplierPermissionCheck(@PathVariable("id") Long id) {
        return bpArchivesChatService.supplierPermissionCheck(id);
    }

    @ApiOperation("承运商 分页查询列表")
    @PostMapping("/carrier/page")
    public BaseResult<Page<BpArchivesChatPageVo>> carrierPage(@RequestBody BpArchivesChatPageReqVo reqVo) {
        return bpArchivesChatService.carrierPage(reqVo);
    }

    @ApiOperation("承运商 分管人动态漏斗")
    @PostMapping("/carrier/funnel/changeUser")
    public BaseResult<Page<SysUser>> carrierChangeUserFunnel(@RequestBody BpArchivesChatPageReqVo reqVo) {
        return bpArchivesChatService.carrierChangeUserFunnel(reqVo);
    }

    @ApiOperation("承运商 分类动态漏斗")
    @PostMapping("/carrier/funnel/category")
    public BaseResult<Page<BpCategory>> carrierCategoryFunnel(@RequestBody BpArchivesChatPageReqVo reqVo) {
        return bpArchivesChatService.carrierCategoryFunnel(reqVo);
    }

    @ApiOperation("承运商 联系人权限校验")
    @GetMapping("/carrier/permission/check/{id}")
    public BaseResult<String> carrierPermissionCheck(@PathVariable("id") Long id) {
        return bpArchivesChatService.carrierPermissionCheck(id);
    }


    @ApiOperation("服务商 分页查询列表")
    @PostMapping("/dealings/page")
    public BaseResult<Page<BpArchivesChatPageVo>> dealingsPage(@RequestBody BpArchivesChatPageReqVo reqVo) {
        return bpArchivesChatService.dealingsPage(reqVo);
    }

    @ApiOperation("服务商 分管人动态漏斗")
    @PostMapping("/dealings/funnel/changeUser")
    public BaseResult<Page<SysUser>> dealingsChangeUserFunnel(@RequestBody BpArchivesChatPageReqVo reqVo) {
        return bpArchivesChatService.dealingsChangeUserFunnel(reqVo);
    }

    @ApiOperation("服务商 分类动态漏斗")
    @PostMapping("/dealings/funnel/category")
    public BaseResult<Page<BpCategory>> dealingsCategoryFunnel(@RequestBody BpArchivesChatPageReqVo reqVo) {
        return bpArchivesChatService.dealingsCategoryFunnel(reqVo);
    }

    @ApiOperation("服务商 联系人权限校验")
    @GetMapping("/dealings/permission/check/{id}")
    public BaseResult<String> dealingsPermissionCheck(@PathVariable("id") Long id) {
        return bpArchivesChatService.dealingsPermissionCheck(id);
    }

}
