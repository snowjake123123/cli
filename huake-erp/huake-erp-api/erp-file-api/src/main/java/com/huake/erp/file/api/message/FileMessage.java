package com.huake.erp.file.api.message;

import com.huake.erp.common.mq.message.MqMessage;
import com.huake.erp.file.api.constants.FileConstants;
import com.huake.erp.file.api.enums.FileMethodEnum;

public class FileMessage extends MqMessage {
    /**
     * 据业务id集合删除相关文件关联记录
     *
     * @return 文件消息
     */
    public static FileMessage deleteFileRelatedByObjIds() {
        FileMessage message = new FileMessage();
        message.setTopic(FileConstants.FILE_TOPIC);
        message.setTag(FileConstants.FILE_TGA_SYS_FILE_RELATED);
        message.setMethodName(FileMethodEnum.DELETE_FILE_RELATED_BY_OBJ_IDS.name());
        return message;
    }

    public static FileMessage deleteFileRelatedByObjIdsAndObjType() {
        FileMessage message = new FileMessage();
        message.setTopic(FileConstants.FILE_TOPIC);
        message.setTag(FileConstants.FILE_TGA_SYS_FILE_RELATED);
        message.setMethodName(FileMethodEnum.DELETE_FILE_RELATED_BY_OBJ_IDS_AND_OBJ_TYPE.name());
        return message;
    }

    public static FileMessage updateFileRelatedSimple() {
        FileMessage message = new FileMessage();
        message.setTopic(FileConstants.FILE_TOPIC);
        message.setTag(FileConstants.FILE_TGA_SYS_FILE_RELATED);
        message.setMethodName(FileMethodEnum.UPDATE_FILE_RELATED_SIMPLE.name());
        return message;
    }

    public static FileMessage updateFileRelated() {
        FileMessage message = new FileMessage();
        message.setTopic(FileConstants.FILE_TOPIC);
        message.setTag(FileConstants.FILE_TGA_SYS_FILE_RELATED);
        message.setMethodName(FileMethodEnum.UPDATE_FILE_RELATED.name());
        return message;
    }

    public static FileMessage updateFileRelatedList() {
        FileMessage message = new FileMessage();
        message.setTopic(FileConstants.FILE_TOPIC);
        message.setTag(FileConstants.FILE_TGA_SYS_FILE_RELATED);
        message.setMethodName(FileMethodEnum.UPDATE_FILE_RELATED_LIST.name());
        return message;
    }

}
