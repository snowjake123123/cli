package com.huake.erp.system.controller;


import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.req.DeleteReqVo;
import com.huake.erp.model.system.vo.req.SysContactPhoneVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.system.service.SysContactService;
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
import java.util.Set;

/**
 * 联系人信息表(SysContact)表控制层
 *
 * @author kimi
 * @since 2022-11-29
 */
@RestController
@RequestMapping(value = {ApiUrlConstant.SYSTEM + "contact", ApiUrlConstant.COMMON + "contact"})
@Api(tags = "联系人信息表管理")
public class SysContactController {
    /**
     * 服务对象
     */
    @Resource
    private SysContactService sysContactService;

    /**
     * 回填联系方式校验
     *
     * @param contactTypeFiledValue 校验的实体类
     * @return 校验结果
     */
    @PostMapping("checkContactType")
    @ApiOperation(value = "回填联系方式校验", notes = "contactTypeFiledValue")
    public BaseResult<Object> checkContactType(@Validated @RequestBody ContactTypeFiledValue contactTypeFiledValue) {
        return sysContactService.checkContactType(contactTypeFiledValue);
    }

    /**
     * 对联系人的联系方式回填
     *
     * @param contactTypeFiledValue 校验的实体类
     * @return 校验结果
     */
    @PostMapping("updateContactType")
    @ApiOperation(value = "对联系人的联系方式回填", notes = "contactTypeFiledValue")
    public BaseResult<Object> updateContactType(@Validated @RequestBody ContactTypeFiledValue contactTypeFiledValue) {
        return BaseResult.ofSuccess(sysContactService.updateContactType(contactTypeFiledValue));
    }

    /**
     * 对联系人进行校验
     *
     * @param sysContactVo 校验的实体类
     * @return 校验结果
     */
    @PostMapping("check")
    @ApiOperation(value = "对联系人进行校验", notes = "sysContactVo")
    public BaseResult<Object> check(@Validated @RequestBody SysContactVo sysContactVo) {
        return sysContactService.check(sysContactVo, sysContactVo.getModuleId());
    }

    /**
     * 对客户联系人其他联系方式进行校验
     *
     * @param contactTypeFiledValue 校验的实体类
     * @return 校验结果
     */
    @PostMapping("customer/other/duplication/check")
    @ApiOperation(value = "对联系人其他联系方式进行校验", notes = "contactTypeFiledValue")
    public BaseResult<Object> customerOtherDuplicationCheck(@RequestBody ContactTypeFiledValue contactTypeFiledValue) {
        return sysContactService.customerOtherDuplicationCheck(contactTypeFiledValue, null);
    }

    /**
     * 对客户联系人邮箱进行校验
     *
     * @param sysContactVo 校验的实体类
     * @return 校验结果
     */
    @PostMapping("customer/mail/duplication/check")
    @ApiOperation(value = "对客户联系人邮箱进行校验", notes = "sysContactVo")
    public BaseResult<Object> customerMailDuplicationCheck(@RequestBody SysContactVo sysContactVo) {
        return sysContactService.customerMailDuplicationCheck(sysContactVo);
    }

    /**
     * 对客户联系人邮箱限制、疑似建档进行校验
     *
     * @param sysContactVo 校验的实体类
     * @return 校验结果
     */
    @PostMapping("customer/mail/restrict/check")
    @ApiOperation(value = "对客户联系人邮箱限制、疑似建档进行校验", notes = "sysContactVo")
    public BaseResult<Object> customerMailRestrictCheck(@RequestBody SysContactVo sysContactVo) {
        return sysContactService.customerMailRestrictCheck(sysContactVo);
    }

    /**
     * 通过模块id列表查询
     *
     * @param moduleId 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "通过模块id列表查询联系人信息表", notes = "moduleId")
    public BaseResult<List<SysContactVo>> getList(
            @RequestParam("moduleId") Long moduleId,
            @RequestParam(value = "status", required = false) Integer status) {
        return sysContactService.getContactList(moduleId, status);
    }

    /**
     * 通过模块id列表查询联系电话
     *
     * @param moduleId 筛选条件
     * @return 查询结果
     */
    @GetMapping("list/phone")
    @ApiOperation(value = "通过模块id列表查询联系人联系电话", notes = "id")
    public BaseResult<List<SysContactPhoneVo>> phone(
            @RequestParam(value = "id", required = false) Long moduleId) {
        return sysContactService.phone(moduleId);
    }

    /**
     * 通过模块id列表查询
     *
     * @param moduleIds 筛选条件
     * @return 查询结果
     */
    @PostMapping("enable/list/moduleIds")
    @ApiOperation(value = "通过模块id列表查询联系人信息表", notes = "moduleId")
    public BaseResult<List<SysContactVo>> getEnableContactListByModuleIds(
            @RequestBody List<Long> moduleIds) {
        return BaseResult.ofSuccess(sysContactService.getEnableContactListByModuleIds(moduleIds));
    }

    /**
     * 通过主键查询单条数据
     *
     * @param contactId 主键
     * @return 单条数据
     */
    @GetMapping("detail/{contactId}")
    @ApiOperation(value = "查询单条联系人信息表", notes = "SysContact")
    public BaseResult<SysContactVo> selectOne(
            @PathVariable("contactId") Long contactId) {
        return sysContactService.getContactOne(contactId);
    }

    /**
     * 新增数据
     *
     * @param sysContactVo 实体
     * @return 新增结果
     */
    @PostMapping("insert")
    @SysLog(value = "新增", logType = LogEnumType.INSERT)
    @ApiOperation(value = "新增", notes = "contactVo")
    public BaseResult<Object> add(
            @Validated({InsertGroup.class})
            @RequestBody SysContactVo sysContactVo) {
        return sysContactService.insert(sysContactVo);
    }

    /*
     */

    /**
     * 编辑数据
     *
     * @param sysContactVo 实体
     * @return 编辑结果
     */
    @PostMapping("update")
    @SysLog(value = "更新", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "更新", notes = "contactEditVo")
    public BaseResult<Object> edit(
            @Validated({UpdateGroup.class})
            @RequestBody SysContactVo sysContactVo) {
        return sysContactService.update(sysContactVo);
    }

    /**
     * 删除数据
     *
     * @param deleteReqVo rucan
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @SysLog(value = "批量删除", logType = LogEnumType.DEL)
    @ApiOperation(value = "批量删除", notes = "idList")
    public BaseResult<Object> delete(@Validated @RequestBody DeleteReqVo deleteReqVo) {
        return sysContactService.delete(deleteReqVo);
    }

    /**
     * 启用及禁用
     *
     * @param reqVo 启用禁用视图
     * @return 是否成功
     */
    @PostMapping("enableOrDisable")
    @SysLog(value = "启用及禁用", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "启用及禁用 0启用1禁用", notes = "reqVo")
    public BaseResult<Integer> enableOrDisable(
            @Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return sysContactService.enableOrDisable(reqVo);
    }

    /**
     * 根据模块id集合批量删除数据
     *
     * @param moduleIdList 模块id集合
     * @return 是否成功
     */
    @PostMapping("deleteByModuleIdList")
    @SysLog(value = "根据模块id集合批量删除数据", logType = LogEnumType.DEL)
    @ApiOperation(value = "根据模块id集合批量删除数据", notes = "moduleIdList")
    public BaseResult<Object> deleteByModuleIdList(@RequestBody List<Long> moduleIdList) {
        return sysContactService.deleteByModuleIdList(moduleIdList);
    }

    /**
     * 订单获取联系人信息 先取默认地址 后取最新的地址
     *
     * @param moduleId 模块id
     * @return 联系人信息
     */
    @GetMapping("/address/{moduleId}")
    @SysLog(value = "订单获取联系人信息", logType = LogEnumType.UPDATE)
    @ApiOperation(value = "订单获取联系人信息", notes = "reqVo")
    public BaseResult<SysContactVo> getOrderAddressByModuleId(
            @PathVariable("moduleId") Long moduleId) {
        return sysContactService.getContactListByModuleId(moduleId);
    }

    /**
     * 通过联系|备用邮箱账号获取联系人信息
     *
     * @param mailAddress 联系|备用邮箱账号集合
     * @return 联系人信息
     */
    @PostMapping("get/contact/address")
    @ApiOperation(value = "通过联系|备用邮箱账号获取联系人信息", notes = "reqVo")
    public BaseResult<List<SysContact>> getContactByMailAddress(@RequestBody Set<String> mailAddress) {
        return BaseResult.ofSuccess(sysContactService.searchMailFromArchivesInfo(mailAddress));
    }

    /**
     * 获取所有租户联系人邮箱
     *
     * @return 联系人邮箱集合
     */
    @GetMapping("getAllTenContactMails")
    @ApiOperation(value = "获取所有租户联系人邮箱")
    public BaseResult<Set<String>> getAllTenContactMails() {
        return BaseResult.ofSuccess(sysContactService.getAllTenContactMails());
    }

    /**
     * 根据常用邮箱及类型查询联系人信息
     *
     * @param mailList 常用邮箱集合
     * @return 符合条件的联系人信息
     */
    @PostMapping("searchContactByMails")
    @ApiOperation(value = "根据常用邮箱及类型查询联系人信息")
    public BaseResult<List<SysContact>> searchContactByMails(@RequestBody Set<String> mailList) {
        return BaseResult.ofSuccess(sysContactService.searchContactByMails(mailList));
    }

    /**
     * 通过模块id集合查询联系人列表
     *
     * @param moduleIds 模块ids
     * @return 实例对象列表
     */
    @PostMapping("getContactsByModuleIds")
    @ApiOperation(value = "通过模块id集合查询联系人列表")
    public BaseResult<List<SysContactVo>> getContactsByModuleIds(@RequestBody List<Long> moduleIds) {
        return BaseResult.ofSuccess(sysContactService.getContactsByModuleIds(moduleIds));
    }

    /**
     * 根据常用邮箱及类型查询联系人信息
     *
     * @param mailSuffixList 常用邮箱尾缀集合
     * @return 符合条件的联系人信息
     */
    @PostMapping("searchContactByMailDomain")
    @ApiOperation(value = "根据常用邮箱尾缀查询联系人信息")
    public BaseResult<List<SysContact>> searchContactByMailDomain(@RequestBody List<String> mailSuffixList) {
        return BaseResult.ofSuccess(sysContactService.searchContactByMailDomain(mailSuffixList));
    }

}

