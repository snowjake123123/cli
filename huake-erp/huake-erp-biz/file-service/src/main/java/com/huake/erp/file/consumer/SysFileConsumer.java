package com.huake.erp.file.consumer;

import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.file.api.constants.FileConstants;
import com.huake.erp.file.api.dto.BizFileReqAndObjIdDto;
import com.huake.erp.file.api.dto.BizFileReqsAndObjIdDto;
import com.huake.erp.file.api.enums.FileMethodEnum;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.system.vo.req.BizFileReq;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Slf4j
@Service
@RocketMQMessageListener(topic = FileConstants.FILE_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + FileConstants.FILE_TGA_SYS_FILE_RELATED,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + FileConstants.FILE_CONSUMER_GROUP)
public class SysFileConsumer implements RocketMQListener {

    @Resource
    private SysFileService sysFileService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        try {
            // 获取完整的OutboxMessage对象
            OutboxMessage outboxMessage = OutboxMessageUtil.getOutboxMessage(messageView);

            // 获取服务类名和方法名
            String serviceClass = outboxMessage.getServiceClass();
            String methodName = outboxMessage.getMethodName();
            FileMethodEnum fileMethodEnum = FileMethodEnum.getByMethodName(methodName);
            if (fileMethodEnum == null) {
                log.error("没有传递需要处理的方法。主题为：{}，tag为：{}，methodName为：{}，outboxId为：{}",
                        outboxMessage.getTopic(), outboxMessage.getTags(), outboxMessage.getMethodName(), outboxMessage.getId());
                return ConsumeResult.FAILURE;
            }
            switch (fileMethodEnum) {
                case UPDATE_FILE_RELATED_SIMPLE:
                    BizFileReq bizFileReq = OutboxMessageUtil.getMessageBody(messageView, BizFileReq.class);
                    sysFileService.updateFileRelated(bizFileReq);
                    break;
                case UPDATE_FILE_RELATED:
                    BizFileReqAndObjIdDto bizFileReqAndObjIdDto = OutboxMessageUtil.getMessageBody(messageView, BizFileReqAndObjIdDto.class);
                    sysFileService.updateFileRelated(bizFileReqAndObjIdDto.getFileReq(), bizFileReqAndObjIdDto.getObjId());
                case UPDATE_FILE_RELATED_LIST:
                    BizFileReqsAndObjIdDto bizFileReqsAndObjIdDto = OutboxMessageUtil.getMessageBody(messageView, BizFileReqsAndObjIdDto.class);
                    sysFileService.updateFileRelated(bizFileReqsAndObjIdDto.getFileReqList(), bizFileReqsAndObjIdDto.getObjId());
                    break;
                default:
                    log.warn("未知的方法名: {}, serviceClass: {}", methodName, serviceClass);
                    break;
            }
            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            log.error("处理附件信息失败", e);
            return ConsumeResult.FAILURE;
        }
    }

}
