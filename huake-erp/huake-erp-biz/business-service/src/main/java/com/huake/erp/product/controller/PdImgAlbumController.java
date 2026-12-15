package com.huake.erp.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.entity.PdImgAlbum;
import com.huake.erp.product.entity.PdImgAlbumRelation;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdImgAlbumService;
import com.huake.erp.product.vo.req.PdImgAlbumRelationPdSearchVo;
import com.huake.erp.product.vo.req.PdImgAlbumSearchVo;
import com.huake.erp.product.vo.req.PdImgAlbumUpsertVo;
import com.huake.erp.product.vo.resp.PdImgAlbumRelationPdRespVo;
import com.huake.erp.product.vo.resp.PdImgAlbumVo;
import com.huake.erp.product.vo.resp.PdImgItemVo;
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
 * 产品图集表(PdImgItemUpsertVoPdImgItemUpsertVo)表控制层
 *
 * @author sunxk
 * @since 2023-10-31
 */
@RestController
@RequestMapping(ApiUrlConstant.PRODUCT + "album")
@Api(tags = "产品图集")
public class PdImgAlbumController {

    @Resource
    private PdImgAlbumService pdImgAlbumService;

    @Resource
    private PdImgAlbumRelationService imgAlbumRelationService;

    /**
     * 产品图集分页查询
     *
     * @param pageVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "产品图集分页查询")
    public BaseResult<Page<PdImgAlbumVo>> getPage(@RequestBody PdImgAlbumSearchVo pageVO) {
        return pdImgAlbumService.getPage(pageVO);
    }

    /**
     * 查询产品图集详情
     *
     * @param albumId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{albumId}")
    @ApiOperation(value = "查询产品图集详情")
    public BaseResult<PdImgAlbumVo> queryDetailById(@PathVariable("albumId") Long albumId) {
        return pdImgAlbumService.queryDetailById(albumId);
    }

    /**
     * 查询产品图集详情内关联产品
     *
     * @param searchVo 主键
     * @return 单条数据
     */
    @PostMapping("detail/relationPd")
    @ApiOperation(value = "查询产品图集详情内关联产品")
    public BaseResult<Page<PdImgAlbumRelationPdRespVo>> relationPds(@RequestBody PdImgAlbumRelationPdSearchVo searchVo) {
        return pdImgAlbumService.relationPds(searchVo);
    }

    /**
     * 新增数据
     *
     * @param upsertVo 实体
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增产品图集表")
    @SysLog(value = "新增产品图集表", logType = LogEnumType.INSERT)
    public BaseResult<PdImgAlbum> add(@Validated @RequestBody PdImgAlbumUpsertVo upsertVo) {
        return pdImgAlbumService.add(upsertVo);
    }

    /**
     * 编辑数据
     *
     * @param itemUpsertVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit/{albumId}")
    @ApiOperation(value = "编辑产品图集表")
    @SysLog(value = "编辑产品图集表", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(@PathVariable("albumId") Long albumId,
                                    @Validated @RequestBody PdImgAlbumUpsertVo itemUpsertVo) {
        itemUpsertVo.setAlbumId(albumId);
        return pdImgAlbumService.edit(itemUpsertVo);
    }

    /**
     * 查询产品关联图库
     *
     * @param pdId 产品id
     * @return 主图路径
     */
    @GetMapping("getPdAlbumImg/{pdId}")
    @ApiOperation(value = "查询产品关联图库", notes = "pdAttachment")
    @SysLog(value = "查询产品关联图库", logType = LogEnumType.QUERY)
    public BaseResult<List<PdImgItemVo>> getPdAlbumImg(@PathVariable("pdId") Long pdId) {
        return BaseResult.ofSuccess(pdImgAlbumService.getPdAlbumImg(pdId));
    }

    /**
     * 查询产品主图路径
     *
     * @param pdId 产品id
     * @return 主图路径
     */
    @GetMapping("getPdMainImg")
    @ApiOperation(value = "查询产品主图路径", notes = "getPdMainImg")
    public BaseResult<String> getPdMainImg(@RequestParam("pdId") Long pdId) {
        return BaseResult.ofSuccess(imgAlbumRelationService.getPdMainImgPathByPdId(pdId));
    }


    /**
     * 保存产品和图集关联关系
     *
     * @param relation 产品和图集关联关系
     * @return 保存结果
     */
    @PostMapping(value = "savePdImgAlbumRelation")
    @ApiOperation(value = "保存产品和图集关联关系")
    @SysLog(value = "保存产品和图集关联关系", logType = LogEnumType.UPDATE)
    public BaseResult<PdImgAlbumRelation> savePdImgAlbumRelation(@Validated @RequestBody PdImgAlbumRelation relation) {
        return BaseResult.ofSuccess(imgAlbumRelationService.savePdImgRelation(relation));
    }


    /**
     * 删除数据
     *
     * @param ids 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除产品图集")
    @SysLog(value = "删除产品图集", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteByIds(@RequestBody List<Long> ids) {
        return pdImgAlbumService.deleteByIds(ids);
    }

}

