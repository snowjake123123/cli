package com.huake.erp.mail.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.api.dto.MailMergerDto;
import com.huake.erp.mail.entity.MailMerger;
import com.huake.erp.mail.service.MailMergerService;
import com.huake.erp.mail.vo.MailMergerUpsertVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.BeanUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 邮件归并表 服务类
 *
 * @author heyangyang
 * @since 2023-09-12
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "merger")
@Api(tags = "邮件归并服务")
public class MailMergerController {

    @Resource
    private MailMergerService mailMergerService;

    /**
     * 邮件归并数据
     *
     * @param mailMergerUpsertVo 邮件归并数据
     * @return 邮件归并数据
     */
    @PostMapping(value = "insert")
    @ApiOperation(value = "新增邮件归并数据")
    @SysLog(value = "新增邮件归并数据", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> insert(@Validated @RequestBody MailMergerUpsertVo mailMergerUpsertVo) {
        return this.mailMergerService.insert(mailMergerUpsertVo);
    }

    /**
     * 取消邮件归并
     *
     * @param mailMergerUpsertVo 取消邮件归并数据
     * @return 邮件归并数据
     */
    @PostMapping(value = "cancel")
    @ApiOperation(value = "取消邮件归并")
    @SysLog(value = "取消邮件归并", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> cancel(@Validated @RequestBody MailMergerUpsertVo mailMergerUpsertVo) {
        return this.mailMergerService.cancel(mailMergerUpsertVo);
    }

    /**
     * 查询邮件归并提示
     *
     * @param objId  业务ID 客户ID、承运商ID...
     * @param mailId 邮件ID
     * @return 邮件归并数据
     */
    @GetMapping(value = "get/{objId}/tips/{mailId}")
    @ApiOperation(value = "查询邮件归并提示")
    public BaseResult<String> getMergerTips(@PathVariable("mailId") Long mailId, @PathVariable("objId") Long objId) {
        return this.mailMergerService.getMergerTips(mailId, objId);
    }

    /**
     * 取消邮件所有归并记录
     *
     * @param mailId 邮件id
     * @return 邮件归并数据
     */
    @PostMapping(value = "cancelAll/{mailId}")
    @ApiOperation(value = "取消邮件所有归并记录")
    @SysLog(value = "取消邮件所有归并记录", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> cancelAll(@PathVariable Long mailId) {
        return this.mailMergerService.cancelAll(mailId);
    }

    /**
     * 根据客户ID列表获取邮件合并记录
     *
     * @param customerIds 客户ID列表
     * @return 邮件合并记录列表
     */
    @PostMapping("getByCustomerIds")
    @ApiOperation(value = "根据客户ID列表获取邮件合并记录")
    public BaseResult<List<MailMergerDto>> getByCustomerIds(@RequestBody List<Long> customerIds) {
        List<MailMerger> mergers = mailMergerService.getByCustomerIds(customerIds);
        List<MailMergerDto> dtoList = mergers.stream().map(m -> {
            MailMergerDto dto = new MailMergerDto();
            BeanUtils.copyProperties(m, dto);
            return dto;
        }).collect(Collectors.toList());
        return BaseResult.ofSuccess(dtoList);
    }

    /**
     * 批量保存邮件合并记录
     *
     * @param mailMergerDtos 邮件合并记录列表
     * @return 保存结果
     */
    @PostMapping("saveBatch")
    @ApiOperation(value = "批量保存邮件合并记录")
    @SysLog(value = "批量保存邮件合并记录", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> saveBatch(@RequestBody List<MailMergerDto> mailMergerDtos) {
        List<MailMerger> mailMergers = mailMergerDtos.stream().map(dto -> {
            MailMerger m = new MailMerger();
            BeanUtils.copyProperties(dto, m);
            return m;
        }).collect(Collectors.toList());
        return BaseResult.ofSuccess(mailMergerService.saveBatch(mailMergers));
    }

}
