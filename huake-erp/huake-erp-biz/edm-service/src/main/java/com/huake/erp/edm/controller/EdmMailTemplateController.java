package com.huake.erp.edm.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.service.EdmMailTemplateService;
import com.huake.erp.edm.vo.EdmMailTemplateReqVo;
import com.huake.erp.edm.vo.EdmMailTemplateRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.edm.entity.EdmMailTemplate;
import com.huake.erp.model.edm.vo.EdmMailTemplateSearchVo;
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
import javax.validation.Valid;
import java.util.List;

/**
 * 邮件营销模板信息表(EdmMailTemplate)表控制层
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@RestController
@Api(tags = "邮件营销模板信息表管理")
@RequestMapping(ApiUrlConstant.EDM_MAIL + "template")
public class EdmMailTemplateController {

    /**
     * 服务对象
     */
    @Resource
    private EdmMailTemplateService edmMailTemplateService;

    /**
     * 查询邮件营销模板列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "邮件营销模板列表")
    public BaseResult<List<EdmMailTemplate>> getTemplateList(@Validated @RequestBody EdmMailTemplateSearchVo searchVo) {
        return BaseResult.ofSuccess(edmMailTemplateService.getTemplateList(searchVo));
    }

    /**
     * 分页查询邮件营销模板
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "邮件营销模板分页")
    public BaseResult<Page<EdmMailTemplateRespVo>> getTemplatePage(@Validated @RequestBody EdmMailTemplateSearchVo searchVo) {
        return edmMailTemplateService.getTemplatePage(searchVo);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询邮件营销模板信息表详情")
    @SysLog(value = "查询邮件营销模板信息表详情", logType = LogEnumType.QUERY)
    public BaseResult<EdmMailTemplateRespVo> getEdmMailTemplateById(@PathVariable Long id) {
        return edmMailTemplateService.getEdmMailTemplateById(id);
    }

    /**
     * 新增邮件营销模板
     *
     * @param edmMailTemplateVo 实体
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增邮件营销模板")
    @SysLog(value = "新增邮件营销模板", logType = LogEnumType.INSERT)
    public BaseResult<EdmMailTemplate> insert(@Valid @RequestBody EdmMailTemplateReqVo edmMailTemplateVo) {
        return edmMailTemplateService.insert(edmMailTemplateVo);
    }

    /**
     * 修改邮件营销模板
     *
     * @param edmMailTemplateVo 实体
     * @return 编辑结果
     */
    @PostMapping("update")
    @ApiOperation(value = "修改邮件营销模板")
    @SysLog(value = "修改邮件营销模板", logType = LogEnumType.UPDATE)
    public BaseResult<EdmMailTemplate> update(@Validated({UpdateGroup.class}) @RequestBody EdmMailTemplateReqVo edmMailTemplateVo) {
        return edmMailTemplateService.update(edmMailTemplateVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("delete/{templateType}")
    @ApiOperation(value = "删除邮件营销模板信息表")
    @SysLog(value = "删除邮件营销模板信息表", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@PathVariable(value = "templateType") Integer templateType, @RequestBody List<Long> idList) {
        return edmMailTemplateService.delete(templateType, idList);
    }


}


