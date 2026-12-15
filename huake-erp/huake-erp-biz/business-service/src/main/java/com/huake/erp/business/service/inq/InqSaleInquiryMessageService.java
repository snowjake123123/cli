package com.huake.erp.business.service.inq;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqSaleInquiryMapper;
import com.huake.erp.business.entity.inq.InqInquiryPerson;
import com.huake.erp.business.entity.inq.InqPurInquiryDutyRelation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 销售询价单发送消息服务类
 *
 * @author heyangyang
 * @since 2026-01-15
 */

@Service
@Slf4j
public class InqSaleInquiryMessageService extends ServiceImpl<InqSaleInquiryMapper, InqSaleInquiry> {

    @Resource
    private InqInquiryPersonService inqInquiryPersonService;
    @Resource
    private InqPurInquiryDutyRelationService inqPurInquiryDutyRelationService;
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;

    /**
     * 组装删除消息
     *
     * @param inqSaleInquiryList 询价单ID列表
     */
    public List<MessagePushParam> assemblyDeleteInquiryMessage(List<InqSaleInquiry> inqSaleInquiryList) {
        List<MessagePushParam> result = Lists.newArrayList();
        if (CollUtil.isEmpty(inqSaleInquiryList)) {
            return result;
        }


        // 获取参与人
        List<Long> inquiryIdList = inqSaleInquiryList.stream().map(InqSaleInquiry::getInquiryId).toList();
        List<InqInquiryPerson> inquiryPersonList = inqInquiryPersonService.getInquiryPersonList(inquiryIdList);

        // 获取采购负责人
        List<Long> purInquiryIdList = inqSaleInquiryList.stream().map(InqSaleInquiry::getPurInquiryId).toList();
        List<InqPurInquiryDutyRelation> purUserIdList = inqPurInquiryDutyRelationService.getPurchaseUserIdList(purInquiryIdList);

        SecurityUserInfo user = SecurityUtil.getUser();
        for (InqSaleInquiry inqSaleInquiry : inqSaleInquiryList) {
            // 参与人
            Set<Long> saleUserIdList = inquiryPersonList.stream().filter(inquiryPerson -> inquiryPerson.getSaleInquiryId().equals(inqSaleInquiry.getInquiryId()))
                    .map(InqInquiryPerson::getUserId).collect(Collectors.toSet());

            // 采购负责人
            List<Long> purUserIdlist = purUserIdList.stream().filter(purUserId -> purUserId.getInquiryId().equals(inqSaleInquiry.getPurInquiryId()))
                    .map(InqPurInquiryDutyRelation::getUserId).toList();
            saleUserIdList.addAll(purUserIdlist);
            saleUserIdList.removeIf(us -> us.equals(user.getUserId()));
            if (CollUtil.isEmpty(saleUserIdList)) {
                // 没有人的情况下，无需发送消息
                log.info("除过当前操作人之外,无其他可发送消息人员");
                continue;
            }
            // 发送手动释放消息
            Object[] contentParams = {inqSaleInquiry.getSheetCode(), user.getRealName()};
            MessagePushParam pushParam = new MessagePushParam(saleUserIdList);
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            result.add(pushParam);
        }
        return result;
    }

    /**
     * 发送删除询价单消息
     *
     * @param messagePushParams 发送的消息内容
     */
    public void sendDeleteInquiryMessage(List<MessagePushParam> messagePushParams) {
        if (CollUtil.isEmpty(messagePushParams)) {
            return;
        }
        // 发送消息
        messagePushParams.forEach(messagePushParam ->
                MessagePushUtil.syncPushMessage(MessageKeyEnum.SALE_INQUIRY_DELETE_MSG, messagePushParam)
        );

    }

    /**
     * 组装删除询价单产品消息
     *
     * @param inqSaleInquiryProductSpuList 询价单产品列表
     */
    public MessagePushParam assemblyDeleteInquiryProductMessage(List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpuList) {
        if (CollUtil.isEmpty(inqSaleInquiryProductSpuList)) {
            return null;
        }

        inqSaleInquiryProductSpuList = inqSaleInquiryProductSpuList.stream().filter(spu -> Objects.equals(spu.getIsInquired(), true)).toList();
        if (CollUtil.isEmpty(inqSaleInquiryProductSpuList)) {
            log.info("无询价产品,无需发送消息");
            return null;
        }

        InqSaleInquiryProductSpu inqSaleInquiryProductSpu = inqSaleInquiryProductSpuList.stream().findFirst().orElse(null);
        if (Objects.isNull(inqSaleInquiryProductSpu)) {
            return null;
        }

        List<InqInquiryPerson> inquiryPersonList = Lists.newArrayList();
        // 获取参与人
        if (Objects.nonNull(inqSaleInquiryProductSpu.getSaleInquiryId())) {
            inquiryPersonList = inqInquiryPersonService.getInquiryPersonList(Collections.singletonList(inqSaleInquiryProductSpu.getSaleInquiryId()));
        }
        // 获取采购负责人
        List<InqPurInquiryDutyRelation> purUserIdList = Lists.newArrayList();
        if (Objects.nonNull(inqSaleInquiryProductSpu.getPurInquiryId())) {
            purUserIdList = inqPurInquiryDutyRelationService.getPurchaseUserIdList(Collections.singletonList(inqSaleInquiryProductSpu.getPurInquiryId()));
        }
        // 发送手动释放消息
        SecurityUserInfo user = SecurityUtil.getUser();
        // 参与人
        Set<Long> saleUserIdList = inquiryPersonList.stream().map(InqInquiryPerson::getUserId).collect(Collectors.toSet());

        // 采购负责人
        List<Long> purUserIdlist = purUserIdList.stream().map(InqPurInquiryDutyRelation::getUserId).toList();
        saleUserIdList.addAll(purUserIdlist);
        saleUserIdList.removeIf(us -> us.equals(user.getUserId()));
        if (CollUtil.isEmpty(saleUserIdList)) {
            // 没有人的情况下，无需发送消息
            log.info("除过当前操作人之外,无其他可发送消息人员");
            return null;
        }

        InqPurInquirySheet inqPurInquirySheet = inqPurInquirySheetService.getById(inqSaleInquiryProductSpu.getPurInquiryId());
        String productNames = inqSaleInquiryProductSpuList.stream().map(InqSaleInquiryProductSpu::getPdCnName).collect(Collectors.joining(","));
        Object[] contentParams = {inqPurInquirySheet.getSheetCode(), productNames, user.getRealName()};
        MessagePushParam pushParam = new MessagePushParam(saleUserIdList);
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.addMessageJump(inqPurInquirySheet.getInquiryId(), BizSourceBillTypeEnum.INQ_PUR_INQUIRY, inqPurInquirySheet.getSheetCode(), user.getUserId());
        return pushParam;
    }

    /**
     * 发送删除询价单产品消息
     *
     * @param messagePushParam 删除询价单产品消息
     */
    public void sendDeleteInquiryProductMessage(MessagePushParam messagePushParam) {
        if (Objects.isNull(messagePushParam)) {
            return;
        }
        MessagePushUtil.syncPushMessage(MessageKeyEnum.SALE_INQUIRY_PRODUCT_DELETE_MSG, messagePushParam);
    }
}
