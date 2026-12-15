package com.huake.erp.common.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.huake.erp.business.api.dto.DeleteArchiveMainChatDto;
import com.huake.erp.common.entity.ArchiveMainChatListVo;
import com.huake.erp.common.entity.ArchiveMainChatRelation;
import com.huake.erp.common.entity.ArchiveMainChatSearchVo;
import com.huake.erp.model.base.response.BaseResult;

import java.time.LocalDate;
import java.util.List;

public interface ArchiveMainChatRelationService extends IService<ArchiveMainChatRelation> {

    // 分页查询
    BaseResult<Page<ArchiveMainChatListVo>> getPage(ArchiveMainChatSearchVo searchVo);

    // 列表查询
    BaseResult<List<ArchiveMainChatListVo>> getList(ArchiveMainChatSearchVo searchVo);

    // 定时同步数据
    void syncMainChatRelation();

    // 定时同步数据（指定日期）
    void syncMainChatRelation(LocalDate targetDate);

    BaseResult<Void> deleteByAccountIds(DeleteArchiveMainChatDto dto);
}
