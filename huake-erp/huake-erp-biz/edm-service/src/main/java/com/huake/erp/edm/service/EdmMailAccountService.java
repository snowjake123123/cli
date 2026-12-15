package com.huake.erp.edm.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.mail.MailAccount;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.ExternalMailConfig;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.EdmMailAccountMapper;
import com.huake.erp.edm.vo.EdmMailAuthInfo;
import com.huake.erp.mail.api.dto.MailAuthTestDto;
import com.huake.erp.mail.api.dto.MailBrandDto;
import com.huake.erp.mail.api.enums.MailReceiveProtocolEnum;
import com.huake.erp.mail.api.feign.RemoteMailBrandService;
import com.huake.erp.mail.api.feign.RemoteMailClientService;
import com.huake.erp.mail.api.vo.account.MailAccountTestVo;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.edm.entity.EdmMailAccount;
import com.huake.erp.model.edm.vo.EdmMailAccountSearchVo;
import com.huake.erp.model.edm.vo.EdmMailAccountUpsertVo;
import com.huake.erp.model.edm.vo.EdmMailAccountVo;
import com.huake.erp.model.edm.vo.EdmMailAuthTestVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * edm邮箱账号表(EdmMailAccount)表服务实现类
 *
 * @author xiaokang
 * @since 2024-07-02
 */
@Slf4j
@Service
public class EdmMailAccountService extends ServiceImpl<EdmMailAccountMapper, EdmMailAccount> implements IService<EdmMailAccount> {


    @Resource
    private HuakePasswordEncoder passwordEncoder;

    @Resource
    private EdmMailAccountObjService edmMailAccountObjService;

    @Resource
    private RemoteMailBrandService remoteMailBrandService;

    @Resource
    private RemoteMailClientService remoteMailClientService;

    @Resource
    private ExternalMailConfig externalMailConfig;


    /**
     * 查询EDM邮箱账号详情
     *
     * @param accountId 主键
     * @return 实例对象
     */
    public BaseResult<EdmMailAccountVo> queryById(Long accountId) {
        EdmMailAccountVo edmMailAccount = baseMapper.getEdmMailAccountById(accountId);
        // 账号属于其它组织时按无数据处理
        if (Objects.isNull(edmMailAccount) || !Objects.equals(edmMailAccount.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(EdmErrorCode.EDM_MAIL_ACCOUNT_NOT_EXIST);
        }
        List<DownListVo> list = edmMailAccount.getList();
        edmMailAccount.setObjIds(list.stream().map(DownListVo::getId).collect(Collectors.toSet()));
        if (ObjectUtil.isNotNull(edmMailAccount) && (CharSequenceUtil.isNotBlank(edmMailAccount.getAccountPass()))) {
            try {
                edmMailAccount.setAccountPass(passwordEncoder.decode(edmMailAccount.getAccountPass()));
            } catch (Exception e) {
                log.error("decode mail account error", e);
            }
        }
        return BaseResult.ofSuccess(edmMailAccount);
    }

    /**
     * 分页查询EDM邮箱账号
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */

    public Page<EdmMailAccount> getPage(EdmMailAccountSearchVo searchVo) {
        int pageNum = searchVo.getPageNum();
        int pageSize = searchVo.getPageSize();
        Page<EdmMailAccount> page = new Page<>(pageNum, pageSize);
        return baseMapper.getPage(page, searchVo);
    }

    /**
     * 新增EDM邮箱账号
     *
     * @param upsertVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<EdmMailAccount> insert(EdmMailAccountUpsertVo upsertVo) {
        // 校验邮箱账号是否存在
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        boolean accountUnique = checkAccountUnique(userInfo, upsertVo);
        if (Boolean.FALSE.equals(accountUnique)) {
            return BaseResult.ofFail(EdmErrorCode.MAIL_ACCOUNT_EXIST);
        }
        Long orgId = userInfo.getOrgId();
        Long count = baseMapper.selectAccountCount(orgId);
        // 新增的第一个账号设置为默认
        upsertVo.setAccountId(IdWorker.getId());
        EdmMailAccount edmMailAccount = BeanUtil.copyProperties(upsertVo, EdmMailAccount.class);
        if (count < 1) {
            edmMailAccount.setIsDefault(true);
        }
        if (edmMailAccount.getIsDefault() == null) {
            edmMailAccount.setIsDefault(false);
        }
        edmMailAccount.setOrgId(orgId);
        // 邮箱账号密码加密 只有修改密码后才会重新加密
        edmMailAccount.setAccountPass(passwordEncoder.encode(upsertVo.getAccountPass()));
        baseMapper.insert(edmMailAccount);

        // 保存邮箱账号归属用户or部门
        edmMailAccountObjService.dealAccountWithUser(upsertVo, userInfo, false);
        return BaseResult.ofSuccess(edmMailAccount);
    }


    /**
     * 校验邮箱账号是否存在 不同组织下邮箱账号可能会重复
     *
     * @param user            当前用户
     * @param mailAccountInfo 邮箱账号
     * @return true or false
     */
    private boolean checkAccountUnique(SecurityUserInfo user, EdmMailAccountUpsertVo mailAccountInfo) {
        // 校验同组织下 是否存在同名部门
        String accountNo = mailAccountInfo.getAccountNo();
        LambdaQueryWrapper<EdmMailAccount> qw = new LambdaQueryWrapper<>();
        qw.eq(EdmMailAccount::getAccountNo, accountNo);
        qw.eq(EdmMailAccount::getOrgId, user.getOrgId());
        qw.eq(EdmMailAccount::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        if (Objects.nonNull(mailAccountInfo.getAccountId())) {
            qw.ne(EdmMailAccount::getAccountId, mailAccountInfo.getAccountId());
        }
        Long count = baseMapper.selectCount(qw);
        if (count > 0) {
            log.error("EDM邮箱账号已存在" + accountNo);
            return false;
        }
        return true;
    }


    /**
     * 修改EDM邮箱账号
     *
     * @param upsertVo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> edit(EdmMailAccountUpsertVo upsertVo) {
        EdmMailAccount edmMailAccount = getById(upsertVo.getAccountId());
        if (Objects.isNull(edmMailAccount)) {
            return BaseResult.ofFail(EdmErrorCode.EDM_MAIL_ACCOUNT_NOT_EXIST);
        }
        // 校验邮箱账号是否存在
        SecurityUserInfo user = SecurityUtil.getUser();
        boolean accountUnique = checkAccountUnique(user, upsertVo);
        if (Boolean.FALSE.equals(accountUnique)) {
            return BaseResult.ofFail(EdmErrorCode.MAIL_ACCOUNT_EXIST);
        }
        BeanUtil.copyProperties(upsertVo, edmMailAccount);
        // 邮箱账号密码加密 只有修改密码后才会重新加密
        edmMailAccount.setAccountPass(passwordEncoder.encode(upsertVo.getAccountPass()));
        int updated = baseMapper.updateById(edmMailAccount);
        if (updated > 0) {
            // 保存邮箱账号归属用户or部门
            edmMailAccountObjService.dealAccountWithUser(upsertVo, user, true);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 通过EDM邮箱账号
     *
     * @param idList 主键
     * @return 是否成功
     */

    public BaseResult<Integer> deleteByIds(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        return BaseResult.ofSuccess(baseMapper.logicBatchDelete(idList));
    }


    /**
     * 查询当前用户可用的edm账号列表
     *
     * @param searchVo 查询条件
     * @return #{@link EdmMailAccount}
     */
    public List<EdmMailAccount> getList(EdmMailAccountSearchVo searchVo) {
        searchVo.setUserId(SecurityUtil.getUser().getUserId());
        return baseMapper.getCurrentList(searchVo);
    }


    /**
     * 设置默认EDM邮箱账号
     *
     * @param accountId 账号ID
     */
    public BaseResult<Object> setDefault(Long accountId) {
        EdmMailAccount edmMailAccount = getById(accountId);
        if (Objects.isNull(edmMailAccount)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (Boolean.TRUE.equals(edmMailAccount.getIsDefault())) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofSuccess(baseMapper.setDefault(accountId, SecurityUtil.getUser().getOrgId()));
    }


    /**
     * 邮箱账号测试
     *
     * @param authTestVo 邮箱账号信息
     * @return true or false
     */
    public BaseResult<MailAccountTestVo> mailAccountTest(EdmMailAuthTestVo authTestVo) {
        // 转换为邮件微服务的测试参数
        MailAuthTestDto mailAuthTestDto = convertToMailAuthTestVo(authTestVo);

        // 调用邮件微服务的测试接口
        BaseResult<MailAccountTestVo> result = remoteMailClientService.mailAccountTest(mailAuthTestDto);
        if (!result.isSuccess()) {
            throw new ServiceException(result.errorCode());
        }

        return result;
    }

    /**
     * 将EDM邮箱测试参数转换为邮件微服务测试参数
     *
     * @param edmAuthTestVo EDM邮箱测试参数
     * @return 邮件微服务测试参数
     */
    private MailAuthTestDto convertToMailAuthTestVo(EdmMailAuthTestVo edmAuthTestVo) {
        MailAuthTestDto mailAuthTestDto = new MailAuthTestDto();
        mailAuthTestDto.setMailAccount(edmAuthTestVo.getMailAccount());
        mailAuthTestDto.setMailPass(edmAuthTestVo.getMailPass());
        mailAuthTestDto.setSmtpHost(edmAuthTestVo.getSmtpHost());
        mailAuthTestDto.setSmtpPort(edmAuthTestVo.getSmtpPort());
        mailAuthTestDto.setSmtpEnableSsl(edmAuthTestVo.getSmtpEnableSsl());
        mailAuthTestDto.setSmtpSslType(edmAuthTestVo.getSmtpSslType());
        // 设置默认的接收服务器信息（测试时可能不需要）
        mailAuthTestDto.setReceiveHost(edmAuthTestVo.getImapHost());
        mailAuthTestDto.setReceivePort(edmAuthTestVo.getImapPort());
        mailAuthTestDto.setImapEnableSsl(edmAuthTestVo.getImapEnableSsl());
        mailAuthTestDto.setProtocol(MailReceiveProtocolEnum.IMAP.getKey());
        return mailAuthTestDto;
    }


    /**
     * 获取邮箱账号授权信息
     *
     * @param edmAccountId 邮箱
     */
    public MailAccount getAuth(Long edmAccountId) {
        EdmMailAccountVo edmMailAccount = baseMapper.getEdmMailAccountById(edmAccountId);
        if (Objects.isNull(edmMailAccount)) {
            throw new ServiceException(EdmErrorCode.EDM_MAIL_ACCOUNT_NOT_EXIST);
        }
        // 解码
        edmMailAccount.setAccountPass(passwordEncoder.decode(edmMailAccount.getAccountPass()));
        MailBrandDto brandDto = remoteMailBrandService.getMailBrand(edmMailAccount.getBrandId()).getData();
        return EdmMailAuthInfo.convert2MailAccount(edmMailAccount, brandDto);
    }


}

