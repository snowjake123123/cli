package com.huake.erp.common.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.dao.ChatRelationMapper;
import com.huake.erp.common.entity.ArchiveContactVO;
import com.huake.erp.common.entity.ChatRecordQueryDTO;
import com.huake.erp.common.entity.ChatRecordVO;
import com.huake.erp.common.entity.WhatsAppAccountVO;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.ChatErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ChatRelationServiceImpl implements ChatRelationService {

    @Resource
    private ChatRelationMapper chatRelationMapper;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MM-dd HH:mm");

    @Override
    public Page<ChatRecordVO> getChatRecordsPage(ChatRecordQueryDTO query) {
        try {
            // 参数校验
            if (query.getPageNum() == null || query.getPageNum() < 1) {
                query.setPageNum(1);
            }
            if (query.getPageSize() == null || query.getPageSize() < 1) {
                query.setPageSize(20);
            }

            // 创建分页对象
            Page<ChatRecordVO> page = new Page<>(query.getPageNum(), query.getPageSize());

            // 执行查询
            List<ChatRecordVO> records = chatRelationMapper.selectChatRecords(page, query);

            // 格式化时间
            if (CollectionUtils.isNotEmpty(records)) {
                records.forEach(record -> {
                    if (record.getMessageTime() != null) {
                        record.setFormattedTime(dateFormat.format(record.getMessageTime()));
                    }
                });
            }

            // 设置分页数据
            page.setRecords(records);

            // 如果没有查询到数据，但需要total，可以执行count查询
            if (page.getTotal() == 0 && CollectionUtils.isNotEmpty(records)) {
                Long total = chatRelationMapper.countChatRecords(query);
                page.setTotal(total != null ? total : 0);
            }

            log.info("查询聊天记录成功，共{}条记录", page.getTotal());
            return page;

        } catch (Exception e) {
            log.error("查询聊天记录失败", e);
            throw new ServiceException(ChatErrorCode.E47200, e.getMessage());
        }
    }

    @Override
    public List<ChatRecordVO> getChatRecordsList(ChatRecordQueryDTO query) {
        try {
            // 设置不分页
            query.setPageNum(1);
            query.setPageSize(Integer.MAX_VALUE);

            // 创建分页对象（用于传递参数）
            Page<ChatRecordVO> page = new Page<>(1, Integer.MAX_VALUE);

            // 执行查询
            List<ChatRecordVO> records = chatRelationMapper.selectChatRecords(page, query);

            // 格式化时间
            if (CollectionUtils.isNotEmpty(records)) {
                records.forEach(record -> {
                    if (record.getMessageTime() != null) {
                        record.setFormattedTime(dateFormat.format(record.getMessageTime()));
                    }
                });
            }

            log.info("查询聊天记录列表成功，共{}条记录", records.size());
            return records;

        } catch (Exception e) {
            log.error("查询聊天记录列表失败", e);
            throw new ServiceException(ChatErrorCode.E47201, e.getMessage());
        }
    }

    @Override
    public List<ArchiveContactVO> getArchiveContacts(String customerName, String contactName) {
        try {
            // 获取当前租户和组织ID（从上下文获取）
            Long tenantId = getCurrentTenantId();
            Long orgId = getCurrentOrgId();

            List<ArchiveContactVO> contacts = chatRelationMapper.selectArchiveContacts(
                    customerName, contactName, tenantId, orgId);

            log.info("查询档案联系人成功，共{}条记录", contacts.size());
            return contacts;

        } catch (Exception e) {
            log.error("查询档案联系人失败", e);
            throw new ServiceException(ChatErrorCode.E47202, e.getMessage());
        }
    }

    @Override
    public List<WhatsAppAccountVO> getWhatsAppAccounts(String accountNo, String accountType) {
        try {
            // 获取当前租户ID
            Long tenantId = getCurrentTenantId();

            List<WhatsAppAccountVO> accounts = chatRelationMapper.selectWhatsAppAccounts(
                    accountNo, accountType, tenantId);

            log.info("查询WhatsApp账号成功，共{}条记录", accounts.size());
            return accounts;

        } catch (Exception e) {
            log.error("查询WhatsApp账号失败", e);
            throw new ServiceException(ChatErrorCode.E47203, e.getMessage());
        }
    }

    @Override
    public ChatRecordQueryDTO clearQueryConditions() {
        // 返回默认查询条件
        ChatRecordQueryDTO query = new ChatRecordQueryDTO();
        query.setTenantId(getCurrentTenantId());
        query.setOrgId(getCurrentOrgId());
        query.setPageNum(1);
        query.setPageSize(20);
        query.setAccountType("whatsapp");
        return query;
    }

    @Override
    public Map<String, Object> getMessageDetail(Long messageId, Long accountId) {
        try {
            Map<String, Object> result = new HashMap<>();

            // 这里可以调用chat服务的接口获取消息详情
            // 或者直接查询jh-erp-chat数据库的message表和raw_message表

            // 示例：构建返回数据
            result.put("messageId", messageId);
            result.put("accountId", accountId);
            result.put("timestamp", System.currentTimeMillis());
            result.put("status", "success");

            log.info("获取消息详情成功，messageId: {}", messageId);
            return result;

        } catch (Exception e) {
            log.error("获取消息详情失败", e);
            throw new RuntimeException("获取消息详情失败", e);
        }
    }

    /**
     * 获取当前租户ID
     */
    private Long getCurrentTenantId() {
        // 从登录上下文获取
        SecurityUserInfo user = SecurityUtil.getUser();
        return user.getTenantId();
    }

    /**
     * 获取当前组织ID
     */
    private Long getCurrentOrgId() {
        // 从登录上下文获取
        SecurityUserInfo user = SecurityUtil.getUser();
        return user.getOrgId();
    }
}
