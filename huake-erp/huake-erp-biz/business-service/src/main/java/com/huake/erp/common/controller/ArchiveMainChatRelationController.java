package com.huake.erp.common.controller;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.api.dto.DeleteArchiveMainChatDto;
import com.huake.erp.common.entity.ArchiveMainChatListVo;
import com.huake.erp.common.entity.ArchiveMainChatSearchVo;
import com.huake.erp.common.service.ArchiveMainChatRelationService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping(ApiUrlConstant.BIZ + "archive/mainChat")
@Slf4j
@Api(tags = "档案主关联沟通记录")
public class ArchiveMainChatRelationController {

    @Resource
    private ArchiveMainChatRelationService mainChatRelationService;

    @PostMapping("getList")
    @ApiOperation(value = "查询主关联沟通记录列表")
    public BaseResult<List<ArchiveMainChatListVo>> getList(@RequestBody ArchiveMainChatSearchVo searchVo) {
        return mainChatRelationService.getList(searchVo);
    }

    @PostMapping("getPage")
    @ApiOperation(value = "查询主关联沟通记录分页列表")
    public BaseResult<Page<ArchiveMainChatListVo>> getPage(@RequestBody ArchiveMainChatSearchVo searchVo) {
        return mainChatRelationService.getPage(searchVo);
    }


    /**
     * 根据AccountIds删除archive_main_chat_relation表里的数据
     *
     * @param dto 要删除的账号ID列表
     * @return 操作结果
     */
    @PostMapping("delete/by/account/ids")
    @ApiOperation(value = "根据AccountIds删除档案主聊天关联关系数据")
    @SysLog(value = "根据AccountIds删除档案主聊天关联关系数据", logType = LogEnumType.DEL)
    public BaseResult<Void> deleteByAccountIds(@RequestBody DeleteArchiveMainChatDto dto) {
        log.info("根据AccountIds删除档案主聊天关联关系数据, 参数：{}", JSON.toJSONString(dto));
        return mainChatRelationService.deleteByAccountIds(dto);
    }
}
