package com.huake.erp.common.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.entity.BizLabel;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.common.service.BizLabelRelationService;
import com.huake.erp.common.service.BizLabelService;
import com.huake.erp.common.vo.BizLabelAddVo;
import com.huake.erp.common.vo.BizLabelSearchVo;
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
 * 标签管理表控制层
 *
 * @author kimi
 * @since 2025-10-28
 **/
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "order/label")
@Api(tags = "状态标签管理")
public class BizLabelController {

    @Resource
    private BizLabelService labelService;
    @Resource
    private BizLabelRelationService labelRelationService;

    /**
     * 查询标签列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "getList")
    @ApiOperation(value = "查询标签列表")
    @SysLog(value = "查询标签列表", logType = LogEnumType.QUERY)
    public BaseResult<List<BizLabel>> getList(@RequestBody BizLabelSearchVo searchVo) {
        return BaseResult.ofSuccess(labelService.getList(searchVo));
    }

    /**
     * 创建人漏斗数据
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "creatorFunnel")
    @ApiOperation(value = "创建人漏斗数据")
    @SysLog(value = "创建人漏斗数据", logType = LogEnumType.QUERY)
    public BaseResult<List<SysUserListVo>> creatorFunnel(@RequestBody BizLabelSearchVo searchVo) {
        return BaseResult.ofSuccess(labelService.getCreatorFunnel(searchVo));
    }

    /**
     * 查询标签分页列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "getPage")
    @ApiOperation(value = "查询标签分页列表")
    @SysLog(value = "查询标签分页列表", logType = LogEnumType.QUERY)
    public BaseResult<Page<BizLabel>> getPage(@RequestBody BizLabelSearchVo searchVo) {
        return BaseResult.ofSuccess(labelService.getPage(searchVo));
    }


    /**
     * 标签排序
     *
     * @param sortVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "sort")
    @ApiOperation(value = "标签排序")
    @SysLog(value = "标签排序", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> sort(@RequestBody List<BizLabel> sortVo) {
        return BaseResult.ofSuccess(labelService.sort(sortVo));
    }


    /**
     * 查询标签详情
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询标签详情")
    @SysLog(value = "查询标签详情", logType = LogEnumType.QUERY)
    public BaseResult<BizLabel> queryById(@PathVariable("id") Long id) {
        return labelService.queryById(id);
    }

    /**
     * 新增标签
     *
     * @param label 实体
     * @return 新增结果
     */
    @PostMapping(value = "insert")
    @ApiOperation(value = "新增标签")
    @SysLog(value = "新增标签", logType = LogEnumType.INSERT)
    public BaseResult<BizLabel> add(@Validated @RequestBody BizLabel label) {
        return labelService.insert(label);
    }

    /**
     * 编辑标签
     *
     * @param label 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit")
    @ApiOperation(value = "编辑标签")
    @SysLog(value = "编辑标签", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(@Validated({UpdateGroup.class}) @RequestBody BizLabel label) {
        return labelService.edit(label);
    }

    /**
     * 删除标签
     *
     * @param ids 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除标签")
    @SysLog(value = "删除标签", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteByIds(@RequestBody List<Long> ids) {
        return labelService.deleteByIds(ids);
    }

    /**
     * 加标签
     */
    @PostMapping(value = "addLabel")
    @ApiOperation(value = "加标签")
    @SysLog(value = "加标签", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> addTag(@RequestBody @Validated BizLabelAddVo reqVo) {
        labelService.addTag(reqVo);
        return BaseResult.ofSuccess();
    }

    @GetMapping("query/label")
    @ApiOperation(value = "查询对象包含标签")
    @SysLog(value = "查询对象包含标签", logType = LogEnumType.QUERY)
    public BaseResult<List<BizLabelRelation>> selectLabelByObjId(@RequestParam("objId") Long objId,
                                                                 @RequestParam("objType") Integer objType) {
        return BaseResult.ofSuccess(labelRelationService.selectLabelByObjId(objId, objType));
    }
}


