package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.service.FmsCollectionClaimRelateService;
import com.huake.erp.fms.vo.req.FmsCollectionClaimRelatePageVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 收款认领单基础信息表(FmsCollectionClaim)表控制层
 *
 * @author kimi
 * @since 2023-05-25
 */
@RestController
@Api(tags = "收款认领单关联单据")
@RequestMapping(ApiUrlConstant.FMS + "fmsCollectionClaim/relate")
public class FmsCollectionClaimRelateController {
    @Resource
    private FmsCollectionClaimRelateService fmsCollectionClaimRelateService;

    /**
     * 收款认领单关联单据信息
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("/page")
    @ApiOperation("收款认领单关联单据分页数据")
    public BaseResult<Page<FmsCollectionClaimRelate>> pageRelate(@RequestBody FmsCollectionClaimRelatePageVo reqVo) {
        return BaseResult.ofSuccess(fmsCollectionClaimRelateService.pageRelate(reqVo));
    }

}

