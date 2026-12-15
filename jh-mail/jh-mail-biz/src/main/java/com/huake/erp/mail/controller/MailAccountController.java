package com.huake.erp.mail.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.api.dto.EmailArchiveMailDto;
import com.huake.erp.mail.api.dto.MailAccountInfoDto;
import com.huake.erp.mail.api.dto.MailNumDto;
import com.huake.erp.mail.api.dto.MyMailsDto;
import com.huake.erp.mail.api.dto.ReceiveMailCountDto;
import com.huake.erp.mail.api.vo.ReceiveMailCountVo;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailAccountSetting;
import com.huake.erp.mail.service.MailAccountInfoService;
import com.huake.erp.mail.service.MailAccountSettingService;
import com.huake.erp.mail.service.impl.MailHistoryUpdateService;
import com.huake.erp.mail.vo.MailAccountSortVo;
import com.huake.erp.mail.vo.account.MailAccountReqVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.account.MailUserAccountOverviewVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.security.model.SecurityUserInfo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 邮箱信息配置表(MailAccountInfo)表控制层
 *
 * @author sunxk
 * @since 2023-02-06
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "account")
@Api(tags = "邮箱账号管理")
public class MailAccountController {

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private MailAccountSettingService mailAccountSettingService;

    @Resource
    private MailHistoryUpdateService historyUpdateService;


    /**
     * 批量更新历史邮件的uniqueKey
     *
     * @return 查询结果
     */
    @GetMapping(value = "updateHistoryMailUniqueKey")
    @ApiOperation(value = "批量更新历史邮件的uniqueKey")
    public BaseResult<Object> updateHistoryMailUniqueKey() {
        SecurityUserInfo user = SecurityUtil.getUser();
        CompletableFuture.runAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                historyUpdateService.updateHistoryMailUniqueKey(true);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });
        return BaseResult.ofSuccess();
    }


    /**
     * 分页查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "page")
    @ApiOperation(value = "分页列表")
    public BaseResult<Page<MailAccountVo>> getPage(@RequestBody MailAccountReqVo reqVo) {
        return mailAccountInfoService.getPage(reqVo);
    }

    /**
     * 全组织邮箱账号分页查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "org/page")
    @ApiOperation(value = "全组织邮箱账号分页查询")
    public BaseResult<Page<MailAccountVo>> getOrgAccountPage(@RequestBody MailAccountReqVo reqVo) {
        return mailAccountInfoService.getPage(reqVo);
    }

    /**
     * 查询当前登录人的所有邮箱概览信息
     *
     * @return 查询结果
     */
    @GetMapping(value = "overview")
    @ApiOperation(value = "查询当前登录人的所有邮箱概览信息")
    public BaseResult<MailUserAccountOverviewVo> getMyAccountOverview() {
        return BaseResult.ofSuccess(mailAccountInfoService.getMyAccountOverview());
    }

    /**
     * 查询我权限范围的人员分管的邮箱账号
     *
     * @return 查询结果
     */
    @GetMapping(value = "getAuthScopeUserAccount")
    @ApiOperation(value = "查询我权限范围的人员分管的邮箱账号")
    public BaseResult<List<MailAccountInfo>> getAuthScopeUserAccount() {
        return BaseResult.ofSuccess(mailAccountInfoService.getAuthScopeUserAccount());
    }

    /**
     * 查询当前登录人-线索未读数
     *
     * @return 查询结果
     */
    @GetMapping(value = "overview/clueNum")
    @ApiOperation(value = "查询当前登录人-线索未读数")
    public BaseResult<Integer> getClueNum() {
        return BaseResult.ofSuccess(mailAccountInfoService.getClueNum());
    }


    /**
     * 查询当前登录人的所有邮箱账号
     *
     * @return 查询结果
     */
    @GetMapping(value = "all")
    @ApiOperation(value = "查询当前登录人的所有邮箱账号")
    public BaseResult<List<MailAccountVo>> getUserAllMailAccount() {
        return BaseResult.ofSuccess(mailAccountInfoService.getUserAllMailAccount(SecurityUtil.getUser()));
    }

    /**
     * 查询当前登录人的所有邮箱账号的最小同步频率 时间单位：分钟
     *
     * @return 查询结果
     */
    @GetMapping(value = "getReceiveFrequency")
    @ApiOperation(value = "查询当前登录人的所有邮箱账号的最小同步频率")
    public BaseResult<Integer> getReceiveFrequency() {
        return BaseResult.ofSuccess(mailAccountInfoService.getReceiveFrequency());
    }

    /**
     * 查询邮箱账号详情
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询邮箱账号详情")
    public BaseResult<MailAccountVo> queryById(@PathVariable("id") Long id) {
        return mailAccountInfoService.queryDetailById(id);
    }

    /**
     * 新增邮箱账号
     *
     * @param mailAccount 实体
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增邮箱账号")
    @SysLog(value = "新增邮箱账号", logType = LogEnumType.INSERT)
    public BaseResult<MailAccountVo> add(@Validated @RequestBody MailAccountVo mailAccount) {
        return mailAccountInfoService.insertAccount(mailAccount);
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
    public BaseResult<Integer> edit(@Validated({UpdateGroup.class}) @RequestBody MailAccountVo mailAccount) {
        return mailAccountInfoService.update(mailAccount);
    }

    /**
     * 删除邮箱账号
     *
     * @param ids 主键
     * @return 删除数量
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除邮箱账号")
    @SysLog(value = "删除邮箱账号", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteByIds(@RequestBody List<Long> ids) {
        // 1. 同步执行快速删除（DB标记删除 + 缓存清理）
        log.info("开始删除邮箱账号, ids: {}", ids);
        List<MailAccountVo> accountVos = mailAccountInfoService.getAccountByAccountIds(ids);
        int deleted = mailAccountInfoService.quickDeleteAccounts(ids);
        log.info("邮箱账号快速删除完成, ids: {}, deleted: {}", ids, deleted);

        // 2. 异步执行关联数据清理（耗时操作）
        SecurityUserInfo user = SecurityUtil.getUser();
        CompletableFuture.runAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                log.info("开始异步清理邮箱关联数据, ids: {}", ids);
                mailAccountInfoService.cleanAccountRelatedData(ids, accountVos);
                log.info("邮箱关联数据清理完成, ids: {}", ids);
            } catch (Exception e) {
                log.error("邮箱关联数据清理失败, ids: {}", ids, e);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });

        return BaseResult.ofSuccess(deleted);
    }

    /**
     * 是否可以分配指定的邮箱类型给某个分管人
     *
     * @param accountType  邮箱类型
     * @param targetUserId 分管人id
     * @param accountId    账号id
     * @return true or false
     */
    @PostMapping(value = "canAddMail")
    @ApiOperation(value = "是否可以分配指定的邮箱类型")
    public BaseResult<Boolean> canAddMail(@RequestParam("accountType") Integer accountType,
                                          @RequestParam("targetUserId") Long targetUserId,
                                          @RequestParam("accountId") Long accountId) {
        return mailAccountInfoService.canAddMail(accountType, targetUserId, accountId);
    }

    /**
     * 查询当前组织是否开启垃圾收件收取功能
     *
     * @return true or false
     */
    @GetMapping(value = "getJunkSwitch")
    @ApiOperation(value = "查询当前组织是否开启垃圾收件收取功能")
    public BaseResult<Boolean> getJunkSwitch() {
        return BaseResult.ofSuccess(mailAccountInfoService.judgeReceiveJunkMail(SecurityUtil.getUser().getOrgId()));
    }

    /**
     * 启用禁用切换
     *
     * @param ids 邮箱id
     * @return 是否成功
     */
    @ApiOperation("启用禁用切换")
    @PostMapping("toggle/{state}")
    @SysLog(value = "启用禁用切换", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> toggleActivation(@PathVariable("state") Integer state, @RequestBody List<Long> ids) {
        return mailAccountInfoService.toggleActivation(state, ids);
    }


    /**
     * 邮箱账号排序
     *
     * @return 查询结果
     */
    @PostMapping(value = "sort")
    @ApiOperation(value = "邮箱账号排序")
    @SysLog(value = "邮箱账号排序", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> sortAccount(@RequestBody List<MailAccountSortVo> sortVos) {
        return BaseResult.ofSuccess(mailAccountInfoService.sortAccount(sortVos));
    }


    /**
     * 根据分管人ID获取邮箱账号信息
     *
     * @param userId 分管人ID
     * @return 账号信息列表
     */
    @GetMapping("getMailAccountByUserId")
    @ApiOperation(value = "根据分管人ID获取邮箱账号信息")
    public BaseResult<List<?>> getMailAccountByUserId(@RequestParam("userId") Long userId) {
        return BaseResult.ofSuccess(mailAccountInfoService.getMailAccountByUserId(userId));
    }

    /**
     * 根据用户ID和账户类型获取邮件账户信息
     *
     * @param userId      用户ID
     * @param accountType 账户类型
     * @return 邮件账户信息
     */
    @GetMapping("getUserMailAccountByType")
    @ApiOperation(value = "根据用户ID和账户类型获取邮件账户信息")
    public BaseResult<MailAccountInfoDto> getUserMailAccountByType(@RequestParam("userId") Long userId,
                                                                   @RequestParam("accountType") Integer accountType) {
        MailAccountInfo mailAccountInfo = mailAccountInfoService.getUserMailAccountByType(userId, accountType);
        if (mailAccountInfo == null) {
            return BaseResult.ofSuccess(null);
        }
        MailAccountInfoDto dto = new MailAccountInfoDto();
        BeanUtils.copyProperties(mailAccountInfo, dto);
        return BaseResult.ofSuccess(dto);
    }

    /**
     * 初始化用户虚拟邮箱账号
     *
     * @param sysUser 用户信息
     */
    @PostMapping("initUserVirtualMailAccount")
    @ApiOperation(value = "初始化用户虚拟邮箱账号")
    public BaseResult<Void> initUserVirtualMailAccount(@RequestBody Object sysUser) {
        mailAccountInfoService.initUserVirtualMailAccount((com.huake.erp.user.entity.SysUser) sysUser);
        return BaseResult.ofSuccess();
    }

    /**
     * 关闭组织的垃圾邮件开关
     *
     * @param orgId 组织ID
     */
    @PostMapping("closeJunkSwitch")
    @ApiOperation(value = "关闭组织的垃圾邮件开关")
    public BaseResult<Void> closeJunkSwitch(@RequestParam("orgId") Long orgId) {
        mailAccountInfoService.closeJunkSwitch(orgId);
        return BaseResult.ofSuccess();
    }

    /**
     * 根据账户ID列表获取账户信息
     *
     * @param accountIds 账户ID列表
     * @return 账户信息列表
     */
    @PostMapping("getAccountByAccountIds")
    @ApiOperation(value = "根据账户ID列表获取账户信息")
    public BaseResult<List<MailAccountVo>> getAccountByAccountIds(@RequestBody List<Long> accountIds) {
        return BaseResult.ofSuccess(mailAccountInfoService.getAccountByAccountIds(accountIds));
    }

    /**
     * 处理邮件账户用户信息
     *
     * @param mailAccountVos 邮件账户列表
     * @return 用户信息列表
     */
    @PostMapping("dealMailAccountUser")
    @ApiOperation(value = "处理邮件账户用户信息")
    public BaseResult<List<SecurityUserInfo>> dealMailAccountUser(@RequestBody List<MailAccountVo> mailAccountVos) {
        return BaseResult.ofSuccess(mailAccountInfoService.dealMailAccountUser(mailAccountVos));
    }

    /**
     * 获取所有启用且同步的账户
     *
     * @return 账户列表
     */
    @GetMapping("getAllEnableAndSyncAccount")
    @ApiOperation(value = "获取所有启用且同步的账户")
    public BaseResult<List<MailAccountVo>> getAllEnableAndSyncAccount() {
        return BaseResult.ofSuccess(mailAccountInfoService.getAllEnableAndSyncAccount());
    }

    /**
     * 查询所有清理账户
     *
     * @return 账户设置列表
     */
    @GetMapping("setting/queryAllCleanAccount")
    @ApiOperation(value = "查询所有清理账户")
    public BaseResult<Set<MailAccountSetting>> queryAllCleanAccount() {
        return BaseResult.ofSuccess(mailAccountSettingService.queryAllCleanAccount());
    }

    /**
     * 根据账户ID列表获取所有启用的账户信息
     *
     * @param accountIds 账户ID列表
     * @return 启用的账户信息列表
     */
    @PostMapping("getAllEnableAccountByAccountIds")
    @ApiOperation(value = "根据账户ID列表获取所有启用的账户信息")
    public BaseResult<List<MailAccountVo>> getAllEnableAccountByAccountIds(@RequestBody List<Long> accountIds) {
        List<MailAccountVo> result = mailAccountInfoService.getAllEnableAccountByAccountIds(accountIds);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 根据邮箱地址列表加载邮箱账户信息
     *
     * @param emailList 邮箱地址列表
     * @return 邮箱账户信息列表
     */
    @PostMapping("loadMailAccountInfoByEmails")
    @ApiOperation(value = "根据邮箱地址列表加载邮箱账户信息")
    public BaseResult<List<MailAccountInfoDto>> loadMailAccountInfoByEmails(@RequestBody List<String> emailList) {
        List<MailAccountInfo> result = mailAccountInfoService.loadMailAccountInfoByEmails(emailList);
        List<MailAccountInfoDto> dtoList = result.stream().map(info -> {
            MailAccountInfoDto dto = new MailAccountInfoDto();
            BeanUtils.copyProperties(info, dto);
            return dto;
        }).collect(Collectors.toList());
        return BaseResult.ofSuccess(dtoList);
    }

    /**
     * 获取账号邮件地址列表
     *
     * @param reqDto 请求参数
     * @return 邮件地址列表
     */
    @PostMapping("getAccountMailList")
    @ApiOperation(value = "获取账号邮件地址列表")
    public BaseResult<List<String>> getAccountMailList(@RequestBody EmailArchiveMailDto reqDto) {
        List<String> result = mailAccountInfoService.getAccountMailList(reqDto);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取我的邮件数量
     *
     * @param reqDto 请求参数
     * @return 邮件数量
     */
    @PostMapping("getMyMails")
    @ApiOperation(value = "获取我的邮件数量")
    public BaseResult<Integer> getMyMails(@RequestBody MyMailsDto reqDto) {
        Integer result = mailAccountInfoService.getMyMails(reqDto);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取待处理邮件数量
     *
     * @param reqDto 请求参数
     * @return 待处理邮件数量
     */
    @PostMapping("getMailNum")
    @ApiOperation(value = "获取待处理邮件数量")
    public BaseResult<Integer> getMailNum(@RequestBody MailNumDto reqDto) {
        return BaseResult.ofSuccess(mailAccountInfoService.getMailNum(reqDto));
    }

    /**
     * 收件邮件统计
     *
     * @param reqDto 请求参数
     * @return 收件邮件统计结果
     */
    @PostMapping("receiveMailCount")
    @ApiOperation(value = "收件邮件统计")
    public BaseResult<List<ReceiveMailCountVo>> receiveMailCount(@RequestBody ReceiveMailCountDto reqDto) {
        List<ReceiveMailCountVo> result = mailAccountInfoService.receiveMailCount(reqDto);
        return BaseResult.ofSuccess(result);
    }


    /**
     * 清理历史已删除账号
     * 查询所有 delete_flag = 1 的账号，逐个物理删除并清理资源
     *
     * @return 清理结果
     */
    @GetMapping(value = "cleanDeletedAccounts")
    @ApiOperation(value = "清理历史已删除账号")
    public BaseResult<String> cleanDeletedAccounts() {
        SecurityUserInfo user = SecurityUtil.getUser();
        CompletableFuture.runAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                // 1. 查询所有已逻辑删除的账号ID
                List<Long> deletedIds = mailAccountInfoService.listDeletedAccountIds();

                if (deletedIds == null || deletedIds.isEmpty()) {
                    log.info("没有需要清理的删除账号");
                    return;
                }
                log.info("开始清理历史已删除账号，共 {} 个", deletedIds.size());

                // 2. 循环单个处理，以控制事务粒度
                int successCount = 0;
                int failCount = 0;
                for (Long id : deletedIds) {
                    try {
                        // 使用 singletonList 传入 deleteByIds
                        // 注意：deleteByIds 需要是事务性的，但我们希望每次循环是一个独立的事务
                        // 由于 deleteByIds 本身标注了 @Transactional，所以这里从 Controller 调用每次都是一个新事务
                        mailAccountInfoService.deleteByIdsNoTenant(Collections.singletonList(id));
                        successCount++;
                    } catch (Exception e) {
                        // 记录错误但不中断循环
                        log.error("清理账号失败 id={}", id, e);
                        failCount++;
                    }
                }
                log.info("清理已删除账号完成：成功 {} 个，失败 {} 个", successCount, failCount);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });

        return BaseResult.ofSuccess("账号清理任务已启动，请查看日志了解处理进度");
    }

}


