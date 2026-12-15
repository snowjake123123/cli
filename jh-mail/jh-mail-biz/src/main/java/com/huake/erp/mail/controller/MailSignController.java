package com.huake.erp.mail.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.service.MailSignService;
import com.huake.erp.mail.vo.sign.MailSignMigrateReqVo;
import com.huake.erp.mail.vo.sign.MailSignMigrateRespVo;
import com.huake.erp.mail.vo.sign.MailSignReqVo;
import com.huake.erp.mail.vo.sign.MailSignVariableVo;
import com.huake.erp.mail.vo.sign.MailSignVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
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
 * 邮箱签名(MailSign)表控制层
 *
 * @author sunxk
 * @since 2023-02-16
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "sign/")
@Api(tags = "邮箱签名")
public class MailSignController {

    @Resource
    private MailSignService mailSignService;

    /**
     * 分页查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "邮箱签名分页查询")
    public BaseResult<Page<MailSignVo>> getPage(@RequestBody MailSignReqVo reqVo) {
        return this.mailSignService.getPage(reqVo);
    }


    /**
     * 查询我可用的邮箱签名
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("getAvailableSign")
    @ApiOperation(value = "查询我可用的邮箱签名")
    public BaseResult<Page<MailSignVo>> getAvailableSign(@RequestBody MailSignReqVo reqVo) {
        return this.mailSignService.getAvailableSign(reqVo);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询邮箱签名详情")
    public BaseResult<MailSignVo> queryById(@PathVariable("id") Long id) {
        return this.mailSignService.queryById(id);
    }


    /**
     * 查询邮箱签名变量
     *
     * @return 签名变量
     */
    @GetMapping("get/variable")
    @ApiOperation(value = "查询邮箱签名变量")
    public BaseResult<List<MailSignVariableVo>> getVariableList() {
        return mailSignService.getVariableList();
    }


    /**
     * 查询邮箱签名内容
     *
     * @param signId 签名id
     * @return 签名变量
     */
    @GetMapping("getSignContent")
    @ApiOperation(value = "查询邮箱签名内容")
    public BaseResult<MailSignVo> getSignContent(@RequestParam(value = "accountId", required = false) Long accountId,
                                                 @RequestParam(value = "signId", required = false) Long signId) {
        return mailSignService.getSignContent(accountId, signId);
    }

    /**
     * 新增数据
     *
     * @param mailSign 实体
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增邮箱签名")
    @SysLog(value = "新增邮箱签名", logType = LogEnumType.INSERT)
    public BaseResult<Integer> add(@Validated @RequestBody MailSignVo mailSign) {
        return this.mailSignService.insert(mailSign);
    }

    /**
     * 编辑数据
     *
     * @param mailSign 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit")
    @ApiOperation(value = "编辑邮箱签名")
    @SysLog(value = "编辑邮箱签名", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(@Validated({UpdateGroup.class}) @RequestBody MailSignVo mailSign) {
        return this.mailSignService.update(mailSign);
    }

    /**
     * 删除数据
     *
     * @param ids 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除邮箱签名")
    @SysLog(value = "删除邮箱签名", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteByIds(@RequestBody List<Long> ids) {
        return this.mailSignService.deleteByIds(ids);
    }

    /**
     * 设置默认邮箱模板
     *
     * @param id 主键
     * @return 是否成功
     */
    @PostMapping(value = "default/{id}")
    @ApiOperation(value = "设置默认邮箱签名")
    @SysLog(value = "设置默认邮箱签名", logType = LogEnumType.UPDATE)
    public BaseResult<Object> setDefault(@PathVariable("id") Long id) {
        return this.mailSignService.setDefault(id);
    }


    /**
     * 邮箱签名启用|停用
     *
     * @return int
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "邮箱签名|启用或禁用", notes = "EnableOrDisableReqVo")
    @SysLog(value = "邮箱签名启用|停用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return mailSignService.enableOrDisable(reqVo);
    }

    /**
     * 迁移邮件签名
     *
     * @param reqVo 迁移参数
     * @return 迁移结果
     */
    @PostMapping(value = "migrate")
    @ApiOperation(value = "迁移邮件签名")
    @SysLog(value = "迁移邮件签名", logType = LogEnumType.UPDATE)
    public BaseResult<MailSignMigrateRespVo> migrate(@Validated @RequestBody MailSignMigrateReqVo reqVo) {
        return mailSignService.migrate(reqVo);
    }


}

