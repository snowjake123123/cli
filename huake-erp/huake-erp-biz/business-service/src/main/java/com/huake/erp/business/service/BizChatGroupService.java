package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizChatGroupMapper;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizChatGroup;
import com.huake.erp.business.entity.BizChatMember;
import com.huake.erp.business.entity.BizSaleInquirySheet;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.resp.BizChatMemberVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 销售询价单聊天组群表(BizChatGroup)表服务实现类
 *
 * @author sunxk
 * @since 2023-03-25
 */
@Slf4j
@Service
public class BizChatGroupService extends ServiceImpl<BizChatGroupMapper, BizChatGroup> {


    @Resource
    private BizChatGroupMapper bizChatGroupMapper;

    @Resource
    private BizChatMemberService chatMemberService;

    @Resource
    private BizSaleInquirySheetService saleInquirySheetService;

    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;

    /**
     * 查询聊天群组
     *
     * @param groupId 主键
     * @return 实例对象
     */
    public BaseResult<BizChatGroup> queryById(Long groupId) {
        BizChatGroup chatGroup = this.bizChatGroupMapper.queryById(groupId);
        // 群属于其它组织时按无数据处理，避免用其它组织的id查看沟通群
        if (Objects.isNull(chatGroup) || !Objects.equals(chatGroup.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.CHAT_GROUP_NOT_EXIST);
        }
        List<BizChatMemberVo> members = chatMemberService.getGroupMemberByGroupId(groupId);
        chatGroup.setMembers(members);
        return BaseResult.ofSuccess(chatGroup);
    }

    /**
     * 查询聊天群组
     *
     * @param billId 主键
     * @return #{@link BizChatGroup}
     */
    public BizChatGroup checkChatGroupByBillId(Long billId, Boolean checkBillStatus) {
        BizChatGroup chatGroup = this.selectChatGroupByBillId(billId);
        if (Objects.isNull(chatGroup)) {
            throw new ServiceException(BusinessCenterErrorCode.CHAT_GROUP_NOT_EXIST);
        }
        // 校验单据状态
        if (checkBillStatus) {
            if (BizSourceBillTypeEnum.getByValue(chatGroup.getBillType()) == BizSourceBillTypeEnum.AFTER_SALES_ORDER) {
                BizAfterSalesOrder bizAfterSalesOrder = afterSalesOrderService.getBizAfterSalesOrderById(billId);
                if (BizOrderStatusEnum.COMPLETED.getValue().equals(bizAfterSalesOrder.getBillStatus())) {
                    throw new ServiceException(BusinessCenterErrorCode.COMPLETED_ORDER_CAN_NOT_SEND_MSG);
                }
            } else if (BizSourceBillTypeEnum.getByValue(chatGroup.getBillType()) == BizSourceBillTypeEnum.SALES_INQUIRY_SHEET) {
                BizSaleInquirySheet saleInquirySheet = saleInquirySheetService.getBizSaleInquirySheetById(billId);
                if (BizOrderStatusEnum.COMPLETED.getValue().equals(saleInquirySheet.getSheetStatus())) {
                    throw new ServiceException(BusinessCenterErrorCode.COMPLETED_ORDER_CAN_NOT_SEND_MSG);
                }
            }
        }
        List<BizChatMemberVo> members = chatMemberService.getGroupMemberByGroupId(chatGroup.getGroupId());
        chatGroup.setMembers(members);
        return chatGroup;
    }


    /**
     * 查询群组
     *
     * @param billId 单据id
     * @return #{@link BizChatGroup}
     */
    public BizChatGroup selectChatGroupByBillId(Long billId) {
        LambdaQueryWrapper<BizChatGroup> lqw = new LambdaQueryWrapper<>();
        lqw.eq(BizChatGroup::getBillId, billId);
        return this.bizChatGroupMapper.selectOne(lqw);
    }

    /**
     * 查询群组
     *
     * @param billIds 单据id集合
     * @return #{@link BizChatGroup}
     */
    public List<BizChatGroup> selectChatGroupByBillIds(List<Long> billIds) {
        LambdaQueryWrapper<BizChatGroup> lqw = new LambdaQueryWrapper<>();
        lqw.in(BizChatGroup::getBillId, billIds);
        return this.bizChatGroupMapper.selectList(lqw);
    }


    /**
     * 初始化聊天群组、群组成员信息
     *
     * @param chatGroup 实例对象
     * @param members   群组成员
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<BizChatGroup> init(BizChatGroup chatGroup, Set<Long> members) {
        // 保存聊天群组
        Long orgId = SecurityUtil.getUser().getOrgId();
        chatGroup.setOrgId(orgId);
        int insert = this.bizChatGroupMapper.insert(chatGroup);
        if (insert > 0) {
            // 群组创建成功后 保存群组成员
            saveChatGroupMember(chatGroup, members);
        }
        return BaseResult.ofSuccess(chatGroup);
    }

    /**
     * 保存群组成员
     *
     * @param chatGroup 聊天群组
     * @param members   群组成员
     */
    private void saveChatGroupMember(BizChatGroup chatGroup, Collection<Long> members) {
        if (CollUtil.isEmpty(members)) {
            return;
        }
        List<BizChatMember> chatMembers = Lists.newArrayList();
        members.forEach(member -> {
            BizChatMember chatMember = new BizChatMember();
            chatMember.setUserId(member);
            chatMember.setOrgId(chatGroup.getOrgId());
            chatMember.setIsRemove(false);
            chatMember.setGroupId(chatGroup.getGroupId());
            chatMembers.add(chatMember);
        });
        chatMemberService.saveBatch(chatMembers);
    }


    /**
     * 修改原有群组被移除的成员状态
     *
     * @param groupId 聊天群组id
     * @param members 群组成员
     */
    private void updateChatMemberRemoveStatus(Long groupId, Collection<Long> members, Boolean isRemove) {
        if (CollUtil.isEmpty(members)) {
            return;
        }
        LambdaUpdateWrapper<BizChatMember> luw = new LambdaUpdateWrapper<>();
        luw.eq(BizChatMember::getGroupId, groupId);
        luw.in(BizChatMember::getUserId, members);
        luw.set(BizChatMember::getIsRemove, isRemove);
        chatMemberService.update(luw);
    }


    /**
     * 更新聊天群组成员
     *
     * @param billId           询价单id
     * @param addMemberUserIds 新增成员ids
     * @param delMemberUserIds 删除成员ids
     */
    public void changeGroupMembers(Long billId, Set<Long> addMemberUserIds, Set<Long> delMemberUserIds) {
        if (CollUtil.isEmpty(addMemberUserIds) && CollUtil.isEmpty(delMemberUserIds)) {
            return;
        }
        BizChatGroup chatGroup = this.selectChatGroupByBillId(billId);
        if (Objects.isNull(chatGroup)) {
            throw new ServiceException(BusinessCenterErrorCode.CHAT_GROUP_NOT_EXIST);
        }
        Long chatGroupId = chatGroup.getGroupId();
        LambdaQueryWrapper<BizChatMember> lqw = new LambdaQueryWrapper<>();
        lqw.eq(BizChatMember::getGroupId, chatGroupId);
        List<BizChatMember> chatMembers = chatMemberService.list(lqw);
        Set<Long> existMemberUserIds = chatMembers.stream().map(BizChatMember::getUserId).collect(Collectors.toSet());
        doDelGroupMembers(chatGroupId, delMemberUserIds);
        doAddGroupMembers(chatGroupId, addMemberUserIds, existMemberUserIds, chatGroup);
    }

    public void changeGroupMembers(List<Long> billId, Long addMemberUserId, Long delMemberUserId) {
        if (Objects.isNull(addMemberUserId) && Objects.isNull(delMemberUserId)) {
            return;
        }
        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();
        List<BizChatGroup> chatGroups = this.selectChatGroupByBillIds(billId);
        if (CollUtil.isEmpty(chatGroups)) {
            throw new ServiceException(BusinessCenterErrorCode.CHAT_GROUP_NOT_EXIST);
        }
        List<Long> chatGroupIds = chatGroups.stream().map(BizChatGroup::getGroupId).filter(Objects::nonNull).distinct().toList();

        if (CollUtil.isEmpty(chatGroupIds)) {
            log.error("销售询价单聊天群组不存在，销售询价单id：{}", billId.toString());
            return;
        }

        // 删除
        delMemberByUserId(delMemberUserId, chatGroupIds);

        // 新增
        LambdaQueryWrapper<BizChatMember> lqw = new LambdaQueryWrapper<>();
        lqw.in(BizChatMember::getGroupId, chatGroupIds);
        lqw.eq(BizChatMember::getIsRemove, true);
        lqw.eq(BizChatMember::getUserId, addMemberUserId);
        List<BizChatMember> chatMembers = chatMemberService.list(lqw);
        if (CollUtil.isNotEmpty(chatMembers)) {
            List<Long> existUserByGroup = chatMembers.stream().map(BizChatMember::getGroupId).toList();

            LambdaUpdateWrapper<BizChatMember> luw = new LambdaUpdateWrapper<>();
            luw.in(BizChatMember::getGroupId, existUserByGroup);
            luw.eq(BizChatMember::getUserId, addMemberUserId);
            luw.set(BizChatMember::getIsRemove, false);
            chatMemberService.update(luw);

            Collection<Long> subtract = CollUtil.subtract(chatGroupIds, existUserByGroup);
            addMemberByUserId(addMemberUserId, new ArrayList<>(subtract), originalUser);
        } else {
            addMemberByUserId(addMemberUserId, chatGroupIds, originalUser);
        }


    }

    private void addMemberByUserId(Long addMemberUserId, List<Long> chatGroupIds, SecurityUserInfo originalUser) {
        if (CollUtil.isNotEmpty(chatGroupIds)) {
            List<BizChatMember> addChatMembers = Lists.newArrayList();
            chatGroupIds.forEach(group -> {
                BizChatMember chatMember = new BizChatMember();
                chatMember.setUserId(addMemberUserId);
                chatMember.setOrgId(originalUser.getOrgId());
                chatMember.setIsRemove(false);
                chatMember.setGroupId(group);
                addChatMembers.add(chatMember);
            });
            chatMemberService.saveBatch(addChatMembers);
        }
    }

    private void delMemberByUserId(Long delMemberUserId, List<Long> chatGroupIds) {
        if (Objects.isNull(delMemberUserId)) {
            return;
        }
        LambdaUpdateWrapper<BizChatMember> luw = new LambdaUpdateWrapper<>();
        luw.in(BizChatMember::getGroupId, chatGroupIds);
        luw.eq(BizChatMember::getUserId, delMemberUserId);
        luw.set(BizChatMember::getIsRemove, true);
        chatMemberService.update(luw);
    }


    private void doAddGroupMembers(Long chatGroupId, Set<Long> addMemberUserIds, Set<Long> existMemberUserIds,
                                   BizChatGroup chatGroup) {

        if (CollUtil.isEmpty(addMemberUserIds)) {
            return;
        }
        // 取新增成员和原有群组人员差集，差集代表需要新增
        Collection<Long> createUserIds = CollUtil.subtract(addMemberUserIds, existMemberUserIds);
        saveChatGroupMember(chatGroup, createUserIds);

        // 新增成员和原有群组人员交集 如果有交集 需要把交集内的成员 isRemove 改为FALSE
        Set<Long> intersectionUserIds = CollUtil.intersectionDistinct(addMemberUserIds, existMemberUserIds);
        updateChatMemberRemoveStatus(chatGroupId, intersectionUserIds, false);
    }


    private void doDelGroupMembers(Long chatGroupId, Set<Long> delMemberUserIds) {
        updateChatMemberRemoveStatus(chatGroupId, delMemberUserIds, true);
    }


}


