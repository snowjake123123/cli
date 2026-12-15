package com.huake.erp.mail.controller;

import com.huake.erp.mail.api.dto.MailContactsDto;
import com.huake.erp.mail.entity.MailContacts;
import com.huake.erp.mail.service.MailContactsService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 邮件发送联系人控制器
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "/contacts")
@Slf4j
@Api(tags = "邮件发送联系人服务")
public class MailContactsController {

    @Resource
    private MailContactsService mailContactsService;

    /**
     * 根据邮件ID获取联系地址
     *
     * @param mailIds 邮件ID列表
     * @return 联系地址列表
     */
    @PostMapping("getContactAddressByMailIds")
    @ApiOperation(value = "根据邮件ID获取联系地址")
    public BaseResult<List<MailContactsDto>> getContactAddressByMailIds(@RequestBody List<Long> mailIds) {
        Set<Long> mailIdSet = Set.copyOf(mailIds);
        List<MailContacts> contacts = mailContactsService.getContactAddressByMailIds(mailIdSet);
        List<MailContactsDto> dtoList = contacts.stream().map(contact -> {
            MailContactsDto dto = new MailContactsDto();
            BeanUtils.copyProperties(contact, dto);
            return dto;
        }).collect(Collectors.toList());
        return BaseResult.ofSuccess(dtoList);
    }
}