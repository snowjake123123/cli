package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.mail.dao.MailSingleShowDetailMapper;
import com.huake.erp.mail.entity.MailSingleShowDetail;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 群发单显发送明细服务
 *
 * @author xiaokang
 * @since 2026-07-03
 */
@Slf4j
@Service
public class MailSingleShowDetailService extends ServiceImpl<MailSingleShowDetailMapper, MailSingleShowDetail> {

    /**
     * 根据主邮件id查询全部发送明细
     *
     * @param mailId 主邮件id
     * @return 明细列表
     */
    public List<MailSingleShowDetail> listByMailId(Long mailId) {
        return baseMapper.listByMailId(mailId);
    }

    /**
     * 判断主邮件下是否还存在"发送中"的明细
     *
     * @param mailId 主邮件id
     * @return true-存在发送中的明细
     */
    public boolean hasSendingDetail(Long mailId) {
        return baseMapper.countByMailIdAndStatus(mailId, MailSendStatusEnum.SENDING.getKey()) > 0;
    }

    /**
     * 根据主邮件id统计某发送状态的数量
     *
     * @param mailId     主邮件id
     * @param sendStatus 发送状态
     * @return 数量
     */
    public int countByMailIdAndStatus(Long mailId, Integer sendStatus) {
        return baseMapper.countByMailIdAndStatus(mailId, sendStatus);
    }

    /**
     * 根据主邮件id统计全部明细数量
     *
     * @param mailId 主邮件id
     * @return 数量
     */
    public int countByMailId(Long mailId) {
        List<MailSingleShowDetail> list = listByMailId(mailId);
        return CollUtil.isEmpty(list) ? 0 : list.size();
    }

}
