package com.huake.erp.product.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.service.PdImgAlbumRelationItemService;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.vo.req.PdImgAlbumRelationMainImgReqVo;
import com.huake.erp.product.vo.req.PdImgAlbumRelationRemoveImgVo;
import com.huake.erp.product.vo.req.PdImgAlbumUploadMainImgReqVo;
import com.huake.erp.product.vo.resp.PdImgAlbumRelationVo;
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
 * 产品图片信息表 服务类
 *
 * @author heyangyang
 * @since 2024-03-29
 */
@RestController
@RequestMapping(ApiUrlConstant.PRODUCT + "album/relation")
@Api(tags = "产品档案图集信息")
public class PdImgAlbumRelationController {

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private PdImgAlbumRelationItemService pdImgAlbumRelationItemService;

    /**
     * 查询产品关联图集
     *
     * @param pdId 产品id
     * @return 主图路径
     */
    @GetMapping("/img/{pdId}")
    @ApiOperation(value = "查询产品关联图集", notes = "pdAttachment")
    public BaseResult<PdImgAlbumRelationVo> getPdAlbumImg(@PathVariable("pdId") Long pdId) {
        return BaseResult.ofSuccess(pdImgAlbumRelationItemService.getEncapsulationPdAlbumImg(pdId));
    }

    /**
     * 查询产品关联图集
     *
     * @param pdId 产品id
     * @return 主图路径
     */
    @GetMapping("/sku/img/{pdId}")
    @ApiOperation(value = "查询产品下sku关联图集", notes = "pdAttachment")
    public BaseResult<List<PdImgAlbumRelationVo>> getPdAlbumSkuImg(@PathVariable("pdId") Long pdId) {
        return BaseResult.ofSuccess(pdImgAlbumRelationItemService.getPdAlbumSkuImg(pdId));
    }

    /**
     * 设置主图信息
     */
    @PostMapping("main/img")
    @ApiOperation(value = "图集设置|取消设置 主图")
    @SysLog(value = "图集设置|取消设置 主图", logType = LogEnumType.UPDATE)
    public BaseResult<Object> setPdMainImg(@Validated @RequestBody PdImgAlbumRelationMainImgReqVo mainImgReqVo) {
        return pdImgAlbumRelationService.setPdMainImg(mainImgReqVo);
    }

    /**
     * 上传图片并设置主图
     *
     * @param mainImgReqVo 参数
     * @return 是否成功
     */
    @PostMapping("upload/main/img")
    @ApiOperation(value = "上传并设置产品主图信息")
    @SysLog(value = "上传并设置产品主图信息", logType = LogEnumType.UPDATE)
    public BaseResult<Object> uploadAndSetMainImg(@RequestBody PdImgAlbumUploadMainImgReqVo mainImgReqVo) {
        return pdImgAlbumRelationService.uploadAndSetMainImg(mainImgReqVo);
    }

    /**
     * 删除产品档案图片信息
     *
     * @param
     * @return
     */
    @PostMapping("remove/img")
    @ApiOperation(value = "删除产品档案图片信息")
    public BaseResult<Object> deleteImg(@Validated @RequestBody PdImgAlbumRelationRemoveImgVo relationRemoveImgVo) {
        return pdImgAlbumRelationService.deleteByRelationIds(relationRemoveImgVo);
    }

    /**
     * 产品图库 sku删除行
     *
     * @param skuPdIds 产品id
     * @return 主图路径
     */
    @PostMapping("/sku/img/remove")
    @ApiOperation(value = "产品图库 sku删除行")
    @SysLog(value = "产品图库 sku删除行", logType = LogEnumType.DEL)
    public BaseResult<Object> removeSkuImages(@RequestBody List<Long> skuPdIds) {
        return BaseResult.ofSuccess(pdImgAlbumRelationService.removeSkuImages(skuPdIds));
    }


}
