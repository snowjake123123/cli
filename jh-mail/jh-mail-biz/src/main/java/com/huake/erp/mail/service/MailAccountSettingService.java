package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.api.dto.GetRestrictCreateArchivesMailDto;
import com.huake.erp.mail.api.dto.SelectRestrictCreateArchivesDto;
import com.huake.erp.mail.dao.MailAccountSettingMapper;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailAccountSetting;
import com.huake.erp.mail.enums.MailAccounCleanCycleEnum;
import com.huake.erp.mail.enums.MailRestrictArchiveTypeEnum;
import com.huake.erp.mail.api.enums.MailSettingTypeEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.vo.account.MailAccountSettingSearchVo;
import com.huake.erp.mail.vo.account.MailAccountSettingVo;
import com.huake.erp.mail.vo.black.MailBlackRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.api.feign.RemoteSysContactService;
import com.huake.erp.user.api.feign.RemoteSysRoleDataPermissionService;
import org.apache.commons.compress.utils.Lists;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 邮箱账号设置(限制建档、建档例外、黑名单、自动清理）(MailAccountSetting)表服务实现类
 *
 * @author sunxk
 * @since 2023-02-02
 */
@Service
public class MailAccountSettingService extends ServiceImpl<MailAccountSettingMapper, MailAccountSetting> {

    @Resource
    private MailAccountSettingMapper mailAccountSettingMapper;

    @Resource
    private RemoteSysContactService remoteSysContactService;

    @Resource
    private RemoteSysRoleDataPermissionService remoteSysRoleDataPermissionService;


    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    public BaseResult<MailAccountSettingVo> queryById(Long id) {
        MailAccountSettingVo settingVo = this.mailAccountSettingMapper.queryById(id);
        if (null == settingVo) {
            throw new ServiceException(MailErrorCode.MAIL_SETTING_NO_EXIST);
        }
        return BaseResult.ofSuccess(settingVo);
    }

    /**
     * 分页查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailAccountSettingVo>> getPage(MailAccountSettingSearchVo searchVo) {
        int pageNum = searchVo.getPageNum();
        int pageSize = searchVo.getPageSize();
        Page<MailAccountSetting> page = new Page<>(pageNum, pageSize);
        // 查询用户对应的数据权限
        Page<MailAccountSettingVo> settingVoPage = mailAccountSettingMapper.getPage(page, searchVo, searchVo.getType());
        List<MailAccountSettingVo> records = settingVoPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(settingVoPage);
        }
        Set<Long> scopeUserIds = remoteSysRoleDataPermissionService.getCurrentUserAuthScopeUserIds().getData();
        for (MailAccountSettingVo settingVo : records) {
            if (Objects.nonNull(settingVo.getCreateBy()) && scopeUserIds.contains(settingVo.getCreateBy())) {
                settingVo.setCanRemove(true);
            }
        }
        return BaseResult.ofSuccess(settingVoPage);
    }


    /**
     * 查询邮箱账号是否可以建档
     *
     * @param orgId       组织ID
     * @param mailAccount 邮箱账号
     * @return true or false
     */
    @Cacheable(cacheNames = "mail:setting:mailAccountCanArchives")
    public Boolean mailAccountCanArchives(Long orgId, String mailAccount) {
        if (CharSequenceUtil.isEmpty(mailAccount)) {
            throw new ServiceException(MailErrorCode.MAIL_ACCOUNT_NO_NULL);
        }
        List<MailAccountSettingVo> settingVos = mailAccountSettingMapper.getOrgSettingByType(orgId, MailSettingTypeEnum.RESTRICT.getKey());
        Map<String, List<MailAccountSettingVo>> map = settingVos.stream().collect(Collectors.groupingBy(MailAccountSetting::getMailAccount));
        return !map.containsKey(mailAccount);
    }


    /**
     * 查询组织内设置邮箱账号信息 包括内置的
     *
     * @param orgId 组织id
     * @return true or false
     */
    @Cacheable(cacheNames = "mail:setting:orgSettingByTypes", unless = "#result.isEmpty()")
    public Set<MailAccountSettingVo> getOrgSettingByTypes(Long orgId, List<Integer> types) {
        if (CollUtil.isEmpty(types)) {
            return Sets.newHashSet();
        }
        List<MailAccountSettingVo> settingVos = mailAccountSettingMapper.getOrgSettingByTypes(orgId, types);
        return settingVos.stream().filter(v -> CharSequenceUtil.isNotBlank(v.getMailAccount())).collect(Collectors.toSet());
    }

    /**
     * 新增数据
     *
     * @param mailAccountSetting 实例对象
     * @return 实例对象
     */
    @CacheEvict(cacheNames = {"mail:setting"}, allEntries = true)
    public BaseResult<Object> insert(MailAccountSetting mailAccountSetting) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        BaseResult<Object> check = checkParam(mailAccountSetting, orgId);
        if (null != check) {
            return check;
        }
        mailAccountSetting.setOrgId(orgId);
        mailAccountSetting.setIsBuildIn(false);
        return BaseResult.ofSuccess(this.mailAccountSettingMapper.insert(mailAccountSetting));
    }

    /**
     * 入参校验
     *
     * @param mailAccountSetting 邮箱设置参数
     * @return #{@link BaseResult}
     */
    private BaseResult<Object> checkParam(MailAccountSetting mailAccountSetting, Long orgId) {
        Integer settingType = mailAccountSetting.getType();
        if (Boolean.FALSE.equals(MailSettingTypeEnum.checkValue(settingType))) {
            return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_TYPE_ERROR);
        }
        if (MailSettingTypeEnum.CLEAR.getKey() == settingType) {
            if (mailAccountSetting.getClearCycle() == null) {
                return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_CLEAR_CYCLE_NOT_NULL);
            }
            if (Boolean.FALSE.equals(MailAccounCleanCycleEnum.checkKey(mailAccountSetting.getClearCycle()))) {
                return BaseResult.ofFail(MailErrorCode.MAIL_SETTING_CLEAN_CYCLE_INVALID);
            }
        }
        // 限制建档判断该邮箱地址是否已建档 已建档的提示:当前邮箱地址已被建档
        if (MailSettingTypeEnum.RESTRICT.getKey() == settingType) {
            List<SysContact> sysContacts = remoteSysContactService.searchContactByMails(Sets.newHashSet(mailAccountSetting.getMailAccount())).getData();
            if (CollUtil.isNotEmpty(sysContacts)) {
                return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_ARCHIVE_EXIST);
            }
        }
        // 校验邮箱设置项是否存在
        LambdaQueryWrapper<MailAccountSetting> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(MailAccountSetting::getType, mailAccountSetting.getType());
        queryWrapper.eq(MailAccountSetting::getMailAccount, mailAccountSetting.getMailAccount());
        queryWrapper.eq(MailAccountSetting::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        queryWrapper.eq(MailAccountSetting::getOrgId, orgId);
        if (Objects.nonNull(mailAccountSetting.getId())) {
            queryWrapper.ne(MailAccountSetting::getId, mailAccountSetting.getId());
        }
        long count = baseMapper.selectCount(queryWrapper);
        if (count > 0) {
            return BaseResult.ofFail(MailErrorCode.MAIL_SETTING_EXIST);
        }
        return null;
    }

    /**
     * 修改数据
     *
     * @param mailAccountSetting 实例对象
     * @return 实例对象
     */
    @CacheEvict(cacheNames = {"mail:setting"}, allEntries = true)
    public BaseResult<Object> update(MailAccountSetting mailAccountSetting) {
        if (Boolean.TRUE.equals(mailAccountSetting.getIsBuildIn())) {
            return BaseResult.ofFail(MailErrorCode.MAIL_BUILD_IN_CANNOT_EDIT);
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        BaseResult<Object> check = checkParam(mailAccountSetting, orgId);
        if (null != check) {
            return check;
        }
        MailAccountSetting accountSetting = super.getOne(new LambdaQueryWrapper<MailAccountSetting>()
                .eq(MailAccountSetting::getId, mailAccountSetting.getId())
                .eq(MailAccountSetting::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (accountSetting == null) {
            return BaseResult.ofFail(MailErrorCode.MAIL_SETTING_NO_EXIST);
        }
        BeanUtil.copyProperties(mailAccountSetting, accountSetting);
        return BaseResult.ofSuccess(this.mailAccountSettingMapper.updateById(accountSetting));
    }

    /**
     * 通过主键删除数据
     *
     * @param idList 主键
     * @return 是否成功
     */
    @CacheEvict(cacheNames = {"mail:setting"}, allEntries = true)
    public BaseResult<Integer> deleteByIds(Integer type, List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        // 限制建档和建档例外有内置数据
        if (MailSettingTypeEnum.RESTRICT.getKey() == type || MailSettingTypeEnum.EXCEPTION.getKey() == type) {
            SecurityUserInfo user = SecurityUtil.getUser();
            List<MailAccountSettingVo> accountSettingVos = mailAccountSettingMapper.getOrgSettingByTypeAndIds(user.getOrgId(), type, idList);
            if (CollUtil.isEmpty(accountSettingVos)) {
                return BaseResult.ofFail(MailErrorCode.MAIL_SETTING_NO_EXIST);
            }
            List<MailAccountSettingVo> buildInSettings = accountSettingVos.stream()
                    .filter(mailAccountSetting -> Boolean.TRUE.equals(mailAccountSetting.getIsBuildIn())).toList();
            if (CollUtil.isNotEmpty(buildInSettings)) {
                return BaseResult.ofFail(MailErrorCode.MAIL_BUILD_IN_CANNOT_EDIT);
            }
        }
        return BaseResult.ofSuccess(this.mailAccountSettingMapper.deleteBatchIds(idList));
    }

    /**
     * 根据邮箱集合获取邮箱信息
     *
     * @param mailAccountList 邮箱账号集合
     * @return 匹配到的邮箱账号信息
     */
    @Cacheable(cacheNames = "mail:setting:account", unless = "#result.isEmpty()")
    public List<MailAccountSetting> queryByMailAccounts(Set<String> mailAccountList) {
        if (CollUtil.isEmpty(mailAccountList)) {
            return Lists.newArrayList();
        }
        return baseMapper.queryByMailAccounts(SecurityUtil.getUser().getOrgId(), mailAccountList);
    }


    /**
     * 查询所有设置了清理的邮件账户设置
     *
     * @return 查询所有设置了清理的邮件账户设置
     */
    public Set<MailAccountSetting> queryAllCleanAccount() {
        return baseMapper.queryAllCleanAccount();
    }

    /**
     * 查询全部的邮箱黑名单地址
     *
     * @return 返回一个布尔值
     */
    @Cacheable(cacheNames = "mail:setting:black", unless = "#result.isEmpty()")
    public List<MailAccountSetting> getAllBlackList() {
        Long orgId = SecurityUtil.getUser().getOrgId();
        LambdaQueryWrapper<MailAccountSetting> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(MailAccountSetting::getType, MailSettingTypeEnum.BLACK.getKey());
        queryWrapper.eq(MailAccountSetting::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        queryWrapper.eq(MailAccountSetting::getOrgId, orgId);
        return baseMapper.selectList(queryWrapper);
    }


    /**
     * 初始化限制建档邮箱信息 （新建的邮箱账号自动同步到限制建档名单内）
     *
     * @param mailAccountInfo 新建的邮箱账号
     */
    @CacheEvict(cacheNames = {"mail:setting"}, allEntries = true)
    public void initMailAccountSetting(MailAccountInfo mailAccountInfo) {
        MailAccountSetting setting = new MailAccountSetting();
        setting.setType(MailSettingTypeEnum.RESTRICT.getKey());
        setting.setMailAccount(mailAccountInfo.getAccountNo());
        setting.setRestrictArchiveType(MailRestrictArchiveTypeEnum.INSIDE_MAIL.getKey());
        setting.setOrgId(mailAccountInfo.getOrgId());
        insert(setting);
    }

    /**
     * 根据类型获取邮箱设置
     *
     * @param orgId               组织id
     * @param mailSettingTypeList 类型集合
     */
    @Cacheable(cacheNames = "mail:setting:type", unless = "#result.isEmpty()")
    public List<MailAccountSetting> getMailSettingByTypes(Long orgId, List<Integer> mailSettingTypeList) {
        LambdaQueryWrapper<MailAccountSetting> queryWrapper = new LambdaQueryWrapper<MailAccountSetting>()
                .eq(MailAccountSetting::getOrgId, orgId)
                .eq(MailAccountSetting::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .in(MailAccountSetting::getType, mailSettingTypeList);
        return list(queryWrapper);
    }


    /**
     * 查询xxx拉黑的邮箱地址
     *
     * @param pageVO 分页参数
     * @return 拉黑的邮箱地址
     */
    public Page<MailBlackRespVo> getMyBlacklist(PageVO pageVO) {
        Page<MailBlackRespVo> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        return baseMapper.getBlacklistByUserId(page, pageVO.getKeyword(), SecurityUtil.getUser().getUserId());
    }

    /**
     * 移除黑名单
     *
     * @return 是否移除成功
     */
    @CacheEvict(cacheNames = {"mail:setting"}, allEntries = true)
    public Boolean deleteBlackAddress(SecurityUserInfo user, String mailAddress) {
        return baseMapper.deleteBlackByOrgAndUserId(user.getOrgId(), user.getUserId(), mailAddress) > 0;
    }

    /**
     * 查询限制创建档案
     *
     * @param reqDto 请求参数
     * @return 统计数量
     */
    public Long selectRestrictCreateArchives(SelectRestrictCreateArchivesDto reqDto) {
        Long count = baseMapper.selectRestrictCreateArchives(reqDto);
        if (Objects.isNull(count)) {
            return NumberConstants.LONG_ZERO;
        }
        return count;
    }

    /**
     * 获取限制创建档案邮件
     *
     * @param reqDto 请求参数
     * @return 邮件地址列表
     */
    public List<String> getRestrictCreateArchivesMail(GetRestrictCreateArchivesMailDto reqDto) {
        return baseMapper.getRestrictCreateArchivesMail(reqDto);
    }

    /**
     * 根据账号ID物理删除设置
     *
     * @param accountId 账号ID
     */
    public void deleteByAccountId(Long accountId) {
        if (accountId == null) {
            return;
        }
        remove(new LambdaQueryWrapper<MailAccountSetting>().eq(MailAccountSetting::getMailAccountId, accountId));
    }

    /**
     * 根据账号ID物理删除设置
     *
     * @param accountNo 账号ID
     * @param orgId     组织ID
     */
    public void deleteRestrictCreateArchivesMail(String accountNo, Long orgId) {
        baseMapper.deleteRestrictCreateArchivesMail(accountNo, orgId);
    }
}
