package com.huake.erp.co.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoConferenceRelatedItemsMapper;
import com.huake.erp.co.entity.CoConferenceRelatedItems;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 会议关联项服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Service

public class CoConferenceRelatedItemsService
        extends ServiceImpl<CoConferenceRelatedItemsMapper, CoConferenceRelatedItems> {


    public List<CoConferenceRelatedItems> listMeetingRelatedItems(Long id, Integer docType) {
        return baseMapper.listMeetingRelatedItems(id, docType);
    }
}
