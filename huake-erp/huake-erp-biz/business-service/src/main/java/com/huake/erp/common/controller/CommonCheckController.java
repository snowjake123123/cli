package com.huake.erp.common.controller;

import com.huake.erp.common.service.CommonCheckService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * 公共校验方法
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-03-04
 */
@Api(tags = "公共校验方法")
@RestController
@RequestMapping(ApiUrlConstant.COMMON + "check")
public class CommonCheckController {

    @Resource
    private CommonCheckService commonCheckService;

    /**
     * 校验部门或岗位的状态-是否被禁用
     *
     * @param type          0-部门 1-岗位
     * @param deptOrPostIds 部门或岗位id集合
     * @return BaseResult
     */
    @ApiOperation(value = "校验部门或岗位的状态-是否被禁用")
    @PostMapping("/deptOrPost/status/{type}")
    public BaseResult<Boolean> checkDeptOrPostStatus(@PathVariable("type") Integer type,
                                                     @RequestBody List<Long> deptOrPostIds) {
        return commonCheckService.checkDeptOrPostStatus(type, deptOrPostIds);
    }

    /**
     * 产品引用校验必填项
     *
     * @param id 产品id
     * @return BaseResult
     */
    @ApiOperation(value = "产品引用校验必填项")
    @PostMapping("/product/reference/check/{id}")
    public BaseResult<Boolean> pdReferenceCheck(@PathVariable("id") Long id) {
        return commonCheckService.pdReferenceCheck(id);
    }

    /**
     * 产品引用校验必填项
     *
     * @param ids 产品ids
     * @return BaseResult
     */
    @ApiOperation(value = "产品引用校验ids必填项")
    @PostMapping("/product/reference/checkIds")
    public BaseResult<List<Long>> pdReferenceCheckIds(@RequestBody List<Long> ids) {
        return commonCheckService.pdReferenceCheckIds(ids);
    }

    @ApiOperation(value = "获取产品档案引用必填校验配置")
    @PostMapping("/product/reference/setting")
    public BaseResult<Boolean> getPdReferenceSetting() {
        return commonCheckService.getPdReferenceSetting();
    }

}
