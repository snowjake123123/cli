package com.huake.erp.mail.controller;

import cn.hutool.core.util.ObjUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.service.MailCommonService;
import com.huake.erp.mail.service.MailInboxChainService;
import com.huake.erp.mail.service.MailInfoService;
import com.huake.erp.mail.service.MailReceiveClueService;
import com.huake.erp.mail.service.MailReceiveRecordService;
import com.huake.erp.mail.service.MailSendInfoService;
import com.huake.erp.mail.vo.MailAddRemarkVo;
import com.huake.erp.mail.vo.MailDeleteRemarkVo;
import com.huake.erp.mail.api.vo.MailMarkVo;
import com.huake.erp.mail.vo.MailSearchVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * 邮件控制层
 *
 * @author sunxk
 * @since 2023-02-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "box")
@Api(tags = "邮件查询服务")
public class MailBoxController {

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailReceiveRecordService mailReceiveRecordService;

    @Resource
    private MailSendInfoService mailSendInfoService;

    @Resource
    private MailCommonService mailCommonService;

    @Resource
    private MailReceiveClueService mailReceiveClueService;

    @Resource
    private MailInboxChainService mailInboxChainService;


    /**
     * 查询邮件详情
     *
     * @param mailId       主键
     * @param dispenseType 分发类型: 0-原始邮件, 1-分发邮件, 3-线索邮件
     * @return 单条数据
     */
    @GetMapping("detail/{dispenseType}/{mailId}")
    @ApiOperation(value = "查询邮件详情(带分发类型)")
    public BaseResult<MailDetailVo> queryByMailIdAndType(@PathVariable("dispenseType") Integer dispenseType, @PathVariable("mailId") Long mailId) {
        if (ObjUtil.isNull(dispenseType)) {
            dispenseType = MailDispenseTypeEnum.ORIGIN.getKey();
        } else {
            if (!dispenseType.equals(MailDispenseTypeEnum.ORIGIN.getKey()) && !dispenseType.equals(MailDispenseTypeEnum.DISPENSE.getKey()) &&
                    !dispenseType.equals(MailDispenseTypeEnum.CLUE.getKey())) {
                throw new ServiceException(MailErrorCode.MAIL_UNSUPPORTED_DISPENSE_TYPE);
            }
        }
        return mailReceiveRecordService.queryMailDetailWithArchives(mailId, dispenseType);
    }

    /**
     * 查询邮件详情-不带档案匹配
     *
     * @param mailId       主键
     * @param dispenseType 分发类型: 0-原始邮件, 1-分发邮件, 3-线索邮件
     * @return 单条数据
     */
    @GetMapping("detail/{dispenseType}/{mailId}/info")
    @ApiOperation(value = "查询邮件详情(带分发类型)")
    public BaseResult<MailDetailVo> queryMailDetail(@PathVariable("dispenseType") Integer dispenseType, @PathVariable("mailId") Long mailId) {
        if (ObjUtil.isNull(dispenseType)) {
            dispenseType = MailDispenseTypeEnum.ORIGIN.getKey();
        } else {
            if (!dispenseType.equals(MailDispenseTypeEnum.ORIGIN.getKey()) && !dispenseType.equals(MailDispenseTypeEnum.DISPENSE.getKey()) &&
                    !dispenseType.equals(MailDispenseTypeEnum.CLUE.getKey())) {
                throw new ServiceException(MailErrorCode.MAIL_UNSUPPORTED_DISPENSE_TYPE);
            }
        }
        return mailReceiveRecordService.queryMailDetail(mailId, dispenseType);
    }

    /**
     * 查询邮件历史记录详情
     *
     * @param searchVo 查询条件
     * @return 单条数据
     */
    @PostMapping("history")
    @ApiOperation(value = "查询邮件收件历史记录详情")
    public BaseResult<List<MailDetailVo>> history(@RequestBody MailSearchVo searchVo) {
        return mailInboxChainService.history(searchVo);
    }

    /**
     * 待处理邮件分页查询 仅收件箱有待处理状态
     *
     * @param accountId    邮箱账号id
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("{accountId}/receive/undeal")
    @ApiOperation(value = "待处理邮件")
    public BaseResult<Page<MailDetailVo>> unDealPage(
            @PathVariable("accountId") Long accountId,
            @Validated @RequestBody MailSearchVo mailSearchVO) {
        return mailInfoService.unDealPage(accountId, mailSearchVO);
    }


    /**
     * 用户待处理邮件分页查询 查询用户分管的所有邮箱待处理邮件
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("user/unDeal")
    @ApiOperation(value = "用户待处理邮件")
    public BaseResult<Page<MailDetailVo>> userUnDealPage(@Validated @RequestBody MailSearchVo mailSearchVO) {
        return mailInfoService.getUserUnDealPage(mailSearchVO);
    }


    /**
     * 用户未读邮件分页查询 查询用户分管的所有邮箱未读邮件
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("user/unRead")
    @ApiOperation(value = "用户未读邮件")
    public BaseResult<Page<MailDetailVo>> userUnReadPage(@Validated @RequestBody MailSearchVo mailSearchVO) {
        return mailInfoService.userUnReadPage(mailSearchVO);
    }


    /**
     * 用户重要邮件分页查询 查询用户分管的所有邮箱重要邮件
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("user/importantly")
    @ApiOperation(value = "用户重要邮件")
    public BaseResult<Page<MailDetailVo>> userImportantlyPage(@Validated @RequestBody MailSearchVo mailSearchVO) {
        return mailSendInfoService.getImportantlyPage(mailSearchVO);
    }

    /**
     * 收件箱邮件分页查询
     *
     * @param accountId    邮箱账号id
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("{accountId}/receive")
    @ApiOperation(value = "收件箱邮件")
    public BaseResult<Page<MailDetailVo>> folderMailPage(
            @PathVariable("accountId") Long accountId,
            @Validated @RequestBody MailSearchVo mailSearchVO) {
        return mailInfoService.folderMailPage(accountId, mailSearchVO);
    }

    /**
     * 垃圾箱邮件分页查询
     *
     * @param accountId    邮箱账号id
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("{accountId}/junk")
    @ApiOperation(value = "垃圾箱邮件")
    public BaseResult<Page<MailDetailVo>> junkPage(
            @PathVariable("accountId") Long accountId,
            @Validated @RequestBody MailSearchVo mailSearchVO) {
        return mailInfoService.folderMailPage(accountId, mailSearchVO);
    }

    /**
     * 关联箱邮件分页查询
     *
     * @param accountId    邮箱账号id
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("{accountId}/relation")
    @ApiOperation(value = "关联箱邮件")
    public BaseResult<Page<MailDetailVo>> relationPage(
            @PathVariable("accountId") Long accountId,
            @Validated @RequestBody MailSearchVo mailSearchVO) {
        mailSearchVO.setAccountId(accountId);
        return mailInfoService.relationPage(mailSearchVO);
    }

    /**
     * 线索邮件分页查询
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("clue")
    @ApiOperation(value = "线索邮件")
    public BaseResult<Page<MailDetailVo>> cluePage(@Validated @RequestBody MailSearchVo mailSearchVO) {
        return mailInfoService.cluePage(mailSearchVO);
    }

    /**
     * 发件箱邮件分页查询
     *
     * @param accountId    邮箱账号id
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("{accountId}/send")
    @ApiOperation(value = "发件箱邮件")
    public BaseResult<Page<MailDetailVo>> sendPage(
            @PathVariable("accountId") Long accountId,
            @RequestBody MailSearchVo mailSearchVO) {
        mailSearchVO.setAccountId(accountId);
        mailSearchVO.setIsDraft(false);
        return mailSendInfoService.sendPage(mailSearchVO);
    }

    /**
     * 草稿箱邮件分页查询
     *
     * @param accountId    邮箱账号id
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("{accountId}/send/draft")
    @ApiOperation(value = "草稿箱邮件")
    public BaseResult<Page<MailDetailVo>> draftPage(
            @PathVariable("accountId") Long accountId,
            @RequestBody MailSearchVo mailSearchVO) {
        mailSearchVO.setAccountId(accountId);
        mailSearchVO.setIsDraft(true);
        return mailSendInfoService.sendPage(mailSearchVO);
    }

    /**
     * 已删除邮件分页查询 包含收件和发件
     *
     * @param accountId    邮箱账号id
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("{accountId}/deprecated")
    @ApiOperation(value = "已删除邮件分页查询")
    public BaseResult<Page<MailDetailVo>> getDeprecatedPage(
            @PathVariable("accountId") Long accountId,
            @RequestBody MailSearchVo mailSearchVO) {
        return mailSendInfoService.getDeprecatedPage(accountId, mailSearchVO);
    }


    /**
     * 回收站邮件分页查询 包含收件和发件
     *
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("recycle")
    @ApiOperation(value = "回收站邮件分页查询")
    public BaseResult<Page<MailDetailVo>> getRecyclePage(@RequestBody MailSearchVo mailSearchVO) {
        return mailSendInfoService.getRecyclePage(mailSearchVO);
    }


    /**
     * 批量标记 重要邮件、取消重要邮件、已读、未读、已处理、未处理、标记弃用邮件
     *
     * @param markVo 标记VO
     * @return 标记结果
     */
    @PostMapping(value = "flag")
    @ApiOperation(value = "批量标记 0-已读|未读 1-已处理|未处理 2-标记重要邮件|取消标记重要邮件 3-回收 4-标记弃用邮件")
    @SysLog(value = "批量标记 重要邮件、取消重要邮件、已读、未读、已处理、未处理", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> mailMark(@Validated @RequestBody MailMarkVo markVo) {
        return mailCommonService.markMail(markVo);
    }


    /**
     * 标记为非垃圾邮件
     *
     * @param accountId 邮箱账号id
     * @param mailIds   邮件ids
     * @return 标记结果
     */
    @PostMapping(value = "flag/unJunk/{accountId}")
    @ApiOperation(value = "标记为非垃圾邮件")
    @SysLog(value = "标记为非垃圾邮件", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> flagUnJunk(@PathVariable("accountId") Long accountId, @RequestBody List<Long> mailIds) {
        return mailReceiveRecordService.flagUnJunk(accountId, mailIds);
    }


    /**
     * 从回收站批量删除收件箱邮件
     *
     * @param mailIds     主键
     * @param mailBoxType 文件夹类型 1-收件箱 2-发件箱
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "从回收站批量删除收件箱邮件")
    @SysLog(value = "从回收站批量删除收件箱邮件", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteByMailIds(@RequestBody List<Long> mailIds,
                                              @RequestParam(required = false, name = "mailBoxType") Integer mailBoxType) {
        return mailCommonService.deleteByMailIds(mailIds, mailBoxType);
    }


    /**
     * 删除草稿箱邮件
     *
     * @param mailIds 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete/draft")
    @ApiOperation(value = "删除草稿箱邮件")
    @SysLog(value = "删除草稿箱邮件", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteDraftMails(@RequestBody List<Long> mailIds) {
        mailSendInfoService.deleteDraftMails(mailIds);
        return BaseResult.ofSuccess();
    }


    /**
     * 删除线索邮件
     *
     * @param mailIds 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete/clue")
    @ApiOperation(value = "删除线索邮件")
    @SysLog(value = "删除线索邮件", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteClueMails(@RequestBody List<Long> mailIds) {
        mailReceiveClueService.physicsDelMailsByMailIds(mailIds);
        return BaseResult.ofSuccess();
    }


    /**
     * 添加邮件备注
     *
     * @param addRemarkVo 备注信息
     * @return 新增结果
     */
    @PostMapping(value = "addRemarks")
    @ApiOperation(value = "添加邮件备注")
    @SysLog(value = "添加邮件备注", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> addRemarks(@Validated @RequestBody MailAddRemarkVo addRemarkVo) {
        return mailCommonService.addRemarks(addRemarkVo);
    }


    /**
     * 删除邮件备注
     *
     * @param deleteRemarkVo 备注信息
     * @return 新增结果
     */
    @PostMapping(value = "delRemarks")
    @ApiOperation(value = "删除邮件备注")
    @SysLog(value = "删除邮件备注", logType = LogEnumType.DEL)
    public BaseResult<Integer> delRemarks(@Validated @RequestBody MailDeleteRemarkVo deleteRemarkVo) {
        return mailCommonService.delRemarks(deleteRemarkVo);
    }


}

