package com.huake.erp.edm.clue.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bo.dto.BoClueBasePageReqDto;
import com.huake.erp.bo.vo.BoClueBaseVo;
import com.huake.erp.bo.dto.BoClueContactRecordsDto;
import com.huake.erp.bo.entity.BoClueContactRecords;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import com.huake.erp.hr.service.attendance.HrAttSignInCluePageQuery;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 将工作签到的线索校验请求直接委派给原线索分页Service，不增加HTTP或查询规则。
 *
 * @author lwk
 * @since 2026-10-21
 */
@Slf4j
@Service
public class HrAttSignInCluePageService implements HrAttSignInCluePageQuery {

    @Resource
    private BoClueBaseService clueBaseService;
    @Resource
    private BoClueContactRecordsService contactService;

    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public Long saveContact(Long clueId, String content, String theme) {
        BoClueContactRecordsDto request = new BoClueContactRecordsDto();
        request.setClueId(clueId);
        request.setReleaseReplyContent(content);
        request.setTheme(theme);
        contactService.save(request);
        return request.getId();
    }

    @Override
    public BoClueContactRecords contact(Long id) {
        return contactService.getById(id);
    }

    @Override
    public Page<BoClueBaseVo> list(BoClueBasePageReqDto request) {
        log.debug("工作签到复用线索分页，clueIds={}", request.getClueIds());
        return clueBaseService.list(request);
    }
}
