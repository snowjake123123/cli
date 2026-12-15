package com.huake.erp.mail.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.api.dto.GetRestrictCreateArchivesMailDto;
import com.huake.erp.mail.api.dto.MailAccountSettingDto;
import com.huake.erp.mail.api.dto.SelectRestrictCreateArchivesDto;
import com.huake.erp.mail.entity.MailAccountSetting;
import com.huake.erp.mail.enums.MailRestrictArchiveTypeEnum;
import com.huake.erp.mail.api.enums.MailSettingTypeEnum;
import com.huake.erp.mail.service.MailAccountSettingService;
import com.huake.erp.mail.vo.account.MailAccountSettingSearchVo;
import com.huake.erp.mail.vo.account.MailAccountSettingVo;
import com.huake.erp.model.base.annotation.IgnoreAuth;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 邮箱账号设置(限制建档、建档例外、黑名单、自动清理）(MailAccountSetting)表控制层
 *
 * @author sunxk
 * @since 2023-02-02
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "setting")
@Api(tags = "邮箱账号设置管理")
public class MailAccountSettingController {

    @Resource
    private MailAccountSettingService mailAccountSettingService;

    /**
     * 分页查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "分页列表")
    public BaseResult<Page<MailAccountSettingVo>> queryByPage(@RequestBody MailAccountSettingSearchVo searchVo, @RequestParam(value = "type") Integer type) {
        searchVo.setType(type);
        return this.mailAccountSettingService.getPage(searchVo);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "邮箱账号设置详情")
    public BaseResult<MailAccountSettingVo> queryById(@PathVariable("id") Long id) {
        return this.mailAccountSettingService.queryById(id);
    }


    /**
     * 新增数据
     *
     * @param mailAccountSetting 实体
     * @return 新增结果
     */
    @PostMapping("add")
    @ApiOperation(value = "新增邮箱账号设置")
    @SysLog(value = "新增邮箱账号设置", logType = LogEnumType.INSERT)
    public BaseResult<Object> add(@Validated @RequestBody MailAccountSetting mailAccountSetting) {
        if (MailSettingTypeEnum.RESTRICT.getKey() == mailAccountSetting.getType()) {
            mailAccountSetting.setRestrictArchiveType(MailRestrictArchiveTypeEnum.USER_ADD_MAIL.getKey());
        }
        return this.mailAccountSettingService.insert(mailAccountSetting);
    }

    /**
     * 编辑数据
     *
     * @param mailAccountSetting 实体
     * @return 编辑结果
     */
    @PostMapping("edit")
    @ApiOperation(value = "编辑邮箱账号设置")
    @SysLog(value = "编辑邮箱账号设置", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@Validated({UpdateGroup.class})
                                   @RequestBody MailAccountSetting mailAccountSetting) {
        return this.mailAccountSettingService.update(mailAccountSetting);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete/{type}")
    @ApiOperation(value = "删除邮箱账号设置")
    @SysLog(value = "删除邮箱账号设置", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteById(@PathVariable(value = "type") Integer type, @RequestBody List<Long> idList) {
        return this.mailAccountSettingService.deleteByIds(type, idList);
    }

    /**
     * 根据类型获取邮件设置
     *
     * @param orgId               组织ID
     * @param mailSettingTypeList 邮件设置类型列表
     * @return 邮件设置列表
     */
    @IgnoreAuth
    @PostMapping("getMailSettingByTypes")
    @ApiOperation(value = "根据类型获取邮件设置")
    public BaseResult<List<MailAccountSettingDto>> getMailSettingByTypes(@RequestParam("orgId") Long orgId,
                                                                       @RequestBody List<Integer> mailSettingTypeList) {
        List<MailAccountSetting> settings = mailAccountSettingService.getMailSettingByTypes(orgId, mailSettingTypeList);
        List<MailAccountSettingDto> dtoList = settings.stream().map(s -> {
            MailAccountSettingDto dto = new MailAccountSettingDto();
            org.springframework.beans.BeanUtils.copyProperties(s, dto);
            return dto;
        }).collect(Collectors.toList());
        return BaseResult.ofSuccess(dtoList);
    }

    /**
     * 查询邮箱账号是否可以建档
     *
     * @param orgId       组织ID
     * @param fromAddress 发件地址
     * @return 邮件设置列表
     */
    @IgnoreAuth
    @PostMapping("mailAccountCanArchives")
    @ApiOperation(value = "查询邮箱账号是否可以建档")
    public BaseResult<Boolean> mailAccountCanArchives(@RequestParam("orgId") Long orgId,
                                                      @RequestParam("fromAddress") String fromAddress) {
        return BaseResult.ofSuccess(mailAccountSettingService.mailAccountCanArchives(orgId, fromAddress));
    }

    /**
     * 根据邮箱账号查询设置
     *
     * @param mailAccountList 邮箱账号列表
     * @return 邮件设置列表
     */
    @PostMapping("queryByMailAccounts")
    @ApiOperation(value = "根据邮箱账号查询设置")
    public BaseResult<List<MailAccountSettingDto>> queryByMailAccounts(@RequestBody Set<String> mailAccountList) {
        List<MailAccountSetting> settings = mailAccountSettingService.queryByMailAccounts(mailAccountList);
        List<MailAccountSettingDto> dtoList = settings.stream().map(s -> {
            MailAccountSettingDto dto = new MailAccountSettingDto();
            org.springframework.beans.BeanUtils.copyProperties(s, dto);
            return dto;
        }).collect(Collectors.toList());
        return BaseResult.ofSuccess(dtoList);
    }

    /**
     * 查询限制创建档案
     *
     * @param reqDto 请求参数
     * @return 统计数量
     */
    @IgnoreAuth
    @PostMapping("selectRestrictCreateArchives")
    @ApiOperation(value = "查询限制创建档案")
    public BaseResult<Long> selectRestrictCreateArchives(@RequestBody SelectRestrictCreateArchivesDto reqDto) {
        return BaseResult.ofSuccess(mailAccountSettingService.selectRestrictCreateArchives(reqDto));
    }

    /**
     * 获取限制创建档案邮件
     *
     * @param reqDto 请求参数
     * @return 邮件地址列表
     */
    @IgnoreAuth
    @PostMapping("getRestrictCreateArchivesMail")
    @ApiOperation(value = "获取限制创建档案邮件")
    public BaseResult<List<String>> getRestrictCreateArchivesMail(@RequestBody GetRestrictCreateArchivesMailDto reqDto) {
        return BaseResult.ofSuccess(mailAccountSettingService.getRestrictCreateArchivesMail(reqDto));
    }

}


