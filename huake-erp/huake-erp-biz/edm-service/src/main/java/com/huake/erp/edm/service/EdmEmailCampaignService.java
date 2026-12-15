package com.huake.erp.edm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.EdmEmailCampaignMapper;
import com.huake.erp.edm.entity.EdmEmail;
import com.huake.erp.edm.entity.EdmEmailCampaignSearchVo;
import com.huake.erp.edm.entity.EdmEmailCampaignVo;
import com.huake.erp.edm.utils.MailTemplateHelper;
import com.huake.erp.edm.utils.TimeDifferenceUtils;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmEmailCampaign;
import com.huake.erp.model.edm.entity.EdmEmailCampaignCustomer;
import com.huake.erp.model.edm.entity.EdmEmailCampaignRecipient;
import com.huake.erp.model.edm.entity.EdmEmailSending;
import com.huake.erp.model.edm.vo.EdmCustomerVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 邮件营销活动表(EdmEmailCampaign)表服务实现类
 *
 * @author makejava
 * @since 2024-07-03
 */
@Slf4j
@Service
public class EdmEmailCampaignService extends ServiceImpl<EdmEmailCampaignMapper, EdmEmailCampaign> {
    public static final String CONTACT_NAME = "TEMP.CONTACT_NAME";
    public static final String CUSTOMER_NAME = "TEMP.CUSTOMER_NAME";
    public static final String NAME = "TEMP.NAME";
    public static final String BR = "<br>";
    public static final String REGEX = "\\|";
    @Resource
    private EdmEmailSendingService edmEmailSendingService;
    @Resource
    private EdmCustomerGroupService edmCustomerGroupService;
    @Resource
    private EdmEmailCampaignCustomerService edmEmailCampaignCustomerService;
    @Resource
    private EdmEmailCampaignRecipientService edmEmailCampaignRecipientService;
    @Resource
    private EdmMailService edmMailService;
    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private SysUserQueryService userQueryService;

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    public BaseResult<EdmEmailCampaignVo> getEdmEmailCampaignById(Long id) {
        EdmEmailCampaign edmEmailCampaign = baseMapper.getEdmEmailCampaignById(id);
        // 活动属于其它组织时按无数据处理
        if (Objects.isNull(edmEmailCampaign) || !Objects.equals(edmEmailCampaign.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        EdmEmailCampaignVo edmEmailCampaignVo = getEdmEmailCampaignVo(edmEmailCampaign,
                new LambdaQueryWrapper<EdmEmailCampaignCustomer>().eq(EdmEmailCampaignCustomer::getCampaignId, id),
                new LambdaQueryWrapper<EdmEmailCampaignRecipient>().eq(EdmEmailCampaignRecipient::getCampaignId, id));
        //查询附件信息
        List<BizFileResp> fileResps = fileRelatedSearchService.queryFileRespByObj(Lists.newArrayList(id), FileObjTypeEnum.EDM_TEMPLATE_ATTACHMENT.getObjType());
        edmEmailCampaignVo.setFileResp(fileResps);
        if (edmEmailCampaign.getSendTime() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            edmEmailCampaignVo.setSendTime(sdf.format(edmEmailCampaign.getSendTime()));
        }
        return BaseResult.ofSuccess(edmEmailCampaignVo);
    }

    public EdmEmailCampaign getEdmCampaignById(Long id) {
        return baseMapper.getEdmEmailCampaignById(id);
    }


    public BaseResult<List<EdmEmailCampaignVo>> getEdmEmailCampaignById(List<Long> ids) {
        List<EdmEmailCampaignVo> edmEmailCampaignVos = new ArrayList<>();
        if (ids.size() == 0) {
            return BaseResult.ofSuccess(edmEmailCampaignVos);
        }
        List<EdmEmailCampaign> edmEmailCampaigns = baseMapper.selectByIds(ids);
        if (Objects.isNull(edmEmailCampaigns)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        Map<Long, String> userNameMap = userQueryService.getUserIdNameMapByUserIds(edmEmailCampaigns.stream().map(EdmEmailCampaign::getCreateBy).toList());
        edmEmailCampaigns.forEach(emailCampaign -> {
            EdmEmailCampaignVo edmEmailCampaignVo = new EdmEmailCampaignVo();
            BeanUtils.copyProperties(emailCampaign, edmEmailCampaignVo);
            List<EdmEmailSending> list = edmEmailSendingService.getBaseMapper().selectList(new LambdaQueryWrapper<EdmEmailSending>().eq(EdmEmailSending::getCampaignId, edmEmailCampaignVo.getId()));
            edmEmailCampaignVo.setSendNum(list.stream().filter(l -> l.getSendStatus() != null && l.getSendStatus() == 1).toList().size());
            edmEmailCampaignVo.setArriveNum(list.stream().filter(l -> l.getDeliveryStatus() != null && l.getDeliveryStatus() == 1).toList().size());
            edmEmailCampaignVo.setOpenNum(list.stream().filter(l -> l.getOpenStatus() != null && l.getOpenStatus() == 1).toList().size());
            edmEmailCampaignVo.setClickNum(list.stream().filter(l -> l.getClickStatus() != null && l.getClickStatus() == 1).toList().size());
            edmEmailCampaignVo.setProbeNum(list.stream().filter(l -> l.getProbeFeedback() != null && l.getClickStatus() == 1).toList().size());
            //设置创建人
            edmEmailCampaignVo.setCreateName(userNameMap.getOrDefault(emailCampaign.getCreateBy(), emailCampaign.getCreateBy().toString()));

            if (ObjectUtils.isNotNull(edmEmailCampaignVo.getLastReply())) {
                String[] splitReply = edmEmailCampaignVo.getLastReply().split(REGEX);
                if (Arrays.stream(splitReply).toList().size() > 1) {
                    edmEmailCampaignVo.setLastReply(splitReply[0] + BR + TimeDifferenceUtils.calculateTimeDifference(Long.parseLong(splitReply[1]), System.currentTimeMillis()));
                }
            }
            //查询关联客群所有邮箱数 判断sendNum和邮箱数一致则更新为完成状态
            if (edmEmailCampaignVo.getSendNum() > 0 && emailCampaign.getGroupId().intValue() == edmEmailCampaignVo.getSendNum()) {
                emailCampaign.setSendStatus(2);
                edmEmailCampaignVo.setSendStatus(2);
                this.updateById(emailCampaign);
            }
            edmEmailCampaignVos.add(edmEmailCampaignVo);
        });
        edmEmailCampaignVos.sort(Comparator.comparing(EdmEmailCampaignVo::getCreateTime).reversed());
        return BaseResult.ofSuccess(edmEmailCampaignVos);
    }

    /**
     * 分页查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public Page<EdmEmailCampaign> getPage(EdmEmailCampaignSearchVo searchVo) {
        int pageNum = searchVo.getPageNum();
        int pageSize = searchVo.getPageSize();
        Page<EdmEmailCampaign> page = new Page<>(pageNum, pageSize);
        Page<EdmEmailCampaign> results = baseMapper.getPage(page, searchVo);
        List<EdmEmailCampaign> records = results.getRecords();
        if (CollUtil.isEmpty(records)) {
            return results;
        }
        Map<Long, String> userNameMap = userQueryService.getUserIdNameMapByUserIds(records.stream().map(EdmEmailCampaign::getCreateBy).toList());
        records.forEach(emailCampaign -> {
            //设置创建人
            emailCampaign.setCreateName(userNameMap.getOrDefault(emailCampaign.getCreateBy(), emailCampaign.getCreateBy().toString()));

            if (ObjectUtils.isNotNull(emailCampaign.getLastReply())) {
                String[] splitReply = emailCampaign.getLastReply().split(REGEX);
                if (Arrays.stream(splitReply).toList().size() > 1) {
                    emailCampaign.setLastReply(splitReply[0] + BR + TimeDifferenceUtils.calculateTimeDifference(Long.parseLong(splitReply[1]), System.currentTimeMillis()));
                }
            }
        });
        return results;
    }

    /**
     * 新增数据
     *
     * @param edmEmailCampaign 实例对象
     * @return 实例对象
     */
    public BaseResult<EdmEmailCampaign> insert(EdmEmailCampaignVo edmEmailCampaign) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        EdmEmailCampaign edmEmailCampaignEntity = new EdmEmailCampaign();
        BeanUtils.copyProperties(edmEmailCampaign, edmEmailCampaignEntity);
        edmEmailCampaign.setEmails(edmEmailCampaign.getEmails().stream().collect(Collectors.toSet()).stream().toList());
        edmEmailCampaignEntity.setOrgId(orgId);
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (edmEmailCampaign.getSendTime() != null) {
            try {
                Date date = dateFormat.parse(edmEmailCampaign.getSendTime());
                edmEmailCampaignEntity.setSendTime(date);
            } catch (Exception e) {
                log.error("任务保存日期格式化失败: parse error ", e);
            }
        }
        long id = IdWorker.getId();
        edmEmailCampaignEntity.setId(id);
        //如果前端没传 则默认为0
        if (ObjectUtils.isNull(edmEmailCampaign.getSendStatus())) {
            edmEmailCampaignEntity.setSendStatus(0);
        }
        if (edmEmailCampaign.getEmails().size() > 0) {
            edmEmailCampaignEntity.setGroupId((long) edmEmailCampaign.getEmails().size());
        } else if (edmEmailCampaign.getGroupIds().size() > 0) {
            List<EdmCustomerVo> customers = edmCustomerGroupService.getEdmCustomersByGroupIds(edmEmailCampaign.getGroupIds(), orgId);
            edmEmailCampaignEntity.setGroupId((long) customers.size());
        }
        edmEmailCampaignEntity.setCreateName(user.getRealName());
        baseMapper.insert(edmEmailCampaignEntity);

        threadPoolTaskExecutor.execute(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                edmEmailCampaign.getGroupIds().forEach(e -> {
                    EdmEmailCampaignCustomer edmEmailCampaignCustomer = new EdmEmailCampaignCustomer();
                    edmEmailCampaignCustomer.setCampaignId(id);
                    edmEmailCampaignCustomer.setGroupId(e);
                    edmEmailCampaignCustomerService.insert(edmEmailCampaignCustomer);
                });
                edmEmailCampaign.getEmails().forEach(e -> {
                    EdmEmailCampaignRecipient edmEmailCampaignCustomer = new EdmEmailCampaignRecipient();
                    edmEmailCampaignCustomer.setCampaignId(id);
                    edmEmailCampaignCustomer.setEmail(e);
                    edmEmailCampaignRecipientService.insert(edmEmailCampaignCustomer);
                });
            } catch (Exception e) {
                log.error("任务保存失败: insert error ", e);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });
        // 保存活动邮件内容图片等信息  内容可能有模板的图片 也有邮件正文后面加的的图片
        sysFileService.updateFileRelated(edmEmailCampaign.getFileReq(), id);
        return BaseResult.ofSuccess(edmEmailCampaignEntity);
    }


    /**
     * 修改数据
     *
     * @param edmEmailCampaign 实例对象
     * @return 实例对象
     */
    public BaseResult<EdmEmailCampaign> update(EdmEmailCampaignVo edmEmailCampaign) {
        EdmEmailCampaign edmEmailCampaignEntity = new EdmEmailCampaign();
        BeanUtils.copyProperties(edmEmailCampaign, edmEmailCampaignEntity);
        edmEmailCampaignEntity.setCreateTime(null);
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (edmEmailCampaign.getSendTime() != null) {
            try {
                Date date = dateFormat.parse(edmEmailCampaign.getSendTime());
                edmEmailCampaignEntity.setSendTime(date);
            } catch (Exception e) {
                log.error("任务更新日期格式化失败: parse error ", e);
            }
        }
        baseMapper.updateById(edmEmailCampaignEntity);
        edmEmailCampaignCustomerService.getBaseMapper().delete(new LambdaQueryWrapper<EdmEmailCampaignCustomer>().eq(EdmEmailCampaignCustomer::getCampaignId, edmEmailCampaign.getId()));
        edmEmailCampaignRecipientService.getBaseMapper().delete(new LambdaQueryWrapper<EdmEmailCampaignRecipient>().eq(EdmEmailCampaignRecipient::getCampaignId, edmEmailCampaign.getId()));

        SecurityUserInfo user = SecurityUtil.getUser();
        threadPoolTaskExecutor.execute(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                edmEmailCampaign.getGroupIds().forEach(e -> {
                    EdmEmailCampaignCustomer edmEmailCampaignCustomer = new EdmEmailCampaignCustomer();
                    edmEmailCampaignCustomer.setCampaignId(edmEmailCampaign.getId());
                    edmEmailCampaignCustomer.setGroupId(e);
                    edmEmailCampaignCustomerService.insert(edmEmailCampaignCustomer);
                });
                edmEmailCampaign.getEmails().forEach(e -> {
                    EdmEmailCampaignRecipient edmEmailCampaignCustomer = new EdmEmailCampaignRecipient();
                    edmEmailCampaignCustomer.setCampaignId(edmEmailCampaign.getId());
                    edmEmailCampaignCustomer.setEmail(e);
                    edmEmailCampaignRecipientService.insert(edmEmailCampaignCustomer);
                });
            } catch (Exception e) {
                log.error("任务更新失败: update error ", e);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });
        // 变更模板内容图片等信息
        sysFileService.updateFileRelated(edmEmailCampaign.getFileReq(), edmEmailCampaign.getId());
        return BaseResult.ofSuccess(edmEmailCampaignEntity);
    }

    /**
     * 通过主键删除数据
     *
     * @return 是否成功
     */
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<EdmEmailCampaign> lqw = new LambdaUpdateWrapper<>();
        lqw.set(EdmEmailCampaign::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(CollUtil.isNotEmpty(idList), EdmEmailCampaign::getId, idList);
        int delete = baseMapper.update(lqw);
        return BaseResult.ofSuccess(delete);
    }

    public BaseResult<EdmEmailCampaignVo> start(EdmEmailCampaignVo edmEmailCampaign, boolean isStart) {
        edmEmailCampaign.setSendStatus(1);
        edmEmailCampaign.setEmails(edmEmailCampaign.getEmails().stream().collect(Collectors.toSet()).stream().toList());
        if (isStart) {
            EdmEmailCampaign edm = baseMapper.getEdmEmailCampaignById(edmEmailCampaign.getId());
            if (Objects.isNull(edm)) {
                edmEmailCampaign.setId(this.insert(edmEmailCampaign).getData().getId());
            } else {
                //更新状态
                this.update(edmEmailCampaign);
            }
        }
        //发送邮件
        if (edmEmailCampaign.getSendTimeType() == 0 || (edmEmailCampaign.getSendTimeType() == 1 && !isStart)) {
            if (isStart) {
                SecurityUserInfo user = SecurityUtil.getUser();
                threadPoolTaskExecutor.execute(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        sendMail(edmEmailCampaign);
                    } catch (Exception e) {
                        log.error("定时任务发送邮件失败: sendMail error ", e);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
            } else {
                SecurityUserInfo user = new SecurityUserInfo();
                user.setTenantId(edmEmailCampaign.getTenantId());
                user.setOrgId(edmEmailCampaign.getOrgId());
                threadPoolTaskExecutor.execute(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        sendMail(edmEmailCampaign);
                    } catch (Exception e) {
                        log.error("定时任务发送邮件失败: sendMail error ", e);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });
            }
        }
        return BaseResult.ofSuccess(edmEmailCampaign);
    }


    /**
     * edm营销任务定时发送
     */
    public void queryAndSend() {
        // 获取当前时间
        Calendar calendar = Calendar.getInstance();
        Date dateBeforeAddingMinute = calendar.getTime();
        // 添加5分钟
        calendar.add(Calendar.MINUTE, 5);
        // 获取修改后的时间
        Date dateAfterAddingMinute = calendar.getTime();
        List<EdmEmailCampaign> emailCampaignList = this.getBaseMapper().selectAllList(dateBeforeAddingMinute, dateAfterAddingMinute);
        log.info("起始时间：{},结束时间:{},处理的邮件数量:{}", dateBeforeAddingMinute, dateAfterAddingMinute, emailCampaignList.size());
        emailCampaignList.forEach(emailCampaign -> {
            EdmEmailCampaignVo edmEmailCampaignVo = getEdmEmailCampaignVo(emailCampaign,
                    new LambdaQueryWrapper<EdmEmailCampaignCustomer>().eq(EdmEmailCampaignCustomer::getCampaignId, emailCampaign.getId()),
                    new LambdaQueryWrapper<EdmEmailCampaignRecipient>().eq(EdmEmailCampaignRecipient::getCampaignId, emailCampaign.getId()));
            this.start(edmEmailCampaignVo, false);
            //更新发送状态
            this.getBaseMapper().updateSendTimeType(edmEmailCampaignVo.getId(), 2);
        });
    }

    private @NotNull EdmEmailCampaignVo getEdmEmailCampaignVo(EdmEmailCampaign emailCampaign, LambdaQueryWrapper<EdmEmailCampaignCustomer> eq, LambdaQueryWrapper<EdmEmailCampaignRecipient> eq1) {
        EdmEmailCampaignVo edmEmailCampaignVo = new EdmEmailCampaignVo();
        BeanUtils.copyProperties(emailCampaign, edmEmailCampaignVo);
        List<EdmEmailCampaignCustomer> aList = edmEmailCampaignCustomerService.getBaseMapper()
                .selectList(eq);
        List<EdmEmailCampaignRecipient> bList = edmEmailCampaignRecipientService.getBaseMapper()
                .selectList(eq1);
        List<Long> groupList = aList.stream()
                .map(EdmEmailCampaignCustomer::getGroupId)
                .collect(Collectors.toList());
        edmEmailCampaignVo.setGroupIds(groupList);
        List<String> addressList = bList.stream()
                .map(EdmEmailCampaignRecipient::getEmail)
                .collect(Collectors.toList());
        if (addressList.size() > 0) {
            edmEmailCampaignVo.setEmails(addressList);
        }
        return edmEmailCampaignVo;
    }

    private void sendMail(EdmEmailCampaignVo edmEmailCampaign) {
        List<String> originalEmails = edmEmailCampaign.getEmails();
        List<String> copiedEmails = new ArrayList<>(originalEmails.size());
        copiedEmails.addAll(originalEmails);
        List<String> sended = new ArrayList<>();
        SecurityUserInfo user = HuakeSecurityContextHolder.getContext();
        edmEmailCampaign.getGroupIds().forEach(e -> {
            //通过客群查客户
            List<EdmCustomerVo> customers = edmCustomerGroupService.getEdmCustomersByGroupId(e, user.getOrgId());
            customers.forEach(customer -> {
                //通过客户查邮箱
                EdmEmail email = new EdmEmail();
                if (edmEmailCampaign.getEmails().size() > 0) {
                    if (!edmEmailCampaign.getEmails().contains(customer.getEmail()) || sended.contains(customer.getEmail())) {
                        //如果没有 跳出不发送
                        return;
                    }
                    //如果有则从emails中删除
                    copiedEmails.remove(customer.getEmail());
                    sended.add(customer.getEmail());
                }
                email.setEmail(customer.getEmail());
                email.setCustomerName(customer.getName());
                email.setCountry(customer.getCountryName());
                email.setContactName(customer.getContactName());
                email.setCampaignId(edmEmailCampaign.getId());
                email.setCustomerId(customer.getCustomerId());
                email.setSenderAddress(edmEmailCampaign.getSenderAddress());
                email.setReplyAddress(edmEmailCampaign.getReplyAddress());
                email.setTemplate(edmEmailCampaign.getContent());
                // 占位符预置数据
                Map<String, String> dataMap = new HashMap<>();
                dataMap.put(CONTACT_NAME, email.getContactName());
                dataMap.put(CUSTOMER_NAME, customer.getName());
                dataMap.put(NAME, email.getCustomerName());
                // 替换占位符
                String replacedTemplate = MailTemplateHelper.replacePlaceholders(email.getTemplate(), dataMap);
                email.setSubject(MailTemplateHelper.replacePlaceholders(edmEmailCampaign.getSubject(), dataMap));
                email.setContent(replacedTemplate);
                try {
                    //发送记录为未发送
                    EdmEmailSending edmEmailSending = new EdmEmailSending();
                    BeanUtils.copyProperties(email, edmEmailSending);
                    Long sendId = IdWorker.getId();
                    edmEmailSending.setId(sendId);
                    email.setSendId(sendId);
                    email.setSenderId(edmEmailCampaign.getSenderId());
                    edmEmailSending.setCustomerName(customer.getName());
                    edmEmailSending.setCountry(customer.getCountryName());
                    edmEmailSending.setContactName(customer.getContactName());
                    edmEmailSending.setOrgId(user.getOrgId());
                    edmEmailSendingService.getBaseMapper().insert(edmEmailSending);
                    Thread.sleep(1000);
                    edmMailService.sendRedisQueue(email);
                } catch (ServiceException ex) {
                    throw ex;
                } catch (Exception ex) {
                    throw new ServiceException(ex);
                }
            });
        });
        copiedEmails.forEach(e -> {
            EdmEmail email = new EdmEmail();
            email.setEmail(e);
            email.setCustomerName("");
            email.setCountry("");
            email.setContactName("");
            email.setCampaignId(edmEmailCampaign.getId());
            email.setCustomerId(0L);
            email.setSenderAddress(edmEmailCampaign.getSenderAddress());
            email.setReplyAddress(edmEmailCampaign.getReplyAddress());
            email.setTemplate(edmEmailCampaign.getContent());
            // 占位符预置数据
            Map<String, String> dataMap = new HashMap<>();
            dataMap.put(CONTACT_NAME, email.getContactName());
            dataMap.put(CUSTOMER_NAME, email.getCustomerName());
            dataMap.put(NAME, email.getCustomerName());
            // 替换占位符
            String replacedTemplate = MailTemplateHelper.replacePlaceholders(email.getTemplate(), dataMap);
            email.setSubject(MailTemplateHelper.replacePlaceholders(edmEmailCampaign.getSubject(), dataMap));
            email.setContent(replacedTemplate);
            try {
                //发送记录为未发送
                EdmEmailSending edmEmailSending = new EdmEmailSending();
                BeanUtils.copyProperties(email, edmEmailSending);
                Long sendId = IdWorker.getId();
                edmEmailSending.setId(sendId);
                email.setSendId(sendId);
                email.setSenderId(edmEmailCampaign.getSenderId());
                edmEmailSending.setCustomerName("");
                edmEmailSending.setCountry("");
                edmEmailSending.setContactName("");
                edmEmailSending.setOrgId(user.getOrgId());
                edmEmailSendingService.getBaseMapper().insert(edmEmailSending);
                Thread.sleep(1000);
                edmMailService.sendRedisQueue(email);
            } catch (ServiceException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new ServiceException(ex);
            }
        });
    }

    public void updateLastReply(Long campaignId, String lastReply, Integer status) {
        baseMapper.updateLastReply(campaignId, lastReply, status);
    }


}
