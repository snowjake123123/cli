package com.huake.erp.edm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.service.EdmMailAccountService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.api.vo.account.MailAccountTestVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.edm.entity.EdmMailAccount;
import com.huake.erp.model.edm.vo.EdmMailAccountSearchVo;
import com.huake.erp.model.edm.vo.EdmMailAccountUpsertVo;
import com.huake.erp.model.edm.vo.EdmMailAccountVo;
import com.huake.erp.model.edm.vo.EdmMailAuthTestVo;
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
 * EDM营销邮箱账号管理
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@RestController
@RequestMapping(ApiUrlConstant.EDM_MAIL + "account")
@Api(tags = "EDM营销邮箱账号管理")
public class EdmMailAccountController {

    @Resource
    private EdmMailAccountService edmMailAccountService;


    /**
     * 分页查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "分页列表")
    public BaseResult<Page<EdmMailAccount>> getPage(@RequestBody EdmMailAccountSearchVo searchVo) {
        return BaseResult.ofSuccess(edmMailAccountService.getPage(searchVo));
    }


    /**
     * 查询当前用户可用的edm账号列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "getList")
    @ApiOperation(value = "查询当前用户可用的edm账号列表")
    public BaseResult<List<EdmMailAccount>> getList(@RequestBody EdmMailAccountSearchVo searchVo) {
        return BaseResult.ofSuccess(edmMailAccountService.getList(searchVo));
    }


    /**
     * 查询邮箱账号详情
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询邮箱账号详情")
    public BaseResult<EdmMailAccountVo> queryById(@PathVariable("id") Long id) {
        return edmMailAccountService.queryById(id);
    }

    /**
     * 新增邮箱账号
     *
     * @param edmMailAccount 实体
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增邮箱账号")
    @SysLog(value = "新增邮箱账号", logType = LogEnumType.INSERT)
    public BaseResult<EdmMailAccount> add(@Validated @RequestBody EdmMailAccountUpsertVo edmMailAccount) {
        return edmMailAccountService.insert(edmMailAccount);
    }

    /**
     * 编辑邮箱账号
     *
     * @param mailAccount 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit")
    @ApiOperation(value = "编辑邮箱账号")
    @SysLog(value = "编辑邮箱账号", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(@Validated({UpdateGroup.class}) @RequestBody EdmMailAccountUpsertVo mailAccount) {
        return edmMailAccountService.edit(mailAccount);
    }

    /**
     * 删除邮箱账号
     *
     * @param ids 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除邮箱账号")
    @SysLog(value = "删除邮箱账号", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteByIds(@RequestBody List<Long> ids) {
        return edmMailAccountService.deleteByIds(ids);
    }


    /**
     * 设置默认EDM邮箱账号
     *
     * @param accountId 主键
     * @return 是否成功
     */
    @PostMapping(value = "default/{accountId}")
    @ApiOperation(value = "设置默认EDM邮箱账号")
    @SysLog(value = "设置默认邮箱", logType = LogEnumType.UPDATE)
    public BaseResult<Object> setDefault(@PathVariable("accountId") Long accountId) {
        return edmMailAccountService.setDefault(accountId);
    }


    /**
     * 测试edm邮箱账号
     *
     * @param authTestVo 邮箱账号信息
     * @return 收件箱概览信息
     */
    @PostMapping(value = "ping")
    @ApiOperation(value = "测试edm邮箱账号")
    public BaseResult<MailAccountTestVo> test(@Validated @RequestBody EdmMailAuthTestVo authTestVo) {
        return edmMailAccountService.mailAccountTest(authTestVo);
    }

}


