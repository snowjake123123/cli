package com.huake.erp.mail.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.service.MailTemplateService;
import com.huake.erp.mail.vo.MailCommonSortVo;
import com.huake.erp.mail.vo.MailTemplateMigrateReqVo;
import com.huake.erp.mail.vo.MailTemplateMigrateRespVo;
import com.huake.erp.mail.vo.MailTemplateReqVo;
import com.huake.erp.mail.vo.MailTemplateVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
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
 * 邮件模板信息表(MailTemplate)表控制层
 *
 * @author sunxk
 * @since 2023-02-07
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "template/")
@Api(tags = "邮件模板")
public class MailTemplateController {

    @Resource
    private MailTemplateService mailTemplateService;

    /**
     * 分页查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页列表查询")
    public BaseResult<Page<MailTemplateVo>> getPage(@RequestBody MailTemplateReqVo reqVo) {
        return this.mailTemplateService.getPage(reqVo);
    }


    /**
     * 列表查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "列表查询")
    public BaseResult<List<MailTemplateVo>> getList(@RequestBody MailTemplateReqVo reqVo) {
        return this.mailTemplateService.getList(reqVo);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询详情")
    public BaseResult<MailTemplateVo> queryById(@PathVariable("id") Long id) {
        return this.mailTemplateService.queryDetailById(id);
    }

    /**
     * 新增数据
     *
     * @param mailTemplate 实体
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增邮件模板信息")
    @SysLog(value = "新增邮件模板信息", logType = LogEnumType.INSERT)
    public BaseResult<Integer> add(@Validated @RequestBody MailTemplateVo mailTemplate) {
        return this.mailTemplateService.insert(mailTemplate);
    }

    /**
     * 编辑数据
     *
     * @param mailTemplate 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit")
    @ApiOperation(value = "编辑邮件模板信息")
    @SysLog(value = "编辑邮件模板信息", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@Validated({UpdateGroup.class}) @RequestBody MailTemplateVo mailTemplate) {
        return this.mailTemplateService.update(mailTemplate);
    }

    /**
     * 删除数据
     *
     * @param ids 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除邮件模板信息")
    @SysLog(value = "删除邮件模板信息", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteByIds(@RequestBody List<Long> ids) {
        return this.mailTemplateService.deleteByIds(ids);
    }

    /**
     * 设置默认邮箱模板
     *
     * @param id 主键
     * @return 是否成功
     */
    @PostMapping(value = "default/{id}")
    @ApiOperation(value = "设置默认邮箱模板")
    @SysLog(value = "设置默认邮箱模板", logType = LogEnumType.UPDATE)
    public BaseResult<Object> setDefault(@PathVariable("id") Long id) {
        return this.mailTemplateService.setDefault(id);
    }

    /**
     * 邮箱模板排序
     *
     * @return 排序结果
     */
    @PostMapping(value = "sort")
    @ApiOperation(value = "邮箱模板排序")
    @SysLog(value = "邮箱模板排序", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> sortAccount(@RequestBody List<MailCommonSortVo> sortVos) {
        return BaseResult.ofSuccess(mailTemplateService.sort(sortVos));
    }

    /**
     * 更新邮件模板使用次数
     *
     * @param templateId 模板id
     * @return 新增结果
     */
    @PostMapping(value = "update/{templateId}/frequency")
    @ApiOperation(value = "更新邮件模板使用次数")
    @SysLog(value = "更新邮件模板使用次数", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> updateTemplateUseFrequency(@PathVariable("templateId") Long templateId) {
        return this.mailTemplateService.updateTemplateUseFrequency(templateId);
    }

    /**
     * 迁移邮件模板
     *
     * @param reqVo 迁移参数
     * @return 迁移结果
     */
    @PostMapping(value = "migrate")
    @ApiOperation(value = "迁移邮件模板")
    @SysLog(value = "迁移邮件模板", logType = LogEnumType.UPDATE)
    public BaseResult<MailTemplateMigrateRespVo> migrate(@Validated @RequestBody MailTemplateMigrateReqVo reqVo) {
        return mailTemplateService.migrate(reqVo);
    }

}

