package com.huake.erp.file.consumer;

import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.file.api.constants.FileConstants;
import com.huake.erp.file.api.dto.ObjIdsAndObjTypeDto;
import com.huake.erp.file.api.enums.FileMethodEnum;
import com.huake.erp.file.service.SysFileRelatedService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Slf4j
@Service
@RocketMQMessageListener(topic = FileConstants.FILE_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + FileConstants.FILE_TGA_SYS_FILE_RELATED,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + FileConstants.FILE_CONSUMER_GROUP)
public class SysFileRelatedConsumer implements RocketMQListener {

    @Resource
    private SysFileRelatedService sysFileRelatedService;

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
            // 根据方法名进行路由
            switch (fileMethodEnum) {
                case DELETE_FILE_RELATED_BY_OBJ_IDS:
                    List<Long> deleteMailIds = OutboxMessageUtil.getLongList(messageView);
                    sysFileRelatedService.deleteFileRelatedByObjIds(deleteMailIds);
                    break;
                case DELETE_FILE_RELATED_BY_OBJ_IDS_AND_OBJ_TYPE:
                    ObjIdsAndObjTypeDto objIdsAndObjTypeDto = OutboxMessageUtil.getMessageBody(messageView, ObjIdsAndObjTypeDto.class);
                    sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(objIdsAndObjTypeDto.getObjIds(), objIdsAndObjTypeDto.getObjType());
                    break;
                default:
                    log.warn("未知的方法名: {}, serviceClass: {}", methodName, serviceClass);
                    break;
            }
            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            log.error("处理附件关联信息消息失败", e);
            return ConsumeResult.FAILURE;
        }
    }

}
